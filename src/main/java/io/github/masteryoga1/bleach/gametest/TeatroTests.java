package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Szayelaporro;
import io.github.masteryoga1.bleach.entity.TeatroGoal;
import io.github.masteryoga1.bleach.entity.TitereDoll;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.KidoEvents;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Szayelaporro's Teatro de Títere: whom his wing takes, and the doll it leaves beside him. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TeatroTests extends NamedEspadaSupport {
    private TeatroTests() {
    }

    /**
     * Test D1. The wing would take a soul 5.2 blocks before him, but none 5.6, behind him or behind stone. Sealed, or at 0
     * seconds, he does not begin. Released he calls it, a wing drawn back and no arm raised, and of three before him the
     * nearest steps behind him on the last of 30 ticks: the next alone has a doll, at his left for the stone at his right,
     * and is told so. While it hangs he begins no other. Kills: any of those gates; the soul picked as he begins; a doll
     * sooner, in the wall, the farthest's or one each; two at once.
     */
    @GameTest(template = "field", batch = "teatro", timeoutTicks = 200)
    public static void theWingTakesWhoStaysBeforeIt(GameTestHelper helper) {
        Szayelaporro body = espadaWithGoals(helper, ModEntities.SZAYELAPORRO.get(), 8, 2, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body));
        ServerPlayer near = joined(helper, GameType.SURVIVAL, 8.5, 11.5), far = joined(helper, GameType.SURVIVAL, 8.5, 1.5),
                last = joined(helper, GameType.SURVIVAL, 5.5, 1.5);
        Vec3 at = body.position(), way = near.position().subtract(at);
        Predicate<Double> takes = blocks -> {
            near.moveTo(at.add(way.normalize().scale(blocks)));
            return TeatroGoal.before(body, way) == near;
        };
        ZommariImageTests.stone(helper, 7, 8, Blocks.STONE);
        ZommariImageTests.stone(helper, 8, 10, Blocks.STONE);
        helper.assertFalse(takes.test(3.0), "his wing takes one behind stone");
        ZommariImageTests.stone(helper, 8, 10, Blocks.AIR);
        helper.assertTrue(takes.test(5.2) && !takes.test(5.6) && !takes.test(-3.0) && takes.test(3.0),
                "his wing takes one 5.6 blocks off or behind him, or none 5.2 or 3 before him");
        var teatro = body.goalSelector.getAvailableGoals().stream().filter(goal -> goal.getGoal() instanceof TeatroGoal)
                .findFirst().orElseThrow();
        strike(body, near, 1.0F);
        body.setTarget(near);
        helper.assertFalse(teatro.canUse(), "sealed, he would begin");
        body.release(0);
        KidoTests.withConfig(BleachConfig.SZAYELAPORRO_TITERE_SECONDS, 0,
                () -> helper.assertFalse(teatro.canUse(), "turned off, he would begin"));
        helper.assertTrue(teatro.canUse(), "released, a soul before him, he would not begin");
        KidoTests.withConfig(BleachConfig.SZAYELAPORRO_TITERE_SECONDS, 1, teatro::start);
        far.moveTo(near.position().add(way.normalize()));
        last.moveTo(far.position().add(way.normalize()));
        IntStream.range(0, 29).forEach(n -> teatro.tick());
        helper.assertTrue(body.winds() == Szayelaporro.TITERE && !body.raisesArms() && TitereDoll.hanging(body).isEmpty()
                && said(TestPlayers.chat(near), body.line("titere")) == 1, "unheard, an arm raised, or a doll hangs already");
        takes.test(-3.0);
        teatro.tick();
        var hung = TitereDoll.hanging(body);
        helper.assertTrue(hung.size() == 1 && hung.getFirst().soul() == far && body.winds() == Szayelaporro.NOTHING
                && TestPlayers.actionBar(far).toString().contains("message.bleach.titere_doll"), "he hung " + hung);
        Vec3 beside = hung.getFirst().position().subtract(at);
        helper.assertTrue(beside.x > 1.0 && beside.length() < 2.0, "it hangs " + beside + " from him");
        takes.test(3.0);
        helper.startSequence().thenIdle(41).thenExecute(() -> {
            helper.assertFalse(teatro.canUse(), "while one hangs he would hang another");
            hung.getFirst().discard();
            helper.assertTrue(teatro.canUse(), "his doll gone and his wait over, he would not begin");
        }).thenSucceed();
    }

    /**
     * Test D2. Each gem of a doll, the second and third brought 5 ticks after the last, harms its soul for the whole 4, with
     * weakness, then slowness, then mining fatigue, and the last ends it. His own blow and Cero do nothing to one. Its soul's
     * fist, which the weakness leaves no harm, and a friend's Cero, Bakudō and use each take one. One goes as its soul is no
     * more one he hunts, though still his target, one at his fall and one with him; one hangs on, though an unaware hand
     * strikes it; and no soul is harmed. Kills: a fourth harm; another order or time; the hurt cooldown kept; a hand that
     * takes none, or his that does; harm as one is taken; any of those ends left out.
     */
    @GameTest(template = "field", batch = "teatro", timeoutTicks = 300)
    public static void theDollBreaksInThreeAndAnyHandFreesIt(GameTestHelper helper) {
        Szayelaporro body = espada(helper, ModEntities.SZAYELAPORRO.get(), 8, 2, 8),
                falls = espada(helper, ModEntities.SZAYELAPORRO.get(), 3, 2, 12),
                goes = espada(helper, ModEntities.SZAYELAPORRO.get(), 12, 2, 12);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, falls, goes));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 8.5, 4.5), friend = joined(helper, GameType.SURVIVAL, 5.5, 5.5);
        Vec3 at = body.position().add(1.4, 0.8, 0.0);
        List<TitereDoll> dolls = new ArrayList<>();
        var sequence = helper.startSequence()
                .thenWaitUntil(() -> GateTests.patiently(helper, soul.tickCount > 61, "newly joined, it cannot be hurt yet"))
                .thenExecute(() -> dolls.add(TitereDoll.of(body, soul, at)));
        for (int gem = 1; gem <= 3; gem++) {
            int broken = gem, wait = gem == 1 ? 31 : 5;
            sequence.thenExecute(() -> dolls.getFirst().tickCount = broken * 60 - wait).thenIdle(wait).thenExecute(() -> {
                helper.assertTrue(dolls.getFirst().gemsLeft() == 3 - broken && dolls.getFirst().isRemoved() == (broken == 3)
                        && Math.abs(soul.getMaxHealth() - soul.getHealth() - 4.0F) < 1.0E-3 && IntStream.range(0, 3)
                        .allMatch(n -> soul.hasEffect(TitereDoll.GEMS.get(n)) == n < broken), dolls.getFirst().gemsLeft()
                        + " gems are left, and " + soul.getHealth() + " health with " + soul.getActiveEffects());
                soul.setHealth(soul.getMaxHealth());
            });
        }
        sequence.thenExecute(() -> {
            TitereDoll own = TitereDoll.of(body, soul, at), shot = TitereDoll.of(body, soul, at),
                    used = TitereDoll.of(body, soul, at), roped = TitereDoll.of(body, soul, at);
            helper.assertTrue(!own.hurt(body.damageSources().mobAttack(body), 20.0F) && !CeroBeam.mayStrike(body, own)
                    && !own.hurt(CeroBeam.sourceOf(helper.getLevel(), body, null, CeroBeam.Kind.CERO), 20.0F)
                    && !own.isRemoved(), "he ended his own doll");
            soul.attack(own);
            helper.assertTrue(shot.hurt(CeroBeam.sourceOf(helper.getLevel(), friend, null, CeroBeam.Kind.CERO), 1.0F)
                    && KidoEvents.bindOne(friend, roped, KidoTests.spells(helper).getOrThrow(KidoSpell.SAI), 1.0F,
                    helper.getLevel().getGameTime()) == KidoLogic.BindResult.BOUND
                    && friend.interactOn(used, InteractionHand.MAIN_HAND).consumesAction() && own.isRemoved()
                    && shot.isRemoved() && roped.isRemoved() && used.isRemoved(), "a soul's hand or art did not take one");
            dolls.clear();
            dolls.addAll(List.of(TitereDoll.of(body, soul, at), TitereDoll.of(body, friend, at),
                    TitereDoll.of(falls, soul, at), TitereDoll.of(goes, soul, at)));
            body.setTarget(friend);
            friend.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 1.0F));
            friend.attack(dolls.getFirst());
            helper.assertTrue(!friend.interactOn(dolls.getFirst(), InteractionHand.MAIN_HAND).consumesAction()
                    && dolls.stream().noneMatch(TitereDoll::isRemoved) && CeroBeam.mayStrike(body, friend)
                    && fell(falls, soul.damageSources().playerAttack(soul)), "one went early, or he never fell");
            goes.discard();
        }).thenIdle(3).thenExecute(() -> helper.assertTrue(!dolls.getFirst().isRemoved() && dolls.stream().skip(1)
                .allMatch(TitereDoll::isRemoved) && soul.getHealth() == soul.getMaxHealth(), "of the four these are gone: "
                + dolls.stream().filter(TitereDoll::isRemoved).toList() + ", its soul at " + soul.getHealth())).thenSucceed();
    }
}
