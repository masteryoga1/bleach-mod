package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Lilynette;
import io.github.masteryoga1.bleach.entity.Starrk;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Lilynette: where she is with Starrk, that nothing touches her, and that she gives his Cero away. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class LilynetteTests extends NamedEspadaSupport {
    private LilynetteTests() {
    }

    /** That there is one of her, this far from this spot, doing this. */
    private static void at(GameTestHelper helper, Vec3 from, double east, double south, byte state, String what) {
        List<Lilynette> all = helper.getLevel().getEntitiesOfClass(Lilynette.class, helper.getBounds().inflate(4.0));
        helper.assertTrue(all.size() == 1 && all.get(0).state() == state && all.get(0).position().distanceTo(
                from.add(east, 0.0, south)) < 0.01, what + ", but there are " + all + " from " + from);
    }

    /**
     * Test S7. He asleep, she stands by his bed's foot. A Cero, a burst on her, a soul's hand and an arrow strike the husk
     * behind her; her own hurt is refused, a hand's blow at her trains nothing where one at the husk does, and he sleeps on
     * whole, at nobody. Struck himself, she kicks his bed's frame, and waits by it while he is up on it; elsewhere she is
     * behind his left shoulder, or right behind him with stone there; and he felled she stays. Kills: a pick that finds
     * her; a blow at her that wakes him or trains; the wrong shoulder; one in stone or on his bed; two; one who goes.
     */
    @GameTest(template = "field", batch = "lilynette", timeoutTicks = 160)
    public static void nothingTouchesLilynette(GameTestHelper helper) {
        Starrk his = StarrkSealedTests.his(helper);
        SekkisekiTests.Restore stone = SekkisekiTests.Restore.on(helper);
        ServerPlayer soul = StarrkSealedTests.strong(helper, GameType.SURVIVAL, 6.25, 11.5);
        Husk behind = QuincyTests.still(helper.spawnWithNoFreeWill(EntityType.HUSK, 6, 2, 6));
        Vec3 bed = his.bed(), her = bed.add(2.75, 1.0, 0.0), north = new Vec3(0.0, 0.0, -1.0);
        his.setNoAi(false);
        helper.startSequence().thenExecuteAfter(60, () -> {
            at(helper, bed, 2.75, 0.0, Lilynette.STANDS, "he sleeps, and she does not stand by his bed's foot");
            helper.assertTrue(CeroBeam.fire(soul.serverLevel(), soul, null, soul.getEyePosition(), north, new CeroBeam.Spec(
                    1.0F, 8.0, 0.5F, 0.0F, 0.0F, 0, 0.0F, 0xFFFFFF, 0, 0, false)).struck().equals(List.of(behind)),
                    "a Cero stops at her, or strikes her");
            healed(behind);
            CeroBeam.blastAt(soul.serverLevel(), soul, null, her, 2.0F, 1.0F, CeroBeam.Kind.CERO);
            helper.assertTrue(behind.getHealth() < behind.getMaxHealth(), "a burst on her does not reach the husk");
            healed(behind);
            soul.attack(his.bring());
            helper.assertTrue(!his.bring().hurt(ZommariImageTests.blow(soul), 5.0F)
                    && SoulLogic.get(soul).xp(Stat.HAKUDA) == 0, "a blow lands on her, or trains");
            soul.attack(behind);
            helper.assertTrue(SoulLogic.get(soul).xp(Stat.HAKUDA) > 0, "nor does one at the husk train");
            healed(behind);
            Arrow arrow = new Arrow(EntityType.ARROW, soul.serverLevel());
            arrow.setOwner(soul);
            arrow.moveTo(her.add(0.0, 0.0, 1.0));
            arrow.setDeltaMovement(north);
            soul.serverLevel().addFreshEntity(arrow);
        }).thenExecuteAfter(8, () -> {
            helper.assertTrue(behind.getHealth() < behind.getMaxHealth(), "an arrow does not pass her");
            at(helper, bed, 2.75, 0.0, Lilynette.STANDS, "something moved her");
            helper.assertTrue(his.asleep() && his.getHealth() == his.getMaxHealth() && !his.hunts(soul)
                    && his.getLastHurtByMob() == null, "the blows at her woke him, or he holds them against the soul");
            StarrkSealedTests.struckBy(his, soul);
            his.setNoAi(true);
        }).thenExecuteAfter(3, () -> at(helper, bed, 2.75, 0.0, Lilynette.KICKS, "he is struck, and she kicks no bed"))
        .thenExecuteAfter(15, () -> {
            at(helper, bed, 2.75, 0.0, Lilynette.STANDS, "he is up on his bed, and she is not by its foot");
            his.setPos(helper.absoluteVec(new Vec3(11.5, 2.0, 4.5)));
            GrimmjowKitTests.face(his, -90.0F);
        }).thenExecuteAfter(2, () -> {
            at(helper, his.position(), -0.8, -1.0, Lilynette.STANDS, "she is not behind his left shoulder");
            stone.fill(10, 2, 3, 10, 3, 3, Blocks.STONE);
        }).thenExecuteAfter(2, () -> {
            at(helper, his.position(), -1.1, 0.0, Lilynette.STANDS, "with stone there she is not right behind him");
            helper.assertTrue(fell(his, ZommariImageTests.blow(soul)) && his.isBeaten(), "he does not fall");
        }).thenExecuteAfter(2, () -> at(helper, his.position(), -1.1, 0.0, Lilynette.SCOLDS, "she has gone")).thenSucceed();
    }

    /** Heals this body, and lets the next blow land. */
    private static void healed(LivingEntity body) {
        body.setHealth(body.getMaxHealth());
        body.invulnerableTime = 0;
    }

    /**
     * Test S8. A soul 8 off wakes him, his Cero ready, and strikes him every 200 ticks: she has been down 10 ticks before
     * each orb of his, and says what it means once, and not before she is down. As the soul comes to 5 off with her down, she
     * is up within 8 ticks and no orb comes; back at 8, she ducks anew. Three orbs come in the 600 ticks from the first blow;
     * then, she gone and he with no bed, a fourth with no duck. Kills: a duck with the orb, for no Cero, or counted on from
     * one given up; the line at every duck, or while she still kicks; a Cero that waits for her for ever.
     */
    @GameTest(template = "field", batch = "lilynette_ducks", timeoutTicks = 980)
    public static void sheGivesHisCeroAway(GameTestHelper helper) {
        Starrk his = StarrkSealedTests.his(helper);
        ServerPlayer foe = StarrkSealedTests.strong(helper, GameType.SURVIVAL, 11.5, 8.5);
        Vec3 stands = his.position(), far = foe.position();
        // For how many ticks she had been down as each orb of his began; those she has been down now, and her ducks.
        List<Integer> orbs = new ArrayList<>();
        int[] down = new int[1], ducks = new int[1];
        CeroBeam[] last = new CeroBeam[1];
        his.setNoAi(false);
        // No blow lifts him: off the ground he begins no Cero, so one as she ducks would have her up, and down anew.
        his.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        for (int tick = 140; tick < 940; tick += 200) {
            helper.runAfterDelay(tick, () -> StarrkSealedTests.struckBy(his, foe));
        }
        helper.onEachTick(() -> {
            his.setPos(stands); // He neither walks nor steps any nearer.
            healed(foe);
            if (his.chargingBeam() != null && his.chargingBeam() != last[0]) {
                last[0] = his.chargingBeam();
                orbs.add(down[0]);
            }
            down[0] = helper.getLevel().getEntitiesOfClass(Lilynette.class, helper.getBounds(),
                    her -> her.state() == Lilynette.DUCKS).isEmpty() ? 0 : down[0] + 1;
            ducks[0] += down[0] == 1 ? 1 : 0;
            helper.assertTrue(ducks[0] > 0 || said(TestPlayers.chat(foe), "message.bleach.lilynette.ducks") == 0,
                    "she says he is about to fire before she is down");
        });
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(ducks[0] == 2 && down[0] > 4, "not two ducks: " + orbs))
        .thenExecute(() -> foe.setPos(stands.add(5.0, 0.0, 0.0))).thenExecuteAfter(8, () -> {
            helper.assertTrue(down[0] == 0 && orbs.size() == 1, "his foe near, she is down " + down[0] + ", after " + orbs);
            foe.setPos(far);
        }).thenWaitUntil(() -> helper.assertTrue(orbs.size() == 3, "not three orbs: " + orbs)).thenExecute(() -> {
            long told = said(TestPlayers.chat(foe), "message.bleach.lilynette.ducks");
            helper.assertTrue(helper.getTick() <= 740 && orbs.stream().allMatch(ticks -> ticks >= 10) && ducks[0] == 4
                    && told == 1, "by " + helper.getTick() + " his orbs came " + orbs + " ticks after " + ducks[0]
                    + " ducks, told " + told + " times");
            his.setBed(null);
            his.bring().discard();
        }).thenWaitUntil(() -> helper.assertTrue(orbs.size() == 4, "without her he begins none"))
        .thenExecute(() -> helper.assertTrue(orbs.get(3) == 0, "she is back: " + orbs)).thenSucceed();
    }
}
