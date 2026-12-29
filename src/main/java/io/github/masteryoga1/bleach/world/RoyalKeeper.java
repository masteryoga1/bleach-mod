package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.entity.RoyalGuard;
import io.github.masteryoga1.bleach.entity.SoulKing;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SafeLanding;
import io.github.masteryoga1.bleach.world.ReiokyuPlan.Island;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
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
 * {@code /summon} has an id of its own, and is left alone. It keeps the Soul King in his crystal the same way.
 */
public final class RoyalKeeper {
    private static final UUID KING = UUID.nameUUIDFromBytes("bleach:soul_king".getBytes(StandardCharsets.UTF_8));

    private RoyalKeeper() {
    }

    /** Once a second, never on the game-test server, whose tests keep them by hand. */
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel palace = event.getServer().getLevel(BleachWorlds.REIOKYU);
        if (palace != null && event.getServer().getTickCount() % 20 == 0 && !(event.getServer() instanceof GameTestServer)) {
            for (RoyalGuard.Person person : RoyalGuard.Person.values()) {
                keep(palace, person);
            }
            keepKing(palace);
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
        if (standing != null && standing.foe() != null) {
            // It is back once its bout is over.
            return standing;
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

    /** The same for the Soul King in his crystal, whatever is left of that; null while its chunk is not ready. */
    @Nullable
    public static SoulKing keepKing(ServerLevel palace) {
        ChunkPos chunk = new ChunkPos(BlockPos.containing(ReiokyuPlan.THRONE));
        if (palace.getEntity(KING) instanceof SoulKing king) {
            return king;
        }
        if (palace.getChunkSource().getChunkNow(chunk.x, chunk.z) == null || !palace.areEntitiesLoaded(chunk.toLong())
                || !palace.isPositionEntityTicking(chunk.getWorldPosition())) {
            return null;
        }
        SoulKing king = SoulKing.of(palace);
        king.setUUID(KING);
        return palace.addFreshEntity(king) ? king : null;
    }

    /** Where this one stands, its back to what it keeps. */
    public static Vec3 post(RoyalGuard.Person person) {
        return Vec3.atBottomCenterOf(ReiokyuPlan.SEATS.get(person.island()));
    }

    /**
     * Where this one and a soul stand as they cross blades, or none if either place is built over or dug out, or if it is not
     * the one kept here: in the open before its palace, but on the mountain in the dojo and before it.
     */
    public static List<Vec3> openMarks(RoyalGuard guard) {
        if (!(guard.level() instanceof ServerLevel palace) || !guard.getUUID().equals(id(guard.person()))) {
            return List.of();
        }
        List<Vec3> open = new ArrayList<>();
        for (int z : guard.person() == RoyalGuard.Person.ICHIBE ? new int[] {-2, 7} : new int[] {-3, -13}) {
            Island island = guard.person().island();
            Vec3 mark = Vec3.atBottomCenterOf(island.place(0, guard.person() == RoyalGuard.Person.ICHIBE ? ReiokyuPlan.MOUNTAIN_UP : 0, z));
            Vec3 spot = SafeLanding.landingSpot(guard, palace, mark.add(0.0, 1.0, 0.0));
            if (spot == null || Math.abs(mark.y - spot.y) > 1.0) {
                return List.of();
            }
            open.add(spot);
        }
        return open;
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
