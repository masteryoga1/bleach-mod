package io.github.masteryoga1.bleach.soul;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Rudbornn;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The Exequias, who put to death whoever Las Noches wants rid of: a soul that fells one kept at a post there may have them
 * after it ({@code exequias_chance}). They come out of the dark near it, {@link Rudbornn} and his skull soldiers, and go
 * again once he is beaten, the soul is dead or away from him for {@link #GONE_TICKS}, or after {@link #LATE_TICKS}. One hunt
 * for a soul at a time, kept in memory only, as those who come are.
 */
public final class Exequias {
    /** Ticks from the word of it to their coming, and how long they look for a place to come out of if there is none. */
    public static final int WAIT_TICKS = 300, TRIES_TICKS = 1200;
    /** How long they stay with their quarry out of reach, and at all. */
    public static final int GONE_TICKS = 400, LATE_TICKS = 7200;
    /** How far from its hunter their quarry is out of reach, how far off they come, and how far over or under it. */
    public static final double REACH = 72.0;
    private static final double NEAREST = 8.0, FURTHEST = 16.0;
    private static final int RISE = 6, TRIES = 24;

    private static final List<Exequias> ACTIVE = new ArrayList<>();

    private final ServerLevel level;
    private final ServerPlayer quarry;
    @Nullable
    private Rudbornn his;
    private int age, gone;
    private final int wait;
    private final double nearest, furthest;
    private boolean over;

    private Exequias(ServerPlayer quarry, int wait, double nearest, double furthest) {
        this.level = quarry.serverLevel();
        this.quarry = quarry;
        this.wait = wait;
        this.nearest = nearest;
        this.furthest = furthest;
    }

    public static void register(IEventBus bus) {
        bus.addListener((ServerTickEvent.Post event) -> {
            if (!ACTIVE.isEmpty()) {
                List.copyOf(ACTIVE).forEach(Exequias::tick);
                ACTIVE.removeIf(each -> each.over);
            }
        });
        bus.addListener((ServerStoppedEvent event) -> ACTIVE.clear());
    }

    /** They hear that this one, kept at a post, has fallen to these souls: in Hueco Mundo they may come for one of them. */
    public static void hears(NamedEspada fallen, List<UUID> by) {
        if (!by.isEmpty() && fallen.level() instanceof ServerLevel server && server.dimension() == BleachWorlds.HUECO_MUNDO) {
            ServerPlayer soul = server.getServer().getPlayerList().getPlayer(by.get(fallen.getRandom().nextInt(by.size())));
            if (soul != null && soul.level() == server) {
                maySend(soul);
            }
        }
    }

    /** Sends them after this soul, by the chance in the config. Whether they come. */
    public static boolean maySend(ServerPlayer soul) {
        return soul.getRandom().nextDouble() < BleachConfig.get(BleachConfig.EXEQUIAS_CHANCE) && begin(soul, WAIT_TICKS) != null;
    }

    /** Whether they can be sent after this soul here and now. */
    public static boolean mayCome(ServerPlayer soul) {
        return soul.isAlive() && soul.level().getDifficulty() != Difficulty.PEACEFUL && HollowPlayerLogic.survivalRules(soul)
                && SoulLogic.hasSoul(soul) && SoulLogic.seesSpirits(soul) && of(soul) == null;
    }

    /** Sends them after this soul, to be there in this many ticks; or null if they cannot be ({@link #mayCome}). */
    @Nullable
    public static Exequias begin(ServerPlayer soul, int wait) {
        return begin(soul, wait, NEAREST, FURTHEST);
    }

    /** As {@link #begin(ServerPlayer, int)}, coming out of the dark between these distances from it. */
    @Nullable
    public static Exequias begin(ServerPlayer soul, int wait, double nearest, double furthest) {
        if (!mayCome(soul)) {
            return null;
        }
        Exequias hunt = new Exequias(soul, wait, nearest, furthest);
        ACTIVE.add(hunt);
        hunt.tell("begins");
        return hunt;
    }

    /** The hunt after this soul, or null. */
    @Nullable
    public static Exequias of(ServerPlayer soul) {
        return ACTIVE.stream().filter(each -> !each.over && each.quarry.getUUID().equals(soul.getUUID())).findFirst().orElse(null);
    }

    private void tick() {
        age++;
        boolean here = quarry.isAlive() && !quarry.isRemoved() && quarry.level() == level && HollowPlayerLogic.survivalRules(quarry);
        if (!here || level.getDifficulty() == Difficulty.PEACEFUL) {
            end("gone");
        } else if (his == null) {
            if (age >= wait && age % 20 == 0 && !come() && age > wait + TRIES_TICKS) {
                end("gone");
            }
        } else if (his.isBeaten()) {
            end("won");
        } else if (his.isRemoved()) {
            end("gone"); // Killed by a command, or his chunk went from under him.
        } else {
            gone = quarry.closerThan(his, REACH) ? 0 : gone + 1;
            if (gone >= GONE_TICKS || age >= wait + LATE_TICKS) {
                end("gone");
            } else if (age % 40 == 0 && his.getTarget() == null && his.canAttack(quarry)) {
                his.setTarget(quarry);
            }
        }
    }

    /** Out of the dark somewhere near their quarry. Whether there was a place for them. */
    private boolean come() {
        Vec3 at = SpawnSpots.floorNear(level, quarry, ModEntities.RUDBORNN.get(), nearest, furthest, TRIES, RISE);
        Rudbornn comes = at == null ? null : ModEntities.RUDBORNN.get().create(level);
        if (comes == null) {
            return false;
        }
        Vec3 to = quarry.position().subtract(at);
        comes.moveTo(at.x, at.y, at.z, (float) (Math.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0F, 0.0F);
        comes.setUp(ArrancarRank.NONE, level.random, ArrancarNpc.NEVER);
        if (!level.addFreshEntity(comes)) {
            return false;
        }
        his = comes;
        SpiritSenses.particles(level, ParticleTypes.SQUID_INK, at.x, at.y + 1.0, at.z, 60, 1.2, 0.8, 1.2, 0.02);
        SpiritSenses.play(comes, SoundEvents.WITHER_SKELETON_AMBIENT, comes.getSoundSource(), 1.6F, 0.6F, false);
        comes.comesFor(quarry);
        return true;
    }

    /** Ends it now, told so to their quarry: he goes back into the dark, and his with him. */
    private void end(String how) {
        if (over) {
            return;
        }
        over = true;
        if (his != null && !his.isBeaten() && !his.isRemoved()) {
            SpiritSenses.particles(level, ParticleTypes.SQUID_INK, his.getX(), his.getY(0.5), his.getZ(), 40, 0.6, 0.8, 0.6, 0.02);
            his.remove(Entity.RemovalReason.DISCARDED);
        }
        tell(how);
    }

    /** Calls them off. */
    public void end() {
        end("gone");
    }

    public boolean over() {
        return over;
    }

    /** He who leads them, once they are there. */
    @Nullable
    public Rudbornn leader() {
        return his;
    }

    private void tell(String key) {
        if (!quarry.hasDisconnected()) {
            quarry.sendSystemMessage(Component.translatable("message.bleach.exequias." + key).withStyle(ChatFormatting.GRAY));
        }
    }
}
