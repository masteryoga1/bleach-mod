package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.Cloud;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Senbonzakura's petals, sent out by a mock and moved by the tick the game gives a soul with an art out. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SenbonzakuraTests {
    private SenbonzakuraTests() {
    }

    /** A mock a block above the floor at its west side, its eyes on this husk's middle, Senbonzakura released and out. */
    private static Player petals(GameTestHelper helper, Husk foe) {
        Player player = ZanpakutoTests.named(helper, ZanpakutoSpirits.SENBONZAKURA);
        BankaiSpiritTests.stand(helper, player, new Vec3(1.5, 3.0, 4.5));
        QuincyArtsTests.face(player, foe.getBoundingBox().getCenter());
        helper.assertTrue(ShikaiEvents.release(player) == ShikaiEvents.Result.RELEASED
                && ZanpakutoTests.model(player.getMainHandItem()) == 7
                && ShikaiEvents.gather(player) == ShikaiEvents.GatherResult.GATHERING, "no petals left Senbonzakura's hilt");
        return player;
    }

    /**
     * At 0.3 a tick the petals reach a husk 8 blocks off on their 22nd tick, then follow at 0.12, and cut each half second:
     * 5.213, of which its armour lets 5.130 by. It is gone from them after the second cut, and they are slow all the same.
     * Spared are one in their way 1.7 from him, and one over stone, which his eyes see and they do not. They cost 4% a second
     * till let go, then fly home, free, and the next must wait. A soul gone to another world, or sealed, has none. Kills: an
     * art its gate forgets; no ring; sight from his eyes; a cut each tick; no drag, or one that ends as a body leaves; petals
     * that never come home or are paid for on the way; a wait but of 20 ticks; and any out past either end.
     */
    @GameTest(template = "field")
    public static void petalsCutWhereHeLooksAndNeverBesideHim(GameTestHelper helper) {
        helper.setBlock(10, 3, 4, Blocks.STONE);
        Husk foe = MenosTests.husk(helper, 9, 4), near = MenosTests.husk(helper, 3, 4), over = MenosTests.husk(helper, 10, 4);
        over.setPos(over.position().add(0.0, 2.0, 0.0));
        Player byakuya = petals(helper, foe), gone = petals(helper, foe), sealed = petals(helper, foe);
        Player rested = petals(helper, foe);
        SoulData data = SoulLogic.get(byakuya);
        Vec3 hilt = Cloud.placeOf(data);
        float full = data.reiryoku();
        String cuts = "";
        for (int tick = 1; tick <= 50; tick++) {
            float health = foe.getHealth();
            foe.invulnerableTime = 0;
            ShikaiEvents.tickArt(helper.getLevel(), byakuya, data, helper.getLevel().getGameTime() + tick);
            cuts += foe.getHealth() < health ? tick + " " : "";
            foe.setPos(foe.position().add(0.0, 0.0, tick == 32 ? 6.0 : 0.0));
            helper.assertTrue(tick != 34 || Math.abs(hilt.distanceTo(Cloud.placeOf(data)) - 8.04) < 0.01,
                    "after two cuts the petals flew to " + Cloud.placeOf(data) + " from " + hilt);
            helper.assertTrue(tick != 36 || ShikaiEvents.fire(byakuya) == null && Cloud.placeOf(data) != null,
                    "the key let go loosed a crescent, or left no petals to fly home");
        }
        helper.assertTrue(cuts.equals("22 32 ") && Math.abs(foe.getHealth() - 9.74F) < 0.01F
                && near.getHealth() == 20.0F && over.getHealth() == 20.0F, "the petals cut at " + cuts + "and left "
                + foe.getHealth() + ", " + near.getHealth() + " beside him and " + over.getHealth() + " over stone");
        helper.assertTrue(Cloud.placeOf(data) == null && Math.abs(full - data.reiryoku() - 36.72F) < 0.01F,
                "36 ticks held cost " + (full - data.reiryoku()) + ", or the petals are out still");
        for (int home = 20; home >= 19; home--) {
            ShikaiEvents.fire(rested);
            ShikaiEvents.tickArt(helper.getLevel(), rested, SoulLogic.get(rested), helper.getLevel().getGameTime() - home);
            helper.assertTrue(ShikaiEvents.gather(rested) == (home == 20 ? ShikaiEvents.GatherResult.GATHERING
                    : ShikaiEvents.GatherResult.COOLDOWN), home + " ticks at home are too few, or enough, for the petals");
        }
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(gone, Level.OVERWORLD, Level.NETHER));
        ShikaiEvents.forceSeal(sealed, SoulLogic.get(sealed), null);
        helper.assertTrue(Cloud.placeOf(SoulLogic.get(gone)) == null && Cloud.placeOf(SoulLogic.get(sealed)) == null,
                "petals outlasted their wielder's world, or his seal");
        helper.succeed();
    }

    /** A shield turned to him takes every cut, though petals come to rest in its bearer's middle. Kills: cuts from there. */
    @GameTest(template = "field")
    public static void aShieldFacingHimTakesEveryCut(GameTestHelper helper) {
        Husk foe = MenosTests.husk(helper, 9, 4);
        GrimmjowKitTests.face(foe, 90.0F);
        foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        foe.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            Player byakuya = petals(helper, foe);
            SoulData data = SoulLogic.get(byakuya);
            for (int tick = 1; tick <= 45; tick++) {
                foe.invulnerableTime = 0;
                ShikaiEvents.tickArt(helper.getLevel(), byakuya, data, helper.getLevel().getGameTime() + tick);
            }
            helper.assertTrue(foe.isBlocking() && foe.getHealth() == 20.0F
                    && Cloud.placeOf(data).distanceTo(foe.getBoundingBox().getCenter()) < 0.01,
                    "behind its shield a husk has " + foe.getHealth() + " health left");
            helper.succeed();
        });
    }
}
