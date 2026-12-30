package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.InnerHollow;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.entity.TreasureFlower;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Sakashima Yokoshima Happō Fusagari, Sakanade's Bankai: friend and foe change places. A golden flower opens about its wielder
 * and keeps most of each blow off him, as long as he stays in it; out of it comes a mist, and a creature in that takes the one
 * nearest to it for its foe, and him for nobody. Whom he strikes knows for a moment who he is. A player in the mist, who
 * chooses his own foes, has the world the wrong way up, as Sakanade's Shikai has it ({@link Sakasama}).
 */
public final class Fusagari {
    /** Ticks between two looks at who is in the mist, and how long it outlasts the last on a creature, and on a player. */
    private static final int EACH = 5, MISTED = 10, TURNED = 30;
    /** For how many ticks one he has struck knows him, and how many there are from one blow at a fellow to the next. */
    private static final int KNOWS = 40, BLOW = 20;
    /** How near a creature strikes its fellow, from its side to the other's. */
    private static final double REACH = 1.0;
    /** The most a creature's own strength adds to a blow at its fellow, as a share of a Getsuga Tenshō. */
    private static final double OWN = 1.0;
    /** Whom a Bakudō of so many seconds would not hold at all, no mist takes in. */
    private static final double SHRUGS = 5.0;
    /** Whether a creature is being had to strike its fellow now, in his name. */
    private static boolean had;

    private Fusagari() {
    }

    static void register(IEventBus bus) {
        bus.addListener(Fusagari::onChangeTarget);
        bus.addListener(Fusagari::onIncomingDamage);
        bus.addListener(Fusagari::onDamaged);
    }

    /** What one soul's Bankai has raised: the flower, or null when it is gone, who is in its mist, who knows him, and who struck. */
    static final class Bloom {
        @Nullable
        private TreasureFlower flower;
        private List<LivingEntity> in = List.of();
        private final Map<LivingEntity, Long> knowing = new HashMap<>(), spent = new HashMap<>();
    }

    /** Whether this flower is the one that stands about him. */
    public static boolean stands(Player wielder, TreasureFlower flower) {
        SoulData data = SoulLogic.get(wielder);
        return data.isBankaiActive() && data.bloom != null && data.bloom.flower == flower;
    }

    /** Those whom his mist has now: none while no flower stands. */
    static List<LivingEntity> in(SoulData data) {
        return data.bloom == null || data.bloom.flower == null ? List.of()
                : data.bloom.in.stream().filter(LivingEntity::isAlive).toList();
    }

    /** Whether some mist has this creature, which is not the inverted world that Sakanade's Shikai has it in. */
    public static boolean misted(@Nullable LivingEntity body) {
        MobEffectInstance effect = body == null ? null : body.getEffect(ModEffects.INVERTED);
        return effect != null && effect.getAmplifier() == 1;
    }

    /** One tick of a soul that may hold the Bankai. */
    static void mind(ServerLevel level, Player wielder, SoulData data, long now) {
        if (!data.isBankaiActive()) {
            data.bloom = null; // The flower goes by itself.
            return;
        }
        if (data.bloom != null && data.bloom.flower != null) {
            data.bloom.flower.shake(data.cast instanceof FusagariArt.Fall);
        }
        if (!BankaiForms.flowered(wielder, data)) {
            return; // The blade is out of his hand for a moment: the flower stands so long.
        }
        if (data.bloom == null) {
            raise(level, wielder, data);
        }
        Bloom bloom = data.bloom;
        TreasureFlower flower = bloom.flower;
        if (flower == null) {
            return;
        }
        if (flower.isRemoved() || flower.level() != level || !flower.shelters(wielder)) {
            wilts(wielder, data, "message.bleach.fusagari.left");
            return;
        }
        bloom.knowing.values().removeIf(until -> now >= until);
        bloom.spent.values().removeIf(until -> now >= until);
        if (now % EACH == 0L) {
            bloom.in = SpiritProjectiles.creaturesIn(level, flower.reach(), each -> flower.covers(each)
                    && !(each instanceof InnerHollow) && KidoLogic.mayBind(wielder, each)
                    && SpiritArts.lasts(wielder, each, SHRUGS) > 0);
            bloom.in.forEach(each -> mists(wielder, bloom, each, now));
            in(data).forEach(each -> goes(level, wielder, data, each, now));
            Vec3 at = flower.position();
            double wide = flower.radius() * 0.4;
            SpiritSenses.particles(level, Sakanade.SCENT, at.x, at.y + 1.5, at.z, 40, wide, 1.0, wide, 0.0);
        }
    }

    /** The key in Bankai, and its call: a flower about him, in place of any other. */
    static void raise(ServerLevel level, Player wielder, SoulData data) {
        data.bloom = new Bloom();
        data.bloom.flower = TreasureFlower.about(level, wielder, (float) BleachConfig.get(BleachConfig.SAKANADE_MIST_RADIUS));
        SpiritSenses.play(wielder, SoundEvents.BIG_DRIPLEAF_TILT_UP, SoundSource.PLAYERS, 2.5F, 0.5F, false);
        SpiritSenses.play(wielder, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2.0F, 0.7F, false);
    }

    /** The Technique key in Bankai: he has it open where he stands. */
    static void press(ServerLevel level, Player wielder, SoulData data, long now) {
        data.artReadyAt = now + 20L * BleachConfig.get(BleachConfig.SAKANADE_FLOWER_WAIT_SECONDS);
        wilts(wielder, data, null);
        raise(level, wielder, data);
        wielder.swing(InteractionHand.MAIN_HAND, true);
    }

