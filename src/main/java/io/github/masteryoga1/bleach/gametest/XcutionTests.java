package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.KisukeUrahara;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.XcutionMember;
import io.github.masteryoga1.bleach.entity.XcutionMember.Person;
import io.github.masteryoga1.bleach.network.OpenDialoguePayload;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.BuildMark;
import io.github.masteryoga1.bleach.world.GameStage;
import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import io.github.masteryoga1.bleach.world.SiteStamp;
import io.github.masteryoga1.bleach.world.UraharaShop;
import io.github.masteryoga1.bleach.world.XcutionHouse;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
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

/** Xcution: their house, where it stands and who lives in it, and what the seven say to each kind of soul. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class XcutionTests {
    private static final BlockPos SIGN = new BlockPos(8, 4, 1);

    private XcutionTests() {
    }

    static XcutionMember member(GameTestHelper helper, Person person, Vec3 at) {
        XcutionMember member = helper.spawn(ModEntities.XCUTION.get(), at);
        member.setPerson(person);
        return member;
    }

    /** A living soul born with Fullbring, of this tier. */
    static SoulData fullbringer(int tier) {
        SoulData soul = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        soul.setFullbring(new FullbringProgress(true));
        soul.setTier(PowerPath.FULLBRING, tier);
        return soul;
    }

    private static Structure laid(ServerLevel level) {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(XcutionHouse.HOUSE.structure());
    }

    /** On every seed the one house stands past the one shop, seen from the world's centre, and clear of it. */
    @GameTest(template = "empty")
    public static void theHouseStandsPastTheShop(GameTestHelper helper) {
        ServerLevel overworld = helper.getLevel();
        helper.assertTrue(XcutionHouse.HOUSE.spot(overworld, overworld.getChunkSource().getGeneratorState()) == null
                && XcutionHouse.HOUSE.whereabouts(overworld.getServer()) == null, "the flat test world has a spot for the house");
        RegistryAccess access = overworld.registryAccess();
        FixedBiomeSource plains = new FixedBiomeSource(access.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS));
        for (long seed = 0L; seed < 12L; seed++) {
            ChunkGeneratorStructureState state = ChunkGeneratorStructureState.createForNormal(
                    overworld.getChunkSource().randomState(), seed, plains, access.lookupOrThrow(Registries.STRUCTURE_SET));
            ChunkPos shop = UraharaShop.spot(overworld, state), house = XcutionHouse.HOUSE.spot(overworld, state);
            helper.assertTrue(shop != null && house != null, "seed " + seed + " has the shop at " + shop + " and the house at " + house);
            double apart = Math.hypot(house.getMiddleBlockX() - shop.getMiddleBlockX(), house.getMiddleBlockZ() - shop.getMiddleBlockZ());
            double out = Math.hypot(house.getMiddleBlockX(), house.getMiddleBlockZ());
            helper.assertTrue(apart >= 40.0 && out <= 1400.0, "on seed " + seed + " the house is " + apart + " blocks from the shop and "
                    + out + " from the centre");
        }
        helper.succeed();
    }

    /**
     * The stamp builds the house in an untouched spot, once, with each of the seven in it, standing free on a floor with the UUID
     * of its spot; set down again, there are still seven. The sign over its door names it.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theHouseHoldsAllSeven(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos chunk = new ChunkPos(300, 500);
        ShakonmakuTests.Cleanup held = ShakonmakuTests.hold(helper, level, chunk.x, chunk.z);
        SeireiteiPlan.Site site = XcutionHouse.HOUSE.site(level, chunk);
        helper.assertTrue(site != null, "the house lays out nothing in chunk " + chunk);
        BuildMark mark = new BuildMark();
        List<String> warned = new ArrayList<>();
        SiteStamp stamp = XcutionHouse.HOUSE.stamp(site, mark, warned::add);
        StructureStart start = UraharaShopTests.startAt(level, chunk, laid(level));
        BoundingBox box = UraharaShopTests.box(start);
        UraharaShopTests.putBackAtEnd(held, level, box);
        held.atEnd(() -> {
            UraharaShopTests.forget(level, stamp, laid(level));
            TravelTests.discard(level.getEntitiesOfClass(XcutionMember.class, AABB.of(box)).toArray(new Entity[0]));
        });
        helper.startSequence()
                .thenWaitUntil(() -> UraharaShopTests.entitiesLoaded(helper, level, box))
                .thenExecute(() -> {
                    helper.assertTrue(stamp.ensureBuilt(level, 0) && mark.built() && warned.isEmpty(),
                            "the stamp did not build an untouched spot, or warned " + warned);
                    UraharaShopTests.placeEach(level, start);
                    Set<Person> found = EnumSet.noneOf(Person.class);
                    List<XcutionMember> members = level.getEntitiesOfClass(XcutionMember.class, AABB.of(box));
                    for (XcutionMember member : members) {
                        found.add(member.person());
                        BlockPos at = member.blockPosition();
                        helper.assertTrue(member.getUUID().equals(KisukeUrahara.spotId(level, at)) && level.noCollision(member)
                                && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP),
                                member.person() + " stands at " + at + " in a block, over none, or not as itself");
                    }
                    helper.assertTrue(members.size() == Person.values().length && found.size() == members.size(),
                            "the house holds " + members.size() + " of Xcution, " + found);
                    BlockPos sign = new BlockPos(site.x(), site.y(), site.z()).offset(SIGN.rotate(site.rotation()));
                    helper.assertTrue(level.getBlockEntity(sign) instanceof SignBlockEntity named && named.isWaxed()
                            && named.getFrontText().hasGlowingText() && named.getFrontText().getMessage(1, false).getContents()
                            instanceof TranslatableContents name && name.getKey().equals("sign.bleach.xcution"),
                            "the sign at " + sign + " does not name the house");
                })
                .thenSucceed();
    }

    /**
     * Each of the seven talks to a soul of every kind, one that sees no spirits too, in words of its own that are there, with
     * its power told under them, and to a Fullbringer how far along it is.
     */
    @GameTest(template = "empty")
    public static void eachHasWordsForEverySoul(GameTestHelper helper) {
        Map<String, SoulData> souls = new HashMap<>();
        souls.put("fullbring", fullbringer(0));
        souls.put("shinigami", ShinigamiTests.substitute(60.0F));
        souls.put("quincy", QuincyTests.quincy(Bloodline.ECHT, 2, 200.0F));
        souls.put("hollow", ShinigamiTests.soul(SoulState.HOLLOW, 40.0F));
        souls.put("other", ShinigamiTests.soul(SoulState.HUMAN, 1.0F));
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 1.0, 2.5));
        for (Person person : Person.values()) {
            XcutionMember member = member(helper, person, new Vec3(1.5, 1.0, 1.5));
            souls.forEach((kind, soul) -> {
                visitor.setData(SoulAttachments.SOUL, soul);
                int before = TestPlayers.dialogues(visitor).size();
                helper.assertTrue(member.interact(visitor, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS,
                        person + " would not talk to a " + kind);
                List<OpenDialoguePayload> shown = TestPlayers.dialogues(visitor);
                OpenDialoguePayload last = shown.getLast();
                String speech = member.speechKey(last.view(), soul);
                helper.assertTrue(shown.size() == before + 1 && last.view() == (GameStage.of(person) == null ? DialogueView.XCUTION : DialogueView.XCUTION_GAME)
                        && speech.equals("screen.bleach.dialogue.xcution." + person.key() + "." + kind)
                        && Language.getInstance().has(speech), person + " says " + speech + " to a " + kind);
                helper.assertTrue(last.notes().size() == (kind.equals("fullbring") ? 2 : 1) && last.notes().stream()
                        .allMatch(note -> Language.getInstance().has(key(note)) && !note.getString().contains("%s")),
                        person + " tells a " + kind + " " + last.notes());
            });
            member.discard();
        }
        AdvancementHolder met = helper.getLevel().getServer().getAdvancements().get(BleachMod.id("xcution"));
        helper.assertTrue(met != null && visitor.getAdvancements().getOrStartProgress(met).isDone(), "talking to them earned nothing");
        helper.succeed();
    }

    private static String key(Component words) {
        return words.getContents() instanceof TranslatableContents translated ? translated.getKey() : "";
    }

    /** What they tell a Fullbringer of itself: asleep, how much of the way to Complete Fullbring, and there. */
    @GameTest(template = "empty")
    public static void theyTellAFullbringerWhereItStands(GameTestHelper helper) {
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 1.0, 2.5));
        XcutionMember ginjo = member(helper, Person.GINJO, new Vec3(1.5, 1.0, 1.5));
        SoulData awake = fullbringer(FullbringLogic.AWAKENED);
        awake.setFullbring(awake.fullbring().withMastery(BleachConfig.get(BleachConfig.FULLBRING_COMPLETE_MASTERY) / 2));
        Map<String, SoulData> souls = Map.of("asleep", fullbringer(0), "awake", awake, "complete", fullbringer(FullbringLogic.COMPLETE));
        souls.forEach((stands, soul) -> {
            visitor.setData(SoulAttachments.SOUL, soul);
            ginjo.interact(visitor, InteractionHand.MAIN_HAND);
            Component told = TestPlayers.dialogues(visitor).getLast().notes().getLast();
            helper.assertTrue(key(told).equals("screen.bleach.dialogue.xcution.stands." + stands)
                    && (!stands.equals("awake") || told.getString().contains("50%")), "one " + stands + " is told " + told.getString());
        });
        helper.succeed();
    }

    /**
     * A living Fullbringer, seen by all: saved with its chunk as the one it is, harmed by nobody, and deaf to a button it never
     * offered.
     */
    @GameTest(template = "empty")
    public static void oneOfThemIsKeptAsItIs(GameTestHelper helper) {
        XcutionMember yukio = member(helper, Person.YUKIO, new Vec3(1.5, 1.0, 1.5));
        ServerPlayer visitor = TestPlayers.join(helper, GameType.CREATIVE, new Vec3(1.5, 1.0, 2.5));
        helper.runAfterDelay(2, () -> {
            SoulData soul = SoulLogic.get(yukio);
            helper.assertTrue(soul.state() == SoulState.HUMAN && FullbringLogic.isComplete(soul) && !SoulLogic.isSpirit(yukio)
                    && yukio.getType().is(SoulLogic.SPIRIT_SIGHTED), "Yukio is a " + soul.state() + " of tier "
                    + FullbringLogic.tier(soul));
            helper.assertTrue(SoulKind.of(yukio) == SoulKind.FULLBRINGER && !ShinigamiLogic.slowsErosion(yukio),
                    "Yukio passes for a Shinigami: he feels like " + SoulKind.of(yukio));
            for (DamageSource source : List.of(yukio.damageSources().playerAttack(visitor), yukio.damageSources().lava(),
                    yukio.damageSources().fall())) {
                helper.assertFalse(yukio.hurt(source, 1000.0F), "Yukio was hurt by " + source.getMsgId());
            }
            yukio.perform(visitor, NpcAction.ROYAL_BOUT);
            helper.assertTrue(yukio.foe() == null, "Yukio took up a fight he never offered");
            CompoundTag saved = new CompoundTag();
            helper.assertTrue(yukio.save(saved), "Yukio is not saved");
            helper.assertTrue(EntityType.create(saved, helper.getLevel()).orElse(null) instanceof XcutionMember loaded
                    && loaded.person() == Person.YUKIO && loaded.isInvulnerable() && Math.abs(loaded.getScale() - 0.84F) < 1.0E-3F,
                    "what was saved is not Yukio");
            helper.succeed();
        });
    }
}
