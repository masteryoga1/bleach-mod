package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.LongBlade;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Cloud;
import io.github.masteryoga1.bleach.soul.Korose;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Shinsō's blade, run out by a mock whose ticks are given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ShinsoTests {
    private ShinsoTests() {
    }

    /** The key's answer to this soul, whole. */
    private static GatherResult press(Player gin) {
        SoulLogic.get(gin).setReiryoku(SoulLogic.get(gin).maxReiryoku());
        return ShikaiEvents.gather(gin);
    }

    /** What each of these has lost, in tenths, once the ticks from one after the press to another have run. */
    private static List<Integer> run(GameTestHelper helper, Player gin, int first, int last, List<Husk> foes) {
        long now = helper.getLevel().getGameTime();
        for (int tick = first; tick <= last; tick++) {
            ShikaiEvents.tickArt(helper.getLevel(), gin, SoulLogic.get(gin), now + tick);
        }
        return foes.stream().map(WhirlTests::lost).toList();
    }

    private static List<LongBlade> blades(GameTestHelper helper, Player gin) {
        return blades(helper, gin, 16.0);
    }

    private static List<LongBlade> blades(GameTestHelper helper, Player gin, double about) {
        return helper.getLevel().getEntities(ModEntities.LONG_BLADE.get(), gin.getBoundingBox().inflate(about),
                blade -> blade.owner() == gin);
    }

    /** Whether every blade of his is home and gone within so many of its own ticks, which its chunk may not give it yet. */
    private static boolean backIn(GameTestHelper helper, Player gin, int ticks) {
        List<LongBlade> out = blades(helper, gin, 60.0);
        for (int tick = 0; tick < ticks; tick++) {
            out.stream().filter(blade -> !blade.isRemoved()).forEach(LongBlade::tick);
        }
        return !out.isEmpty() && out.stream().allMatch(LongBlade::isRemoved);
    }

    /**
     * Tapped, it is levelled for 5 ticks, runs 6 blocks a tick through all three in its line, and past the one beside it,
     * throws them back along it, stands at the wall 15 blocks off, and is home after its fourth, and its look soon after.
     * It costs 8%, and can go again 50 ticks after. Kills: another tick, pace, harm or price; one that stops at the first; a body struck again each tick; no
     * throw; a wait from the press; a blade never drawn, drawn short, or left standing.
     */
    @GameTest(template = "field", timeoutTicks = 160)
    public static void itRunsThroughAllInItsWay(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 4.5, 8.0), WhirlTests.husk(helper, 7.0, 8.0),
                WhirlTests.husk(helper, 12.0, 8.0), WhirlTests.husk(helper, 7.0, 5.5));
        Player gin = WhirlTests.wielder(helper, ZanpakutoSpirits.SHINSO, 1.5);
        SoulData data = SoulLogic.get(gin);
        List<Object> log = new ArrayList<>(List.of(press(gin), Math.round(10.0F * (data.maxReiryoku() - data.reiryoku()))));
        ShikaiEvents.fire(gin);
        log.addAll(List.of(run(helper, gin, 0, 4, foes), run(helper, gin, 5, 5, foes)));
        Vec3 driven = foes.get(0).getDeltaMovement();
        helper.assertTrue(driven.x > 0.6 && Math.abs(driven.z) < 0.01, "it threw the first " + driven);
        log.addAll(List.of(run(helper, gin, 6, 8, foes), press(gin), blades(helper, gin).stream().map(blade ->
                Math.round(blade.getX() - gin.getX())).toList(), run(helper, gin, 9, 9, foes), backIn(helper, gin, 2)));
        helper.startSequence().thenExecuteAfter(58, () -> log.add(press(gin)));
        helper.startSequence().thenExecuteAfter(59, () -> {
            log.add(press(gin));
            GatherResult yes = GatherResult.GATHERING, wait = GatherResult.COOLDOWN;
            helper.assertTrue(log.equals(List.of(yes, 408, List.of(0, 0, 0, 0), List.of(182, 182, 0, 0),
                    List.of(0, 0, 182, 0), wait, List.of(15L), List.of(0, 0, 0, 0), true, wait, yes)), "the blade gave " + log);
            // A soul whose zanpakutō is reset is not kept waiting by what its last spirit's art left.
            Cloud.end(data, helper.getLevel().getGameTime(), 50);
            helper.assertTrue(press(gin) == wait, "it went again at once");
            ShikaiEvents.forgetWaits(data);
            helper.assertTrue(press(gin) == yes, "a reset left a wait");
        }).thenSucceed();
    }

    /**
     * Held, it swings after his look 6 degrees a tick and cuts who stands some 40 degrees round, once and for less, but
     * nobody the thrust met or a wall hides. It is home on the 34th tick of it, and at once when he turns his back on it, or
     * the blade is not where he is. Kills: a swing as quick as his eyes; the thrust's harm for it; a body cut each tick; a
     * wall that hides nobody; one held for ever, or behind him.
     */
    @GameTest(template = "field")
    public static void heldItSwingsAfterHisLook(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 7.5, 3.0), WhirlTests.husk(helper, 12.0, 8.0),
                WhirlTests.husk(helper, 2.5, 2.0));
        helper.setBlock(2, 2, 4, Blocks.STONE);
        helper.setBlock(2, 3, 4, Blocks.STONE);
        Player gin = WhirlTests.wielder(helper, ZanpakutoSpirits.SHINSO, 2.5);
        SoulData data = SoulLogic.get(gin);
        List<Object> log = new ArrayList<>(List.of(press(gin), run(helper, gin, 0, 8, foes)));
        GrimmjowKitTests.face(gin, -180.0F);
        log.addAll(List.of(run(helper, gin, 9, 13, foes), run(helper, gin, 14, 15, foes), run(helper, gin, 16, 38, foes),
                data.isGathering(), run(helper, gin, 39, 39, foes), data.isGathering()));
        helper.assertTrue(log.equals(List.of(GatherResult.GATHERING, List.of(0, 182, 0), List.of(0, 0, 0),
                List.of(104, 0, 0), List.of(0, 0, 0), true, List.of(0, 0, 0), false)), "the blade gave " + log);
        for (int end = 0; end < 2; end++) {
            Player other = WhirlTests.wielder(helper, ZanpakutoSpirits.SHINSO, 2.5);
            press(other);
            run(helper, other, 0, 9, foes);
            boolean out = SoulLogic.get(other).isGathering();
            if (end == 0) {
                GrimmjowKitTests.face(other, 90.0F);
            } else {
                blades(helper, other).forEach(LongBlade::discard);
            }
            run(helper, other, 10, 10, foes);
            helper.assertTrue(out && !SoulLogic.get(other).isGathering(), "it is out still, " + (end == 0 ? "behind him"
                    : "with no blade there"));
        }
        helper.succeed();
    }

    /**
     * A raised shield takes the thrust, loses it none of its health and sends the blade home, though the key is still down;
     * the foe behind it is not touched. Kills: a blade that goes round a shield, through it, or wears it down each tick.
     */
    @GameTest(template = "field")
    public static void aShieldTurnsItBack(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 6.0, 8.0), WhirlTests.husk(helper, 9.0, 8.0));
        GrimmjowKitTests.face(foes.get(0), 90.0F);
        foes.get(0).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        foes.get(0).startUsingItem(InteractionHand.MAIN_HAND);
        Player gin = WhirlTests.wielder(helper, ZanpakutoSpirits.SHINSO, 1.5);
        helper.startSequence().thenExecuteAfter(8, () -> {
            List<Object> log = List.of(press(gin), run(helper, gin, 0, 5, foes), SoulLogic.get(gin).isGathering(),
                    run(helper, gin, 6, 12, foes));
            helper.assertTrue(log.equals(List.of(GatherResult.GATHERING, List.of(0, 0), false, List.of(0, 0))),
                    "against a shield the blade gave " + log);
        }).thenSucceed();
    }

    /**
     * Kamishini no Yari, blade 25, is Shinsō's blade out at once: levelled for 2 ticks, 24 blocks out on the first and 48 on
     * the second, straight up here, where there is room, through a husk 40 blocks off, for half as much harm again. Held, it
     * swings 12 degrees a tick, so the husk that is cut on the sixth tick of Shikai's swing is on the third. It costs the
     * same 8%, and there is a spirit's body to fight for it. Kills: Shikai's reach, pace, wait or swing; its harm; a swing
     * that passes over a body between two of its lines.
     */
    @GameTest(template = "field")
    public static void hisBankaiIsOutBeforeItIsSeen(GameTestHelper helper) {
        Husk high = WhirlTests.husk(helper, 2.5, 8.0);
        high.setNoGravity(true);
        Player gin = bankai(helper);
        SoulData data = SoulLogic.get(gin);
        gin.setPos(gin.position().add(0.0, 40.0, 0.0)); // Over the field, whose roof would stop it.
        high.setPos(gin.position().add(0.0, 40.0, 0.0));
        gin.setXRot(-90.0F);
        Husk low = WhirlTests.husk(helper, 4.5, 8.0);
        low.setPos(gin.position().add(0.0, 10.0, 0.0));
        List<Object> log = new ArrayList<>(List.of(press(gin), Math.round(10.0F * (data.maxReiryoku() - data.reiryoku())),
                ZanpakutoTests.model(gin.getMainHandItem())));
        log.addAll(List.of(run(helper, gin, 0, 2, List.of(high)), run(helper, gin, 3, 3, List.of(high)),
                blades(helper, gin, 60.0).stream().map(blade -> Math.round(blade.getY() - gin.getEyeY())).toList()));
        helper.assertTrue(log.equals(List.of(GatherResult.GATHERING, 408, 25, List.of(0), List.of(274), List.of(49L))),
                "straight up, the blade gave " + log);
        // The sliver is the first body's it met, though it has gone on through another.
        helper.assertTrue(Korose.in(gin, data, helper.getLevel().getGameTime()) == low, "the sliver is not in the first");

        List<Husk> foes = List.of(WhirlTests.husk(helper, 7.5, 3.0), WhirlTests.husk(helper, 12.0, 8.0));
        Player other = bankai(helper);
        press(other);
        List<Object> swing = new ArrayList<>(List.of(run(helper, other, 0, 3, foes)));
        GrimmjowKitTests.face(other, -180.0F);
        swing.addAll(List.of(run(helper, other, 4, 5, foes), run(helper, other, 6, 6, foes)));
        helper.assertTrue(swing.equals(List.of(List.of(0, 274), List.of(0, 0), List.of(156, 0))), "it swung for " + swing);
        ZanpakutoSpirit.Bankai named = ZanpakutoTests.spirit(helper, ZanpakutoSpirits.SHINSO).bankai().orElseThrow();
        helper.assertTrue(named.entity().equals(Optional.of(BleachMod.id("person_spirit")))
                && Language.getInstance().getOrDefault("zanpakuto.bleach.shinso.bankai").equals("Kamishini no Yari"),
                "his Bankai is " + named);
        for (String each : List.of("models/item/kamishini_no_yari.json", "textures/item/kamishini_no_yari.png",
                "textures/entity/shinso_spirit.png")) {
            BankaiFormTests.asset(helper, each);
        }
        helper.succeed();
    }

    /** A mock where {@link WhirlTests#wielder} stands them, facing east, in Shinsō's Bankai. */
    private static Player bankai(GameTestHelper helper) {
        Player gin = BankaiReleaseTests.reached(helper, ZanpakutoSpirits.SHINSO);
        BankaiSpiritTests.stand(helper, gin, new Vec3(2.5, 2.0, 8.0));
        GrimmjowKitTests.face(gin, -90.0F);
        BankaiReleaseTests.toBankai(helper, gin);
        gin.tickCount += ShikaiEvents.SETTLE_TICKS;
        return gin;
    }

    /**
     * Butō: Renjin is five thrusts, one each 4 ticks from the fourth, each at once at the end of its reach and where he looks
     * then: three into one husk and two into another, each 0.4 of a Getsuga Tenshō's base and half again, 15.64 at a maximum
     * of 510, though the last blow is not yet over for the body. Each blade draws back by itself. Kills: a thrust more or
     * fewer; one where he looked first; a body its last blow shields; a blade left standing.
     */
    @GameTest(template = "field")
    public static void fiveThrustsGoWhereHeLooks(GameTestHelper helper) {
        double harm = 0.4 * 1.5 * (8.0 + 0.8 * Math.sqrt(510.0));
        Husk first = BankaiArtsTests.stout(helper, 8, 4), second = BankaiArtsTests.stout(helper, 8, 10);
        Player gin = BankaiArtsTests.wielder(helper, ZanpakutoSpirits.SHINSO, 2);
        BankaiArtsTests.face(gin, first);
        BankaiArtsTests.comesTo(helper, gin, ShikaiEvents.Result.ART, "Butō: Renjin");
        run(helper, gin, 1, 3, List.of());
        BankaiArtsTests.lost(helper, first, 0.0, "before the first thrust, the husk");
        run(helper, gin, 4, 13, List.of());
        BankaiArtsTests.lost(helper, first, 3.0 * harm, "after three thrusts, the first husk");
        BankaiArtsTests.face(gin, second);
        run(helper, gin, 14, 30, List.of());
        BankaiArtsTests.lost(helper, first, 3.0 * harm, "in the end, the first husk");
        BankaiArtsTests.lost(helper, second, 2.0 * harm, "in the end, the second husk");
        helper.assertTrue(backIn(helper, gin, 2), "a blade is still out");
        helper.succeed();
    }

    /**
     * Korose undoes the one body his last thrust ran through first, a second after the word, for 5 of a Getsuga Tenshō's base
     * and half again, 195.51 at a maximum of 510, behind a wall and a raised shield too, and nobody else the thrust met. With
     * no sliver out, one that is spent, or one too far off it is refused and costs nothing, and one is used up by the word.
     * Kills: a sliver in all it met, or in whom he looks at; harm at once; a wall or a shield that keeps it out; one for ever.
     */
    @GameTest(template = "field")
    public static void theSliverUndoesWhoBearsIt(GameTestHelper helper) {
        double harm = 5.0 * 1.5 * (8.0 + 0.8 * Math.sqrt(510.0));
        Husk struck = BankaiArtsTests.stout(helper, 6, 4), behind = BankaiArtsTests.stout(helper, 10, 4);
        Player gin = BankaiArtsTests.wielder(helper, ZanpakutoSpirits.SHINSO, 3);
        SoulData data = SoulLogic.get(gin);
        long now = helper.getLevel().getGameTime();
        BankaiArtsTests.face(gin, struck);
        gin.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, gin, ShikaiEvents.Result.NO_SLIVER, "the word with no sliver out");
        press(gin);
        ShikaiEvents.fire(gin);
        run(helper, gin, 0, 4, List.of());
        helper.assertTrue(struck.getHealth() < 200.0F && behind.getHealth() < 200.0F, "the thrust did not meet both");
        helper.assertTrue(Korose.in(gin, data, now + Korose.LASTS - 1) == struck
                && Korose.in(gin, data, now + Korose.LASTS) == null, "the sliver is not in the first, or not for 10 seconds");
        Vec3 stood = struck.position();
        struck.setPos(stood.add(0.0, 60.0, 0.0));
        data.setReiryoku(data.maxReiryoku());
        BankaiArtsTests.comesTo(helper, gin, ShikaiEvents.Result.NO_SLIVER, "the word to one out of its reach");
        helper.assertTrue(data.reiryoku() == data.maxReiryoku(), "the refusals cost him");
        struck.setPos(stood);
        List.of(struck, behind).forEach(husk -> husk.setHealth(200.0F));
        for (int y = 2; y < 5; y++) {
            helper.setBlock(4, y, 4, Blocks.STONE);
        }
        struck.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        struck.startUsingItem(InteractionHand.MAIN_HAND);
        BankaiArtsTests.comesTo(helper, gin, ShikaiEvents.Result.ART, "the word");
        helper.assertTrue(Math.abs(data.reiryoku() / data.maxReiryoku() - 0.6F) < 1.0E-3 && Korose.in(gin, data, now) == null,
                "the word left " + data.reiryoku() + ", or the sliver");
        run(helper, gin, 1, 19, List.of());
        BankaiArtsTests.lost(helper, struck, 0.0, "before the second is out, the husk");
        run(helper, gin, 20, 20, List.of());
        BankaiArtsTests.lost(helper, struck, harm, "a second after the word, the husk");
        BankaiArtsTests.lost(helper, behind, 0.0, "the husk behind it");
        helper.succeed();
    }
}
