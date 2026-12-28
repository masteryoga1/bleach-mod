package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.soul.BankaiForms;
import io.github.masteryoga1.bleach.soul.KidoWard;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.Zanka;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Zanka no Tachi, by a mock whose ticks are given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ZankaTests {
    private ZankaTests() {
    }

    /** A mock so far along the field, looking east, in Ryūjin Jakka's Bankai, whole. */
    private static Player yamamoto(GameTestHelper helper, double x) {
        Player yama = BankaiArtsTests.wielder(helper, ZanpakutoSpirits.RYUJIN_JAKKA, 1);
        BankaiSpiritTests.stand(helper, yama, new Vec3(x, 2.0, 8.0));
        GrimmjowKitTests.face(yama, -90.0F);
        return yama;
    }

    /** What this soul's blow, in full, has this husk lose, in tenths, and whether it is alight after. */
    private static List<Object> blow(Player soul, Husk on) {
        soul.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1024.0);
        soul.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(10.0);
        on.invulnerableTime = 0;
        on.clearFire();
        soul.attack(on);
        return List.of(WhirlTests.lost(on), on.isOnFire());
    }

    /**
     * East: his blow does all its harm to a body in 20 points of armour, and sets nobody alight; in Shikai the armour keeps
     * most of it, and it burns. Kills: armour that keeps any of it; fire on the edge; an edge that is so in Shikai.
     */
    @GameTest(template = "field")
    public static void theEdgeGoesThroughArmour(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 8.0, 8.0);
        Player shikai = WhirlTests.wielder(helper, ZanpakutoSpirits.RYUJIN_JAKKA, 6.5), yama = yamamoto(helper, 6.5);
        List<Object> bare = blow(yama, foe);
        foe.getAttribute(Attributes.ARMOR).setBaseValue(20.0);
        List<Object> clad = blow(yama, foe), burnt = blow(shikai, foe);
        helper.assertTrue(bare.equals(clad) && (int) clad.getFirst() > 90 && !(boolean) clad.get(1)
                && (int) burnt.getFirst() < 60 && (boolean) burnt.get(1), "his blows gave " + List.of(bare, clad, burnt));
        helper.succeed();
    }

    /**
     * A raised shield that stops his blow in Shikai stops nothing of it in Bankai, and nor does Enkōsen, one of Kidō. Kills: an
     * edge that either is in the way of.
     */
    @GameTest(template = "field")
    public static void theEdgeGoesThroughAShield(GameTestHelper helper) {
        Husk guard = WhirlTests.husk(helper, 8.0, 8.0);
        guard.setYRot(90.0F);
        guard.setYHeadRot(90.0F);
        guard.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        guard.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(guard.isBlocking(), "its shield is not up");
            Player shikai = WhirlTests.wielder(helper, ZanpakutoSpirits.RYUJIN_JAKKA, 6.5), yama = yamamoto(helper, 6.5);
            int stopped = (int) blow(shikai, guard).getFirst(), through = (int) blow(yama, guard).getFirst();
            helper.assertTrue(stopped == 0 && through > 90, "it lost " + List.of(stopped, through));
            Player warded = WhirlTests.wielder(helper, ZanpakutoSpirits.RYUJIN_JAKKA, 8.0);
            warded.setYHeadRot(90.0F);
            KidoWard.raise(warded, SoulLogic.get(warded), KidoTests.spells(helper).getOrThrow(KidoSpell.ENKOSEN), 1.0F,
                    helper.getLevel().getGameTime());
            List<Boolean> covers = Stream.of(shikai, yama).map(he ->
                    KidoWard.covers(warded, he.damageSources().playerAttack(he))).toList();
            helper.assertTrue(covers.equals(List.of(true, false)), "Enkōsen covers " + covers);
            helper.succeed();
        });
    }

    /** The key's answer to this soul, sneaking or not, and what it paid, in tenths. */
    private static List<Object> press(Player yama, boolean sneaking) {
        SoulData data = SoulLogic.get(yama);
        data.setReiryoku(data.maxReiryoku());
        yama.setShiftKeyDown(sneaking);
        GatherResult result = ShikaiEvents.gather(yama);
        ShikaiEvents.fire(yama);
        return List.of(result, Math.round(10.0 * (data.maxReiryoku() - data.reiryoku())));
    }

    /**
     * Kyokujitsujin with the key: at once, all in a line of 9 blocks before him take 1.5 of a Getsuga Tenshō's base and half
     * again, 58.6 at a maximum of 510, in armour or not, and none is alight; nobody past it, beside it or behind stone. It
     * costs 10%, and the next waits 60 ticks. Kills: another harm, reach or price; a front of flame; a cut that armour takes.
     */
    @GameTest(template = "field")
    public static void theCutReachesFurtherThanTheSteel(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 4.0, 8.0), WhirlTests.husk(helper, 9.0, 8.0),
                WhirlTests.husk(helper, 12.5, 8.0), WhirlTests.husk(helper, 5.0, 10.0));
        foes.getFirst().getAttribute(Attributes.ARMOR).setBaseValue(20.0);
        Player yama = yamamoto(helper, 1.5);
        List<Object> log = new ArrayList<>(List.of(press(yama, false), foes.stream().map(WhirlTests::lost).toList(),
                foes.stream().anyMatch(Husk::isOnFire), press(yama, false)));
        helper.setBlock(6, 2, 8, Blocks.STONE);
        helper.setBlock(6, 3, 8, Blocks.STONE);
        ShikaiEvents.forgetWaits(SoulLogic.get(yama));
        log.addAll(List.of(press(yama, false), foes.stream().map(WhirlTests::lost).toList()));
        List<Object> cut = List.of(GatherResult.GATHERING, 510L);
        helper.assertTrue(log.equals(List.of(cut, List.of(586, 586, 0, 0), false, List.of(GatherResult.COOLDOWN, 0L), cut,
                List.of(586, 0, 0, 0))), "the cut gave " + log);
        helper.succeed();
    }

    /** Whether this, shot at him by another and about to strike, is gone before it does. */
    private static boolean gone(Player yama, Projectile shot) {
        shot.setPos(yama.getEyePosition());
        return NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(shot, new EntityHitResult(yama))).isCanceled() && shot.isRemoved();
    }

    /**
     * West, sneaking: for 8 seconds whoever is within 3 blocks of him burns each half second for 0.25 of a Getsuga Tenshō's
     * base and half again, 9.8 at a maximum of 510, is alight and thrown from him, and an arrow is gone before it strikes; a
     * trident is not, nor is his own arrow. It costs 15% and waits 25 seconds. With his Bankai it is gone too. Kills: another
     * price, harm or reach; a robe that burns further off, or him, or for ever; an arrow that strikes; a trident lost.
     */
    @GameTest(template = "field")
    public static void theHeatIsHisRobe(GameTestHelper helper) {
        Husk near = WhirlTests.husk(helper, 9.5, 8.0), far = WhirlTests.husk(helper, 12.5, 8.0);
        Player yama = yamamoto(helper, 7.5);
        SoulData data = SoulLogic.get(yama);
        long now = helper.getLevel().getGameTime();
        now -= now % 10L;
        Arrow own = new Arrow(EntityType.ARROW, helper.getLevel());
        own.setOwner(yama);
        Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel()), later = new Arrow(EntityType.ARROW, helper.getLevel());
        List<Object> log = new ArrayList<>(List.of(gone(yama, arrow), press(yama, true), gone(yama, arrow),
                gone(yama, new ThrownTrident(EntityType.TRIDENT, helper.getLevel())), gone(yama, own), press(yama, true)));
        int lost = 0, times = 0;
        for (int tick = 1; tick <= 200; tick++) {
            near.invulnerableTime = 0;
            Zanka.mind(helper.getLevel(), yama, data, now + tick);
            int took = WhirlTests.lost(near);
            lost = Math.max(lost, took);
            times += took > 0 ? 1 : 0;
        }
        log.addAll(List.of(lost, times == 15 || times == 16, WhirlTests.lost(far), near.isOnFire(), near.getDeltaMovement().x > 0.0,
                yama.getHealth() == yama.getMaxHealth()));
        ShikaiEvents.forgetWaits(data);
        yama.setShiftKeyDown(true);
        ShikaiEvents.gather(yama);
        boolean robed = Zanka.robed(yama, data);
        yama.tickCount += ShikaiEvents.SETTLE_TICKS;
        ShikaiEvents.seal(yama);
        log.addAll(List.of(robed, BankaiForms.inBankai(yama, data), gone(yama, later)));
        List<Object> yes = List.of(GatherResult.GATHERING, 765L);
        helper.assertTrue(log.equals(List.of(false, yes, true, false, false, List.of(GatherResult.COOLDOWN, 0L), 98, true, 0, true, true,
                true, true, false, false)), "the robe gave " + log + " " + times);
        helper.succeed();
    }
}
