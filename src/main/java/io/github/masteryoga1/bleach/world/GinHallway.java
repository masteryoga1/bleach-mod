package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.soul.SafeLanding;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The hallway in Gin's control room, by which he shifted Las Noches' halls about. Whoever walks down it to its end comes out
 * before another place in Las Noches, never on ground somebody keeps: whichever it likes, or the one that soul has set at the
 * screens on his desk. Each soul sets its own, till it leaves the game. Nothing of it is saved.
 */
public final class GinHallway {
    /** A place it leads to: the last part of its name's key, where it lets a soul out, and which way that faces. */
    public record Stop(String id, Vec3 at, float yaw) {
        /** Its name. */
        public Component name() {
            return Component.translatable("hallway.bleach." + id);
        }
    }

    private static final int Y = HuecoMundoPlan.LEVEL_Y;
    private static final float SOUTH = 0.0F, WEST = 90.0F, NORTH = 180.0F, EAST = -90.0F;
    /** Every one, in the order the screens go through them: each before the way in, facing it. */
    public static final List<Stop> STOPS = List.of(new Stop("court", new Vec3(0.5, Y, -13.0), SOUTH),
            new Stop("throne_room", new Vec3(-5.5, HuecoMundoPlan.DOME_TOP_Y, 0.5), EAST),
            new Stop("sexta_palace", new Vec3(-29.5, Y, 12.5), SOUTH),
            new Stop("aaroniero_hall", new Vec3(-21.5, Y, -13.5), NORTH),
            new Stop("szayelaporro_laboratory", new Vec3(-7.5, Y, 18.0), SOUTH),
            new Stop("zommari_hall", new Vec3(40.0, Y, 0.5), SOUTH),
            new Stop("nnoitra_floor", new Vec3(0.5, Y, 28.5), EAST),
            new Stop("yammy_rooms", new Vec3(22.5, Y, -7.0), NORTH),
            new Stop("harribel_court", new Vec3(33.5, Y, 80.0), EAST),
            new Stop("baraggan_hall", new Vec3(35.5, Y, -80.0), EAST),
            new Stop("starrk_ground", new Vec3(-35.5, Y, -80.0), WEST),
            new Stop("dordoni_hall", new Vec3(-35.5, Y, 80.0), WEST),
            new Stop("cirucci_hall", new Vec3(-68.5, Y, 46.0), WEST),
            new Stop("gantenbainne_hall", new Vec3(-5.5, Y, 82.0), WEST),
            new Stop("orihime_cell", new Vec3(85.0, Y, -29.5), NORTH),
            new Stop("medical_wing", new Vec3(85.0, Y, 29.5), SOUTH),
            new Stop("tosen_room", new Vec3(-5.5, Y, -81.0), WEST));
    /** How many columns from its end it takes a soul. */
    private static final int ENDS = 2;
    private static final Map<UUID, Integer> SET = new HashMap<>();
    private static final Set<UUID> HEARD = new HashSet<>();

    private GinHallway() {
    }

    /** Whether this cell is in Gin's control room. */
    static boolean inRoom(ServerLevel level, BlockPos at) {
        return level.dimension() == BleachWorlds.HUECO_MUNDO && HuecoMundoPlan.GIN_ROOM.isInside(at);
    }

    /** This soul lays a hand on his screens: the next place, or the one before if it sneaks; past the last, none. */
    public static void turns(ServerLevel level, Player soul, BlockPos at) {
        int places = STOPS.size() + 1, set = SET.getOrDefault(soul.getUUID(), STOPS.size());
        int next = Math.floorMod(set + (soul.isShiftKeyDown() ? -1 : 1), places);
        if (next == STOPS.size()) {
            SET.remove(soul.getUUID());
        } else {
            SET.put(soul.getUUID(), next);
        }
        Stop stop = set(soul);
        soul.displayClientMessage((stop == null ? Component.translatable("message.bleach.hallway.unset")
                : Component.translatable("message.bleach.hallway.set", stop.name())).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        level.playSound(null, at, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4F, stop == null ? 0.9F : 1.4F);
    }

    /** Where this soul has set it to lead, or null if nowhere. */
    @Nullable
    public static Stop set(Player soul) {
        Integer set = SET.get(soul.getUUID());
        return set == null ? null : STOPS.get(set);
    }

    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        SET.remove(event.getEntity().getUUID());
        HEARD.remove(event.getEntity().getUUID());
    }

    /** Whoever is at its end is let out elsewhere. Its mouth breathes dark motes while anyone is by. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer soul) || !inRoom(soul.serverLevel(), soul.blockPosition())) {
            return;
        }
        BoundingBox way = HuecoMundoPlan.GIN_HALLWAY;
        if (soul.tickCount % 4 == 0) {
            soul.serverLevel().sendParticles(soul, ParticleTypes.REVERSE_PORTAL, false, way.minX() + 2.0, way.minY() + 2.0,
                    way.getCenter().getZ(), 6, 0.6, 1.2, 1.0, 0.02);
        }
        if (atEnd(soul.blockPosition()) && soul.isAlive() && !soul.isSpectator() && !soul.isPassenger()) {
            Stop stop = set(soul);
            walks(soul, stop != null ? stop : STOPS.get(soul.getRandom().nextInt(STOPS.size())), stop == null);
        }
    }

    /** Whether this cell is at its end. */
    public static boolean atEnd(BlockPos at) {
        return HuecoMundoPlan.GIN_HALLWAY.isInside(at) && at.getX() < HuecoMundoPlan.GIN_HALLWAY.minX() + ENDS;
    }

    /** Lets this soul out there, by chance or not, if it may stand there. True if it is there. */
    public static boolean walks(ServerPlayer soul, Stop stop, boolean chance) {
        ServerLevel level = soul.serverLevel();
        if (!open(level, soul, stop)) {
            if (soul.tickCount % 20 == 0) {
                soul.displayClientMessage(Component.translatable("message.bleach.hallway.wall").withStyle(ChatFormatting.GRAY), true);
            }
            return false;
        }
        level.playSound(null, soul.blockPosition(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 1.0F, 0.5F);
        soul.teleportTo(level, stop.at.x, stop.at.y, stop.at.z, Set.of(), stop.yaw, 0.0F);
        soul.resetFallDistance();
        level.playSound(null, BlockPos.containing(stop.at), SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.0F, 0.5F);
        soul.displayClientMessage(Component.translatable("message.bleach.hallway.taken", stop.name()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        if (chance && HEARD.add(soul.getUUID())) {
            soul.sendSystemMessage(Component.translatable("message.bleach.hallway.voice").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        Milestones.grant(soul, Milestones.GIN_HALLWAY);
        return true;
    }

    /** Whether this soul may stand there now, on a floor and in nothing, no lava or fire either. Loads its chunk. */
    static boolean open(ServerLevel level, ServerPlayer soul, Stop stop) {
        AABB box = EntityDimensions.scalable(0.6F, 1.8F).makeBoundingBox(stop.at);
        BlockPos floor = BlockPos.containing(stop.at).below();
        return level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                && level.noCollision(box) && !level.containsAnyLiquid(box) && !SafeLanding.isHarmful(level, soul, box);
    }
}
