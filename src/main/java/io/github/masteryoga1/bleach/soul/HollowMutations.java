package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * The parts of the Hollows it has devoured that a Hollow player's body grows (see {@link HollowMutation}): how one is
 * earned and chosen, and what each does. They work for a Hollow, an Adjuchas, a Vasto Lorde and an Arrancar in
 * Resurrección; a Gillian, one face among a thousand, has no shape of its own and they sleep in it. What a soul has
 * grown and wears is kept in {@link HollowProgress.Mutations}. A client knows which parts are out, on its own player
 * too, by the look the server sends (see {@link #out}), so that it can climb and glide by itself.
 */
public final class HollowMutations {
    public static final ResourceLocation CARAPACE_ID = BleachMod.id("hollow_carapace");
    public static final ResourceLocation HOUND_ID = BleachMod.id("hollow_hound_legs");
    public static final ResourceLocation FISTS_ID = BleachMod.id("hollow_fists");

    /** How much further the feelers smell. */
    public static final double FEELERS_RANGE = 2.0;
    /** What the fists add to the push of a blow. */
    private static final double FISTS_KNOCKBACK = 0.5;
    /** How far a soul must fall to slam the ground, how far the slam reaches, and how long until the next. */
    public static final float SLAM_FALL = 3.0F;
    public static final double SLAM_REACH = 3.5;
    private static final double SLAM_HEIGHT = 1.5, SLAM_THROW = 0.45;
    public static final int SLAM_REST_TICKS = 60;
    public static final ResourceKey<DamageType> SLAM = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("hollow_slam"));
    /** How near a striker must stand to be hurt by the spines, whatever the reach of its blow. */
    private static final double SPINES_REACH = 3.0;
    /** How near a wall must be to be climbed, and how fast a soul may slide down one without falling. */
    private static final double WALL_REACH = 0.06, SLIDE = 0.5;
    /** How long the speed lasts that a cast-off tail gives. */
    private static final int BOLT_TICKS = 80;

    private HollowMutations() {
    }

    public static void register(IEventBus bus) {
        // Late, so the tail weighs the blow as it will land.
        bus.addListener(EventPriority.LOWEST, HollowMutations::onDamage);
        bus.addListener(HollowMutations::onDamaged);
        bus.addListener(HollowMutations::onFall);
        bus.addListener(HollowMutations::onEffect);
    }

    // ---- What it wears ----

    /** Whether a soul's parts are out at all: not in a Gillian, nor in an Arrancar with its power sealed. Server side. */
    public static boolean awake(SoulData data) {
        return BleachConfig.get(BleachConfig.MUTATIONS) && HollowPlayerLogic.wearsHollowBody(data)
                && HollowPlayerLogic.bodyForm(data) != HollowTier.GILLIAN;
    }

    /** Whether this soul wears this part and it is out. Server side. */
    public static boolean out(SoulData data, HollowMutation part) {
        return data.hollow().mutations().wears(part) && awake(data);
    }

    /** Whether this creature is a player with this part out. Both sides. */
    public static boolean out(LivingEntity entity, HollowMutation part) {
        if (!(entity instanceof Player player) || player.isSpectator()) {
            return false;
        }
        if (player.level().isClientSide()) {
            return player.hasData(SoulAttachments.APPEARANCE)
                    && (player.getData(SoulAttachments.APPEARANCE).hollowLook() & part.lookBit()) != 0;
        }
        return SoulLogic.hasSoul(player) && out(SoulLogic.get(player), part);
    }

    /** The look bits of the parts that are out, but for a tail that is cast off. */
    static int lookBits(SoulData data) {
        HollowProgress.Mutations own = data.hollow().mutations();
        int look = 0;
        for (HollowMutation part : own.worn()) {
            if (part != HollowMutation.CAST_TAIL || own.tailReadyAt() == HollowProgress.NEVER) {
                look |= part.lookBit();
            }
        }
        return look != 0 && awake(data) ? look : 0;
    }

    /** How many Hollows of its kind a part takes. */
    public static int needed() {
        return BleachConfig.get(BleachConfig.MUTATION_MEALS);
    }

    // ---- Growing and choosing ----

    /** A Hollow of this kind has been devoured: it counts towards the kind's part, which grows once it is enough, and then its power ({@link HollowGifts}). */
    static void afterMeal(Player devourer, SoulData data, @Nullable HollowKind kind) {
        HollowMutation part = HollowMutation.from(kind);
        HollowProgress.Mutations own = data.hollow().mutations();
        if (part == null || !BleachConfig.get(BleachConfig.MUTATIONS)) {
            return;
        }
        int fed = own.fed(kind) + 1;
        data.setHollow(data.hollow().withMutations(own.withFed(kind, fed)));
        // It goes on being counted once the part is grown, for the kind's power.
        if (own.has(part)) {
            HollowGifts.afterMeal(devourer, data, kind, fed);
        } else if (fed >= needed()) {
            grow(devourer, data, part);
        } else {
            devourer.sendSystemMessage(Component.translatable("message.bleach.mutation.stirs", part.sourceTitle(), fed,
                    needed()).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        }
    }

    /** The part grows, and is worn at once if nothing else is on its place. */
    public static void grow(Player player, SoulData data, HollowMutation part) {
        HollowProgress.Mutations own = data.hollow().mutations().withEarned(part, true);
        boolean free = own.worn(part.place) == null;
        data.setHollow(data.hollow().withMutations(free ? own.withWorn(part, true) : own));
        HollowBody.reconcile(player, data);
        MutableComponent line = Component.translatable(free ? "message.bleach.mutation.grown" : "message.bleach.mutation.ready",
                part.title(), part.description(), Component.keybind("key.bleach.soul_screen"));
        if (HollowPlayerLogic.bodyForm(data) == HollowTier.GILLIAN) {
            line.append(" ").append(Component.translatable("message.bleach.mutation.asleep"));
        }
        player.sendSystemMessage(line.withStyle(ChatFormatting.DARK_PURPLE));
        SpiritSenses.play(player, ModSounds.HOLLOW_DEVOUR.get(), SoundSource.PLAYERS, 1.0F, 0.6F, false);
        if (player instanceof ServerPlayer server) {
            Milestones.grant(server, Milestones.MUTATED);
        }
    }

    /**
     * Puts on a part the soul has grown, in place of whatever its place on the body bore, or puts it away.
     *
     * @return whether anything changed
     */
    public static boolean wear(Player player, SoulData data, HollowMutation part, boolean on) {
        HollowProgress.Mutations own = data.hollow().mutations();
        if (!own.has(part) || own.wears(part) == on) {
            return false;
        }
        data.setHollow(data.hollow().withMutations(own.withWorn(part, on)));
        HollowBody.reconcile(player, data);
        return true;
    }

    /** A click on the Body page: the part with this number goes on, or away if it is worn. Any other number does nothing. */
    public static void pick(Player player, SoulData data, int number) {
        if (number < 0 || number >= HollowMutation.values().length || !HollowPlayerLogic.isHollowOrArrancar(data)) {
            return;
        }
        HollowMutation part = HollowMutation.values()[number];
        wear(player, data, part, !data.hollow().mutations().wears(part));
    }

    /** Takes a grown part back, and the Hollows devoured towards it with it. */
    public static void lose(Player player, SoulData data, HollowMutation part) {
        data.setHollow(data.hollow().withMutations(data.hollow().mutations().withEarned(part, false)
                .withFed(part.source, 0)));
        HollowBody.reconcile(player, data);
    }

    // ---- The body ----

    /** Puts right what the parts add to the body, from {@link HollowBody#reconcile}. */
    static void reconcile(Player player, SoulData data) {
        HollowBody.setModifier(player, Attributes.ARMOR, CARAPACE_ID, out(data, HollowMutation.CARAPACE)
                ? BleachConfig.get(BleachConfig.CARAPACE_ARMOR) : 0.0, AttributeModifier.Operation.ADD_VALUE);
        HollowBody.setModifier(player, Attributes.MOVEMENT_SPEED, HOUND_ID, out(data, HollowMutation.HOUND_LEGS)
                ? BleachConfig.get(BleachConfig.HOUND_LEGS_SPEED) : 0.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        HollowBody.setModifier(player, Attributes.ATTACK_KNOCKBACK, FISTS_ID,
                out(data, HollowMutation.FISTS) && player.getMainHandItem().isEmpty() ? FISTS_KNOCKBACK : 0.0,
                AttributeModifier.Operation.ADD_VALUE);
    }

    /** A living soul's tick with its parts out: a wall it clings to breaks its fall, and a cast-off tail grows back. */
    static void tick(Player player, SoulData data, long now) {
        HollowProgress.Mutations own = data.hollow().mutations();
        if (own.worn().isEmpty() || !awake(data)) {
            return;
        }
        if (own.wears(HollowMutation.SPIDER_LEGS) && player.fallDistance > 0.0F && player.getKnownMovement().y > -SLIDE
                && facesWall(player)) {
            player.resetFallDistance();
        }
        if (own.tailReadyAt() != HollowProgress.NEVER && now >= own.tailReadyAt()) {
            data.setHollow(data.hollow().withMutations(own.withTailReadyAt(HollowProgress.NEVER)));
            if (own.wears(HollowMutation.CAST_TAIL)) {
                player.displayClientMessage(Component.translatable("message.bleach.mutation.tail_back")
                        .withStyle(ChatFormatting.GRAY), true);
            }
        }
    }

    // ---- Climbing (both sides) ----

    /**
     * Whether a player climbs the wall before it, as one with a spider's legs does by walking into it, or clings there by
     * sneaking. Asked in place of a ladder, by LivingEntityMixin.
     */
    public static boolean climbs(Player player) {
        return (player.horizontalCollision || player.isShiftKeyDown() && !player.onGround())
                && !player.getAbilities().flying && !player.isPassenger() && out(player, HollowMutation.SPIDER_LEGS)
                && !BakudoEffect.held(player) && facesWall(player);
    }

    /** Whether a wall stands right before the body, the way it looks. */
    public static boolean facesWall(Player player) {
        Direction way = player.getDirection();
        AABB ahead = player.getBoundingBox().deflate(0.0, 0.01, 0.0)
                .move(way.getStepX() * WALL_REACH, 0.0, way.getStepZ() * WALL_REACH);
        return !player.level().noBlockCollision(player, ahead);
    }

    // ---- The slam ----

    /**
     * It lands on its fists: whoever it may strike close by is struck with a share of its blow and thrown up.
     *
     * @return how many it struck
     */
    public static int slam(Player player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return 0;
        }
        SpiritSenses.play(player, ModSounds.BRUTE_HOLLOW_SLAM.get(), SoundSource.PLAYERS, 1.2F, 1.0F, false);
        BlockState ground = player.getBlockStateOn();
        for (int i = 0; i < 16 && !ground.isAir(); i++) {
            double angle = Math.PI * i / 8.0, away = i % 2 == 0 ? SLAM_REACH * 0.9 : SLAM_REACH * 0.5;
            SpiritSenses.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, ground),
                    player.getX() + Math.cos(angle) * away, player.getY() + 0.2, player.getZ() + Math.sin(angle) * away,
                    6, 0.3, 0.1, 0.3, 0.2);
        }
        // Its Hakuda is in the blow it is a share of; as no blow by hand, it trains nothing and carries no poison.
        float harm = (float) ((player.getAttributeValue(Attributes.ATTACK_DAMAGE) + SoulLogic.hakudaBonus(SoulLogic.get(player)))
                * BleachConfig.get(BleachConfig.FISTS_SLAM_SHARE));
        DamageSource blow = player.damageSources().source(SLAM, player);
        int struck = 0;
        for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(SLAM_REACH, SLAM_HEIGHT, SLAM_REACH),
                foe -> foe != player && SpiritProjectiles.mayStrike(player, foe))) {
            Vec3 away = foe.position().subtract(player.position());
            if (away.horizontalDistance() - foe.getBbWidth() * 0.5 > SLAM_REACH
                    || !player.hasLineOfSight(foe) || !foe.hurt(blow, harm)) {
                continue;
            }
            foe.push(0.0, SLAM_THROW * (1.0 - foe.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0.0);
            foe.hurtMarked = true;
            struck++;
        }
        return struck;
    }

    // ---- Events ----

    /** Wings catch any fall; a soul with a Brute's fists that sneaks as it lands slams the ground, and takes half of it. */
    private static void onFall(LivingFallEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity() instanceof Player player)
                || !SoulLogic.hasSoul(player)) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        if (data.hollow().mutations().worn().isEmpty() || !awake(data)) {
            return;
        }
        long now = player.level().getGameTime();
        if (event.getDistance() >= SLAM_FALL && player.isShiftKeyDown() && out(data, HollowMutation.FISTS)
                && player.getMainHandItem().isEmpty() && now >= data.hollowSlamReadyAt && !BakudoEffect.bound(player)) {
            data.hollowSlamReadyAt = now + SLAM_REST_TICKS;
            slam(player);
            event.setDamageMultiplier(event.getDamageMultiplier() * 0.5F);
        }
        if (out(data, HollowMutation.WINGS)) {
            event.setDamageMultiplier(0.0F);
        }
    }

    /** A blow that would leave a soul with a lizard's tail near death is halved, once, and the tail is gone for a while. */
    private static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity hurt = event.getEntity();
        DamageSource source = event.getSource();
        if (source.getEntity() == null || source.getEntity() == hurt || event.getNewDamage() <= 0.0F
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || hurt.level().isClientSide()
                || !out(hurt, HollowMutation.CAST_TAIL)
                || hurt.getHealth() - event.getNewDamage() > hurt.getMaxHealth() * BleachConfig.get(BleachConfig.TAIL_HEALTH)) {
            return;
        }
        SoulData data = SoulLogic.get((Player) hurt);
        long now = hurt.level().getGameTime();
        if (now < data.hollow().mutations().tailReadyAt()) {
            return;
        }
        event.setNewDamage(event.getNewDamage() * 0.5F);
        data.setHollow(data.hollow().withMutations(data.hollow().mutations()
                .withTailReadyAt(now + BleachConfig.get(BleachConfig.TAIL_REGROW_SECONDS) * 20L)));
        hurt.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, BOLT_TICKS, 1, false, false, true));
        SpiritSenses.play(hurt, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 1.2F, false);
        SpiritSenses.particles((ServerLevel) hurt.level(), ParticleTypes.SQUID_INK, hurt.getX(), hurt.getY(0.4), hurt.getZ(),
                8, 0.2, 0.2, 0.2, 0.05);
        ((Player) hurt).displayClientMessage(Component.translatable("message.bleach.mutation.tail_cast")
                .withStyle(ChatFormatting.GRAY), true);
    }

    /** A soul's own claws poison with a serpent's tail; and whoever strikes a scorpion's shell by hand is hurt by its spines. */
    private static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity hurt = event.getEntity();
        DamageSource source = event.getSource();
        if (hurt.level().isClientSide() || event.getNewDamage() <= 0.0F || source.is(DamageTypes.THORNS)
                || !(source.getDirectEntity() instanceof LivingEntity striker) || source.getEntity() != striker
                || striker == hurt) {
            return;
        }
        if (source.is(DamageTypeTags.IS_PLAYER_ATTACK) && striker.getMainHandItem().isEmpty()
                && out(striker, HollowMutation.VENOM_TAIL)) {
            hurt.addEffect(new MobEffectInstance(MobEffects.POISON,
                    BleachConfig.get(BleachConfig.VENOM_TAIL_SECONDS) * 20), striker);
        }
        if ((source.is(DamageTypeTags.IS_PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)
                || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)) && out(hurt, HollowMutation.CARAPACE)
                && striker.getBoundingBox().inflate(SPINES_REACH).intersects(hurt.getBoundingBox())) {
            striker.hurt(hurt.damageSources().thorns(hurt), (float) BleachConfig.get(BleachConfig.CARAPACE_THORNS));
        }
    }

    /** No poison takes in a soul with a serpent's tail. */
    private static void onEffect(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance() != null && event.getEffectInstance().is(MobEffects.POISON)
                && !event.getEntity().level().isClientSide() && out(event.getEntity(), HollowMutation.VENOM_TAIL)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }
}
