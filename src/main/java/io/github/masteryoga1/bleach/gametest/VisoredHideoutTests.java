package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.KisukeUrahara;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.VisoredMember;
import io.github.masteryoga1.bleach.entity.VisoredMember.Person;
import io.github.masteryoga1.bleach.network.OpenDialoguePayload;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.FullHollow;
import io.github.masteryoga1.bleach.soul.FullHollowRecord;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.world.BuildMark;
import io.github.masteryoga1.bleach.world.RingHouse;
import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import io.github.masteryoga1.bleach.world.SiteStamp;
import io.github.masteryoga1.bleach.world.UraharaShop;
import io.github.masteryoga1.bleach.world.VisoredWarehouse;
import io.github.masteryoga1.bleach.world.XcutionHouse;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Visored: their hideout, where it stands and who lives in it, and what the eight say to each kind of soul. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class VisoredHideoutTests {
    private static final BlockPos SIGN = new BlockPos(10, 5, 1);
    private static final String STANDS = "screen.bleach.dialogue.visored.stands.";

    private VisoredHideoutTests() {
    }

    static VisoredMember member(GameTestHelper helper, Person person, Vec3 at) {
        VisoredMember member = helper.spawn(ModEntities.VISORED.get(), at);
        member.setPerson(person);
        return member;
    }

    /** A Substitute of this record. */
    static SoulData soul(ShinigamiProgress.Visored record) {
        SoulData soul = ShinigamiTests.substitute(800.0F);
        VisoredLogic.setRecord(soul, record);
        return soul;
    }

    private static Structure laid(ServerLevel level) {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(VisoredWarehouse.HOUSE.structure());
    }

    /** On every seed the one warehouse stands past the shop and Xcution's house, seen from the world's centre, clear of both. */
    @GameTest(template = "empty")
    public static void theWarehouseStandsPastTheOthers(GameTestHelper helper) {
        ServerLevel overworld = helper.getLevel();
        helper.assertTrue(VisoredWarehouse.HOUSE.whereabouts(overworld.getServer()) == null, "the flat test world has a spot for it");
        RegistryAccess access = overworld.registryAccess();
        FixedBiomeSource plains = new FixedBiomeSource(access.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS));
        for (long seed = 0L; seed < 12L; seed++) {
            ChunkGeneratorStructureState state = ChunkGeneratorStructureState.createForNormal(
                    overworld.getChunkSource().randomState(), seed, plains, access.lookupOrThrow(Registries.STRUCTURE_SET));
            ChunkPos at = VisoredWarehouse.HOUSE.spot(overworld, state);
            helper.assertTrue(at != null, "seed " + seed + " has no warehouse");
            double out = Math.hypot(at.getMiddleBlockX(), at.getMiddleBlockZ());
            helper.assertTrue(out >= 250.0 && out <= 1600.0, "on seed " + seed + " it is " + out + " blocks from the centre");
            for (ChunkPos other : List.of(UraharaShop.spot(overworld, state), XcutionHouse.HOUSE.spot(overworld, state))) {
                double apart = Math.hypot(at.getMiddleBlockX() - other.getMiddleBlockX(), at.getMiddleBlockZ() - other.getMiddleBlockZ());
                helper.assertTrue(apart >= 48.0, "on seed " + seed + " it is " + apart + " blocks from another house");
            }
        }
        helper.succeed();
    }

    /**
     * Given up at its first spot, the warehouse moves on: to the nearest of the places around it, past where players there count
     * as near, whose chunks load with nobody by, and the stamp builds it there. The mark keeps the place over a restart. Given
     * up at each in turn, it runs out of them and stays given up.
     */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void theWarehouseMovesOnFromALivedInSpot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos first = new ChunkPos(420, 520);
        List<ChunkPos> others = RingHouse.others(first);
        for (ChunkPos other : others) {
            helper.assertTrue(other.getChessboardDistance(first) >= 12 && others.stream().allMatch(each -> each == other
                    || each.getChessboardDistance(other) >= 8), other + " is too near the first spot or another of " + others);
        }
        BuildMark mark = new BuildMark();
        mark.giveUp();
        ChunkPos at = VisoredWarehouse.HOUSE.moveOn(level, mark, first);
        helper.assertTrue(others.get(0).equals(at) && at.equals(mark.spot()) && !mark.decided(),
                "given up, it moved to " + at + ", not to " + others.get(0));
        BuildMark read = BuildMark.load(mark.save(new CompoundTag(), level.registryAccess()), level.registryAccess());
        helper.assertTrue(at.equals(read.spot()) && !read.decided(), "read again, the mark says " + read.spot());
        SeireiteiPlan.Site site = VisoredWarehouse.HOUSE.site(level, at);
        List<String> warned = new ArrayList<>();
        SiteStamp stamp = VisoredWarehouse.HOUSE.stamp(site, mark, warned::add);
        BoundingBox box = stamp.box(0, site.y());
        RingHouse.look(level, at);
        // Made here and now, as how long the world's own workers take for it is the machine's affair. Nothing but the look holds them after that.
        ChunkPos.rangeClosed(at, 3).forEach(chunk -> level.getChunk(chunk.x, chunk.z));
        helper.startSequence()
                .thenIdle(20)
                .thenWaitUntil(() -> {
                    for (ChunkPos chunk : ChunkPos.rangeClosed(at, 3).toList()) {
                        GateTests.patiently(helper, level.getChunkSource().getChunkNow(chunk.x, chunk.z) != null,
                                "chunk " + chunk + " was not loaded for it");
                    }
                    UraharaShopTests.entitiesLoaded(helper, level, box);
                })
                .thenExecute(() -> {
                    ShakonmakuTests.Cleanup held = ShakonmakuTests.hold(helper, level, at.x, at.z);
                    UraharaShopTests.putBackAtEnd(held, level, box);
                    held.atEnd(() -> {
                        UraharaShopTests.forget(level, stamp, laid(level));
                        TravelTests.discard(level.getEntitiesOfClass(VisoredMember.class, AABB.of(box)).toArray(new Entity[0]));
                    });
                    // As its server tick asks: the chunks are loaded already, so no load tells of them.
                    stamp.recheck(level, at);
                })
                .thenWaitUntil(() -> GateTests.patiently(helper, mark.decided(), "nothing was asked where it moved to"))
                .thenExecute(() -> {
                    helper.assertTrue(mark.built() && warned.isEmpty() && level
                            .getEntitiesOfClass(VisoredMember.class, AABB.of(box)).size() == Person.values().length,
                            "it was not built where it moved to, or warned " + warned);
                    mark.giveUp();
                    helper.assertTrue(mark.built(), "what was built was given up");
                    for (int next = 1; next < others.size(); next++) {
                        read.giveUp();
                        ChunkPos to = VisoredWarehouse.HOUSE.moveOn(level, read, first);
                        helper.assertTrue(others.get(next).equals(to), "given up " + next + " times more it moved to " + to);
                    }
                    read.giveUp();
                    helper.assertTrue(VisoredWarehouse.HOUSE.moveOn(level, read, first) == null && read.decided()
                            && !read.built(), "with no place left it was not given up");
                })
                .thenSucceed();
    }

    /**
     * The stamp builds the warehouse in an untouched spot, once, with each of the eight in it, standing free on a floor with the UUID
     * of its spot; set down again, there are still eight. The sign over its gateway names it.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theWarehouseHoldsAllEight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos chunk = new ChunkPos(340, 500);
        ShakonmakuTests.Cleanup held = ShakonmakuTests.hold(helper, level, chunk.x, chunk.z);
        SeireiteiPlan.Site site = VisoredWarehouse.HOUSE.site(level, chunk);
        helper.assertTrue(site != null, "the warehouse lays out nothing in chunk " + chunk);
        BuildMark mark = new BuildMark();
        List<String> warned = new ArrayList<>();
        SiteStamp stamp = VisoredWarehouse.HOUSE.stamp(site, mark, warned::add);
        StructureStart start = UraharaShopTests.startAt(level, chunk, laid(level));
        BoundingBox box = UraharaShopTests.box(start);
        UraharaShopTests.putBackAtEnd(held, level, box);
        held.atEnd(() -> {
            UraharaShopTests.forget(level, stamp, laid(level));
            TravelTests.discard(level.getEntitiesOfClass(VisoredMember.class, AABB.of(box)).toArray(new Entity[0]));
        });
        helper.startSequence()
                .thenWaitUntil(() -> UraharaShopTests.entitiesLoaded(helper, level, box))
                .thenExecute(() -> {
                    helper.assertTrue(stamp.ensureBuilt(level, 0) && mark.built() && warned.isEmpty(),
                            "the stamp did not build an untouched spot, or warned " + warned);
                    UraharaShopTests.placeEach(level, start);
                    Set<Person> found = EnumSet.noneOf(Person.class);
                    List<VisoredMember> members = level.getEntitiesOfClass(VisoredMember.class, AABB.of(box));
                    for (VisoredMember member : members) {
                        found.add(member.person());
                        BlockPos at = member.blockPosition();
                        helper.assertTrue(member.getUUID().equals(KisukeUrahara.spotId(level, at)) && level.noCollision(member)
                                && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP),
                                member.person() + " stands at " + at + " in a block, over none, or not as itself");
                    }
                    helper.assertTrue(members.size() == Person.values().length && found.size() == members.size(),
                            "the warehouse holds " + members.size() + " of the Visored, " + found);
                    BlockPos sign = new BlockPos(site.x(), site.y(), site.z()).offset(SIGN.rotate(site.rotation()));
                    helper.assertTrue(level.getBlockEntity(sign) instanceof SignBlockEntity named && named.isWaxed()
                            && named.getFrontText().getMessage(1, false).getContents()
                            instanceof TranslatableContents name && name.getKey().equals("sign.bleach.visored"),
                            "the sign at " + sign + " does not name the warehouse");
                })
                .thenSucceed();
    }

    /** Each of the eight talks to a soul of every kind, one that sees no spirits too, in words of its own that are there. */
    @GameTest(template = "empty")
    public static void eachHasWordsForEverySoul(GameTestHelper helper) {
        Map<String, SoulData> souls = new LinkedHashMap<>();
        souls.put("visored", soul(ShinigamiProgress.Visored.NONE.withRootedAt(0L).withSubduedAt(0L)));
        souls.put("rooted", soul(ShinigamiProgress.Visored.NONE.withRootedAt(0L)));
        souls.put("shinigami", ShinigamiTests.substitute(60.0F));
        souls.put("quincy", QuincyTests.quincy(Bloodline.ECHT, 2, 200.0F));
        souls.put("hollow", ShinigamiTests.soul(SoulState.HOLLOW, 40.0F));
        souls.put("other", ShinigamiTests.soul(SoulState.HUMAN, 1.0F));
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 1.0, 2.5));
        for (Person person : Person.values()) {
            VisoredMember member = member(helper, person, new Vec3(1.5, 1.0, 1.5));
            souls.forEach((kind, soul) -> {
                visitor.setData(SoulAttachments.SOUL, soul);
                int before = TestPlayers.dialogues(visitor).size();
                helper.assertTrue(member.interact(visitor, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS,
                        person + " would not talk to a " + kind);
                List<OpenDialoguePayload> shown = TestPlayers.dialogues(visitor);
                OpenDialoguePayload last = shown.getLast();
                String speech = member.speechKey(last.view(), soul);
                helper.assertTrue(shown.size() == before + 1 && last.view() == (kind.equals("visored") ? DialogueView.VISORED_SPAR : DialogueView.VISORED)
                        && speech.equals("screen.bleach.dialogue.visored." + person.key() + "." + kind)
                        && Language.getInstance().has(speech), person + " says " + speech + " to a " + kind);
                boolean told = List.of("visored", "rooted", "shinigami").contains(kind);
                helper.assertTrue(last.notes().size() == (kind.equals("visored") ? 3 : told ? 2 : 1) && last.notes().stream()
                        .allMatch(note -> Language.getInstance().has(key(note)) && !note.getString().contains("%s")),
                        person + " tells a " + kind + " " + last.notes());
            });
            member.discard();
        }
        AdvancementHolder met = helper.getLevel().getServer().getAdvancements().get(BleachMod.id("visored_met"));
        helper.assertTrue(met != null && visitor.getAdvancements().getOrStartProgress(met).isDone(), "talking to them earned nothing");
        helper.succeed();
    }

    private static String key(Component words) {
        return words.getContents() instanceof TranslatableContents translated ? translated.getKey() : "";
    }

    /** What they tell a soul of the Hollow in it, from none to the whole one beaten. */
    @GameTest(template = "empty")
    public static void theyTellASoulWhereItStands(GameTestHelper helper) {
        long now = 1_000_000L;
        ShinigamiProgress.Visored none = ShinigamiProgress.Visored.NONE, rooted = none.withRootedAt(0L);
        ShinigamiProgress.Visored visored = rooted.withSubduedAt(0L), worn = visored.withMaskTrainedTicks(FullHollow.ticksNeeded());
        FullHollowRecord stirred = FullHollowRecord.NONE.withStirred(true);
        Map<String, SoulData> souls = new LinkedHashMap<>();
        souls.put("empty", soul(none));
        souls.put("waiting", soul(rooted.withDuelReadyAt(now + 2_401L)));
        souls.put("ready", soul(rooted));
        souls.put("masks", soul(visored));
        souls.put("ripe", soul(worn));
        souls.put("whole_waiting", soul(worn.withFull(stirred.withDuelReadyAt(now + 2_401L))));
        souls.put("whole_ready", soul(worn.withFull(stirred)));
        souls.put("whole", soul(worn.withFull(stirred.withWon(true))));
        souls.forEach((stands, soul) -> {
            Component told = VisoredMember.standing(soul, now);
            helper.assertTrue(key(told).equals(STANDS + stands) && Language.getInstance().has(key(told)) && !told.getString().contains("%s"),
                    "one that is " + stands + " is told " + told.getString());
            helper.assertTrue(!stands.endsWith("waiting") || told.getString().contains(" 3 minutes"), "told to wait: " + told.getString());
        });
        SoulData quincy = QuincyTests.quincy(Bloodline.ECHT, 2, 200.0F);
        helper.assertTrue(key(VisoredMember.standing(quincy, now)).equals(STANDS + "quincy"), "a Quincy is told to take a Hollow in");
        helper.succeed();
    }

    /** A Visored in a body all can see: saved with its chunk as the one it is, harmed by nobody, deaf to a button it never offered. */
    @GameTest(template = "empty")
    public static void oneOfThemIsKeptAsItIs(GameTestHelper helper) {
        VisoredMember hiyori = member(helper, Person.HIYORI, new Vec3(1.5, 1.0, 1.5));
        ServerPlayer visitor = TestPlayers.join(helper, GameType.CREATIVE, new Vec3(1.5, 1.0, 2.5));
        helper.runAfterDelay(2, () -> {
            SoulData soul = SoulLogic.get(hiyori);
            helper.assertTrue(soul.state() == SoulState.HUMAN && VisoredLogic.isVisored(soul) && !SoulLogic.isSpirit(hiyori)
                    && hiyori.getType().is(SoulLogic.SPIRIT_SIGHTED) && SoulKind.of(hiyori) == SoulKind.SHINIGAMI,
                    "Hiyori is a " + soul.state() + " that feels like " + SoulKind.of(hiyori));
            for (DamageSource source : List.of(hiyori.damageSources().playerAttack(visitor), hiyori.damageSources().lava(),
                    hiyori.damageSources().fall())) {
                helper.assertFalse(hiyori.hurt(source, 1000.0F), "Hiyori was hurt by " + source.getMsgId());
            }
            hiyori.perform(visitor, NpcAction.ROYAL_BOUT);
            helper.assertTrue(hiyori.foe() == null, "Hiyori took up a fight she never offered");
            CompoundTag saved = new CompoundTag();
            helper.assertTrue(hiyori.save(saved), "Hiyori is not saved");
            helper.assertTrue(EntityType.create(saved, helper.getLevel()).orElse(null) instanceof VisoredMember loaded
                    && loaded.person() == Person.HIYORI && loaded.isInvulnerable() && Math.abs(loaded.getScale() - 0.76F) < 1.0E-3F,
                    "what was saved is not Hiyori");
            helper.succeed();
        });
    }
}
