package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.hunt.HuntPlace;
import io.github.masteryoga1.bleach.pet.Pet;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.pet.Pets;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.story.BadDream;
import io.github.masteryoga1.bleach.story.Chapter;
import io.github.masteryoga1.bleach.story.DreamJar;
import io.github.masteryoga1.bleach.story.Nemurazu;
import io.github.masteryoga1.bleach.story.Scene;
import io.github.masteryoga1.bleach.story.Stories;
import io.github.masteryoga1.bleach.story.StoryFace;
import io.github.masteryoga1.bleach.story.StoryFigure;
import io.github.masteryoga1.bleach.story.StoryPage;
import io.github.masteryoga1.bleach.story.StoryRecord;
import io.github.masteryoga1.bleach.story.StoryRun;
import io.github.masteryoga1.bleach.story.StoryThing;
import io.github.masteryoga1.bleach.trophy.Trophies;
import io.github.masteryoga1.bleach.trophy.Trophy;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** The story adventure: what is said in it, how a chapter goes, alone and with friends, and that nobody comes to harm in it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class StoryTests {
    /** How far about a field the ground ticks where something may leave it. */
    private static final double WIDE = 30.0;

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

    private static boolean worded(Component words) {
        return words.getContents() instanceof TranslatableContents said && has(said.getKey());
    }

    /** The first chapter with all it needs in the test's own field. */
    static StoryRun town(GameTestHelper helper, ServerPlayer player) {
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

    /** The wait for the scene with the bad dreams, and the fight itself. */
    private static GameTestSequence fought(GameTestSequence before, GameTestHelper helper, StoryRun run, ServerPlayer player, int scene) {
        return before.thenWaitUntil(() -> GateTests.patiently(helper, run.at() == scene && !run.foes().isEmpty(), "no bad dream comes in scene " + run.at())).thenExecute(() -> player.setHealth(4.0F)).thenWaitUntil(() -> {
            if (run.at() == scene) {
                strike(run, player);
            }
            helper.assertTrue(run.at() == scene + 1, "the bad dreams are not beaten, " + run.scene().done(run) + " of " + run.scene().of(run));
        }).thenExecute(() -> helper.assertTrue(player.getHealth() >= player.getMaxHealth() * 0.5F, "nothing comforts it after the fight: " + player.getHealth()));
    }

    /** Waits until the ground about the field ticks as well: what hops or runs away may leave the field. */
    private static GameTestSequence wide(GameTestHelper helper, Vec3... places) {
        for (Vec3 place : places) {
            HollowBaitTests.forceAround(helper.getLevel(), place, WIDE);
        }
        return helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, Arrays.stream(places).allMatch(place -> HollowBaitTests.allTicking(helper.getLevel(), place, WIDE)), "the ground about the field never ticks"));
    }

    private static StoryThing thing(StoryRun run, StoryThing.Kind kind, int index) {
        return run.cast().stream().filter(one -> one instanceof StoryThing thing && thing.kind() == kind && thing.index() == index && !one.isRemoved()).map(StoryThing.class::cast).findFirst().orElse(null);
    }

    /** Granny Ito's yarn hops off twice before it lets itself be caught, and her wheel stands there only to be seen. Soul Society is the test's own world for it. */
    @GameTest(template = "field", batch = HuntTests.SANDS_HERE, skyAccess = true, timeoutTicks = 1200)
    public static void theSecondChapterIsPlayed(GameTestHelper helper) {
        BleachWorlds.standIn(BleachWorlds.SOUL_SOCIETY, helper.getLevel().dimension());
        ServerPlayer player = soul(helper, 5.5, 4.5, SoulState.SHINIGAMI);
        BlockPos ito = helper.absolutePos(new BlockPos(5, 2, 7));
        StoryRun run = Stories.begin(player, Chapter.THREAD, Map.of("ito", ito, "spin", ito, "fight", ito, "yarn.0", helper.absolutePos(new BlockPos(2, 2, 9)),
                "yarn.1", helper.absolutePos(new BlockPos(5, 2, 9)), "yarn.2", helper.absolutePos(new BlockPos(8, 2, 9))));
        GameTestSequence sequence = talked(wide(helper, player.position()), helper, run, player, StoryFace.ITO, 0);
        for (int ball = 0; ball < 3; ball++) {
            int index = ball;
            sequence = sequence.thenWaitUntil(() -> GateTests.patiently(helper, run.at() == 1 && run.mugi() != null && thing(run, StoryThing.Kind.YARN, index) != null, "yarn " + index + " is not there")).thenExecute(() -> {
                StoryThing yarn = thing(run, StoryThing.Kind.YARN, index);
                int had = run.bits();
                helper.assertFalse(yarn.isTired(), "the yarn is tired before it has hopped");
                yarn.interact(player, InteractionHand.MAIN_HAND);
                helper.assertTrue(run.bits() == had && !yarn.isBurst(), "the yarn lets itself be caught at once");
            }).thenWaitUntil(() -> {
                StoryThing yarn = thing(run, StoryThing.Kind.YARN, index);
                if (yarn != null) {
                    player.moveTo(yarn.position().add(0.0, 0.0, -0.4));
                }
                helper.assertTrue((run.bits() & 1 << index) != 0 || run.at() == 2, "yarn " + index + " is never caught");
            });
        }
        sequence = fought(sequence, helper, run, player, 2);
        talked(sequence, helper, run, player, StoryFace.ITO, 3).thenWaitUntil(() -> helper.assertTrue(Stories.of(player) == null, "it is not over")).thenExecute(() ->
                helper.assertTrue(Stories.record(player).has(Chapter.THREAD) && DangaiTests.earned(player, Milestones.story(Chapter.THREAD)), "it is not noted down: " + Stories.record(player))).thenSucceed();
    }

    /** The lamps stay when they are lit, and the grey boy runs from place to place until he is caught. */
    @GameTest(template = "field", batch = HuntTests.SANDS_HERE, skyAccess = true, timeoutTicks = 1200)
    public static void theThirdChapterIsPlayed(GameTestHelper helper) {
        BleachWorlds.standIn(BleachWorlds.SOUL_SOCIETY, helper.getLevel().dimension());
        ServerPlayer player = soul(helper, 5.5, 4.5, SoulState.HOLLOW);
        BlockPos caught = helper.absolutePos(new BlockPos(5, 2, 7));
        StoryRun run = Stories.begin(player, Chapter.WATCH, Map.of("toma", caught, "lamps.0", helper.absolutePos(new BlockPos(2, 2, 9)), "lamps.1", helper.absolutePos(new BlockPos(5, 2, 9)), "lamps.2", helper.absolutePos(new BlockPos(8, 2, 9)),
                "chase.0", helper.absolutePos(new BlockPos(2, 2, 8)), "chase.1", helper.absolutePos(new BlockPos(8, 2, 8)), "chase.2", caught, "boy", caught, "fight", caught));
        GameTestSequence sequence = talked(wide(helper, player.position()), helper, run, player, StoryFace.TOMA, 0);
        sequence = sequence.thenWaitUntil(() -> GateTests.patiently(helper, run.at() == 1 && IntStream.range(0, 3).allMatch(lamp -> thing(run, StoryThing.Kind.LAMP, lamp) != null), "the lamps are not there")).thenExecute(() -> {
            for (int lamp = 0; lamp < 3; lamp++) {
                StoryThing one = thing(run, StoryThing.Kind.LAMP, lamp);
                one.interact(player, InteractionHand.MAIN_HAND);
                helper.assertTrue(one.isBurst() && (run.at() == 2) == (lamp == 2), "after lamp " + lamp + " it is at " + run.at());
            }
        }).thenIdle(StoryThing.BURSTS * 2).thenExecute(() -> helper.assertTrue(run.at() == 2 && thing(run, StoryThing.Kind.LAMP, 0) != null, "a lamp is gone once it is lit"));
        int[] runs = new int[1];
        sequence = sequence.thenWaitUntil(() -> {
            StoryFigure boy = figure(run, StoryFace.BOY);
            if (boy != null && run.at() == 2) {
                runs[0] = Math.max(runs[0], run.bits());
                player.moveTo(boy.position().add(0.0, 0.0, -2.0));
            }
            GateTests.patiently(helper, run.at() == 3, "the boy is never caught, he ran " + runs[0] + " times");
        }).thenExecute(() -> helper.assertTrue(runs[0] == 2, "he ran " + runs[0] + " times"));
        sequence = talked(sequence, helper, run, player, StoryFace.BOY, 3);
        sequence = fought(sequence, helper, run, player, 4);
        talked(sequence, helper, run, player, StoryFace.MUGI, 5).thenWaitUntil(() -> helper.assertTrue(Stories.of(player) == null, "it is not over")).thenExecute(() ->
                helper.assertTrue(Stories.record(player).has(Chapter.WATCH) && player.getInventory().countItem(Items.EMERALD) == 0, "it is not noted down, or a Hollow has emeralds: " + Stories.record(player))).thenSucceed();
    }

    /** The lost dreams lie one after the other on the sand, and the grey boy gets his name back. */
    @GameTest(template = "field", batch = HuntTests.SANDS_HERE, skyAccess = true, timeoutTicks = 1200)
    public static void theFourthChapterIsPlayed(GameTestHelper helper) {
        BleachWorlds.standIn(BleachWorlds.HUECO_MUNDO, helper.getLevel().dimension());
        ServerPlayer player = soul(helper, 5.5, 4.5, SoulState.PLUS);
        BlockPos boy = helper.absolutePos(new BlockPos(5, 2, 7));
        StoryRun run = Stories.begin(player, Chapter.SAND, Map.of("land", helper.absolutePos(new BlockPos(7, 2, 5)), "boy", boy, "fight", boy, "name", boy,
                "trail.0", helper.absolutePos(new BlockPos(2, 2, 9)), "trail.1", helper.absolutePos(new BlockPos(4, 2, 9)), "trail.2", helper.absolutePos(new BlockPos(6, 2, 9)), "trail.3", helper.absolutePos(new BlockPos(8, 2, 9))));
        GameTestSequence sequence = talked(wide(helper, player.position()), helper, run, player, StoryFace.MUGI, 0);
        for (int dream = 0; dream < 4; dream++) {
            int index = dream;
            sequence = sequence.thenWaitUntil(() -> GateTests.patiently(helper, thing(run, StoryThing.Kind.DREAM, index) != null, "dream " + index + " is not there")).thenExecute(() -> {
                helper.assertTrue(IntStream.range(index + 1, 4).allMatch(later -> thing(run, StoryThing.Kind.DREAM, later) == null), "a dream lies there before its turn");
                helper.assertTrue(Integer.bitCount(run.bits()) == index, "it has found " + run.bits());
                player.moveTo(thing(run, StoryThing.Kind.DREAM, index).position());
            });
        }
        sequence = talked(sequence, helper, run, player, StoryFace.BOY, 2);
        sequence = fought(sequence, helper, run, player, 3);
        talked(sequence, helper, run, player, StoryFace.ASAHI, 4).thenWaitUntil(() -> helper.assertTrue(Stories.of(player) == null, "it is not over")).thenExecute(() -> helper.assertTrue(Stories.record(player).has(Chapter.SAND), "it is not noted down")).thenSucceed();
    }

    private static StoryThing dream(StoryRun run) {
        return run.cast().stream().filter(one -> one instanceof StoryThing thing && thing.kind() == StoryThing.Kind.DREAM && !thing.isBurst() && !one.isRemoved()).map(StoryThing.class::cast).findFirst().orElse(null);
    }

    /** The owl is tired out three times, and comes out of his feathers only for dreams; then he sleeps, and all go home. */
    @GameTest(template = "field", batch = HuntTests.SANDS_HERE, skyAccess = true, timeoutTicks = 1600)
    public static void theFifthChapterIsPlayed(GameTestHelper helper) {
        BleachWorlds.standIn(BleachWorlds.HUECO_MUNDO, helper.getLevel().dimension());
        BleachWorlds.standIn(BleachWorlds.SOUL_SOCIETY, helper.getLevel().dimension());
        ServerPlayer player = soul(helper, 5.5, 4.5, SoulState.ARRANCAR), stranger = soul(helper, 8.5, 2.5, SoulState.SHINIGAMI);
        BlockPos there = helper.absolutePos(new BlockPos(5, 2, 7)), aside = helper.absolutePos(new BlockPos(2, 2, 5));
        StoryRun run = Stories.begin(player, Chapter.OWL, Map.of("plan", aside, "nest", there, "asleep", aside, "soup", aside, "party", aside));
        GameTestSequence sequence = talked(wide(helper, player.position()).thenWaitUntil(() -> GateTests.patiently(helper, run.owl() != null && thing(run, StoryThing.Kind.NEST, 0) != null, "there is no owl on his nest")).thenExecute(() -> {
            helper.assertTrue(run.owl().doing() == Nemurazu.Doing.SITS && !run.owl().hurt(player.damageSources().playerAttack(player), 5.0F), "he can be hit before the plan is told");
            helper.assertTrue(run.owl().broadcastToPlayer(player) && !run.owl().broadcastToPlayer(stranger), "the owl is there for strangers");
        }), helper, run, player, StoryFace.MUGI, 0);
        for (int time = 1; time <= Nemurazu.TIMES; time++) {
            int now = time;
            sequence = sequence.thenWaitUntil(() -> {
                Nemurazu owl = run.owl();
                GateTests.patiently(helper, owl != null && run.at() == 1, "the owl is gone in scene " + run.at());
                player.setHealth(player.getMaxHealth());
                helper.assertFalse(owl.hurt(stranger.damageSources().playerAttack(stranger), 50.0F), "a stranger hits him");
                if (owl.times() < now) {
                    owl.hurt(player.damageSources().playerAttack(player), 12.0F);
                }
                helper.assertTrue(owl.times() == now, "he is never tired out for the " + now + ". time");
            });
            if (time == Nemurazu.TIMES) {
                break;
            }
            // As when the world is left and entered again: he is anew, and hides still.
            sequence = sequence.thenExecute(() -> run.owl().discard()).thenWaitUntil(() -> GateTests.patiently(helper, run.owl() != null, "he does not come again")).thenExecute(() ->
                    helper.assertTrue(run.owl().times() == now && run.owl().isHiding(), "it is forgotten that he was tired out: " + run.owl().times()));
            sequence = sequence.thenWaitUntil(() -> GateTests.patiently(helper, run.owl().waits() && dream(run) != null && run.scene().of(run) == 3, "no dreams come down")).thenExecute(() -> {
                helper.assertTrue("bleach.owl.owl.hides".equals(key(run.scene().tells(run))) && !run.owl().hurt(player.damageSources().playerAttack(player), 50.0F), "he can be hit in his feathers, or it is not told: " + key(run.scene().tells(run)));
                for (int caught = 1; caught <= 3; caught++) {
                    StoryThing dream = dream(run);
                    helper.assertTrue(dream != null, "there are not 3 dreams");
                    dream.interact(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(dream.isBurst() && run.owl().isHiding() == (caught < 3), "after dream " + caught + " he does " + run.owl().doing());
                }
                helper.assertTrue(run.owl().doing() == Nemurazu.Doing.NODS, "the dreams do nothing to him");
            });
        }
        sequence = sequence.thenWaitUntil(() -> GateTests.patiently(helper, run.at() == 2 && run.owl() != null && run.owl().isAsleep(), "he does not fall asleep"));
        sequence = talked(sequence, helper, run, player, StoryFace.ASAHI, 2);
        sequence = talked(sequence, helper, run, player, StoryFace.ITO, 3);
        talked(sequence, helper, run, player, StoryFace.NAO, 4).thenWaitUntil(() -> helper.assertTrue(Stories.of(player) == null, "it is not over")).thenExecute(() ->
                helper.assertTrue(Stories.record(player).has(Chapter.OWL) && Chapter.OWL.after() == null && stranger.getHealth() == stranger.getMaxHealth(), "it is not noted down, or a stranger was hurt")).thenExecute(() -> {
            Pet mugi = Pets.record(player).pet(PetKind.BAKU);
            helper.assertTrue(mugi != null && "Mugi".equals(mugi.name()) && mugi.hearts() == Pets.HELPS && Pets.record(player).company() == PetKind.BAKU && Pets.record(stranger).kinds().isEmpty(), "Mugi goes with the wrong ones: " + mugi);
            helper.assertTrue(Trophies.isWon(player, Trophy.STORY_OWL) && player.getInventory().countItem(ModItems.DREAM_JARS.get(DreamJar.VIOLET).get()) == 1, "it has no trophy, or no jar");
        }).thenSucceed();
    }

    /** What falls out of his wings hits who stays under it, and nobody who steps out of the red light. */
    @GameTest(template = "field", skyAccess = true, timeoutTicks = 200)
    public static void feathersHitWhoStaysUnderThem(GameTestHelper helper) {
        ServerPlayer stays = soul(helper, 3.5, 4.5, SoulState.PLUS), steps = soul(helper, 8.5, 4.5, SoulState.PLUS), stranger = soul(helper, 3.5, 4.0, SoulState.HUMAN);
        FriendsTests.team(helper, stays, steps);
        StoryRun run = town(helper, stays);
        // Nao would speak to them, and nothing hurts who reads.
        run.lead(1);
        float[] least = {stays.getMaxHealth()};
        Nemurazu owl = Nemurazu.of(helper.getLevel(), run, helper.absolutePos(new BlockPos(5, 2, 9)), 0, false, null);
        run.enter(helper.getLevel(), owl);
        helper.startSequence().thenIdle(FriendsTests.HURTS_FROM).thenExecute(() -> {
            helper.assertTrue(run.has(steps.getUUID()) && !run.has(stranger.getUUID()), "they do not play together");
            for (ServerPlayer each : List.of(stays, steps, stranger)) {
                each.setHealth(each.getMaxHealth());
                run.enter(helper.getLevel(), StoryThing.feather(helper.getLevel(), run, each.position(), owl));
            }
        }).thenIdle(StoryThing.FALLS / 2).thenExecute(() -> {
            helper.assertTrue(stays.getHealth() == stays.getMaxHealth(), "it hits before it is down");
            steps.moveTo(steps.position().add(0.0, 0.0, StoryThing.WIDE + 1.0));
        }).thenExecuteFor(StoryThing.FALLS, () -> least[0] = Math.min(least[0], stays.getHealth())).thenExecute(() -> {
            // Who has eaten well is soon whole again.
            helper.assertTrue(least[0] < stays.getMaxHealth() && least[0] > stays.getMaxHealth() * 0.7F, "who stayed had " + least[0]);
            helper.assertTrue(steps.getHealth() == steps.getMaxHealth() && stranger.getHealth() == stranger.getMaxHealth(), "it hits who stepped aside, or a stranger");
        }).thenSucceed();
    }

    private static StoryThing door(GameTestHelper helper, ServerPlayer player, boolean home) {
        return helper.getLevel().getEntitiesOfClass(StoryThing.class, player.getBoundingBox().inflate(12.0), one -> one.kind() == StoryThing.Kind.DOOR && one.leadsHome() == home && !one.isBurst() && one.broadcastToPlayer(player)).stream().findFirst().orElse(null);
    }

    /** Whoever is far from where its story goes on finds a door there, and one back to where it came from; a door that was let go comes again only when asked for. */
    @GameTest(template = "field", batch = HuntTests.SANDS_HERE, skyAccess = true, timeoutTicks = 900)
    public static void dreamDoorsLeadThereAndHome(GameTestHelper helper) {
        BleachWorlds.standIn(BleachWorlds.SOUL_SOCIETY, helper.getLevel().dimension());
        ServerPlayer player = soul(helper, 5.5, 4.5, SoulState.HUMAN), other = soul(helper, 8.5, 3.5, SoulState.HUMAN), mate = soul(helper, 2.5, 3.5, SoulState.HUMAN);
        FriendsTests.team(helper, player, mate);
        helper.assertTrue("not.no_home".equals(key(Stories.home(player))), "there is a way home for who never left");
        Vec3 from = player.position();
        // Beside all the tests: they are laid out towards the east.
        BlockPos far = helper.absolutePos(new BlockPos(5, 2, 7)).west(400);
        StoryRun run = Stories.begin(player, Chapter.THREAD, Map.of("ito", far));
        wide(helper, from, far.getCenter()).thenWaitUntil(() -> {
            player.setOnGround(true);
            StoryThing door = door(helper, player, false);
            GateTests.patiently(helper, door != null && door.tickCount > StoryThing.OPENS, "no door comes");
        }).thenExecute(() -> {
            StoryThing door = door(helper, player, false);
            helper.assertTrue(run.has(mate.getUUID()) && door.broadcastToPlayer(player) && !door.broadcastToPlayer(mate) && !door.broadcastToPlayer(other) && door(helper, other, false) == null, "the door is not for the one it came for alone");
            other.moveTo(door.position());
            mate.moveTo(door.position());
        }).thenIdle(5).thenExecute(() -> {
            helper.assertTrue(other.position().closerThan(from, 20.0) && mate.position().closerThan(from, 20.0), "a friend or a stranger went through the door");
            Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
            player.setLastHurtByMob(zombie);
            player.moveTo(door(helper, player, false).position());
            helper.assertTrue("not.danger".equals(key(Stories.begin(player))), "the door is a way out of a fight");
        }).thenIdle(5).thenExecute(() -> {
            helper.assertTrue(player.position().closerThan(from, 20.0), "it went through the door in the middle of a fight");
            player.setLastHurtByMob(null);
            player.moveTo(door(helper, player, false).position());
        }).thenWaitUntil(() -> GateTests.patiently(helper, player.blockPosition().closerThan(far, 12.0), "the door leads to " + player.position())).thenWaitUntil(() -> GateTests.patiently(helper, figure(run, StoryFace.ITO) != null, "nobody is there")).thenExecute(() -> {
            helper.assertTrue(Stories.record(player).home().filter(home -> home.pos().closerThan(BlockPos.containing(from), 12.0)).isPresent(), "it forgot where it came from: " + Stories.record(player));
            helper.assertTrue(Stories.home(player) == null && door(helper, player, true) != null, "no door leads home");
            helper.assertTrue(Stories.home(player) == null, "it can't ask twice");
        }).thenIdle(StoryThing.OPENS + 5).thenExecute(() -> player.moveTo(door(helper, player, true).position())).thenWaitUntil(() -> helper.assertTrue(player.position().closerThan(from, 12.0), "the door home leads to " + player.position())).thenExecute(() ->
                helper.assertTrue(Stories.record(player).home().isEmpty() && Stories.of(player) == run, "it may go home twice, or its story is over")).thenExecuteFor(40, () -> {
            player.setOnGround(true);
            helper.assertTrue(door(helper, player, false) == null, "a door comes to who went home");
        }).thenExecute(() -> {
            Stories.begin(player);
            helper.assertTrue(door(helper, player, false) != null, "no door comes to who asks for one");
            Stories.leave(player);
            helper.assertTrue(run.names().size() == 1, "its friend left as well");
        }).thenIdle(StoryThing.BURSTS + 5).thenExecute(() -> helper.assertTrue(door(helper, player, false) == null, "the door stays though the story is left")).thenSucceed();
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
        Stream.of(first, second, third).forEach(each -> Friends.get(each.server).leave(each.getUUID()));
        helper.assertTrue(Friends.spares(first, second) && !Friends.spares(first, stranger), "those who play it together may hurt each other");
        Vec3 by = second.position();
        second.moveTo(by.add(0.0, 0.0, 90.0));
        helper.assertTrue(!Friends.spares(first, second), "they are let be far from the story too");
        second.moveTo(by);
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
            Item jar = ModItems.DREAM_JARS.get(DreamJar.PINK).get();
            helper.assertTrue(first.getInventory().countItem(jar) == 1 && second.getInventory().countItem(jar) == 1 && third.getInventory().countItem(jar) == 0, "the wrong ones have a jar of dreams");
            // They are on no team by now, and go on together all the same.
            Stories.know(third, List.of(Chapter.TOWN));
            StoryRun next = begun(first);
            helper.assertTrue(begun(second) == next && next.names().size() == 2 && begun(third) != next, "who went through the last chapter together is not together in the next");
            Stories.leave(second);
            helper.assertTrue(begun(second) != next, "one who had left is taken back");
            Stream.of(first, second, third).forEach(Stories::leave);
        }).thenSucceed();
    }

    @Nullable
    private static StoryRun begun(ServerPlayer player) {
        return Stories.begin(player, Chapter.THREAD) == null ? Stories.of(player) : null;
    }

    /** The page shows each one's own chapters and the friends one may go along with, does what its buttons say, and goes over the wire as it is. */
    @GameTest(template = "field", skyAccess = true)
    public static void thePageShowsHowItStands(GameTestHelper helper) {
        ServerPlayer player = soul(helper, 4.5, 4.5, SoulState.SHINIGAMI), friend = soul(helper, 8.5, 8.5, SoulState.ARRANCAR), stranger = soul(helper, 2.5, 8.5, SoulState.HUMAN);
        Stories.know(player, List.of(Chapter.TOWN));
        StoryPage.Board board = same(helper, StoryPage.of(player));
        helper.assertTrue(board.has(Chapter.TOWN) && !board.has(Chapter.THREAD) && board.opens(Chapter.THREAD) && !board.opens(Chapter.WATCH) && !board.all() && board.now().isEmpty() && !board.home(), "it shows " + board);
        StoryRun run = town(helper, friend);
        FriendsTests.team(helper, player, friend);
        helper.assertTrue(StoryPage.of(stranger).mates().stream().noneMatch(mate -> mate.id().equals(friend.getUUID())), "a stranger may go along with one who has friends");
        board = same(helper, StoryPage.of(player));
        // Whoever is at it alone in some other test may be there too, but not before its own friend.
        helper.assertTrue(!board.mates().isEmpty() && board.mates().getFirst().id().equals(friend.getUUID()) && board.mates().getFirst().chapter() == 0, "it may go along with " + board.mates());
        StoryPage.act(player, StoryPage.Act.LOOK, 0, friend.getUUID());
        helper.assertTrue(Stories.of(player) == null, "a mere look took it along");
        StoryPage.act(player, StoryPage.Act.JOIN, 0, friend.getUUID());
        board = same(helper, StoryPage.of(player));
        helper.assertTrue(Stories.of(player) == run && board.mates().isEmpty() && board.now().filter(now -> now.chapter() == 0 && now.names().equals(List.of(friend.getGameProfile().getName())) && worded(now.read())).isPresent(), "it is not with its friend: " + board);
        StoryPage.act(player, StoryPage.Act.STOP, 0, player.getUUID());
        helper.assertTrue(Stories.of(player) == null && Stories.of(friend) == run, "it can't stop");
        // What is asked for that can't be, by whatever client, does nothing.
        StoryPage.act(player, StoryPage.Act.JOIN, 0, stranger.getUUID());
        StoryPage.act(player, StoryPage.Act.PLAY, Chapter.values().length + 5, player.getUUID());
        StoryPage.act(player, StoryPage.Act.PLAY, -3, player.getUUID());
        StoryPage.act(player, StoryPage.Act.HOME, 0, player.getUUID());
        helper.assertTrue(Stories.of(player) == null, "it plays " + Stories.of(player));
        KidoTests.withConfig(BleachConfig.STORY, false, () -> helper.assertTrue("not.off".equals(key(StoryPage.of(player).not().orElseThrow())), "it can be played though it is off"));
        helper.succeed();
    }

    private static StoryPage.Board same(GameTestHelper helper, StoryPage.Board board) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        try {
            StoryPage.Board.STREAM_CODEC.encode(buffer, board);
            helper.assertTrue(StoryPage.Board.STREAM_CODEC.decode(buffer).equals(board) && buffer.readableBytes() == 0, "the page came over changed");
        } finally {
            buffer.release();
        }
        return board;
    }

    /** A jar of dreams for each chapter, with its words, that gives light and drops itself. */
    @GameTest(template = "field", skyAccess = true)
    public static void everyChapterHasItsJar(GameTestHelper helper) {
        helper.assertTrue(DreamJar.values().length == Chapter.values().length, "there are not as many jars as chapters");
        BlockPos at = new BlockPos(4, 2, 4);
        for (Chapter chapter : Chapter.values()) {
            Block jar = ModBlocks.DREAM_JARS.get(chapter.jar()).get();
            helper.assertTrue(has(jar.getDescriptionId()) && worded(chapter.place()), chapter + " has no words for its jar or its place");
            helper.setBlock(at, jar);
            helper.assertTrue(helper.getBlockState(at).getLightEmission(helper.getLevel(), helper.absolutePos(at)) > 9 && !jar.defaultBlockState().isPathfindable(PathComputationType.LAND), jar + " is dark, or walked through");
            helper.getLevel().destroyBlock(helper.absolutePos(at), true);
            helper.assertItemEntityPresent(jar.asItem(), at, 2.0);
        }
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    /** What a bad dream does never kills: whom it would is dizzy, and is let be. And nothing else comes at those who play. */
    @GameTest(template = "field", skyAccess = true, timeoutTicks = 200)
    public static void nobodyDiesOfABadDream(GameTestHelper helper) {
        ServerPlayer player = soul(helper, 5.5, 4.5, SoulState.PLUS), stranger = soul(helper, 8.5, 2.5, SoulState.HUMAN);
        StoryRun run = town(helper, player);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        Hollow wild = ModEntities.HEXAPODUS.get().create(helper.getLevel()), kept = helper.spawnWithNoFreeWill(ModEntities.HEXAPODUS.get(), new BlockPos(9, 2, 9));
        wild.moveTo(helper.absoluteVec(new Vec3(1.5, 2.0, 9.5)));
        wild.setNoAi(true);
        helper.getLevel().addFreshEntity(wild);
        run.lead(3);
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, !run.foes().isEmpty(), "no bad dream comes")).thenIdle(FriendsTests.HURTS_FROM).thenExecute(() -> {
            wild.hurt(player.damageSources().playerAttack(player), 1.0F);
            kept.setLastHurtByMob(player);
            zombie.setTarget(player);
            helper.assertTrue(Stories.near(player) && zombie.getTarget() == null, "a zombie comes at it in the middle of the story");
            // It may be burning in the sun just now, and then a blow as small as that does nothing.
            zombie.invulnerableTime = 0;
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
        }).thenIdle(25).thenExecute(() -> {
            helper.assertTrue(wild.isRemoved() && !kept.isRemoved(), "a wild Hollow that was hit by mistake stays, or one that is somebody's is gone");
            run.skip(helper.getLevel());
            helper.assertTrue(run.at() == 4 && Stories.near(player), "something may come at it as soon as the fight is done");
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
