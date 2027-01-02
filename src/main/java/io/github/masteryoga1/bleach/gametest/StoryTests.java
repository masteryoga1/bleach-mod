package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.hunt.HuntPlace;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.story.BadDream;
import io.github.masteryoga1.bleach.story.Chapter;
import io.github.masteryoga1.bleach.story.Scene;
import io.github.masteryoga1.bleach.story.Stories;
import io.github.masteryoga1.bleach.story.StoryFace;
import io.github.masteryoga1.bleach.story.StoryFigure;
import io.github.masteryoga1.bleach.story.StoryRecord;
import io.github.masteryoga1.bleach.story.StoryRun;
import io.github.masteryoga1.bleach.story.StoryThing;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The story adventure: what is said in it, how a chapter goes, alone and with friends, and that nobody comes to harm in it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class StoryTests {
    private StoryTests() {
    }

    private static ServerPlayer soul(GameTestHelper helper, double x, double z, SoulState state) {
        ServerPlayer soul = FriendsTests.soul(helper, x, z);
        soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(state, 300.0F));
        return soul;
    }

    private static String key(Component words) {
        return words != null && words.getContents() instanceof TranslatableContents said ? said.getKey().substring(said.getKey().indexOf("story.") + 6) : null;
    }

    private static boolean has(String key) {
        return Language.getInstance().has(key);
    }

    /** The first chapter with all it needs in the test's own field. */
    private static StoryRun town(GameTestHelper helper, ServerPlayer player) {
        return Stories.begin(player, Chapter.TOWN, Map.of("nao", helper.absolutePos(new BlockPos(5, 2, 7)), "back", helper.absolutePos(new BlockPos(5, 2, 7)),
                "dreams.0", helper.absolutePos(new BlockPos(2, 2, 9)), "dreams.1", helper.absolutePos(new BlockPos(5, 2, 9)), "dreams.2", helper.absolutePos(new BlockPos(8, 2, 9)),
                "mugi", helper.absolutePos(new BlockPos(7, 2, 6)), "fight", helper.absolutePos(new BlockPos(5, 2, 5))));
    }

    private static StoryFigure figure(StoryRun run, StoryFace face) {
        return run.cast().stream().filter(one -> one instanceof StoryFigure figure && figure.face() == face && !one.isRemoved()).map(StoryFigure.class::cast).findFirst().orElse(null);
    }

    /** It puts a hand on this one, and reads all there is to read. */
    private static void talk(StoryRun run, ServerPlayer player, StoryFace face) {
        figure(run, face).interact(player, InteractionHand.MAIN_HAND);
    }

    private static GameTestSequence talked(GameTestSequence before, GameTestHelper helper, StoryRun run, ServerPlayer player, StoryFace face, int scene) {
        return before.thenWaitUntil(() -> GateTests.patiently(helper, figure(run, face) != null && run.at() == scene, face + " is not there, in scene " + run.at())).thenExecute(() -> {
            talk(run, player, face);
            helper.assertTrue(run.reads(player.getUUID()) && run.at() == scene, face + " says nothing");
            helper.assertFalse(player.hurt(player.damageSources().generic(), 5.0F), "it is hurt while it reads");
            Stories.read(player, 77);
            helper.assertTrue(run.reads(player.getUUID()), "it has read what it was not sent");
            Stories.read(player, run.saying());
        });
    }

    private static void strike(StoryRun run, ServerPlayer player) {
        run.foes().forEach(foe -> foe.hurt(player.damageSources().playerAttack(player), 1.0F));
    }

    /** All that is said, and all there is to do, has its words; and each chapter its advancement. */
    @GameTest(template = "empty")
    public static void everySceneHasItsWords(GameTestHelper helper) {
        for (Chapter chapter : Chapter.values()) {
            String name = "story.bleach." + chapter.key();
            helper.assertTrue(has(name) && has(name + ".done") && Chapter.of(chapter.key()) == chapter, chapter + " has no name");
            helper.assertTrue(has("message.bleach.story.elsewhere." + chapter.world().location().getPath()), "nothing tells where " + chapter + " goes on");
            helper.assertTrue(helper.getLevel().getServer().getAdvancements().get(BleachMod.id(Milestones.story(chapter))) != null, chapter + " has no advancement");
            helper.assertTrue(has("advancements.bleach." + Milestones.story(chapter) + ".title") && has("advancements.bleach." + Milestones.story(chapter) + ".description"), "the advancement of " + chapter + " has no words");
            Set<String> keys = chapter.scenes().stream().map(Scene::key).collect(Collectors.toSet());
            helper.assertTrue(keys.size() == chapter.scenes().size(), chapter + " has two scenes of one name");
            for (Scene scene : chapter.scenes()) {
                helper.assertTrue(has(name + "." + scene.key()), "nothing tells what to do in " + chapter + ", " + scene.key());
                for (Component words : scene.allWords()) {
                    helper.assertTrue(words.getContents() instanceof TranslatableContents said && has(said.getKey()), "no words for " + words);
                }
            }
        }
        for (StoryFace face : StoryFace.values()) {
            helper.assertTrue(has("story.bleach.face." + face.key()), face + " has no name");
        }
        helper.assertTrue(TownLook.CONTENDERS.size() == 16 && TownLook.CONTENDERS.stream().noneMatch(look -> look == TownLook.NAO), "Nao fights in the tournament");
        helper.succeed();
    }

    /** Alone, from Nao's first words to what it is paid; a second time there is no more of that. */
    @GameTest(template = "field", skyAccess = true, timeoutTicks = 900)
    public static void theFirstChapterIsPlayed(GameTestHelper helper) {
        ServerPlayer player = soul(helper, 5.5, 4.5, SoulState.HUMAN), other = soul(helper, 8.5, 3.5, SoulState.HUMAN);
        StoryRun run = town(helper, player);
        helper.assertTrue(Stories.of(player) == run && Stories.of(other) == null && "not.already".equals(key(Stories.begin(player, Chapter.TOWN))), "it is not in the story");
        GameTestSequence sequence = helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, figure(run, StoryFace.NAO) != null, "Nao is not there")).thenExecute(() -> {
            StoryFigure nao = figure(run, StoryFace.NAO);
            helper.assertTrue(nao.broadcastToPlayer(player) && !nao.broadcastToPlayer(other) && !nao.shouldBeSaved(), "the wrong ones see Nao");
            nao.interact(other, InteractionHand.MAIN_HAND);
            helper.assertTrue(!run.reads(player.getUUID()) && !nao.hurt(player.damageSources().playerAttack(player), 50.0F), "a stranger asked her, or she can be hurt");
        });
        sequence = talked(sequence, helper, run, player, StoryFace.NAO, 0);
        for (int dream = 0; dream < 3; dream++) {
            int index = dream;
            sequence = sequence.thenWaitUntil(() -> GateTests.patiently(helper, run.at() == 1 && Integer.bitCount(run.bits()) == index && run.cast().stream().anyMatch(one -> one instanceof StoryThing thing && thing.index() == index && !thing.isBurst()), "dream " + index + " is not there"))
                    .thenExecute(() -> {
                        StoryThing thing = run.cast().stream().filter(one -> one instanceof StoryThing each && each.index() == index).map(StoryThing.class::cast).findFirst().orElseThrow();
                        if (index == 1) {
                            // Whoever walks into it has it as well.
                            player.moveTo(thing.position());
                        } else {
                            thing.interact(player, InteractionHand.MAIN_HAND);
                            thing.interact(player, InteractionHand.MAIN_HAND);
                            helper.assertTrue(Integer.bitCount(run.bits()) == index + 1 || run.at() == 2, "found " + run.bits());
                        }
                    });
        }
        sequence = talked(sequence, helper, run, player, StoryFace.MUGI, 2);
        sequence = sequence.thenWaitUntil(() -> GateTests.patiently(helper, run.at() == 3 && !run.foes().isEmpty(), "no bad dream comes")).thenExecute(() -> {
            BadDream foe = run.foes().getFirst();
            helper.assertTrue(SoulKind.of(foe) == SoulKind.HOLLOW && foe.broadcastToPlayer(player) && !foe.broadcastToPlayer(other), "the wrong ones see it");
            helper.assertFalse(foe.hurt(other.damageSources().playerAttack(other), 100.0F), "a stranger hurts it");
        }).thenExecuteFor(300, () -> {
            if (run.at() == 3) {
                player.setHealth(player.getMaxHealth());
                strike(run, player);
            }
        });
        sequence = talked(sequence, helper, run, player, StoryFace.MUGI, 4);
        sequence = talked(sequence, helper, run, player, StoryFace.NAO, 5);
        int[] had = new int[1];
        sequence.thenWaitUntil(() -> helper.assertTrue(Stories.of(player) == null, "it is not over")).thenExecute(() -> {
            had[0] = player.getInventory().countItem(Items.EMERALD);
            helper.assertTrue(Stories.record(player).has(Chapter.TOWN) && had[0] > 0 && DangaiTests.earned(player, Milestones.story(Chapter.TOWN)), "it has " + had[0] + " emeralds for it, and " + Stories.record(player));
            helper.assertTrue(figure(run, StoryFace.NAO) != null, "Nao is gone at once");
            Stories.know(other, List.of(Chapter.TOWN));
            StoryRun again = town(helper, other);
            for (int scene = 0; scene < Chapter.TOWN.scenes().size(); scene++) {
                again.skip(helper.getLevel());
            }
            helper.assertTrue(Stories.of(other) == null && other.getInventory().countItem(Items.EMERALD) == 0, "it is paid a second time");
        }).thenSucceed();
    }

    /** Friends who are near come along at once, see the same, and have as much of it; one that left has none, and one that is away has it later. */
    @GameTest(template = "field", skyAccess = true, timeoutTicks = 400)
    public static void friendsPlayItTogether(GameTestHelper helper) {
        ServerPlayer first = soul(helper, 4.5, 4.5, SoulState.SHINIGAMI), second = soul(helper, 6.5, 4.5, SoulState.HOLLOW), third = soul(helper, 8.5, 4.5, SoulState.PLUS), stranger = soul(helper, 2.5, 3.5, SoulState.HUMAN);
        FriendsTests.team(helper, first, second, third);
        helper.assertTrue("not.friend_none".equals(key(Stories.join(second, first))), "it came to nothing");
        StoryRun run = town(helper, first);
        helper.assertTrue(run.names().size() == 3 && Stories.of(second) == run && Stories.of(third) == run && Stories.of(stranger) == null, "in it are " + run.names());
        helper.assertTrue("not.not_friend".equals(key(Stories.join(stranger, first))) && run.names().size() == 3, "a stranger came to friends who had not asked it");
        helper.assertTrue(Stories.leave(second) == null && run.names().size() == 2 && Stories.join(second, third) == null && run.names().size() == 3, "a friend could not go and come");
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, figure(run, StoryFace.NAO) != null, "Nao is not there")).thenExecute(() -> {
            talk(run, second, StoryFace.NAO);
            helper.assertTrue(figure(run, StoryFace.NAO).broadcastToPlayer(third) && run.reads(first.getUUID()) && run.reads(second.getUUID()) && run.reads(third.getUUID()), "not all hear her");
            Stories.read(first, run.saying());
            Stories.read(second, run.saying());
        }).thenIdle(20).thenExecute(() -> {
            helper.assertTrue(run.at() == 0, "it goes on though one still reads");
            Stories.read(third, run.saying());
        }).thenWaitUntil(() -> helper.assertTrue(run.at() == 1, "it does not go on")).thenExecute(() -> {
            run.lead(3);
        }).thenWaitUntil(() -> GateTests.patiently(helper, run.foes().size() >= 3, "only " + run.foes().size() + " came")).thenExecute(() -> {
            helper.assertTrue(run.scene().of(run) == 11, "three have " + run.scene().of(run) + " foes to beat");
            helper.assertTrue(Stories.leave(third) == null && Stories.of(third) == null && run.names().size() == 2, "it can't leave");
            for (int scene = 3; scene < Chapter.TOWN.scenes().size(); scene++) {
                run.skip(helper.getLevel());
            }
            helper.assertTrue(Stories.record(first).has(Chapter.TOWN) && Stories.record(second).has(Chapter.TOWN) && !Stories.record(third).has(Chapter.TOWN), "the wrong ones have been through it");
            helper.assertTrue(second.getInventory().countItem(Items.EMERALD) == 0 && first.getInventory().countItem(Items.EMERALD) > 0, "a Hollow was paid in emeralds, or a Shinigami was not");
        }).thenSucceed();
    }

    /** What a bad dream does never kills: whom it would is dizzy, and is let be. And nothing else comes at those who play. */
    @GameTest(template = "field", skyAccess = true, timeoutTicks = 200)
    public static void nobodyDiesOfABadDream(GameTestHelper helper) {
        ServerPlayer player = soul(helper, 5.5, 4.5, SoulState.PLUS), stranger = soul(helper, 8.5, 2.5, SoulState.HUMAN);
        StoryRun run = town(helper, player);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        run.lead(3);
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, !run.foes().isEmpty(), "no bad dream comes")).thenIdle(FriendsTests.HURTS_FROM).thenExecute(() -> {
            zombie.setTarget(player);
            helper.assertTrue(Stories.near(player) && zombie.getTarget() == null, "a zombie comes at it in the middle of the story");
            zombie.hurt(player.damageSources().playerAttack(player), 1.0F);
            zombie.setTarget(player);
            helper.assertTrue(zombie.getTarget() == player, "it may hit a zombie for nothing");
            BadDream foe = run.foes().getFirst();
            player.invulnerableTime = 0;
            player.setHealth(player.getMaxHealth());
            Stories.strike(foe, player, 0.1F);
            float left = player.getHealth();
            helper.assertTrue(left < player.getMaxHealth() && left > 0.0F, "a blow does nothing: " + left);
            player.invulnerableTime = 0;
            player.setHealth(1.5F);
            player.hurt(foe.damageSources().mobAttack(foe), 1000.0F);
            helper.assertTrue(player.isAlive() && player.getHealth() > 1.5F && player.getHealth() < player.getMaxHealth() * 0.9F && run.rests(player), "it has " + player.getHealth() + " left");
            Arrow shot = new Arrow(helper.getLevel(), stranger, new ItemStack(Items.ARROW), null), own = new Arrow(helper.getLevel(), player, new ItemStack(Items.ARROW), null);
            helper.assertTrue(NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(shot, new EntityHitResult(foe))).isCanceled() && !NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(own, new EntityHitResult(foe))).isCanceled(), "a stranger's arrow hits it, or one's own does not");
            player.invulnerableTime = 0;
            left = player.getHealth();
            Stories.strike(foe, player, 0.1F);
            helper.assertTrue(player.getHealth() == left, "it is not let be though it is dizzy");
        }).thenSucceed();
    }

    /** Nao sits by the swings for whoever does not know the first chapter, for nobody else, and only while the story is on. */
    @GameTest(template = "field", skyAccess = true)
    public static void naoWaitsByTheSwings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer fresh = soul(helper, 4.5, 4.5, SoulState.HUMAN), knows = soul(helper, 6.5, 4.5, SoulState.HUMAN);
        knows.setData(SoulAttachments.STORY, StoryRecord.NONE.with(Chapter.TOWN));
        BlockPos swings = KarakuraPlan.lot(KarakuraPlan.Kind.PARK).at(30, 0, 13);
        Stories all = Stories.get(level.getServer());
        helper.assertTrue("not.no_town".equals(key(Stories.begin(fresh))), "the story begins without a town");
        KarakuraTown.found(level, helper.absolutePos(new BlockPos(5, 2, 7)).subtract(swings));
        try {
            helper.assertTrue(HuntPlace.SWINGS.at(level).equals(helper.absolutePos(new BlockPos(5, 2, 7))), "the swings are elsewhere");
            all.sitDown(level.getServer());
            helper.assertTrue(Stories.waitsFor(fresh) && !Stories.waitsFor(knows) && Stories.of(fresh) == null, "Nao waits for the wrong ones");
            helper.assertTrue(all.save(new CompoundTag(), level.registryAccess()).getList("runs", Tag.TAG_COMPOUND).stream().noneMatch(one -> one.toString().contains(fresh.getStringUUID())), "what has not begun is kept");
            KidoTests.withConfig(BleachConfig.STORY, false, () -> helper.assertTrue("not.off".equals(key(Stories.begin(fresh))), "it begins though it is turned off"));
            helper.assertTrue(Stories.begin(fresh) == null && Stories.of(fresh) != null && !Stories.waitsFor(fresh), "it does not begin");
            Stories.leave(fresh);
        } finally {
            KarakuraTown.found(level, null);
        }
        all.sitDown(level.getServer());
        helper.assertTrue(!Stories.waitsFor(fresh), "Nao waits though there are no swings");
        helper.succeed();
    }

    /** What goes on is kept with the world, what can't be read is left out without harm to the rest, and a record knows what comes next. */
    @GameTest(template = "field", skyAccess = true)
    public static void storiesAreKeptWithTheWorld(GameTestHelper helper) {
        ServerPlayer player = soul(helper, 5.5, 4.5, SoulState.SHINIGAMI);
        StoryRun run = town(helper, player);
        run.lead(1);
        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = Stories.get(player.server).save(new CompoundTag(), registries);
        Stories.leave(player);
        CompoundTag broken = saved.getList("runs", Tag.TAG_COMPOUND).getCompound(0).copy();
        broken.putString("chapter", "no_such_chapter");
        saved.getList("runs", Tag.TAG_COMPOUND).add(0, broken);
        Stories back = Stories.load(saved, registries);
        String mine = player.getStringUUID();
        List<String> kept = back.save(new CompoundTag(), registries).getList("runs", Tag.TAG_COMPOUND).stream().map(Tag::toString).filter(one -> one.contains(mine)).toList();
        helper.assertTrue(kept.size() == 1 && kept.getFirst().contains("town.dreams.1") && kept.getFirst().contains("scene:1"), "kept is " + kept);
        StoryRecord none = StoryRecord.NONE;
        helper.assertTrue(none.next() == Chapter.values()[0] && none.opens(Chapter.TOWN) && none.with(Chapter.TOWN).with(Chapter.TOWN).count() == 1 && none.with(Chapter.TOWN).opens(Chapter.TOWN), "a record is wrong");
        StoryRecord all = none;
        for (Chapter chapter : Chapter.values()) {
            helper.assertTrue(all.opens(chapter) && all.next() == chapter, chapter + " does not follow on those before");
            all = all.with(chapter);
        }
        helper.assertTrue(all.all() && all.next() == null && all.home().equals(Optional.empty()), "after all of them there is " + all.next());
        helper.succeed();
    }
}
