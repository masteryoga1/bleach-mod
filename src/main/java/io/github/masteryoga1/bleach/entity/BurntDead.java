package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.soul.ZankaArt;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One of those Yamamoto's fire has burned, up out of the ground at a word of his Bankai ({@link ZankaArt}). It runs at the
 * nearest it sees that is a foe of its wielder's, or a further one if others are after that, burns it with all that is left in it, and is ash by that; with nobody to burn it
 * stands, until its time is over.
 */
public final class BurntDead extends Summoned {
    /** Ticks it takes to come up, and those it is out for in all. */
    public static final int RISES = 20, LASTS = 180;
    /** Blocks it runs in a tick, how high it climbs, and degrees it turns in one. */
    private static final double PACE = 0.36;
    private static final float CLIMBS = 1.1F, TURNS = 25.0F;
    /**
     * How far from it a foe may be, how much further one seems for each of the others that is after it, how near it burns one,
     * and the ticks from one look about to the next.
     */
    private static final double SEES = 16.0, CROWD = 4.0, REACH = 0.6;
    private static final int LOOKS = 10, SMOULDERS = 4;
    /** Ticks for which whom he struck is one he fights. */
    private static final int FIGHTS = 200;

    @Nullable
    private LivingEntity prey;

    public BurntDead(EntityType<? extends BurntDead> type, Level level) {
        super(type, level);
    }

    /** Has one come up here, on the ground if there is any, or else where he is. */
    public static void rise(ServerLevel level, Player wielder, Vec3 over) {
        BurntDead dead = new BurntDead(ModEntities.BURNT_DEAD.get(), level);
        dead.wielder = wielder;
        Vec3 ground = dead.ground(level, wielder, over), at = ground == null ? wielder.position() : ground;
        dead.moveTo(at.x, at.y, at.z, wielder.getYRot(), 0.0F);
        level.addFreshEntity(dead);
        dead.ash(level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            follow();
            return;
        }
        if (!isFollowed() || tickCount >= LASTS || !ZankaArt.has(wielder)) {
            fall(level);
            return;
        }
        if (tickCount % SMOULDERS == 0) {
            SpiritSenses.particles(level, ParticleTypes.SMALL_FLAME, getX(), getY() + 1.1, getZ(), 2, 0.2, 0.4, 0.2, 0.0);
        }
        if (tickCount < RISES) {
            return;
        }
        if (prey == null || tickCount % LOOKS == 0 || !isFoe(wielder, prey)) {
            AABB about = new AABB(position(), position()).inflate(SEES);
            List<LivingEntity> after = level.getEntitiesOfClass(BurntDead.class, about, each -> each != this && each.prey != null)
                    .stream().map(each -> each.prey).toList();
            Vec3 eyes = getEyePosition();
            prey = SpiritProjectiles.creaturesIn(level, about, each -> isFoe(wielder, each)
                            && CeroBeam.inTheOpen(level, eyes, each.getBoundingBox())).stream()
                    .min(Comparator.comparingDouble(each -> distanceTo(each) + CROWD * Collections.frequency(after, each)))
                    .orElse(null);
        }
        if (prey == null) {
            crawl(Vec3.ZERO);
            return;
        }
        Vec3 way = prey.position().subtract(position()), over = new Vec3(way.x, 0.0, way.z);
        turn(yawOf(way), TURNS);
        crawl(over.length() <= PACE ? over : over.normalize().scale(PACE));
        Vec3 chest = getBoundingBox().getCenter();
        if (getBoundingBox().inflate(REACH).intersects(prey.getBoundingBox())
                && CeroBeam.inTheOpen(level, chest, prey.getBoundingBox()) && ZankaArt.burn(level, wielder, prey)) {
            fall(level);
        }
    }

    /**
     * Whom it may run at: one his Cero could strike that is a monster, but for the kinds that may be calm, or is after him, or
     * whom he struck last, or who struck him, not long ago.
     */
    private static boolean isFoe(Player wielder, LivingEntity each) {
        return each.isAlive() && CeroBeam.mayStrike(wielder, each) && (each instanceof Enemy && !(each instanceof NeutralMob)
                || each instanceof Mob mob && mob.getTarget() == wielder
                || each == wielder.getLastHurtMob() && wielder.tickCount - wielder.getLastHurtMobTimestamp() < FIGHTS
                || each == wielder.getLastHurtByMob());
    }

    private void ash(ServerLevel level) {
        SpiritSenses.particles(level, ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.8, getZ(), 12, 0.3, 0.6, 0.3, 0.01);
    }

    /** It is ash again. */
    private void fall(ServerLevel level) {
        ash(level);
        SpiritSenses.play(this, SoundEvents.SKELETON_DEATH, SoundSource.PLAYERS, 0.7F, 0.6F, false);
        discard();
    }

    /** How far out of the ground it is, up to 1. */
    public float risen(float partialTick) {
        return Math.min(1.0F, (tickCount + partialTick) / RISES);
    }

    @Override
    public float maxUpStep() {
        return CLIMBS;
    }
}
