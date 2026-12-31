package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.entity.RoyalGuard.Person;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.SafeLanding;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What each of the Royal Guard does in a bout besides plain blows. An art's ground is drawn there while it is told, and who
 * is off it as it lands is spared: the names are canon's, but for the mod's own Boiling Spring, Rice Paddle, Rain of Asauchi
 * and Thousand Needles; the shapes, the times and the harm are the mod's own.
 */
public enum RoyalArt implements BoutArt<RoyalGuard> {
    /** Kinpika's one flash: he is at the other end of the line before it is seen. */
    TENSHO_ISSEN(Person.KIRINJI, Shape.LINE, 12.0, 1.3, 16, 1, 1.4, 0xF2C14E, ParticleTypes.CRIT, SoundEvents.PLAYER_ATTACK_SWEEP) {
        @Override
        public void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            Vec3 from = guard.position();
            if (BakudoEffect.held(guard) || guard.hasEffect(ModEffects.GRITZ)) {
                return;
            }
            for (double far = ground().reach(); far >= 2.0; far--) {
                Vec3 spot = SafeLanding.landingSpot(guard, level, from.add(way.scale(far)));
                if (spot != null && Math.abs(spot.y - from.y) <= 1.5 && CeroBeam.inTheOpen(level, guard.getEyePosition(), guard.getBoundingBox().move(spot.subtract(from)))) {
                    FlashStep.effects(level, guard, from, way);
                    guard.teleportTo(spot.x, spot.y, spot.z);
                    return;
                }
            }
        }
    },
    /** Hot water out of the ground under a soul, which throws it up. */
    BOILING_SPRING(Person.KIRINJI, Shape.SPOT, 16.0, 2.6, 22, 1, 1.0, 0xBFE6F2, ParticleTypes.CLOUD, SoundEvents.GENERIC_SPLASH) {
        @Override
        public void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, new Vec3(0.0, 0.95, 0.0));
        }
    },
    /** The cage of life: what it takes from the soul in it is hers. */
    INOCHI_NO_ORI(Person.HIKIFUNE, Shape.SPOT, 16.0, 3.0, 26, 1, 0.8, 0x4F9E3A, ParticleTypes.HAPPY_VILLAGER, SoundEvents.CHERRY_WOOD_BREAK) {
        @Override
        public void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.weigh(guard, struck, MobEffects.MOVEMENT_SLOWDOWN, 40, 5);
            if (struck != null) {
                guard.heal(guard.getMaxHealth() * 0.02F);
            }
        }
    },
    RICE_PADDLE(Person.HIKIFUNE, Shape.FAN, 5.5, 60.0, 18, 1, 1.2, 0xE8D9A8, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_KNOCKBACK) {
        @Override
        public void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(1.5).add(0.0, 0.45, 0.0));
        }
    },
    /** The blade so keen that nothing it cuts knows of it: no armour and no shield is in its way. */
    SAYAFUSHI(Person.NIMAIYA, Shape.LINE, 9.0, 0.9, 14, 1, 1.0, 0xDCE6F5, ParticleTypes.ENCHANTED_HIT, SoundEvents.TRIDENT_THROW.value()),
    /** Nameless blades out of the sky, four times over, each where the soul stands then. */
    RAIN_OF_ASAUCHI(Person.NIMAIYA, Shape.SPOT, 18.0, 1.7, 18, 4, 0.7, 0x8E99AB, ParticleTypes.CRIT, SoundEvents.TRIDENT_HIT_GROUND),
    /** Needles that sew a soul's shadow to the ground. */
    THOUSAND_NEEDLES(Person.SENJUMARU, Shape.FAN, 14.0, 20.0, 16, 1, 0.9, 0xF0D060, ParticleTypes.END_ROD, SoundEvents.ARROW_SHOOT) {
        @Override
        public void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.weigh(guard, struck, MobEffects.MOVEMENT_SLOWDOWN, 60, 2);
        }
    },
    /** A bolt of cloth that wraps the soul it meets, and brings it to her. */
    SHIGARAMI(Person.SENJUMARU, Shape.LINE, 13.0, 1.2, 20, 1, 0.8, 0x8A4FBF, ParticleTypes.WITCH, SoundEvents.WOOL_BREAK) {
        @Override
        public void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            if (struck != null) {
                double far = Math.max(0.0, struck.distanceTo(guard) - 2.0);
                BoutArt.push(struck, way.scale(-Math.min(1.8, far * 0.22)).add(0.0, 0.3, 0.0));
                BoutArt.weigh(guard, struck, MobEffects.BLINDNESS, 40, 0);
            }
        }
    },
    /** "Blacken": ink over a soul's name, and with its name half its strength is gone. */
    KUROMEYO(Person.ICHIBE, Shape.FAN, 7.0, 50.0, 18, 1, 0.9, 0x14101C, ParticleTypes.SQUID_INK, SoundEvents.INK_SAC_USE) {
        @Override
        public void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.weigh(guard, struck, MobEffects.WEAKNESS, 160, 1);
            BoutArt.weigh(guard, struck, MobEffects.BLINDNESS, 30, 0);
        }
    },
    /** The palm that sends a soul a thousand ri: here, as far as it slides. */
    SENRI_TSUTENSHO(Person.ICHIBE, Shape.LINE, 14.0, 2.0, 22, 1, 1.1, 0xE0B070, ParticleTypes.GUST, SoundEvents.WIND_CHARGE_BURST.value()) {
        @Override
        public void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            BoutArt.push(struck, way.scale(2.2).add(0.0, 0.5, 0.0));
        }
    },
    /** The mausoleum under heaven, all about him: only once half his health is gone. */
    FUTEN_TAISATSURYO(Person.ICHIBE, Shape.ABOUT, 7.5, 7.5, 40, 1, 2.2, 0x3A1030, ParticleTypes.LARGE_SMOKE, SoundEvents.WITHER_BREAK_BLOCK) {
        @Override
        public boolean suits(RoyalGuard guard, double far, float health) {
            return super.suits(guard, far, health) && health <= 0.5F;
        }
    };

    private final Person person;
    private final Ground ground;

    RoyalArt(Person person, Shape shape, double reach, double width, int tell, int times, double harm, int colour, ParticleOptions burst, SoundEvent sound) {
        this.person = person;
        this.ground = new Ground(shape, reach, width, tell, times, harm, colour, burst, sound);
    }

    public static List<RoyalArt> of(Person person) {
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
