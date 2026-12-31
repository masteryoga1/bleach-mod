package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Citizen;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.TownFolk.Person;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.TownFavours;
import io.github.masteryoga1.bleach.soul.TownRecord;
import io.github.masteryoga1.bleach.soul.TownTrouble;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Hollow trouble in Karakura Town: how it comes, whom it is after, how it ends. Each a batch of its own, as there is one at a time. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TownTroubleTests {
    private static final Vec3 HERE = new Vec3(1.5, 1.0, 1.5);

    private TownTroubleTests() {
    }

    private static SoulData shinigami() {
        return ShinigamiTests.soul(SoulState.SHINIGAMI, 300.0F);
    }

    /** One about a soul who stands at the crossing of a town of which nothing but the flat land is there. */
    private static TownTrouble trouble(GameTestHelper helper, ServerPlayer soul) {
        // The land about lies a block lower than the test's floor.
        BlockPos crossing = helper.absolutePos(BlockPos.containing(HERE)).below();
        return TownTrouble.begin(soul, crossing.offset(-KarakuraPlan.AVENUE - 5, 0, -KarakuraPlan.MAIN_FROM - 4), 2);
    }

    private static void free(ServerLevel level, List<ChunkPos> forced) {
        forced.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
    }

    /** Three waves come, after the people too; when the last is beaten, who stood there is thanked for each one left alive. */
    @GameTest(template = "empty", batch = "karakura_trouble_won", timeoutTicks = 900)
    public static void theTownIsKeptSafe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<ChunkPos> forced = HollowBaitTests.forceAround(level, helper.absoluteVec(HERE), 56.0);
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, HERE);
        soul.setData(SoulAttachments.SOUL, ShinigamiTests.substitute(300.0F));
        MissionTests.setOut(soul, Mission.TOWN);
        soul.setInvulnerable(true);
        TownTrouble[] begun = new TownTrouble[1];
        Citizen[] first = new Citizen[1];
        int[] seen = new int[1];
        helper.runAfterDelay(20, () -> {
            TownTrouble trouble = begun[0] = trouble(helper, soul);
            helper.assertTrue(trouble.souls().equals(List.of(soul)) && trouble.people().size() >= 6 && TownTrouble.active() == trouble,
                    trouble.people().size() + " people are out, and " + trouble.souls() + " stands up for them");
            helper.assertTrue(TownFavours.unready(soul, Person.ZENNOSUKE).size() == 1, "his watch may be had while they are there");
            first[0] = trouble.people().getFirst();
        });
        helper.onEachTick(() -> {
            for (Hollow hollow : begun[0] == null ? List.<Hollow>of() : begun[0].hollows()) {
                if (hollow.isAddedToLevel()) {
                    seen[0]++;
                    helper.assertTrue(hollow.isRaider() && HollowLogic.isPreyFor(hollow, first[0])
                            && !hollow.saveAsPassenger(new CompoundTag()), hollow + " came for no one, or is saved");
                    hollow.kill();
                }
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(begun[0] != null && begun[0].over(), "it goes on");
            TownRecord record = TownFavours.record(soul);
            helper.assertTrue(seen[0] >= 9 && record.guarded() == 1 && record.saved() >= 6, seen[0] + " came, " + record);
            helper.assertTrue(soul.getInventory().countItem(Items.EMERALD) == record.saved() * BleachConfig.get(BleachConfig.TOWN_TROUBLE_PAY)
                    && Milestones.has(soul, Milestones.KARAKURA_GUARD), "no thanks: " + soul.getInventory().countItem(Items.EMERALD));
            helper.assertTrue(MissionTests.done(soul, Mission.TOWN) == MissionTests.LONG_WAY + 1, "it is no deed for a mission");
            level.getEntitiesOfClass(Citizen.class, soul.getBoundingBox().inflate(90.0)).forEach(Citizen::discard);
            free(level, forced);
        });
    }

    /** With nobody left to save it is lost, and the Hollows go. */
    @GameTest(template = "empty", batch = "karakura_trouble_lost", timeoutTicks = 300)
    public static void theTownIsNotKeptSafe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<ChunkPos> forced = HollowBaitTests.forceAround(level, helper.absoluteVec(HERE), 56.0);
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, HERE);
        soul.setData(SoulAttachments.SOUL, shinigami());
        soul.setInvulnerable(true);
        TownTrouble[] begun = new TownTrouble[1];
        List<Hollow> came = new ArrayList<>();
        helper.runAfterDelay(20, () -> begun[0] = trouble(helper, soul));
        helper.runAfterDelay(90, () -> {
            came.addAll(begun[0].hollows());
            helper.assertTrue(begun[0].wave() == 1 && came.size() == 2, "wave " + begun[0].wave() + " brought " + came);
            begun[0].people().forEach(Citizen::discard);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(!came.isEmpty() && begun[0].over() && came.stream().allMatch(Hollow::isRemoved), "they stay: " + came);
            helper.assertTrue(TownFavours.record(soul).guarded() == 0 && TownTrouble.active() == null, "it was kept safe after all");
            free(level, forced);
        });
    }

    /** A wave whose Hollows went unbeaten comes again, and is no step to a win. */
    @GameTest(template = "empty", batch = "karakura_trouble_slipped", timeoutTicks = 500)
    public static void whatGoesUnbeatenComesAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<ChunkPos> forced = HollowBaitTests.forceAround(level, helper.absoluteVec(HERE), 56.0);
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, HERE);
        soul.setData(SoulAttachments.SOUL, shinigami());
        soul.setInvulnerable(true);
        TownTrouble[] begun = new TownTrouble[1];
        List<Hollow> came = new ArrayList<>();
        helper.runAfterDelay(20, () -> begun[0] = trouble(helper, soul));
        helper.runAfterDelay(90, () -> {
            came.addAll(begun[0].hollows());
            came.forEach(Hollow::discard);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(!came.isEmpty() && begun[0].hollows().size() == 2 && came.stream().noneMatch(begun[0].hollows()::contains)
                    && begun[0].wave() == 1, "wave " + (begun[0] == null ? 0 : begun[0].wave()));
            begun[0].end(false);
            level.getEntitiesOfClass(Citizen.class, soul.getBoundingBox().inflate(90.0)).forEach(Citizen::discard);
            free(level, forced);
        });
    }

    /** Only who has a power of its own is asked to watch the town, and no Hollow; and a Hollow of the wild leaves its people alone. */
    @GameTest(template = "empty")
    public static void whoMayKeepWatch(GameTestHelper helper) {
        SoulData quincy = ShinigamiTests.soul(SoulState.HUMAN, 200.0F);
        quincy.setTier(PowerPath.QUINCY, 1);
        helper.assertTrue(Person.ZENNOSUKE.viewFor(shinigami()) == DialogueView.TOWN_GUARD
                && Person.ZENNOSUKE.viewFor(ShinigamiTests.substitute(200.0F)) == DialogueView.TOWN_GUARD
                && Person.ZENNOSUKE.viewFor(quincy) == DialogueView.TOWN_GUARD, "he keeps his watch from one who can fight");
        for (SoulState state : List.of(SoulState.HUMAN, SoulState.PLUS, SoulState.HOLLOW, SoulState.ARRANCAR)) {
            helper.assertTrue(Person.ZENNOSUKE.viewFor(ShinigamiTests.soul(state, 200.0F)) == DialogueView.TOWN, "he gives it to a " + state);
        }
        // A Visored stays who it is behind its mask, or one that wears it for long would lose the town, or its story, by that.
        ServerPlayer visored = VisoredMaskTests.joined(helper, true);
        SoulData masked = SoulLogic.get(visored);
        helper.assertTrue(TownTrouble.fights(visored), "a Visored does not stand up to them");
        VisoredEvents.putOnMask(visored, masked, HollowPlayerTests.now(helper), true);
        helper.assertTrue(VisoredLogic.isMasked(masked) && TownTrouble.fights(visored), "a mask makes it another");
        Citizen citizen = helper.spawnWithNoFreeWill(ModEntities.KARAKURA_CITIZEN.get(), HERE);
        Hollow wild = helper.spawnWithNoFreeWill(ModEntities.HOUND_HOLLOW.get(), new Vec3(2.5, 1.0, 2.5));
        helper.assertFalse(HollowLogic.isPreyFor(wild, citizen), "a wild Hollow hunts the people");
        helper.succeed();
    }
}
