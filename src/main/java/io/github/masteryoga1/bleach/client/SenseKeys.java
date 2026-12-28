package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.SensedPayload;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulState;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;

/**
 * The souls an Arrancar last felt with its Pesquisa, which this client outlines through walls in their
 * kinds' colours until their time is up (see {@link #marked}).
 */
public final class SenseKeys {
    /** The souls last felt, by entity id, each with its kind. All go together. */
    private static final Int2ObjectMap<SoulKind> MARKS = new Int2ObjectOpenHashMap<>();
    /** Client ticks the marks have left. */
    private static int marksLeft;
    /** The world the marks' ids belong to, and what this soul was as it felt them. */
    @Nullable
    private static ClientLevel markLevel;
    @Nullable
    private static SoulState markState;

    private SenseKeys() {
    }

    /** Called every client tick, after GateKeys. */
    static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.getConnection() == null) {
            clearMarks();
            return;
        }
        // They go at death (a same-world respawn keeps the world), with the world and with what the soul was.
        if (!MARKS.isEmpty() && (--marksLeft <= 0 || minecraft.level != markLevel || !player.isAlive()
                || player.isSpectator() || player.getData(SoulAttachments.SOUL).state() != markState)) {
            clearMarks();
        }
    }

    private static void clearMarks() {
        MARKS.clear();
        // Held on, the world would stay in memory past a dimension change.
        markLevel = null;
    }

    /** Outlines the souls just felt, in place of the last. */
    static void mark(SensedPayload payload) {
        clearMarks();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            markLevel = minecraft.level;
            markState = minecraft.player.getData(SoulAttachments.SOUL).state();
            marksLeft = payload.ticks();
            payload.marks().forEach(mark -> MARKS.put(mark.id(), mark.kind()));
        }
    }

    /** What this entity felt like, while it is outlined through walls for this player, or null (see {@code MinecraftMixin}). */
    @Nullable
    public static SoulKind marked(Entity entity) {
        return MARKS.isEmpty() || entity.level() != markLevel ? null : MARKS.get(entity.getId());
    }
}
