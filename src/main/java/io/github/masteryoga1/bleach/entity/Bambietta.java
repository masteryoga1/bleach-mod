package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModItems;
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
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Bambietta Basterbine, Sternritter "E", The Explode: her reishi does not strike what it meets, it makes a bomb of it, so
 * that a shield held up to it is only the first thing to go off. She throws it in spheres, sinks it into the ground about
 * her foe, and lets off all that is close to her; in her Vollständig she rises and it rains. None of it breaks a block.
 */
public class Bambietta extends Sternritter {
    public static final Art SPHERES = new Art("explode_spheres", Pose.POINT, 16, 4, 11, 8, 24),
            GROUND = new Art("explode_ground", Pose.GROUND, 20, 10, 36),
            BURST = new Art("explode_burst", Pose.LIFT, 16, 10, 24),
            RAIN = new Art("explode_rain", Pose.SPREAD, 34, 30, 3, 24, 50);
    private static final List<Art> ARTS = List.of(RELEASE, SPHERES, GROUND, BURST, RAIN);

    public static final ResourceKey<DamageType> EXPLODES = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_explode"));
    private static final CeroBeam.Kind BLAST = new CeroBeam.Kind(EXPLODES, true, 1);
    /** What each blast deals of her blow: a sphere's, the ground's, the one about her, a drop of the rain's. */
    private static final double SPHERE = 0.6, MINE = 0.9, CLOSE = 1.2, DROP = 0.65;
    private static final float SPHERE_REACH = 2.0F, MINE_REACH = 2.2F, DROP_REACH = 2.2F;
    public static final float CLOSE_REACH = 4.5F;
    /** The ground's bombs: how many, how far about her foe, and the ticks each lies there before it goes, and more by turns. */
    private static final int MINES = 8, FUSE = 24, FUSE_EACH = 3;
    private static final double MINES_ABOUT = 6.0;
    /** The rain: how far about her foe it falls, from how high, and how high over the ground she hangs meanwhile. */
    private static final double RAIN_ABOUT = 7.0, RAIN_FROM = 13.0, RAIN_HEIGHT = 7.0;
    private static final int GROUND_WAIT = 150, RAIN_WAIT = 340;

    /** A place of the ground that is a bomb, until this tick of the world. */
    private record Mine(Vec3 at, long goes) {
    }

    private final List<Mine> mines = new ArrayList<>();
    private long groundAt, rainAt;

    public Bambietta(EntityType<? extends Bambietta> type, Level level) {
        super(type, level);
    }

    /** Her cap, and her legs in her own skirt and boots. */
    @Override
    protected void setUp() {
        super.setUp();
        equip(EquipmentSlot.HEAD, new ItemStack(ModItems.WANDENREICH_CAP.get()));
        equip(EquipmentSlot.LEGS, ItemStack.EMPTY);
        equip(EquipmentSlot.FEET, ItemStack.EMPTY);
    }

    @Override
    protected double health() {
        return 360.0;
    }

    @Override
    protected double blow() {
        return 13.0;
    }

    @Override
    protected float reiryoku() {
        return 3800.0F;
    }

    @Override
    public String milestone() {
        return Milestones.BAMBIETTA;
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
        return 15.0;
    }

    @Override
    protected ParticleOptions aura() {
        return ParticleTypes.END_ROD;
    }

    @Override
    protected Art choose(LivingEntity foe, double far) {
        long now = level().getGameTime();
        if (far < CLOSE_REACH - 0.5) {
            return BURST;
        }
        if (released() && now >= rainAt && far < 22.0) {
            return RAIN;
        }
        if (now >= groundAt && far < 20.0) {
            return GROUND;
        }
        return far < 22.0 ? SPHERES : null;
    }

    @Override
    protected void tell(ServerLevel level, Art art, int age) {
        if (art == RAIN) {
            rise();
        }
        if (age % 2 == 0) {
            boolean about = art == BURST || art == RAIN;
            puff(level, ParticleTypes.END_ROD, about ? chest() : art == GROUND ? position() : hand(), about ? 8 : 3,
                    about ? 1.2 : 0.15, 0.02);
        }
    }

