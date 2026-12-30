package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.TreasureFlower;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Fusagari;
import io.github.masteryoga1.bleach.soul.Sakasama;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.Result;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Sakashima Yokoshima Happō Fusagari, Sakanade's Bankai ({@link Fusagari}), on empty fields; its mist goes no further than
 * these. Losses are in tenths, of husks that wear nothing.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FusagariTests {
    private static final double RADIUS = 7.0;
    private static final Vec3 HERE = new Vec3(8.0, 2.0, 8.0);

    private FusagariTests() {
    }

    /** A soul whose flower stands about him in the middle of the field, at this stage of his mastery. */
    private static Player shinji(GameTestHelper helper, int stage) {
        Player his = BankaiArtsTests.wielder(helper, ZanpakutoSpirits.SAKANADE, stage);
        BankaiSpiritTests.stand(helper, his, HERE);
        GrimmjowKitTests.face(his, -90.0F);
        KidoTests.withConfig(BleachConfig.SAKANADE_MIST_RADIUS, RADIUS, () -> run(helper, his, 0, 0, List.of()));
        return his;
    }

    /** What each of these lost, tick by tick from now, where any lost anything. They are whole after each. */
    private static List<String> run(GameTestHelper helper, Player his, int first, int last, List<Husk> foes) {
        List<String> log = new ArrayList<>();
        for (int tick = first; tick <= last; tick++) {
            long now = helper.getLevel().getGameTime() + tick;
            ShikaiEvents.tickArt(helper.getLevel(), his, SoulLogic.get(his), now);
            ShikaiEvents.mindArts(helper.getLevel(), his, SoulLogic.get(his), now);
            List<Integer> lost = foes.stream().map(FusagariTests::lost).toList();
            if (lost.stream().anyMatch(gone -> gone != 0)) {
                log.add(lost.toString());
            }
        }
        return log;
    }

    private static int lost(LivingEntity foe) {
        int gone = Math.round(10.0F * (foe.getMaxHealth() - foe.getHealth()));
        foe.setHealth(foe.getMaxHealth());
        foe.invulnerableTime = 0;
        return gone;
    }

    private static List<TreasureFlower> flowers(GameTestHelper helper, Player his) {
        return helper.getLevel().getEntities(ModEntities.TREASURE_FLOWER.get(), his.getBoundingBox().inflate(40.0),
                (TreasureFlower flower) -> flower.owner() == his && !flower.isRemoved() && Fusagari.stands(his, flower))
                .stream().map(TreasureFlower.class::cast).toList();
    }

    /**
     * Two that stand together in the mist strike each other once a second, each with its own strength and more; one with
     * nobody in reach strikes nobody, and one outside of it is not touched. In the mist they lose him and go for nobody.
     * Kills: blows at him or at their own; one a tick; a mist that ends at nobody, or has them walk backwards too.
     */
    @GameTest(template = "field")
    public static void theyTakeEachOtherForFoes(GameTestHelper helper) {
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 11, 8), BankaiArtsTests.stout(helper, 12, 8),
                BankaiArtsTests.stout(helper, 5, 11), BankaiArtsTests.stout(helper, 14, 14));
        Player his = shinji(helper, 1);
        foes.forEach(foe -> foe.setTarget(his));
        run(helper, his, 1, 5, foes); // The first blow comes on one of these.
        List<String> log = run(helper, his, 6, 45, foes);
        helper.assertTrue(log.equals(List.of("[108, 108, 0, 0]", "[108, 108, 0, 0]")), "they lost " + log);
        List<Object> state = new ArrayList<>(List.of(foes.stream().map(Fusagari::misted).toList(),
                foes.stream().map(Sakasama::inverted).toList(), foes.stream().map(foe -> foe.getTarget() == his).toList()));
        foes.forEach(foe -> foe.setTarget(foe == foes.get(0) ? foes.get(1) : his));
        state.add(foes.stream().map(foe -> foe.getTarget() != null).toList());
        state.add(lost(his));
        helper.assertTrue(state.equals(List.of(List.of(true, true, true, false), List.of(false, false, false, false),
                List.of(false, false, false, true), List.of(false, false, false, true), 0)), "the mist gave " + state);
        helper.succeed();
    }

    /**
     * One he strikes may go for him, and for two seconds strikes nobody else; then it has lost him again. The flower keeps 13
     * of 20 parts of a blow off him; once he is out of it, it is gone, with all that its mist did, and nothing is kept off.
     * Kills: one that never knows him, or for good; a flower that shelters him wherever he is, or stays without him.
     */
    @GameTest(template = "field")
    public static void whomHeStrikesKnowsHim(GameTestHelper helper) {
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 9, 8), BankaiArtsTests.stout(helper, 10, 8));
        Player his = shinji(helper, 1);
        run(helper, his, 1, 5, foes);
        foes.get(0).hurt(his.damageSources().playerAttack(his), 1.0F);
        lost(foes.get(0));
        foes.forEach(foe -> foe.setTarget(his));
        List<Object> log = new ArrayList<>(List.of(foes.stream().map(foe -> foe.getTarget() == his).toList()));
        log.add(run(helper, his, 6, 38, foes));
        log.add(foes.get(0).getTarget() == his);
        run(helper, his, 39, 48, foes);
        log.add(foes.get(0).getTarget() == his);
        lost(his);
        his.hurt(foes.get(1).damageSources().mobAttack(foes.get(1)), 10.0F);
        log.add(lost(his));
        BankaiSpiritTests.stand(helper, his, new Vec3(3.0, 2.0, 8.0));
        run(helper, his, 49, 49, foes);
        log.add(flowers(helper, his).size());
        log.add(foes.stream().anyMatch(foe -> foe.hasEffect(ModEffects.INVERTED)));
        his.hurt(foes.get(1).damageSources().mobAttack(foes.get(1)), 10.0F);
        log.add(lost(his));
        helper.assertTrue(log.equals(List.of(List.of(true, false), List.of("[108, 0]"), true, false, 35, 0, false, 100)),
                "it came to " + log);
        helper.succeed();
    }

    /** The key has it open anew where he stands, and then not for twenty seconds; sneaking, it cuts whoever is in the mist. */
    @GameTest(template = "field")
    public static void theKeyRaisesItAnew(GameTestHelper helper) {
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 5, 8), BankaiArtsTests.stout(helper, 14, 14));
        Player his = shinji(helper, 1);
        BankaiSpiritTests.stand(helper, his, new Vec3(9.0, 2.0, 9.0));
        KidoTests.withConfig(BleachConfig.SAKANADE_MIST_RADIUS, RADIUS, () -> {
            helper.assertTrue(KazeshiniTests.press(his, false).getFirst() == GatherResult.GATHERING, "the key was refused");
            run(helper, his, 0, 5, foes);
        });
        List<TreasureFlower> flowers = flowers(helper, his);
        helper.assertTrue(flowers.size() == 1 && flowers.getFirst().position().distanceTo(his.position()) < 0.01,
                "the flower is not about him: " + flowers);
        Object again = KazeshiniTests.press(his, false).getFirst(), cut = KazeshiniTests.press(his, true).getFirst();
        List<Integer> lost = foes.stream().map(FusagariTests::lost).toList();
        helper.assertTrue(again == GatherResult.COOLDOWN && cut == GatherResult.GATHERING && lost.equals(List.of(235, 0)),
                again + ", " + cut + " and " + lost);
        helper.succeed();
    }

    /**
     * Called in the middle of a jump it stands on the ground under him, and he lands in it. Kills: a flower that opens in
     * the air, which he leaves as he comes down.
     */
    @GameTest(template = "field")
    public static void calledInAJumpItStandsOnTheGround(GameTestHelper helper) {
        Player his = shinji(helper, 1);
        BankaiSpiritTests.stand(helper, his, HERE.add(1.0, 1.25, 0.0));
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(his, false).getFirst()));
        BankaiSpiritTests.stand(helper, his, HERE.add(1.0, 0.0, 0.0));
        run(helper, his, 1, 6, List.of());
        log.add(flowers(helper, his).stream().map(flower -> flower.position().distanceTo(his.position()) < 0.01).toList());
        helper.assertTrue(log.equals(List.of(GatherResult.GATHERING, List.of(true))), "it gave " + log);
        helper.succeed();
    }

    /**
     * Tomogui wants two in the mist; then each of them strikes the other once, however far apart they were, and he is not
     * touched. Kills: a blow for who stands alone; one that wants them side by side.
     */
    @GameTest(template = "field")
    public static void tomoguiWantsTwo(GameTestHelper helper) {
        Husk one = BankaiArtsTests.stout(helper, 12, 8);
        Player his = shinji(helper, 2);
        run(helper, his, 1, 5, List.of());
        BankaiArtsTests.comesTo(helper, his, Result.NO_FELLOWS, "Tomogui with one");
        List<Husk> foes = List.of(one, BankaiArtsTests.stout(helper, 5, 11), BankaiArtsTests.stout(helper, 14, 14));
        run(helper, his, 6, 10, foes);
        BankaiArtsTests.comesTo(helper, his, Result.ART, "Tomogui with two");
        List<String> log = run(helper, his, 0, 30, foes);
        helper.assertTrue(log.equals(List.of("[343, 343, 0]")) && lost(his) == 0, "they lost " + log);
        helper.succeed();
    }

    /**
     * Rakka: the flower flies apart and cuts everybody who was in its mist, once, and leaves them in the inverted world; it is
     * gone then, though the Bankai is not. Kills: one that spares the flower, or whoever stands far from it.
     */
    @GameTest(template = "field")
    public static void rakkaTakesTheFlower(GameTestHelper helper) {
        Player his = shinji(helper, 3);
        run(helper, his, 1, 5, List.of());
        his.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, his, Result.NOBODY_MISTED, "Rakka at nobody");
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 12, 8), BankaiArtsTests.stout(helper, 5, 11),
                BankaiArtsTests.stout(helper, 14, 14));
        run(helper, his, 6, 10, foes);
        BankaiArtsTests.comesTo(helper, his, Result.ART, "Rakka");
        List<String> log = run(helper, his, 0, 40, foes);
        SoulData data = SoulLogic.get(his);
        helper.assertTrue(log.equals(List.of("[977, 977, 0]")) && flowers(helper, his).isEmpty() && data.isBankaiActive(),
                "they lost " + log + ", with " + flowers(helper, his));
        helper.assertTrue(foes.stream().map(Sakasama::inverted).toList().equals(List.of(true, true, false)),
                "not both are in the inverted world");
        helper.succeed();
    }
}
