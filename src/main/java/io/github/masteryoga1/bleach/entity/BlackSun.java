package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Noose;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import javax.annotation.Nullable;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The great black orb of chains that hangs over Fushi no Kōjō, with a rope down to its wielder's neck and one to his foe's.
 * It floats over the middle of the two, and does nothing by itself ({@link Noose}).
 */
public final class BlackSun extends Summoned {
    private static final EntityDataAccessor<Integer> DATA_WIELDER =
            SynchedEntityData.defineId(BlackSun.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TIED =
            SynchedEntityData.defineId(BlackSun.class, EntityDataSerializers.INT);
    /** How high over their heads it hangs, the share of the way there it goes in a tick, and how far off it leaps instead. */
    private static final double HIGH = 7.0, DRIFTS = 0.15, LEAPS = 24.0;
    /** Ticks it takes to gather to its full size. */
    private static final float GROWS = 25.0F;

    public BlackSun(EntityType<? extends BlackSun> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    /** One over this wielder, added to the level. */
    public static BlackSun out(ServerLevel level, Player wielder) {
        BlackSun sun = new BlackSun(ModEntities.BLACK_SUN.get(), level);
        sun.wielder = wielder;
        sun.entityData.set(DATA_WIELDER, wielder.getId());
        sun.setPos(Noose.over(level, wielder, HIGH));
        level.addFreshEntity(sun);
        SpiritSenses.play(sun, SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5F, 1.6F, false);
        return sun;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_WIELDER, 0);
        builder.define(DATA_TIED, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            follow();
            return;
        }
        if (!isFollowed() || !Noose.has(wielder, this)) {
            SpiritSenses.play(this, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.0F, 0.6F, false);
            discard();
            return;
        }
        LivingEntity foe = Noose.tied(wielder, SoulLogic.get(wielder));
        entityData.set(DATA_TIED, foe == null ? 0 : foe.getId());
        Vec3 way = Noose.over(level, wielder, HIGH).subtract(position());
        setPos(position().add(way.length() > LEAPS ? way : way.scale(DRIFTS)));
    }

    /** Whose it is, as a client knows him, or null. */
    @Nullable
    public LivingEntity wearer() {
        return level().getEntity(entityData.get(DATA_WIELDER)) instanceof LivingEntity his ? his : null;
    }

    /** Whom it holds, or null. */
    @Nullable
    public LivingEntity tied() {
        return level().getEntity(entityData.get(DATA_TIED)) instanceof LivingEntity his ? his : null;
    }

    /** How much of it has gathered, up to 1. */
    public float grown(float partialTick) {
        return Math.min(1.0F, (tickCount + partialTick) / GROWS);
    }
}