    @Override
    protected void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe) {
        if (art == SPHERES) {
            sphere(level);
        } else if (art == GROUND) {
            mine(level, foe != null ? foe.position() : position().add(way.multiply(6.0, 0.0, 6.0)));
        } else if (art == BURST) {
            burst(level);
        } else {
            rise();
            rain(level, foe != null ? foe.position() : position(), beat % 4 == 0);
        }
    }

    /** One sphere the way she aims, which goes off on what it meets. */
    @Nullable
    public Dart sphere(ServerLevel level) {
        playSound(ModSounds.EXPLODE_THROW.get(), 1.5F, 1.0F + random.nextFloat() * 0.2F);
        return loose(level, hand(), way, SPHERE, SPHERE_REACH);
    }

    @Nullable
    private Dart loose(ServerLevel level, Vec3 from, Vec3 along, double share, float reach) {
        // The bomb it makes does the harm; the touch itself next to none.
        Dart sphere = Dart.launch(level, Dart.Kind.THE_EXPLODE, this, from, along, 0.5F);
        if (sphere != null) {
            sphere.ended = (at, met, hurt) -> goOff(level, at, share, reach);
        }
        return sphere;
    }

    /** Something goes off here. Returns whom it harmed. */
    private List<LivingEntity> goOff(ServerLevel level, Vec3 at, double share, float reach) {
        puff(level, ParticleTypes.EXPLOSION, at, reach > 3.0F ? 10 : 2, reach * 0.35, 0.0);
        puff(level, ParticleTypes.END_ROD, at, 8, 0.3, 0.15);
        level.playSound(null, at.x, at.y, at.z, ModSounds.EXPLODE.get(), getSoundSource(), 1.5F, 0.9F + random.nextFloat() * 0.3F);
        return CeroBeam.blastAt(level, this, null, at, reach, harm(share), BLAST, List.of());
    }

    /** All that is close to her goes off, but she. Returns whom it harmed. */
    public List<LivingEntity> burst(ServerLevel level) {
        List<LivingEntity> harmed = goOff(level, chest(), CLOSE, CLOSE_REACH);
        for (LivingEntity each : harmed) {
            each.knockback(1.6, getX() - each.getX(), getZ() - each.getZ());
            each.hurtMarked = true;
        }
        return harmed;
    }

    /** The ground turns to bombs about this place, the first under it. */
    public void mine(ServerLevel level, Vec3 about) {
        long now = level.getGameTime();
        for (int i = 0; i < MINES; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0, out = i == 0 ? 0.0 : 2.0 + random.nextDouble() * (MINES_ABOUT - 2.0);
            Vec3 at = ground(level, about.add(Math.cos(angle) * out, 1.5, Math.sin(angle) * out), 5.0);
            if (at != null) {
                mines.add(new Mine(at, now + FUSE + (long) i * FUSE_EACH));
            }
        }
        playSound(ModSounds.EXPLODE_THROW.get(), 1.5F, 0.6F);
        groundAt = now + GROUND_WAIT;
    }

    /** How many bombs lie in the ground. */
    public int mines() {
        return mines.size();
    }

    /** A drop of the rain about this place, or right on it, from as high as there is room. */
    public void rain(ServerLevel level, Vec3 about, boolean right) {
        double angle = random.nextDouble() * Math.PI * 2.0, out = right ? 0.0 : 1.5 + random.nextDouble() * (RAIN_ABOUT - 1.5);
        Vec3 low = about.add(Math.cos(angle) * out, 1.0, Math.sin(angle) * out);
        HitResult roof = SpiritClip.clip(level, new ClipContext(low, low.add(0.0, RAIN_FROM, 0.0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).block();
        Vec3 from = roof.getType() == HitResult.Type.MISS ? low.add(0.0, RAIN_FROM, 0.0) : roof.getLocation().subtract(0.0, 0.4, 0.0);
        if (from.y - low.y > 1.0) {
            loose(level, from, new Vec3(0.0, -1.0, 0.0), DROP, DROP_REACH);
            Vec3 ground = ground(level, low, 6.0);
            if (ground != null) {
                puff(level, ParticleTypes.END_ROD, ground.add(0.0, 0.1, 0.0), 4, 0.5, 0.0);
            }
        }
        rainAt = level.getGameTime() + RAIN_WAIT;
    }

    /** Up on her wings, and there. */
    private void rise() {
        setNoGravity(true);
        Vec3 ground = ground((ServerLevel) level(), position().add(0.0, 0.2, 0.0), RAIN_HEIGHT + 2.0);
        double up = ground == null ? 0.0 : RAIN_HEIGHT - (getY() - ground.y);
        setDeltaMovement(0.0, Mth.clamp(up * 0.15, -0.1, 0.4), 0.0);
        fallDistance = 0.0F;
    }

    @Nullable
    private Vec3 ground(ServerLevel level, Vec3 over, double down) {
        HitResult hit = SpiritClip.clip(level, new ClipContext(over, over.subtract(0.0, down, 0.0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).block();
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (art() != RAIN && isNoGravity()) {
            setNoGravity(false);
        }
        if (!mines.isEmpty() && level() instanceof ServerLevel server) {
            long now = server.getGameTime();
            List<Mine> due = mines.stream().filter(each -> now >= each.goes).toList();
            mines.removeAll(due);
            due.forEach(each -> goOff(server, each.at.add(0.0, 0.5, 0.0), MINE, MINE_REACH));
            for (Mine each : mines) {
                // Quicker and quicker as it is about to go.
                if (now % (each.goes - now > 10 ? 5 : 2) == 0) {
                    puff(server, ParticleTypes.END_ROD, each.at.add(0.0, 0.15, 0.0), 2, 0.25, 0.01);
                    puff(server, ParticleTypes.ELECTRIC_SPARK, each.at.add(0.0, 0.15, 0.0), 4, 0.5, 0.0);
                }
            }
        }
    }
}
