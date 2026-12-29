package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Bazz-B, Sternritter "H", The Heat: fire off his fingers, the more of them the worse. One bores a thin line through all
 * in its way; two raise a pillar of flame under his foe; three sink into the ground, which melts in a row; four are a sword
 * of fire as long as a house; and all five, in his Vollständig alone, a whirling wave. Fire does nothing to him.
 */
public class BazzB extends Sternritter {
    public static final Art FINGER_1 = new Art("burner_finger_1", Pose.POINT, 18, 8, 22),
            FINGER_2 = new Art("burner_finger_2", Pose.LIFT, 26, 10, 34),
            FINGER_3 = new Art("burner_finger_3", Pose.GROUND, 24, 10, 34),
            FINGER_4 = new Art("burner_finger_4", Pose.SWING, 20, 12, 26),
            FULL_FINGERS = new Art("burning_full_fingers", Pose.POINT, 44, 3, 11, 24, 50);
    private static final List<Art> ARTS = List.of(RELEASE, FINGER_1, FINGER_2, FINGER_3, FINGER_4, FULL_FINGERS);

    private static final ResourceKey<DamageType> BURNS = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("burner_finger"));
    /** His line and his wave go through all they meet; his pillar and his sword are weighed by the same rule. */
    private static final CeroBeam.Kind HEAT = new CeroBeam.Kind(BURNS, true, Integer.MAX_VALUE);
    private static final int ORANGE = 0xFF6A1E;
    /** What each deals of his blow: a line, a pillar, each half second of melted ground, the sword, each turn of the wave. */
    private static final double LINE = 1.0, PILLAR = 1.1, MELT = 0.25, SWORD = 1.5, WAVE = 0.9;
    private static final double LINE_REACH = 36.0, PILLAR_REACH = 2.6, WAVE_REACH = 30.0;
    /** The sword's length, and the whole angle of its sweep. */
    public static final double SWORD_REACH = 9.0;
    private static final float SWORD_SWEEP = 110.0F;
    /** Melted ground: how many places in a row, how far apart, how wide, for how long, and the ticks from one to the next. */
    private static final int MELTS = 6, MELT_TICKS = 100, MELT_EACH = 3;
    private static final double MELT_GAP = 2.4, MELT_REACH = 1.8;
    /** Waits of the pillar, the melting and the wave beyond every art's own. */
    private static final int PILLAR_WAIT = 90, MELT_WAIT = 220, WAVE_WAIT = 320;

    /** A place where the ground is melted, from one tick of the world until another. */
    private record Melt(Vec3 at, long from, long until) {
    }

    private final List<Melt> melts = new ArrayList<>();
    private Vec3 marked = Vec3.ZERO;
    private long pillarAt, meltAt, waveAt;

    public BazzB(EntityType<? extends BazzB> type, Level level) {
        super(type, level);
    }

    @Override
    protected double health() {
        return 420.0;
    }

    @Override
    protected double blow() {
        return 14.0;
    }

    @Override
    protected float reiryoku() {
        return 4000.0F;
    }

    @Override
    public String milestone() {
        return Milestones.BAZZ_B;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected double near() {
        return 4.0;
    }

    @Override
    protected double far() {
        return 11.0;
    }

    @Override
    protected ParticleOptions aura() {
        return ParticleTypes.FLAME;
    }

    @Override
    protected Art choose(LivingEntity foe, double far) {
        long now = level().getGameTime();
        if (released() && now >= waveAt && far < WAVE_REACH - 6.0) {
            return FULL_FINGERS;
        }
        if (far < SWORD_REACH - 1.0 && random.nextFloat() < 0.65F) {
            return FINGER_4;
        }
        if (now >= meltAt && far < MELTS * MELT_GAP + 2.0 && foe.onGround()) {
            return FINGER_3;
        }
        if (now >= pillarAt && far < 24.0) {
            return FINGER_2;
        }
        return far < LINE_REACH - 6.0 ? FINGER_1 : null;
    }

    /** One finger's spark, or as many as he holds out; and under his foe the ring where the pillar will stand. */
    @Override
    protected void tell(ServerLevel level, Art art, int age) {
        int fingers = ARTS.indexOf(art);
        if (age % 2 == 0) {
            puff(level, ParticleTypes.FLAME, hand(), fingers, 0.1 + 0.04 * fingers, 0.01);
        }
        LivingEntity foe = getTarget();
        if (art == FINGER_2) {
            if (foe != null && (age < art.tell() - LOCK_TICKS || marked == Vec3.ZERO)) {
                marked = under(foe);
            }
            for (int i = 0; age % 2 == 0 && i < 12; i++) {
                double angle = Math.PI * i / 6.0 + age * 0.05;
                puff(level, ParticleTypes.FLAME, marked.add(Math.cos(angle) * PILLAR_REACH, 0.15, Math.sin(angle) * PILLAR_REACH), 1, 0.0, 0.0);
            }
        }
    }

    /** The ground under this one, or its feet with none near. */
    private Vec3 under(LivingEntity foe) {
        Vec3 feet = foe.position().add(0.0, 0.2, 0.0);
        HitResult ground = SpiritClip.clip(level(), new ClipContext(feet, feet.subtract(0.0, 6.0, 0.0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).block();
        return ground.getType() == HitResult.Type.MISS ? foe.position() : ground.getLocation();
    }

    @Override
    protected void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe) {
        if (art == FINGER_1) {
            line(level);
        } else if (art == FINGER_2) {
            pillar(level, marked);
            marked = Vec3.ZERO;
        } else if (art == FINGER_3) {
            melt(level);
        } else if (art == FINGER_4) {
            sweep(level);
        } else {
            wave(level);
        }
    }

    private CeroBeam.Shot beam(ServerLevel level, double share, double reach, float radius, float knockback, int life) {
        CeroBeam.Spec spec = new CeroBeam.Spec(harm(share), reach, radius, 0.0F, 0.0F, 0, knockback, ORANGE, 1, 0, false);
        CeroBeam.Shot shot = CeroBeam.fire(level, this, null, hand(), way, spec, HEAT);
        shot.struck().forEach(each -> each.igniteForSeconds(2.0F));
        CeroBeam.trace(level, this, shot, radius, ORANGE, life);
        puff(level, ParticleTypes.LAVA, shot.to(), 6, 0.2, 0.0);
        return shot;
    }

    /** Burner Finger 1. Returns whom it bored through. */
    public List<LivingEntity> line(ServerLevel level) {
        playSound(ModSounds.BURNER_FINGER.get(), 2.0F, 1.5F);
        return beam(level, LINE, LINE_REACH, 0.22F, 0.2F, 12).struck();
    }

    /** Burner Finger 2: a pillar of flame at this place of the ground, which blasts whoever stands there and burns on a while. */
    public void pillar(ServerLevel level, Vec3 at) {
        BluePillar.flare(level, at, this, true);
        level.playSound(null, at.x, at.y, at.z, ModSounds.BURNER_BLAST.get(), getSoundSource(), 2.0F, 1.0F);
        puff(level, ParticleTypes.EXPLOSION, at.add(0.0, 0.5, 0.0), 3, 0.8, 0.0);
        for (LivingEntity burnt : CeroBeam.blastAt(level, this, null, at.add(0.0, 0.8, 0.0), (float) PILLAR_REACH, harm(PILLAR), HEAT, List.of())) {
            burnt.igniteForSeconds(3.0F);
            burnt.push(0.0, 0.5, 0.0);
            burnt.hurtMarked = true;
        }
        pillarAt = level.getGameTime() + PILLAR_WAIT;
    }

    /** Burner Finger 3: the ground melts in a row from him the way he aims, one place after the other. */
    public void melt(ServerLevel level) {
        Vec3 along = way.multiply(1.0, 0.0, 1.0).normalize();
        long now = level.getGameTime();
        double height = getY();
        for (int i = 1; i <= MELTS; i++) {
            Vec3 over = new Vec3(getX() + along.x * MELT_GAP * i, height + 1.5, getZ() + along.z * MELT_GAP * i);
            HitResult ground = SpiritClip.clip(level, new ClipContext(over, over.subtract(0.0, 4.5, 0.0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).block();
            // Over a step up or down it goes on from there; at a wall or a chasm it ends.
            if (ground.getType() == HitResult.Type.MISS || ground.getLocation().y > height + 1.4) {
                break;
            }
            height = ground.getLocation().y;
            melts.add(new Melt(ground.getLocation(), now + (long) i * MELT_EACH, now + (long) i * MELT_EACH + MELT_TICKS));
        }
        playSound(ModSounds.BURNER_BLAST.get(), 1.5F, 0.7F);
        meltAt = now + MELT_WAIT;
    }

    /** How many places are melted, or about to be. */
    public int melts() {
        return melts.size();
    }

    /** Burner Finger 4: a sword of fire swept across all before him. Returns whom it met. */
    public List<LivingEntity> sweep(ServerLevel level) {
        playSound(ModSounds.BURNER_FINGER.get(), 2.5F, 0.6F);
        Vec3 from = hand();
        for (int i = -3; i <= 3; i++) {
            Vec3 to = from.add(way.yRot((float) Math.toRadians(SWORD_SWEEP / 2.0 * i / 3.0)).scale(SWORD_REACH));
            CeroBeam.trace(level, this, new CeroBeam.Shot(from, to, false, false, List.of(), 0), 0.35F, ORANGE, 8 + i);
            line(level, ParticleTypes.FLAME, from, to, 0.8);
        }
        List<LivingEntity> met = CeroBeam.inCone(level, this, from.subtract(way.scale(0.8)), way, SWORD_REACH, SWORD_SWEEP);
        for (LivingEntity cut : met) {
            if (cut.hurt(source(BURNS), harm(SWORD))) {
                cut.igniteForSeconds(3.0F);
                cut.knockback(0.8, -way.x, -way.z);
                cut.hurtMarked = true;
            }
        }
        return met;
    }

    /** One turn of Burning Full Fingers: a whirling wave of fire, as wide as a gate. */
    private void wave(ServerLevel level) {
        playSound(ModSounds.BURNER_BLAST.get(), 3.0F, 0.8F);
        CeroBeam.Shot shot = beam(level, WAVE, WAVE_REACH, 1.7F, 0.6F, 12);
        Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize(), up = side.cross(way);
        double length = shot.from().distanceTo(shot.to());
        for (double at = 1.0; at < length; at += 0.5) {
            double turn = at * 0.9;
            puff(level, ParticleTypes.FLAME, shot.from().add(way.scale(at)).add(side.scale(Math.cos(turn) * 2.0))
                    .add(up.scale(Math.sin(turn) * 2.0)), 1, 0.05, 0.0);
        }
        waveAt = level.getGameTime() + WAVE_WAIT;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!melts.isEmpty() && level() instanceof ServerLevel server) {
            long now = server.getGameTime();
            melts.removeIf(each -> now >= each.until);
            for (Melt each : melts) {
                if (now < each.from) {
                    continue;
                }
                if (now % 3 == 0) {
                    puff(server, ParticleTypes.FLAME, each.at.add(0.0, 0.1, 0.0), 5, MELT_REACH * 0.45, 0.01);
                    puff(server, ParticleTypes.LAVA, each.at.add(0.0, 0.1, 0.0), 1, MELT_REACH * 0.4, 0.0);
                }
                if ((now - each.from) % 10 == 0) {
                    burn(server, each.at);
                }
            }
        }
    }

    /** Whoever stands in this melted ground, or a jump's half over it. */
    private void burn(ServerLevel level, Vec3 at) {
        for (LivingEntity foot : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(MELT_REACH, 0.6, MELT_REACH),
                foot -> SpiritProjectiles.mayStrike(this, foot)
                        && foot.position().subtract(at).horizontalDistance() <= MELT_REACH + foot.getBbWidth() * 0.5)) {
            if (foot.hurt(source(BURNS), harm(MELT))) {
                foot.igniteForSeconds(2.0F);
            }
        }
    }
}
