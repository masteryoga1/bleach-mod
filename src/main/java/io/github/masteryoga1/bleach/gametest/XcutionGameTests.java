package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Adjuchas;
import io.github.masteryoga1.bleach.entity.BookOfTheEnd;
import io.github.masteryoga1.bleach.entity.CrossOfScaffold;
import io.github.masteryoga1.bleach.entity.DirtyBoots;
import io.github.masteryoga1.bleach.entity.Dollhouse;
import io.github.masteryoga1.bleach.entity.Invader;
import io.github.masteryoga1.bleach.entity.InvadersMustDie;
import io.github.masteryoga1.bleach.entity.JackpotKnuckle;
import io.github.masteryoga1.bleach.entity.TimePact;
import io.github.masteryoga1.bleach.entity.TimeTellsNoLies;
import io.github.masteryoga1.bleach.entity.XcutionArt;
import io.github.masteryoga1.bleach.entity.XcutionMember;
import io.github.masteryoga1.bleach.entity.XcutionMember.Person;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import io.github.masteryoga1.bleach.soul.XcutionRecord;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Yukio's game: his world and its stages, a game from the asking to the way home, and what each of Xcution does in it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class XcutionGameTests {
    private XcutionGameTests() {
    }

    private static ServerLevel digital(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(BleachWorlds.DIGITAL_SPACE);
        helper.assertTrue(level != null && level.getChunkSource().getGenerator() instanceof FlatLevelSource, "the test server has no world of Yukio's");
        return level;
    }

    /** One of the seven on a field, set to fight this soul, and the fight begun. */
    private static XcutionMember against(GameTestHelper helper, Person person, Vec3 at, Player soul) {
        XcutionMember member = XcutionTests.member(helper, person, at);
        member.takeUp(soul);
        member.fight();
        member.setTarget(soul);
        return member;
    }

    /** Each stage has a floor under it, room for the two that fight there and a wall round it, and is whole each time it is loaded. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void eachStageHolds(GameTestHelper helper) {
        ServerLevel level = digital(helper);
        for (GameStage stage : GameStage.values()) {
            BlockPos middle = stage.middle();
            // All in one tick: a chunk asked for is let go again with the next.
            for (int x = -2; x <= 1; x++) {
                for (int z = -2; z <= 1; z++) {
                    level.getChunk((middle.getX() >> 4) + x, (middle.getZ() >> 4) + z);
                }
            }
            if (XcutionGame.taken(level.getServer(), stage)) {
                continue;
            }
            stage.load(level);
            BlockPos broken = middle.offset(10, 0, 0);
            BlockState was = level.getBlockState(broken);
            level.setBlock(broken, Blocks.AIR.defaultBlockState(), 2);
            stage.load(level);
            helper.assertTrue(was.isSolid() && level.getBlockState(broken) == was && (stage.person() == null || GameStage.of(stage.person()) == stage), stage + " is not made whole");
            for (int x = -GameStage.HALF - 1; x <= GameStage.HALF + 1; x++) {
                for (int z = -GameStage.HALF - 1; z <= GameStage.HALF + 1; z++) {
                    BlockPos floor = middle.offset(x, 0, z);
                    boolean wall = Math.max(Math.abs(x), Math.abs(z)) > GameStage.HALF;
                    helper.assertTrue(level.getBlockState(floor.above(stage.top() + 1)).is(Blocks.BARRIER) && level.getBlockState(floor.below(2)).is(Blocks.BARRIER)
                            && !(level.getBlockState(floor.below()).getBlock() instanceof FallingBlock) && !(level.getBlockState(floor).getBlock() instanceof FallingBlock) && (wall ? level.getBlockState(floor.above(5)).is(Blocks.BARRIER)
                            : level.getBlockState(floor).isSolid() || level.getBlockState(floor.below()).isSolid()), stage + " is open at " + x + ", " + z);
                }
            }
            for (boolean player : new boolean[] {true, false}) {
                Vec3 mark = stage.mark(player);
                helper.assertTrue(level.noCollision(new AABB(mark, mark).inflate(1.0, 0.0, 1.0).expandTowards(0.0, 4.0, 0.0))
                        && level.getBlockState(BlockPos.containing(mark).below()).isFaceSturdy(level, BlockPos.containing(mark).below(), Direction.UP),
                        stage + " has no room at " + mark);
            }
        }
        XcutionRecord record = XcutionRecord.NONE.withBeaten(Person.MOE, true).withBeaten(Person.GINJO, true).withBeaten(Person.GINJO, false);
        helper.assertTrue(record.victories() == 1 && record.hasBeaten(Person.MOE) && XcutionRecord.CODEC.parse(NbtOps.INSTANCE,
                XcutionRecord.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow()).getOrThrow().equals(record), "the record is not kept");
        helper.succeed();
    }

    /** A Fullbringer asks, is taken onto the stage, wins, has something of it once, and stands where it stood before. A loss brings nothing. */
    @GameTest(template = "field", timeoutTicks = 900)
    public static void aGameFromAskingToTheWayHome(GameTestHelper helper) {
        ServerLevel level = digital(helper);
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(4.5, 2.0, 4.5)), late = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(6.5, 2.0, 4.5));
        for (ServerPlayer each : List.of(soul, late)) {
            SoulData data = XcutionTests.fullbringer(1);
            data.setMaxReiryoku(100.0F);
            each.setData(SoulAttachments.SOUL, data);
        }
        Vec3[] stood = {null};
        MissionTests.setOut(soul, Mission.GAME);
        GameTestSequence steps = helper.startSequence().thenExecuteAfter(5, () -> stood[0] = soul.position());
        for (Bout.End end : List.of(Bout.End.LOST, Bout.End.WON, Bout.End.WON)) {
            steps = steps.thenExecute(() -> {
                long now = level.getGameTime();
                soul.setHealth(3.0F);
                Bout.Start start = XcutionGame.play(soul, Person.JACKIE, now);
                helper.assertTrue(soul.getHealth() == soul.getMaxHealth(), "it begins half dead");
                helper.assertTrue(start == Bout.Start.STARTED && soul.level() == level && soul.position().closerThan(GameStage.JACKIE.mark(true), 1.0),
                        "asked, it is " + start + " at " + soul.position());
                helper.assertTrue(XcutionGame.play(late, Person.JACKIE, now) == Bout.Start.TAKEN && late.level() != level, "two play on one stage");
            }).thenWaitUntil(() -> {
                List<XcutionMember> foes = level.getEntitiesOfClass(XcutionMember.class, GameStage.JACKIE.room());
                helper.assertTrue(foes.size() == 1 && foes.getFirst().foe() == soul && foes.getFirst().person() == Person.JACKIE && Bout.sparesTheGround(soul)
                        && Bout.of(soul).running(), "against it stand " + foes);
            }).thenExecute(() -> {
                SoulData data = data(soul);
                float before = data.maxReiryoku();
                int mastery = data.fullbring().mastery();
                boolean first = end == Bout.End.WON && !soul.getData(SoulAttachments.XCUTION).hasBeaten(Person.JACKIE);
                soul.drop(new ItemStack(Items.DIAMOND), false);
                if (end == Bout.End.LOST) {
                    // Of hunger, which is no blow of hers: nobody dies there.
                    soul.hurt(level.damageSources().starve(), 1000.0F);
                    helper.assertTrue(soul.isAlive() && Bout.of(soul) == null, "it starved, or plays on");
                }
                MissionTests.assertCounts(helper, soul, end == Bout.End.WON, () -> Bout.end(soul, end));
                double grown = data.maxReiryoku() / before;
                int learned = data.fullbring().mastery() - mastery;
                helper.assertTrue(Math.abs(grown - (first ? 1.0 + BleachConfig.get(BleachConfig.XCUTION_VICTORY_SHARE) : 1.0)) < 1.0E-3
                        && learned == (first ? BleachConfig.get(BleachConfig.XCUTION_VICTORY_MASTERY) : 0), end + " had it grow by " + grown + " and learn " + learned);
                helper.assertTrue(DangaiTests.earned(soul, "xcution_game") == soul.getData(SoulAttachments.XCUTION).hasBeaten(Person.JACKIE)
                        && (end != Bout.End.WON || soul.getData(SoulAttachments.XCUTION).victories() == 1), "the honour after " + end);
            }).thenExecuteAfter(20, () -> helper.assertTrue(soul.level() == level, "it is gone before it can read how it went"))
                    .thenWaitUntil(() -> helper.assertTrue(soul.level() == helper.getLevel() && soul.position().closerThan(stood[0], 1.5),
                            "it is not home, but at " + soul.position() + " in " + soul.level().dimension().location()))
                    .thenExecute(() -> helper.assertTrue(Math.abs(soul.getHealth() - 3.0F) < 1.1F, "it came with 3 health and goes home with " + soul.getHealth()))
                    .thenExecuteAfter(3, () -> helper.assertTrue(soul.getInventory().contains(new ItemStack(Items.DIAMOND)), "what it dropped is left there"))
                    .thenExecute(() -> soul.getInventory().clearContent())
                    .thenExecute(() -> helper.assertTrue(level.getEntitiesOfClass(XcutionMember.class, GameStage.JACKIE.room(), foe -> foe.foe() != null).isEmpty(),
                            "Jackie fights on"));
        }
        steps.thenSucceed();
    }

    private static SoulData data(ServerPlayer soul) {
        return soul.getData(SoulAttachments.SOUL);
    }

    /** Who may not play: one that sees no spirits, and one that nothing can hurt. And nobody breaks or places a block there. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void theWorldHasItsRules(GameTestHelper helper) {
        ServerLevel level = digital(helper);
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(4.5, 2.0, 4.5));
        soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 10.0F));
        long now = level.getGameTime();
        helper.assertTrue(XcutionGame.play(soul, Person.GIRIKO, now) == Bout.Start.UNFIT
                && soul.level() == helper.getLevel(), "one who sees no spirits is let in");
        soul.setData(SoulAttachments.SOUL, XcutionTests.fullbringer(1));
        soul.setGameMode(GameType.CREATIVE);
        helper.assertTrue(XcutionGame.play(soul, Person.GIRIKO, now) == Bout.Start.WATCHING, "one plays whom nothing can hurt");
        BlockPos at = GameStage.GIRIKO.middle();
        for (boolean builds : new boolean[] {true, false}) {
            soul.setGameMode(builds ? GameType.CREATIVE : GameType.SURVIVAL);
            boolean there = NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, at, Blocks.STONE.defaultBlockState(), soul)).isCanceled();
            boolean here = NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(helper.getLevel(), soul.blockPosition().below(), Blocks.STONE.defaultBlockState(), soul)).isCanceled();
            helper.assertTrue(there != builds && !here, "breaking a block, " + (builds ? "building" : "playing") + ": there " + there + ", here " + here);
        }
        Adjuchas beast = ModEntities.ADJUCHAS.get().create(level);
        helper.assertTrue(!EventHooks.canEntityGrief(level, beast) && EventHooks.canEntityGrief(helper.getLevel(), ModEntities.ADJUCHAS.get().create(helper.getLevel())),
                "a Hollow's Cero breaks a stage, or nothing anywhere");
        helper.succeed();
    }

    /** Every art of theirs, told for its time and no shorter, strikes who stands on its ground, and nobody off it. */
    @GameTest(template = "field", timeoutTicks = 1500)
    public static void everyArtOfTheirsStrikesWhereItWasDrawn(GameTestHelper helper) {
        for (GameStage stage : GameStage.values()) {
            helper.assertTrue(stage.person() == null || XcutionArt.of(stage.person()).size() >= 2, stage + " has " + XcutionArt.of(stage.person()));
        }
        RoyalBoutTests.strikeWhereDrawn(helper, List.of(XcutionArt.values()), (art, at) -> XcutionTests.member(helper, art.person(), at), XcutionMember::begin);
    }

    /** Jackie strikes the harder the more mud is on her boots. Water washes it off, and for a while she is weak. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void waterCleansDirtyBoots(GameTestHelper helper) {
        Player soul = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 7.5));
        XcutionMember jackie = against(helper, Person.JACKIE, new Vec3(4.5, 2.0, 7.5), soul);
        DirtyBoots boots = (DirtyBoots) jackie.style();
        double[] blow = {jackie.getAttributeValue(Attributes.ATTACK_DAMAGE)};
        BlockPos water = helper.absolutePos(new BlockPos(4, 2, 7));
        helper.assertTrue(boots.dirt() == 1 && !boots.open(), "she begins with " + boots.dirt());
        jackie.begin(XcutionArt.STOMP);
        helper.startSequence().thenExecuteAfter(XcutionArt.STOMP.tell() + 3, () -> {
            helper.assertTrue(boots.dirt() == 2 && jackie.getAttributeValue(Attributes.ATTACK_DAMAGE) > blow[0] * 1.1, "a stomp leaves " + boots.dirt());
            helper.assertTrue(jackie.barName().getString().contains("●●○○○"), "her bar says " + jackie.barName().getString());
            helper.getLevel().setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
            jackie.setPos(Vec3.atBottomCenterOf(water));
        }).thenWaitUntil(() -> helper.assertTrue(boots.open(), "water does not wash them")).thenExecute(() -> {
            helper.assertTrue(boots.dirt() == 0 && jackie.getAttributeValue(Attributes.ATTACK_DAMAGE) < blow[0], "washed they have " + boots.dirt());
            helper.getLevel().setBlockAndUpdate(water, Blocks.AIR.defaultBlockState());
            jackie.invulnerableTime = 0;
            float before = jackie.getHealth();
            jackie.hurt(helper.getLevel().damageSources().playerAttack(soul), 10.0F);
            helper.assertTrue(Math.abs(before - jackie.getHealth() - 15.0F) < 0.1F, "weak, she loses " + (before - jackie.getHealth()) + " to a blow of 10");
            jackie.discard();
        }).thenSucceed();
    }

    /** Giriko's three pacts: who breaks one burns, and who keeps one has the flames turn on him. */
    @GameTest(template = "field", timeoutTicks = 900)
    public static void whoKeepsTimesPactIsSpared(GameTestHelper helper) {
        GameTestSequence steps = helper.startSequence();
        int ticks = TimePact.NOTICE + TimePact.HOLDS + 4;
        for (TimePact.Rule rule : TimePact.Rule.values()) {
            for (boolean keeps : new boolean[] {true, false}) {
                XcutionMember[] giriko = {null};
                Player[] soul = {null};
                steps = steps.thenExecute(() -> {
                    soul[0] = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 7.5));
                    giriko[0] = against(helper, Person.GIRIKO, new Vec3(4.5, 2.0, 7.5), soul[0]);
                    giriko[0].begin(rule);
                }).thenExecuteAfter(TimePact.NOTICE - 6, () -> {
                    // Before it holds, none of this counts.
                    helper.assertTrue(giriko[0].telling(), "he makes no pact");
                    soul[0].setPos(soul[0].position().add(0.0, 0.0, 1.5));
                    strike(helper, giriko[0], soul[0]);
                    giriko[0].setHealth(giriko[0].getMaxHealth());
                });
                boolean moves = (rule == TimePact.Rule.REST) == keeps;
                for (int i = 0; i < 9; i++) {
                    int step = i;
                    steps = steps.thenExecuteAfter(8, () -> {
                        if (moves) {
                            soul[0].setPos(soul[0].position().add(0.0, 0.0, step % 2 == 0 ? 1.0 : -0.9));
                        }
                        if (rule == TimePact.Rule.STRIKE && !keeps && step == 3) {
                            strike(helper, giriko[0], soul[0]);
                            giriko[0].setHealth(giriko[0].getMaxHealth());
                        }
                    });
                }
                steps = steps.thenExecuteAfter(ticks - TimePact.NOTICE - 60, () -> {
                    boolean burned = soul[0].getHealth() < soul[0].getMaxHealth(), his = giriko[0].getHealth() < giriko[0].getMaxHealth();
                    helper.assertTrue(burned != keeps && his == keeps, rule + (keeps ? " kept" : " broken") + ": the soul burned " + burned + ", and he " + his);
                    giriko[0].discard();
                });
            }
        }
        steps.thenSucceed();
    }

    private static void strike(GameTestHelper helper, XcutionMember giriko, Player soul) {
        giriko.invulnerableTime = 0;
        helper.assertTrue(giriko.hurt(helper.getLevel().damageSources().playerAttack(soul), 1.0F), "a blow does nothing to him");
    }

    /** At half his health he is in the body he bought with time: larger, and stronger. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void girikoPutsOnHisOtherBody(GameTestHelper helper) {
        Player soul = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 7.5));
        XcutionMember giriko = against(helper, Person.GIRIKO, new Vec3(4.5, 2.0, 7.5), soul);
        double blow = giriko.getAttributeValue(Attributes.ATTACK_DAMAGE), size = giriko.getScale();
        helper.startSequence().thenExecuteAfter(3, () -> {
            helper.assertFalse(((TimeTellsNoLies) giriko.style()).grown(), "he has it on from the first");
            giriko.setHealth(giriko.getMaxHealth() * 0.45F);
        }).thenExecuteAfter(3, () -> {
            helper.assertTrue(giriko.getAttributeValue(Attributes.ATTACK_DAMAGE) > blow * 1.1 && giriko.getScale() > size * 1.4, "he is no other: " + giriko.getScale());
            giriko.standDown();
            helper.assertTrue(giriko.style() == null && !FullbringLogic.isComplete(XcutionTests.fullbringer(1)), "he keeps his Fullbring drawn");
            giriko.discard();
        }).thenSucceed();
    }

    /** Riruka in her box: nothing reaches her, a wrong one bites, the right one has her out and open; left alone she rests. And the fifth win counts. */
    @GameTest(template = "field", timeoutTicks = 900)
    public static void rirukaHidesInHerBoxes(GameTestHelper helper) {
        ServerLevel level = digital(helper);
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(4.5, 2.0, 4.5));
        soul.setData(SoulAttachments.SOUL, XcutionTests.fullbringer(1));
        soul.setData(SoulAttachments.XCUTION, XcutionRecord.NONE.withBeaten(Person.JACKIE, true).withBeaten(Person.GIRIKO, true).withBeaten(Person.YUKIO, true)
                .withBeaten(Person.MOE, true));
        XcutionMember[] riruka = {null};
        BlockPos middle = GameStage.RIRUKA.middle();
        helper.startSequence().thenExecuteAfter(5, () -> helper.assertTrue(XcutionGame.play(soul, Person.RIRUKA, level.getGameTime()) == Bout.Start.STARTED, "no game"))
                .thenWaitUntil(() -> {
                    List<XcutionMember> foes = level.getEntitiesOfClass(XcutionMember.class, GameStage.RIRUKA.room(), foe -> foe.foe() == soul);
                    helper.assertTrue(foes.size() == 1 && Bout.of(soul).running() && foes.getFirst().fights(soul), "against it stand " + foes);
                    riruka[0] = foes.getFirst();
                }).thenExecute(() -> {
                    riruka[0].setNoAi(true);
                    riruka[0].setHealth(riruka[0].getMaxHealth() * 0.6F);
                }).thenExecuteAfter(3, () -> {
                    Dollhouse house = (Dollhouse) riruka[0].style();
                    int in = house.box(), wrong = (in + 1) % GameStage.BOXES;
                    helper.assertTrue(in >= 0 && riruka[0].isInvisible() && GameStage.boxAt(riruka[0].blockPosition().subtract(middle)) == in, "she is in no box, but " + in);
                    helper.assertFalse(riruka[0].hurt(level.damageSources().playerAttack(soul), 5.0F), "a blow reaches her in it");
                    float before = soul.getHealth();
                    soul.invulnerableTime = 0;
                    XcutionGame.strikes(soul, middle.offset(GameStage.box(wrong)).above(2));
                    helper.assertTrue(soul.getHealth() < before && house.box() == in, "a wrong box does nothing");
                    XcutionGame.strikes(soul, middle.offset(GameStage.box(in)).above(3));
                    helper.assertTrue(house.box() < 0 && house.open() && !riruka[0].isInvisible() && level.noCollision(riruka[0]), "she is not out of the right one");
                    house.hide(level, 3);
                    soul.setHealth(soul.getMaxHealth());
                    riruka[0].setHealth(riruka[0].getMaxHealth() * 0.5F);
                }).thenWaitUntil(() -> helper.assertTrue(((Dollhouse) riruka[0].style()).box() < 0, "she stays in there")).thenExecute(() -> {
                    helper.assertTrue(riruka[0].getHealth() > riruka[0].getMaxHealth() * 0.55F, "no better for it: " + riruka[0].getHealth());
                    soul.addEffect(new MobEffectInstance(ModEffects.DOLL, 400));
                    helper.assertTrue(soul.getScale() < 0.5F, "a doll of size " + soul.getScale());
                    helper.assertFalse(DangaiTests.earned(soul, "xcution_five"), "the honour of five for four");
                    Bout.end(soul, Bout.End.WON);
                    helper.assertTrue(soul.getScale() == 1.0F && soul.getData(SoulAttachments.XCUTION).hasBeatenTheFive() && DangaiTests.earned(soul, "xcution_five"),
                            "five are beaten, and it is of size " + soul.getScale());
                }).thenWaitUntil(() -> helper.assertTrue(soul.level() == helper.getLevel(), "it is not home")).thenSucceed();
    }

    /** Behind his invaders next to nothing reaches Yukio. One that comes to its foe bursts on it; shot down, they leave him open. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void invadersMustDieFirst(GameTestHelper helper) {
        Player soul = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 7.5));
        XcutionMember yukio = against(helper, Person.YUKIO, new Vec3(3.5, 2.0, 7.5), soul);
        yukio.setNoAi(true);
        InvadersMustDie game = (InvadersMustDie) yukio.style();
        int all = InvadersMustDie.COLUMNS * InvadersMustDie.ROWS;
        game.send(helper.getLevel(), soul);
        float[] health = {0.0F};
        helper.startSequence().thenExecuteAfter(3, () -> {
            List<Invader> wave = wave(helper, yukio);
            helper.assertTrue(wave.size() == all && yukio.barName().getString().contains("" + all), "a wave of " + wave.size() + ", and " + yukio.barName().getString());
            helper.assertTrue(Math.abs(loses(helper, yukio, soul) - 2.0F) < 0.1F, "the shield does not hold");
            health[0] = soul.getHealth();
            wave.getFirst().setPos(soul.position());
        }).thenExecuteAfter(3, () -> {
            helper.assertTrue(soul.getHealth() < health[0] && game.left() == all - 1, "one does nothing to a soul it touches; left are " + game.left());
            wave(helper, yukio).forEach(invader -> invader.hurt(helper.getLevel().damageSources().playerAttack(soul), 1.0F));
        }).thenExecuteAfter(3, () -> {
            helper.assertTrue(game.left() == 0 && game.open() && Math.abs(loses(helper, yukio, soul) - 15.0F) < 0.1F, "with none left he is not open");
            game.send(helper.getLevel(), soul);
            yukio.standDown();
            helper.assertTrue(wave(helper, yukio).isEmpty(), "they go on without a game");
            yukio.discard();
        }).thenSucceed();
    }

    private static List<Invader> wave(GameTestHelper helper, XcutionMember yukio) {
        return helper.getLevel().getEntitiesOfClass(Invader.class, yukio.getBoundingBox().inflate(16.0), Invader::isAlive);
    }

    /** What a blow of 10 from this soul takes from one of them. */
    private static float loses(GameTestHelper helper, XcutionMember member, Player soul) {
        member.setHealth(member.getMaxHealth());
        member.invulnerableTime = 0;
        member.hurt(helper.getLevel().damageSources().playerAttack(soul), 10.0F);
        return member.getMaxHealth() - member.getHealth();
    }

    /** Moe's punch is worth what the reels show; on heads some blows miss him, and on tails he is open. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void moeIsAsLuckyAsHisReels(GameTestHelper helper) {
        Player soul = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 7.5));
        XcutionMember moe = against(helper, Person.MOE, new Vec3(4.5, 2.0, 7.5), soul);
        JackpotKnuckle luck = (JackpotKnuckle) moe.style();
        int[][] reels = {{1, 2, 3}, {1, 2, 1}, {2, 2, 2}, {0, 0, 0}};
        for (int i = 0; i < reels.length; i++) {
            luck.stop(reels[i][0], reels[i][1], reels[i][2]);
            helper.assertTrue(luck.worth() == JackpotKnuckle.WORTH[i] && XcutionArt.JACKPOT.harm(moe) == luck.worth(), i + " are worth " + luck.worth());
        }
        luck.land(helper.getLevel(), true);
        int missed = 0;
        for (int i = 0; i < 300; i++) {
            missed += loses(helper, moe, soul) == 0.0F ? 1 : 0;
        }
        helper.assertTrue(luck.lucky() && missed > 60 && missed < 160, "in luck, " + missed + " of 300 miss him");
        moe.standDown();
        moe.takeUp(soul);
        moe.fight();
        ((JackpotKnuckle) moe.style()).land(helper.getLevel(), false);
        helper.assertTrue(moe.style().open() && Math.abs(loses(helper, moe, soul) - 15.0F) < 0.1F, "on tails he is not open");
        moe.discard();
        helper.succeed();
    }

    /** The two who lead them play last: once the other five are beaten, and with a Fullbringer once its Fullbring is complete. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void whoLeadsThemPlaysLast(GameTestHelper helper) {
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(4.5, 2.0, 4.5));
        soul.setData(SoulAttachments.SOUL, XcutionTests.fullbringer(1));
        XcutionRecord five = XcutionRecord.NONE.withBeaten(Person.JACKIE, true).withBeaten(Person.GIRIKO, true).withBeaten(Person.YUKIO, true)
                .withBeaten(Person.MOE, true);
        soul.setData(SoulAttachments.XCUTION, five.withBeaten(Person.TSUKISHIMA, true));
        helper.assertTrue("five".equals(XcutionGame.lacks(soul, Person.TSUKISHIMA)) && XcutionGame.lacks(soul, Person.RIRUKA) == null
                && soul.getData(SoulAttachments.XCUTION).ofTheFive() == 4, "with four he says " + XcutionGame.lacks(soul, Person.TSUKISHIMA));
        soul.setData(SoulAttachments.XCUTION, five.withBeaten(Person.RIRUKA, true));
        helper.assertTrue("complete".equals(XcutionGame.lacks(soul, Person.TSUKISHIMA)), "with five he says " + XcutionGame.lacks(soul, Person.TSUKISHIMA));
        helper.assertTrue("tsukishima".equals(XcutionGame.lacks(soul, Person.GINJO)), "Ginjō says " + XcutionGame.lacks(soul, Person.GINJO));
        soul.setData(SoulAttachments.SOUL, XcutionTests.fullbringer(FullbringLogic.COMPLETE));
        helper.assertTrue(XcutionGame.lacks(soul, Person.TSUKISHIMA) == null, "complete, he says " + XcutionGame.lacks(soul, Person.TSUKISHIMA));
        soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F));
        helper.assertTrue(XcutionGame.lacks(soul, Person.TSUKISHIMA) == null, "to a Shinigami he says " + XcutionGame.lacks(soul, Person.TSUKISHIMA));
        helper.succeed();
    }

    /** The fourth blow of a kind in a row Tsukishima knows, and only another kind surprises him. Whom his bookmark cuts does him no harm, until it knows better. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void anOldFriendNobodyEverMet(GameTestHelper helper) {
        Player soul = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 7.5));
        XcutionMember tsukishima = against(helper, Person.TSUKISHIMA, new Vec3(4.5, 2.0, 7.5), soul);
        BookOfTheEnd book = (BookOfTheEnd) tsukishima.style();
        for (int i = 0; i < BookOfTheEnd.KNOWS_AFTER; i++) {
            helper.assertTrue(!book.knows() && Math.abs(loses(helper, tsukishima, soul) - 10.0F) < 0.1F, "he knows blow " + i);
        }
        helper.assertTrue(book.knows() && Math.abs(loses(helper, tsukishima, soul) - 4.0F) < 0.1F && !tsukishima.barName().equals(tsukishima.getDisplayName()),
                "he does not know the next");
        soul.setSprinting(true);
        helper.assertTrue(Math.abs(loses(helper, tsukishima, soul) - 10.0F) < 0.1F && !book.knows(), "he knows one of another kind");
        soul.setSprinting(false);
        tsukishima.begin(XcutionArt.BOOKMARK);
        helper.startSequence().thenExecuteAfter(XcutionArt.BOOKMARK.tell() + 4, () -> {
            helper.assertTrue(soul.hasEffect(ModEffects.OLD_FRIEND) && book.friend(), "it does not know him");
            for (int i = 0; i < BookOfTheEnd.DOUBTS; i++) {
                tsukishima.hurt(helper.getLevel().damageSources().thorns(soul), 1.0F);
                helper.assertTrue(book.friend() && loses(helper, tsukishima, soul) == 0.0F, "it harms its friend with blow " + i);
            }
            helper.assertTrue(!book.friend() && !soul.hasEffect(ModEffects.OLD_FRIEND) && Math.abs(loses(helper, tsukishima, soul) - 15.0F) < 0.1F, "it knows no better");
            tsukishima.begin(XcutionArt.CUT_LONG_AGO);
        }).thenWaitUntil(() -> helper.assertTrue(book.cuts().size() == 4, "in the ground lie " + book.cuts())).thenExecuteAfter(20, () -> {
            tsukishima.setNoAi(true);
            soul.setHealth(soul.getMaxHealth());
            soul.invulnerableTime = 0;
            soul.setPos(book.cuts().getFirst());
        }).thenExecuteAfter(2, () -> {
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth() && book.cuts().size() == 3, "a cut does nothing; left are " + book.cuts());
            tsukishima.standDown();
            helper.assertTrue(book.cuts().isEmpty(), "they outlast the game");
            tsukishima.discard();
        }).thenSucceed();
    }

    /**
     * Ginjō takes a Complete Fullbring and wears it. Struck, he loses it; if a soul is too slow he has it again, else it has
     * it back, and as it wins, stronger for good. One that loses has it as it was.
     */
    @GameTest(template = "field", timeoutTicks = 1200)
    public static void whatGinjoTakesIsWonBack(GameTestHelper helper) {
        ServerLevel level = digital(helper);
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(4.5, 2.0, 4.5));
        soul.setData(SoulAttachments.SOUL, XcutionTests.fullbringer(FullbringLogic.COMPLETE));
        XcutionMember[] ginjo = {null};
        Vec3[] lay = {null};
        // The game holds its stage for 15 seconds, after which a player's being there does; not a test server's player, though.
        ChunkPos stage = new ChunkPos(GameStage.GINJO.middle());
        level.getChunkSource().addRegionTicket(TicketType.FORCED, stage, 4, stage);
        GameTestSequence steps = helper.startSequence().thenExecuteAfter(5, () -> { });
        for (boolean wins : new boolean[] {false, true}) {
            steps = steps.thenExecute(() -> helper.assertTrue(XcutionGame.play(soul, Person.GINJO, level.getGameTime()) == Bout.Start.STARTED, "no game"))
                    .thenWaitUntil(() -> {
                        List<XcutionMember> foes = level.getEntitiesOfClass(XcutionMember.class, GameStage.GINJO.room(), foe -> foe.foe() == soul && foe.fights(soul));
                        helper.assertTrue(foes.size() == 1 && foes.getFirst().clad(), "against it stand " + foes);
                        ginjo[0] = foes.getFirst();
                        ginjo[0].setNoAi(true);
                    }).thenExecute(() -> {
                        SoulData data = SoulLogic.get(soul);
                        CrossOfScaffold cross = (CrossOfScaffold) ginjo[0].style();
                        helper.assertTrue(cross.wears() && !FullbringLogic.canRelease(data) && !ginjo[0].getMainHandItem().isEmpty(), "he has not taken it");
                        helper.assertTrue(Math.abs(loses(helper, ginjo[0], soul) - 7.5F) < 0.1F, "it does not shield him");
                        ginjo[0].setHealth(ginjo[0].getMaxHealth() * 0.68F);
                    }).thenExecuteAfter(3, () -> {
                        CrossOfScaffold cross = (CrossOfScaffold) ginjo[0].style();
                        lay[0] = cross.light();
                        helper.assertTrue(lay[0] != null && !cross.wears() && !ginjo[0].clad() && cross.open() && !FullbringLogic.canRelease(SoulLogic.get(soul)),
                                "he does not lose it");
                        helper.assertTrue(lay[0].distanceTo(soul.position()) > 5.0 && GameStage.GINJO.room().contains(lay[0].add(0.0, 0.1, 0.0)), "it lies at " + lay[0]);
                    });
            if (wins) {
                // Struck past the next mark while it lies there, he still has it again for a while.
                steps = steps.thenExecute(() -> ginjo[0].setHealth(ginjo[0].getMaxHealth() * 0.52F)).thenExecuteAfter(CrossOfScaffold.LIES_TICKS + 2, () -> {
                    CrossOfScaffold cross = (CrossOfScaffold) ginjo[0].style();
                    helper.assertTrue(cross.wears() && cross.light() == null && !cross.inBankai(), "he does not have it again; it lies at " + cross.light());
                    ginjo[0].setHealth(ginjo[0].getMaxHealth() * 0.36F);
                }).thenExecuteAfter(3, () -> {
                    CrossOfScaffold cross = (CrossOfScaffold) ginjo[0].style();
                    helper.assertTrue(cross.light() != null && cross.inBankai(), "with a third of his health he has " + ginjo[0].getHealth());
                    soul.setHealth(5.0F);
                    soul.setPos(cross.light());
                }).thenExecuteAfter(3, () -> {
                    SoulData data = SoulLogic.get(soul);
                    helper.assertTrue(((CrossOfScaffold) ginjo[0].style()).light() == null && FullbringLogic.canRelease(data) && soul.getHealth() > 10.0F
                            && !FullbringLogic.isRegained(data), "it does not have it back");
                });
            }
            steps = steps.thenExecute(() -> {
                SoulData data = SoulLogic.get(soul);
                double gives = FullbringLogic.giftFactor(data);
                float drains = FullbringLogic.releaseDrainPerTick(data);
                Bout.end(soul, wins ? Bout.End.WON : Bout.End.LOST);
                helper.assertTrue(FullbringLogic.canRelease(data) && FullbringLogic.isRegained(data) == wins && FullbringLogic.giftFactor(data) > gives == wins
                        && FullbringLogic.releaseDrainPerTick(data) < drains == wins && DangaiTests.earned(soul, "xcution_ginjo") == wins, "after it, won: " + wins + ", it has "
                        + data.fullbring());
            }).thenWaitUntil(() -> helper.assertTrue(soul.level() == helper.getLevel(), "it is not home"));
        }
        steps.thenExecute(() -> {
            FullbringProgress had = SoulLogic.get(soul).fullbring();
            helper.assertTrue(FullbringProgress.CODEC.parse(NbtOps.INSTANCE, FullbringProgress.CODEC.encodeStart(NbtOps.INSTANCE, had).getOrThrow()).getOrThrow().equals(had)
                    && had.withMastery(3).regained(), "it is not kept");
            level.getChunkSource().removeRegionTicket(TicketType.FORCED, stage, 4, stage);
        }).thenSucceed();
    }
}
