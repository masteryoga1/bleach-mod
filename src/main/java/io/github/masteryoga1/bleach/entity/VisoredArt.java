package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.entity.VisoredMember.Person;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.HollowCero;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What each of the Visored does in a fight on their stage besides plain blows, and what all of them do in their masks. Whose
 * sword does what is canon's; the single arts, their shapes, times and harm are the mod's own.
 */
public enum VisoredArt implements BoutArt<VisoredMember> {
    /** The scent of Sakanade: whoever breathes it in has everything the wrong way round. */
    SCENT(Person.SHINJI, Shape.FAN, 9.0, 40.0, 18, 1, 0.35, 0xF0A8D0, ParticleTypes.CHERRY_LEAVES, SoundEvents.BREEZE_INHALE) {
        @Override
        public void landed(ServerLevel level, VisoredMember shinji, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.weigh(shinji, struck, ModEffects.INVERTED, 90, 0);
        }
    },
    /** Ahead is behind: he was never where a soul saw him. */
    WRONG_SIDE(Person.SHINJI, Shape.ABOUT, 20.0, 4.0, 22, 1, 1.0, 0xF0A8D0, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_STRONG) {
        @Override
        public void told(ServerLevel level, VisoredMember shinji, Vec3 mark, int left) {
            if (left == tell() - 1) {
                BoutArt.stepBehind(level, shinji, shinji.stage(), ParticleTypes.CHERRY_LEAVES, SoundEvents.BREEZE_JUMP);
            }
        }
    },
    /** Kubikiri Orochi, a saw as long as she is, there and back. */
    SAW(Person.HIYORI, Shape.FAN, 7.0, 45.0, 16, 2, 0.65, 0xE8A040, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_SWEEP),
    /** Her sandal, in the face. */
    SANDAL(Person.HIYORI, Shape.LINE, 18.0, 0.8, 12, 1, 0.6, 0xE8A040, ParticleTypes.CRIT, SoundEvents.PLAYER_ATTACK_KNOCKBACK) {
        @Override
        public void landed(ServerLevel level, VisoredMember hiyori, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(1.1).add(0.0, 0.4, 0.0));
        }
    },
    /** Tengumaru, a club with thorns as high as a house, comes down where a soul stands. */
    TENGUMARU(Person.LOVE, Shape.SPOT, 18.0, 3.2, 26, 1, 1.4, 0x9A8050, chips(), SoundEvents.MACE_SMASH_GROUND_HEAVY) {
        @Override
        public void landed(ServerLevel level, VisoredMember love, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, new Vec3(0.0, 0.8, 0.0));
        }
    },
    /** Hifuki no Kozuchi: the club is all fire, and he swings it round. */
    FIRE_HAMMER(Person.LOVE, Shape.ABOUT, 6.0, 6.0, 24, 1, 1.2, 0xFF7A20, ParticleTypes.FLAME, SoundEvents.BLAZE_SHOOT) {
        @Override
        public void landed(ServerLevel level, VisoredMember love, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(1.2).add(0.0, 0.4, 0.0));
        }
    },
    /** Kinshara, a golden whip, and whom it catches it pulls to him. */
    WHIP(Person.ROSE, Shape.LINE, 16.0, 1.0, 16, 1, 0.8, 0xF6D24A, ParticleTypes.NOTE, SoundEvents.NOTE_BLOCK_HARP.value()) {
        @Override
        public void landed(ServerLevel level, VisoredMember rose, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(-1.3).add(0.0, 0.35, 0.0));
        }
    },
    /** Izayoibara: one note on the whip, and the flower at its end bursts, three times over. */
    IZAYOIBARA(Person.ROSE, Shape.SPOT, 20.0, 2.4, 20, 3, 0.65, 0xF6D24A, ParticleTypes.EXPLOSION, SoundEvents.NOTE_BLOCK_CHIME.value()) {
        @Override
        public void told(ServerLevel level, VisoredMember rose, Vec3 mark, int left) {
            BoutArt.fall(level, ParticleTypes.NOTE, mark, left);
        }
    },
    /** Haguro Tonbo, a spear with a dragonfly's reach: three thrusts, one after another. */
    THRUSTS(Person.LISA, Shape.LINE, 13.0, 0.9, 14, 3, 0.55, 0x7FC8D8, ParticleTypes.CRIT, SoundEvents.TRIDENT_THROW.value()),
    /** And its flat, as one hits a ball. */
    HOME_RUN(Person.LISA, Shape.FAN, 8.0, 48.0, 18, 1, 0.95, 0x7FC8D8, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_KNOCKBACK) {
        @Override
        public void landed(ServerLevel level, VisoredMember lisa, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(1.5).add(0.0, 0.5, 0.0));
        }
    },
    /** Tachikaze: blades of wind off his knife. */
    WIND_BLADES(Person.KENSEI, Shape.LINE, 20.0, 0.9, 16, 3, 0.55, 0xBFE8D8, ParticleTypes.CLOUD, SoundEvents.BREEZE_SHOOT),
    /** Bakudantsuki: a punch, and what is in the knife goes off with it. */
    BURST_PUNCH(Person.KENSEI, Shape.FAN, 7.0, 32.0, 20, 1, 1.3, 0xBFE8D8, ParticleTypes.EXPLOSION, SoundEvents.GENERIC_EXPLODE.value()) {
        @Override
        public void landed(ServerLevel level, VisoredMember kensei, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(1.4).add(0.0, 0.4, 0.0));
        }
    },
    /** Up, and down on a soul with one foot first, as the heroes on the television do. */
    HERO_KICK(Person.MASHIRO, Shape.SPOT, 20.0, 3.0, 26, 1, 1.3, 0xF07040, ParticleTypes.EXPLOSION, SoundEvents.MACE_SMASH_GROUND) {
        @Override
        public void told(ServerLevel level, VisoredMember mashiro, Vec3 mark, int left) {
            BoutArt.leap(level, mashiro, mark, left, tell());
        }
    },
    /** She is bored, and says so with her fists and feet. */
    TANTRUM(Person.MASHIRO, Shape.ABOUT, 5.0, 5.0, 20, 3, 0.5, 0xF07040, ParticleTypes.CRIT, SoundEvents.PLAYER_ATTACK_WEAK),
    /** Four walls of a barrier shut about whoever stands there. */
    BARRIER(Person.HACHIGEN, Shape.SPOT, 20.0, 2.3, 22, 1, 0.5, 0xF7B8D8, ParticleTypes.END_ROD, SoundEvents.AMETHYST_BLOCK_CHIME) {
        @Override
        public void landed(ServerLevel level, VisoredMember hachigen, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.weigh(hachigen, struck, MobEffects.MOVEMENT_SLOWDOWN, 40, 9);
        }
    },
    /** A Hadō of thunder, off the palm of his hand. */
    THUNDER(Person.HACHIGEN, Shape.LINE, 22.0, 1.2, 20, 1, 1.15, 0xFFE680, ParticleTypes.ELECTRIC_SPARK, SoundEvents.LIGHTNING_BOLT_IMPACT),
    /** A crimson Cero, which all of them have for as long as their masks are on, and at no other time. */
    CERO(null, Shape.LINE, 26.0, 1.3, 22, 1, 1.4, HollowCero.VISORED_CRIMSON, ParticleTypes.EXPLOSION, SoundEvents.WARDEN_SONIC_BOOM) {
        private static final DustParticleOptions GLOW = new DustParticleOptions(Vec3.fromRGB24(HollowCero.VISORED_CRIMSON).toVector3f(), 1.6F);

        @Override
        public boolean suits(VisoredMember member, double far, float health) {
            return member.masked() && super.suits(member, far, health);
        }

        @Override
        public double harm(VisoredMember member) {
            return super.harm(member) * (member.mask() == null ? 1.0 : member.mask().cero());
        }

        /** It gathers before the mask. */
        @Override
        public void told(ServerLevel level, VisoredMember member, Vec3 mark, int left) {
            Vec3 at = member.getEyePosition().add(member.getLookAngle().scale(0.7));
            level.sendParticles(GLOW, at.x, at.y, at.z, 5, 0.12, 0.12, 0.12, 0.0);
            if (left == tell() - 1) {
                level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5F, 0.6F);
            }
        }

        @Override
        public void landed(ServerLevel level, VisoredMember member, Vec3 way, @Nullable LivingEntity struck) {
            Vec3 from = member.getEyePosition().add(way.scale(0.6)), to = from.add(way.scale(ground().reach()));
            Vec3 end = SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, member)).block().getLocation();
            CeroBeam.trace(level, member, new CeroBeam.Shot(from, end, false, false, List.of(), 0), 0.8F, HollowCero.VISORED_CRIMSON, 14);
        }
    };

    @Nullable
    private final Person person;
    private final Ground ground;

    VisoredArt(@Nullable Person person, Shape shape, double reach, double width, int tell, int times, double harm, int colour, ParticleOptions burst,
               SoundEvent sound) {
        this.person = person;
        this.ground = new Ground(shape, reach, width, tell, times, harm, colour, burst, sound);
    }

    private static ParticleOptions chips() {
        return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TERRACOTTA.defaultBlockState());
    }

    /** What this one does: its own arts, and that of the mask. */
    public static List<VisoredArt> of(Person person) {
        return Arrays.stream(values()).filter(art -> art.person == null || art.person == person).toList();
    }

    /** Whose it is, or null for one that all of them have. */
    @Nullable
    public Person person() {
        return person;
    }

    @Override
    public Ground ground() {
        return ground;
    }
}
