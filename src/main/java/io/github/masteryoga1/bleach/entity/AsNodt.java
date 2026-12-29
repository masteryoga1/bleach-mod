package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.FearEffect;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Äs Nödt, Sternritter "F", The Fear: his thorns of light harm little, but each volley that touches a body, behind a shield
 * or not, puts a step of fear into it ({@link FearEffect}), and at the last step its heart stops. In his Vollständig,
 * Tatarforas, it is enough to look at him: who looks away is spared. A blow landed on him is what takes fear away.
 */
public class AsNodt extends Sternritter {
    public static final Art THORNS = new Art("fear_thorns", Pose.POINT, 16, 3, 12, 8, 26),
            SPIKES = new Art("fear_spikes", Pose.LIFT, 18, 4, 9, 12, 34),
            RING = new Art("fear_ring", Pose.SPREAD, 15, 10, 26),
            TATARFORAS = new Art("tatarforas", Pose.SPREAD, 36, 5, 14, 24, 50);
    private static final List<Art> ARTS = List.of(RELEASE, THORNS, SPIKES, RING, TATARFORAS);

    private static final ResourceKey<DamageType> FEARS = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_fear"));
    /** What a heart stopped by fear is harmed by: no shield is of use against it. */
    private static final ResourceKey<DamageType> STOPS = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("fear_stops"));
    private static final int FAN = 5;
    private static final float FAN_STEP = 7.0F;
    /** What each deals of his blow: a thorn, a spike out of the ground, the ring about him. */
    private static final double THORN = 0.4, SPIKE = 0.7, ROUND = 0.6;
    public static final double RING_REACH = 4.0, SPIKE_REACH = 1.4;
    /** The ticks between the mark on the ground and its spike. */
    private static final int SPIKE_AFTER = 12;
    /** How far off his eyes are met, and the cosine of the widest angle off them that is still a look at him. */
    public static final double GAZE_REACH = 28.0;
    private static final double GAZE_COS = Math.cos(Math.toRadians(50.0));
    private static final int SPIKES_WAIT = 130, GAZE_WAIT = 300;

    private record Spike(Vec3 at, long comes) {
    }

    private final List<Spike> spikes = new ArrayList<>();
    private long spikesAt, gazeAt;

    public AsNodt(EntityType<? extends AsNodt> type, Level level) {
        super(type, level);
    }

    @Override
    protected double health() {
        return 340.0;
    }

    @Override
    protected double blow() {
        return 11.0;
    }

    @Override
    protected float reiryoku() {
        return 4200.0F;
    }

    @Override
    public String milestone() {
        return Milestones.AS_NODT;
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
        return ParticleTypes.WITCH;
    }

    @Override
    protected Art choose(LivingEntity foe, double far) {
        long now = level().getGameTime();
        if (far < RING_REACH - 0.5) {
            return RING;
        }
        if (released() && now >= gazeAt && far < GAZE_REACH - 6.0) {
            return TATARFORAS;
        }
        if (now >= spikesAt && far < 20.0) {
            return SPIKES;
        }
        return far < 22.0 ? THORNS : null;
    }

    @Override
    protected void tell(ServerLevel level, Art art, int age) {
        if (art == TATARFORAS && age == 1) {
            for (LivingEntity one : seen(level)) {
                if (one instanceof Player player) {
                    player.displayClientMessage(Component.translatable("message.bleach.fear.eyes")
                            .withStyle(ChatFormatting.DARK_PURPLE), true);
                }
            }
            playSound(ModSounds.FEAR_EYES.get(), 2.5F, 0.7F);
        }
        if (age % 2 == 0) {
            boolean about = art == RING || art == TATARFORAS;
            puff(level, ParticleTypes.WITCH, about ? chest() : hand(), about ? 10 : 4, about ? 1.0 : 0.2, 0.0);
            puff(level, ParticleTypes.END_ROD, about ? chest() : hand(), 1, about ? 0.8 : 0.1, 0.0);
        }
    }

    @Override
    protected void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe) {
        if (art == THORNS) {
            volley(level);
        } else if (art == SPIKES) {
            mark(level, foe != null ? foe.position() : position().add(way.multiply(6.0, 0.0, 6.0)));
        } else if (art == RING) {
            ring(level);
        } else {
            gaze(level);
        }
    }

    /** One step of fear, by his hand. */
    private void frighten(LivingEntity one) {
        if (SpiritProjectiles.mayStrike(this, one)) {
            FearEffect.lay(one, source(STOPS));
        }
    }

    /** A fan of thorns the way he aims. A body several of them touch is frightened once. */
    public void volley(ServerLevel level) {
        playSound(ModSounds.FEAR_THORNS.get(), 1.5F, 1.0F + random.nextFloat() * 0.2F);
        Set<UUID> touched = new HashSet<>();
        for (int i = 0; i < FAN; i++) {
            Vec3 along = way.yRot((float) Math.toRadians(FAN_STEP * (i - FAN / 2)));
            Dart thorn = Dart.launch(level, Dart.Kind.THE_FEAR, this, hand(), along, harm(THORN));
            if (thorn != null) {
                // Behind a shield the thorn harms nobody, and frightens all the same.
                thorn.ended = (at, met, hurt) -> {
                    if (met != null && touched.add(met.getUUID())) {
                        frighten(met);
                    }
                };
            }
        }
    }

    /** Marks this place, out of which a spike comes shortly. */
    public void mark(ServerLevel level, Vec3 about) {
        Vec3 over = about.add(0.0, 1.0, 0.0);
        HitResult ground = SpiritClip.clip(level, new ClipContext(over, over.subtract(0.0, 6.0, 0.0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).block();
        if (ground.getType() != HitResult.Type.MISS) {
            spikes.add(new Spike(ground.getLocation(), level.getGameTime() + SPIKE_AFTER));
        }
        spikesAt = level.getGameTime() + SPIKES_WAIT;
    }

    /** How many spikes are about to come. */
    public int spikes() {
        return spikes.size();
    }

    private void spike(ServerLevel level, Vec3 at) {
        for (int i = 0; i < 6; i++) {
            double angle = Math.PI * i / 3.0, out = i == 0 ? 0.0 : 0.8;
            Vec3 foot = at.add(Math.cos(angle) * out, 0.0, Math.sin(angle) * out);
            line(level, ParticleTypes.END_ROD, foot, foot.add(0.0, i == 0 ? 3.2 : 2.0, 0.0), 0.35);
        }
        level.playSound(null, at.x, at.y, at.z, ModSounds.FEAR_THORNS.get(), getSoundSource(), 1.5F, 0.6F);
        for (LivingEntity pierced : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(at, at).inflate(SPIKE_REACH, 0.2, SPIKE_REACH).expandTowards(0.0, 2.4, 0.0),
                one -> SpiritProjectiles.mayStrike(this, one)
                        && one.position().subtract(at).horizontalDistance() <= SPIKE_REACH + one.getBbWidth() * 0.5)) {
            pierced.hurt(source(FEARS), harm(SPIKE));
            frighten(pierced);
        }
    }

    /** Thorns out of him to all sides. Returns whom they reached. */
    public List<LivingEntity> ring(ServerLevel level) {
        playSound(ModSounds.FEAR_THORNS.get(), 2.0F, 0.8F);
        for (int i = 0; i < 16; i++) {
            Vec3 out = new Vec3(1.0, 0.0, 0.0).yRot((float) (Math.PI * i / 8.0));
            line(level, ParticleTypes.END_ROD, chest().add(out.scale(0.8)), chest().add(out.scale(RING_REACH)), 0.5);
        }
        List<LivingEntity> met = CeroBeam.inCone(level, this, chest(), new Vec3(0.0, 1.0, 0.0), RING_REACH, 360.0F);
        for (LivingEntity one : met) {
            one.hurt(source(FEARS), harm(ROUND));
            one.knockback(1.2, getX() - one.getX(), getZ() - one.getZ());
            one.hurtMarked = true;
            frighten(one);
        }
        return met;
    }

    /** Whoever he may frighten that could see him from where it stands. */
    private List<LivingEntity> seen(ServerLevel level) {
        return level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(GAZE_REACH),
                one -> one != this && one.distanceTo(this) <= GAZE_REACH && SpiritProjectiles.mayStrike(this, one)
                        && one.hasLineOfSight(this));
    }

    /** Whether this one looks at him: a player by its look, any other always. */
    public boolean lookedAtBy(LivingEntity one) {
        return !(one instanceof Player) || one.getLookAngle().dot(getEyePosition().subtract(one.getEyePosition()).normalize()) >= GAZE_COS;
    }

    /** Tatarforas: whoever looks at him now is frightened, wherever it stands. Returns whom he frightened. */
    public List<LivingEntity> gaze(ServerLevel level) {
        playSound(ModSounds.FEAR_EYES.get(), 2.0F, 0.9F);
        puff(level, ParticleTypes.WITCH, getEyePosition(), 30, 1.6, 0.0);
        List<LivingEntity> looked = seen(level).stream().filter(this::lookedAtBy).toList();
        looked.forEach(this::frighten);
        gazeAt = level.getGameTime() + GAZE_WAIT;
        return looked;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!spikes.isEmpty() && level() instanceof ServerLevel server) {
            long now = server.getGameTime();
            List<Spike> due = spikes.stream().filter(each -> now >= each.comes).toList();
            spikes.removeAll(due);
            due.forEach(each -> spike(server, each.at));
            for (Spike each : spikes) {
                puff(server, ParticleTypes.WITCH, each.at.add(0.0, 0.1, 0.0), 5, SPIKE_REACH * 0.4, 0.0);
            }
        }
    }

    /** Whoever lands a blow on him is less afraid for it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && amount >= 1.0F && !level().isClientSide() && source.getEntity() instanceof LivingEntity brave) {
            FearEffect.brave(brave);
        }
        return hurt;
    }

    /** The fear goes with him. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead && level() instanceof ServerLevel server) {
            server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(64.0), one -> one.hasEffect(ModEffects.FEAR))
                    .forEach(one -> one.removeEffect(ModEffects.FEAR));
        }
    }
}
