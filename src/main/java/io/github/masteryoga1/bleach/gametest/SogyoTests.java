package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.AaronieroArts;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Fraccion;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Kazeshini;
import io.github.masteryoga1.bleach.soul.KidoEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.Nature;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Sōgyo no Kotowari's two blades, in the hands of a mock whose ticks are given it one by one. What a husk does to
 * so strong a soul is weighed down to 0.59 of itself first, and that is what the left blade takes.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SogyoTests {
    private SogyoTests() {
    }

    /** A mock near the west side, looking east, with 100 health and the two blades out. */
    private static Player ukitake(GameTestHelper helper) {
        Player his = WhirlTests.wielder(helper, ZanpakutoSpirits.SOGYO_NO_KOTOWARI, 1.5);
        his.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
        his.setHealth(100.0F);
        return his;
    }

    /** The key's answer, whole and with no wait, and what it cost him, in tenths. */
    private static List<Object> press(Player his) {
        SoulData data = SoulLogic.get(his);
        data.setReiryoku(data.maxReiryoku());
        GatherResult result = ShikaiEvents.gather(his);
        return List.of(result, Math.round(10.0F * (data.maxReiryoku() - data.reiryoku())));
    }

    /** What this does to him, in tenths; he is whole after it and can be hurt again at once. */
    private static int lost(Player his, DamageSource source, float harm) {
        his.invulnerableTime = 0;
        his.hurt(source, harm);
        int lost = Math.round(1000.0F - 10.0F * his.getHealth());
        his.setHealth(100.0F);
        return lost;
    }

    /** A Cero of this foe's, from so far to the east of him, or to the west. */
    private static DamageSource beam(GameTestHelper helper, Player his, Husk foe, double east) {
        return CeroBeam.sourceOf(helper.getLevel(), foe, AaronieroArts.standIn(helper.getLevel(),
                his.position().add(east, 1.0, 0.0)), new CeroBeam.Kind(KidoEvents.HADO, true, 1));
    }

    /** Something of this kind of this foe's, from two blocks before him. */
    private static DamageSource of(GameTestHelper helper, Player his, Husk foe, ResourceKey<DamageType> kind) {
        return CeroBeam.sourceOf(helper.getLevel(), foe, AaronieroArts.standIn(helper.getLevel(),
                his.position().add(2.0, 1.0, 0.0)), new CeroBeam.Kind(kind, true, 1));
    }

    private static void letGo(Player his, boolean sneaks) {
        his.setShiftKeyDown(sneaks);
        ShikaiEvents.fire(his);
        his.setShiftKeyDown(false);
    }

    /**
     * Raised, the left blade takes in a Cero and a ball of fire from the front, but not a Cero from behind, an arrow, a
     * fist, a thrown sickle or a Fracción's cut; let go, the right gives back a quarter more than both, 16 blocks off through the first in its line. It costs 5%. With
     * nothing taken it gives a spark, no further than 12 blocks. Kills: one that takes all, or from all round; one that gives
     * back the last blow or the plain sum; one that stops at the first body; a spark as long as the rest.
     */
    @GameTest(template = "field")
    public static void theLeftTakesAndTheRightGives(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 6.5, 8.0), WhirlTests.husk(helper, 14.6, 8.0));
        Player his = ukitake(helper);
        Husk foe = foes.getFirst();
        SmallFireball fire = new SmallFireball(EntityType.SMALL_FIREBALL, helper.getLevel());
        Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
        fire.setPos(his.position().add(2.0, 1.0, 0.0));
        arrow.setPos(fire.position());
        List<Object> log = new ArrayList<>(List.of(lost(his, beam(helper, his, foe, 2.0), 10.0F), press(his),
                lost(his, beam(helper, his, foe, 2.0), 10.0F), lost(his, foe.damageSources().fireball(fire, foe), 14.0F),
                lost(his, beam(helper, his, foe, -2.0), 10.0F), lost(his, foe.damageSources().arrow(arrow, foe), 4.0F),
                lost(his, foe.damageSources().mobAttack(foe), 3.0F),
                lost(his, of(helper, his, foe, Kazeshini.DAMAGE), 10.0F), lost(his, of(helper, his, foe, Fraccion.BLOW), 10.0F)));
        letGo(his, false);
        log.addAll(List.of(foes.stream().map(WhirlTests::lost).toList(), SoulLogic.get(his).isGathering(),
                press(his).getFirst()));
        Player other = ukitake(helper);
        log.add(press(other).getFirst());
        letGo(other, false);
        log.add(foes.stream().map(WhirlTests::lost).toList());
        GatherResult yes = GatherResult.GATHERING;
        helper.assertTrue(log.equals(List.of(59, List.of(yes, 255), 0, 0, 59, 24, 18, 59, 59, List.of(176, 176), false,
                GatherResult.COOLDOWN, yes, List.of(156, 0))), "the two blades gave " + log);
        helper.succeed();
    }

    /**
     * The charms hold 78.2 at this soul's strength: with 5.9 in them, he feels of 117.6 the 45.3 over, and then all of a small
     * one. After 60 ticks he can hold it up no longer, and it gives it back by itself. Kills: charms with no end, or ones that let
     * a whole blow by, or none of it; a blade held up for ever.
     */
    @GameTest(template = "field")
    public static void theCharmsFill(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 6.5, 8.0);
        Player his = ukitake(helper);
        SoulData data = SoulLogic.get(his);
        long now = helper.getLevel().getGameTime();
        List<Object> log = new ArrayList<>(List.of(press(his).getFirst(), lost(his, beam(helper, his, foe, 2.0), 10.0F),
                lost(his, beam(helper, his, foe, 2.0), 200.0F), lost(his, beam(helper, his, foe, 2.0), 5.0F)));
        for (int tick : new int[] {1, 59, 60}) {
            ShikaiEvents.tickArt(helper.getLevel(), his, data, now + tick);
            log.addAll(List.of(data.isGathering(), WhirlTests.lost(foe)));
        }
        helper.assertTrue(log.equals(List.of(GatherResult.GATHERING, 0, 453, 29, true, 0, true, 0, false, 977)),
                "full charms gave " + log);
        helper.succeed();
    }

    /**
     * Let go sneaking, they keep it: nothing leaves the blade till a blow lands. A weak one leaves it there; a full one gives
     * it all, on top of its own 10; the next is a plain blow. Raised again, what they keep goes on from where it was, with a Fracción's breath. Kills:
     * a blow that spends it with a weak arm, or gives it twice; charms that lose it or shoot it.
     */
    @GameTest(template = "field")
    public static void theCharmsKeepIt(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 6.5, 8.0);
        Player his = ukitake(helper), again = ukitake(helper);
        List<Object> log = new ArrayList<>();
        for (Player each : List.of(his, again)) {
            log.addAll(List.of(press(each).getFirst(), lost(each, beam(helper, each, foe, 2.0), 20.0F)));
            letGo(each, true);
            log.add(WhirlTests.lost(foe));
        }
        his.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(10.0);
        his.setPos(foe.position().add(-1.5, 0.0, 0.0));
        for (double speed : List.of(4.0, 1024.0, 1024.0)) {
            his.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(speed);
            his.attack(foe);
            int blow = WhirlTests.lost(foe);
            log.add(speed < 5.0 ? blow > 0 && blow < 100 : blow);
        }
        helper.runAfterDelay(41, () -> {
            log.addAll(List.of(press(again).getFirst(), lost(again, of(helper, again, foe, Fraccion.SPIRIT), 8.0F)));
            letGo(again, false);
            log.add(WhirlTests.lost(foe));
            GatherResult yes = GatherResult.GATHERING;
            helper.assertTrue(log.equals(List.of(yes, 0, 0, yes, 0, 0, true, 247, 100, yes, 0, 206)), "the charms gave " + log);
            helper.succeed();
        });
    }

    /** A Hollow's blow on a raised shield stirs the nature that leads to them, with the Asauchi in the other hand, and no other's. */
    @GameTest(template = "field")
    public static void aRaisedShieldLeadsToThem(GameTestHelper helper) {
        SpiderHollow hollow = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), 8, 2, 8);
        Husk husk = WhirlTests.husk(helper, 8.0, 10.0);
        List<Object> log = new ArrayList<>();
        for (boolean armed : List.of(true, false)) {
            SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 40.0F);
            Player soul = ZanpakutoTests.mock(helper, data);
            soul.setPos(hollow.position().add(-2.5, 0.0, 0.0));
            GrimmjowKitTests.face(soul, -90.0F);
            soul.setItemInHand(InteractionHand.MAIN_HAND, armed ? ZanpakutoTests.asauchi() : new ItemStack(Items.STICK));
            soul.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            soul.startUsingItem(InteractionHand.OFF_HAND);
            for (int i = 0; i < 6; i++) {
                soul.tick();
            }
            log.add(soul.isBlocking());
            soul.hurt(husk.damageSources().mobAttack(husk), 4.0F);
            log.add(data.zanpakuto().affinity(Nature.MIRROR));
            soul.hurt(hollow.damageSources().mobAttack(hollow), 4.0F);
            soul.hurt(hollow.damageSources().mobAttack(hollow), 4.0F);
            log.add(data.zanpakuto().affinity(Nature.MIRROR));
        }
        helper.assertTrue(log.equals(List.of(true, 0, 1, true, 0, 0)), "the shield gave " + log);
        helper.succeed();
    }
}
