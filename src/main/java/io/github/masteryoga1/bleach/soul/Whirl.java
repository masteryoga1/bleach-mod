package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.AaronieroArts;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoBlade;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Nejibana's trident in a soul's own hands. What the Technique key gathers goes out as it is let go: as a wave across his
 * front or, from a wielder who sneaked as it went down, as a thrust where he looks. Both strike as Aaroniero's do
 * ({@link AaronieroArts}), who may hold the same trident at the same time. Its plain blow is whole only at its far end.
 */
public final class Whirl implements SpiritArt {
    static final SpiritArt ART = new Whirl();
    /** Ticks the key is held for a wave and for a thrust: let go sooner, the water only falls. */
    public static final int WAVE_TICKS = 12, THRUST_TICKS = 20;
    /** What each costs, of maximum reiryoku. */
    private static final float WAVE_COST = 0.08F, THRUST_COST = 0.10F;
    /** How far each goes, in blocks: the wave further from a wielder in rain or water. */
    private static final double WAVE_REACH = 6.0, WET_REACH = 8.0, THRUST_REACH = 7.0;
    /** How near the middle of his body a foe's box is inside the trident's head. */
    private static final double NEAR = 2.0;

    private Whirl() {
    }

    /** What either would leave him. */
    private static float left(SoulData data, boolean thrust) {
        return data.reiryoku() - (thrust ? THRUST_COST : WAVE_COST) * data.maxReiryoku();
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return left(data, wielder.isShiftKeyDown()) >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.cast = new Held(wielder.isShiftKeyDown(), now);
    }

    /**
     * What a plain blow of his loses on this body, as a bonus below nothing: a share of it within two blocks of him, and
     * nothing further off or with any other blade. From the middle of his body and not from his eyes, so that a body at a
     * rider's stirrup or at his feet is near; of a giant, to the part he struck.
     */
    public static float lostNear(Player wielder, Entity target, float damage) {
        ItemStack held = wielder.getMainHandItem();
        ZanpakutoBlade blade = ZanpakutoItem.blade(held);
        return target.getBoundingBox().distanceToSqr(wielder.getBoundingBox().getCenter()) <= NEAR * NEAR
                && ZanpakutoLogic.isOwnBlade(held, wielder) && blade.released()
                && ShikaiEvents.spiritOf(wielder, SoulLogic.get(wielder), blade)
                .filter(his -> his.ability() == ZanpakutoSpirit.Ability.WHIRLING_WATER).isPresent()
                ? damage * (float) (BleachConfig.get(BleachConfig.NEJIBANA_NEAR_SHARE) - 1.0) : 0.0F;
    }

    /**
     * The water held while the key is down, for one of the two from the press on. It is paid for as it goes out, and falls
     * for nothing if the key is let go too soon or held too long, or the gather is called off. No blast undoes it.
     */
    record Held(boolean thrust, long begunAt) implements SpiritArt.Cast {
        private int ready() {
            return thrust ? THRUST_TICKS : WAVE_TICKS;
        }

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (now - begunAt >= BleachConfig.get(BleachConfig.GETSUGA_GATHER_FADE_TICKS)) {
                ShikaiEvents.cancelGather(wielder, data);
                ShikaiEvents.tell(wielder, "message.bleach.getsuga.faded");
            }
            if (!data.isGathering()) {
                Cloud.end(data, now, 0);
                return;
            }
            if (now == begunAt + ready()) {
                SpiritSenses.play(wielder, ModSounds.AARONIERO_NEJIBANA.get(), SoundSource.PLAYERS, 1.0F, 1.2F, false);
            }
            // As Aaroniero's: over his hands before a wave, and before a thrust along the line, a block further on each tick.
            Vec3 at = !thrust ? wielder.position().add(0.0, wielder.getBbHeight() + 0.5, 0.0)
                    : CeroBeam.muzzleOf(wielder, 1.0F).add(wielder.getLookAngle().scale((now - begunAt) % THRUST_REACH));
            double spread = thrust ? 0.1 : 0.5;
            SpiritSenses.particles(level, ParticleTypes.FALLING_WATER, at.x, at.y, at.z, 4, spread, 0.1, spread, 0.0);
        }

        @Override
        public void loose(Player wielder, SoulData data, long now) {
            Cloud.end(data, now, 0);
            if (now - begunAt < ready()) {
                return;
            }
            float left = left(data, thrust);
            if (left < ZanpakutoLogic.RESERVE) { // Asked at the press too, but his release drains him meanwhile.
                ShikaiEvents.tell(wielder, ShikaiEvents.GatherResult.TOO_WEAK.messageKey());
                return;
            }
            data.setReiryoku(left);
            data.artReadyAt = now + BleachConfig.get(BleachConfig.NEJIBANA_WAIT_TICKS);
            float harm = Hyorinmaru.harmOf(wielder, data, BleachConfig.get(thrust ? BleachConfig.NEJIBANA_THRUST_SHARE
                    : BleachConfig.NEJIBANA_WAVE_SHARE));
            if (thrust) {
                AaronieroArts.thrust(wielder, CeroBeam.muzzleOf(wielder, 1.0F), wielder.getLookAngle(), THRUST_REACH, harm);
            } else {
                AaronieroArts.wave(wielder, Vec3.directionFromRotation(0.0F, wielder.getYRot()),
                        wielder.isInWaterOrRain() ? WET_REACH : WAVE_REACH, harm, !RimeEffect.inTheHeat(wielder));
            }
        }
    }
}
