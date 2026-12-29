package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import io.github.masteryoga1.bleach.world.GinHallway;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests of Gin's control room and of where the hallway in it leads. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GinHallwayTests extends NamedEspadaSupport {
    private GinHallwayTests() {
    }

    /** What the plan has in this cell: a palace's, the halls' or the shell's, as they lie over one another, or null for none. */
    private static Object laid(BlockPos at) {
        int x = at.getX(), y = at.getY(), z = at.getZ();
        HuecoMundoPlan.Hall hall = HuecoMundoPlan.Palace.LAID.stream().map(palace -> palace.at(x, y, z)).filter(Objects::nonNull)
                .findFirst().orElse(HuecoMundoPlan.hallsAt(x, y, z));
        return hall == HuecoMundoPlan.Hall.CUT ? null : hall != null ? hall : HuecoMundoPlan.shellAt(x, y, z);
    }

    /** Test GH1. His room: a way in at its door, past the desk, whose four screens may be reached, and down the hallway to its end. */
    @GameTest(template = "empty")
    public static void aWhiteRoomWithAHallway(GameTestHelper helper) {
        HuecoMundoPlan.Palace room = HuecoMundoPlan.Palace.GIN;
        int y = HuecoMundoPlan.LEVEL_Y, east = HuecoMundoPlan.GIN_ROOM.maxX(), north = HuecoMundoPlan.GIN_ROOM.minZ();
        List<BlockPos> path = new ArrayList<>();
        for (int x = east; x > east - 13; x--) {
            path.add(new BlockPos(x, y, north + 13));
        }
        for (int z = north + 13; z > north + 10; z--) {
            path.add(new BlockPos(east - 12, y, z));
        }
        for (int x = east - 12; x > east - 17; x--) {
            path.add(new BlockPos(x, y, north + 11));
        }
        for (int x = east - 16; x >= HuecoMundoPlan.GIN_HALLWAY.minX(); x--) {
            path.add(new BlockPos(x, y, north + 13));
        }
        for (BlockPos at : path) {
            helper.assertTrue(FraccionTests.clear(room, at) && room.at(at.getX(), y - 1, at.getZ()) != null, "no way at " + at.toShortString());
        }
        int screens = 0, ends = 0;
        for (BlockPos at : BlockPos.betweenClosed(east - 27, y, north, east, y + 10, north + 27)) {
            HuecoMundoPlan.Hall hall = room.at(at.getX(), at.getY(), at.getZ());
            if (hall == HuecoMundoPlan.Hall.SCREEN) {
                screens++;
                helper.assertTrue(at.getY() == y + 1 && room.at(at.getX() + 1, at.getY(), at.getZ()) == null, "a screen is out of reach");
            }
            if (GinHallway.atEnd(at)) {
                ends++;
                helper.assertTrue(hall == null && room.at(HuecoMundoPlan.GIN_HALLWAY.minX() - 1, at.getY(), at.getZ()) == HuecoMundoPlan.Hall.TRIM,
                        "its end stands open at " + at.toShortString());
            }
        }
        helper.assertTrue(screens == 4 && ends == 2 * 4 * 5, screens + " screens and " + ends + " cells at its end");
        helper.succeed();
    }

    /** Test GH2. Each place it leads to is named, in the open on a floor, on nobody's ground, and near one; and every kept one's is among them. */
    @GameTest(template = "empty")
    public static void itLetsASoulOutOnNobodysGround(GameTestHelper helper) {
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8);
        Set<String> led = new HashSet<>();
        for (GinHallway.Stop stop : GinHallway.STOPS) {
            helper.assertTrue(led.add(stop.id()) && lang.contains("\"hallway.bleach." + stop.id() + "\""), stop.id() + " has no name, or two places");
            Vec3 to = stop.at();
            for (double dx : new double[] {-0.3, 0.3}) {
                for (double dz : new double[] {-0.3, 0.3}) {
                    BlockPos at = BlockPos.containing(to.x + dx, to.y, to.z + dz);
                    helper.assertTrue(laid(at) == null && laid(at.above()) == null, stop.id() + " is in " + laid(at) + " at " + at.toShortString());
                    helper.assertTrue(HuecoMundoPlan.Palace.ALL.stream().noneMatch(palace -> palace.holds(at.getX(), at.getY(), at.getZ())),
                            stop.id() + " is on somebody's ground");
                    boolean sand = to.y == HuecoMundoPlan.LEVEL_Y && Math.hypot(to.x, to.z) > HuecoMundoPlan.LAS_NOCHES_RADIUS + 1;
                    helper.assertTrue(sand || laid(at.below()) != null, stop.id() + " has no floor at " + at.toShortString());
                }
            }
            HuecoMundoPlan.Palace palace = HuecoMundoPlan.Palace.byId(stop.id());
            helper.assertTrue(palace == null || palace.box().inflatedBy(8).isInside(BlockPos.containing(to)), stop.id() + " is far from it");
        }
        for (EspadaKeeper keeper : EspadaKeeper.kept()) {
            HuecoMundoPlan.Palace palace = keeper.ground().palace();
            helper.assertTrue(led.contains(palace.id()) || palace == HuecoMundoPlan.Palace.CROWN, "it leads nowhere near " + keeper.id());
        }
        helper.succeed();
    }

    /** Test GH3. A hand on the screens sets the next place, a sneaking one the one before, for that soul alone, and past the last none. */
    @GameTest(template = "field")
    public static void eachSoulSetsItsOwn(GameTestHelper helper) {
        List<Component> told = new ArrayList<>();
        Vec3 at = helper.absoluteVec(new Vec3(8.0, 2.0, 8.0));
        Player one = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 100.0F, at, told),
                two = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.HOLLOW, 100.0F, at, told);
        for (GinHallway.Stop stop : GinHallway.STOPS) {
            GinHallway.turns(helper.getLevel(), one, BlockPos.containing(at));
            helper.assertTrue(GinHallway.set(one) == stop && GinHallway.set(two) == null
                    && GateTests.says(told.removeLast(), "message.bleach.hallway.set", -1), "it leads to " + GinHallway.set(one) + ", not " + stop);
        }
        GinHallway.turns(helper.getLevel(), one, BlockPos.containing(at));
        helper.assertTrue(GinHallway.set(one) == null && GateTests.says(told.removeLast(), "message.bleach.hallway.unset", -1), "it has no end");
        one.setShiftKeyDown(true);
        GinHallway.turns(helper.getLevel(), one, BlockPos.containing(at));
        helper.assertTrue(GinHallway.set(one) == GinHallway.STOPS.getLast(), "it does not go back");
        one.setShiftKeyDown(false);
        GinHallway.turns(helper.getLevel(), one, BlockPos.containing(at));
        helper.succeed();
    }

    /** Test GH4. It lets a soul out there, facing the way it says, with an advancement; where a block stands, lava or fire, or no floor, it does not. */
    @GameTest(template = "field")
    public static void itEndsInAWall(GameTestHelper helper) {
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        Vec3 from = soul.position(), to = helper.absoluteVec(new Vec3(11.5, 2.0, 8.5));
        GinHallway.Stop stop = new GinHallway.Stop("court", to, 90.0F), high = new GinHallway.Stop("court", to.add(0.0, 2.0, 0.0), 90.0F);
        for (Block there : List.of(Blocks.STONE, Blocks.LAVA, Blocks.FIRE)) {
            helper.setBlock(11, there == Blocks.STONE ? 3 : 2, 8, there);
            helper.assertTrue(!GinHallway.walks(soul, stop, false) && soul.position().equals(from), "it lets a soul out into " + there);
            helper.setBlock(11, there == Blocks.STONE ? 3 : 2, 8, Blocks.AIR);
        }
        helper.assertTrue(!GinHallway.walks(soul, high, false), "it lets a soul out over nothing");
        helper.assertTrue(GinHallway.walks(soul, stop, true) && soul.position().distanceTo(to) < 0.01 && soul.getYRot() == 90.0F
                && DangaiTests.earned(soul, "gin_hallway"), "it lets nobody out: " + soul.position());
        helper.succeed();
    }
}
