package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.entity.XcutionMember.Person;
import io.github.masteryoga1.bleach.soul.SafeLanding;
import java.util.Arrays;
import java.util.List;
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
 * What each of Xcution does with its Fullbring in Yukio's game besides plain blows. What the Fullbrings are is canon's; the
 * single arts, their shapes, times and harm are the mod's own.
 */
public enum XcutionArt implements BoutArt<XcutionMember> {
    /** Both boots into the ground at once, and it jumps. */
    STOMP(Person.JACKIE, Shape.ABOUT, 5.0, 5.0, 18, 1, 1.0, 0x7A5530, mud(), SoundEvents.MACE_SMASH_GROUND) {
        @Override
        public void landed(ServerLevel level, XcutionMember jackie, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, new Vec3(0.0, 0.7, 0.0));
        }
    },
    /** Up, and down on the spot where her foe stood, whatever that is: she may well come down in her own pool. */
    LEAP(Person.JACKIE, Shape.SPOT, 20.0, 3.0, 26, 1, 1.4, 0x7A5530, mud(), SoundEvents.MACE_SMASH_GROUND_HEAVY) {
        private static final double HIGH = 7.0;

        /** Each tick she is so much nearer to it, and on the way up or down between. */
        @Override
        public void told(ServerLevel level, XcutionMember jackie, Vec3 mark, int left) {
            Vec3 at = jackie.position(), to = at.add(mark.subtract(at).scale(1.0 / (left + 1)));
            double way = 1.0 - (double) left / tell(), ground = mark.y;
            if (left > 0) {
                jackie.setPos(to.x, ground + HIGH * 4.0 * way * (1.0 - way), to.z);
            } else {
                Vec3 spot = SafeLanding.landingSpot(jackie, level, mark);
                jackie.setPos(spot == null ? mark : spot);
            }
            jackie.setDeltaMovement(Vec3.ZERO);
            jackie.resetFallDistance();
        }
    },
    /** A boot's worth of mud in the face. */
    MUD_KICK(Person.JACKIE, Shape.FAN, 8.0, 32.0, 14, 1, 0.7, 0x7A5530, mud(), SoundEvents.MUD_BREAK) {
        @Override
        public void landed(ServerLevel level, XcutionMember jackie, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.weigh(jackie, struck, MobEffects.BLINDNESS, 40, 0);
            BoutArt.push(struck, way.scale(0.9).add(0.0, 0.3, 0.0));
        }
    },
    /** The hand of a clock, as long as a street is wide, comes down before him. */
    CLOCK_HAND(Person.GIRIKO, Shape.LINE, 16.0, 1.2, 18, 1, 1.1, 0xE2B647, ParticleTypes.CRIT, SoundEvents.BELL_BLOCK),
    /** Time runs out where a soul stands, three times over. */
    TIME_BOMBS(Person.GIRIKO, Shape.SPOT, 20.0, 2.4, 20, 3, 0.7, 0xE2B647, ParticleTypes.EXPLOSION, SoundEvents.GENERIC_EXPLODE.value()),
    /** Both fists of the body he has paid for with time: he has it only once half his health is gone. */
    TIMES_WEIGHT(Person.GIRIKO, Shape.ABOUT, 6.5, 6.5, 28, 1, 1.7, 0xC98A2B, ParticleTypes.CLOUD, SoundEvents.MACE_SMASH_GROUND_HEAVY) {
        @Override
        public boolean suits(XcutionMember giriko, double far, float health) {
            return super.suits(giriko, far, health) && health <= TimeTellsNoLies.GROWN_AT;
        }

        @Override
        public void landed(ServerLevel level, XcutionMember giriko, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(1.2).add(0.0, 0.5, 0.0));
        }
    };

    private final Person person;
    private final Ground ground;

    XcutionArt(Person person, Shape shape, double reach, double width, int tell, int times, double harm, int colour, ParticleOptions burst, SoundEvent sound) {
        this.person = person;
        this.ground = new Ground(shape, reach, width, tell, times, harm, colour, burst, sound);
    }

    private static ParticleOptions mud() {
        return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState());
    }

    public static List<XcutionArt> of(Person person) {
        return Arrays.stream(values()).filter(art -> art.person == person).toList();
    }

    public Person person() {
        return person;
    }

    @Override
    public Ground ground() {
        return ground;
    }
}
