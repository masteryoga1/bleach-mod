package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.entity.Captain.Person;
import io.github.masteryoga1.bleach.registry.ModEffects;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What each of those who lead the divisions does in a fight in the training hall besides plain blows. Whose sword does what is
 * canon's; the single arts, their shapes, times and harm are the mod's own.
 */
public enum CaptainArt implements BoutArt<Captain> {
    /** Ikkotsu, one fist, and nothing in the way of it stays where it was. */
    IKKOTSU(Person.YAMAMOTO, Shape.FAN, 6.0, 38.0, 22, 1, 1.25, 0xC8B090, ParticleTypes.EXPLOSION, SoundEvents.MACE_SMASH_GROUND_HEAVY) {
        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(1.8).add(0.0, 0.5, 0.0));
        }
    },
    /** Taimatsu, a torch: one sweep of the oldest fire there is. */
    TAIMATSU(Person.YAMAMOTO, Shape.LINE, 20.0, 1.6, 22, 1, 1.1, 0xFF7A20, ParticleTypes.FLAME, SoundEvents.BLAZE_SHOOT) {
        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            burn(struck, 60);
        }
    },
    /** Jōkaku Enjō, a fortress of fire, whose walls close over whoever stands there. */
    JOKAKU_ENJO(Person.YAMAMOTO, Shape.SPOT, 20.0, 3.6, 28, 1, 1.35, 0xFF4A10, ParticleTypes.LAVA, SoundEvents.FIRECHARGE_USE) {
        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            burn(struck, 80);
        }
    },
    /** Suzumebachi's sting. The first leaves a butterfly on the body, and the second in the same place is death: Nigeki Kessatsu. */
    STING(Person.SOI_FON, Shape.LINE, 11.0, 1.0, 14, 1, 0.75, 0xF0C020, ParticleTypes.CRIT, SoundEvents.BEE_STING) {
        /** What the second does, of the first. */
        private static final double SECOND = 2.6;

        @Override
        public double harm(Captain fighter) {
            return super.harm(fighter) * (fighter.style() != null && fighter.style().stung() ? SECOND : 1.0);
        }

        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.lunge(fighter, way, 0.9);
            if (struck != null && fighter.style() != null) {
                fighter.style().sting(level);
            }
        }
    },
    /** She was in front a moment ago. */
    FROM_BEHIND(Person.SOI_FON, Shape.ABOUT, 20.0, 4.0, 20, 1, 0.95, 0xF0F0F0, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_STRONG) {
        @Override
        public void told(ServerLevel level, Captain fighter, Vec3 mark, int left) {
            if (left == tell() - 1) {
                BoutArt.stepBehind(level, fighter, fighter.stage(), ParticleTypes.CLOUD, SoundEvents.BREEZE_JUMP);
            }
        }
    },
    /** Wabisuke touches, and what it touches weighs twice what it did. */
    WABISUKE(Person.KIRA, Shape.FAN, 6.0, 42.0, 16, 2, 0.6, 0x8A93A6, ParticleTypes.DUST_PLUME, SoundEvents.ANVIL_LAND) {
        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            if (struck != null && fighter.style() != null) {
                fighter.style().weigh();
            }
        }
    },
    /** The hook of it waits for a head bowed as if to say sorry. */
    BOWED(Person.KIRA, Shape.LINE, 9.0, 1.1, 24, 1, 1.1, 0x8A93A6, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_CRIT) {
        @Override
        public double harm(Captain fighter) {
            return super.harm(fighter) * (fighter.foe() != null && fighter.foe().hasEffect(ModEffects.WEIGHT) ? 1.35 : 1.0);
        }

        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.lunge(fighter, way, 0.8);
        }
    },
    /** Minazuki, a ray as large as a house, comes down over a soul; and what is in her belly heals. */
    MINAZUKI(Person.UNOHANA, Shape.SPOT, 20.0, 3.4, 26, 1, 0.9, 0x58C070, ParticleTypes.ITEM_SLIME, SoundEvents.PHANTOM_SWOOP) {
        private static final float HEALS = 0.05F;

        @Override
        public void told(ServerLevel level, Captain fighter, Vec3 mark, int left) {
            BoutArt.fall(level, ParticleTypes.HAPPY_VILLAGER, mark, left);
        }

        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            fighter.heal(fighter.getMaxHealth() * HEALS);
            level.sendParticles(ParticleTypes.HEART, fighter.getX(), fighter.getY() + 1.8, fighter.getZ(), 5, 0.4, 0.3, 0.4, 0.0);
        }
    },
    /** One cut by somebody who once did nothing else. */
    FIRST_CUT(Person.UNOHANA, Shape.LINE, 12.0, 1.0, 18, 1, 1.15, 0x901020, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_CRIT) {
        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.lunge(fighter, way, 1.0);
        }
    },
    /** Hajike, Tobiume! Balls of fire off the prongs of her sword. */
    HAJIKE(Person.HINAMORI, Shape.SPOT, 20.0, 2.3, 20, 3, 0.55, 0xFF80A8, ParticleTypes.FLAME, SoundEvents.FIRECHARGE_USE) {
        @Override
        public void told(ServerLevel level, Captain fighter, Vec3 mark, int left) {
            BoutArt.fall(level, ParticleTypes.FLAME, mark, left);
        }
    },
    /** A net of Fushibi laid where nobody sees it, and one spark: her own three spells made one. */
    HIDDEN_NET(Person.HINAMORI, Shape.SPOT, 20.0, 4.4, 32, 1, 1.25, 0xFFB060, ParticleTypes.LAVA, SoundEvents.GENERIC_EXPLODE.value()) {
        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            burn(struck, 60);
        }
    },
    /** Chire, Senbonzakura: a thousand petals with edges like blades. */
    CHIRE(Person.BYAKUYA, Shape.SPOT, 20.0, 3.2, 20, 3, 0.55, 0xF7A8C8, ParticleTypes.CHERRY_LEAVES, SoundEvents.CHERRY_LEAVES_BREAK) {
        @Override
        public void told(ServerLevel level, Captain fighter, Vec3 mark, int left) {
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, mark.x, mark.y + 1.6, mark.z, 10, 1.6, 0.8, 1.6, 0.02);
        }
    },
    /** Hadō 4, Byakurai, from one finger, and no word before it. */
    BYAKURAI(Person.BYAKUYA, Shape.LINE, 24.0, 0.7, 14, 1, 0.95, 0xBFE4FF, ParticleTypes.ELECTRIC_SPARK, SoundEvents.LIGHTNING_BOLT_IMPACT),
    /** Tenken: a giant's sword out of nowhere comes down as his own does. */
    TENKEN(Person.KOMAMURA, Shape.SPOT, 20.0, 3.6, 28, 1, 1.45, 0xB08850, stone(), SoundEvents.MACE_SMASH_GROUND_HEAVY) {
        @Override
        public void told(ServerLevel level, Captain fighter, Vec3 mark, int left) {
            BoutArt.fall(level, stone(), mark, left);
        }

        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, new Vec3(0.0, 0.8, 0.0));
        }
    },
    /** And a giant's fist, as long as he is tall. */
    GIANTS_FIST(Person.KOMAMURA, Shape.LINE, 13.0, 2.0, 24, 1, 1.15, 0xB08850, stone(), SoundEvents.IRON_GOLEM_ATTACK) {
        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(1.7).add(0.0, 0.4, 0.0));
        }
    },
    /** Bushōgoma, spinning tops: he turns, and the wind turns with him. */
    BUSHOGOMA(Person.KYORAKU, Shape.LINE, 18.0, 1.8, 20, 2, 0.6, 0x90A8D8, ParticleTypes.CLOUD, SoundEvents.BREEZE_SHOOT) {
        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(0.8).add(0.0, 0.3, 0.0));
        }
    },
    /** Takaoni, the high demon: whoever is higher wins, and he is always higher. */
    TAKAONI(Person.KYORAKU, Shape.SPOT, 20.0, 2.9, 26, 1, 1.3, 0xD080B0, ParticleTypes.EXPLOSION, SoundEvents.MACE_SMASH_GROUND) {
        @Override
        public void told(ServerLevel level, Captain fighter, Vec3 mark, int left) {
            BoutArt.leap(level, fighter, mark, left, tell());
        }
    },
    /** Kageoni, the shadow demon: who steps on whose shadow? He comes up out of it. */
    KAGEONI(Person.KYORAKU, Shape.ABOUT, 20.0, 4.0, 22, 1, 1.0, 0x302838, ParticleTypes.SQUID_INK, SoundEvents.PLAYER_ATTACK_STRONG) {
        @Override
        public void told(ServerLevel level, Captain fighter, Vec3 mark, int left) {
            if (left == tell() - 1) {
                BoutArt.stepBehind(level, fighter, fighter.stage(), ParticleTypes.SQUID_INK, SoundEvents.SCULK_BLOCK_CHARGE);
            }
        }
    },
    /** Kazeshini, thrown on its chain, and back again. */
    KAZESHINI(Person.HISAGI, Shape.LINE, 18.0, 1.0, 16, 2, 0.65, 0x70787C, ParticleTypes.SWEEP_ATTACK, SoundEvents.TRIDENT_THROW.value()),
    /** Both blades whirled round his head until it sounds like wind. */
    REAPING(Person.HISAGI, Shape.ABOUT, 6.0, 6.0, 20, 2, 0.6, 0x70787C, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_SWEEP),
    /** Hyōrinmaru: the dragon goes where the sword points, and what it touches freezes. */
    HYORINMARU(Person.HITSUGAYA, Shape.LINE, 22.0, 1.6, 22, 1, 1.05, 0xA9D8EE, ParticleTypes.SNOWFLAKE, SoundEvents.PLAYER_HURT_FREEZE) {
        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.weigh(fighter, struck, ModEffects.RIME, 100, 1);
        }
    },
    /** Rokui Hyōketsujin: a snowflake on the ground, and a pillar of ice on whoever steps in it. */
    ROKUI_HYOKETSUJIN(Person.HITSUGAYA, Shape.SPOT, 20.0, 2.6, 22, 1, 0.75, 0xDDF1FA, ice(), SoundEvents.GLASS_BREAK) {
        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.weigh(fighter, struck, MobEffects.MOVEMENT_SLOWDOWN, 40, 9);
        }
    },
    /** One swing. No name, no art, and half the hall is gone. */
    SWING(Person.ZARAKI, Shape.LINE, 16.0, 1.5, 24, 1, 1.35, 0xF6E04A, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_CRIT) {
        @Override
        public double harm(Captain fighter) {
            return super.harm(fighter) * fun(fighter);
        }
    },
    /** He laughs, and comes on. */
    HACKING(Person.ZARAKI, Shape.FAN, 6.5, 50.0, 14, 3, 0.55, 0xF6E04A, ParticleTypes.CRIT, SoundEvents.PLAYER_ATTACK_SWEEP) {
        @Override
        public double harm(Captain fighter) {
            return super.harm(fighter) * fun(fighter);
        }

        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.lunge(fighter, way, 0.5);
        }
    },
    /** Kakimushire, Ashisogi Jizō: what it cuts hears nothing more from the head. */
    KAKIMUSHIRE(Person.MAYURI, Shape.FAN, 6.0, 42.0, 18, 1, 0.7, 0x9A5FC0, ParticleTypes.WITCH, SoundEvents.PLAYER_ATTACK_SWEEP) {
        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.weigh(fighter, struck, ModEffects.NUMB_LEGS, 80, 0);
        }
    },
    /** Something out of a bottle. He would like to know what it does. */
    BOTTLE(Person.MAYURI, Shape.SPOT, 20.0, 3.2, 22, 1, 0.65, 0x80C030, ParticleTypes.ITEM_SLIME, SoundEvents.SPLASH_POTION_BREAK) {
        @Override
        public void told(ServerLevel level, Captain fighter, Vec3 mark, int left) {
            BoutArt.fall(level, ParticleTypes.ITEM_SLIME, mark, left);
        }

        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.weigh(fighter, struck, MobEffects.POISON, 80, 1);
        }
    },
    /** Sōgyo no Kotowari's two blades, one and then the other. */
    TWIN_FISH(Person.UKITAKE, Shape.FAN, 6.5, 45.0, 16, 2, 0.6, 0x60B0D8, ParticleTypes.SPLASH, SoundEvents.PLAYER_ATTACK_SWEEP),
    /** What one of them took in goes along the cord, and out of the other, faster. */
    GIVEN_BACK(Person.UKITAKE, Shape.LINE, 22.0, 1.3, 20, 1, 0.9, 0x60B0D8, ParticleTypes.ELECTRIC_SPARK, SoundEvents.BREEZE_SHOOT) {
        /** What he does with something of the soul's own in it. */
        private static final double CAUGHT = 1.7;

        @Override
        public double harm(Captain fighter) {
            return super.harm(fighter) * (fighter.style() != null && fighter.style().caught() ? CAUGHT : 1.0);
        }

        @Override
        public void landed(ServerLevel level, Captain fighter, Vec3 way, @Nullable LivingEntity struck) {
            if (fighter.style() != null) {
                fighter.style().givesBack();
            }
        }
    };

    private final Person person;
    private final Ground ground;

    CaptainArt(Person person, Shape shape, double reach, double width, int tell, int times, double harm, int colour, ParticleOptions burst, SoundEvent sound) {
        this.person = person;
        this.ground = new Ground(shape, reach, width, tell, times, harm, colour, burst, sound);
    }

    private static ParticleOptions chips(Block block) {
        return new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState());
    }

    private static ParticleOptions stone() {
        return chips(Blocks.STONE);
    }

    private static ParticleOptions ice() {
        return chips(Blocks.PACKED_ICE);
    }

    private static void burn(@Nullable LivingEntity struck, int ticks) {
        if (struck != null) {
            struck.igniteForTicks(ticks);
        }
    }

    /** The more Zaraki bleeds the better he likes it, and the harder he strikes. */
    private static double fun(Captain fighter) {
        return 1.0 + 0.35 * (1.0 - fighter.getHealth() / fighter.getMaxHealth());
    }

    /** What this one does. */
    public static List<CaptainArt> of(Person person) {
        return Arrays.stream(values()).filter(art -> art.person == person).toList();
    }

    /** Whose it is. */
    public Person person() {
        return person;
    }

    @Override
    public Ground ground() {
        return ground;
    }
}
