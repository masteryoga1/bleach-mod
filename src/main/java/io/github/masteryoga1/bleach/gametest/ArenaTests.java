package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.Adjuchas;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArenaPage;
import io.github.masteryoga1.bleach.soul.ArenaRecord;
import io.github.masteryoga1.bleach.soul.ArenaScores;
import io.github.masteryoga1.bleach.soul.ArenaWaves;
import io.github.masteryoga1.bleach.soul.ArenaWaves.Foe;
import io.github.masteryoga1.bleach.soul.DevourEvents;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.Missions;
import io.github.masteryoga1.bleach.soul.ReiatsuEvents;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.WaveArena;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import io.github.masteryoga1.bleach.trophy.Trophy;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Hollow arena ({@link WaveArena}): what comes in it, who harms whom, that it costs nothing, and what it gives. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ArenaTests {
    private ArenaTests() {
    }

    /** The other tests here may have all the stages for a while. */
    private static void free(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(BleachWorlds.DIGITAL_SPACE);
        helper.assertTrue(GameStage.ARENAS.stream().anyMatch(stage -> !XcutionGame.taken(level.getServer(), stage)), "no arena is free");
    }

    private static ServerPlayer soul(GameTestHelper helper, double x, SoulState state, float reiryoku) {
        ServerPlayer soul = FriendsTests.soul(helper, x, 4.5);
        SoulData data = ShinigamiTests.soul(state, reiryoku);
        soul.setData(SoulAttachments.SOUL, data);
        data.setReiryoku(data.maxReiryoku());
        return soul;
    }

    private static boolean start(ServerPlayer soul, int wave) {
        return ArenaPage.start(soul, wave) == null;
    }

    private static boolean join(ServerPlayer soul, ServerPlayer friend) {
        return ArenaPage.join(soul, friend) == null;
    }

    private static void strike(ServerPlayer by, LivingEntity of) {
        of.invulnerableTime = 0;
        of.hurt(by.damageSources().playerAttack(by), 1_000_000.0F);
    }

    /** Beats all that has come of the wave this one stands in. */
    private static void beat(ServerPlayer by) {
        by.heal(1000.0F);
        List.copyOf(WaveArena.of(by).foes()).forEach(foe -> strike(by, foe));
    }

    private static GameTestSequence beaten(GameTestSequence sequence, GameTestHelper helper, ServerPlayer by, int wave) {
        return sequence.thenWaitUntil(() -> {
            WaveArena game = WaveArena.of(by);
            helper.assertTrue(game != null, "the game is over");
            beat(by);
            helper.assertTrue(!game.fights() && game.wave() == wave + 1, "wave " + game.wave() + " goes on with " + game.left());
        });
    }

    /** Each wave is harder than the one before, a great one comes in every fifth, and more come for more souls. */
    @GameTest(template = "field")
    public static void theWavesGrow(GameTestHelper helper) {
        RandomSource random = RandomSource.create(5L);
        double before = 0.0;
        for (int wave = 1; wave <= 60; wave++) {
            List<Foe> foes = ArenaWaves.wave(wave, 1, random), three = ArenaWaves.wave(wave, 3, random);
            long great = foes.stream().filter(Foe::great).count();
            helper.assertTrue(great > 0 == ArenaWaves.isGreat(wave) && foes.size() == great + ArenaWaves.many(wave, 1) && foes.size() <= 21, "wave " + wave + " has " + foes);
            helper.assertTrue(three.size() > foes.size() && three.size() < 3 * foes.size() + 1 && foes.stream().allMatch(foe -> foe.body() > 0.0F && foe.harm() > 0.0F && foe.reiatsu() > 0.0F
                    && !foe.kind().equals(HollowKind.GILLIAN) && foe.size() >= 0.5F && foe.size() <= 1.5F), "for three " + three);
            Foe last = foes.getLast();
            double strength = last.size() * last.body();
            helper.assertTrue(strength >= before - 1.0E-6, "wave " + wave + " is weaker: " + strength + " after " + before);
            before = strength;
            helper.assertTrue(ArenaWaves.worth(wave, 90.0F) > 0.0 && ArenaWaves.worth(wave, 2000.0F) <= 2000.0 * 0.03 + 0.01 && ArenaWaves.worth(wave, 90.0F) <= 6.0, "wave " + wave + " is worth "
                    + ArenaWaves.worth(wave, 90.0F) + " and " + ArenaWaves.worth(wave, 2000.0F));
            helper.assertTrue(ArenaWaves.treasure(wave).isEmpty() != ArenaWaves.isGreat(wave), "what lies ready for wave " + wave);
        }
        helper.assertTrue(ArenaWaves.wave(20, 1, random).getFirst().kind() == HollowKind.VASTO_LORDE && ArenaWaves.wave(15, 1, random).getFirst().kind() == HollowKind.ADJUCHAS, "who comes");
        // A strong soul's blows still count in the last wave that has a trophy.
        helper.assertTrue(ArenaWaves.wave(30, 1, random).stream().allMatch(foe -> SoulLogic.reiatsuDamageMultiplier(2000.0F, foe.reiatsu()) > 0.75F), "the thirtieth wave shrugs off a strong soul");
        helper.assertTrue(ArenaWaves.atOnce(1) < ArenaWaves.atOnce(2) && ArenaWaves.atOnce(20) <= 14, "how many at once");
        helper.assertTrue(ArenaWaves.beginnings(0).equals(List.of(1)) && ArenaWaves.beginnings(9).equals(List.of(1)) && ArenaWaves.beginnings(10).equals(List.of(1, 11))
                && ArenaWaves.beginnings(25).equals(List.of(1, 11, 21)), "where one may begin");
        helper.succeed();
    }

    /** What is kept: each player's best, and the world's list, one line for the same players. */
    @GameTest(template = "field")
    public static void theBestAreKept(GameTestHelper helper) {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        ArenaScores scores = new ArenaScores();
        helper.assertTrue(scores.enter(List.of(a), List.of("A"), 0) == 0 && scores.enter(List.of(a), List.of("A"), 5) == 1 && scores.enter(List.of(a, b), List.of("A", "B"), 9) == 1
                && scores.enter(List.of(b), List.of("B"), 5) == 3 && scores.enter(List.of(a), List.of("A"), 4) == 0 && scores.enter(List.of(b, a), List.of("B", "A"), 9) == 0
                && scores.enter(List.of(a), List.of("A"), 12) == 1 && scores.best().size() == 3, "the list is " + scores.best());
        for (int each = 0; each < 20; each++) {
            scores.enter(List.of(UUID.randomUUID()), List.of("N"), 20 + each);
        }
        CompoundTag saved = scores.save(new CompoundTag(), helper.getLevel().registryAccess());
        saved.getList("scores", 10).add(new CompoundTag());
        List<ArenaScores.Score> read = ArenaScores.load(saved, helper.getLevel().registryAccess()).best();
        helper.assertTrue(read.equals(scores.best()) && read.size() == ArenaScores.KEPT && read.getFirst().wave() == 39 && scores.enter(List.of(b), List.of("B"), 6) == 0, "saved as " + read);
        ArenaRecord record = new ArenaRecord(3, 11, 2, List.of(5, 10));
        helper.assertTrue(record.best() == 11 && ArenaRecord.CODEC.parse(NbtOps.INSTANCE, ArenaRecord.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow()).getOrThrow().equals(record)
                && ArenaRecord.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow().equals(ArenaRecord.NONE), "the record is not kept");
        helper.succeed();
    }

    /** One plays alone: only what comes there harms it, each wave beaten brings the next, the last blow kills nobody, and it goes home as it came, but for what it won. */
    @GameTest(template = "field", timeoutTicks = 1800)
    public static void aGameCostsNothingAndPays(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 4.5, SoulState.SHINIGAMI, 300.0F), other = FriendsTests.soul(helper, 8.5, 4.5);
        one.getInventory().clearContent();
        one.getInventory().add(new ItemStack(Items.APPLE, 7));
        one.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 9000));
        float before = SoulLogic.get(one).maxReiryoku();
        int points = one.totalExperience;
        Vec3 from = one.position();
        GameTestSequence sequence = helper.startSequence().thenWaitUntil(() -> free(helper)).thenExecute(() -> {
            helper.assertTrue(!start(one, 11) && !start(one, 2) && !join(one, other) && !Duel.isGuest(one), "it begins where it may not");
            // Only now, as it heals while it waits for a stage.
            one.setHealth(7.0F);
            helper.assertTrue(start(one, 1) && WaveArena.of(one) != null && one.level().dimension() == BleachWorlds.DIGITAL_SPACE
                    && GameStage.ARENAS.contains(WaveArena.of(one).stage()) && XcutionGame.taken(one.server, WaveArena.of(one).stage()), "no game: " + WaveArena.refusal(one));
            helper.assertTrue(one.getHealth() == one.getMaxHealth() && !one.hasEffect(MobEffects.NIGHT_VISION) && "busy".equals(WaveArena.refusal(one)) && "busy".equals(Duel.refusal(one)), "it does not begin whole");
        }).thenWaitUntil(() -> helper.assertTrue(!WaveArena.of(one).foes().isEmpty(), "nobody comes")).thenExecute(() -> {
            Hollow foe = WaveArena.of(one).foes().getFirst();
            helper.assertTrue(foe.getAttributeValue(Attributes.FOLLOW_RANGE) > 2.0 * GameStage.RING, "from the far side it does not come");
            helper.assertTrue(foe.canAttack(one) && !foe.canAttack(other) && foe.arenaFoe() != null && foe.getScale() == 0.5F && SoulLogic.reiatsu(foe) < HollowLogic.reiatsuFor(foe.kind(), 1.0F), "who comes: " + foe);
            float health = foe.getHealth();
            foe.hurt(other.damageSources().playerAttack(other), 5.0F);
            one.hurt(other.damageSources().playerAttack(other), 5.0F);
            helper.assertTrue(foe.getHealth() == health && one.getHealth() == one.getMaxHealth(), "a stranger has a part in it");
            ReiatsuEvents.presence(foe, 1_000_000.0F, 60.0, 50.0F);
            one.hurt(foe.damageSources().mobAttack(foe), 5.0F);
            helper.assertTrue(one.getHealth() < one.getMaxHealth() && WaveArena.of(one).foes().stream().allMatch(LivingEntity::isAlive), "its foe does it no harm");
            SoulLogic.get(one).setReiryoku(0.0F);
            SoulLogic.get(one).setQuincy(SoulLogic.get(one).quincy().withPoison(80.0F));
        });
        beaten(sequence, helper, one, 1).thenExecute(() -> {
            helper.assertTrue(WaveArena.record(one).alone() == 1 && WaveArena.record(one).helped() == 0 && DangaiTests.earned(one, Milestones.ARENA)
                    && !DangaiTests.earned(one, Milestones.PURIFIED), "wave 1 is not noted");
            helper.assertTrue(SoulLogic.get(one).reiryoku() >= 0.399F * SoulLogic.get(one).maxReiryoku(), "what fell and the rest gave back " + SoulLogic.get(one).reiryoku());
            helper.assertTrue(SoulLogic.get(one).quincy().poison() <= 30.0F, "the rest eased no poison: " + SoulLogic.get(one).quincy().poison());
            helper.assertTrue(SoulLogic.get(one).hunt().slain() + SoulLogic.get(one).hunt().purified() == 0, "it grew by the kills themselves");
            one.getInventory().clearContent();
            one.giveExperiencePoints(500);
        });
        beaten(sequence, helper, one, 2).thenExecute(() -> helper.assertTrue(WaveArena.skipTo(one, 5), "no way on"));
        beaten(sequence, helper, one, 5).thenWaitUntil(() -> helper.assertTrue(!WaveArena.of(one).foes().isEmpty(), "nobody comes in the sixth")).thenExecute(() -> {
            Hollow foe = WaveArena.of(one).foes().getFirst();
            GameStage stage = WaveArena.of(one).stage();
            one.setHealth(1.0F);
            one.invulnerableTime = 0;
            one.hurt(foe.damageSources().mobAttack(foe), 1000.0F);
            helper.assertTrue(one.isAlive() && WaveArena.of(one).isDown(one) && !foe.canAttack(one), "the last blow");
            helper.assertTrue(stage.isPlayers(), "where?");
        }).thenWaitUntil(() -> helper.assertTrue(WaveArena.of(one) == null, "the game goes on with nobody")).thenWaitUntil(() -> helper.assertTrue(!Duel.isGuest(one), "it is not let go")).thenExecute(() -> {
            ArenaRecord record = WaveArena.record(one);
            SoulData data = SoulLogic.get(one);
            helper.assertTrue(one.level() == helper.getLevel() && one.position().closerThan(from, 2.0) && one.getHealth() < 9.0F && one.hasEffect(MobEffects.NIGHT_VISION)
                    && one.getInventory().countItem(Items.APPLE) == 7, "it is not as it was: " + one.getInventory().save(new ListTag()));
            double worth = ArenaWaves.worth(1, before) + ArenaWaves.worth(2, before) + ArenaWaves.worth(5, before);
            helper.assertTrue(Math.abs(data.maxReiryoku() - before - worth) < 0.5, "it grew by " + (data.maxReiryoku() - before) + ", not " + worth);
            helper.assertTrue(record.equals(new ArenaRecord(5, 0, 1, List.of(5))) && one.getInventory().countItem(Items.GOLDEN_APPLE) == 3 && one.getInventory().countItem(Items.EMERALD) == 1
                    && one.totalExperience > points && one.totalExperience < points + 200, "it has " + record + " and " + one.getInventory().save(new ListTag()) + ", " + one.totalExperience);
            helper.assertTrue(ArenaScores.get(one.server).best().stream().anyMatch(score -> score.wave() == 5 && score.souls().equals(List.of(one.getUUID()))), "it is on no list");
        }).thenSucceed();
    }

    /** One of two is down, looks on from above unharmed, and is up again when its friend has beaten the wave; a third comes in between; and each may go. */
    @GameTest(template = "field", timeoutTicks = 1800)
    public static void friendsBringEachOtherBack(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 4.5, SoulState.SHINIGAMI, 300.0F), two = soul(helper, 6.5, SoulState.HOLLOW, 200.0F), late = soul(helper, 8.5, SoulState.ARRANCAR, 700.0F);
        FriendsTests.team(helper, one, two, late);
        GameTestSequence sequence = helper.startSequence().thenWaitUntil(() -> free(helper)).thenExecute(() -> {
            helper.assertTrue(start(one, 1) && join(two, one) && WaveArena.of(two) == WaveArena.of(one) && !WaveArena.of(one).isDown(two), "they are not in one game");
        }).thenWaitUntil(() -> helper.assertTrue(!WaveArena.of(one).foes().isEmpty(), "nobody comes")).thenExecute(() -> {
            WaveArena game = WaveArena.of(one);
            Hollow foe = game.foes().getFirst();
            helper.assertTrue(foe.canAttack(one) && foe.canAttack(two), "a Hollow is not hunted there");
            two.hurt(one.damageSources().playerAttack(one), 5.0F);
            helper.assertTrue(two.getHealth() == two.getMaxHealth(), "friends harm each other");
            ArenaPage.Board page = ArenaPage.of(late);
            helper.assertTrue(page.mates().size() == 1 && page.mates().getFirst().wave() == 1 && page.not().isEmpty() && !page.own().playing() && page.own().treasure() == 5
                    && page.beginnings().equals(List.of(1)) && ArenaPage.of(one).own().playing() && ArenaPage.of(one).mates().isEmpty(), "its page says " + page);
            helper.assertTrue(join(late, one) && game.isDown(late), "who comes late does not look on");
            two.setHealth(1.0F);
            two.hurt(foe.damageSources().mobAttack(foe), 1000.0F);
        }).thenExecuteAfter(3, () -> {
            WaveArena game = WaveArena.of(one);
            helper.assertTrue(game != null && game.isDown(two) && game.stage().gallery().contains(two.position()) && game.stage().gallery().contains(late.position()), "it looks on from " + two.position());
            Hollow foe = game.foes().getFirst();
            two.hurt(foe.damageSources().mobAttack(foe), 5.0F);
            foe.setHealth(foe.getMaxHealth());
            foe.hurt(two.damageSources().playerAttack(two), 5.0F);
            helper.assertTrue(two.getHealth() == two.getMaxHealth() && foe.getHealth() == foe.getMaxHealth() && !foe.canAttack(two), "one who is down has a part in it");
        });
        beaten(sequence, helper, one, 1).thenExecuteAfter(2, () -> {
            WaveArena game = WaveArena.of(one);
            helper.assertTrue(!game.isDown(two) && !game.isDown(late) && game.stage().room().contains(two.position()) && game.stage().room().contains(late.position()), "they are not back");
            helper.assertTrue(WaveArena.record(one).helped() == 1 && WaveArena.record(two).helped() == 1 && WaveArena.record(late).best() == 0 && DangaiTests.earned(two, Milestones.ARENA_FRIENDS), "whose wave it was");
            helper.assertTrue(XcutionGame.leave(one) && !Duel.isGuest(one) && WaveArena.of(one) == null && WaveArena.of(two) == game && SoulLogic.get(one).maxReiryoku() > 300.0F, "the first may not go");
        }).thenWaitUntil(() -> helper.assertTrue(!WaveArena.of(two).foes().isEmpty(), "nobody comes")).thenExecute(() -> {
            // What a Hollow eats there fills it, and no more.
            Hollow foe = WaveArena.of(two).foes().getFirst();
            int souls = SoulLogic.get(two).hollow().souls();
            two.setHealth(2.0F);
            helper.assertTrue(DevourEvents.complete(two, foe, two.level().getGameTime()) && two.getHealth() > 2.0F && SoulLogic.get(two).hollow().souls() == souls, "what it ate");
            two.setGameMode(GameType.SPECTATOR);
        }).thenWaitUntil(() -> helper.assertTrue(WaveArena.of(two) == null && WaveArena.of(late) != null, "one who only watches plays on")).thenExecute(() -> {
            two.setGameMode(GameType.SURVIVAL);
            late.teleportTo(helper.getLevel(), one.getX(), one.getY(), one.getZ(), 0.0F, 0.0F);
        }).thenWaitUntil(() -> helper.assertTrue(WaveArena.of(late) == null && !Duel.isGuest(late) && !Duel.isGuest(two), "they are kept")).thenSucceed();
    }

    /** What a tenth wave is worth beside the rest comes once it is home: the trophy in its bag, not among what it carried in there, and the mission's count. */
    @GameTest(template = "field", timeoutTicks = 1200)
    public static void theTenthWaveHasATrophy(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 4.5, SoulState.HOLLOW, 400.0F);
        one.getInventory().clearContent();
        GameTestSequence sequence = helper.startSequence().thenWaitUntil(() -> free(helper)).thenExecute(() -> {
            helper.assertTrue(Missions.give(one, SoulLogic.get(one), Mission.ARENA), "no mission for a Hollow");
            helper.assertTrue(start(one, 1) && WaveArena.skipTo(one, 10), "no game");
        });
        beaten(sequence, helper, one, 10).thenExecute(() -> {
            helper.assertTrue(!DangaiTests.earned(one, "arena_ten") && Missions.record(one).offer(Mission.ARENA).done() == 0, "it has it too soon");
            helper.assertTrue(ArenaPage.stop(one) == null && ArenaPage.stop(one) != null && !Duel.isGuest(one), "it may not go");
            helper.assertTrue(DangaiTests.earned(one, "arena_ten") && !DangaiTests.earned(one, "arena_twenty") && one.getInventory().countItem(Trophy.ARENA_TEN.item()) == 1
                    && one.getInventory().countItem(Items.DIAMOND) == 4 && Missions.record(one).offer(Mission.ARENA).done() == 1, "it has " + one.getInventory().save(new ListTag()));
            ArenaPage.Board page = ArenaPage.of(one);
            helper.assertTrue(page.own().alone() == 10 && page.beginnings().equals(List.of(1, 11)) && page.own().treasure() == 5 && page.best().stream().anyMatch(line -> line.own() && line.wave() == 10),
                    "its page says " + page);
        }).thenSucceed();
    }

    /** One that stays up in the air has those come that fly. */
    @GameTest(template = "field", timeoutTicks = 900)
    public static void whoStaysUpDrawsBats(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 4.5, SoulState.SHINIGAMI, 300.0F);
        helper.startSequence().thenWaitUntil(() -> free(helper)).thenExecute(() -> helper.assertTrue(start(one, 1), "no game"))
                .thenWaitUntil(() -> helper.assertTrue(WaveArena.of(one).fights(), "nobody comes")).thenWaitUntil(() -> {
                    Vec3 high = Vec3.atBottomCenterOf(WaveArena.of(one).stage().middle().above(12));
                    one.teleportTo(high.x, high.y, high.z);
                    one.setDeltaMovement(Vec3.ZERO);
                    one.resetFallDistance();
                    helper.assertTrue(WaveArena.of(one).foes().stream().anyMatch(foe -> foe.kind() == HollowKind.BAT && foe.getAttributeBaseValue(Attributes.SCALE) == 0.5), "no bat comes");
                }).thenExecute(() -> XcutionGame.leave(one)).thenSucceed();
    }

    /** A Spider Hollow goes up a wall, but one of the arena only after prey that is higher: the wall there ends under the roof. */
    @GameTest(template = "field")
    public static void spidersStayOffTheWall(GameTestHelper helper) {
        for (int x = 2; x < 12; x++) {
            for (int y = 2; y < 8; y++) {
                helper.setBlock(x, y, 8, Blocks.STONE);
            }
        }
        ServerPlayer prey = soul(helper, 4.5, SoulState.SHINIGAMI, 300.0F);
        prey.setNoGravity(true);
        Vec3 high = helper.absoluteVec(new Vec3(9.5, 9.0, 11.5));
        prey.teleportTo(high.x, high.y, high.z);
        SpiderHollow after = new SpiderHollow(ModEntities.SPIDER_HOLLOW.get(), helper.getLevel()) {
            // Outside a game it would let go of any prey.
            @Override
            public LivingEntity getTarget() {
                return prey;
            }
        };
        List<SpiderHollow> spiders = List.of(new SpiderHollow(ModEntities.SPIDER_HOLLOW.get(), helper.getLevel()), new SpiderHollow(ModEntities.SPIDER_HOLLOW.get(), helper.getLevel()), after);
        spiders.subList(1, 3).forEach(spider -> spider.makeArenaFoe(new Foe(HollowKind.SPIDER, 1.0F, 1.0F, 1.0F, 100.0F, false)));
        for (int each = 0; each < 3; each++) {
            spiders.get(each).removeFreeWill();
            spiders.get(each).setPos(helper.absoluteVec(new Vec3(3.5 + 3.0 * each, 2.0, 7.0)));
            helper.getLevel().addFreshEntity(spiders.get(each));
        }
        helper.onEachTick(() -> spiders.forEach(spider -> spider.setDeltaMovement(0.0, spider.getDeltaMovement().y, 0.2)));
        helper.startSequence().thenExecuteAfter(15, () -> {
            List<Double> up = spiders.stream().map(spider -> spider.getY() - helper.absoluteVec(new Vec3(0.0, 2.0, 0.0)).y).toList();
            helper.assertTrue(up.get(0) > 1.0 && up.get(1) < 0.1 && up.get(2) > 1.0, "how high they are " + up);
        }).thenSucceed();
    }

    /** An Adjuchas pressed into a corner finds its way out, and one that stands still for long, far from its prey, is known to be caught. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void nobodyStaysInACorner(GameTestHelper helper) {
        for (int at = 9; at < 14; at++) {
            for (int y = 2; y < 6; y++) {
                helper.setBlock(13, y, at, Blocks.STONE);
                helper.setBlock(at, y, 13, Blocks.STONE);
            }
        }
        ServerPlayer prey = soul(helper, 2.5, SoulState.SHINIGAMI, 300.0F);
        Adjuchas beast = helper.spawn(ModEntities.ADJUCHAS.get(), new Vec3(12.0, 2.0, 12.0));
        beast.setPos(helper.absoluteVec(new Vec3(13.0 - beast.getBbWidth() / 2.0, 2.0, 13.0 - beast.getBbWidth() / 2.0)));
        Vec3 corner = beast.position();
        SpiderHollow still = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), new Vec3(2.5, 2.0, 13.5));
        still.setTarget(prey);
        helper.assertTrue(!still.standsCaught(2) && !still.standsCaught(2) && still.standsCaught(2), "it is not known to be caught");
        still.setPos(prey.position().add(2.0, 0.0, 0.0));
        helper.assertTrue(!still.standsCaught(1), "one beside its prey is caught");
        helper.onEachTick(() -> {
            prey.setHealth(prey.getMaxHealth());
            beast.setTarget(prey);
        });
        helper.succeedWhen(() -> helper.assertTrue(!beast.position().closerThan(corner, 3.0), "it stays in its corner"));
    }
}
