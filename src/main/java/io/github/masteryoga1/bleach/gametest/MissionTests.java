package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.GargantaRift;
import io.github.masteryoga1.bleach.entity.HeiligPfeil;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.friends.TookPart;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.ArrancarNpcEvents;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.DevourEvents;
import io.github.masteryoga1.bleach.soul.DevourLogic;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.HollowEvents;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.MaskFragments;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.Mission.Deed;
import io.github.masteryoga1.bleach.soul.Mission.Side;
import io.github.masteryoga1.bleach.soul.MissionPage;
import io.github.masteryoga1.bleach.soul.MissionRecord;
import io.github.masteryoga1.bleach.soul.MissionRecord.Offer;
import io.github.masteryoga1.bleach.soul.Missions;
import io.github.masteryoga1.bleach.soul.Orders;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ShinigamiEvents;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/**
 * Tests for the missions: which kinds of soul have a board and what stands on it, what each mission counts, what one done
 * brings, what comes for one, and how all of it is kept.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class MissionTests {
    private static final Vec3 HERE = new Vec3(4.5, 1.0, 4.5);
    /** So far below none, no mission is done in a test that asks only whether its deed counts. */
    static final int LONG_WAY = -100;
    /** How long after what a mission brought the next may come, by the config's 45 seconds, and its 20 once none is left. */
    private static final long WAIT = 900L, NEXT = 400L;

    private MissionTests() {
    }

    /** A joined player of this soul. */
    private static ServerPlayer joined(GameTestHelper helper, SoulData soul) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, HERE);
        player.setData(SoulAttachments.SOUL, soul);
        return player;
    }

    /** Makes this player another kind of soul, as strong as this. */
    private static SoulData turn(ServerPlayer player, Side side, float reiryoku) {
        SoulData soul = switch (side) {
            case HOLLOW -> ShinigamiTests.soul(SoulState.HOLLOW, reiryoku);
            case QUINCY -> QuincyTests.quincy(Bloodline.GEMISCHT, 1, reiryoku);
            case FULLBRINGER -> XcutionTests.fullbringer(1);
            case SUBSTITUTE -> ShinigamiTests.substitute(reiryoku);
            case VISORED -> {
                SoulData visored = ZanpakutoTests.soul(SoulState.SHINIGAMI, reiryoku);
                VisoredLogic.setRecord(visored, VisoredLogic.record(visored).withRootedAt(0L).withSubduedAt(1L));
                yield visored;
            }
            case ARRANCAR -> ShinigamiTests.soul(SoulState.HUMAN, reiryoku);
        };
        player.setData(SoulAttachments.SOUL, soul);
        if (side == Side.ARRANCAR) {
            ArrancarEvents.become(player, soul, HollowTier.ADJUCHAS, false);
        }
        soul.setMaxReiryoku(reiryoku);
        soul.setReiryoku(reiryoku);
        return soul;
    }

    private static MissionRecord record(ServerPlayer player) {
        return player.getData(SoulAttachments.MISSIONS);
    }

    static int done(ServerPlayer player, Mission mission) {
        Offer offer = record(player).offer(mission);
        return offer == null ? -1 : offer.done();
    }

    /** Puts this player on this mission, for a test of something else, with so long a way to go that it never pays. */
    static void setOut(ServerPlayer player, Mission mission) {
        player.setData(SoulAttachments.MISSIONS, new MissionRecord(Missions.day(player), List.of(new Offer(mission.getSerializedName(), LONG_WAY, false, false)),
                mission.getSerializedName(), 0));
    }

    /** Asserts whether this is a deed for the mission this player is on. */
    static void assertCounts(GameTestHelper helper, ServerPlayer player, boolean counts, Runnable deed) {
        Mission mission = record(player).onIt();
        int before = done(player, mission);
        deed.run();
        helper.assertTrue(done(player, mission) == before + (counts ? 1 : 0), "it went from " + before + " to " + done(player, mission) + " of " + mission);
    }

    /** How often it was told this in chat. */
    private static int told(ServerPlayer player, String key) {
        return DutyTests.said(player, "message.bleach.mission." + key).size();
    }

    /** Every mission says what it is and how it is done, every side has one that is easy from the start, and every kind of pay has its words. */
    @GameTest(template = "empty")
    public static void everyMissionHasItsWords(GameTestHelper helper) {
        Language words = Language.getInstance();
        for (Mission mission : Mission.values()) {
            String key = "mission.bleach." + mission.getSerializedName();
            helper.assertTrue(words.has(key) && words.has(key + ".how") && Mission.named(mission.getSerializedName()) == mission, "no words for " + mission);
            helper.assertTrue(!mission.title().getString().contains("%") && !mission.how().getString().contains("%")
                    && mission.title().getString().length() <= 42, "the words of " + mission + ": " + mission.title().getString() + " / " + mission.how().getString());
            helper.assertTrue(mission.worth() >= 1 && mission.worth() <= 3 && mission.need() >= 1 && !mission.sides().isEmpty(), mission + " is odd");
        }
        for (Side side : Side.values()) {
            helper.assertTrue(Stream.of(Mission.values()).filter(mission -> mission.sides().contains(side) && mission.worth() == 1 && mission.from() == 0).count() >= 2
                    && Stream.of(Mission.values()).filter(mission -> mission.sides().contains(side)).count() >= 5, "too few for " + side);
        }
        for (String key : List.of("growth", "xp", "pay", "hollow", "arrancar", "visored", "quincy", "fullbringer")) {
            helper.assertTrue(words.has("mission.bleach.reward." + key), "no words for the pay " + key);
        }
        for (String key : List.of("off", "no_power", "orders", "no_division", "nothing")) {
            helper.assertTrue(words.has("message.bleach.mission.none." + key), "no words for a board refused: " + key);
        }
        for (String key : List.of("sand", "human_world", "night", "gigai", "open_ground")) {
            helper.assertTrue(words.has("message.bleach.mission.lack." + key), "no words for what is lacking: " + key);
        }
        helper.succeed();
    }

    /**
     * For a month of days each kind of soul finds three missions on its board that are for it, an easy one among them and one
     * of the hardest at most, and none that it finished the day before.
     */
    @GameTest(template = "empty")
    public static void aBoardForEachKindOfSoul(GameTestHelper helper) {
        ServerPlayer player = joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        ShriekerComingTests.inPlay(helper.getLevel(), () -> {
            for (Side side : Side.values()) {
                player.setData(SoulAttachments.MISSIONS, MissionRecord.NONE);
                SoulData soul = turn(player, side, 600.0F);
                helper.assertTrue(side.fits(soul) && Missions.refusal(player, soul) == null, "no board for " + side + ": " + Missions.refusal(player, soul));
                List<Mission> open = Missions.open(player, soul);
                helper.assertTrue(open.size() >= 4 && open.stream().allMatch(mission -> mission.sides().stream().anyMatch(each -> each.fits(soul))),
                        side + " is given one of " + open);
                Mission last = null;
                for (long day = 1; day <= 30; day++) {
                    MissionRecord board = Missions.board(player, soul, day);
                    List<Mission> on = board.offers().stream().map(Offer::what).toList();
                    helper.assertTrue(board.day() == day && on.size() == 3 && on.stream().distinct().count() == 3 && open.containsAll(on)
                            && on.getFirst().worth() == 1 && on.stream().filter(mission -> mission.worth() == 3).count() <= 1
                            && board.finished() == 0 && board.onIt() == null, side + " has on day " + day + ": " + board);
                    helper.assertTrue(last == null || !on.contains(last), side + " is given " + last + " two days running");
                    helper.assertTrue(Missions.board(player, soul, day).equals(board), "a second look on the same day changed it");
                    last = on.getFirst();
                    player.setData(SoulAttachments.MISSIONS, new MissionRecord(day, board.offers().stream().map(offer ->
                            new Offer(offer.mission(), offer.done(), offer == board.offers().getFirst(), false)).toList(), "", 1));
                }
            }
        });
        helper.succeed();
    }

    /** A weak soul is given none that is beyond it, and in a world with no Hollows only what needs none; who has no board is told why. */
    @GameTest(template = "empty")
    public static void nobodyIsGivenWhatCannotBeDone(GameTestHelper helper) {
        ServerPlayer player = joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        ShriekerComingTests.inPlay(helper.getLevel(), () -> {
            SoulData quincy = turn(player, Side.QUINCY, 60.0F);
            helper.assertTrue(Missions.open(player, quincy).equals(List.of(Mission.ARROWS, Mission.FAR_SHOT, Mission.MASKS, Mission.NIGHT, Mission.UNHURT, Mission.GUARD, Mission.ARENA)),
                    "a young Quincy is given one of " + Missions.open(player, quincy));
            SoulData hollow = turn(player, Side.HOLLOW, 600.0F);
            helper.assertTrue(!Missions.open(player, hollow).contains(Mission.BIG_GAME) && !Missions.open(player, hollow).contains(Mission.SAND_MEAL),
                    "a small Hollow that was never in Hueco Mundo is given one of " + Missions.open(player, hollow));
            hollow.setTier(PowerPath.HOLLOW, HollowTier.GILLIAN.tier());
            helper.assertTrue(Missions.open(player, hollow).contains(Mission.BIG_GAME), "no big game for a Gillian");
            SoulData visored = turn(player, Side.VISORED, 100.0F);
            helper.assertTrue(!Missions.open(player, visored).contains(Mission.CERO), "a Cero is asked of a Visored that has none yet");
            KidoTests.withConfig(BleachConfig.GARGANTA_ARRIVALS, false, () -> {
                SoulData without = turn(player, Side.SUBSTITUTE, 600.0F);
                helper.assertTrue(Missions.open(player, without).equals(List.of(Mission.SEND_ON, Mission.ARENA)) && Missions.board(player, without, 5L).offers().size() == 2,
                        "with no tears a Substitute is given one of " + Missions.open(player, without));
            });
            KidoTests.withConfig(BleachConfig.MISSIONS, false, () ->
                    helper.assertTrue("off".equals(Missions.refusal(player, turn(player, Side.QUINCY, 60.0F))), "a board where there are none"));
        });
        player.setData(SoulAttachments.MISSIONS, MissionRecord.NONE);
        SoulData human = ShinigamiTests.soul(SoulState.HUMAN, 40.0F), shinigami = ShinigamiTests.soul(SoulState.SHINIGAMI, 40.0F);
        helper.assertTrue("no_power".equals(Missions.refusal(player, human)) && "no_division".equals(Missions.refusal(player, shinigami)), "why there is none");
        Gotei.setRecord(shinigami, ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 9));
        helper.assertTrue("orders".equals(Missions.refusal(player, shinigami)), "a member of a division is told " + Missions.refusal(player, shinigami));
        player.setData(SoulAttachments.SOUL, shinigami);
        run(player, "missions");
        run(player, "missions start feed");
        helper.assertTrue(told(player, "none.orders") == 2 && record(player).equals(MissionRecord.NONE), "it was told " + TestPlayers.chat(player));
        helper.succeed();
    }

    private static void run(ServerPlayer player, String command) {
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
    }

    /**
     * Only the one started counts, and what is done of it stays while another is under way. The last deed ends it; it can't be
     * done again that day. In the morning all are new but the one under way, which keeps what was done.
     */
    @GameTest(template = "empty")
    public static void oneAtATime(GameTestHelper helper) {
        ServerPlayer player = joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        SoulData soul = turn(player, Side.SUBSTITUTE, 100.0F);
        long today = Missions.day(player);
        player.setData(SoulAttachments.MISSIONS, new MissionRecord(today, Stream.of(Mission.HUNT, Mission.SEND_ON, Mission.MASKS)
                .map(mission -> new Offer(mission.getSerializedName(), 0, false, false)).toList(), "", 0));
        Stream.of(Deed.values()).forEach(deed -> Missions.deed(player, deed));
        helper.assertTrue(done(player, Mission.SEND_ON) == 0 && !Missions.finish(player, soul) && !Missions.stop(player), "one counted that was never started");
        run(player, "missions start send_on");
        helper.assertTrue(record(player).onIt() == Mission.SEND_ON && told(player, "started") == 1, "not started by the command: " + record(player));
        Stream.of(Deed.values()).forEach(deed -> Missions.deed(player, deed));
        run(player, "missions start masks");
        Missions.deed(player, Deed.CRACKED);
        Missions.deed(player, Deed.SENT_ON);
        helper.assertTrue(done(player, Mission.SEND_ON) == 1 && done(player, Mission.MASKS) == 1 && record(player).onIt() == Mission.MASKS, "two at once: " + record(player));
        run(player, "missions stop");
        Missions.deed(player, Deed.CRACKED);
        helper.assertTrue(record(player).onIt() == null && done(player, Mission.MASKS) == 1, "one counted that rests");
        run(player, "missions start send_on");
        Missions.deed(player, Deed.SENT_ON);
        Missions.deed(player, Deed.SENT_ON);
        helper.assertTrue(record(player).offer(Mission.SEND_ON).finished() && record(player).onIt() == null && record(player).total() == 1 && told(player, "finished") == 1 && DangaiTests.earned(player, "mission"),
                "three sent on left " + record(player));
        run(player, "missions start send_on");
        run(player, "missions start feed");
        helper.assertTrue(told(player, "done_already") == 1 && told(player, "not_there") == 1 && record(player).onIt() == null, "started what it can't be");
        run(player, "missions");
        helper.assertTrue(told(player, "today") == 1, "the board is not told");

        run(player, "missions start masks");
        ShriekerComingTests.inPlay(helper.getLevel(), () -> {
            helper.assertTrue(!Missions.wake(player, soul, today) && Missions.wake(player, soul, today + 1) && told(player, "morning") == 1, "the morning is not told once");
            MissionRecord board = record(player);
            helper.assertTrue(board.onIt() == Mission.MASKS && board.offer(Mission.MASKS).done() == 1 && board.offers().size() == 3
                    && board.offer(Mission.SEND_ON) == null && board.finished() == 0 && board.total() == 1, "in the morning there is " + board);
            // Another kind of soul has no use for a Substitute's, but keeps what it finished ticked off.
            Missions.finish(player, soul);
            helper.assertTrue(record(player).finished() == 1, "not finished");
            SoulData hollow = turn(player, Side.HOLLOW, 100.0F);
            MissionRecord other = Missions.board(player, hollow, today + 1);
            helper.assertTrue(other.offers().size() == 3 && other.offer(Mission.MASKS).finished()
                    && other.offers().stream().allMatch(offer -> offer.what().sides().contains(Side.HOLLOW)), "as a Hollow it has " + other);
        });
        helper.succeed();
    }

    /** Has this soul on this mission bring down a Hollow of this kind by this blow, and asserts whether it counts. */
    private static void fells(GameTestHelper helper, ServerPlayer player, Mission mission, HollowKind kind, Vec3 at, DamageSource blow, boolean counts) {
        helper.assertTrue(Missions.give(player, SoulLogic.get(player), mission), mission + " is not for this soul");
        int why = told(player, "not_so"), before = record(player).total();
        for (int each = 0; each < 2; each++) {
            Hollow hollow = ModEntities.hollowType(kind).create(player.serverLevel());
            hollow.setPos(at);
            CommonHooks.onLivingDeath(hollow, blow);
        }
        int done = record(player).total() > before ? mission.need() : done(player, mission);
        helper.assertTrue(done == (counts ? Math.min(2, mission.need()) : 0) && told(player, "not_so") == why + (counts ? 0 : 1),
                "for " + mission + " a " + kind + " by " + blow.getMsgId() + " counts " + done + ", and why not is told " + (told(player, "not_so") - why) + " times");
    }

    /** Which Hollows brought down count for each mission that asks how; the first that does not is explained, and no more. */
    @GameTest(template = "empty")
    public static void howTheyFallCounts(GameTestHelper helper) {
        ServerPlayer player = joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        Vec3 near = player.position().add(3.0, 0.0, 0.0), far = player.position().add(0.0, 0.0, 25.0);
        DamageSource hand = player.damageSources().playerAttack(player), arrow = player.damageSources().source(HeiligPfeil.DAMAGE_TYPE, player),
                cero = player.damageSources().source(CeroBeam.DAMAGE, player);

        turn(player, Side.QUINCY, 100.0F);
        fells(helper, player, Mission.ARROWS, HollowKind.SPIDER, near, arrow, true);
        fells(helper, player, Mission.ARROWS, HollowKind.SPIDER, near, hand, false);
        fells(helper, player, Mission.FAR_SHOT, HollowKind.SPIDER, near, arrow, false);
        fells(helper, player, Mission.FAR_SHOT, HollowKind.SPIDER, far, arrow, true);
        fells(helper, player, Mission.MENOS, HollowKind.GILLIAN, near, hand, true);
        fells(helper, player, Mission.UNHURT, HollowKind.SPIDER, near, hand, true);
        // One that got away long after the last blow was nobody's last blow, but was beaten all the same.
        Hollow away = ModEntities.GILLIAN.get().create(player.serverLevel());
        Missions.give(player, SoulLogic.get(player), Mission.ARROWS);
        HollowEvents.onDrivenOff(away, player);
        helper.assertTrue(done(player, Mission.ARROWS) == 0, "a Gillian that nobody shot counts as shot");
        Missions.give(player, SoulLogic.get(player), Mission.MENOS);
        HollowEvents.onDrivenOff(away, player);
        helper.assertTrue(record(player).offer(Mission.MENOS).finished(), "a Gillian driven off counts for nothing");
        // High up, as the players of the tests next door are somebody too, and may stand within a guard's reach down here.
        fells(helper, player, Mission.GUARD, HollowKind.SPIDER, player.position().add(0.0, 60.0, 0.0), hand, false);
        // Each of Karakura's people is somebody, those with a name too.
        for (EntityType<? extends LivingEntity> somebody : List.of(ModEntities.KARAKURA_FOLK.get(), ModEntities.KARAKURA_CITIZEN.get())) {
            LivingEntity saved = helper.spawn(somebody, HERE.add(3.0, 0.0, 0.0));
            // Once in a long while nobody was found here: this says whether it came at all, and whether the land it stands on was awake.
            helper.assertTrue(player.serverLevel().getEntity(saved.getUUID()) == saved && saved.isAlive(), "the " + somebody.getDescriptionId()
                    + " is not there: added " + saved.isAddedToLevel() + ", removed as " + saved.getRemovalReason() + ", at " + saved.position() + ", awake "
                    + player.serverLevel().isPositionEntityTicking(saved.blockPosition()) + ", the player's " + player.serverLevel().isPositionEntityTicking(player.blockPosition()));
            fells(helper, player, Mission.GUARD, HollowKind.SPIDER, near, hand, true);
            saved.discard();
        }
        fells(helper, player, Mission.SAND, HollowKind.SPIDER, near, hand, false);

        SoulData visored = turn(player, Side.VISORED, 900.0F);
        fells(helper, player, Mission.MASKED, HollowKind.SPIDER, near, hand, false);
        VisoredEvents.putOnMask(player, visored, player.level().getGameTime(), true);
        helper.assertTrue(VisoredLogic.isMasked(visored), "the mask is not on");
        fells(helper, player, Mission.MASKED, HollowKind.SPIDER, near, hand, true);
        fells(helper, player, Mission.CERO, HollowKind.SPIDER, near, cero, true);
        fells(helper, player, Mission.CERO, HollowKind.SPIDER, near, hand, false);

        turn(player, Side.FULLBRINGER, 40.0F);
        fells(helper, player, Mission.DRAWN, HollowKind.SPIDER, near, hand, false);
        turn(player, Side.HOLLOW, 100.0F);
        fells(helper, player, Mission.FEED, HollowKind.SPIDER, near, hand, false);
        turn(player, Side.SUBSTITUTE, 100.0F);
        fells(helper, player, Mission.HUNT, HollowKind.SPIDER, near, hand, true);
        // Another kills it, or eats it: a part in it is enough for a hunt.
        ServerPlayer friend = joined(helper, ShinigamiTests.soul(SoulState.HOLLOW, 100.0F));
        for (DamageSource end : List.of(friend.damageSources().playerAttack(friend), friend.damageSources().source(DevourLogic.DEVOURED, friend))) {
            Missions.give(player, SoulLogic.get(player), Mission.HUNT);
            Hollow shared = helper.spawn(ModEntities.hollowType(HollowKind.SPIDER), 6, 2, 6);
            TookPart.struck(shared, player);
            CommonHooks.onLivingDeath(shared, end);
            shared.discard();
            helper.assertTrue(done(player, Mission.HUNT) == 1, "a part in one ended by " + end.getMsgId() + " counts " + done(player, Mission.HUNT));
        }
        Missions.give(player, SoulLogic.get(player), Mission.HUNT);
        Hollow lizard = ModEntities.hollowType(HollowKind.LIZARD).create(player.serverLevel());
        CommonHooks.onLivingDeath(lizard, hand);
        helper.assertTrue(done(player, Mission.HUNT) == 0, "a lizard is a Hollow to hunt");
        helper.succeed();
    }

    /** In Hueco Mundo Hollows count for a soul sent there, and Arrancar and Adjuchas for the hardest; nowhere else. */
    @GameTest(template = "empty")
    public static void theSandCounts(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper);
        ServerPlayer player = joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        SoulData soul = turn(player, Side.ARRANCAR, 900.0F);
        DamageSource hand = player.damageSources().playerAttack(player);
        for (ServerLevel level : List.of(helper.getLevel(), hueco)) {
            int counted = level == hueco ? 1 : 0;
            Missions.give(player, soul, Mission.SAND);
            CommonHooks.onLivingDeath(ModEntities.hollowType(HollowKind.SPIDER).create(level), hand);
            helper.assertTrue(done(player, Mission.SAND) == counted, "a Hollow in " + level.dimension().location() + " counts " + done(player, Mission.SAND));
            Missions.give(player, soul, Mission.NUMEROS);
            CommonHooks.onLivingDeath(ModEntities.hollowType(HollowKind.ADJUCHAS).create(level), hand);
            ArrancarNpcEvents.onSlain(ModEntities.ARRANCAR.get().create(level), hand);
            helper.assertTrue(done(player, Mission.NUMEROS) == 2 * counted, "an Arrancar and an Adjuchas in " + level.dimension().location() + " count "
                    + done(player, Mission.NUMEROS));
        }
        helper.succeed();
    }

    /** What a Hollow eats, a mask cracked and a soul sent on count where the game tells of them, and nothing while the soul is not its own. */
    @GameTest(template = "empty")
    public static void theOtherDeedsCount(GameTestHelper helper) {
        ServerPlayer player = joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        long now = helper.getLevel().getGameTime();
        SoulData hollow = turn(player, Side.HOLLOW, 100.0F);
        DevourLogic.Meal spider = new DevourLogic.Meal(DevourLogic.Prey.HOLLOW, HollowKind.SPIDER, 10.0F, 5.0F, 1, 0, true),
                gillian = new DevourLogic.Meal(DevourLogic.Prey.HOLLOW, HollowKind.GILLIAN, 10.0F, 5.0F, 1, 0, true),
                lizard = new DevourLogic.Meal(DevourLogic.Prey.HOLLOW, HollowKind.LIZARD, 10.0F, 5.0F, 1, 0, true),
                plus = new DevourLogic.Meal(DevourLogic.Prey.PLUS, null, 10.0F, 5.0F, 1, 0, false);
        Missions.give(player, hollow, Mission.FEAST);
        for (DevourLogic.Meal meal : List.of(spider, gillian, lizard, plus)) {
            DevourEvents.reward(player, hollow, meal, now);
        }
        helper.assertTrue(done(player, Mission.FEAST) == 2, "a Spider, a Gillian, a Lizard and a Plus make " + done(player, Mission.FEAST) + " Hollows eaten");
        Missions.give(player, hollow, Mission.LOST_SOULS);
        DevourEvents.reward(player, hollow, spider, now);
        DevourEvents.reward(player, hollow, plus, now);
        helper.assertTrue(done(player, Mission.LOST_SOULS) == 1, "Pluses eaten: " + done(player, Mission.LOST_SOULS));
        Missions.give(player, hollow, Mission.BIG_GAME);
        DevourEvents.reward(player, hollow, spider, now);
        helper.assertTrue(done(player, Mission.BIG_GAME) == 0, "a Spider is big game");
        DevourEvents.reward(player, hollow, gillian, now);
        helper.assertTrue(record(player).offer(Mission.BIG_GAME).finished(), "a Gillian is no big game");

        SoulData substitute = turn(player, Side.SUBSTITUTE, 100.0F);
        Missions.give(player, substitute, Mission.MASKS);
        MaskFragments.onFreshCrack(player, helper.spawn(ModEntities.hollowType(HollowKind.SPIDER), 6, 2, 6), now);
        helper.assertTrue(done(player, Mission.MASKS) == 1, "a mask cracked counts " + done(player, Mission.MASKS));
        Missions.give(player, substitute, Mission.SEND_ON);
        ShinigamiEvents.konsoPlus(player, helper.spawn(ModEntities.PLUS.get(), 6, 2, 3));
        helper.assertTrue(done(player, Mission.SEND_ON) == 1, "a soul sent on counts " + done(player, Mission.SEND_ON));
        CompoundTag note = new CompoundTag();
        note.putBoolean("test", true);
        player.setData(SoulAttachments.BEFORE_DUEL, note);
        Missions.deed(player, Deed.SENT_ON);
        player.removeData(SoulAttachments.BEFORE_DUEL);
        KidoTests.withConfig(BleachConfig.MISSIONS, false, () -> Missions.deed(player, Deed.SENT_ON));
        helper.assertTrue(done(player, Mission.SEND_ON) == 1, "it counts in a duel, or while there are no missions");
        helper.succeed();
    }

    /** A mission done gives growth, xp, emeralds and its side's own gift by its worth, just as it says; a whole board done gives more. */
    @GameTest(template = "empty")
    public static void itPaysWhatItSays(GameTestHelper helper) {
        ServerPlayer player = joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        KidoTests.withConfig(BleachConfig.LEVEL_UP_GROWTH, 0.0, () -> {
            SoulData hollow = turn(player, Side.HOLLOW, 1_000.0F);
            hollow.setHollow(hollow.hollow().withSouls(10).withSatiety(20.0F));
            pays(helper, player, Mission.FEAST, 20.0F, 0);
            helper.assertTrue(hollow.hollow().souls() == 14 && hollow.hollow().satiety() > 45.0F, "a Hollow has " + hollow.hollow());
            SoulData quincy = turn(player, Side.QUINCY, 100.0F);
            pays(helper, player, Mission.ARROWS, 4.0F, 2);
            helper.assertTrue(quincy.quincy().training() == 15, "a Quincy has " + quincy.quincy());
            SoulData fullbringer = turn(player, Side.FULLBRINGER, 100.0F);
            pays(helper, player, Mission.GAME, 12.0F, 6);
            helper.assertTrue(fullbringer.fullbring().mastery() == 45, "a Fullbringer has " + fullbringer.fullbring());
            SoulData visored = turn(player, Side.VISORED, 100.0F);
            pays(helper, player, Mission.MASKED, 4.0F, 2);
            helper.assertTrue(VisoredLogic.record(visored).maskTrainedTicks() == 600L, "a Visored has " + VisoredLogic.record(visored));
            SoulData substitute = turn(player, Side.SUBSTITUTE, 100.0F);
            pays(helper, player, Mission.HUNT, 4.0F, 2);
            helper.assertTrue(substitute.xp(Stat.REIATSU_CONTROL) > 0 || substitute.level(Stat.REIATSU_CONTROL) > 0, "a Substitute learned no Reiatsu Control");
            SoulData arrancar = turn(player, Side.ARRANCAR, 100.0F);
            pays(helper, player, Mission.UNHURT, 8.0F, 4);
            helper.assertTrue(arrancar.hollow().arrancar().espada().foughtTicks() == 1_200L, "an Arrancar has " + arrancar.hollow().arrancar());

            // The whole board, the last of it an easy one: one unit for that and two on top.
            player.setData(SoulAttachments.MISSIONS, new MissionRecord(Missions.day(player), List.of(new Offer("night", 3, true, false),
                    new Offer("arrows", 3, false, false)), "arrows", 7));
            SoulData last = turn(player, Side.QUINCY, 100.0F);
            Missions.deed(player, Deed.FELLED);
            helper.assertTrue(Math.abs(last.maxReiryoku() - 112.0F) < 0.5F && told(player, "all_done") == 1 && record(player).total() == 8 && record(player).allFinished(),
                    "a whole board left " + last.maxReiryoku() + " and " + record(player));
            helper.assertTrue(DangaiTests.earned(player, "mission_day") && !DangaiTests.earned(player, "mission_master"), "a whole day's earned the wrong ones");

            // The 24th and the 25th it ever did.
            for (int before = Missions.MASTERED - 2; before < Missions.MASTERED; before++) {
                helper.assertFalse(DangaiTests.earned(player, "mission_master"), before + " done make a master");
                player.setData(SoulAttachments.MISSIONS, new MissionRecord(Missions.day(player), List.of(new Offer("arrows", 3, false, false)), "arrows", before));
                Missions.deed(player, Deed.FELLED);
            }
            helper.assertTrue(DangaiTests.earned(player, "mission_master"), record(player).total() + " done make no master");
        });
        helper.succeed();
    }

    /** Has this player finish this mission, and asserts what it grew, and how many emeralds it got. */
    private static void pays(GameTestHelper helper, ServerPlayer player, Mission mission, float growth, int emeralds) {
        SoulData soul = SoulLogic.get(player);
        player.getInventory().clearContent();
        // Another stays undone beside it, so that no whole board pays on top.
        player.setData(SoulAttachments.MISSIONS, new MissionRecord(Missions.day(player), List.of(new Offer(Stream.of(Mission.values())
                .filter(other -> other != mission && other.sideOf(soul) != null).findFirst().orElseThrow().getSerializedName(), 0, false, false)), "", 0));
        float before = soul.maxReiryoku();
        int xp = soul.xp(mission.art());
        helper.assertTrue(Missions.give(player, soul, mission) && Missions.pays(player, soul, mission).size() >= 3 && Missions.finish(player, soul), mission + " can't be finished");
        helper.assertTrue(Math.abs(soul.maxReiryoku() - before - growth) < 0.1F && player.getInventory().countItem(Items.EMERALD) == emeralds
                && (soul.level(mission.art()) > 0 || soul.xp(mission.art()) - xp >= 40 * mission.worth()), mission + " gave " + (soul.maxReiryoku() - before) + " reiryoku, "
                + player.getInventory().countItem(Items.EMERALD) + " emeralds and " + (soul.xp(mission.art()) - xp) + " xp");
    }

    /** A mission brings its Hollows through a tear, not too soon after another, and none where or while it can't be done, which it says. */
    @GameTest(template = "field", batch = "mission_calls", timeoutTicks = 400)
    public static void itBringsItsHollows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        OrderTests.onHeldGround(helper, player -> ShriekerComingTests.inPlay(level, () -> KidoTests.withConfig(BleachConfig.HUNTER_ENABLED, false, () -> {
            long now = level.getGameTime();
            SoulData arrancar = turn(player, Side.ARRANCAR, 900.0F);
            Missions.give(player, arrancar, Mission.RELEASED);
            brings(helper, player, now, false, "lack.sand");
            SoulData visored = turn(player, Side.VISORED, 60.0F);
            brings(helper, player, now, false);
            Missions.give(player, visored, Mission.MASKED);
            visored.setBody(BodyRecord.WORN);
            brings(helper, player, now, false, "lack.gigai");
            SoulData soul = turn(player, Side.SUBSTITUTE, 60.0F);
            brings(helper, player, now, false);
            Missions.give(player, soul, Mission.NIGHT);
            brings(helper, player, now, false, "lack.night");
            // The same again within the minute is not told twice.
            brings(helper, player, now + 200L, false);
            Missions.give(player, soul, Mission.HUNT);
            KidoTests.withConfig(BleachConfig.MISSION_TEAR_SECONDS, 0, () -> brings(helper, player, now, false));

            brings(helper, player, now, true);
            List<GargantaRift> tears = BossLedgerTests.riftsFor(player.server, player);
            helper.assertTrue(tears.size() == 1 && !tears.getFirst().pending().isEmpty(), "a hunt brought " + tears);
            OrderTests.clearAway(player);
            // Its Hollow still about: the next takes its time. None left: it comes soon.
            Hollow about = ModEntities.hollowType(HollowKind.SPIDER).create(level);
            about.setPos(player.position().add(3.0, 0.0, 0.0));
            level.addFreshEntity(about);
            brings(helper, player, now + WAIT - 1L, false);
            about.discard();
            brings(helper, player, now + NEXT - 1L, false);
            brings(helper, player, now + NEXT, true);
            OrderTests.clearAway(player);
            Missions.give(player, soul, Mission.SEND_ON);
            brings(helper, player, now + NEXT + WAIT, true);
            helper.assertTrue(level.getEntitiesOfClass(PlusSpirit.class, player.getBoundingBox().inflate(44.0), PlusSpirit::isAmbient).size() == 1, "no ghost came");
            OrderTests.clearAway(player);
            Missions.give(player, soul, Mission.TOWN);
            brings(helper, player, now + 3L * WAIT, false);

            // A Visored on a mission still sees what its division's order brings, when that is due.
            SoulData member = turn(player, Side.VISORED, 60.0F);
            Gotei.setRecord(member, ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 9));
            Missions.give(player, member, Mission.MASKED);
            Orders.give(player, member, Orders.Kind.KONSO);
            brings(helper, player, now, true);
            OrderTests.clearAway(player);
            boolean came = false;
            for (int each = 0; each < 5 && !came; each++) {
                came = Orders.call(player, member, now + 200L);
            }
            helper.assertTrue(came, "a mission keeps an order from bringing anything");
            OrderTests.clearAway(player);
            brings(helper, player, now + WAIT, false);
            brings(helper, player, now + 200L + WAIT, true);
        })));
    }

    /** Asserts whether something comes for this player's mission now, in a few tries as ground is sought at random, and what it is told of it. */
    private static void brings(GameTestHelper helper, ServerPlayer player, long now, boolean comes, String... told) {
        int before = TestPlayers.actionBar(player).size();
        boolean came = false;
        for (int each = 0; each < (comes ? 5 : 1) && !came; each++) {
            came = Missions.call(player, SoulLogic.get(player), now, false);
        }
        List<String> said = new ArrayList<>(OrderTests.keys(TestPlayers.actionBar(player)).stream().skip(before).toList());
        helper.assertTrue(came == comes && (comes || said.equals(Stream.of(told).map(key -> "message.bleach.mission." + key).toList())),
                record(player).onIt() + (came ? " brought something" : " brought nothing") + " and said " + said);
    }

    /** The record comes back from a save as it was, one that is torn or from a later version does no harm, and death leaves it. */
    @GameTest(template = "empty")
    public static void itIsKept(GameTestHelper helper) {
        MissionRecord record = new MissionRecord(12L, List.of(new Offer("hunt", 2, false, true), new Offer("masks", 3, true, false)), "hunt", 41);
        helper.assertTrue(MissionRecord.CODEC.parse(NbtOps.INSTANCE, MissionRecord.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow()).getOrThrow().equals(record),
                "another record came back");
        CompoundTag torn = new CompoundTag();
        torn.putString("offers", "none");
        torn.putString("total", "many");
        helper.assertTrue(MissionRecord.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow().equals(MissionRecord.NONE)
                && MissionRecord.CODEC.parse(NbtOps.INSTANCE, torn).getOrThrow().equals(MissionRecord.NONE), "a torn record is no empty one");

        ServerPlayer player = joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        SoulData soul = turn(player, Side.SUBSTITUTE, 100.0F);
        ShriekerComingTests.inPlay(helper.getLevel(), () -> {
            player.setData(SoulAttachments.MISSIONS, new MissionRecord(Missions.day(player), List.of(new Offer("from_later", 2, false, false)), "from_later", 3));
            MissionRecord board = Missions.board(player, soul);
            helper.assertTrue(board.offers().size() == 3 && board.offers().stream().allMatch(offer -> offer.what() != null) && board.onIt() == null && board.total() == 3,
                    "one from a later version left " + board);
        });
        Missions.give(player, soul, Mission.HUNT);
        MissionRecord before = record(player);
        ServerPlayer back = player.server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
        helper.assertTrue(record(back).equals(before), "death left " + record(back));
        back.connection.disconnect(Component.literal("Test finished"));
        helper.succeed();
    }

    /** The page shows the board as it stands, starts one and lets it rest, comes over the wire whole, and says why it is empty. */
    @GameTest(template = "empty")
    public static void thePageShowsTheBoard(GameTestHelper helper) {
        ServerPlayer player = joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        turn(player, Side.QUINCY, 100.0F);
        player.setData(SoulAttachments.MISSIONS, new MissionRecord(Missions.day(player), List.of(new Offer("arrows", 2, false, false),
                new Offer("masks", 3, true, false)), "", 9));
        MissionPage.act(player, MissionPage.Act.LOOK, Mission.FEED);
        assertCard(helper, player, Mission.ARROWS, MissionPage.Stand.OPEN);
        MissionPage.act(player, MissionPage.Act.START, Mission.ARROWS);
        assertCard(helper, player, Mission.ARROWS, MissionPage.Stand.RUNNING);
        MissionPage.act(player, MissionPage.Act.START, Mission.MASKS);
        assertCard(helper, player, Mission.ARROWS, MissionPage.Stand.RUNNING);
        MissionPage.act(player, MissionPage.Act.STOP, Mission.MASKS);
        assertCard(helper, player, Mission.ARROWS, MissionPage.Stand.OPEN);

        MissionPage.Board board = MissionPage.of(player);
        RegistryFriendlyByteBuf wire = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess(), ConnectionType.NEOFORGE);
        MissionPage.Board.STREAM_CODEC.encode(wire, board);
        helper.assertTrue(MissionPage.Board.STREAM_CODEC.decode(wire).equals(board) && !wire.isReadable(), "another board came over the wire");
        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.PLUS, 40.0F));
        helper.assertTrue(MissionPage.of(player).equals(new MissionPage.Board(List.of(), "no_power", 9)), "a Plus has " + MissionPage.of(player));
        helper.succeed();
    }

    /** Asserts how this one stands on a page with two, the other finished, and how many this soul has done. */
    private static void assertCard(GameTestHelper helper, ServerPlayer player, Mission mission, MissionPage.Stand stand) {
        MissionPage.Board board = MissionPage.of(player);
        MissionPage.Card card = board.cards().getFirst();
        helper.assertTrue(card.mission() == mission && card.stand() == stand && card.done() == 2 && card.pays().size() == 4 && board.none().isEmpty() && board.total() == 9
                && board.cards().stream().anyMatch(other -> other.mission() == Mission.MASKS && other.stand() == MissionPage.Stand.FINISHED), "the page shows " + board);
    }

    /** One that is done in a single place tells the way there on its card; the others tell none. */
    @GameTest(template = "empty")
    public static void itsCardTellsTheWay(GameTestHelper helper) {
        ServerPlayer player = joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        // Nothing else can be done here, so that the board has the one mission alone.
        KidoTests.withConfig(BleachConfig.ARENA, false, () -> {
            turn(player, Side.FULLBRINGER, 600.0F);
            assertWay(helper, player, Mission.GAME, "guide.bleach.way.no_house");
            assertWay(helper, player, Mission.DRAWN, "");
            assertWay(helper, player, Mission.NUMEROS, "");
            ServerLevel level = helper.getLevel();
            player.setServerLevel(LasNochesTests.hueco(helper));
            assertWay(helper, player, Mission.NUMEROS, "guide.bleach.way");
            player.setServerLevel(level);
            turn(player, Side.VISORED, 600.0F);
            assertWay(helper, player, Mission.SPAR, "guide.bleach.way.no_warehouse");
        });
        helper.succeed();
    }

    private static void assertWay(GameTestHelper helper, ServerPlayer player, Mission mission, String way) {
        player.setData(SoulAttachments.MISSIONS, new MissionRecord(Missions.day(player), List.of(new Offer(mission.getSerializedName(), 0, false, false)), "", 0));
        MissionPage.act(player, MissionPage.Act.START, mission);
        MissionPage.Card card = MissionPage.of(player).cards().getFirst();
        String told = card.way().map(line -> line.getContents() instanceof TranslatableContents words ? words.getKey() : "?").orElse("");
        helper.assertTrue(card.stand() == MissionPage.Stand.RUNNING && told.equals(way), "the way to " + mission + " is " + card);
    }

    /** The operator's command sends a soul on a mission, ends it as done and makes a new board. */
    @GameTest(template = "empty")
    public static void theCommandHasItsWay(GameTestHelper helper) {
        ServerPlayer player = joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        turn(player, Side.QUINCY, 100.0F);
        ShriekerComingTests.inPlay(helper.getLevel(), () -> {
            operate(player, "bleach mission @s give town");
            helper.assertTrue(record(player).onIt() == Mission.TOWN, "sent on none: " + record(player));
            operate(player, "bleach mission @s give feed");
            helper.assertTrue(record(player).onIt() == Mission.TOWN, "a Quincy is sent to eat");
            operate(player, "bleach mission @s done");
            helper.assertTrue(record(player).total() == 1 && record(player).onIt() == null, "not done: " + record(player));
            operate(player, "bleach mission @s new");
            helper.assertTrue(record(player).finished() == 0 && record(player).offers().size() == 3 && record(player).total() == 1, "no new board: " + record(player));
        });
        helper.assertTrue(player.getInventory().countItem(ModItems.DENREISHINKI.get()) == 0, "it was handed a pager");
        helper.succeed();
    }

    private static void operate(ServerPlayer player, String command) {
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2), command);
    }
}
