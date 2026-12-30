package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Captain;
import io.github.masteryoga1.bleach.entity.Captain.Person;
import io.github.masteryoga1.bleach.network.OpenDialoguePayload;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.GoteiLook;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.OfficerKeeper;
import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Those who lead the Gotei 13's divisions, in person: what they say, and that each is kept in its own hall. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class CaptainTests {
    private static final String WORDS = "screen.bleach.dialogue.captain.";

    private CaptainTests() {
    }

    static Captain captain(GameTestHelper helper, Person person, Vec3 at) {
        Captain captain = helper.spawn(ModEntities.CAPTAIN.get(), at);
        captain.setPerson(person);
        return captain;
    }

    private static SoulData member(Division division, int seat) {
        SoulData soul = ShinigamiTests.soul(SoulState.SHINIGAMI, 60.0F);
        Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(division, seat));
        return soul;
    }

    /**
     * Each of the thirteen greets a soul of every kind in words of its own, with one line on who it is under them, and none
     * says what another does. Talking to one earns the advancement.
     */
    @GameTest(template = "empty")
    public static void eachHasWordsForEverySoul(GameTestHelper helper) {
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 1.0, 2.5));
        Set<String> said = new HashSet<>();
        for (Person person : Person.values()) {
            Division own = person.division(), other = own == Division.SIXTH ? Division.SECOND : Division.SIXTH;
            Map<String, SoulData> souls = new LinkedHashMap<>();
            souls.put("own", member(own, 9));
            souls.put("shinigami", member(other, 9));
            souls.put("captain", member(other, ShinigamiProgress.Gotei.CAPTAIN));
            souls.put("soul", ShinigamiTests.soul(SoulState.RUKONGAI, 40.0F));
            souls.put("quincy", QuincyTests.quincy(Bloodline.ECHT, 2, 200.0F));
            souls.put("hollow", ShinigamiTests.soul(SoulState.ARRANCAR, 40.0F));
            Captain captain = captain(helper, person, new Vec3(1.5, 1.0, 1.5));
            souls.forEach((kind, soul) -> {
                visitor.setData(SoulAttachments.SOUL, soul);
                int before = TestPlayers.dialogues(visitor).size();
                helper.assertTrue(captain.interact(visitor, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS,
                        person + " would not talk to a " + kind);
                List<OpenDialoguePayload> shown = TestPlayers.dialogues(visitor);
                OpenDialoguePayload last = shown.getLast();
                String speech = captain.speechKey(last.view(), soul);
                helper.assertTrue(shown.size() == before + 1 && speech.equals(WORDS + person.key() + "." + kind)
                        && Language.getInstance().has(speech) && said.add(Language.getInstance().getOrDefault(speech)),
                        person + " says " + speech + " to a " + kind);
                helper.assertTrue(!last.notes().isEmpty() && last.notes().stream().noneMatch(note -> note.getString().contains("%s")
                        || note.getString().startsWith(WORDS)), person + " tells a " + kind + " " + last.notes());
            });
            helper.assertTrue(captain.getDisplayName().getString().contains(person.plainName().getString().split(" ")[0])
                    || person == Person.YAMAMOTO, person + " is called " + captain.getDisplayName().getString());
            captain.discard();
        }
        AdvancementHolder met = helper.getLevel().getServer().getAdvancements().get(BleachMod.id("captain_met"));
        helper.assertTrue(met != null && visitor.getAdvancements().getOrStartProgress(met).isDone(), "talking to them earned nothing");
        helper.succeed();
    }

    /** Ten wear a captain's haori and three a lieutenant's badge, each its own division's, where canon has no captain now. */
    @GameTest(template = "empty")
    public static void eachWearsItsOwnToken(GameTestHelper helper) {
        for (Person person : Person.values()) {
            Captain captain = captain(helper, person, new Vec3(1.5, 1.0, 1.5));
            DivisionPosts.Post post = GoteiLook.token(captain.goteiLook(), captain);
            boolean led = !person.division().vacant(ShinigamiProgress.Gotei.CAPTAIN);
            helper.assertTrue(post != null && post.division() == person.division()
                            && post.seat() == (led ? ShinigamiProgress.Gotei.CAPTAIN : ShinigamiProgress.Gotei.LIEUTENANT)
                            && person.division().holder(post.seat()) != null, person + " wears the token of " + post);
            CompoundTag tag = new CompoundTag();
            captain.addAdditionalSaveData(tag);
            Captain summoned = ModEntities.CAPTAIN.get().create(helper.getLevel());
            summoned.readAdditionalSaveData(tag);
            helper.assertTrue(summoned.person() == person && summoned.isInvulnerable(), "a summon of " + person + " is " + summoned.person());
            helper.assertFalse(captain.saveAsPassenger(new CompoundTag()), person + " is saved with its chunk");
            captain.discard();
        }
        helper.succeed();
    }

    /**
     * In every hall but the First's the leader's post is on the tatami, with room for it to stand, big as Komamura is, in the
     * furnished hall, and at least two steps from the officer's.
     */
    @GameTest(template = "empty")
    public static void everyHallHasRoomForItsLeader(GameTestHelper helper) {
        ServerLevel soul = SiteTests.soul(helper);
        Set<UUID> ids = new HashSet<>();
        for (Person person : Person.values()) {
            Division division = person.division();
            if (division == Division.FIRST) {
                helper.assertTrue(OfficerKeeper.keepLeader(soul, division) == null, "the First has a second Captain-Commander");
                continue;
            }
            SeireiteiPlan.Site site = division.site();
            StructureTemplate template = soul.getStructureManager().get(site.template()).orElseThrow();
            BlockPos corner = new BlockPos(site.x(), SeireiteiPlan.PLATEAU_Y, site.z());
            StructurePlaceSettings turned = new StructurePlaceSettings().setRotation(site.rotation());
            Vec3 post = OfficerKeeper.leaderPost(division);
            BlockPos feet = BlockPos.containing(post);
            helper.assertTrue(template.filterBlocks(corner, turned, ModBlocks.TATAMI.get()).stream()
                    .anyMatch(floor -> floor.pos().equals(feet.below())), "the " + division + "'s leader stands on no tatami");
            Captain captain = ModEntities.CAPTAIN.get().create(soul);
            captain.setPerson(person);
            AABB body = captain.getDimensions(Pose.STANDING).makeBoundingBox(post);
            Map<BlockPos, BlockState> hall = new HashMap<>();
            for (Block block : BuiltInRegistries.BLOCK) {
                template.filterBlocks(corner, turned, block).forEach(info -> hall.put(info.pos(), info.state()));
            }
            BlockPos.betweenClosedStream(body).forEach(at -> {
                BlockState state = hall.get(at.immutable());
                helper.assertTrue(state == null || state.isAir() || state.getCollisionShape(soul, at).isEmpty(),
                        person + " stands in " + state + " at " + at.toShortString());
            });
            helper.assertTrue(post.distanceTo(OfficerKeeper.post(division)) >= 2.5 && ids.add(OfficerKeeper.leaderId(division))
                    && !OfficerKeeper.leaderId(division).equals(OfficerKeeper.id(division)), person + " stands on the officer's toes");
        }
        helper.succeed();
    }

    /** The keeper sets the Seventh's down on its spot, leaves it be, puts it back, and takes it away with the ranks off. */
    @GameTest(template = "empty", batch = "barracks", timeoutTicks = 400)
    public static void aLeaderIsKeptInItsHall(GameTestHelper helper) {
        Division division = Division.SEVENTH;
        Vec3 lawn = OfficerKeeper.leaderPost(division).subtract(0.0, 1.0, 0.0);
        ChunkPos chunk = new ChunkPos(BlockPos.containing(lawn));
        ShakonmakuTests.Cleanup held = ShakonmakuTests.hold(helper, chunk.x, chunk.z);
        ServerLevel soul = held.soul;
        held.atEnd(() -> soul.getEntitiesOfClass(Captain.class, new AABB(BlockPos.containing(lawn)).inflate(8.0)).forEach(Entity::discard));
        Captain[] first = new Captain[1];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    first[0] = OfficerKeeper.keepLeader(soul, division);
                    GateTests.patiently(helper, first[0] != null, "nobody came, with the post's chunk held");
                })
                .thenExecute(() -> {
                    Captain komamura = first[0];
                    helper.assertTrue(komamura.person() == Person.KOMAMURA && komamura.position().distanceTo(lawn) < 1.0E-4
                                    && komamura.getYRot() == OfficerKeeper.yaw(division) && komamura.getUUID().equals(OfficerKeeper.leaderId(division)),
                            "the Seventh's is " + komamura.person() + " at " + komamura.position());
                    helper.assertTrue(OfficerKeeper.keepLeader(soul, division) == komamura, "a second look brought another");
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    Captain komamura = first[0];
                    komamura.moveTo(lawn.x + 3.0, lawn.y, lawn.z, 0.0F, 0.0F);
                    helper.assertTrue(OfficerKeeper.keepLeader(soul, division) == komamura
                            && komamura.position().distanceTo(lawn) < 1.0E-4, "sent off, it was not put back: " + komamura.position());
                    KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> helper.assertTrue(
                            OfficerKeeper.keepLeader(soul, division) == null && komamura.isRemoved(), "the ranks off, it stayed"));
                    helper.assertTrue(Gotei.enabled() && SoulLogic.hasSoul(komamura), "it never had a soul");
                })
                .thenSucceed();
    }
}
