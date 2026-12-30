package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.AaronieroArts;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Sōgyo no Kotowari's twin blades. The Technique key raises the left one, for as long as it is held: whatever of reiryoku is
 * shot at him from the front goes into it, and none of it to him, till the five charms on the cord between the two hold all
 * they can. Let go, the right one gives it back, harder and faster than it came. Sneaking as he lets go he keeps it in the
 * charms, for whom his blade next lands on in full. With nothing taken, all that comes of it is a little lightning.
 */
public final class Sogyo implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            BleachMod.id("sogyo_no_kotowari"));
    static final SpiritArt ART = new Sogyo();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, Integer.MAX_VALUE);
    private static final float COST = 0.05F;
    /** The arc before him the left blade takes from, in degrees, as a Kidō shield's is; how far each goes that he gives back. */
    private static final float ARC = 140.0F;
    private static final double REACH = 24.0, SPARK_REACH = 12.0;
    private static final int LIGHTNING = 0x9AD8FF;
    private static final DustParticleOptions WATER = new DustParticleOptions(Vec3.fromRGB24(0x5FA8D8).toVector3f(), 0.9F);

    private Sogyo() {
    }

    static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, Sogyo::onIncomingDamage);
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - COST * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(data.reiryoku() - COST * data.maxReiryoku());
        data.cast = new Raised(now + BleachConfig.get(BleachConfig.SOGYO_HOLD_TICKS), now < data.charmsUntil ? data.charms : 0.0F);
        data.charmsUntil = SoulData.NEVER; // What the charms hold is the blades' again.
        wielder.swing(InteractionHand.OFF_HAND, true);
        SpiritSenses.play(wielder, SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.PLAYERS, 0.7F, 1.6F, false);
    }

    /** The left blade held up until this game time at the most, with so much harm in the charms. */
    record Raised(long until, float taken) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (!data.isGathering()) {
                Cloud.end(data, now, rest());
            } else if (now >= until) {
                loose(wielder, data, now);
            } else if (now % 2L == 0L) {
                // The water stands up before him, brighter with what is in it.
                for (int turn = -60; turn <= 60; turn += 20) {
                    Vec3 way = Vec3.directionFromRotation(0.0F, wielder.getYHeadRot() + turn).scale(1.3);
                    SpiritSenses.particles(level, WATER, wielder.getX() + way.x, wielder.getY() + 1.1, wielder.getZ() + way.z,
                            2, 0.12, 0.5, 0.12, 0.0);
                }
                if (taken > 0.0F) {
                    Vec3 at = wielder.getEyePosition().add(wielder.getLookAngle());
                    SpiritSenses.particles(level, ParticleTypes.ELECTRIC_SPARK, at.x, at.y - 0.4, at.z, 4, 0.5, 0.4, 0.5, 0.1);
                }
            }
        }

        @Override
        public void loose(Player wielder, SoulData data, long now) {
            Cloud.end(data, now, rest());
            if (!(wielder.level() instanceof ServerLevel level)) {
                return;
            }
            if (taken > 0.0F && wielder.isShiftKeyDown()) {
                data.charms = taken;
                data.charmsUntil = now + 20L * BleachConfig.get(BleachConfig.SOGYO_CHARM_SECONDS);
                ShikaiEvents.tell(wielder, Component.translatable("message.bleach.sogyo.kept"));
                SpiritSenses.play(wielder, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 0.8F, false);
                return;
            }
            give(level, wielder, data, taken);
        }

        private static int rest() {
            return BleachConfig.get(BleachConfig.SOGYO_WAIT_TICKS);
        }
    }

    /** The right blade gives this back where he looks, through all in its line; or, with nothing to give, a spark. */
    private static void give(ServerLevel level, Player wielder, SoulData data, float taken) {
        float spark = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.SOGYO_BOLT_SHARE), false);
        float harm = Math.max(spark, taken * (float) BleachConfig.get(BleachConfig.SOGYO_RETURN_SHARE));
        float much = Mth.clamp(taken / most(data), 0.0F, 1.0F), wide = 0.12F + 0.4F * much;
        wielder.swing(InteractionHand.MAIN_HAND, true);
        Vec3 from = CeroBeam.muzzleOf(wielder, 1.0F);
        CeroBeam.Shot shot = CeroBeam.fire(level, wielder, AaronieroArts.standIn(level, from), from, wielder.getLookAngle(),
                new CeroBeam.Spec(harm, taken > 0.0F ? REACH : SPARK_REACH, wide, 0.0F, 0.0F, 0, 0.4F, LIGHTNING, 1, 0, false),
                KIND);
        jagged(level, wielder, shot, wide);
        PowerLooks.flourish(wielder, PowerTint.of(LIGHTNING), 0.4F + 0.5F * much);
        SpiritSenses.play(wielder, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.4F + 0.8F * much,
                1.8F - 0.6F * much, false);
    }

    /** Lightning from the blade to where the shot ended: a few strokes, each a little out of line. */
    private static void jagged(ServerLevel level, Player wielder, CeroBeam.Shot shot, float wide) {
        Vec3 way = shot.to().subtract(shot.from()), last = shot.from();
        int strokes = Math.max(1, Mth.ceil(way.length() / 2.0));
        for (int i = 1; i <= strokes; i++) {
            Vec3 next = shot.from().add(way.scale((double) i / strokes));
            if (i < strokes) {
                next = next.add(level.random.nextGaussian() * 0.35, level.random.nextGaussian() * 0.35,
                        level.random.nextGaussian() * 0.35);
            }
            CeroBeam.trace(level, i == 1 ? wielder : null, new CeroBeam.Shot(last, next, false, false, List.of(), 0), wide,
                    LIGHTNING, 9);
            last = next;
        }
        SpiritSenses.particles(level, ParticleTypes.ELECTRIC_SPARK, last.x, last.y, last.z, 20, 0.3, 0.3, 0.3, 0.3);
    }

    // ---- What it takes ----

    /** The most harm the charms hold: as much as an art of this soul's does, some times over. */
    private static float most(SoulData data) {
        return Math.max(1.0F, ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.SOGYO_HOLD_SHARE), false));
    }

    /**
     * Whether his left blade is up in this one's way, and it is what that takes: of reiryoku or of fire, and shot, not struck
     * by a hand or made of iron ({@link BleachTags#SOLID_SHOTS}, {@link BleachTags#SOLID_BLOWS}, and vanilla's arrows). What passes a Kidō shield passes it.
     */
    static boolean takes(LivingEntity target, DamageSource source) {
        if (!(target instanceof Player wielder) || !(SoulLogic.get(wielder).cast instanceof Raised raised)
                || raised.taken >= most(SoulLogic.get(wielder))) {
            return false;
        }
        return isShot(source) && source.getEntity() != wielder && KidoWard.meets(wielder, source, ARC);
    }

    /** Whether this is of reiryoku or of fire, and shot. */
    public static boolean isShot(DamageSource source) {
        Entity shot = source.getDirectEntity();
        return shot != null && !(shot instanceof LivingEntity) && !shot.getType().is(BleachTags.SOLID_SHOTS)
                && !source.is(BleachTags.SOLID_BLOWS)
                && (!(shot instanceof Projectile) || shot instanceof AbstractHurtingProjectile
                || shot.getType().is(SoulLogic.SPIRITS));
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide() || !takes(event.getEntity(), event.getSource())) {
            return;
        }
        Player wielder = (Player) event.getEntity();
        SoulData data = SoulLogic.get(wielder);
        Raised raised = (Raised) data.cast;
        float room = most(data) - raised.taken, passes = event.getAmount() - room;
        data.cast = new Raised(raised.until, raised.taken + Math.min(room, event.getAmount()));
        SpiritSenses.play(wielder, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.PLAYERS, 0.8F, 1.7F, false);
        if (passes > 0.0F) {
            event.setAmount(passes); // The charms are full, and the rest comes through.
        } else {
            event.setCanceled(true);
        }
    }

    /** A full blow of his blade lands on this body, with something in the charms: it gets all of it. */
    public static void struck(ServerLevel level, Player wielder, LivingEntity on, long now) {
        SoulData data = SoulLogic.get(wielder);
        if (now >= data.charmsUntil || wielder.getAttackStrengthScale(0.5F) <= SpiritArts.FULL_SWING
                || !ShikaiEvents.wields(wielder, ZanpakutoSpirit.Ability.TWIN_BLADES)) {
            return;
        }
        data.charmsUntil = SoulData.NEVER;
        int before = on.invulnerableTime;
        on.invulnerableTime = 0;
        if (!BankaiArts.strike(level, wielder, on, KIND, wielder.getEyePosition(),
                data.charms * (float) BleachConfig.get(BleachConfig.SOGYO_RETURN_SHARE))) {
            on.invulnerableTime = before;
        }
        Vec3 at = on.getBoundingBox().getCenter();
        SpiritSenses.particles(level, ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 40, 0.4, 0.6, 0.4, 0.4);
        SpiritSenses.play(on, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.8F, 1.6F, false);
    }
}
