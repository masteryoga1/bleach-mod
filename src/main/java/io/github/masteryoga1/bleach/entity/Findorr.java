package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Findorr Calius, Arrancar 24, of Baraggan's Fracción: long fair hair, a mask of bone over all of his face, and the manner of
 * one who marks a pupil's sums. He breaks that mask himself, piece by piece as he is hurt, and each piece gone makes his arts
 * stronger. He cuts, and fires thin shots from a finger. Released, Pinza Aguda, he has a crab's claws: the great one catches
 * and holds, and the small one sprays a jet of water from one side to the other.
 */
public class Findorr extends Vasallo {
    public static final Art TAJO = new Art("tajo", true, false, 16, 8, 3, 0.0, 3.6, 6.0F),
            DEDO = new Art("dedo", true, false, 16, 25, 6, 3.0, 15.0, 3.5F),
            PINZA = new Art("pinza", false, true, 18, 10, 6, 0.0, 4.2, 6.0F),
            CHORRO = new Art("chorro", false, true, 22, 14, 7, 3.0, 13.0, 6.0F);
    private static final List<Art> ARTS = List.of(CHORRO, PINZA, DEDO, TAJO);
    public static final Row ROW = row("findorr", 24, 1050.0F, BossEvent.BossBarColor.BLUE, "pinza_aguda", 0x4FA3D8);
    /** The pieces of his mask that he can spare, and what each one gone adds to his arts. */
    public static final int PIECES = 3;
    public static final float EACH = 0.15F;
    /** At what share of his health the first goes, and how much further on the next, down to his release. */
    private static final float FIRST = 0.88F, NEXT = 0.13F;
    /** From one shot of his finger to the next, and how long before each its aim is fixed, in ticks. */
    public static final int EVERY = 11, FIXED = 5;
    /** For how many ticks the jet goes, over how wide an arc, in degrees, and how far. */
    public static final int SPRAYS = 12;
    public static final float ARC = 66.0F;
    private static final double JET = 14.0;
    private static final int HELD = 30;
    private static final DustParticleOptions SHOT = new DustParticleOptions(new Vector3f(0.95F, 0.3F, 0.25F), 0.9F),
            WATER = new DustParticleOptions(new Vector3f(0.45F, 0.75F, 0.95F), 1.3F);

    public Findorr(EntityType<? extends Findorr> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected boolean atHisLeft() {
        return false;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    // ---- His mask ----

    /** Each piece of it that is gone makes them stronger. */
    @Override
    protected float harm(Art art) {
        return super.harm(art) * (1.0F + EACH * state());
    }

    @Override
    public void tick() {
        super.tick();
        if (state() < PIECES && !isRemoved() && level() instanceof ServerLevel server
                && (isReleased() || getHealth() <= getMaxHealth() * (FIRST - NEXT * state()))) {
            breaksOne(server);
        }
    }

    private void breaksOne(ServerLevel server) {
        setState(state() + 1);
        SpiritSenses.play(this, SoundEvents.TURTLE_EGG_BREAK, getSoundSource(), 1.5F, 0.6F, false);
        Vec3 at = getEyePosition().add(flat(getForward()).scale(0.35));
        SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()),
                at.x, at.y, at.z, 14, 0.15, 0.15, 0.15, 0.1);
        if (!isReleased()) {
            names(server, "grado_" + state());
        }
    }

    // ---- His arts ----

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art == CHORRO ? SoundEvents.BUCKET_FILL : SoundEvents.ARMOR_EQUIP_IRON.value(), getSoundSource(),
                    1.2F, 0.9F, false);
        }
        if (art == DEDO) {
            Vec3 at = chest().add(flat(getForward()).scale(1.0));
            SpiritSenses.particles(server, SHOT, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0.0);
        } else if (art == CHORRO) { // It runs over on the side the jet will begin on.
            Vec3 at = chest(), way = sprays(getForward(), 0);
            for (double far = 1.0; far < 4.0; far += 1.0) {
                SpiritSenses.particles(server, ParticleTypes.FALLING_WATER, at.x + way.x * far, at.y, at.z + way.z * far,
                        2, 0.15, 0.1, 0.15, 0.0);
            }
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        LivingEntity foe = getTarget();
        if (art == TAJO) {
            cuts(server, art, ticks, way, 4.1, 80.0F, 0.6F, 1.0F);
        } else if (art == DEDO && ticks <= 2 * EVERY) {
            if (ticks % EVERY == EVERY - FIXED && foe != null) {
                reaim(foe.getBoundingBox().getCenter().subtract(chest()));
            } else if (ticks % EVERY == 0) {
                harmed().clear();
                SpiritSenses.play(this, SoundEvents.FIREWORK_ROCKET_BLAST, getSoundSource(), 1.0F, 1.8F, false);
                Vec3 from = chest();
                trail(server, SHOT, from, line(server, art, SPIRIT, from, way, 17.0, 0.2, 0.2F, one -> false));
            }
        } else if (art == PINZA && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.IRON_TRAPDOOR_CLOSE, getSoundSource(), 1.5F, 0.6F, false);
            for (LivingEntity caught : sweep(server, art, BLOW, flat(way), 4.8, 70.0F, 0.0F)) {
                caught.setDeltaMovement(Vec3.ZERO);
                caught.hurtMarked = true;
                caught.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HELD, 5), this);
            }
        } else if (art == CHORRO && ticks < SPRAYS) {
            sprays(server, art, sprays(way, ticks));
        }
    }

    /** The jet on one tick: that way, till a wall stops it, whom it meets thrown back; a shield takes it once. */
    private void sprays(ServerLevel server, Art art, Vec3 way) {
        if (tickCount % 3 == 0) {
            SpiritSenses.play(this, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, getSoundSource(), 1.0F, 1.6F, false);
        }
        Vec3 from = chest(), to = SpiritClip.clip(server, new ClipContext(from, from.add(way.scale(JET)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).block().getLocation();
        trail(server, WATER, from.add(way), to);
        SpiritSenses.particles(server, ParticleTypes.SPLASH, to.x, to.y, to.z, 12, 0.3, 0.3, 0.3, 0.1);
        sweep(server, art, SPIRIT, way, JET, 8.0F, 1.2F);
    }

    /** Where the jet goes on this tick of it, from his left to his right about that way. */
    private static Vec3 sprays(Vec3 way, int ticks) {
        return flat(way).yRot((float) Math.toRadians(ARC * (0.5F - ticks / (SPRAYS - 1.0F))));
    }
}
