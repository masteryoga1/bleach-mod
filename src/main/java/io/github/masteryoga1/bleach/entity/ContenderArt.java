package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.RimeEffect;
import io.github.masteryoga1.bleach.soul.WeightEffect;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign.Element;
import javax.annotation.Nullable;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What a {@link Contender} does besides plain blows: a move like one that souls give their own swords, bows, Hollows and
 * Fullbrings, in its own colour, which leaves on whom it strikes what its element does. Theirs strike at once; these are told.
 */
public record ContenderArt(Move move, Element element, Ground ground) implements BoutArt<CupFighter> {
    /** How long what an element leaves lasts: a burn hurts once, a poison once, and a jolt holds for a moment. */
    private static final int BURNS = 30, POISONS = 40, JOLTS = 12, SHADES = 50;
    /** The share of its health that a fighter of light has back as it strikes, and how hard one of the wind throws. */
    private static final float HEALS = 0.03F;
    private static final double THROWS = 0.7;

    /** The moves, by the ground each takes: how far, how wide, how long it is told, how often it strikes, and what it does, of a plain blow. */
    public enum Move {
        // ---- Of a sword ----
        /** A cut that runs on over the ground. */
        WAVE(Shape.LINE, 14.0, 1.5, 22, 1, 1.3, SoundEvents.PLAYER_ATTACK_SWEEP),
        /** Two thin ones, and far. */
        BOLT(Shape.LINE, 22.0, 0.9, 18, 2, 0.75, SoundEvents.TRIDENT_THROW.value()),
        /** All about it. */
        RING(Shape.ABOUT, 4.5, 4.5, 20, 1, 1.2, SoundEvents.PLAYER_ATTACK_STRONG),
        /** Out of the ground, where its foe stands, twice over. */
        PILLAR(Shape.SPOT, 22.0, 2.4, 22, 2, 0.9, SoundEvents.GENERIC_EXPLODE.value()),
        /** It goes with its own blade. */
        DASH(Shape.LINE, 9.0, 1.2, 18, 1, 1.2, SoundEvents.PLAYER_ATTACK_SWEEP),
        /** Up, and down where its foe stood. */
        LEAP(Shape.SPOT, 20.0, 3.0, 26, 1, 1.5, SoundEvents.MACE_SMASH_GROUND),
        // ---- Of a bow ----
        /** Three arrows, one after the other. */
        VOLLEY(Shape.LINE, 24.0, 1.1, 20, 3, 0.6, SoundEvents.CROSSBOW_SHOOT),
        /** They fall out of the sky. */
        RAIN(Shape.SPOT, 24.0, 2.4, 20, 3, 0.75, SoundEvents.ARROW_HIT),
        /** A net, which holds whom it meets. */
        CAGE(Shape.SPOT, 22.0, 2.2, 20, 1, 0.5, SoundEvents.CHAIN_PLACE),
        /** One arrow, as great as a tree. */
        GIANT(Shape.LINE, 26.0, 1.7, 30, 1, 1.8, SoundEvents.TRIDENT_THUNDER.value()),
        // ---- Of a Hollow ----
        /** Three cuts for whoever is close. */
        CLAWS(Shape.FAN, 5.0, 50.0, 17, 3, 0.6, SoundEvents.PLAYER_ATTACK_SWEEP),
        /** A cry that throws whom it meets. */
        ROAR(Shape.FAN, 9.0, 45.0, 20, 1, 0.9, SoundEvents.RAVAGER_ROAR),
        /** A ball that bursts where its foe stands. */
        SPIT(Shape.SPOT, 20.0, 2.6, 20, 1, 1.1, SoundEvents.SLIME_ATTACK),
        /** Bones out of the ground, in a row, and again. */
        SPIKES(Shape.LINE, 15.0, 1.1, 18, 2, 0.8, SoundEvents.EVOKER_FANGS_ATTACK),
        /** All of its weight from above. */
        CRASH(Shape.SPOT, 20.0, 3.2, 26, 1, 1.5, SoundEvents.MACE_SMASH_GROUND_HEAVY),
        BREATH(Shape.FAN, 10.0, 28.0, 20, 2, 0.75, SoundEvents.BLAZE_SHOOT),
        CERO(Shape.LINE, 26.0, 1.6, 28, 1, 1.8, SoundEvents.GENERIC_EXPLODE.value()),
        /** It was there all along. */
        BEHIND(Shape.ABOUT, 20.0, 4.0, 22, 1, 1.1, SoundEvents.PLAYER_ATTACK_STRONG),
        // ---- Of a cherished thing ----
        /** A great fist of light. */
        FIST(Shape.LINE, 12.0, 1.6, 21, 1, 1.3, SoundEvents.PLAYER_ATTACK_KNOCKBACK),
        /** Round and round. */
        SPIN(Shape.ABOUT, 5.0, 5.0, 20, 2, 0.8, SoundEvents.PLAYER_ATTACK_SWEEP),
        /** Four stars, each where its foe is by then. */
        STARS(Shape.SPOT, 24.0, 1.9, 18, 4, 0.55, SoundEvents.AMETHYST_BLOCK_RESONATE),
        /** The ground jumps, and whoever is on it. */
        STOMP(Shape.ABOUT, 5.5, 5.5, 22, 1, 1.1, SoundEvents.MACE_SMASH_GROUND),
        /** Whoever is about comes nearer. */
        MAGNET(Shape.ABOUT, 8.0, 8.0, 30, 1, 0.5, SoundEvents.BEACON_POWER_SELECT);

