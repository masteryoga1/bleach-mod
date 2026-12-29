package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.entity.RoyalGuard.Person;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.SafeLanding;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What each of the Royal Guard does in a bout besides plain blows. An art's ground is drawn there while it is told, and who
 * is off it as it lands is spared: the names are canon's, but for the mod's own Boiling Spring, Rice Paddle, Rain of Asauchi
 * and Thousand Needles; the shapes, the times and the harm are the mod's own.
 */
public enum RoyalArt {
    /** Kinpika's one flash: he is at the other end of the line before it is seen. */
    TENSHO_ISSEN(Person.KIRINJI, Shape.LINE, 12.0, 1.3, 16, 1, 1.4, 0xF2C14E, ParticleTypes.CRIT, SoundEvents.PLAYER_ATTACK_SWEEP) {
        @Override
        void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            Vec3 from = guard.position();
            if (BakudoEffect.held(guard) || guard.hasEffect(ModEffects.GRITZ)) {
                return;
            }
            for (double far = reach; far >= 2.0; far--) {
                Vec3 spot = SafeLanding.landingSpot(guard, level, from.add(way.scale(far)));
                if (spot != null && Math.abs(spot.y - from.y) <= 1.5 && CeroBeam.inTheOpen(level, guard.getEyePosition(), guard.getBoundingBox().move(spot.subtract(from)))) {
                    FlashStep.effects(level, from);
                    guard.teleportTo(spot.x, spot.y, spot.z);
                    return;
                }
            }
        }
    },
    /** Hot water out of the ground under a soul, which throws it up. */
    BOILING_SPRING(Person.KIRINJI, Shape.SPOT, 16.0, 2.6, 22, 1, 1.0, 0xBFE6F2, ParticleTypes.CLOUD, SoundEvents.GENERIC_SPLASH) {
        @Override
        void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            push(struck, new Vec3(0.0, 0.95, 0.0));
        }
    },
    /** The cage of life: what it takes from the soul in it is hers. */
    INOCHI_NO_ORI(Person.HIKIFUNE, Shape.SPOT, 16.0, 3.0, 26, 1, 0.8, 0x4F9E3A, ParticleTypes.HAPPY_VILLAGER, SoundEvents.CHERRY_WOOD_BREAK) {
        @Override
        void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            weigh(guard, struck, MobEffects.MOVEMENT_SLOWDOWN, 40, 5);
            if (struck != null) {
                guard.heal(guard.getMaxHealth() * 0.02F);
            }
        }
    },
    RICE_PADDLE(Person.HIKIFUNE, Shape.FAN, 5.5, 60.0, 14, 1, 1.2, 0xE8D9A8, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_KNOCKBACK) {
        @Override
        void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            push(struck, way.scale(1.5).add(0.0, 0.45, 0.0));
        }
    },
    /** The blade so keen that nothing it cuts knows of it: no armour and no shield is in its way. */
    SAYAFUSHI(Person.NIMAIYA, Shape.LINE, 9.0, 0.9, 14, 1, 1.0, 0xDCE6F5, ParticleTypes.ENCHANTED_HIT, SoundEvents.TRIDENT_THROW.value()),
    /** Nameless blades out of the sky, four times over, each where the soul stands then. */
    RAIN_OF_ASAUCHI(Person.NIMAIYA, Shape.SPOT, 18.0, 1.7, 18, 4, 0.7, 0x8E99AB, ParticleTypes.CRIT, SoundEvents.TRIDENT_HIT_GROUND),
    /** Needles that sew a soul's shadow to the ground. */
    THOUSAND_NEEDLES(Person.SENJUMARU, Shape.FAN, 14.0, 20.0, 16, 1, 0.9, 0xF0D060, ParticleTypes.END_ROD, SoundEvents.ARROW_SHOOT) {
        @Override
        void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            weigh(guard, struck, MobEffects.MOVEMENT_SLOWDOWN, 60, 2);
        }
    },
    /** A bolt of cloth that wraps the soul it meets, and brings it to her. */
    SHIGARAMI(Person.SENJUMARU, Shape.LINE, 13.0, 1.2, 20, 1, 0.8, 0x8A4FBF, ParticleTypes.WITCH, SoundEvents.WOOL_BREAK) {
        @Override
        void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            if (struck != null) {
                double far = Math.max(0.0, struck.distanceTo(guard) - 2.0);
                push(struck, way.scale(-Math.min(1.8, far * 0.22)).add(0.0, 0.3, 0.0));
                weigh(guard, struck, MobEffects.BLINDNESS, 40, 0);
            }
        }
    },
    /** "Blacken": ink over a soul's name, and with its name half its strength is gone. */
    KUROMEYO(Person.ICHIBE, Shape.FAN, 7.0, 50.0, 18, 1, 0.9, 0x14101C, ParticleTypes.SQUID_INK, SoundEvents.INK_SAC_USE) {
        @Override
        void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            weigh(guard, struck, MobEffects.WEAKNESS, 160, 1);
            weigh(guard, struck, MobEffects.BLINDNESS, 30, 0);
        }
    },
    /** The palm that sends a soul a thousand ri: here, as far as it slides. */
    SENRI_TSUTENSHO(Person.ICHIBE, Shape.LINE, 14.0, 2.0, 22, 1, 1.1, 0xE0B070, ParticleTypes.GUST, SoundEvents.WIND_CHARGE_BURST.value()) {
        @Override
        void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
            push(struck, way.scale(2.2).add(0.0, 0.5, 0.0));
        }
    },
    /** The mausoleum under heaven, all about him: only once half his health is gone. */
    FUTEN_TAISATSURYO(Person.ICHIBE, Shape.ABOUT, 7.5, 7.5, 40, 1, 2.2, 0x3A1030, ParticleTypes.LARGE_SMOKE, SoundEvents.WITHER_BREAK_BLOCK);

    /** The ground an art takes: a line ahead, a fan ahead, a round spot where its foe stood, or a round about the Guard. */
    public enum Shape { LINE, FAN, SPOT, ABOUT }

    /** The ticks between one blow of an art that strikes more than once and the next. */
    static final int EVERY = 14;
    /** How far above or below its ground an art reaches a soul, so that a jump alone clears none. */
    private static final double TALL = 3.0;

    private final Person person;
    private final Shape shape;
    final double reach;
    /** Half a line's width, half a fan's angle in degrees, or a round's radius. */
    private final double width;
    /** The ticks it is told for, and how often it strikes after that. */
    final int tell, times;
    /** What it does, of a plain blow. */
    final double harm;
    private final ParticleOptions drawn, burst;
    final SoundEvent sound;

    RoyalArt(Person person, Shape shape, double reach, double width, int tell, int times, double harm, int colour, ParticleOptions burst, SoundEvent sound) {
        this.person = person;
        this.shape = shape;
        this.reach = reach;
        this.width = width;
        this.tell = tell;
        this.times = times;
        this.harm = harm;
        this.drawn = new DustParticleOptions(Vec3.fromRGB24(colour).toVector3f(), 1.3F);
        this.burst = burst;
        this.sound = sound;
    }

    public static List<RoyalArt> of(Person person) {
        return Arrays.stream(values()).filter(art -> art.person == person).toList();
    }

    public Person person() {
        return person;
    }

    public Shape shape() {
        return shape;
    }

    public int tell() {
        return tell;
    }

    /** Whether he would begin it at a foe this far off, with this share of his health left. */
    boolean suits(double far, float health) {
        return switch (shape) {
            case LINE, SPOT -> far <= reach;
            case FAN -> far <= reach * 0.85;
            case ABOUT -> far <= reach && health <= 0.5F;
        };
    }

    /** What more it does as it lands, to the soul it struck or, if that got away, none. */
    void landed(ServerLevel level, RoyalGuard guard, Vec3 way, @Nullable LivingEntity struck) {
    }

    /** Whether this body is on its ground: from his feet, the way he aims, level and of length 1, and the spot he marked. */
    public boolean strikes(Vec3 from, Vec3 way, Vec3 mark, LivingEntity body) {
        Vec3 off = body.position().subtract(shape == Shape.SPOT ? mark : from);
        double flat = off.horizontalDistance(), ahead = off.x * way.x + off.z * way.z, half = body.getBbWidth() / 2.0;
        return Math.abs(off.y) <= TALL && switch (shape) {
            case LINE -> ahead >= -half && ahead <= reach + half && Math.abs(off.x * way.z - off.z * way.x) <= width + half;
            case FAN -> flat <= half * 2.0 || flat <= reach + half && ahead >= flat * Math.cos(Math.toRadians(width));
            case SPOT, ABOUT -> flat <= width + half;
        };
    }

    /** Draws the edge of its ground. */
    void draw(ServerLevel level, Vec3 from, Vec3 way, Vec3 mark) {
        edge(from, way, mark, at -> level.sendParticles(drawn, at.x, at.y + 0.15, at.z, 1, 0.05, 0.0, 0.05, 0.0));
    }

    /** What is seen as it lands. */
    void burst(ServerLevel level, Vec3 from, Vec3 way, Vec3 mark) {
        edge(from, way, mark, at -> level.sendParticles(burst, at.x, at.y + 0.5, at.z, 1, 0.1, 0.3, 0.1, 0.02));
        Vec3 middle = shape == Shape.SPOT ? mark : shape == Shape.ABOUT ? from : from.add(way.scale(reach * 0.5));
        double spread = shape == Shape.SPOT ? width * 0.4 : reach * 0.25;
        level.sendParticles(burst, middle.x, middle.y + 0.8, middle.z, 24, spread, 0.6, spread, 0.05);
    }

    private void edge(Vec3 from, Vec3 way, Vec3 mark, Consumer<Vec3> point) {
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        switch (shape) {
            case LINE -> {
                for (double far = 1.0; far <= reach; far++) {
                    point.accept(from.add(way.scale(far)).add(side.scale(width)));
                    point.accept(from.add(way.scale(far)).add(side.scale(-width)));
                }
            }
            case FAN -> {
                float open = (float) Math.toRadians(width);
                for (double far = 1.0; far < reach; far++) {
                    point.accept(from.add(way.yRot(open).scale(far)));
                    point.accept(from.add(way.yRot(-open).scale(far)));
                }
                arc(from, way, reach, -open, open, point);
            }
            case SPOT -> arc(mark, way, width, -Mth.PI, Mth.PI, point);
            case ABOUT -> arc(from, way, width, -Mth.PI, Mth.PI, point);
        }
    }

    private static void arc(Vec3 middle, Vec3 way, double radius, float first, float last, Consumer<Vec3> point) {
        float step = (float) (0.8 / radius);
        for (float turn = first; turn < last; turn += step) {
            point.accept(middle.add(way.yRot(turn).scale(radius)));
        }
    }

    private static void push(@Nullable LivingEntity struck, Vec3 with) {
        if (struck != null) {
            struck.setDeltaMovement(with);
            struck.hurtMarked = true;
        }
    }

    private static void weigh(RoyalGuard guard, @Nullable LivingEntity struck, Holder<MobEffect> effect, int ticks, int level) {
        if (struck != null) {
            struck.addEffect(new MobEffectInstance(effect, ticks, level), guard);
        }
    }
}
