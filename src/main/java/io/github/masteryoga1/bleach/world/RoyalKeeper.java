package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.entity.RoyalGuard;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SafeLanding;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Keeps each of the Royal Guard at its place in its palace ({@link ReiokyuPlan#SEATS}), as {@link OfficerKeeper} keeps the
 * officers of the Gotei 13: none is saved, so each goes with its chunk and is made anew as that comes back. One made by
 * {@code /summon} has an id of its own, and is left alone.
 */
public final class RoyalKeeper {
    private RoyalKeeper() {
    }

    /** Once a second, never on the game-test server, whose tests keep them by hand. */
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel palace = event.getServer().getLevel(BleachWorlds.REIOKYU);
        if (palace != null && event.getServer().getTickCount() % 20 == 0 && !(event.getServer() instanceof GameTestServer)) {
            for (RoyalGuard.Person person : RoyalGuard.Person.values()) {
                keep(palace, person);
            }
        }
    }

    /**
     * One look at the place of this one: the Guard who stands there after it, or null while its chunk is not ready, or where
     * nothing under its place would hold it. Loads no chunk.
     */
    @Nullable
    public static RoyalGuard keep(ServerLevel palace, RoyalGuard.Person person) {
        Vec3 post = post(person);
        ChunkPos chunk = new ChunkPos(BlockPos.containing(post));
        RoyalGuard standing = palace.getEntity(id(person)) instanceof RoyalGuard guard ? guard : null;
        if (palace.getChunkSource().getChunkNow(chunk.x, chunk.z) == null || !palace.areEntitiesLoaded(chunk.toLong())
                || !palace.isPositionEntityTicking(chunk.getWorldPosition())) {
            return null;
        }
        RoyalGuard guard = standing != null ? standing : ModEntities.ROYAL_GUARD.get().create(palace);
        if (guard == null) {
            return null;
        }
        guard.setPerson(person);
        // From a little over it, as there may be a carpet there. What a player pours out or builds about the place does not
        // send its keeper away: it stands there all the same.
        Vec3 spot = SafeLanding.landingSpot(guard, palace, post.add(0.0, 1.0, 0.0));
        if (spot == null && palace.getBlockState(BlockPos.containing(post).below()).blocksMotion()) {
            spot = post;
        }
        if (spot == null) {
            guard.discard();
            return null;
        }
        // Set down anew only where it does not stand yet, as it turns its head back from whoever it looks at.
        if (!guard.position().equals(spot)) {
            guard.moveTo(spot.x, spot.y, spot.z, yaw(person), 0.0F);
        }
        if (standing != null) {
            return standing;
        }
        guard.setUUID(id(person));
        return palace.tryAddFreshEntityWithPassengers(guard) ? guard : null;
    }

    /** Where this one stands, its back to what it keeps. */
    public static Vec3 post(RoyalGuard.Person person) {
        return Vec3.atBottomCenterOf(ReiokyuPlan.SEATS.get(person.island()));
    }

    /** The way this one faces: to the front of its palace, but on the mountain to the south, where the stairs come up. */
    public static float yaw(RoyalGuard.Person person) {
        return (person == RoyalGuard.Person.ICHIBE ? Direction.SOUTH : person.island().front().rotate(Direction.NORTH)).toYRot();
    }

    /** The id of the one kept there, always the same. */
    public static UUID id(RoyalGuard.Person person) {
        return UUID.nameUUIDFromBytes(("bleach:royal_guard/" + person.key()).getBytes(StandardCharsets.UTF_8));
    }
}
