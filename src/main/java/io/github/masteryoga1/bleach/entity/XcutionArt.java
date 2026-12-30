package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.entity.XcutionMember.Person;
import io.github.masteryoga1.bleach.registry.ModEffects;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What each of Xcution does with its Fullbring in Yukio's game besides plain blows. What the Fullbrings are is canon's; the
 * single arts, their shapes, times and harm are the mod's own.
 */
public enum XcutionArt implements BoutArt<XcutionMember> {
    /** Both boots into the ground at once, and it jumps. */
    STOMP(Person.JACKIE, Shape.ABOUT, 5.0, 5.0, 18, 1, 1.0, 0x7A5530, chips(Blocks.MUD), SoundEvents.MACE_SMASH_GROUND) {
        @Override
        public void landed(ServerLevel level, XcutionMember jackie, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, new Vec3(0.0, 0.7, 0.0));
        }
    },
    /** Up, and down on the spot where her foe stood, whatever that is: she may well come down in her own pool. */
    LEAP(Person.JACKIE, Shape.SPOT, 20.0, 3.0, 26, 1, 1.4, 0x7A5530, chips(Blocks.MUD), SoundEvents.MACE_SMASH_GROUND_HEAVY) {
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
    MUD_KICK(Person.JACKIE, Shape.FAN, 8.0, 32.0, 14, 1, 0.7, 0x7A5530, chips(Blocks.MUD), SoundEvents.MUD_BREAK) {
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
    },
    /** A heart stamped on a soul: it is cute now, and as small as a doll. */
    LOVE_GUN(Person.RIRUKA, Shape.LINE, 20.0, 0.9, 16, 1, 0.5, 0xFF7FB6, ParticleTypes.HEART, SoundEvents.NOTE_BLOCK_CHIME.value()) {
        @Override
        public void landed(ServerLevel level, XcutionMember riruka, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.weigh(riruka, struck, ModEffects.DOLL, 100, 0);
        }
    },
    /** Everything out of the toy chest at once, three times over, on where a soul stands. */
    TOY_RAIN(Person.RIRUKA, Shape.SPOT, 20.0, 2.4, 20, 3, 0.65, 0xFF7FB6, chips(Blocks.PINK_WOOL), SoundEvents.WOOL_BREAK) {
        @Override
        public void told(ServerLevel level, XcutionMember riruka, Vec3 mark, int left) {
            BoutArt.fall(level, chips(left % 2 == 0 ? Blocks.PINK_WOOL : Blocks.YELLOW_WOOL), mark, left);
        }
    },
    /** The paw of a plush as big as a house, all about her. */
    PLUSH_PAW(Person.RIRUKA, Shape.ABOUT, 5.0, 5.0, 20, 1, 1.0, 0xFFB7D5, ParticleTypes.POOF, SoundEvents.WOOL_FALL) {
        @Override
        public void landed(ServerLevel level, XcutionMember riruka, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(1.6).add(0.0, 0.45, 0.0));
        }
    },
    /** The beam of a ship at the bottom of the screen. */
    LASER(Person.YUKIO, Shape.LINE, 26.0, 1.0, 18, 1, 1.1, 0x5CF29A, ParticleTypes.ELECTRIC_SPARK, SoundEvents.BEACON_POWER_SELECT),
    /** Blocks that fall into their places, whoever stands there. */
    BLOCK_DROP(Person.YUKIO, Shape.SPOT, 24.0, 2.2, 18, 3, 0.7, 0x54C8F0, chips(Blocks.LIGHT_BLUE_CONCRETE), SoundEvents.NOTE_BLOCK_BIT.value()) {
        @Override
        public void told(ServerLevel level, XcutionMember yukio, Vec3 mark, int left) {
            BoutArt.fall(level, chips(Blocks.LIGHT_BLUE_CONCRETE), mark, left);
        }
    },
    /** He presses the button, and a soul stands there as he left it. */
    PAUSE(Person.YUKIO, Shape.FAN, 11.0, 38.0, 18, 1, 0.4, 0xE8E8F0, ParticleTypes.END_ROD, SoundEvents.NOTE_BLOCK_BIT.value()) {
        @Override
        public void landed(ServerLevel level, XcutionMember yukio, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.weigh(yukio, struck, MobEffects.MOVEMENT_SLOWDOWN, 35, 9);
        }
    },
    /** A punch worth what three reels say ({@link JackpotKnuckle}). */
    JACKPOT(Person.MOE, Shape.FAN, 6.0, 45.0, 22, 1, 1.0, 0xF2C14E, chips(Blocks.GOLD_BLOCK), SoundEvents.PLAYER_ATTACK_CRIT) {
        @Override
        public void told(ServerLevel level, XcutionMember moe, Vec3 mark, int left) {
            if (left == tell() - 1 && moe.style() instanceof JackpotKnuckle luck) {
                luck.spin();
            }
        }

        @Override
        public double harm(XcutionMember moe) {
            return moe.style() instanceof JackpotKnuckle luck ? luck.worth() : super.harm(moe);
        }

        @Override
        public void landed(ServerLevel level, XcutionMember moe, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(harm(moe)).add(0.0, 0.35, 0.0));
        }
    },
    /** All that the machine holds, on a soul's head. */
    COIN_SHOWER(Person.MOE, Shape.SPOT, 20.0, 2.4, 20, 3, 0.6, 0xF2C14E, chips(Blocks.GOLD_BLOCK), SoundEvents.CHAIN_PLACE) {
        @Override
        public void told(ServerLevel level, XcutionMember moe, Vec3 mark, int left) {
            BoutArt.fall(level, chips(Blocks.GOLD_BLOCK), mark, left);
        }
    },
    /** A die as high as he is, bowled down the table. */
    DICE_ROLL(Person.MOE, Shape.LINE, 16.0, 1.5, 20, 1, 1.0, 0xF4F4F4, chips(Blocks.WHITE_CONCRETE), SoundEvents.STONE_FALL),
    /** His bookmark is a blade, and whom it cuts has known him for years ({@link BookOfTheEnd}). */
    BOOKMARK(Person.TSUKISHIMA, Shape.LINE, 13.0, 1.1, 18, 1, 0.6, 0x8FE0A8, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_SWEEP) {
        @Override
        public boolean suits(XcutionMember tsukishima, double far, float health) {
            return super.suits(tsukishima, far, health) && tsukishima.style() instanceof BookOfTheEnd book && book.befriends();
        }

        @Override
        public void landed(ServerLevel level, XcutionMember tsukishima, Vec3 way, @Nullable LivingEntity struck) {
            if (struck != null && tsukishima.style() instanceof BookOfTheEnd book) {
                book.befriend(struck);
            }
        }
    },
    /** Three cuts, each by one who has seen a soul take this very step before. */
    THREE_PAGES(Person.TSUKISHIMA, Shape.FAN, 7.0, 40.0, 16, 3, 0.55, 0x8FE0A8, ParticleTypes.SWEEP_ATTACK, SoundEvents.BOOK_PAGE_TURN),
    /** He was here long ago, and cut the ground: here, and all about it. */
    CUT_LONG_AGO(Person.TSUKISHIMA, Shape.SPOT, 20.0, 1.8, 20, 1, 0.6, 0x8FE0A8, ParticleTypes.HAPPY_VILLAGER, SoundEvents.PLAYER_ATTACK_SWEEP) {
        @Override
        public void told(ServerLevel level, XcutionMember tsukishima, Vec3 mark, int left) {
            if (left == 0 && tsukishima.style() instanceof BookOfTheEnd book) {
                book.lay(mark);
            }
        }
    },
    /** He was behind a soul all along. */
    BEHIND_YOU(Person.TSUKISHIMA, Shape.ABOUT, 20.0, 4.0, 22, 1, 1.0, 0x8FE0A8, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_STRONG) {
        private static final double BEHIND = 2.2;

        @Override
        public void told(ServerLevel level, XcutionMember tsukishima, Vec3 mark, int left) {
            Player foe = tsukishima.foe();
            if (left != tell() - 1 || foe == null) {
                return;
            }
            Vec3 at = foe.position().subtract(Vec3.directionFromRotation(0.0F, foe.getYRot()).scale(BEHIND));
            Vec3 spot = tsukishima.stage() != null && !tsukishima.stage().room().deflate(1.0, 0.0, 1.0).contains(at.add(0.0, 0.5, 0.0)) ? null
                    : SafeLanding.landingSpot(tsukishima, level, at);
            if (spot != null && spot.distanceTo(foe.position()) < 2.0 * BEHIND) {
                level.sendParticles(BookOfTheEnd.GREEN, tsukishima.getX(), tsukishima.getY() + 1.0, tsukishima.getZ(), 24, 0.3, 0.8, 0.3, 0.0);
                tsukishima.setPos(spot);
                level.sendParticles(BookOfTheEnd.GREEN, spot.x, spot.y + 1.0, spot.z, 24, 0.3, 0.8, 0.3, 0.0);
                level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 2.0F, 0.7F);
            }
        }
    },
    /** The great sword the cross has become, from one side to the other. */
    GREAT_SWORD(Person.GINJO, Shape.FAN, 7.0, 55.0, 16, 1, 1.0, 0xD8E27A, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_SWEEP) {
        @Override
        public void landed(ServerLevel level, XcutionMember ginjo, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(1.0).add(0.0, 0.35, 0.0));
        }
    },
    /** Round and round with it, at arm's length. */
    SCAFFOLD_SPIN(Person.GINJO, Shape.ABOUT, 5.5, 5.0, 18, 2, 0.75, 0xD8E27A, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_STRONG),
    /** Thrown, and it comes back to him. */
    THROWN_CROSS(Person.GINJO, Shape.LINE, 18.0, 1.2, 18, 2, 0.7, 0xD8E27A, ParticleTypes.CRIT, SoundEvents.TRIDENT_THROW.value()),
    /** The Hollow in him, out of the hilt of his sword: a Cero on where a soul stands, three times over. */
    SCAFFOLD_CERO(Person.GINJO, Shape.SPOT, 24.0, 2.6, 20, 3, 0.7, 0xE0304A, ParticleTypes.EXPLOSION, SoundEvents.GENERIC_EXPLODE.value()),
    /** The Shinigami in him: a Getsuga Tenshō, once he has called on his Bankai. */
    SCAFFOLD_GETSUGA(Person.GINJO, Shape.LINE, 28.0, 1.7, 22, 1, 1.4, 0x9C1C2E, ParticleTypes.LARGE_SMOKE, SoundEvents.WITHER_SHOOT) {
        @Override
        public boolean suits(XcutionMember ginjo, double far, float health) {
            return super.suits(ginjo, far, health) && ginjo.style() instanceof CrossOfScaffold cross && cross.inBankai();
        }
    };

    private final Person person;
    private final Ground ground;

    XcutionArt(Person person, Shape shape, double reach, double width, int tell, int times, double harm, int colour, ParticleOptions burst, SoundEvent sound) {
        this.person = person;
        this.ground = new Ground(shape, reach, width, tell, times, harm, colour, burst, sound);
    }

    private static ParticleOptions chips(Block of) {
        return new BlockParticleOption(ParticleTypes.BLOCK, of.defaultBlockState());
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
