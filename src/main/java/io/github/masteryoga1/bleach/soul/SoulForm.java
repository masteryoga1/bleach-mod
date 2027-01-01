package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.LeftBody;
import io.github.masteryoga1.bleach.item.SoulCandyItem;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Soul form: a living soul out of its body, as Ichigo is once the badge has knocked him out of his. The soul is a spirit
 * then ({@link SoulData#isSpirit}), which the unaware neither see nor touch, and keeps all it carries and wears; its body
 * lies where it left it ({@link LeftBody}), with the soul's own share of health, until the soul goes back in. What a soul
 * is ({@link SoulState}) does not change by it.
 *
 * <p>A gigai is the same turned about: a body made for a soul that has none ({@link BodyRecord#wearsGigai}). It is set down,
 * and lies there as a left body does. In it the soul is no spirit, so everyone sees and touches it, and none of its arts
 * works ({@link #artsShut}), but no Hollow finds it ({@link #hidden}) and its reiryoku refills faster; the release key lets
 * it out, and a blow that would kill it breaks the gigai instead. A gigai has health of its own only while it lies empty.
 */
public final class SoulForm {
    /** What kills a soul whose body has died and whose power or blood would have it alive: see {@link #bodyDied}. */
    public static final ResourceKey<DamageType> BODY_LOST =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("body_lost"));
    private static final String LINE = "message.bleach.body.", RELEASE_KEY = "key.bleach.zanpakuto_release";
    /** How long after telling a soul that its body is being hurt it is told again, in ticks. */
    private static final int ALARM_TICKS = 40;
    /** From how far off a hunt ends as its soul gets into a gigai, in blocks. */
    private static final double HUNTED_FROM = 64.0;
    /** How far up the soul springs out of its body, in blocks a tick. */
    private static final double SPRING = 0.3;

    private SoulForm() {
    }

    /**
     * Why this soul cannot leave its body now, as the end of a {@code message.bleach.body.} key, or null when it can: soul
     * form is off, it is out already, it has no body of its own (only the living do), it does not know of spirits yet, it
     * is held or busy, or it does not stand on firm ground. One in a gigai is asked only the last two.
     */
    @Nullable
    public static String refusal(Player player, SoulData data) {
        if (data.body().kind() != BodyRecord.Kind.WORN) {
            if (!BleachConfig.get(BleachConfig.SOUL_FORM_ENABLED)) {
                return "disabled";
            }
            if (data.body().kind() == BodyRecord.Kind.LEFT) {
                return "already";
            }
            if (data.state() != SoulState.HUMAN) {
                return BodyRecord.wearsGigai(data.state()) ? "gigai.outside" : "none";
            }
            if (!SoulLogic.isAware(data)) {
                return "unaware";
            }
        }
        if (isHeld(player)) {
            return "held";
        }
        if (isBusy(player, data)) {
            return "busy";
        }
        if (player.isPassenger() || player.isSleeping() || !player.onGround() || player.isInWater() || player.isInLava()
                || player.isOnFire()) {
            return "unsteady";
        }
        return null;
    }

    /** In a fight, a trial or a Jinzen that is bound to the body it is in, or not master of itself. */
    private static boolean isBusy(Player player, SoulData data) {
        return VisoredEvents.isDuelling(player) || VisoredLogic.takenOver(data)
                || BankaiTrial.trial(player.getUUID()) != null || Bout.of(player) != null || Duel.isGuest(player)
                || FieldTrialEvents.running(player) || data.jinzen != null;
    }

    /** Dead or only watching, or held fast by a Negación, a Caja or a bind. */
    public static boolean isHeld(Player player) {
        return !player.isAlive() || player.isSpectator() || Negacion.held(player) || BakudoEffect.held(player)
                || BakudoEffect.bound(player);
    }

    /**
     * The soul leaves its body, which drops where it stands, or stays on its feet with a Gikon in it, and is told how to
     * get back in. The body has the share of health the soul has now; a gigai is whole.
     *
     * @param driven whether a Soul Candy's Gikon has the body from now on
     * @return null once it is out, else why not (see {@link #refusal})
     */
    @Nullable
    public static String leave(Player player, boolean driven) {
        SoulData data = SoulLogic.get(player);
        String refusal = refusal(player, data);
        if (refusal != null || !(player.level() instanceof ServerLevel level)) {
            return refusal;
        }
        boolean gigai = data.body().kind() == BodyRecord.Kind.WORN;
        BodyRecord.Place here = BodyRecord.Place.of(player);
        BodyRecord empty = gigai ? BodyRecord.gigai(here, player.getYRot(), 1.0F, false)
                : BodyRecord.left(here, player.getYRot(), player.getHealth() / player.getMaxHealth(), false);
        data.setBody(driven ? empty.withPill(rollsKon(player)) : empty);
        LeftBody.stand(level, player, data.body());
        SpiritSenses.particles(level, ParticleTypes.SOUL, player.getX(), player.getY(0.5), player.getZ(), 12, 0.3, 0.5, 0.3,
                0.02);
        SpiritSenses.play(player, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 1.2F, false);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_SMALL_FALL,
                SoundSource.PLAYERS, 1.0F, 0.7F);
        player.setDeltaMovement(player.getDeltaMovement().add(0.0, SPRING, 0.0));
        player.hurtMarked = true;
        settle(player, data);
        tell(player, line(data.body().kon() ? "left.kon" : driven ? "left.driven" : gigai ? "gigai.left" : "left").withStyle(ChatFormatting.AQUA));
        if (!gigai && player instanceof ServerPlayer server) {
            Milestones.grant(server, Milestones.OUT_OF_BODY);
        }
        return null;
    }

    /**
     * This player uses this body with this in hand: its own soul folds up a gigai, sneaking, or feeds an empty body a Soul
     * Candy, or goes back in, or hears why not; anyone else hears whose it is, or what the Gikon in it has to say.
     */
    public static void used(Player player, LeftBody body, ItemStack held) {
        if (body.isOf(player) && !body.isSettled()) {
            return;
        }
        if (body.isOf(player) && body.isGigai() && player.isShiftKeyDown()) {
            fold(player, body);
            return;
        }
        if (body.isOf(player) && !body.isDriven() && held.getItem() instanceof SoulCandyItem) {
            SoulData data = SoulLogic.get(player);
            held.consume(1, player);
            data.setBody(data.body().withPill(rollsKon(player)));
            LeftBody.stand((ServerLevel) body.level(), player, data.body().withHealth(body.healthShare()));
            body.level().playSound(null, body.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0F, 1.2F);
            tell(player, line(data.body().kon() ? "fed.kon" : "fed").withStyle(ChatFormatting.AQUA));
            return;
        }
        String refusal = goBack(player, body);
        if ("not_yours".equals(refusal) && body.isDriven()) {
            tell(player, body.chatter());
        } else if (refusal != null) {
            tell(player, line("not_yours".equals(refusal) && body.isGigai() ? "gigai.not_yours" : refusal, body.getName())
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /** Whether the pill this soul takes holds no Gikon but Kon, the Mod Soul ({@link LeftBody#isKon}). */
    private static boolean rollsKon(Player player) {
        return player.getRandom().nextDouble() < BleachConfig.get(BleachConfig.SOUL_FORM_KON_CHANCE);
    }

    /** Tells the soul why it stays in its body (see {@link #refusal}). */
    public static void refuse(Player player, String refusal) {
        tell(player, line(refusal).withStyle(ChatFormatting.GRAY));
    }

    /**
     * The soul goes back into its body, and gets up where that lay, or where the soul stands if there is no room to stand
     * up there. Each keeps the other's wounds: it has the smaller share of health of the two. In a gigai it has its own, and
     * whatever art it had going ends.
     *
     * @return null once it is in, else why not
     */
    @Nullable
    public static String goBack(Player player, LeftBody body) {
        if (!body.isOf(player)) {
            return "not_yours";
        }
        if (isHeld(player)) {
            return "held";
        }
        SoulData data = SoulLogic.get(player);
        boolean gigai = body.isGigai();
        // Where its arts end as it gets in, none it cannot let go of at will may still run.
        boolean shuts = gigai || strict() && ShinigamiLogic.isSubstitute(data);
        if (shuts && isBusy(player, data)
                || gigai && (QuincyArtsLogic.inLetzt(data) || QuincyArtsLogic.inVollstandig(data))) {
            return "busy";
        }
        Vec3 at = body.position();
        float share = body.healthShare();
        if (body.isKon()) {
            player.sendSystemMessage(line("kon.out").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        body.discard();
        player.stopRiding();
        AABB room = player.getDimensions(Pose.STANDING).makeBoundingBox(at);
        if (player.level().noCollision(player, room)) {
            player.teleportTo(at.x, at.y, at.z);
            player.fallDistance = 0.0F;
        }
        join(player, data, share);
        SpiritSenses.play(player, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.7F, false);
        tell(player, (gigai ? line("gigai.in", Component.keybind(RELEASE_KEY)) : line("back")).withStyle(ChatFormatting.AQUA));
        return null;
    }

    /**
     * An operator's way back: the soul is in its body again where the soul stands, wherever the body lay, with the smaller
     * share of health of the two, or in its gigai.
     *
     * @return false, changing nothing, for a soul with no body left anywhere
     */
    public static boolean recall(Player player) {
        SoulData data = SoulLogic.get(player);
        if (!data.body().kind().isApart()) {
            return false;
        }
        LeftBody body = LeftBody.standing(player.getUUID());
        join(player, data, body == null ? data.body().health() : body.healthShare());
        return true;
    }

    /** The soul is in its body, which has this share of its health left, or in its gigai. */
    private static void join(Player player, SoulData data, float share) {
        if (data.body().kind() == BodyRecord.Kind.GIGAI) {
            data.setBody(BodyRecord.WORN);
            shake(player);
            if (player instanceof ServerPlayer server) {
                Milestones.grant(server, Milestones.GIGAI);
            }
        } else {
            data.setBody(BodyRecord.NONE);
            player.setHealth(Math.min(player.getHealth(), share * player.getMaxHealth()));
        }
        if (artsShut(data)) {
            endArts(player, data);
        }
        settle(player, data);
    }

    // ---- The gigai ----

    /**
     * This soul's gigai is laid down here, whole. It has one: another it left standing somewhere is gone.
     *
     * @return null once it lies there, else why not, as {@link #refusal} says it
     */
    @Nullable
    public static String setDown(ServerLevel level, Player player, Vec3 at) {
        if (!SoulLogic.hasSoul(player)) {
            return "gigai.none";
        }
        SoulData data = SoulLogic.get(player);
        BodyRecord.Kind has = data.body().kind();
        AABB box = ModEntities.LEFT_BODY.get().getDimensions().makeBoundingBox(at);
        String refusal = !BleachConfig.get(BleachConfig.SOUL_FORM_ENABLED) ? "disabled"
                : !BodyRecord.wearsGigai(data.state()) ? "gigai.none"
                : has == BodyRecord.Kind.WORN ? "gigai.worn"
                // On a duel's stage it would be cleared away.
                : isHeld(player) || Duel.isGuest(player) ? "held"
                : !level.noCollision(box) || level.containsAnyLiquid(box) ? "gigai.no_spot" : null;
        if (refusal != null) {
            return refusal;
        }
        data.setBody(BodyRecord.gigai(new BodyRecord.Place(level.dimension(), at), player.getYRot(), 1.0F, false));
        LeftBody.stand(level, player, data.body());
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ARMOR_STAND_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
        settle(player, data);
        tell(player, line(has == BodyRecord.Kind.GIGAI ? "gigai.replaced" : "gigai.set_down").withStyle(ChatFormatting.AQUA));
        return null;
    }

    /** Folds the soul's own gigai up into its inventory, or at its feet, whatever is left of it. A pill in it is lost. */
    private static void fold(Player player, LeftBody body) {
        SoulData data = SoulLogic.get(player);
        body.discard();
        data.setBody(BodyRecord.NONE);
        ItemStack folded = new ItemStack(ModItems.GIGAI.get());
        if (!player.getInventory().add(folded) && !folded.isEmpty()) {
            player.drop(folded, false);
        }
        player.level().playSound(null, body.blockPosition(), SoundEvents.ARMOR_STAND_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
        settle(player, data);
        tell(player, line("gigai.folded").withStyle(ChatFormatting.AQUA));
    }

    /** The release key, in a gigai: the soul gets out of it, or hears why not. */
    public static void stepOut(Player player) {
        String refusal = leave(player, false);
        if (refusal != null) {
            refuse(player, refusal);
        }
    }

    /** Whether a Substitute's Shinigami arts answer it only out of its body, by the config. */
    public static boolean strict() {
        return BleachConfig.get(BleachConfig.SOUL_FORM_ENABLED) && BleachConfig.get(BleachConfig.SOUL_FORM_STRICT);
    }

    /** Whether this soul is in a gigai, which lets no art of any kind through. */
    public static boolean inGigai(SoulData data) {
        return data.body().kind() == BodyRecord.Kind.WORN;
    }

    /**
     * Whether this soul's Shinigami arts are shut away: it is in a gigai, or it is a Substitute in its own body where the
     * config keeps those arts to soul form. There its Quincy and Fullbring arts, its reiatsu and its blade's edge stay.
     */
    public static boolean artsShut(SoulData data) {
        return inGigai(data) || data.body().kind() == BodyRecord.Kind.NONE && ShinigamiLogic.isSubstitute(data) && strict();
    }

    /**
     * Whether this soul's presence is hidden: it is in a gigai, and passes for a living Human who sees nothing. No Hollow or
     * Arrancar hunts it, none comes for it, and no Pesquisa or scent finds it. One it strikes still strikes back, and an
     * Espada at home and Runuganga above his sand see with their own eyes who walks onto their ground.
     */
    public static boolean hidden(SoulData data) {
        return inGigai(data);
    }

    public static void register(IEventBus bus) {
        // Last, when a blow is what it will be.
        bus.addListener(EventPriority.LOWEST, SoulForm::onDamagePre);
    }

    /**
     * A blow that would kill a soul in a gigai breaks the gigai instead, and the soul is thrown out of it with half its
     * health. Not so for what nothing withstands, as the void, nor with a totem in hand, which breaks first.
     */
    private static void onDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !SoulLogic.hasSoul(player)
                || !inGigai(SoulLogic.get(player)) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || event.getNewDamage() < player.getHealth() + player.getAbsorptionAmount()
                || player.isHolding(Items.TOTEM_OF_UNDYING)) {
            return;
        }
        event.setNewDamage(0.0F);
        SoulData data = SoulLogic.get(player);
        data.setBody(BodyRecord.NONE);
        player.setHealth(player.getMaxHealth() / 2.0F);
        player.serverLevel().sendParticles(ParticleTypes.POOF, player.getX(), player.getY(0.5), player.getZ(), 30, 0.3, 0.6,
                0.3, 0.05);
        player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.4F);
        settle(player, data);
        player.sendSystemMessage(line("gigai.burst").withStyle(ChatFormatting.DARK_RED));
    }

    /** Whether a gigai shuts away the art of any kind this soul just called on, which it is told. */
    public static boolean gigaiShuts(Player player) {
        return SoulLogic.hasSoul(player) && inGigai(SoulLogic.get(player)) && shuts(player);
    }

    /** Whether the Shinigami art this soul just called on is shut away ({@link #artsShut}), which it is told. */
    public static boolean shuts(Player player) {
        if (!SoulLogic.hasSoul(player) || !artsShut(SoulLogic.get(player))) {
            return false;
        }
        tell(player, (inGigai(SoulLogic.get(player)) ? line("gigai.shut", Component.keybind(RELEASE_KEY)) : line("shut"))
                .withStyle(ChatFormatting.GRAY));
        return true;
    }

    /** Whatever hunts this soul from close by, and would not begin to now that a gigai hides it, loses it. */
    private static void shake(Player player) {
        for (Mob hunter : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(HUNTED_FROM),
                mob -> mob.getTarget() == player && !mob.canAttack(player))) {
            hunter.setTarget(null);
        }
    }

    /**
     * Ends all that this soul has going, as it gets in where its arts are shut away: its release, mask, spell, pressure,
     * footing and a gate it turns.
     */
    private static void endArts(Player player, SoulData data) {
        ShikaiEvents.forceSeal(player, data, null);
        if (VisoredLogic.isMasked(data)) {
            VisoredEvents.endMask(player, data, VisoredEvents.MaskEnd.TAKEN_OFF, player.level().getGameTime());
        }
        KidoEvents.dropGather(player, data);
        KidoHeal.stop(player, data, null);
        data.senkaimonOpensAt = SoulData.NEVER;
        if (player instanceof ServerPlayer server) {
            ReishiFooting.end(server);
            if (data.isReiatsuReleased()) {
                ReiatsuEvents.seal(server, data);
            }
        }
    }

    // ---- What becomes of the body ----

    /**
     * The body this soul left has been hurt: the soul feels it, however far off it is, at most every {@link #ALARM_TICKS}.
     *
     * @param last when it was last told, by the game time, or 0
     * @return when it was last told, now if it was now
     */
    public static long bodyHurt(Player player, float share, long last) {
        long now = player.level().getGameTime();
        if (last != 0L && now - last < ALARM_TICKS) {
            return last;
        }
        player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 1.2F);
        boolean gigai = SoulLogic.get(player).body().kind() == BodyRecord.Kind.GIGAI;
        tell(player, line(gigai ? "gigai.hurt" : "hurt", percent(share)).withStyle(ChatFormatting.RED));
        return now;
    }

    private static int percent(float share) {
        return Math.max(1, Math.round(share * 100.0F));
    }

    /** The soul screen's row about the body or gigai a soul in this world has left, or whose inside shuts its arts, or null. */
    @Nullable
    public static Component screenLine(SoulData data, ResourceKey<Level> here) {
        BodyRecord body = data.body();
        if (!body.kind().isApart()) {
            return !artsShut(data) ? null
                    : Component.translatable(inGigai(data) ? "screen.bleach.soul.gigai.worn" : "screen.bleach.soul.body.in");
        }
        BodyRecord.Place place = body.at().orElseThrow();
        BlockPos at = BlockPos.containing(place.pos());
        String row = body.kind() == BodyRecord.Kind.GIGAI ? "screen.bleach.soul.gigai" : "screen.bleach.soul.body";
        return Component.translatable(row, place.world().equals(here)
                ? Component.translatable("screen.bleach.soul.body.at", at.getX(), at.getY(), at.getZ())
                : Component.translatable("screen.bleach.soul.body.away"), percent(body.health()));
    }

    /**
     * The body this living soul left has died: there is nothing to go back to. What death makes of the soul ({@link
     * SoulLogic#diesInto}) it is at once, where it stands, with all it carries: a Substitute a Shinigami, any other a Plus
     * with a fresh Chain of Fate. A soul death would leave a living Human, as an awakened Quincy, dies an ordinary death. An
     * empty gigai only breaks.
     */
    public static void bodyDied(Player player) {
        SoulData data = SoulLogic.get(player);
        if (data.body().kind() == BodyRecord.Kind.GIGAI) {
            data.setBody(BodyRecord.NONE);
            settle(player, data);
            player.sendSystemMessage(line("gigai.broken").withStyle(ChatFormatting.DARK_RED));
            return;
        }
        SoulState next = SoulLogic.diesInto(data);
        data.setBody(BodyRecord.NONE);
        if (next == null) {
            settle(player, data);
            player.hurt(new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(BODY_LOST)), Float.MAX_VALUE);
            return;
        }
        SoulLogic.passOn(data, next);
        SoulLogic.applyStatModifiers(player, data);
        settle(player, data);
        player.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.5F);
        player.sendSystemMessage(line("died").withStyle(ChatFormatting.DARK_RED));
        player.sendSystemMessage(line("died." + next.getSerializedName()).withStyle(ChatFormatting.GRAY,
                ChatFormatting.ITALIC));
    }

    /** Sends the soul to its own client; those about it hear of its new look with its next tick. */
    private static void settle(Player player, SoulData data) {
        if (player instanceof ServerPlayer server) {
            BleachNetwork.syncSoul(server, data);
        }
    }

    /** This line of soul form's. */
    public static MutableComponent line(String key, Object... arguments) {
        return Component.translatable(LINE + key, arguments);
    }

    private static void tell(Player player, Component line) {
        player.displayClientMessage(line, true);
    }
}
