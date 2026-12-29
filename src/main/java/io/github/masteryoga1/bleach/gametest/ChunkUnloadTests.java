package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import java.lang.reflect.Field;
import java.util.Queue;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The unloading of chunks, which a world must come to the end of as it is saved. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ChunkUnloadTests {
    private static final int ENOUGH = 1000;

    private ChunkUnloadTests() {
    }

    /** An unload that puts itself back in the queue has one turn a tick, however much time there is, and the next its own. */
    @GameTest(template = "empty")
    @SuppressWarnings("unchecked")
    public static void anUnloadThatWaitsHoldsUpNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(Level.END);
        Queue<Runnable> unloads;
        try {
            Field field = ChunkMap.class.getDeclaredField("unloadQueue");
            field.setAccessible(true);
            unloads = (Queue<Runnable>) field.get(level.getChunkSource().chunkMap);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        int[] turns = {0, 0};
        unloads.add(new Runnable() {
            @Override
            public void run() {
                // It gives up some time, so that a server without the fix fails here and does not hang.
                if (++turns[0] < ENOUGH) {
                    unloads.add(this);
                }
            }
        });
        unloads.add(() -> turns[1]++);
        level.getChunkSource().tick(() -> true, false);
        helper.assertTrue(turns[0] == 1 && turns[1] == 1, "the waiting unload had " + turns[0] + " turns in a tick, the next " + turns[1]);
        level.getChunkSource().tick(() -> true, false);
        helper.assertTrue(turns[0] == 2, "the waiting unload was forgotten: " + turns[0]);
        turns[0] = ENOUGH;
        helper.succeed();
    }
}
