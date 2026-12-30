package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.KorogiDome;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Enma;
import io.github.masteryoga1.bleach.soul.Negacion;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Suzumushi's Bankai, Enma Kōrogi, whose wielder is a mock with its ticks given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class EnmaTests {
    private EnmaTests() {
    }

    /** So wide a dome, about the middle of the field, stays in it: a wider one takes in the creatures of the tests beside it. */
    private static final double RADIUS = 7.0;

    /** A mock in the middle of the field, in the Bankai, so far mastered, with his dome about him. */
    private static Player kaname(GameTestHelper helper, int stage) {
        Player his = BankaiArtsTests.wielder(helper, ZanpakutoSpirits.SUZUMUSHI, stage);
        BankaiSpiritTests.stand(helper, his, new Vec3(8.0, 2.0, 8.0));
        GrimmjowKitTests.face(his, -90.0F);
        narrow(() -> run(helper, his, 0, 0, List.of()));
        return his;
    }

    private static void narrow(Runnable raises) {
        KidoTests.withConfig(BleachConfig.SUZUMUSHI_DOME_RADIUS, RADIUS, raises);
    }

    /** What each of these lost, in tenths, tick by tick from now, where any lost anything. They are whole after each. */
    private static List<String> run(GameTestHelper helper, Player his, int first, int last, List<Husk> foes) {
        List<String> log = new ArrayList<>();
        for (int tick = first; tick <= last; tick++) {
            long now = helper.getLevel().getGameTime() + tick;
            ShikaiEvents.tickArt(helper.getLevel(), his, SoulLogic.get(his), now);
            ShikaiEvents.mindArts(helper.getLevel(), his, SoulLogic.get(his), now);
            List<Integer> lost = foes.stream().map(EnmaTests::lost).toList();
            if (lost.stream().anyMatch(gone -> gone != 0)) {
                log.add(tick + "=" + lost);
            }
        }
        return log;
    }

    private static int lost(Husk foe) {
        int gone = Math.round(10.0F * (foe.getMaxHealth() - foe.getHealth()));
        foe.setHealth(foe.getMaxHealth());
        foe.invulnerableTime = 0;
        return gone;
    }

    private static int cut(Player his, Husk foe) {
        foe.hurt(his.damageSources().playerAttack(his), 10.0F);
        return lost(foe);
    }

    private static List<KorogiDome> all(GameTestHelper helper, Player his) {
        return helper.getLevel().getEntities(ModEntities.KOROGI_DOME.get(), his.getBoundingBox().inflate(40.0),
                (KorogiDome dome) -> dome.owner() == his && !dome.isRemoved()).stream().map(KorogiDome.class::cast).toList();
    }

    private static int domes(GameTestHelper helper, Player his) {
        return all(helper, his).size();
    }

    private static KorogiDome dome(GameTestHelper helper, Player his) {
        return all(helper, his).getFirst();
    }

    /**
     * Whoever is in the dome has no senses left, and loses whom it is after, him or another, unless it can touch him; one
     * outside of it has all, and keeps him, and so has one in it whom nothing outside may touch. In the dark it cannot go
     * for whom it has lost again, but for the one who strikes it. Kills: a dome that ends at nobody; one that takes the feel
     * of him, too, or the senses of somebody held apart; a creature that finds in the dark whom it has just lost.
     */
    @GameTest(template = "field")
    public static void onlyTouchIsLeft(GameTestHelper helper) {
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 9, 8), BankaiArtsTests.stout(helper, 11, 11),
                BankaiArtsTests.stout(helper, 11, 5), BankaiArtsTests.stout(helper, 14, 14), BankaiArtsTests.stout(helper, 5, 11));
        Negacion.lift(helper.getLevel(), foes.get(4)); // Before the dome, which looks about it at once on one tick in five.
        Player his = kaname(helper, 1);
        foes.forEach(foe -> foe.setTarget(foe == foes.get(2) ? foes.get(3) : his));
        run(helper, his, 0, 5, foes);
        List<Object> log = new ArrayList<>(List.of(domes(helper, his),
                foes.stream().map(foe -> foe.hasEffect(ModEffects.SENSELESS)).toList(),
                foes.stream().map(foe -> foe.getTarget() != null).toList()));
        foes.get(1).setTarget(his);
        log.add(foes.get(1).getTarget() == his);
        foes.get(2).setTarget(foes.get(3));
        log.add(foes.get(2).getTarget() == null);
        foes.get(2).hurt(foes.get(3).damageSources().mobAttack(foes.get(3)), 1.0F);
        foes.get(2).setTarget(foes.get(3));
        log.add(foes.get(2).getTarget() == foes.get(3));
        helper.assertTrue(log.equals(List.of(1, List.of(true, true, true, false, false), List.of(true, false, false, true, true), false,
                true, true)),
                "the dark gave " + log);
        helper.succeed();
    }

    /**
     * His blow on one that does not know where he is does half as much again, and the next not, until that one has lost him
     * once more; no blow on one outside does, nor on one against him. Struck, it is after him. Kills: a bonus for each
     * blow; one for any foe.
     */
    @GameTest(template = "field")
    public static void theUnseenBlowGoesDeeper(GameTestHelper helper) {
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 12, 9), BankaiArtsTests.stout(helper, 14, 14),
                BankaiArtsTests.stout(helper, 9, 8));
        Player his = kaname(helper, 1);
        run(helper, his, 0, 5, foes);
        List<Object> log = new ArrayList<>(List.of(cut(his, foes.get(0)), cut(his, foes.get(0)), cut(his, foes.get(1)),
                cut(his, foes.get(2))));
        run(helper, his, 6, 10, foes);
        foes.get(0).setTarget(his);
        log.add(foes.get(0).getTarget() == his);
        run(helper, his, 11, 30, foes);
        log.addAll(List.of(foes.get(0).getTarget() == null, cut(his, foes.get(0))));
        helper.assertTrue(log.equals(List.of(150, 100, 100, 100, true, true, 150)), "his blows gave " + log);
        helper.succeed();
    }

    /**
     * A blast from within leaves the dome standing, and one from without that comes to it breaks it, but not one that goes
     * by; the key raises it anew, once in a while; it goes as he leaves it, or seals. Kills: a dome that nothing breaks; two
     * at a time; one that comes back by itself.
     */
    @GameTest(template = "field")
    public static void aBlastFromWithoutBreaksIt(GameTestHelper helper) {
        Husk foe = BankaiArtsTests.stout(helper, 14, 14);
        Player his = kaname(helper, 1);
        SoulData data = SoulLogic.get(his);
        run(helper, his, 0, 5, List.of());
        Vec3 in = his.position().add(3.0, 1.0, 3.0), out = his.position().add(0.0, 1.0, 30.0);
        Enma.blown(his, foe, in, out);
        List<Object> log = new ArrayList<>();
        helper.startSequence().thenExecuteAfter(2, () -> {
            log.add(domes(helper, his));
            Enma.blown(his, foe, out, out.add(30.0, 0.0, 0.0));
        }).thenExecuteAfter(2, () -> {
            log.add(domes(helper, his));
            Enma.blown(his, foe, out, in);
            run(helper, his, 0, 5, List.of());
        }).thenExecuteAfter(2, () -> {
            log.add(domes(helper, his));
            narrow(() -> log.addAll(List.of(KazeshiniTests.press(his, false), KazeshiniTests.press(his, false).getFirst())));
        }).thenExecuteAfter(2, () -> {
            log.add(domes(helper, his));
            his.setPos(his.position().add(0.0, 0.0, 20.0));
            run(helper, his, 0, 0, List.of());
        }).thenExecuteAfter(2, () -> {
            log.add(domes(helper, his));
            his.setPos(his.position().add(0.0, 0.0, -20.0)); // Back to where the field keeps a dome ticking.
            ShikaiEvents.forgetWaits(data);
            narrow(() -> KazeshiniTests.press(his, false));
            ShikaiEvents.forceSeal(his, data, null);
            run(helper, his, 0, 0, List.of());
        }).thenExecuteAfter(2, () -> {
            log.add(domes(helper, his));
            helper.assertTrue(log.equals(List.of(1, 1, 0, List.of(GatherResult.GATHERING, 408), GatherResult.COOLDOWN, 1, 0, 0)),
                    "the dome gave " + log);
        }).thenSucceed();
    }

    /**
     * Neither art comes with nobody in the dome. The first cuts everybody in it three times out of the dark, and they know
     * no more than before; the last hums, rings after a second and a half, fells them all, and breaks the dome. Bound in the
     * middle of it he hums no more. Kills: an art that reaches out of the dome; a tone at once, or one that leaves the dome;
     * a hum that goes on for ever.
     */
    @GameTest(template = "field")
    public static void theCutsAndTheLastTone(GameTestHelper helper) {
        Player his = kaname(helper, 3);
        SoulData data = SoulLogic.get(his);
        run(helper, his, 0, 5, List.of());
        BankaiArtsTests.comesTo(helper, his, Result.NOBODY_IN, "cuts at nobody");
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 12, 9), BankaiArtsTests.stout(helper, 5, 11),
                BankaiArtsTests.stout(helper, 14, 14));
        run(helper, his, 6, 10, foes);
        BankaiArtsTests.comesTo(helper, his, Result.ART, "the cuts");
        List<Object> log = new ArrayList<>(List.of(run(helper, his, 1, 40, foes), cut(his, foes.getFirst())));
        data.setReiryoku(data.maxReiryoku());
        his.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, his, Result.ART, "the tone, cut short");
        run(helper, his, 1, 10, foes);
        log.add(dome(helper, his).hums());
        his.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        run(helper, his, 11, 12, foes);
        log.add(dome(helper, his).hums());
        his.removeAllEffects();
        ShikaiEvents.forgetWaits(data);
        data.setReiryoku(data.maxReiryoku());
        BankaiArtsTests.comesTo(helper, his, Result.ART, "the tone");
        his.setShiftKeyDown(false);
        log.addAll(List.of(run(helper, his, 1, 40, foes), foes.stream().map(foe -> foe.hasEffect(ModEffects.BAKUDO_HELD)
                && foe.hasEffect(ModEffects.BAKUDO_BOUND)).toList()));
        helper.runAfterDelay(2, () -> {
            log.add(domes(helper, his));
            helper.assertTrue(log.equals(List.of(List.of("6=[195, 195, 0]", "14=[195, 195, 0]", "22=[195, 195, 0]"), 150, true, false,
                    List.of("30=[977, 977, 0]"), List.of(true, true, false), 0)), "the arts gave " + log);
            helper.succeed();
        });
    }
}
