package io.github.masteryoga1.bleach.gametest;

import static io.github.masteryoga1.bleach.gametest.AspectTests.STAND;
import static io.github.masteryoga1.bleach.gametest.AspectTests.bearer;
import static io.github.masteryoga1.bleach.gametest.AspectTests.call;
import static io.github.masteryoga1.bleach.gametest.AspectTests.ceros;
import static io.github.masteryoga1.bleach.gametest.AspectTests.foe;
import static io.github.masteryoga1.bleach.gametest.AspectTests.lost;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.PackMaster;
import io.github.masteryoga1.bleach.entity.PackWolf;
import io.github.masteryoga1.bleach.entity.TitereDoll;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.AspectEvents;
import io.github.masteryoga1.bleach.soul.DeathAspect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SegundaEtapa;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.TheLove;
import io.github.masteryoga1.bleach.soul.YearsEffect;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The aspects of death that send something out for their bearer: wolves, breath, water, eyes and dolls. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class AspectArtsTests {
    private AspectArtsTests() {
    }

    /** One that has joined, with this aspect, sealed still. */
    private static ServerPlayer joined(GameTestHelper helper, DeathAspect aspect) {
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, STAND);
        SoulData data = SoulLogic.get(soul);
        SoulLogic.initialize(data);
        SoulLogic.changeState(data, SoulState.HUMAN);
        ArrancarEvents.become(soul, data, HollowTier.VASTO_LORDE, false);
        data.setMaxReiryoku(1000.0F);
        SegundaEtapa.hold(soul, data, aspect.seat());
        return soul;
    }

    private static void releases(GameTestHelper helper, ServerPlayer soul) {
        SoulData data = SoulLogic.get(soul);
        data.setReiryoku(1000.0F);
        ResurreccionEvents.release(soul, data, helper.getLevel().getGameTime());
        AspectTests.face(soul, 0.0F, 0.0F);
    }

    /** Three wolves run at the foes before their bearer and burst on them; one whose foe has fallen goes for the next. */
    @GameTest(template = "field", timeoutTicks = 500)
    public static void wolvesHuntTheNext(GameTestHelper helper) {
        ServerPlayer soul = joined(helper, DeathAspect.SOLITUDE);
        Mob weak = foe(helper, new Vec3(6.5, 2.0, 9.5)), strong = foe(helper, new Vec3(11.0, 2.0, 10.0));
        weak.setHealth(1.0F);
        float[] harm = new float[1];
        helper.startSequence().thenExecuteAfter(SchriftTests.LANDED, () -> {
            releases(helper, soul);
            harm[0] = ceros(soul, DeathAspect.SOLITUDE, false);
            call(helper, soul);
            PackMaster pack = AspectEvents.pack(soul);
            List<PackWolf> wolves = helper.getLevel().getEntitiesOfClass(PackWolf.class, helper.getBounds().inflate(2.0));
            helper.assertTrue(pack != null && pack.body() == soul && wolves.size() == 3 && wolves.stream().filter(each -> each.soul()
                    == weak.getId()).count() == 2, "there went out " + wolves);
            helper.assertTrue(!wolves.getFirst().hurt(soul.damageSources().playerAttack(soul), 5.0F) && wolves.getFirst().isAlive(),
                    "its own blow sent one home");
        }).thenWaitUntil(() -> helper.assertTrue(AspectEvents.pack(soul) == null, "the pack is out")).thenExecute(() -> {
            helper.assertTrue(!weak.isAlive(), "the weak one stands");
            HollowPlayerTests.assertClose(helper, lost(strong), harm[0] * 2.0, "what two did the other");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(PackWolf.class, helper.getBounds().inflate(2.0)).isEmpty(), "one is left");
        }).thenSucceed();
    }

    /** The breath goes ahead over the floor; who stands in it is worn and ages, but none so great that a year would be too much. */
    @GameTest(template = "field")
    public static void theBreathAges(GameTestHelper helper) {
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 7.0)), great = foe(helper, new Vec3(7.0, 2.0, 7.0)), behind = foe(helper, new Vec3(8.5, 2.0, 0.8));
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
        great.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        great.setHealth(1000.0F);
        Player player = bearer(helper, DeathAspect.OLD_AGE, false);
        Vec3 stood = player.position();
        player.setPos(stood.add(0.0, 30.0, 0.0));
        helper.assertFalse(AspectEvents.press(player, SoulLogic.get(player), HollowPlayerTests.now(helper)), "it breathed on no ground");
        player.setPos(stood.add(0.0, 5.0, 0.0));
        call(helper, player);
        float harm = ceros(player, DeathAspect.OLD_AGE, false);
        ArrancarTests.tickBody(helper, player, 40);
        helper.assertTrue(YearsEffect.of(foe) == 4 && foe.getHealth() <= 60.0F, "it carries " + YearsEffect.of(foe) + " years, health " + foe.getHealth());
        helper.assertTrue(YearsEffect.of(great) == 0, "the great one aged");
        HollowPlayerTests.assertClose(helper, lost(great), harm * 4.0, "what the great one lost");
        helper.assertTrue(lost(behind) == 0.0F && YearsEffect.of(behind) == 0, "it went back");
        helper.succeed();
    }

    /** Blood buys a wave that strikes each before it once, and in the second release each behind it too. */
    @GameTest(template = "field")
    public static void bloodBuysTheWave(GameTestHelper helper) {
        for (boolean full : List.of(false, true)) {
            Mob near = foe(helper, new Vec3(8.5, 2.0, 7.0)), far = foe(helper, new Vec3(8.5, 2.0, 13.5)),
                    behind = foe(helper, new Vec3(8.5, 2.0, 0.8));
            Player player = bearer(helper, DeathAspect.SACRIFICE, full);
            SoulData data = SoulLogic.get(player);
            float blood = (float) (player.getMaxHealth() * BleachConfig.get(BleachConfig.SACRIFICE_BLOOD));
            player.setHealth(blood);
            helper.assertTrue(!AspectEvents.press(player, data, HollowPlayerTests.now(helper)) && player.getHealth() == blood,
                    "it gave blood it had not");
            player.setHealth(player.getMaxHealth());
            call(helper, player);
            float harm = ceros(player, DeathAspect.SACRIFICE, full);
            HollowPlayerTests.assertClose(helper, lost(player), blood, "the blood it gave");
            ArrancarTests.tickBody(helper, player, 11);
            helper.assertTrue(lost(near) == 0.0F, "it fell too soon");
            ArrancarTests.tickBody(helper, player, 60);
            HollowPlayerTests.assertClose(helper, lost(near), harm, "what the near one lost, full " + full);
            HollowPlayerTests.assertClose(helper, lost(far), harm, "what the far one lost, full " + full);
            HollowPlayerTests.assertClose(helper, lost(behind), full ? harm : 0.0, "what the one behind lost, full " + full);
            Stream.of(near, far, behind, player).forEach(LivingEntity::discard);
        }
        helper.succeed();
    }

    /** Whom the eye takes fights for its bearer and does it no harm, until another aspect is taken up. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theEyeTurnsAFoe(GameTestHelper helper) {
        ServerPlayer soul = joined(helper, DeathAspect.INTOXICATION);
        Mob taken = foe(helper, new Vec3(8.5, 2.0, 7.5)), foe = foe(helper, new Vec3(8.5, 2.0, 9.0));
        helper.startSequence().thenExecuteAfter(SchriftTests.LANDED, () -> {
            releases(helper, soul);
            float harm = ceros(soul, DeathAspect.INTOXICATION, false);
            taken.setTarget(soul);
            call(helper, soul);
            HollowPlayerTests.assertClose(helper, lost(taken), harm, "what the look did");
            helper.assertTrue(TheLove.his(soul).equals(List.of(taken)) && taken.getTarget() == null, "it took " + TheLove.his(soul));
            float had = soul.getHealth();
            SchriftTests.wound(taken, soul, 6.0F);
            helper.assertTrue(soul.getHealth() == had, "it harmed its bearer");
        }).thenWaitUntil(() -> helper.assertTrue(lost(foe) > 0.0F, "it does not fight for its bearer")).thenExecute(() -> {
            helper.assertTrue(TheLove.his(soul).equals(List.of(taken)), "it is over already");
            SegundaEtapa.hold(soul, SoulLogic.get(soul), 6);
        }).thenExecuteAfter(2, () -> helper.assertTrue(TheLove.his(soul).isEmpty(), "the eye is open yet")).thenSucceed();
    }

    /** A doll breaks in three pieces, and so does its foe; one struck out of the hand frees it. In full there are three. */
    @GameTest(template = "field")
    public static void dollsBreakTheirFoes(GameTestHelper helper) {
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 7.0)), right = foe(helper, new Vec3(5.5, 2.0, 8.0)), left = foe(helper, new Vec3(11.5, 2.0, 8.0));
        Player player = bearer(helper, DeathAspect.MADNESS, false);
        call(helper, player);
        float harm = ceros(player, DeathAspect.MADNESS, false);
        TitereDoll doll = dolls(helper).getFirst();
        helper.assertTrue(!doll.hurt(player.damageSources().playerAttack(player), 5.0F) && doll.isAlive(), "it broke its own doll");
        ArrancarTests.tickBody(helper, player, 20);
        HollowPlayerTests.assertClose(helper, lost(foe), harm, "what the first piece did");
        helper.assertTrue(doll.gemsLeft() == 2, "there are left " + doll.gemsLeft());
        ArrancarTests.tickBody(helper, player, 40);
        HollowPlayerTests.assertClose(helper, lost(foe), harm * 3.0, "what the doll did");
        helper.assertTrue(TitereDoll.GEMS.stream().allMatch(foe::hasEffect) && dolls(helper).isEmpty() && lost(right) == 0.0F,
                "it is left with " + foe.getActiveEffects() + " and " + dolls(helper));
        Player full = bearer(helper, DeathAspect.MADNESS, true);
        foe.setHealth(foe.getMaxHealth());
        call(helper, full);
        harm = ceros(full, DeathAspect.MADNESS, true);
        helper.assertTrue(dolls(helper).size() == 3, "it made " + dolls(helper));
        dolls(helper).getFirst().hurt(player.damageSources().playerAttack(player), 5.0F);
        ArrancarTests.tickBody(helper, full, 60);
        HollowPlayerTests.assertClose(helper, lost(foe), 0.0, "what the doll struck away did");
        HollowPlayerTests.assertClose(helper, lost(right), harm * 3.0, "what the second did");
        HollowPlayerTests.assertClose(helper, lost(left), harm * 3.0, "what the third did");
        helper.succeed();
    }

    private static List<TitereDoll> dolls(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(TitereDoll.class, helper.getBounds().inflate(2.0), LivingEntity::isAlive).stream()
                .sorted(Comparator.comparingInt(LivingEntity::getId)).toList();
    }
}
