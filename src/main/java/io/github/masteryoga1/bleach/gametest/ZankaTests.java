package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.BurntDead;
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
import net.minecraft.world.entity.animal.Cow;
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

    /** The release key in Bankai calls the first of its arts, or sneaking the last; what it cost, in tenths. */
    private static long calls(GameTestHelper helper, Player yama, boolean last) {
        BankaiMasteryTests.master(yama, last ? 3 : 2);
        SoulData data = SoulLogic.get(yama);
        data.setReiryoku(data.maxReiryoku());
        yama.setShiftKeyDown(last);
        BankaiArtsTests.comesTo(helper, yama, ShikaiEvents.Result.ART, "the art");
        return Math.round(10.0 * (data.maxReiryoku() - data.reiryoku()));
    }

    /**
     * Kaka Jūmanokushi Daisōjin: for 20% six of the dead get up about him, stand for their first second, then run at the monsters
     * they see, not at a nearer one behind stone, nor at a cow, and each burns one of them once for 0.35 of a Getsuga Tenshō's
     * base and half again, 13.7 at a maximum of 510, and is ash. Nothing harms them. A cow he has just struck they burn, not one
     * he struck long ago. With nobody to burn they are ash after 9 seconds, or as his Bankai ends. Kills: dead that burn twice,
     * or him, or a cow; that go for whom they cannot get at; that stay.
     */
    @GameTest(template = "field")
    public static void theDeadGetUp(GameTestHelper helper) {
        // Walls all about, so that they see no monster of another test's either.
        for (int i = 0; i < 16; i++) {
            for (int y = 2; y < 8; y++) {
                helper.setBlock(3, y, i, Blocks.STONE);
                helper.setBlock(15, y, i, Blocks.STONE);
                helper.setBlock(i, y, 0, Blocks.STONE);
                helper.setBlock(i, y, 15, Blocks.STONE);
            }
        }
        Husk foe = WhirlTests.husk(helper, 12.0, 8.0), hidden = WhirlTests.husk(helper, 1.5, 8.0);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(9.0, 2.0, 11.0));
        Player yama = yamamoto(helper, 6.5);
        long cost = calls(helper, yama, false);
        List<BurntDead> dead = dead(helper, yama);
        List<Vec3> from = dead.stream().map(BurntDead::position).toList();
        List<Integer> took = new ArrayList<>();
        List<Object> log = new ArrayList<>(List.of(cost, dead.size(), from.stream().allMatch(at -> at.y == yama.getY()
                && Math.abs(at.distanceTo(yama.position()) - 2.5) < 0.01), dead.getFirst().hurt(yama.damageSources().lava(), 100.0F)));
        for (int tick = 1; tick <= 100; tick++) {
            for (BurntDead each : dead) {
                if (each.isRemoved()) {
                    continue;
                }
                each.tickCount = tick;
                each.tick();
                int lost = WhirlTests.lost(foe);
                if (lost > 0) {
                    took.add(lost);
                }
            }
            if (tick == BurntDead.RISES - 1) {
                log.add(dead.stream().map(BurntDead::position).toList().equals(from));
            }
        }
        log.addAll(List.of(took, dead.stream().allMatch(BurntDead::isRemoved), foe.isOnFire(), cow.getHealth() == cow.getMaxHealth(), WhirlTests.lost(hidden),
                yama.getHealth() == yama.getMaxHealth()));
        foe.discard();
        BurntDead.rise(helper.getLevel(), yama, yama.position());
        BurntDead idle = dead(helper, yama).getFirst();
        idle.tickCount = BurntDead.LASTS - 1;
        idle.tick();
        log.add(idle.isRemoved());
        idle.tickCount = BurntDead.LASTS;
        idle.tick();
        log.add(idle.isRemoved());
        yama.setLastHurtMob(cow);
        for (int ago : new int[] {200, 0}) {
            yama.tickCount += ago;
            BurntDead.rise(helper.getLevel(), yama, yama.position());
            BurntDead fighter = dead(helper, yama).getFirst();
            for (int tick = BurntDead.RISES; tick < 60 && !fighter.isRemoved(); tick++) {
                fighter.tickCount = tick;
                fighter.tick();
            }
            log.add(cow.getHealth() < cow.getMaxHealth());
            fighter.discard();
            yama.setLastHurtMob(cow);
        }
        BurntDead.rise(helper.getLevel(), yama, yama.position());
        BurntDead left = dead(helper, yama).getFirst();
        yama.tickCount += ShikaiEvents.SETTLE_TICKS;
        ShikaiEvents.seal(yama);
        left.tick();
        log.add(left.isRemoved());
        helper.assertTrue(log.equals(List.of(1020L, 6, true, false, true, List.of(137, 137, 137, 137, 137, 137), true, true, true,
                0, true, false, true, false, true, true)), "the dead gave " + log);
        helper.succeed();
    }

    /** The dead out about him. */
    private static List<BurntDead> dead(GameTestHelper helper, Player yama) {
        return helper.getLevel().getEntitiesOfClass(BurntDead.class, yama.getBoundingBox().inflate(6.0));
    }

    /** What each of these has lost, in tenths, once the ticks from one after the key to another have run; they are whole then. */
    private static List<Integer> after(GameTestHelper helper, Player yama, List<Husk> foes, int first, int last) {
        for (int tick = first; tick <= last; tick++) {
            ShikaiEvents.tickArt(helper.getLevel(), yama, SoulLogic.get(yama), helper.getLevel().getGameTime() + tick);
        }
        return foes.stream().map(foe -> {
            int lost = Math.round(10.0F * (foe.getMaxHealth() - foe.getHealth()));
            foe.setHealth(foe.getMaxHealth());
            foe.invulnerableTime = 0;
            return lost;
        }).toList();
    }

    /**
     * Tenchi Kaijin: for half of his reiryoku he gathers the edge for a second, and then all in 20 blocks before him, a block
     * and more to each side, take 6 of a Getsuga Tenshō's base and half again, 234.6 at a maximum of 510; nobody aside or
     * behind stone does. Sealed as he gathers, there is no cut. Kills: a cut before its time, or more than one; another harm or
     * price; one that goes through stone, or outlives his Bankai.
     */
    @GameTest(template = "field")
    public static void allBeforeHimIsAsh(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 5.0, 9.2), WhirlTests.husk(helper, 12.0, 8.0), WhirlTests.husk(helper, 7.0, 11.0));
        foes.forEach(foe -> {
            foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
            foe.setHealth(1000.0F);
        });
        Player yama = yamamoto(helper, 1.5);
        SoulData data = SoulLogic.get(yama);
        List<Object> log = new ArrayList<>(List.of(calls(helper, yama, true), after(helper, yama, foes, 1, 19),
                after(helper, yama, foes, 20, 40)));
        ShikaiEvents.forgetWaits(data);
        calls(helper, yama, true);
        for (int y = 2; y < 6; y++) {
            helper.setBlock(9, y, 8, Blocks.STONE);
        }
        log.add(after(helper, yama, foes, 1, 40));
        ShikaiEvents.forgetWaits(data);
        calls(helper, yama, true);
        yama.tickCount += ShikaiEvents.SETTLE_TICKS;
        ShikaiEvents.seal(yama);
        log.add(after(helper, yama, foes, 1, 40));
        helper.assertTrue(log.equals(List.of(2550L, List.of(0, 0, 0), List.of(2346, 2346, 0), List.of(2346, 0, 0),
                List.of(0, 0, 0))), "the last cut gave " + log);
        helper.succeed();
    }
}
