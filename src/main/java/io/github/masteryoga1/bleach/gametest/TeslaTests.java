package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CajaNegacion;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.entity.Tesla;
import io.github.masteryoga1.bleach.entity.TeslaGuardGoal;
import io.github.masteryoga1.bleach.entity.VerrugaGoal;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcEvents;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.QuincyEvents;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Tesla, the man at Nnoitra's shoulder: his coming and his going, what he is left out of, and whom he fights. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TeslaTests extends NamedEspadaSupport {
    private TeslaTests() {
    }

    /**
     * Test T1. Nnoitra brings one Tesla, none at a health of 0, who has none of a Número's marks and follows him. A
     * Número there takes an arrival's room, steps, fires, may be lifted or shut away, kneels, and pays its killer in
     * training, by arrow and by blow, reiryoku, slain, kills, experience and cloth; he does none of it. Felled, he is not
     * brought again. Another's goes at his fall, and a third's with his kept body, though the next stands there with its
     * UUID. Kills: each of those exclusions left out; a second; one again; an owner by his UUID.
     */
    @GameTest(template = "field", batch = "tesla", timeoutTicks = 400)
    public static void teslaComesOnceAndGoesWithHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(Entity[]::new)));
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 3, 2, 3);
        Nnoitra beaten = espada(helper, ModEntities.NNOITRA.get(), 3, 2, 8);
        int room = ArrancarNpcEvents.aliveCount(level.getServer());
        ArrancarNpc numero = NamedEspadaTests.numero(helper, 8, 2, 3);
        made.addAll(List.of(his, beaten, numero));
        Vec3 at = his.position().add(1.0, 0.0, 0.0);
        KidoTests.withConfig(BleachConfig.NNOITRA_TESLA_HEALTH, 0.0,
                () -> helper.assertTrue(his.bring(level, at) == null, "he came at a health of 0"));
        Tesla tesla = his.bring(level, at);
        helper.assertTrue(tesla != null && his.bring(level, at) == null
                && ArrancarNpcEvents.aliveCount(level.getServer()) == room + 1, "he never came, came twice or took room");
        helper.assertTrue(tesla.getHealth() == 80.0F && tesla.getAttributeValue(Attributes.ATTACK_DAMAGE) == 4.0
                && tesla.getArmorValue() == 0 && tesla.tattooNumber() == 0 && tesla.holePlace() + tesla.remnantShape() == -2
                && tesla.getName().equals(tesla.getType().getDescription()), "he was made wrong: " + tesla);
        Player seated = NamedEspadaTests.espada(helper, new Vec3(8.5, 2.0, 1.0));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 14.5, 8.5);
        his.moveTo(helper.absoluteVec(new Vec3(13.5, 2.0, 12.5)));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(tesla.distanceTo(his) < 6.0F, "he did not follow him"))
                .thenExecute(() -> KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_UNIFORM_DROP_CHANCE, 1.0, () -> {
                    SoulData data = SoulLogic.get(soul);
                    tesla.setLeader(null); // Nobody kneels while his leader lives.
                    for (ArrancarNpc npc : List.of(tesla, numero)) {
                        boolean plain = npc == numero;
                        npc.setNoAi(false);
                        npc.setYHeadRot(0.0F);
                        helper.assertTrue(npc.sonido(new Vec3(-1, 0, 0), 3.0, 1.0) == plain && npc.fireBala(his) == plain
                                && Negacion.targetRefusal(seated, npc) == (plain ? null : Negacion.Refusal.BUSY)
                                && CajaNegacion.refusal(seated, npc, 0L) == (plain ? null : CajaNegacion.Refusal.BUSY)
                                && NamedEspadaTests.beat(npc, seated) && npc.isYielding() == plain, "wrong for " + npc);
                        QuincyEvents.onArrowLanded(soul, npc, false);
                        for (int i = 0; i < 60 && npc.isAlive(); i++) {
                            npc.invulnerableTime = 0;
                            npc.hurt(soul.damageSources().playerAttack(soul), 5.0F);
                        }
                        helper.assertTrue(!npc.isAlive() && data.xp(Stat.HAKUDA) > 0 == plain
                                && data.xp(Stat.REIATSU_CONTROL) > 0 == plain
                                && data.maxReiryoku() > STRIKER == plain && data.hunt().slain() > 0 == plain
                                && soul.getStats().getValue(Stats.CUSTOM, Stats.MOB_KILLS) > 0 == plain
                                && soul.totalExperience > 0 == plain && level.getEntitiesOfClass(ItemEntity.class,
                                npc.getBoundingBox().inflate(1.0)).isEmpty() != plain, "lived, or paid wrong: " + npc);
                    }
                    Nnoitra kept = keptBody(helper, made, ModEntities.NNOITRA.get(), "nnoitra", 3, 13);
                    Tesla second = beaten.bring(level, at), third = kept.bring(level, at);
                    helper.assertTrue(fell(beaten, soul.damageSources().playerAttack(soul)), "Nnoitra never fell");
                    kept.discard();
                    keptBody(helper, made, ModEntities.NNOITRA.get(), "nnoitra", 8, 13);
                    List.of(second, third).forEach(Tesla::tick); // Now, as a kept body stays a second at most here.
                    helper.assertTrue(second.isRemoved() && third.isRemoved(), "one stayed on");
                })).thenWaitUntil(() -> helper.assertTrue(tesla.isRemoved(), "felled, he still lies there"))
                .thenExecute(() -> helper.assertTrue(his.bring(level, at) == null, "felled, he came again")).thenSucceed();
    }

    /**
     * Test T2. While Nnoitra fights one soul, Tesla has no foe. Another strikes him and is struck back; the first soul, by
     * its side, and a husk never are, until, no longer struck, he lets it go. A seated Espada strikes him in vain until
     * his master may fight it. Kills: {@code canAttack} left to his kind; a blow that takes in more than one; his master's
     * leave left out, or his memory never spent.
     */
    @GameTest(template = "field", batch = "tesla", timeoutTicks = 400)
    public static void teslaFightsOnlyWhoStruckHim(GameTestHelper helper) {
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 3, 2, 3);
        Husk husk = MenosTests.husk(helper, 7, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, husk));
        ServerPlayer foe = joined(helper, GameType.SURVIVAL, 6.5, 8.5);
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 7.5, 8.5);
        Tesla tesla = his.bring(helper.getLevel(), his.position().add(1.0, 0.0, 0.0));
        his.setTarget(foe);
        // Past the souls' first 60 ticks, in which nothing harms them.
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(foe.tickCount > 60 && striker.tickCount > 60, "soon"))
                .thenExecute(() -> helper.assertTrue(tesla.getTarget() == null && his.canAttack(foe)
                        && NamedEspadaTests.beat(tesla, striker), "he took up his master's fight, or no blow reached him"))
                .thenWaitUntil(() -> helper.assertTrue(striker.getLastHurtByMob() == tesla, "he never struck back"))
                .thenWaitUntil(() -> {
                    striker.setHealth(striker.getMaxHealth());
                    // A blow's time stays after its memory is spent.
                    helper.assertTrue(foe.getLastHurtByMobTimestamp() + husk.getLastHurtByMobTimestamp() == 0, "another too");
                    helper.assertTrue(tesla.getTarget() == null, "he holds to his foe");
                }).thenExecute(() -> {
                    Player seated = NamedEspadaTests.espada(helper, new Vec3(5.5, 2.0, 5.5));
                    helper.assertTrue(NamedEspadaTests.beat(tesla, seated) && !tesla.canAttack(seated), "his master may not");
                    his.setLastHurtByMob(seated);
                    helper.assertTrue(tesla.canAttack(seated), "he may not fight whom his master may");
                }).thenSucceed();
    }

    /** Whether this soul's blow, from so many degrees round from the way he faces and past his pause, lands on him. */
    private static boolean lands(Tesla tesla, Player striker, float round) {
        striker.setPos(tesla.position().add(Vec3.directionFromRotation(0.0F, tesla.getYHeadRot() + round).scale(2.0)));
        tesla.invulnerableTime = 0;
        return tesla.hurt(tesla.damageSources().playerAttack(striker), 5.0F);
    }

    /**
     * Test T3. With the blade in hand, a foe 6.5 blocks off or the wait at 0 Tesla does not step. The blade away and the foe
     * 4 off, he is between within 10 ticks and stays, turned so, as the foe goes round and blows knock him. One from 55
     * degrees round does nothing and makes no foe; from 65 or behind it lands. The third turned, a flurry's counted once
     * and a snowball's never, cracks his shield. His wait over he guards again, till the blade is home. Kills: each gate left
     * out; a full or a half circle; a shield that follows, moves, never cracks or cracks at a flurry; a foe made; a guard
     * past the blade.
     */
    @GameTest(template = "field", batch = "tesla", timeoutTicks = 200)
    public static void heStandsBetweenWhileTheBladeIsAway(GameTestHelper helper) {
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 8, 2, 8);
        Husk foe = MenosTests.husk(helper, 8, 12);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe));
        his.setLastHurtByMob(foe);
        Vec3 post = his.position(), spot = post.add(0.0, 0.0, 1.2);
        Player striker = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, post, new ArrayList<>());
        Tesla tesla = his.bring(helper.getLevel(), post.add(-3.0, 0.0, -3.0));
        WrappedGoal guard = NnoitraTests.goal(tesla, TeslaGuardGoal.class);
        helper.assertFalse(guard.canUse(), "he stepped with the blade in hand");
        his.setWinds(Nnoitra.AWAY);
        KidoTests.withConfig(BleachConfig.NNOITRA_GUARD_SECONDS, 0, () -> helper.assertFalse(guard.canUse(), "he did at 0"));
        foe.setPos(post.add(0.0, 0.0, 6.5));
        helper.assertFalse(guard.canUse(), "he stepped before a foe 6.5 off");
        foe.setPos(post.add(0.0, 0.0, 4.0));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(tesla.guarding(), "he never stood between"))
                .thenExecute(() -> {
                    helper.assertTrue(tesla.tickCount <= 10 && !lands(tesla, striker, 55.0F)
                            && tesla.getHealth() == tesla.getMaxHealth() && tesla.getLastHurtByMob() == null,
                            "he came late, was struck through his shield or took up a foe");
                    helper.assertTrue(lands(tesla, striker, 180.0F) && lands(tesla, striker, 65.0F), "it covers his side");
                    foe.setPos(post.add(0.0, 0.0, -4.0));
                }).thenIdle(5).thenExecute(() -> {
                    helper.assertTrue(tesla.position().distanceTo(spot) < 0.3 && Math.abs(tesla.getYHeadRot()) < 1.0F,
                            "he stands at " + tesla.position() + ", not " + spot + ", turned " + tesla.getYHeadRot());
                    helper.assertTrue(!lands(tesla, striker, 0.0F) && !tesla.hurt(tesla.damageSources().playerAttack(striker),
                            5.0F) && tesla.guarding(), "his shield cracked too soon");
                    tesla.invulnerableTime = 0;
                    tesla.hurt(tesla.damageSources().thrown(striker, striker), 0.0F); // A snowball.
                    helper.assertTrue(tesla.guarding() && !lands(tesla, striker, 0.0F) && !tesla.guarding()
                            && lands(tesla, striker, 0.0F), "his shield cracked at a snowball, or not at the third blow");
                    foe.setPos(post.add(0.0, 0.0, 4.0));
                    tesla.setNoAi(true); // From here he does as the test asks. He stands there, and needs no step.
                }).thenIdle(20).thenExecute(() -> {
                    helper.assertFalse(guard.canUse(), "he guards again within 20 seconds");
                    KidoTests.withConfig(BleachConfig.NNOITRA_GUARD_SECONDS, 1,
                            () -> helper.assertTrue(guard.canUse(), "his wait over, he does not guard"));
                    guard.getGoal().start();
                    helper.assertTrue(guard.canContinueToUse(), "he lowered it with the blade away");
                    his.setWinds(Nnoitra.NOTHING);
                    helper.assertFalse(guard.canContinueToUse(), "the blade is home and he still guards");
                }).thenSucceed();
    }

    /**
     * Test T4. A blow that leaves him over half his health, or under it with Verruga off, leaves him a man, who would guard.
     * One to half releases him: 0.99 blocks by 2.97, not healed, his shield down and his guard over, his call heard once
     * whatever comes after. Felled, he is 1.8 tall again. Kills: a higher share; a heal; a second release; a brute's guard.
     */
    @GameTest(template = "field", batch = "tesla", timeoutTicks = 40)
    public static void teslaReleasesOnceAtHalf(GameTestHelper helper) {
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 8, 2, 8);
        Husk foe = MenosTests.husk(helper, 8, 12);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 2.5, 2.5);
        his.setLastHurtByMob(foe);
        his.setWinds(Nnoitra.AWAY);
        Tesla tesla = his.bring(helper.getLevel(), his.position().add(0.0, 0.0, 1.2));
        WrappedGoal guard = NnoitraTests.goal(tesla, TeslaGuardGoal.class);
        KidoTests.withConfig(BleachConfig.NNOITRA_VERRUGA, false, () -> helper.assertTrue(
                NamedEspadaTests.beat(tesla, striker) && !tesla.released(), "with Verruga off he released"));
        tesla.setHealth(46.0F);
        boolean landed = lands(tesla, striker, 180.0F);
        // Out of Nnoitra's 6 blocks before the guard is asked: the striker, near him and in the spot, would be its foe.
        Vec3 away = helper.absoluteVec(new Vec3(2.5, 2.0, 2.5));
        striker.setPos(away);
        helper.assertTrue(landed && !tesla.released() && guard.canUse(),
                "over half, at " + tesla.getHealth() + ", he released or guards nobody");
        tesla.setHealth(40.5F);
        tesla.guard(true);
        landed = lands(tesla, striker, 180.0F) && lands(tesla, striker, 180.0F);
        striker.setPos(away);
        helper.assertTrue(landed && tesla.released() && tesla.getHealth() < 40.0F && !tesla.guarding() && !guard.canUse()
                        && GrimmjowReleaseTests.called(striker, "arrancar_blade.bleach.verruga") == 1,
                "under half, at " + tesla.getHealth() + ", he is a man, was healed, guards or was not heard once");
        HollowPlayerTests.assertClose(helper, tesla.getBoundingBox().getXsize(), 0.99, "his width released");
        HollowPlayerTests.assertClose(helper, tesla.getBoundingBox().getYsize(), 2.97, "his height released");
        tesla.hurt(tesla.damageSources().playerAttack(striker), FELLING);
        HollowPlayerTests.assertClose(helper, tesla.isAlive() ? 0.0 : tesla.getBoundingBox().getYsize(), 1.8, "felled, he");
        helper.succeed();
    }

    /**
     * Runs his charge out in one tick of the world, this before each tick of it, and sets him back: the ticks that hurt this
     * foe, its pause cleared, then how far south he came, in quarters of a block, and his last tick.
     */
    private static List<Integer> charged(Tesla tesla, Husk foe, IntConsumer before) {
        Goal charge = NnoitraTests.goal(tesla, VerrugaGoal.class).getGoal();
        Vec3 from = tesla.position();
        List<Integer> told = new ArrayList<>();
        int tick = 0;
        charge.start();
        while (charge.canContinueToUse()) {
            before.accept(++tick);
            foe.invulnerableTime = 0;
            float health = foe.getHealth();
            charge.tick();
            told.addAll(foe.getHealth() < health ? List.of(tick) : List.of());
        }
        charge.stop();
        told.addAll(List.of((int) Math.round((tesla.getZ() - from.z) * 4.0), tick));
        tesla.setPos(from);
        return told;
    }

    /**
     * Test T5. A man never charges; the brute does, and not again at once. After 20 ticks he runs 8 blocks in 11, on the
     * 5th strikes the foe 4 blocks down his line, once, and stands 40 more. One who steps aside on the 20th he runs by, a
     * husk on his line he never strikes. A Dankū, stone and a ledge stop him short, and he stands as long; bound arms end
     * it. Kills: a charge untold, that follows, strikes each tick or a bystander, passes one of the three or is not paid for.
     */
    @GameTest(template = "field", batch = "tesla", timeoutTicks = 40)
    public static void hisChargeIsToldAndSpent(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SekkisekiTests.Restore blocks = SekkisekiTests.Restore.on(helper);
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 2, 2, 13);
        Husk foe = MenosTests.husk(helper, 8, 6), by = MenosTests.husk(helper, 8, 8);
        Vec3 stand = foe.position();
        Tesla tesla = QuincyTests.still(his.bring(level, stand.add(0.0, 0.0, -4.0)));
        his.setLastHurtByMob(foe);
        tesla.setLastHurtByMob(foe);
        tesla.setTarget(foe);
        tesla.setOnGround(true);
        WrappedGoal charge = NnoitraTests.goal(tesla, VerrugaGoal.class);
        helper.assertFalse(charge.canUse(), "a man, he would charge");
        tesla.release();
        helper.assertTrue(charge.canUse(), "released, he would not charge");
        List<List<Integer>> ways = new ArrayList<>(List.of(charged(tesla, foe, tick -> { })));
        helper.assertFalse(charge.canUse(), "he would charge again at once");
        ways.add(charged(tesla, foe, tick -> foe.setPos(stand.add(tick < 20 ? 0.0 : 2.0, 0.0, 0.0))));
        foe.setPos(stand);
        GrimmjowKitTests.face(foe, 180.0F);
        DankuWall wall = DankuWall.raise(level, foe, KidoTests.spells(helper).getOrThrow(KidoSpell.DANKU), 1.0F,
                level.getGameTime());
        ways.add(charged(tesla, foe, tick -> { }));
        wall.discard();
        blocks.fill(7, 2, 5, 9, 3, 5, Blocks.STONE);
        ways.add(charged(tesla, foe, tick -> { }));
        blocks.fill(7, 2, 1, 9, 3, 4, Blocks.STONE); // Now a ledge he stands on, two blocks up.
        tesla.setPos(tesla.position().add(0.0, 2.0, 0.0));
        ways.add(charged(tesla, foe, tick -> { }));
        ways.add(charged(tesla, foe, tick -> tesla.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 9))));
        helper.assertTrue(ways.equals(List.of(List.of(25, 32, 71), List.of(32, 71), List.of(3, 62), List.of(8, 63),
                List.of(15, 66), List.of(0, 1))) && tesla.act() == Tesla.VERRUGA && by.getHealth() == by.getMaxHealth(),
                "he charged " + ways + ", ends at " + tesla.act() + ", or struck one on his line");
        helper.succeed();
    }
}
