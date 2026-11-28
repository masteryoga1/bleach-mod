package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowTier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * A named Espada of Las Noches: an Arrancar NPC who holds a seat of his own. Each is a type and a class of his own,
 * since an NPC's goals are made while the superclasses construct it, before any field of its own is set, so what
 * makes him himself must be a constant of his class ({@link #row}). He keeps the NPC's blade, Sonído, Bala, Cero and
 * Hierro, and a Privaron Espada's numbers in the config ({@code [arrancar.npc.privaron]}) but his health.
 *
 * <p>None of a Número's ties binds him. His seat is never unseated ({@link #heldRank}), and his rank, no Número's and
 * no Privaron's, never kneels, leads or is recalled. He never lives in the halls, leaves only when killed, and takes
 * no arrival's room. His death counts as no Número's and drops nothing, and no Caja Negación holds him. Never saved,
 * he goes with his chunk, and no portal takes him. A rule elsewhere that leaves him out by his class asks
 * {@code instanceof NamedEspada}, so one search finds them all.
 */
public abstract class NamedEspada extends ArrancarNpc {
    /** What makes one named Espada himself: his seat, the form he rose from, his reiryoku, his health's setting. */
    public record Row(int seat, HollowTier origin, float maxReiryoku, ModConfigSpec.DoubleValue health) {
    }

    protected NamedEspada(EntityType<? extends NamedEspada> type, Level level) {
        super(type, level);
    }

    /** His row, a constant of his class. */
    protected abstract Row row();

    /** His own seat, whatever rank he is given or loads. */
    @Override
    protected ArrancarRank heldRank(ArrancarRank given) {
        return new ArrancarRank(0, row().seat());
    }

    @Override
    protected HollowTier rollOrigin(RandomSource random) {
        return row().origin();
    }

    @Override
    protected float rollMaxReiryoku(RandomSource random) {
        return row().maxReiryoku();
    }

    @Override
    protected double baseHealth() {
        return BleachConfig.get(row().health());
    }

    /** Set up as any NPC is, but to stay until killed, whatever time he is given to leave. */
    @Override
    public void setUp(ArrancarRank rank, RandomSource random, long leaveAt) {
        super.setUp(rank, random, NEVER);
    }

    /** He never lives in the halls: his home is his own. */
    @Override
    public void makeResident() {
    }

    /** He leaves only when killed, so no time to leave is ever set. */
    @Override
    public void setLeaveAt(long time) {
        super.setLeaveAt(NEVER);
    }

    /** Loaded, as by a summons with data, he keeps no leader, pledge, residence or time to leave. */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        standAlone();
    }

    /** No boss leaves loot: nothing drops from him, not even the piece of uniform a Número's kill may drop. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
    }

    /** No portal takes him, as none takes another boss: he stays in the world he was brought to. */
    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    /** His own name, on the server as on a client, where a plain NPC's on the server is its rank. */
    @Override
    protected Component getTypeName() {
        return getType().getDescription();
    }
}
