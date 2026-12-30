package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.HollowEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.Nature;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Kinshara's flower and its wire, on empty fields. Losses are in tenths, of husks that wear nothing. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class KinsharaTests {
    private KinsharaTests() {
    }

    private static int total(List<String> log, int which) {
        return log.stream().mapToInt(each -> Integer.parseInt(each.substring(each.indexOf('[') + 1, each.length() - 1).split(", ")[which]))
                .sum();
    }

    /**
     * The flower takes hold of the first it meets, and does nothing more as long as the key is held; let go, it bursts, on
     * that one and on who stands near, harder the longer it was tuned, and throws them; who stands off is spared. Kills: a
     * burst at the throw; one by itself at once; a flower that goes through whom it meets.
     */
    @GameTest(template = "field")
    public static void theLongerTunedTheHarder(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 10.0, 8.0), WhirlTests.husk(helper, 12.0, 8.0), WhirlTests.husk(helper, 10.0, 14.0));
        Player rose = WhirlTests.wielder(helper, ZanpakutoSpirits.KINSHARA, 4.0);
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(rose, false)));
        List<String> held = KazeshiniTests.run(helper, rose, 0, 40, foes);
        ShikaiEvents.fire(rose);
        List<String> played = KazeshiniTests.run(helper, rose, 41, 60, foes);
        log.addAll(List.of(held.size(), total(held, 0), played));
        log.add(foes.stream().map(foe -> foe.getDeltaMovement().y > 0.2).toList());
        log.add(KazeshiniTests.press(rose, false).getFirst());
        helper.assertTrue(log.equals(List.of(List.of(GatherResult.GATHERING, 408), 1, 104, List.of("41=[417, 417, 0]"),
                List.of(true, true, false), GatherResult.COOLDOWN)), "it gave " + log);
        helper.succeed();
    }

    /**
     * Let go at once it still flies, holds on to the wall it meets, and bursts there, at its least; held for ever it sounds by
     * itself. Kills: a throw that is lost when the key comes up; a flower that hangs there as long as he likes.
     */
    @GameTest(template = "field")
    public static void onAWallToo(GameTestHelper helper) {
        for (int y = 2; y < 5; y++) {
            for (int z = 6; z < 11; z++) {
                helper.setBlock(12, y, z, Blocks.STONE);
            }
        }
        List<Husk> foes = List.of(WhirlTests.husk(helper, 11.0, 10.0));
        Player rose = WhirlTests.wielder(helper, ZanpakutoSpirits.KINSHARA, 4.0);
        KazeshiniTests.press(rose, false);
        ShikaiEvents.fire(rose);
        List<String> log = KazeshiniTests.run(helper, rose, 0, 30, foes);
        ShikaiEvents.forgetWaits(SoulLogic.get(rose));
        KazeshiniTests.press(rose, false);
        List<String> held = KazeshiniTests.run(helper, rose, 0, 90, foes);
        ShikaiEvents.forgetWaits(SoulLogic.get(rose));
        helper.assertTrue(log.size() == 1 && total(log, 0) > 208 && total(log, 0) < 240 && held.size() == 1 && total(held, 0) == 417
                && KazeshiniTests.press(rose, false).getFirst() == GatherResult.GATHERING, "it gave " + log + " and " + held);
        helper.succeed();
    }

    /**
     * The wire is played at whom he looks at, holds him, and draws closer five times, the last the hardest; nobody else is
     * touched, and it asks for somebody. Kills: a wire at nobody; one that cuts all who stand near.
     */
    @GameTest(template = "field")
    public static void fiveNotes(GameTestHelper helper) {
        Player rose = WhirlTests.wielder(helper, ZanpakutoSpirits.KINSHARA, 4.0);
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(rose, true).getFirst()));
        List<Husk> foes = List.of(WhirlTests.husk(helper, 10.0, 8.0), WhirlTests.husk(helper, 11.0, 9.0));
        log.add(KazeshiniTests.press(rose, true));
        log.add(KazeshiniTests.run(helper, rose, 0, 60, foes));
        log.add(foes.stream().map(foe -> foe.hasEffect(ModEffects.BAKUDO_HELD)).toList());
        log.add(KazeshiniTests.press(rose, true).getFirst());
        helper.assertTrue(log.equals(List.of(GatherResult.NOBODY, List.of(GatherResult.GATHERING, 459),
                List.of("5=[39, 0]", "15=[39, 0]", "25=[39, 0]", "35=[39, 0]", "45=[130, 0]"), List.of(true, false),
                GatherResult.COOLDOWN)), "it gave " + log);
        helper.succeed();
    }

    /** A Hollow purified where a jukebox plays stirs what leads to it, and one where it does not, does not. */
    @GameTest(template = "field")
    public static void musicLeadsToIt(GameTestHelper helper) {
        BlockPos at = new BlockPos(12, 2, 12);
        helper.setBlock(at, Blocks.JUKEBOX);
        List<Integer> log = new ArrayList<>();
        for (boolean plays : new boolean[] {false, true}) {
            if (plays) {
                ((JukeboxBlockEntity) helper.getBlockEntity(at)).setTheItem(new ItemStack(Items.MUSIC_DISC_CAT));
            }
            SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 40.0F);
            Player soul = ZanpakutoTests.mock(helper, data);
            soul.moveTo(helper.absoluteVec(new Vec3(5.5, 2.0, 3.5)));
            soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
            HollowEvents.onPurified(soul, HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 8, 3), soul.getMainHandItem());
            log.add(data.zanpakuto().affinity(Nature.MELODY));
        }
        helper.setBlock(at, Blocks.AIR); // Else it plays on for the tests beside this one.
        helper.assertTrue(log.equals(List.of(0, 2)), "it gave " + log);
        helper.succeed();
    }
}
