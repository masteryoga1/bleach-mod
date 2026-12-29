package io.github.masteryoga1.bleach.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import java.util.Queue;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps a world from hanging for ever at "Saving worlds". An unload that waits in the queue for a chunk that is wanted
 * again and still being made puts itself back at once (mc ChunkMap.scheduleUnload, ChunkMap.java:532). As the server
 * stops, the queue is worked off until it is empty (ChunkMap.java:517), and that unload goes round in it for ever: the
 * chunk needs the same thread to be finished. So each of them has one turn a tick, and the rest of the server its own.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {
    @WrapOperation(method = "processUnloads", at = @At(value = "INVOKE", target = "Ljava/util/Queue;poll()Ljava/lang/Object;"))
    private Object bleach$oneTurnEach(Queue<Runnable> unloads, Operation<Object> poll, @Share("turns") LocalIntRef turns) {
        // One more than are left, so that 0 is a queue not counted yet.
        int left = turns.get() == 0 ? unloads.size() + 1 : turns.get();
        if (left == 1) {
            turns.set(left);
            return null;
        }
        turns.set(left - 1);
        return poll.call(unloads);
    }
}
