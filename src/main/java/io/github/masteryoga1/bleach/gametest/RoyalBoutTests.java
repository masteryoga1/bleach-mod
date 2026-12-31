package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BoutArt;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.RoyalArt;
import io.github.masteryoga1.bleach.entity.RoyalGuard;
import io.github.masteryoga1.bleach.entity.SparringShinigami;
import io.github.masteryoga1.bleach.entity.SoulKing;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.ReiokyuTravel;
import io.github.masteryoga1.bleach.soul.RoyalRecord;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.ReiokyuPlan;
import io.github.masteryoga1.bleach.world.RoyalKeeper;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Bouts with the Royal Guard: who may have one, what it brings, and each of their arts. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class RoyalBoutTests {
    private static final Vec3 WAY = new Vec3(1.0, 0.0, 0.0);

    private RoyalBoutTests() {
    }

    private static RoyalGuard guard(GameTestHelper helper, RoyalGuard.Person person, Vec3 at) {
        RoyalGuard guard = helper.spawn(ModEntities.ROYAL_GUARD.get(), at);
        guard.setPerson(person);
        return guard;
    }

    static Player soul(GameTestHelper helper, Vec3 at) {
        Player soul = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 2500.0F));
        soul.setPos(helper.absoluteVec(at));
        return soul;
    }

    /** Each of the five has arts of its own, one of which it would begin at any distance a soul may fight from; and what each takes of the ground. */
    @GameTest(template = "empty")
    public static void eachArtHasItsGround(GameTestHelper helper) {
        for (RoyalGuard.Person person : RoyalGuard.Person.values()) {
            helper.assertTrue(RoyalArt.of(person).size() >= 2, person + " has " + RoyalArt.of(person));
        }
        Player body = soul(helper, Vec3.ZERO);
        Vec3 from = new Vec3(0.0, 70.0, 0.0), mark = new Vec3(5.0, 70.0, 0.0);
        for (RoyalArt art : RoyalArt.values()) {
            body.setPos(4.5, 70.0, 0.0);
            boolean ahead = art.strikes(from, WAY, mark, body);
            body.setPos(4.5, 74.0, 0.0);
            boolean above = art.strikes(from, WAY, mark, body);
            body.setPos(-9.0, 70.0, 0.0);
            boolean behind = art.strikes(from, WAY, mark, body);
            body.setPos(4.5, 70.0, 9.0);
            helper.assertTrue(ahead && !above && !behind && !art.strikes(from, WAY, mark, body),
                    art + " strikes ahead " + ahead + ", above " + above + ", behind " + behind);
        }
        body.setPos(-3.0, 70.0, 0.0);
        helper.assertTrue(RoyalArt.FUTEN_TAISATSURYO.strikes(from, WAY, mark, body) && !RoyalArt.KUROMEYO.strikes(from, WAY, mark, body), "his back is not as it should be");
        helper.succeed();
    }

    /** Every art, told for its time and no shorter, strikes a soul that stands on its ground, and none that has stepped off it. */
    @GameTest(template = "field", timeoutTicks = 1500)
    public static void everyArtStrikesWhereItWasDrawn(GameTestHelper helper) {
        strikeWhereDrawn(helper, List.of(RoyalArt.values()), (art, at) -> guard(helper, art.person(), at), RoyalGuard::begin);
    }

    /** The same of any fighter's arts: one after another, by two of them each, set down so and told so to begin. */
    static <F extends SparringShinigami, A extends BoutArt<F>> void strikeWhereDrawn(GameTestHelper helper, List<A> arts, BiFunction<A, Vec3, F> fighter,
            BiConsumer<F, A> begin) {
        Vec3 off = new Vec3(0.8, 2.0, 11.5);
        GameTestSequence steps = helper.startSequence();
        for (A art : arts) {
            List<F> guards = new ArrayList<>();
            List<Player> souls = new ArrayList<>();
            steps = steps.thenExecute(() -> {
                for (double z : new double[] {4.5, 11.5}) {
                    F guard = fighter.apply(art, new Vec3(9.5, 2.0, z));
                    Player soul = soul(helper, new Vec3(13.5, 2.0, z));
                    guard.takeUp(soul);
                    guard.fight();
                    guard.setTarget(soul);
                    begin.accept(guard, art);
                    guards.add(guard);
                    souls.add(soul);
                }
            }).thenExecuteAfter(art.tell() - art.ground().toLeave() + 3, () -> {
                // As early as whoever runs for it goes, it is aimed no more.
                helper.assertTrue(art.tell() > art.ground().toLeave(), art + " lands before anybody could run off its ground");
                souls.get(1).setPos(helper.absoluteVec(off));
            }).thenExecuteAfter(art.ground().toLeave() - 6, () -> {
                helper.assertTrue(guards.getFirst().telling() && whole(souls.get(0)) && whole(souls.get(1)), art + " struck before its time");
            }).thenExecuteAfter(6, () -> {
                helper.assertFalse(whole(souls.get(0)), art + " did not strike a soul on its ground");
                helper.assertTrue(whole(souls.get(1)), art + " struck a soul that had stepped off it");
            });
            if (art.ground().times() > 1 && art.shape() == BoutArt.Shape.SPOT) {
                // Its next blow falls where the soul stood as the last one landed, and gives it as long.
                steps = steps.thenExecuteAfter(3, () -> souls.get(1).setPos(helper.absoluteVec(new Vec3(13.5, 2.0, 11.5))))
                        .thenExecuteAfter(art.ground().every() - 1, () -> helper.assertTrue(art.ground().every() > art.ground().toLeave()
                                && whole(souls.get(1)), art + " struck a soul again that had stepped off its next ground"));
            }
            steps = steps.thenExecute(() -> QuincyArtsTests.discardAll(guards));
        }
        steps.thenSucceed();
    }

    private static boolean whole(Player soul) {
        return soul.getHealth() == soul.getMaxHealth();
    }

    /** One left to itself does arts of its own accord, and blows between them. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void itFightsByItsArts(GameTestHelper helper) {
        RoyalGuard guard = guard(helper, RoyalGuard.Person.SENJUMARU, new Vec3(4.5, 2.0, 7.5));
        Player soul = soul(helper, new Vec3(8.5, 2.0, 7.5));
        guard.takeUp(soul);
        guard.fight();
        int[] told = {0};
        boolean[] was = {false};
        helper.onEachTick(() -> {
            told[0] += guard.telling() && !was[0] ? 1 : 0;
            was[0] = guard.telling();
            soul.setHealth(soul.getMaxHealth());
        });
        helper.startSequence().thenExecuteAfter(40, () -> helper.assertTrue(told[0] == 0, "it began an art as the fight began"))
                .thenWaitUntil(() -> helper.assertTrue(told[0] >= 3, "it did " + told[0] + " arts"))
                .thenExecute(() -> {
                    guard.standDown();
                    helper.assertTrue(guard.foe() == null && guard.getHealth() == guard.getMaxHealth(), "it did not stand down");
                }).thenExecuteAfter(5, () -> {
                    helper.assertFalse(guard.telling(), "it is still at an art");
                    guard.discard();
                }).thenSucceed();
    }

    /** An art that wins it the bout is the last it does: it is back where it stood, facing as it did. No fall costs a soul anything meanwhile. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theLastBlowIsTheLast(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(8.5, 2.0, 7.5));
        SoulData data = SoulLogic.get(soul);
        data.setMaxReiryoku(1000.0F);
        RoyalGuard kirinji = guard(helper, RoyalGuard.Person.KIRINJI, new Vec3(4.5, 2.0, 7.5));
        kirinji.moveTo(kirinji.getX(), kirinji.getY(), kirinji.getZ(), 90.0F, 0.0F);
        Vec3 stood = kirinji.position();
        helper.startSequence().thenExecuteAfter(TogabitoTests.HURTABLE, () -> {
            long now = helper.getLevel().getGameTime();
            helper.assertTrue(Bout.beginRoyal(soul, kirinji, now) == Bout.Start.STARTED, "the bout did not begin");
            for (long at = now + 1L; at <= now + 100L; at++) {
                Bout.tick(soul, data, at);
            }
            helper.assertTrue(kirinji.fights(soul), "it does not run");
            soul.hurt(helper.getLevel().damageSources().fall(), 8.0F);
            helper.assertTrue(soul.getHealth() == soul.getMaxHealth(), "a fall hurt the soul");
            soul.setHealth(3.0F);
            kirinji.setTarget(soul);
            kirinji.begin(RoyalArt.TENSHO_ISSEN);
        }).thenWaitUntil(() -> helper.assertTrue(Bout.of(soul) == null, "the bout goes on")).thenExecuteAfter(3, () -> {
            helper.assertTrue(soul.isAlive() && kirinji.position().closerThan(stood, 0.1) && Math.abs(Mth.wrapDegrees(kirinji.getYRot() - 90.0F)) < 1.0F,
                    "he stands at " + helper.relativeVec(kirinji.position()) + ", turned to " + kirinji.getYRot());
            kirinji.discard();
        }).thenSucceed();
    }

    /** Any soul that sees spirits may have a bout; the first win over each brings growth, any other none, and all five the last honour. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void eachIsBeatenForGoodOnce(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        SoulData data = SoulLogic.get(soul);
        long now = helper.getLevel().getGameTime();
        RoyalGuard first = guard(helper, RoyalGuard.Person.KIRINJI, new Vec3(8.5, 2.0, 4.5));
        helper.assertTrue(Bout.beginRoyal(ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.HUMAN, 10.0F)), first, now) == Bout.Start.UNFIT,
                "it fights one who cannot see it");
        SoulLogic.changeState(data, SoulState.HOLLOW);
        data.setMaxReiryoku(1000.0F);
        first.perform(soul, NpcAction.ROYAL_BOUT);
        helper.assertTrue(Bout.of(soul) != null && first.foe() == soul && first.getMaxHealth() > 150.0F, "it does not take up a Hollow");
        helper.assertTrue(Bout.beginRoyal(soul, first, now) == Bout.Start.ALREADY, "a soul has two bouts");
        Bout.end(soul, Bout.End.LOST);
        helper.assertTrue(soul.getData(SoulAttachments.ROYAL).victories() == 0 && data.maxReiryoku() == 1000.0F, "a lost bout brought something");
        first.discard();
        double share = 1.0 + BleachConfig.get(BleachConfig.VICTORY_SHARE);
        int beaten = 0;
        for (RoyalGuard.Person person : RoyalGuard.Person.values()) {
            RoyalGuard guard = guard(helper, person, new Vec3(8.5, 2.0, 4.5));
            for (int again = 0; again < 2; again++) {
                guard.invulnerableTime = 0;
                float before = data.maxReiryoku();
                helper.assertTrue(Bout.beginRoyal(soul, guard, now) == Bout.Start.STARTED, person + " takes nobody up");
                Bout bout = Bout.of(soul);
                for (long at = now + 1L; at <= now + 100L; at++) {
                    Bout.tick(soul, data, at);
                }
                helper.assertTrue(guard.fights(soul), person + " does not fight after the count");
                guard.hurt(helper.getLevel().damageSources().playerAttack(soul), 1.0E6F);
                Bout.tick(soul, data, now + 101L);
                beaten += again == 0 ? 1 : 0;
                double grown = data.maxReiryoku() / before;
                helper.assertTrue(bout.end() == Bout.End.WON && guard.isAlive() && guard.foe() == null && soul.getData(SoulAttachments.ROYAL).victories() == beaten
                        && Math.abs(grown - (again == 0 ? share : 1.0)) < 1.0E-3, person + " beaten " + (again + 1) + " times: " + bout.end() + ", grown " + grown);
            }
            helper.assertTrue(DangaiTests.earned(soul, "royal_bout") && DangaiTests.earned(soul, "royal_bouts") == (beaten == 5), "the honours after " + beaten);
            guard.discard();
        }
        helper.succeed();
    }

    /** The Soul King's eyes open on a soul in his hall; he regards one that kneels with all five beaten, once, and no other. */
    @GameTest(template = "field", timeoutTicks = 1200)
    public static void theSoulKingRegardsOnce(GameTestHelper helper) {
        ServerLevel palace = ReiokyuTests.palace(helper);
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        SoulData data = SoulLogic.get(soul);
        Vec3 under = new Vec3(ReiokyuPlan.THRONE.x + 3.0, ReiokyuPlan.Island.GREAT_PALACE.y + 2.0, ReiokyuPlan.THRONE.z);
        BlockPos seat = BlockPos.containing(ReiokyuPlan.THRONE);
        helper.assertTrue(ReiokyuPlan.inTheHall(under) && !ReiokyuPlan.inTheHall(ReiokyuPlan.LANDING) && !ReiokyuPlan.inTheHall(under.add(0.0, 40.0, 0.0))
                && !ReiokyuPlan.inTheHall(under.add(30.0, 0.0, 0.0)), "his hall is not where it is");
        helper.startSequence().thenExecuteAfter(5, () -> helper.assertTrue(ReiokyuTravel.enter(soul), "the soul was not sent"))
                .thenWaitUntil(() -> {
                    palace.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(seat), 3, seat);
                    GateTests.patiently(helper, palace.isPositionEntityTicking(seat) && palace.areEntitiesLoaded(ChunkPos.asLong(seat)), "his hall never ticks");
                }).thenExecute(() -> {
                    SoulKing king = RoyalKeeper.keepKing(palace);
                    helper.assertTrue(king != null && RoyalKeeper.keepKing(palace) == king, "he is not kept");
                    king.look(palace);
                    helper.assertTrue(!king.awake() && !king.hurt(palace.damageSources().generic(), 100.0F), "he wakes for nobody");
                    soul.setPos(under);
                    soul.setOnGround(true);
                    king.look(palace);
                    helper.assertTrue(king.awake() && DangaiTests.earned(soul, "soul_king"), "he does not see a soul before him");
                    data.setMaxReiryoku(1000.0F);
                    soul.setData(SoulAttachments.ROYAL, new RoyalRecord(-1L, 0, false, 0b01111, false));
                    kneel(king, palace, soul);
                    helper.assertTrue(data.maxReiryoku() == 1000.0F && !DangaiTests.earned(soul, "regarded"), "he regards one who has beaten four");
                    soul.setData(SoulAttachments.ROYAL, soul.getData(SoulAttachments.ROYAL).withBeaten(RoyalGuard.Person.ICHIBE));
                    float greater = (float) (1000.0 * (1.0 + BleachConfig.get(BleachConfig.KINGS_SHARE)));
                    for (int i = 0; i < 2; i++) {
                        kneel(king, palace, soul);
                        helper.assertTrue(Math.abs(data.maxReiryoku() - greater) < 0.5F && soul.getData(SoulAttachments.ROYAL).regarded()
                                && DangaiTests.earned(soul, "regarded"), "knelt " + (i + 1) + " times it holds " + data.maxReiryoku());
                    }
                    soul.setPos(ReiokyuPlan.LANDING);
                    king.look(palace);
                    helper.assertFalse(king.awake(), "his eyes stay open on nobody");
                    king.discard();
                }).thenSucceed();
    }

    /** Has this soul stand, kneel for as long as he asks and a little longer, and stand up again. */
    private static void kneel(SoulKing king, ServerLevel palace, ServerPlayer soul) {
        king.look(palace);
        soul.setShiftKeyDown(true);
        for (int i = 0; i < 25; i++) {
            king.look(palace);
        }
        soul.setShiftKeyDown(false);
    }
}