    /** The flower is no more, nor is what its mist did, and he is told why. */
    static void wilts(Player wielder, SoulData data, @Nullable String why) {
        TreasureFlower flower = data.bloom == null ? null : data.bloom.flower;
        if (flower == null) {
            return;
        }
        data.bloom.in.stream().filter(Fusagari::misted).forEach(each -> each.removeEffect(ModEffects.INVERTED));
        data.bloom.flower = null;
        data.bloom.in = List.of();
        if (flower.level() instanceof ServerLevel level) {
            Vec3 at = flower.position();
            SpiritSenses.particles(level, ParticleTypes.CHERRY_LEAVES, at.x, at.y + 1.5, at.z, 80, 2.0, 0.8, 2.0, 0.1);
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.BIG_DRIPLEAF_TILT_DOWN, SoundSource.PLAYERS, 2.0F, 0.6F, false);
        }
        if (why != null) {
            ShikaiEvents.tell(wielder, why);
        }
    }

    /** The mist has this body, for as long as it is in there. */
    private static void mists(Player wielder, Bloom bloom, LivingEntity each, long now) {
        if (each instanceof Player) {
            each.addEffect(new MobEffectInstance(ModEffects.INVERTED, TURNED, 0, false, false, false), wielder);
        } else if (each instanceof Mob mob) {
            mob.addEffect(new MobEffectInstance(ModEffects.INVERTED, MISTED, 1, false, false, false), wielder);
            LivingEntity after = mob.getTarget();
            if (after != null && !bloom.knowing.containsKey(mob)) {
                KidoSmoke.loseSight(mob, after, now);
            }
        }
    }

    // ---- Friend and foe ----

    /** The one nearest to it of all in the same mist, whom it takes for its foe; null if there is no other. */
    @Nullable
    static LivingEntity fellow(List<LivingEntity> in, Mob mob) {
        return in.stream().filter(each -> each != mob && !each.isPassengerOfSameVehicle(mob))
                .min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
    }

    /** A creature that does not know him goes for its fellow, and strikes it once it is near enough. */
    private static void goes(ServerLevel level, Player wielder, SoulData data, LivingEntity each, long now) {
        Bloom bloom = data.bloom;
        if (!(each instanceof Mob mob) || bloom.knowing.containsKey(mob)) {
            return;
        }
        LivingEntity fellow = fellow(in(data), mob);
        if (fellow == null) {
            return;
        }
        mob.getLookControl().setLookAt(fellow, 30.0F, 30.0F);
        if (!mob.getBoundingBox().inflate(REACH).intersects(fellow.getBoundingBox())) {
            if (!mob.isNoAi()) {
                mob.getNavigation().moveTo(fellow, 1.2);
            }
        } else if (bloom.spent.putIfAbsent(mob, now + BLOW) == null) {
            strikes(level, wielder, data, mob, fellow, BleachConfig.get(BleachConfig.SAKANADE_MIST_BLOW_SHARE));
        }
    }

    /** One blow of a creature at its fellow, with its own strength and so much more of his, in his name. */
    static void strikes(ServerLevel level, Player wielder, SoulData data, Mob mob, LivingEntity fellow, double share) {
        double own = mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? mob.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0.0;
        float harm = ZanpakutoLogic.artDamage(data, share, true)
                + Math.min((float) own, ZanpakutoLogic.artDamage(data, OWN, true));
        mob.swing(InteractionHand.MAIN_HAND, true);
        had = true;
        try {
            BankaiArts.strikeBeside(level, wielder, fellow, Sakanade.KIND, mob.getBoundingBox().getCenter(), harm);
        } finally {
            had = false;
        }
        SpiritSenses.play(fellow, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.8F, 0.8F, false);
    }

    /** A creature in the mist goes for nobody of its own will, but for him when he has just struck it. */
    private static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity next = event.getNewAboutToBeSetTarget();
        if (next != null && event.getEntity() instanceof Mob mob && misted(mob)) {
            Bloom bloom = bloomOf(next);
            if (bloom == null || !bloom.knowing.containsKey(mob)) {
                event.setCanceled(true);
            }
        }
    }

    /** The flower keeps most of what anybody does to him off him, while he is in it. */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Entity from = event.getSource().getEntity();
        Bloom bloom = from == null || from == event.getEntity() ? null : bloomOf(event.getEntity());
        if (bloom != null && bloom.flower.shelters(event.getEntity())) {
            event.setAmount(event.getAmount() * (float) BleachConfig.get(BleachConfig.SAKANADE_FLOWER_SHELTER));
        }
    }

    /** Whom he has struck or cut himself, knows for a moment who he is. */
    private static void onDamaged(LivingDamageEvent.Post event) {
        if (had || !(event.getNewDamage() > 0.0F) || !BakudoEffect.ownBlow(event.getSource()) && !event.getSource().is(Sakanade.DAMAGE)) {
            return;
        }
        Bloom bloom = bloomOf(event.getSource().getEntity());
        if (bloom != null && bloom.in.contains(event.getEntity())) {
            bloom.knowing.put(event.getEntity(), event.getEntity().level().getGameTime() + KNOWS);
        }
    }

    /** The flower that stands for this creature, or null. Server side. */
    @Nullable
    private static Bloom bloomOf(@Nullable Entity wielder) {
        if (!(wielder instanceof Player player) || player.level().isClientSide()) {
            return null;
        }
        Bloom bloom = SoulLogic.get(player).bloom;
        return bloom == null || bloom.flower == null ? null : bloom;
    }
}