        private final Shape shape;
        private final double reach, width, harm;
        private final int tell, times;
        private final SoundEvent sound;

        Move(Shape shape, double reach, double width, int tell, int times, double harm, SoundEvent sound) {
            this.shape = shape;
            this.reach = reach;
            this.width = width;
            this.tell = tell;
            this.times = times;
            this.harm = harm;
            this.sound = sound;
        }
    }

    static ContenderArt of(Move move, Element element, int colour) {
        return new ContenderArt(move, element, new Ground(move.shape, move.reach, move.width, move.tell, move.times, move.harm, colour, bursts(element), move.sound));
    }

    /** What is seen where its power strikes. */
    private static ParticleOptions bursts(Element element) {
        return switch (element) {
            case FIRE -> ParticleTypes.FLAME;
            case ICE -> ParticleTypes.SNOWFLAKE;
            case THUNDER -> ParticleTypes.ELECTRIC_SPARK;
            case WIND -> ParticleTypes.CLOUD;
            case STONE -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
            case POISON -> ParticleTypes.ITEM_SLIME;
            case LIGHT -> ParticleTypes.END_ROD;
            case SHADOW -> ParticleTypes.SMOKE;
        };
    }

    @Override
    public void told(ServerLevel level, CupFighter fighter, Vec3 mark, int left) {
        switch (move) {
            case LEAP, CRASH -> BoutArt.leap(level, fighter, mark, left, tell());
            case RAIN, STARS, SPIT -> BoutArt.fall(level, ground.burst(), mark, left);
            case BEHIND -> {
                if (left == tell() - 1) {
                    BoutArt.stepBehind(level, fighter, fighter.stage(), ground.burst(), SoundEvents.ENDERMAN_TELEPORT);
                }
            }
            default -> {
            }
        }
    }

    @Override
    public void landed(ServerLevel level, CupFighter fighter, Vec3 way, @Nullable LivingEntity struck) {
        if (move == Move.DASH) {
            BoutArt.lunge(fighter, way, 1.3);
        }
        if (struck == null) {
            return;
        }
        switch (move) {
            case ROAR, FIST -> BoutArt.push(struck, way.scale(1.2).add(0.0, 0.35, 0.0));
            case STOMP -> BoutArt.push(struck, new Vec3(0.0, 0.7, 0.0));
            case MAGNET -> BoutArt.push(struck, fighter.position().subtract(struck.position()).multiply(0.22, 0.0, 0.22).add(0.0, 0.25, 0.0));
            case CAGE -> BoutArt.weigh(fighter, struck, MobEffects.MOVEMENT_SLOWDOWN, 30, 6);
            default -> {
            }
        }
        touch(fighter, struck);
    }

    /** What the element leaves on whom it strikes. */
    private void touch(CupFighter fighter, LivingEntity struck) {
        switch (element) {
            case FIRE -> struck.setRemainingFireTicks(Math.max(struck.getRemainingFireTicks(), BURNS));
            case ICE -> RimeEffect.lay(struck, 1, fighter);
            case THUNDER -> BoutArt.weigh(fighter, struck, MobEffects.MOVEMENT_SLOWDOWN, JOLTS, 4);
            case WIND -> {
                // What draws one near or up does so without it.
                if (move != Move.MAGNET && move != Move.FIST) {
                    struck.knockback(THROWS, fighter.getX() - struck.getX(), fighter.getZ() - struck.getZ());
                }
            }
            case STONE -> WeightEffect.lay(struck, fighter);
            case POISON -> BoutArt.weigh(fighter, struck, MobEffects.POISON, POISONS, 0);
            case LIGHT -> fighter.heal(fighter.getMaxHealth() * HEALS);
            case SHADOW -> BoutArt.weigh(fighter, struck, ModEffects.SHADE, SHADES, 0);
        }
    }
}
