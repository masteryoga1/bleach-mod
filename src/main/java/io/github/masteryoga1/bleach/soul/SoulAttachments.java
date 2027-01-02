package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.Album;
import io.github.masteryoga1.bleach.closet.Outfits;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.emote.Emotes;
import io.github.masteryoga1.bleach.fish.FishRecord;
import io.github.masteryoga1.bleach.food.CookRecord;
import io.github.masteryoga1.bleach.friends.TookPart;
import io.github.masteryoga1.bleach.garden.GardenRecord;
import io.github.masteryoga1.bleach.guide.GuideRecord;
import io.github.masteryoga1.bleach.hunt.HuntRecord;
import io.github.masteryoga1.bleach.pet.PetRecord;
import io.github.masteryoga1.bleach.hide.HideRecord;
import io.github.masteryoga1.bleach.race.RaceRecord;
import io.github.masteryoga1.bleach.ride.RideRecord;
import io.github.masteryoga1.bleach.squad.Badges;
import io.github.masteryoga1.bleach.story.StoryRecord;
import io.github.masteryoga1.bleach.trophy.TrophyRecord;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class SoulAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, BleachMod.MODID);

    /**
     * A soul: a player's, or a spirit mob's (Shinigami NPCs, Hollows, Pluses). Not copied on death
     * automatically: {@link SoulEvents} copies a player's so it can change what carries over.
     */
    public static final Supplier<AttachmentType<SoulData>> SOUL = ATTACHMENT_TYPES.register("soul",
            () -> AttachmentType.builder(() -> new SoulData()).serialize(SoulData.CODEC).build());

    /**
     * Sealed copies of a player's own blades, taken from their drops on death and handed back when
     * they respawn. Saved, so a soul that logs out or whose server stops before respawning keeps them.
     */
    public static final Supplier<AttachmentType<List<ItemStack>>> KEPT_BLADES = ATTACHMENT_TYPES.register("kept_blades",
            () -> AttachmentType.builder(() -> List.<ItemStack>of())
                    .serialize(ItemStack.OPTIONAL_CODEC.listOf(), list -> !list.isEmpty()).build());

    /** What little Nel thinks of the soul (see {@link NelBond}). Saved once she knows it; kept through death; never sent. */
    public static final Supplier<AttachmentType<NelBond>> NEL = ATTACHMENT_TYPES.register("nel",
            () -> AttachmentType.builder(() -> NelBond.NONE)
                    .serialize(NelBond.CODEC, bond -> !bond.equals(NelBond.NONE)).copyOnDeath().build());

    /** The day from which Orihime may put this soul under her shield again. Saved; kept through death. */
    public static final Supplier<AttachmentType<Long>> ORIHIME = ATTACHMENT_TYPES.register("orihime",
            () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, day -> day > 0L).copyOnDeath().build());

    /** Where the soul last left the Human World by a Senkaimon, and its last Jigokuchō's day. Saved; kept through death. */
    public static final Supplier<AttachmentType<TravelRecord>> TRAVEL = ATTACHMENT_TYPES.register("travel",
            () -> AttachmentType.builder(() -> TravelRecord.NONE)
                    .serialize(TravelRecord.CODEC, record -> !record.equals(TravelRecord.NONE)).copyOnDeath().build());

    /** What the Royal Guard have given this soul (see {@link RoyalGifts}). Saved once anything was; kept through death; never sent. */
    public static final Supplier<AttachmentType<RoyalRecord>> ROYAL = ATTACHMENT_TYPES.register("royal",
            () -> AttachmentType.builder(() -> RoyalRecord.NONE)
                    .serialize(RoyalRecord.CODEC, record -> !record.equals(RoyalRecord.NONE)).copyOnDeath().build());

    /** What this soul has done with Xcution (see {@link XcutionGame}). Saved once anything was; kept through death; never sent. */
    public static final Supplier<AttachmentType<XcutionRecord>> XCUTION = ATTACHMENT_TYPES.register("xcution",
            () -> AttachmentType.builder(() -> XcutionRecord.NONE)
                    .serialize(XcutionRecord.CODEC, record -> !record.equals(XcutionRecord.NONE)).copyOnDeath().build());

    /**
     * The game time a Shinigami on duty last came down to this soul, so the next waits (see {@link DutyEvents}). Saved
     * once one has come; kept through death; never sent.
     */
    public static final Supplier<AttachmentType<Long>> DUTY_VISIT = ATTACHMENT_TYPES.register("duty_visit",
            () -> AttachmentType.builder(() -> ShinigamiProgress.NEVER)
                    .serialize(Codec.LONG, at -> at != ShinigamiProgress.NEVER).copyOnDeath().build());

    /**
     * A soul's drill at the Academy's training dummies: its day, that day's points and the quarter carried (see {@link
     * DummyDrill}). Saved once it has one; kept through death; never sent.
     */
    public static final Supplier<AttachmentType<DummyDrill>> DUMMY_DRILL = ATTACHMENT_TYPES.register("dummy_drill",
            () -> AttachmentType.builder(() -> DummyDrill.NONE)
                    .serialize(DummyDrill.CODEC, drill -> !drill.equals(DummyDrill.NONE)).copyOnDeath().build());

    /** A soul's missions, today's and how many it has done (see {@link Missions}). Saved once it has looked at them; kept through death; never sent. */
    public static final Supplier<AttachmentType<MissionRecord>> MISSIONS = ATTACHMENT_TYPES.register("missions",
            () -> AttachmentType.builder(() -> MissionRecord.NONE)
                    .serialize(MissionRecord.CODEC, record -> !record.equals(MissionRecord.NONE)).copyOnDeath().build());

    /** What this soul has done in Karakura Town (see {@link TownFavours}). Saved once anything was; kept through death; never sent. */
    public static final Supplier<AttachmentType<TownRecord>> TOWN = ATTACHMENT_TYPES.register("town",
            () -> AttachmentType.builder(() -> TownRecord.NONE)
                    .serialize(TownRecord.CODEC, record -> !record.equals(TownRecord.NONE)).copyOnDeath().build());

    /** On a chunk of the Human World: which building of Karakura Town was laid in it, 0 for none. Saved with the chunk; never sent. */
    public static final Supplier<AttachmentType<Integer>> KARAKURA = ATTACHMENT_TYPES.register("karakura",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT, laid -> laid > 0).build());

    /**
     * What the guide remembers of a player (see {@link GuideRecord}). Saved once it holds anything; kept through death;
     * never sent.
     */
    public static final Supplier<AttachmentType<GuideRecord>> GUIDE = ATTACHMENT_TYPES.register("guide",
            () -> AttachmentType.builder(() -> GuideRecord.NONE)
                    .serialize(GuideRecord.CODEC, record -> !record.marks().isEmpty()).copyOnDeath().build());

    /**
     * Whether the Academy has handed this soul its uniform, at enrolment or at the instructor's next talk (see {@link
     * ShinigamiEvents#uniformAtTalk}). Saved once given, so an old save reads false; kept through death; never sent.
     */
    public static final Supplier<AttachmentType<Boolean>> UNIFORM_GIVEN = ATTACHMENT_TYPES.register("uniform_given",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL, given -> given).copyOnDeath().build());

    /**
     * A student's field trial (see {@link FieldTrial}): saved once it has one, so an old save reads none; kept through
     * death, so a pass outlives it; never sent.
     */
    public static final Supplier<AttachmentType<FieldTrial>> FIELD_TRIAL = ATTACHMENT_TYPES.register("field_trial",
            () -> AttachmentType.builder(() -> FieldTrial.NONE)
                    .serialize(FieldTrial.CODEC, trial -> !trial.equals(FieldTrial.NONE)).copyOnDeath().build());

    /**
     * The day (the mod's, {@link KidoLogic#lessonDay}) this soul last bought Hollow Bait from Kisuke Urahara, who sells
     * each soul one a day. Saved once bought; kept through death, so dying buys no more; never sent.
     */
    public static final Supplier<AttachmentType<Long>> SHOP_BAIT_DAY = ATTACHMENT_TYPES.register("shop_bait_day",
            () -> AttachmentType.builder(() -> ShinigamiProgress.NEVER)
                    .serialize(Codec.LONG, day -> day != ShinigamiProgress.NEVER).copyOnDeath().build());

    /**
     * The day (the mod's, {@link KidoLogic#lessonDay}) Kisuke Urahara last opened this soul his Senkaimon, which he opens
     * each soul once a day. Saved once set; kept through death, so dying opens no more; never sent.
     */
    public static final Supplier<AttachmentType<Long>> SHOP_SENKAIMON_DAY = ATTACHMENT_TYPES.register(
            "shop_senkaimon_day", () -> AttachmentType.builder(() -> ShinigamiProgress.NEVER)
                    .serialize(Codec.LONG, day -> day != ShinigamiProgress.NEVER).copyOnDeath().build());

    /** As {@link #SHOP_SENKAIMON_DAY}, for his Garganta between the Keikaigi's posts. */
    public static final Supplier<AttachmentType<Long>> SHOP_GARGANTA_DAY = ATTACHMENT_TYPES.register(
            "shop_garganta_day", () -> AttachmentType.builder(() -> ShinigamiProgress.NEVER)
                    .serialize(Codec.LONG, day -> day != ShinigamiProgress.NEVER).copyOnDeath().build());

    /** Client side only: how another player's soul looks, as last sent by the server. Never saved. */
    public static final Supplier<AttachmentType<SoulAppearance>> APPEARANCE = ATTACHMENT_TYPES.register("appearance",
            () -> AttachmentType.builder(() -> SoulAppearance.NONE).build());

    /** Server side only: until when a creature is fleeing released reiatsu, and from where. Never saved. */
    public static final Supplier<AttachmentType<Fright>> FRIGHT = ATTACHMENT_TYPES.register("fright",
            () -> AttachmentType.builder(() -> Fright.NONE).build());

    /**
     * Server side only: whom a creature lost in a Kidō smoke cannot pick out, and until when (see {@link KidoSmoke}).
     * Never saved.
     */
    public static final Supplier<AttachmentType<KidoSmoke.Lost>> LOST = ATTACHMENT_TYPES.register("kido_lost",
            () -> AttachmentType.builder(() -> KidoSmoke.Lost.NONE).build());

    /** How a player's practice duels have gone ({@link Duel}). Kept through death. */
    public static final Supplier<AttachmentType<DuelRecord>> DUELS = ATTACHMENT_TYPES.register("duels",
            () -> AttachmentType.builder(() -> DuelRecord.NONE)
                    .serialize(DuelRecord.CODEC, record -> !record.equals(DuelRecord.NONE)).copyOnDeath().build());

    /** How far a player has come in the Hollow arena ({@link WaveArena}). Kept through death. */
    public static final Supplier<AttachmentType<ArenaRecord>> ARENA = ATTACHMENT_TYPES.register("arena",
            () -> AttachmentType.builder(() -> ArenaRecord.NONE)
                    .serialize(ArenaRecord.CODEC, record -> !record.equals(ArenaRecord.NONE)).copyOnDeath().build());

    /** What a player has done in tournaments ({@link Tournament}). Kept through death. */
    public static final Supplier<AttachmentType<TournamentRecord>> TOURNAMENTS = ATTACHMENT_TYPES.register("tournaments",
            () -> AttachmentType.builder(() -> TournamentRecord.NONE)
                    .serialize(TournamentRecord.CODEC, record -> !record.equals(TournamentRecord.NONE)).copyOnDeath().build());

    /** What a player has won in hide-and-seek ({@link HideGame}). Kept through death. */
    public static final Supplier<AttachmentType<HideRecord>> HIDES = ATTACHMENT_TYPES.register("hides",
            () -> AttachmentType.builder(() -> HideRecord.NONE)
                    .serialize(HideRecord.CODEC, record -> !record.equals(HideRecord.NONE)).copyOnDeath().build());

    /** How fast a player has been through the rings of each race track ({@link Race}). Kept through death. */
    public static final Supplier<AttachmentType<RaceRecord>> RACES = ATTACHMENT_TYPES.register("races",
            () -> AttachmentType.builder(() -> RaceRecord.NONE)
                    .serialize(RaceRecord.CODEC, record -> !record.equals(RaceRecord.NONE)).copyOnDeath().build());

    /** What a player has found in its treasure hunts ({@code Hunts}). Kept through death; never sent. */
    public static final Supplier<AttachmentType<HuntRecord>> HUNTS = ATTACHMENT_TYPES.register("hunts",
            () -> AttachmentType.builder(() -> HuntRecord.NONE)
                    .serialize(HuntRecord.CODEC, record -> !record.equals(HuntRecord.NONE)).copyOnDeath().build());

    /** How far a player is in the story adventure ({@code Stories}). Kept through death; never sent. */
    public static final Supplier<AttachmentType<StoryRecord>> STORY = ATTACHMENT_TYPES.register("story",
            () -> AttachmentType.builder(() -> StoryRecord.NONE)
                    .serialize(StoryRecord.CODEC, record -> !record.equals(StoryRecord.NONE)).copyOnDeath().build());

    /** The looks a player has kept at a closet. Kept through death; only its closet's page is told. */
    public static final Supplier<AttachmentType<Outfits>> OUTFITS = ATTACHMENT_TYPES.register("outfits",
            () -> AttachmentType.builder(() -> Outfits.NONE)
                    .serialize(Outfits.CODEC, outfits -> !outfits.equals(Outfits.NONE)).copyOnDeath().build());

    /** A player's little spirits ({@code Pets}). Kept through death; never sent: their bodies show what others see. */
    public static final Supplier<AttachmentType<PetRecord>> PETS = ATTACHMENT_TYPES.register("pets",
            () -> AttachmentType.builder(() -> PetRecord.NONE)
                    .serialize(PetRecord.CODEC, record -> !record.equals(PetRecord.NONE)).copyOnDeath().build());

    /** A player's beasts to ride ({@code Rides}). Kept through death; never sent: their bodies show what others see. */
    public static final Supplier<AttachmentType<RideRecord>> RIDES = ATTACHMENT_TYPES.register("rides",
            () -> AttachmentType.builder(() -> RideRecord.NONE)
                    .serialize(RideRecord.CODEC, record -> !record.equals(RideRecord.NONE)).copyOnDeath().build());

    /** Which dishes a player has cooked ({@code Kitchen}). Kept through death; only the kitchen's page is told. */
    public static final Supplier<AttachmentType<CookRecord>> COOKED = ATTACHMENT_TYPES.register("cooked",
            () -> AttachmentType.builder(() -> CookRecord.NONE)
                    .serialize(CookRecord.CODEC, record -> !record.equals(CookRecord.NONE)).copyOnDeath().build());

    /** What a player has had of a garden ({@code Garden}). Kept through death; never sent. */
    public static final Supplier<AttachmentType<GardenRecord>> GARDEN = ATTACHMENT_TYPES.register("garden",
            () -> AttachmentType.builder(() -> GardenRecord.NONE)
                    .serialize(GardenRecord.CODEC, record -> !record.equals(GardenRecord.NONE)).copyOnDeath().build());

    /** What spirit fish a player has caught ({@code Fishing}). Kept through death; only the fish page is told. */
    public static final Supplier<AttachmentType<FishRecord>> FISH = ATTACHMENT_TYPES.register("fish",
            () -> AttachmentType.builder(() -> FishRecord.NONE)
                    .serialize(FishRecord.CODEC, record -> !record.equals(FishRecord.NONE)).copyOnDeath().build());

    /** Which trophies a player has been handed ({@code Trophies}). Kept through death; never sent. */
    public static final Supplier<AttachmentType<TrophyRecord>> TROPHIES = ATTACHMENT_TYPES.register("trophies",
            () -> AttachmentType.builder(() -> TrophyRecord.NONE)
                    .serialize(TrophyRecord.CODEC, record -> !record.equals(TrophyRecord.NONE)).copyOnDeath().build());

    /** All that a player had and was before the duel it is in, to be put back after it ({@link Duel#noteDown}). Only a player in one has it. */
    public static final Supplier<AttachmentType<CompoundTag>> BEFORE_DUEL = ATTACHMENT_TYPES.register("before_duel",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC, note -> !note.isEmpty()).copyOnDeath().build());

    /** Server side only: who struck a creature, whom it struck and who healed it, for {@link TookPart}. Never saved. */
    public static final Supplier<AttachmentType<TookPart.Memory>> TOOK_PART = ATTACHMENT_TYPES.register("took_part",
            () -> AttachmentType.builder(TookPart.Memory::new).build());

    /** Server side only: the pose a player holds or the dance it dances, while it does ({@link Emotes}). Never saved. */
    public static final Supplier<AttachmentType<Emotes.Doing>> EMOTE = ATTACHMENT_TYPES.register("emote",
            () -> AttachmentType.builder(() -> new Emotes.Doing(Emote.READY, 0L, Vec3.ZERO, null)).build());

    /** Server side only: when the player last asked for one, in the server's own ticks. Never saved. */
    public static final Supplier<AttachmentType<Integer>> EMOTE_ASKED = ATTACHMENT_TYPES.register("emote_asked", () -> AttachmentType.builder(() -> -100).build());

    /** Server side only: when the player last had its squad cheer, in the server's own ticks. Never saved. */
    public static final Supplier<AttachmentType<Integer>> SQUAD_CHEERED = ATTACHMENT_TYPES.register("squad_cheered", () -> AttachmentType.builder(() -> -1000).build());

    /** Where the player wears its squad's badges, as the bits of {@link Badges}. */
    public static final Supplier<AttachmentType<Integer>> SQUAD_BADGES = ATTACHMENT_TYPES.register("squad_badges",
            () -> AttachmentType.builder(() -> Badges.FIRST).serialize(Codec.INT, where -> where != Badges.FIRST).copyOnDeath().build());

    /** Server side only: what all clients were last told of the badges the player wears. Never saved. */
    public static final Supplier<AttachmentType<Badges.Worn>> SQUAD_WORN = ATTACHMENT_TYPES.register("squad_worn", () -> AttachmentType.builder(() -> Badges.Worn.NONE).build());

    /** Server side only: when the player's mates were last told of a new name or flag, in the server's own ticks. Never saved. */
    public static final Supplier<AttachmentType<Integer>> SQUAD_TOLD = ATTACHMENT_TYPES.register("squad_told", () -> AttachmentType.builder(() -> -1000).build());

    /** Server side only: what the player's camera and album have asked for lately. Never saved. */
    public static final Supplier<AttachmentType<Album.Asked>> PICTURES_ASKED = ATTACHMENT_TYPES.register("pictures_asked", () -> AttachmentType.builder(Album.Asked::new).build());

    /** Reishi footing: whether the player stands on hardened reishi, and at what height. Never saved. */
    public static final Supplier<AttachmentType<FootingState>> FOOTING = ATTACHMENT_TYPES.register("footing",
            () -> AttachmentType.builder(() -> new FootingState()).build());

    /**
     * The game time a Garganta last set this soul down in Hueco Mundo, for Runuganga's grace
     * ({@link RunugangaComing#landed}). Saved once set; not kept through death, as a soul that respawns has not landed;
     * never sent.
     */
    public static final Supplier<AttachmentType<Long>> HUECO_LANDING = ATTACHMENT_TYPES.register("hueco_landing",
            () -> AttachmentType.builder(() -> ShinigamiProgress.NEVER)
                    .serialize(Codec.LONG, at -> at != ShinigamiProgress.NEVER).build());

    private SoulAttachments() {
    }
}
