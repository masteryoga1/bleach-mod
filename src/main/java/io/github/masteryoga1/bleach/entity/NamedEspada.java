package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * A named Espada of Las Noches: an Arrancar NPC who holds a seat of his own. Each is a type and a class of his own,
 * since an NPC's goals are made while the superclasses construct it, before any field of its own is set, so what
 * makes him himself must be a constant of his class ({@link #row}). He keeps the NPC's blade, Sonído, Bala, Cero and
 * Hierro, and a Privaron Espada's numbers in the config ({@code [arrancar.npc.privaron]}) but his health.
 *
 * <p>None of a Número's ties binds him. His seat is never unseated ({@link #heldRank}), and his rank, no Número's and
 * no Privaron's, never kneels, leads or is recalled. He never lives in the halls and takes no arrival's room. His death
 * counts as no Número's and drops nothing, and neither a Caja Negación nor a player's Negación holds him. Never saved,
 * he goes with his chunk, and no portal takes him. A rule elsewhere that leaves him out by his class asks
 * {@code instanceof NamedEspada}, so one search finds them all.
 *
 * <p>He is beaten, not slain ({@link BossFloor}): the blow that leaves him at a tenth of his health is his fall
 * ({@link #fall}), crediting each soul whose own blow took his health since he was last whole; a Hollow's or a
 * zanpakutō spirit's lands but credits no one, and no mundane creature's touches him, as none touches a spirit. Then
 * no blow lands, he fights no more, and his next tick a Negación lifts him away. Only what passes every floor (a
 * command's kill, the void) kills him, crediting no one.
 */
public abstract class NamedEspada extends ArrancarNpc implements BossFloor.Floored, BossBar.Gauged {
    /** The share of his health no blow takes him below: the blow that leaves him there is his fall. */
    public static final float FALL_SHARE = 0.1F;
    /** The puffs of ink where he goes, should no light hold him or one let him go. */
    private static final int INK = 24;

    /** What makes one named Espada himself: his seat, origin, reiryoku, health's setting and bar's colour. */
    public record Row(int seat, HollowTier origin, float maxReiryoku, ModConfigSpec.DoubleValue health,
                      BossEvent.BossBarColor colour) {
    }

    /** His bar, as full as his health above his floor. */
    private final BossBar bar;
    /** The souls whose blows have landed on him since he was last whole, by id, so a respawned one is still known. */
    private final Set<UUID> strikers = new LinkedHashSet<>();
    /** Fallen: at his floor, fighting no more, to be lifted away. Server side; never saved, as he is not. */
    private boolean beaten;
    /** Whether a light has held him since his fall: once it lets him go, he is gone. */
    private boolean lifted;

    protected NamedEspada(EntityType<? extends NamedEspada> type, Level level) {
        super(type, level);
        bar = new BossBar(this, "bossbar.bleach." + EntityType.getKey(type).getPath(), row().colour(),
                BossEvent.BossBarOverlay.PROGRESS);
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

    /** Set up as any NPC is, but to stay until beaten or killed, whatever time he is given to leave. */
    @Override
    public void setUp(ArrancarRank rank, RandomSource random, long leaveAt) {
        super.setUp(rank, random, NEVER);
    }

    /** He never lives in the halls: his home is his own. */
    @Override
    public void makeResident() {
    }

    /** He leaves only when beaten or killed, so no time to leave is ever set. */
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

    // ---- His fall ----

    /** Beaten, to be lifted away: from his fall on, no blow lands on him and he steps nowhere. Server side. */
    public boolean isBeaten() {
        return beaten;
    }

    /** His bar. */
    public BossBar bossBar() {
        return bar;
    }

    /** A tenth of his health: no blow but one past every floor takes him below it ({@link BossFloor}). */
    @Override
    public float floor() {
        return getMaxHealth() * FALL_SHARE;
    }

    /** A blow has left him on his floor: his fall, once, the soul of that blow among those it credits. */
    @Override
    public void atFloor(DamageSource source) {
        if (!beaten && level() instanceof ServerLevel server) {
            struckBy(source);
            fall(server);
        }
    }

    /** As full as his health above his floor, so his bar is empty at his fall. */
    @Override
    public float gauge() {
        float floor = floor();
        return (getHealth() - floor) / Math.max(1.0E-3F, getMaxHealth() - floor);
    }

    /** A blow that took health is noted by its soul, for his fall. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        float before = getHealth();
        if (!super.hurt(source, amount)) {
            return false;
        }
        if (getHealth() < before) {
            struckBy(source);
        }
        return true;
    }

    /** Beaten, no blow lands; none ever does that no creature struck (a cactus, lava), but /kill and the void still do. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (beaten || !(source.getEntity() instanceof LivingEntity));
    }

    /** Beaten, he steps nowhere, not even aside from the blow that felled him. */
    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return !beaten && super.sonido(direction, distance, minDistance);
    }

    /** Beaten, he fights no one, so no goal that ticks after his fall, in the tick of it, takes a target. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !beaten && super.canAttack(target);
    }

    /**
     * Server side, with no AI too. Beaten, a Negación holds him from his next tick, and once it lets him go, or if none
     * could, he goes in a puff of ink, no death. Whole, he forgets who struck him, once a second.
     */
    @Override
    public void tick() {
        if (beaten && level() instanceof ServerLevel server && !isRemoved() && !Negacion.held(this)) {
            if (lifted || Negacion.lift(server, this) == null) {
                SpiritSenses.particles(server, ParticleTypes.SQUID_INK, getX(), getY() + getBbHeight() * 0.5, getZ(), INK,
                        getBbWidth() * 0.5, getBbHeight() * 0.5, getBbWidth() * 0.5, 0.02);
                discard();
                return;
            }
            lifted = true;
        }
        super.tick();
        if (level() instanceof ServerLevel && !isRemoved()) {
            if (!beaten && tickCount % 20 == 0 && getHealth() >= getMaxHealth()) {
                strikers.clear();
            }
            bar.tick();
        }
    }

    /** One who stops seeing him loses his bar at once. */
    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.forget(player);
    }

    /** Notes this blow's soul, if it may be credited: a player with a soul, by survival's rules, never a machine's. */
    private void struckBy(DamageSource source) {
        if (!beaten && source.getEntity() instanceof Player player && !(player instanceof FakePlayer)
                && HollowPlayerLogic.survivalRules(player) && SoulLogic.hasSoul(player)) {
            strikers.add(player.getUUID());
        }
    }

    /**
     * His fall, once. Each soul noted, on the server now (a respawned one too), alive, with a soul and by survival's
     * rules, grows as for slaying an Arrancar of his reiatsu, gains a Privaron Espada's experience and earns his
     * advancement, named by his type's id, once however many blows it struck. Then he fights no more and his bar goes.
     */
    private void fall(ServerLevel server) {
        beaten = true;
        for (UUID id : strikers) {
            ServerPlayer player = server.getServer().getPlayerList().getPlayer(id);
            if (player != null && player.isAlive() && HollowPlayerLogic.survivalRules(player) && SoulLogic.hasSoul(player)) {
                SoulData data = SoulLogic.get(player);
                SoulLogic.grow(data, HollowLogic.killGrowth(soul().maxReiryoku(), data.maxReiryoku(), false));
                player.giveExperiencePoints(BleachConfig.get(ArrancarNpcLogic.numbers(kind()).xp()));
                Milestones.grant(player, EntityType.getKey(getType()).getPath());
            }
        }
        strikers.clear();
        setTarget(null);
        getNavigation().stop();
        bar.setHidden(true);
    }
}
