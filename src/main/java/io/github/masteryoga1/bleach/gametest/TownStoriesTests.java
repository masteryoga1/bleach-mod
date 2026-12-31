package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.Gillian;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.entity.TownFolk.Person;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.GargantaEvents;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ShinigamiEvents;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.TownFavours;
import io.github.masteryoga1.bleach.soul.TownRecord;
import io.github.masteryoga1.bleach.soul.TownStories;
import io.github.masteryoga1.bleach.soul.TownStories.Tale;
import io.github.masteryoga1.bleach.soul.WandenreichComing;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.gen.Karakura;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The little stories of Karakura Town, each played to its end on the flat land of a town of which nothing stands. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TownStoriesTests {
    private static final Vec3 HERE = new Vec3(1.5, 1.0, 1.5);

    private TownStoriesTests() {
    }

    private static ServerPlayer soul(GameTestHelper helper, SoulData data) {
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, HERE);
        soul.setData(SoulAttachments.SOUL, data);
        soul.setInvulnerable(true);
        return soul;
    }

    private static SoulData shinigami() {
        return ShinigamiTests.soul(SoulState.SHINIGAMI, 300.0F);
    }

    private static SoulData quincy() {
        SoulData soul = ShinigamiTests.soul(SoulState.HUMAN, 300.0F);
        soul.setTier(PowerPath.QUINCY, 1);
        return soul;
    }

    /** The corner of a town in which this place of its own terms is here. The land about lies a block lower than the test's floor. */
    private static BlockPos corner(GameTestHelper helper, BlockPos place) {
        return helper.absolutePos(BlockPos.containing(HERE)).below().subtract(place);
    }

    /** Uses this in its hand on its ghost, sneaking or not. */
    private static void touch(ServerPlayer soul, ItemStack with, boolean sneaking) {
        PlusSpirit ghost = TownStories.ghost(soul);
        if (ghost != null) {
            soul.setItemInHand(InteractionHand.MAIN_HAND, with);
            soul.setShiftKeyDown(sneaking);
            soul.interactOn(ghost, InteractionHand.MAIN_HAND);
            soul.setShiftKeyDown(false);
        }
    }

    /**
     * Plays this tale as whoever does what the bar says would: goes where it points, gives the ghost what this is, and beats
     * whatever comes. Succeeds when it is told, and this holds.
     */
    private static void play(GameTestHelper helper, Tale tale, BlockPos place, SoulData data, Supplier<ItemStack> gift, Runnable then) {
        ServerLevel level = helper.getLevel();
        List<ChunkPos> forced = HollowBaitTests.forceAround(level, helper.absoluteVec(HERE), 56.0);
        ServerPlayer soul = soul(helper, data);
        soul.setData(SoulAttachments.TOWN, TownRecord.NONE.withStories(tale.ordinal()));
        boolean[] begun = new boolean[1];
        helper.runAfterDelay(20, () -> {
            TownStories.begin(soul, tale, corner(helper, place));
            begun[0] = TownStories.playing(soul) == tale;
        });
        helper.onEachTick(() -> {
            if (TownStories.playing(soul) == null) {
                return;
            }
            Vec3 aim = TownStories.aim(soul);
            if (aim != null && !soul.position().closerThan(aim, 4.0)) {
                soul.moveTo(aim.x + 1.0, aim.y, aim.z);
            }
            TownStories.hunters(soul).stream().filter(Hollow::isAddedToLevel).forEach(Hollow::kill);
            level.getEntitiesOfClass(Gillian.class, soul.getBoundingBox().inflate(60.0)).forEach(Gillian::kill);
            if (level.getGameTime() % 5 == 0) {
                touch(soul, gift.get(), level.getGameTime() % 10 == 0);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(begun[0] && TownStories.playing(soul) == null, "it goes on: " + TownStories.playing(soul));
            helper.assertTrue(TownFavours.record(soul).stories() == tale.ordinal() + 1, "it was not told: " + TownFavours.record(soul));
            then.run();
            level.getEntitiesOfClass(Parrot.class, soul.getBoundingBox().inflate(60.0)).forEach(Parrot::discard);
            forced.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
        });
    }

    /** She gets her flowers, is hunted, and a Shinigami sends her on by Konsō. */
    @GameTest(template = "empty", batch = "karakura_story_girl", timeoutTicks = 900)
    public static void theGirlByThePole(GameTestHelper helper) {
        SoulData shinigami = shinigami();
        ItemStack[] turn = {new ItemStack(Items.POPPY), new ItemStack(ModItems.ASAUCHI.get())};
        int[] times = new int[1];
        play(helper, Tale.GIRL, Karakura.GIRL, shinigami, () -> turn[times[0]++ / 2 % 2].copy(), () -> {
        });
    }

    /** He is caught three times, and a Quincy, who knows no Konsō, only has to say goodbye. */
    @GameTest(template = "empty", batch = "karakura_story_boy", timeoutTicks = 900)
    public static void theBoyInThePark(GameTestHelper helper) {
        play(helper, Tale.BOY, KarakuraPlan.lot(KarakuraPlan.Kind.PARK).at(17, 0, 22), quincy(), () -> ItemStack.EMPTY, () -> {
        });
    }

    /** The bird goes to the shrine with the soul, Shrieker falls, and the boy goes; the bird stays, as the soul's own. */
    @GameTest(template = "empty", batch = "karakura_story_parakeet", timeoutTicks = 1200)
    public static void theUnluckyParakeet(GameTestHelper helper) {
        // From halfway between the flats and the shrine, so that both are on land that is awake.
        play(helper, Tale.PARAKEET, new BlockPos(76, 0, 84), quincy(), () -> ItemStack.EMPTY, () -> helper
                .assertTrue(helper.getLevel().getEntities(EntityType.PARROT, Parrot::isTame).size() == 1, "no bird stayed"));
    }

    /** The ghost turns under the cane, whatever the soul does, and falls as a Hollow. */
    @GameTest(template = "empty", batch = "karakura_story_show", timeoutTicks = 900)
    public static void donKanonjisShow(GameTestHelper helper) {
        play(helper, Tale.SHOW, KarakuraPlan.lot(KarakuraPlan.Kind.OLD_HOSPITAL).at(19, 0, 22), shinigami(), () -> ItemStack.EMPTY, () -> {
        });
    }

    /** Eight Hollows, then the giant; and whoever knows them all is family. */
    @GameTest(template = "empty", batch = "karakura_story_menos", timeoutTicks = 1500)
    public static void theDayTheSkyBroke(GameTestHelper helper) {
        play(helper, Tale.MENOS, new BlockPos(KarakuraPlan.AVENUE + 5, 0, KarakuraPlan.MAIN_FROM + 4), shinigami(), () -> ItemStack.EMPTY, () -> {
        });
    }

    /** A ghost of a tale is harmed by no Hollow but her story's, sent on by nobody before its time, never saved; and lost, it ends the tale. */
    @GameTest(template = "empty", batch = "karakura_story_lost", timeoutTicks = 200)
    public static void aGhostCanBeLost(GameTestHelper helper) {
        List<ChunkPos> forced = HollowBaitTests.forceAround(helper.getLevel(), helper.absoluteVec(HERE), 16.0);
        ServerPlayer soul = soul(helper, shinigami());
        soul.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
        helper.assertTrue(!WandenreichComing.busy(soul), "a soul in no story is busy");
        ShriekerComingTests.inPlay(helper.getLevel(), () -> helper.assertTrue(GargantaEvents.mayArriveInPlay(soul,
                SoulLogic.get(soul), 1L << 40), "the sky would not tear for a soul in no story"));
        TownStories.begin(soul, Tale.GIRL, corner(helper, Karakura.GIRL));
        helper.assertTrue(WandenreichComing.busy(soul), "the empire would march into the middle of a story");
        ShriekerComingTests.inPlay(helper.getLevel(), () -> helper.assertTrue(!GargantaEvents.mayArriveInPlay(soul,
                SoulLogic.get(soul), 1L << 40), "the sky would tear by itself in a story"));
        helper.runAfterDelay(60, () -> {
            PlusSpirit ghost = TownStories.ghost(soul);
            helper.assertTrue(ghost != null && ghost.isTale() && !ghost.shouldBeSaved(), "she is not there, or is saved: " + ghost);
            helper.assertFalse(ghost.hurt(helper.getLevel().damageSources().playerAttack(soul), 5.0F), "the soul hurt her");
            helper.assertFalse(ShinigamiEvents.konsoPlus(soul, ghost) || ghost.isDeparting(), "she was sent on before her time");
            Hollow hollow = helper.spawnWithNoFreeWill(ModEntities.HOUND_HOLLOW.get(), HERE);
            helper.assertFalse(HollowLogic.isPreyFor(hollow, ghost) || ghost.hurt(helper.getLevel().damageSources().mobAttack(hollow), 5.0F),
                    "a Hollow of no story is after her");
            hollow.discard();
            ghost.kill();
        });
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(TownStories.playing(soul) == null && TownFavours.record(soul).stories() == 0, "it goes on without her");
            forced.forEach(chunk -> helper.getLevel().setChunkForced(chunk.x, chunk.z, false));
            helper.succeed();
        });
    }

    /** Karin tells them only to one who can fight, one after the other; Isshin mends whoever knows them all as often as it likes. */
    @GameTest(template = "empty", batch = "karakura_story_karin")
    public static void whoHearsWhat(GameTestHelper helper) {
        helper.assertTrue(Person.KARIN.viewFor(shinigami()) == DialogueView.TOWN_HELPER && Person.KARIN.viewFor(quincy()) == DialogueView.TOWN_HELPER
                && Person.KARIN.viewFor(ShinigamiTests.soul(SoulState.HUMAN, 50.0F)) == DialogueView.TOWN_SCOUT
                && Person.KARIN.viewFor(ShinigamiTests.soul(SoulState.HOLLOW, 50.0F)) == DialogueView.TOWN, "Karin asks the wrong ones");
        ServerPlayer soul = soul(helper, shinigami());
        for (Tale tale : Tale.values()) {
            soul.setData(SoulAttachments.TOWN, TownRecord.NONE.withStories(tale.ordinal()).withHad("isshin", today(soul)));
            helper.assertTrue(TownStories.next(TownFavours.record(soul)) == tale && !TownFavours.unready(soul, Person.KARIN).contains(NpcAction.TOWN_STORY)
                    && TownFavours.unready(soul, Person.ISSHIN).equals(List.of(NpcAction.TOWN_TREAT)), "at " + tale + " she tells another, or he mends twice");
        }
        soul.setData(SoulAttachments.TOWN, TownFavours.record(soul).withStories(Tale.values().length));
        helper.assertTrue(TownStories.next(TownFavours.record(soul)) == null && TownFavours.unready(soul, Person.KARIN).contains(NpcAction.TOWN_STORY)
                && TownFavours.unready(soul, Person.ISSHIN).isEmpty(), "she still knows one, or he sends family away");
        helper.assertFalse(Milestones.has(soul, Milestones.KARAKURA_STORIES), "it was marked without one told");
        helper.succeed();
    }

    private static long today(ServerPlayer soul) {
        return KidoLogic.lessonDay(soul.level().getGameTime(), soul.level().getDayTime());
    }
}
