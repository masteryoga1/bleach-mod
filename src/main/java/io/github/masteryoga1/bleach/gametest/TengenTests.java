package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Myoo;
import io.github.masteryoga1.bleach.registry.ModEntities;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Kokujō Tengen Myō'ō, Tenken's Bankai, by a mock whose ticks are given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TengenTests {
    private TengenTests() {
    }

    /** A mock near the west side of the field, looking east, in the Bankai, hardy and so far mastered. */
    private static Player komamura(GameTestHelper helper, int stage) {
        Player his = BankaiArtsTests.wielder(helper, ZanpakutoSpirits.TENKEN, stage);
        BankaiSpiritTests.stand(helper, his, new Vec3(3.0, 2.0, 8.0));
        GrimmjowKitTests.face(his, -90.0F);
        his.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        his.setHealth(200.0F);
        run(helper, his, 0, 0, false, List.of());
        return his;
    }

    /** What each of these lost, in tenths, tick by tick, his arm beginning a swing at the first of them if it is to. */
    private static List<String> run(GameTestHelper helper, Player his, int first, int last, boolean swings, List<Husk> foes) {
        List<String> log = new ArrayList<>();
        his.swinging = false;
        if (swings) {
            his.swing(InteractionHand.MAIN_HAND);
        }
        for (int tick = first; tick <= last; tick++) {
            long now = helper.getLevel().getGameTime() + tick;
            ShikaiEvents.tickArt(helper.getLevel(), his, SoulLogic.get(his), now);
            ShikaiEvents.mindArts(helper.getLevel(), his, SoulLogic.get(his), now);
            his.swinging = false;
            List<Integer> lost = foes.stream().map(foe -> {
                int gone = Math.round(10.0F * (foe.getMaxHealth() - foe.getHealth()));
                foe.setHealth(foe.getMaxHealth());
                foe.invulnerableTime = 0;
                return gone;
            }).toList();
            if (lost.stream().anyMatch(gone -> gone != 0)) {
                log.add(tick + "=" + lost);
            }
        }
        return log;
    }

    private static List<Myoo> giants(GameTestHelper helper, Player his) {
        return helper.getLevel().getEntities(ModEntities.MYOO.get(), his.getBoundingBox().inflate(12.0),
                (Myoo giant) -> giant.owner() == his && !giant.isRemoved()).stream().map(Myoo.class::cast).toList();
    }

    /**
     * The giant stands whole behind him, and when he swings, its sword falls along the line before him, once a swing, for
     * 1% each; not as he rests, nor behind him. The key sweeps the sword over all before him and throws them off, and the
     * fist goes out sneaking. Kills: a giant that strikes by itself, or none; a sweep behind him; two giants.
     */
    @GameTest(template = "field")
    public static void theGiantFightsAsHeDoes(GameTestHelper helper) {
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 13, 8), BankaiArtsTests.stout(helper, 7, 14),
                BankaiArtsTests.stout(helper, 1, 8));
        Player his = komamura(helper, 1);
        SoulData data = SoulLogic.get(his);
        List<Object> log = new ArrayList<>(List.of(giants(helper, his).size(),
                giants(helper, his).getFirst().getX() < his.getX() - 3.0, run(helper, his, 0, 30, false, foes)));
        data.setReiryoku(data.maxReiryoku());
        log.add(run(helper, his, 31, 60, true, foes));
        log.add(Math.round(1000.0F * (1.0F - data.reiryoku() / data.maxReiryoku())));
        log.add(KazeshiniTests.press(his, false));
        log.add(run(helper, his, 1, 30, false, foes));
        log.addAll(List.of(foes.get(1).getDeltaMovement().z > 0.3, KazeshiniTests.press(his, true).getFirst(),
                run(helper, his, 1, 30, false, foes), foes.getFirst().getDeltaMovement().x > 1.5, giants(helper, his).size()));
        helper.assertTrue(log.equals(List.of(1, true, List.of(), List.of("40=[195, 0, 0]"), 10, List.of(GatherResult.GATHERING, 408),
                List.of("9=[391, 391, 0]"), true, GatherResult.GATHERING, List.of("9=[469, 0, 0]"), true, 1)), "the giant gave " + log);
        helper.succeed();
    }

    /**
     * A blow on the giant is half on him, but not his own, nor a fall's; sealed, the giant goes. Kills: a giant nobody can
     * hurt him through, or that he hurts himself on; one left standing.
     */
    @GameTest(template = "field")
    public static void theTwoAreOne(GameTestHelper helper) {
        Husk foe = BankaiArtsTests.stout(helper, 13, 8);
        Player his = komamura(helper, 1);
        // The giant behind him on this ground too: off it none of its ticks comes on some runs, and it never goes.
        BankaiSpiritTests.stand(helper, his, new Vec3(10.0, 2.0, 8.0));
        run(helper, his, 0, 0, false, List.of());
        Myoo giant = giants(helper, his).getFirst();
        List<Object> log = new ArrayList<>(List.of(giant.isPickable(), giant.getBbHeight() > 10.0F));
        his.hurt(foe.damageSources().mobAttack(foe), 20.0F);
        float own = 200.0F - his.getHealth();
        his.setHealth(200.0F);
        his.invulnerableTime = 0;
        giant.hurt(foe.damageSources().mobAttack(foe), 40.0F);
        log.addAll(List.of(own > 5.0F, Math.abs(200.0F - his.getHealth() - own) < 0.01F));
        his.setHealth(200.0F);
        his.invulnerableTime = 0;
        giant.hurt(his.damageSources().playerAttack(his), 40.0F);
        giant.hurt(his.damageSources().fall(), 40.0F);
        log.add(his.getHealth());
        ShikaiEvents.forceSeal(his, SoulLogic.get(his), null);
        run(helper, his, 0, 1, false, List.of());
        helper.runAfterDelay(3, () -> {
            log.add(giants(helper, his).size());
            helper.assertTrue(log.equals(List.of(true, true, true, true, 200.0F, 0)), "the two gave " + log);
            helper.succeed();
        });
    }

    /**
     * The grip asks for somebody looked at; it squeezes them, has them up, and beats the ground with them for three times
     * as much, half on whoever is beside. Bare, the giant strikes twice as fast and half as hard again, and no blow on it
     * is his; and after fifteen seconds he is worn out, or at once if he leaves the game before. Kills: a grip on nobody;
     * armour off for ever, or for nothing; a blow that lands once more as the armour comes back in the middle of it.
     */
    @GameTest(template = "field")
    public static void theGripAndTheArmourOff(GameTestHelper helper) {
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 9, 8), BankaiArtsTests.stout(helper, 9, 10));
        Player his = komamura(helper, 3);
        SoulData data = SoulLogic.get(his);
        GrimmjowKitTests.face(his, 90.0F);
        BankaiArtsTests.comesTo(helper, his, Result.NO_TARGET, "a grip on nobody");
        GrimmjowKitTests.face(his, -90.0F);
        BankaiArtsTests.face(his, foes.getFirst());
        BankaiArtsTests.comesTo(helper, his, Result.ART, "the grip");
        List<Object> log = new ArrayList<>(List.of(run(helper, his, 1, 20, false, foes),
                foes.getFirst().getDeltaMovement().y > 0.2, run(helper, his, 21, 31, false, foes),
                foes.getFirst().getDeltaMovement().y < -0.5, run(helper, his, 32, 40, false, foes)));
        data.setReiryoku(data.maxReiryoku());
        his.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, his, Result.ART, "the armour off");
        his.setShiftKeyDown(false);
        log.add(run(helper, his, 60, 69, true, foes));
        log.add(run(helper, his, 70, 80, true, foes));
        Myoo giant = giants(helper, his).getFirst();
        giant.hurt(foes.getFirst().damageSources().mobAttack(foes.getFirst()), 40.0F);
        log.addAll(List.of(giant.form(), his.getHealth(), his.hasEffect(MobEffects.WEAKNESS)));
        log.add(run(helper, his, 293, 312, true, foes));
        log.addAll(List.of(giants(helper, his).getFirst().form(), his.hasEffect(MobEffects.WEAKNESS),
                data.reiryoku() <= 0.1F * data.maxReiryoku()));
        his.removeAllEffects();
        ShikaiEvents.forgetWaits(data);
        data.setReiryoku(data.maxReiryoku());
        his.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, his, Result.ART, "the armour off again");
        his.setShiftKeyDown(false);
        run(helper, his, 1, 40, false, foes);
        log.addAll(List.of(giants(helper, his).getFirst().form(), his.hasEffect(MobEffects.WEAKNESS)));
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(his));
        log.addAll(List.of(his.hasEffect(MobEffects.WEAKNESS), data.reiryoku() <= 0.1F * data.maxReiryoku()));
        helper.assertTrue(log.equals(List.of(List.of("10=[195, 0]"), true, List.of(), true, List.of("32=[586, 293]"),
                List.of("65=[293, 293]"), List.of("75=[293, 293]"), Myoo.Form.BARE, 200.0F, false,
                List.of("298=[293, 293]"), Myoo.Form.WHOLE, true, true,
                Myoo.Form.BARE, false, true, true)),
                "the arts gave " + log);
        helper.succeed();
    }

    /** Whom the squeeze cannot hurt, the hand lets be where he is. Kills: a grip that drags one off out of another's fight. */
    @GameTest(template = "field")
    public static void whomItCannotHurtItDoesNotLift(GameTestHelper helper) {
        Husk foe = BankaiArtsTests.stout(helper, 9, 8);
        Player his = komamura(helper, 3);
        BankaiArtsTests.face(his, foe);
        BankaiArtsTests.comesTo(helper, his, Result.ART, "the grip");
        foe.setInvulnerable(true);
        run(helper, his, 1, 20, false, List.of(foe));
        helper.assertTrue(foe.getDeltaMovement().y <= 0.0, "it went up at " + foe.getDeltaMovement());
        helper.succeed();
    }
}
