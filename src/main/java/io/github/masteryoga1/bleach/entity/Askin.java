package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.DoseEffect;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Askin Nakk Le Vaar, Sternritter "D", The Deathdealing: he says how much of a thing kills. His Gift, which is poison, harms
 * little by itself, but each touch of it is a step of {@link DoseEffect}, until healing itself is poison. And what does not
 * kill him he gets used to ({@link #learn}): the same blow over and over does less and less to him, and in the end nothing,
 * until he has been struck another way or let be a while.
 */
public class Askin extends Sternritter {
    public static final Art BALL = new Art("gift_ball", Pose.POINT, 18, 3, 11, 10, 28),
            POOL = new Art("gift_bad", Pose.GROUND, 22, 10, 34),
            RING = new Art("gift_ring", Pose.SWING, 30, 10, 30),
            CLOUD = new Art("gift_cloud", Pose.LIFT, 15, 10, 26),
            DELUXE = new Art("gift_ball_deluxe", Pose.SPREAD, 40, 20, 50);
    private static final List<Art> ARTS = List.of(RELEASE, BALL, POOL, RING, CLOUD, DELUXE);
    private static final ResourceKey<DamageType> GIFT = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_deathdealing"));
    private static final ParticleOptions VIOLET = new DustParticleOptions(Vec3.fromRGB24(0xC85AC8).toVector3f(), 1.3F);
    /** What each deals of his blow: a ball that bursts, the ring that closes, the cloud about him. */
    private static final double BURST = 0.5, CLOSES = 1.6, PUFF = 0.6;
    public static final double BURST_REACH = 2.2, POOL_REACH = 4.5, RING_REACH = 1.3, CLOUD_REACH = 3.8, DELUXE_REACH = 10.0;
    private static final double POOL_HIGH = 2.2;
    /** How long a pool lies there and the great ball stands, and the ticks between one step of the dose and the next in each. */
    public static final int POOL_TICKS = 160, DELUXE_TICKS = 240;
    private static final int POOL_EACH = 20, DELUXE_EACH = 30;
    /** What it takes to break the great ball, of his health, struck off him since it came. */
    private static final float DELUXE_BREAKS = 0.08F;
    /** How long who is caught in the ring's closing sees nothing, and for how long before that its place is fixed. */
    private static final int BLINDED = 60, RING_LOCK = 9;
    private static final int POOL_WAIT = 200, RING_WAIT = 120, DELUXE_WAIT = 460;
    /**
     * How often he must be struck the same way until it does nothing to him at all; how much of that another way takes off
     * him, and the ticks without it after which it is one less.
     */
    public static final int USED_TO_IT = 10;
    private static final int UNLEARNS = 3, FORGETS = 30;
    /** One way of striking counts once in so many ticks, however many blows it is; and the least blow that makes him forget another. */
    private static final int COUNTS_EACH = 5;
    private static final float TELLS = 4.0F;

    /** Poison that lies or stands somewhere until this tick of the world. */
    private record Field(Vec3 at, long from, long until, @Nullable Sphere seen) {
    }

    /** One way of being struck: by whom, and how. */
    private record Way(@Nullable UUID by, String how) {
    }

    /** How used he is to one way of being struck, and when it was last so. */
    private record Used(int times, long at) {
        /** What is left of it now. */
        private int now(long time) {
            return Math.max(0, times - (int) ((time - at) / FORGETS));
        }
    }

    private final List<Field> pools = new ArrayList<>();
    private final Map<Way, Used> used = new HashMap<>();
    @Nullable
    private Field deluxe;
    private float deluxeFrom;
    private Vec3 marked = Vec3.ZERO;
    private long poolAt, ringAt, deluxeAt, toldAt;

    public Askin(EntityType<? extends Askin> type, Level level) {
        super(type, level);
    }

    @Override
    protected double health() {
        return 390.0;
    }

    @Override
    protected double blow() {
        return 11.0;
    }

    @Override
    protected float reiryoku() {
        return 4300.0F;
    }

    @Override
    public String milestone() {
        return Milestones.ASKIN;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected double near() {
        return 5.0;
    }

    @Override
    protected double far() {
        return 14.0;
    }

    @Override
    protected ParticleOptions aura() {
        return VIOLET;
    }

    @Override
    protected Art choose(LivingEntity foe, double far) {
        long now = level().getGameTime();
        if (released() && now >= deluxeAt && far < DELUXE_REACH - 1.0) {
            return DELUXE;
        }
        if (far < CLOUD_REACH - 0.5) {
            return CLOUD;
        }
        if (now >= poolAt && far < 22.0) {
            return POOL;
        }
        if (now >= ringAt && far < 20.0) {
            return RING;
        }
        return far < 26.0 ? BALL : null;
    }

    @Override
    protected void tell(ServerLevel level, Art art, int age) {
        boolean about = art == CLOUD || art == DELUXE;
        if (age % 2 == 0) {
            puff(level, VIOLET, about ? chest() : hand(), about ? 10 : 4, about ? 0.9 : 0.15, 0.0);
        }
        if (art == DELUXE && age % 3 == 0) {
            // How far it will reach.
            for (int i = 0; i < 40; i++) {
                double angle = Math.PI * i / 20.0 + age * 0.03;
                puff(level, VIOLET, position().add(Math.cos(angle) * DELUXE_REACH, 0.2, Math.sin(angle) * DELUXE_REACH), 1, 0.0, 0.0);
            }
        } else if (art == RING) {
            LivingEntity foe = getTarget();
            if (age == 1 || foe != null && age < art.tell() - RING_LOCK) {
                marked = foe == null ? chest().add(way.scale(6.0)) : foe.getEyePosition();
            }
            // It draws closer about the one point it is to kill.
            double wide = 0.5 + 2.2 * (1.0 - age / (double) art.tell());
            for (int i = 0; i < 16; i++) {
                double angle = Math.PI * i / 8.0 + age * 0.2;
                puff(level, i % 2 == 0 ? VIOLET : spark(), marked.add(Math.cos(angle) * wide, 0.0, Math.sin(angle) * wide), 1, 0.0, 0.0);
            }
        }
    }

    @Override
    protected void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe) {
        if (art == BALL) {
            ball(level);
        } else if (art == POOL) {
            pool(level, foe != null ? foe.position() : position().add(way.multiply(6.0, 0.0, 6.0)));
        } else if (art == RING) {
            close(level, marked);
        } else if (art == CLOUD) {
            cloud(level);
        } else {
            deluxe(level);
        }
    }

    // ---- His Gift ----

    /** His Gift touches these: it harms them, and is a step of the dose to each. */
    private List<LivingEntity> touch(List<LivingEntity> them, double share) {
        for (LivingEntity one : them) {
            one.hurt(source(GIFT), harm(share));
            DoseEffect.lay(one);
        }
        return them;
    }

    /** Gift Ball: a slow ball of poison the way he aims, which bursts on what it meets. */
    @Nullable
    public Dart ball(ServerLevel level) {
        playSound(ModSounds.GIFT_THROW.get(), 1.5F, 1.0F + random.nextFloat() * 0.2F);
        Dart ball = Dart.launch(level, Dart.Kind.GIFT_BALL, this, hand(), way, 0.5F);
        if (ball != null) {
            ball.ended = (at, met, hurt) -> burst(level, at);
        }
        return ball;
    }

    private void burst(ServerLevel level, Vec3 at) {
        puff(level, VIOLET, at, 40, BURST_REACH * 0.4, 0.0);
        puff(level, ParticleTypes.WITCH, at, 12, BURST_REACH * 0.4, 0.0);
        level.playSound(null, at.x, at.y, at.z, ModSounds.GIFT_BURST.get(), getSoundSource(), 1.5F, 1.0F);
        touch(openTo(level, at, BURST_REACH), BURST);
    }

    /** Gift Bad: a pool of it about this place, which doses whoever stays in it. */
    public void pool(ServerLevel level, Vec3 about) {
        poolAt = level.getGameTime() + POOL_WAIT;
        Vec3 floor = ground(level, about.add(0.0, 0.5, 0.0), 6.0);
        if (floor != null) {
            long now = level.getGameTime();
            // Nobody is touched before it has risen.
            pools.add(new Field(floor, now + Sphere.SWELLS, now + POOL_TICKS,
                    Sphere.show(level, this, Sphere.Look.GIFT, floor, (float) POOL_REACH, 1.2F, POOL_TICKS)));
            level.playSound(null, floor.x, floor.y, floor.z, ModSounds.GIFT_BURST.get(), getSoundSource(), 2.0F, 0.6F);
        }
    }

    /** How many pools of it lie about. */
    public int pools() {
        return pools.size();
    }

    /** Gift Ring: it closes on this one point, and who is there loses its sight for a while. Returns whom it struck. */
    public List<LivingEntity> close(ServerLevel level, Vec3 at) {
        ringAt = level.getGameTime() + RING_WAIT;
        puff(level, VIOLET, at, 50, 0.3, 0.1);
        puff(level, ParticleTypes.EXPLOSION, at, 1, 0.0, 0.0);
        level.playSound(null, at.x, at.y, at.z, ModSounds.GIFT_RING.get(), getSoundSource(), 2.0F, 1.0F);
        List<LivingEntity> caught = touch(openTo(level, at, RING_REACH), CLOSES);
        caught.forEach(one -> one.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLINDED, 0, false, false), this));
        return caught;
    }

    /** A cloud of it out of him to all sides. Returns whom it reached. */
    public List<LivingEntity> cloud(ServerLevel level) {
        puff(level, VIOLET, chest(), 80, CLOUD_REACH * 0.4, 0.0);
        puff(level, ParticleTypes.WITCH, chest(), 30, CLOUD_REACH * 0.4, 0.0);
        playSound(ModSounds.GIFT_BURST.get(), 2.0F, 0.8F);
        List<LivingEntity> met = touch(openTo(level, chest(), CLOUD_REACH), PUFF);
        for (LivingEntity one : met) {
            one.knockback(1.1, getX() - one.getX(), getZ() - one.getZ());
            one.hurtMarked = true;
        }
        return met;
    }

    /** Gift Ball Deluxe: a ball of it about him as wide as a hall, till its time is up or he is struck hard enough. */
    public void deluxe(ServerLevel level) {
        endDeluxe(false);
        long now = level.getGameTime();
        deluxeAt = now + DELUXE_WAIT;
        deluxeFrom = getHealth();
        deluxe = new Field(position(), now + Sphere.SWELLS, now + DELUXE_TICKS,
                Sphere.show(level, this, Sphere.Look.GIFT, position(), (float) DELUXE_REACH, (float) DELUXE_REACH, DELUXE_TICKS));
        playSound(ModSounds.GIFT_DELUXE.get(), 3.0F, 1.0F);
        for (LivingEntity one : openTo(level, chest(), DELUXE_REACH)) {
            if (one instanceof Player player) {
                player.displayClientMessage(Component.translatable("message.bleach.deathdealing.deluxe").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }
    }

    /** Whether the great ball stands about him, or where he called it. */
    public boolean inDeluxe() {
        return deluxe != null;
    }

    private void endDeluxe(boolean broken) {
        if (deluxe != null) {
            if (deluxe.seen != null) {
                deluxe.seen.end();
            }
            if (broken) {
                level().playSound(null, deluxe.at.x, deluxe.at.y, deluxe.at.z, ModSounds.GIFT_BREAKS.get(), getSoundSource(), 3.0F, 0.8F);
            }
            deluxe = null;
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        long now = server.getGameTime();
        pools.removeIf(each -> now >= each.until);
        for (Field each : pools) {
            if (now % 4 == 0) {
                puff(server, VIOLET, each.at.add(0.0, 0.4, 0.0), 6, POOL_REACH * 0.4, 0.0);
            }
            if (now >= each.from && (now - each.from) % POOL_EACH == 0) {
                for (LivingEntity one : openTo(server, each.at.add(0.0, 0.8, 0.0), POOL_REACH)) {
                    if (one.getY() > each.at.y - 0.6 && one.getY() < each.at.y + POOL_HIGH) {
                        DoseEffect.lay(one);
                    }
                }
            }
        }
        if (deluxe != null) {
            if (now >= deluxe.until || getHealth() < deluxeFrom - getMaxHealth() * DELUXE_BREAKS) {
                endDeluxe(now < deluxe.until);
            } else if (now >= deluxe.from && (now - deluxe.from) % DELUXE_EACH == 0) {
                openTo(server, deluxe.at.add(0.0, 1.0, 0.0), DELUXE_REACH - 0.3).forEach(DoseEffect::lay);
            }
        }
    }

    // ---- What he gets used to ----

    /** The way he is struck: by whom, by what kind of harm, and with what in hand if by hand, or by what that flies. */
    private static Way way(DamageSource source) {
        Entity direct = source.getDirectEntity();
        String with = "";
        if (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)) {
            ItemStack hand = source.getWeaponItem();
            with = hand == null ? "" : " " + BuiltInRegistries.ITEM.getKey(hand.getItem());
        } else if (direct != null && !(direct instanceof LivingEntity)) {
            with = " " + BuiltInRegistries.ENTITY_TYPE.getKey(direct.getType());
        }
        return new Way(source.getEntity() == null ? null : source.getEntity().getUUID(), source.typeHolder().getRegisteredName() + with);
    }

    /** How used he is to being struck so, from 0 to {@link #USED_TO_IT}. */
    public int usedTo(DamageSource source) {
        Used so = used.get(way(source));
        return so == null ? 0 : so.now(level().getGameTime());
    }

    /**
     * Struck so once more, he is a little more used to it, twice as much in his Vollständig; and a real blow makes him less
     * used to any other way of the same striker's.
     */
    private void learn(DamageSource source, float amount) {
        long now = level().getGameTime();
        Way way = way(source);
        Used last = used.get(way);
        if (last != null && now < last.at + COUNTS_EACH) {
            return;
        }
        int had = usedTo(source), has = Math.min(USED_TO_IT, had + (released() ? 2 : 1));
        if (amount >= TELLS) {
            used.replaceAll((other, so) -> other.equals(way) || !Objects.equals(other.by, way.by) ? so
                    : new Used(Math.max(0, so.now(now) - UNLEARNS), now));
        }
        used.values().removeIf(so -> so.now(now) == 0);
        used.put(way, new Used(has, now));
        if (had < USED_TO_IT / 2 && has >= USED_TO_IT / 2) {
            tell(source, "message.bleach.deathdealing.used");
        }
    }

    private void tell(DamageSource source, String key) {
        if (source.getEntity() instanceof Player player) {
            toldAt = level().getGameTime();
            player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }

    /** A blow of a kind he is used to does so much less to him, and at last nothing. What harms anything still does. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide() || !(source.getEntity() instanceof LivingEntity) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        int had = usedTo(source);
        if (had >= USED_TO_IT) {
            if (level().getGameTime() >= toldAt + 20) {
                playSound(ModSounds.GIFT_IMMUNE.get(), 1.0F, 1.2F);
                tell(source, "message.bleach.deathdealing.immune");
            }
            return false;
        }
        boolean hurt = super.hurt(source, amount * (1.0F - had / (float) USED_TO_IT));
        if (hurt && amount >= 1.0F) {
            learn(source, amount);
        }
        return hurt;
    }

    /** His poison goes with him. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead && !level().isClientSide()) {
            endDeluxe(false);
            pools.forEach(each -> {
                if (each.seen != null) {
                    each.seen.end();
                }
            });
            pools.clear();
        }
    }
}
