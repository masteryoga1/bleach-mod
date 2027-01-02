package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.closet.Outfits;
import io.github.masteryoga1.bleach.camera.AlbumPage;
import io.github.masteryoga1.bleach.camera.PrintPage;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.emote.Emotes;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.fish.FishPage;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.food.Kitchen;
import io.github.masteryoga1.bleach.friends.FriendsPage;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.guide.FunBook;
import io.github.masteryoga1.bleach.guide.GuideRow;
import io.github.masteryoga1.bleach.hunt.Curio;
import io.github.masteryoga1.bleach.hunt.HuntPage;
import io.github.masteryoga1.bleach.hunt.HuntView;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.pet.PetPage;
import io.github.masteryoga1.bleach.quincy.BloodlineChoice;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import io.github.masteryoga1.bleach.quincy.QuincyKey;
import io.github.masteryoga1.bleach.hide.HidePlace;
import io.github.masteryoga1.bleach.hide.HideView;
import io.github.masteryoga1.bleach.hide.HideWish;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.race.RaceView;
import io.github.masteryoga1.bleach.ride.RideKind;
import io.github.masteryoga1.bleach.ride.RidePage;
import io.github.masteryoga1.bleach.snow.SnowGround;
import io.github.masteryoga1.bleach.snow.SnowPage;
import io.github.masteryoga1.bleach.snow.SnowSide;
import io.github.masteryoga1.bleach.soul.ArenaPage;
import io.github.masteryoga1.bleach.soul.Cup;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.soul.HollowKey;
import io.github.masteryoga1.bleach.soul.JinzenLogic;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.MissionPage;
import io.github.masteryoga1.bleach.soul.Pesquisa;
import io.github.masteryoga1.bleach.soul.HidePage;
import io.github.masteryoga1.bleach.soul.RacePage;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.squad.FlagStyle;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadLook;
import io.github.masteryoga1.bleach.squad.SquadPage;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.TournamentPage;
import io.github.masteryoga1.bleach.soul.TournamentView;
import io.github.masteryoga1.bleach.squad.Badges;
import io.github.masteryoga1.bleach.story.StoryEnd;
import io.github.masteryoga1.bleach.story.StoryLine;
import io.github.masteryoga1.bleach.story.StoryPage;
import io.github.masteryoga1.bleach.story.StoryView;
import io.github.masteryoga1.bleach.trophy.Trophy;
import io.github.masteryoga1.bleach.trophy.TrophyPage;
import io.github.masteryoga1.bleach.zanpakuto.JinzenPage;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.SwordOffer;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class BleachNetwork {
    /**
     * Bump when a payload changes shape, so mismatched clients are refused instead of breaking.
     * 10: the Devour key, and the Hollow look in SoulAppearance.
     * 11: the Cero keys, and the Menos record in HollowProgress.
     * 12: the Arrancar record in HollowProgress.
     * 13: the Pesquisa marks payload.
     * 14: the Gran Rey Cero key and the Arrancar record's Gran Rey Cero wait.
     * 15: the Arrancar record's rank, and the Arrancar's number in the Hollow look.
     * 16: the Visored record in ShinigamiProgress.
     * 17: {@code ZanpakutoKey.MASK} and the mask's four fields in the Visored record.
     * 18: the Kidō key, the synced Kidō spells and the Kidō record in ShinigamiProgress.
     * 19: the day of the instructor's Kidō lesson in the Kidō record, and the lesson in the student's dialogue.
     * 20: the Gate key.
     * 21: {@code NpcAction.BUTTERFLY}, the instructor's Jigokuchō, and academy_pos gone from ShinigamiProgress.
     * 22: the gatekeepers' dialogue views, and the passes won from them in ShinigamiProgress.
     * 23: the duty Shinigami's HOMEWARD view.
     * 24: the instructor's STUDENT_TRIAL view and {@code NpcAction.FIELD_TRIAL}, the Academy's field trial.
     * 25: Kisuke Urahara's SHOP_* views.
     * 26: {@code NpcAction.TRADE}, Kisuke Urahara's wares.
     * 27: {@code NpcAction.SENKAIMON}, Kisuke Urahara's Senkaimon.
     * 28: {@code NpcAction.GARGANTA}, Kisuke Urahara's Garganta.
     * 29: the zanpakutō blade's stage in place of its released flag, and the Bankai record in the zanpakutō bond.
     * 30: {@code JinzenStepKind.STILL}. An older client would show ribbons with no red one, and any it took would fail.
     * 31: the division officers' OFFICER view.
     * 32: their OFFICER_JOIN view, and {@code NpcAction.JOIN_DIVISION}.
     * 33: their OFFICER_OWN and OFFICER_OTHER views, and {@code NpcAction.LEAVE_DIVISION}.
     * 34: the post in the Gotei 13 in SoulAppearance.
     * 35: the Captain-Commander's COMMANDER view.
     * 36: {@code NpcAction.RANK_BOUT}, a member's bout with its division's officer.
     * 37: the Captain-Commander's COMMANDER_TEST view, and {@code NpcAction.CAPTAIN_TEST}.
     * 38: the two who watch that test, in {@code DivisionOfficer.Person}.
     * 39: {@code BloodlineChoice.SURVIVOR}, the Fullbring birth trait, and the Fullbring record in the soul.
     * 40: whether a soul is out of its body or in a gigai, in SoulAppearance, and the body record in the soul.
     * 41: the ticks a soul has fought in its Bankai, in the Bankai record.
     * 42: whether a cherished object is drawn out in Complete Fullbring, in its bond.
     * 43: the souls felt, each with its kind, in place of the Pesquisa marks.
     * 44: the Sense key.
     * 45: the advanced art key.
     * 48: the Royal Guard's ROYAL view.
     * 49: their ROYAL_TABLE, ROYAL_FORGE and ROYAL_LOOM views, and {@code NpcAction.FEAST}, REFORGE, WEAVE and ROYAL_BOUT.
     * 50: {@code HollowKey.PART}, and the grown parts in a Hollow's look.
     * 52: Xcution's XCUTION view.
     * 53: their XCUTION_GAME view, and {@code NpcAction.GAME}.
     * 55: the Visored's VISORED view.
     * 56: their VISORED_SPAR view, {@code NpcAction.SPAR}, and whom of them a Visored has beaten.
     * 57: the CAPTAIN view of those who lead the divisions.
     * 58: {@code NpcAction.SPAR} in it, and whom of them a soul has beaten.
     * 59: Tessai's TESSAI views, {@code NpcAction.KIDO_TASK}, KIDO_LEARN and KIDO_DRILL, and a spell's lesson.
     * 60: Karakura Town's TOWN views and {@code NpcAction.TOWN_TREAT} and the rest.
     * 61: {@code DialogueView.TOWN_GUARD} and {@code NpcAction.TOWN_WATCH}.
     * 62: {@code DialogueView.TOWN_HELPER} and {@code NpcAction.TOWN_STORY}.
     * 63: the Friends page and how the friends are.
     * 64: who asks whom for a duel on it, and {@code Act.DUEL}, DUEL_YES and DUEL_NO.
     * 65: the Trophies page.
     * 66: the Missions page.
     * 67: the way to where a mission is done, on its card.
     * 68: the Hollow arena's page, and three more trophies and a mission.
     * 69: the closet's page, and the look of clothes on the item.
     * 70: clothes over armour, and looks kept at the closet.
     * 71: hats, glasses, scarves and coats with the look of a top.
     * 72: the Little Friends page, the temari, and two more trophies.
     * 73: the stove, its page and the dishes.
     * 74: the fridge in the stove's page.
     * 75: a firework on its way up.
     * 76: the page of fun things.
     * 77: how a ring race stands.
     * 78: the races' page, one more trophy and one more fun thing.
     * 79: how a treasure hunt stands.
     * 80: the page of the treasure hunts, one more trophy and one more fun thing.
     * 81: the poses and dances, one more fun thing.
     * 82: to join somebody in one.
     * 83: which of the passers-by dance along.
     * 86: the fish book.
     * 87: what Grandpa Nagi does.
     * 88: the colours of a sword somebody made up.
     * 89: the page to make one up on.
     * 91: how a Hollow looks that somebody made up.
     * 92: the page to make one up on.
     * 101: how a game of hide-and-seek stands.
     * 102: the page of hide-and-seek, one more trophy and one more fun thing.
     * 103: the page of a player's squad, and one more fun thing.
     * 107: on which town it snows, a snowball in the face, and one more fun thing.
     * 111: the fun things in another order.
     * 112: the story adventure.
     * 113: dream doors, yarn, lamps and the end of a chapter in it.
     * 114: its page, and one more fun thing.
     * 115: one more pet and one more trophy.
     */
    private static final String VERSION = "115";

    private BleachNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToClient(SyncSoulPayload.TYPE, SyncSoulPayload.STREAM_CODEC, SyncSoulPayload::handle)
                .playToClient(SoulAppearancePayload.TYPE, SoulAppearancePayload.STREAM_CODEC,
                        SoulAppearancePayload::handle)
                .playToClient(OpenDialoguePayload.TYPE, OpenDialoguePayload.STREAM_CODEC, OpenDialoguePayload::handle)
                .playToServer(ToggleReiatsuPayload.TYPE, ToggleReiatsuPayload.STREAM_CODEC,
                        ToggleReiatsuPayload::handle)
                .playToClient(ReishiFootingStatePayload.TYPE, ReishiFootingStatePayload.STREAM_CODEC,
                        ReishiFootingStatePayload::handle)
                .playToServer(NpcActionPayload.TYPE, NpcActionPayload.STREAM_CODEC, NpcActionPayload::handle)
                .playToServer(ReishiFootingPayload.TYPE, ReishiFootingPayload.STREAM_CODEC, ReishiFootingPayload::handle)
                .playToServer(FlashStepPayload.TYPE, FlashStepPayload.STREAM_CODEC, FlashStepPayload::handle)
                .playToClient(OpenJinzenPayload.TYPE, OpenJinzenPayload.STREAM_CODEC, OpenJinzenPayload::handle)
                .playToServer(JinzenAnswerPayload.TYPE, JinzenAnswerPayload.STREAM_CODEC, JinzenAnswerPayload::handle)
                .playToServer(ZanpakutoKeyPayload.TYPE, ZanpakutoKeyPayload.STREAM_CODEC, ZanpakutoKeyPayload::handle)
                .playToClient(OpenBloodlinePayload.TYPE, OpenBloodlinePayload.STREAM_CODEC, OpenBloodlinePayload::handle)
                .playToServer(BloodlineChoicePayload.TYPE, BloodlineChoicePayload.STREAM_CODEC,
                        BloodlineChoicePayload::handle)
                .playToServer(QuincyKeyPayload.TYPE, QuincyKeyPayload.STREAM_CODEC, QuincyKeyPayload::handle)
                .playToServer(HollowKeyPayload.TYPE, HollowKeyPayload.STREAM_CODEC, HollowKeyPayload::handle)
                .playToServer(KidoKeyPayload.TYPE, KidoKeyPayload.STREAM_CODEC, KidoKeyPayload::handle)
                .playToServer(GateKeyPayload.TYPE, GateKeyPayload.STREAM_CODEC, GateKeyPayload::handle)
                .playToServer(SenseKeyPayload.TYPE, SenseKeyPayload.STREAM_CODEC, SenseKeyPayload::handle)
                .playToServer(AdvancedArtPayload.TYPE, AdvancedArtPayload.STREAM_CODEC, AdvancedArtPayload::handle)
                .playToClient(SensedPayload.TYPE, SensedPayload.STREAM_CODEC, SensedPayload::handle)
                .playToServer(GuideRequestPayload.TYPE, GuideRequestPayload.STREAM_CODEC, GuideRequestPayload::handle)
                .playToClient(GuidePayload.TYPE, GuidePayload.STREAM_CODEC, GuidePayload::handle)
                .playToServer(FunRequestPayload.TYPE, FunRequestPayload.STREAM_CODEC, FunRequestPayload::handle)
                .playToClient(FunPagePayload.TYPE, FunPagePayload.STREAM_CODEC, FunPagePayload::handle)
                .playToServer(SquadActPayload.TYPE, SquadActPayload.STREAM_CODEC, SquadActPayload::handle)
                .playToServer(SquadMakePayload.TYPE, SquadMakePayload.STREAM_CODEC, SquadMakePayload::handle)
                .playToClient(SquadPagePayload.TYPE, SquadPagePayload.STREAM_CODEC, SquadPagePayload::handle)
                .playToServer(SquadWantPayload.TYPE, SquadWantPayload.STREAM_CODEC, SquadWantPayload::handle)
                .playToClient(SquadLookPayload.TYPE, SquadLookPayload.STREAM_CODEC, SquadLookPayload::handle)
                .playToServer(SquadWearPayload.TYPE, SquadWearPayload.STREAM_CODEC, SquadWearPayload::handle)
                .playToServer(SquadStylePayload.TYPE, SquadStylePayload.STREAM_CODEC, SquadStylePayload::handle)
                .playToClient(SquadWornPayload.TYPE, SquadWornPayload.STREAM_CODEC, SquadWornPayload::handle)
                .playToServer(FriendsActPayload.TYPE, FriendsActPayload.STREAM_CODEC, FriendsActPayload::handle)
                .playToClient(FriendsPagePayload.TYPE, FriendsPagePayload.STREAM_CODEC, FriendsPagePayload::handle)
                .playToServer(TrophyActPayload.TYPE, TrophyActPayload.STREAM_CODEC, TrophyActPayload::handle)
                .playToClient(TrophyPagePayload.TYPE, TrophyPagePayload.STREAM_CODEC, TrophyPagePayload::handle)
                .playToServer(MissionActPayload.TYPE, MissionActPayload.STREAM_CODEC, MissionActPayload::handle)
                .playToClient(MissionPagePayload.TYPE, MissionPagePayload.STREAM_CODEC, MissionPagePayload::handle)
                .playToServer(PetActPayload.TYPE, PetActPayload.STREAM_CODEC, PetActPayload::handle)
                .playToServer(RideActPayload.TYPE, RideActPayload.STREAM_CODEC, RideActPayload::handle)
                .playToClient(RidePagePayload.TYPE, RidePagePayload.STREAM_CODEC, RidePagePayload::handle)
                .playToServer(OwnHollowPayload.TYPE, OwnHollowPayload.STREAM_CODEC, OwnHollowPayload::handle)
                .playToServer(OwnBowPayload.TYPE, OwnBowPayload.STREAM_CODEC, OwnBowPayload::handle)
                .playToServer(OwnFullbringPayload.TYPE, OwnFullbringPayload.STREAM_CODEC, OwnFullbringPayload::handle)
                .playToClient(OwnDesignAnswerPayload.TYPE, OwnDesignAnswerPayload.STREAM_CODEC, OwnDesignAnswerPayload::handle)
                .playToServer(FishLookPayload.TYPE, FishLookPayload.STREAM_CODEC, FishLookPayload::handle)
                .playToClient(FishPagePayload.TYPE, FishPagePayload.STREAM_CODEC, FishPagePayload::handle)
                .playToClient(NewFishPayload.TYPE, NewFishPayload.STREAM_CODEC, NewFishPayload::handle)
                .playToServer(RideKeyPayload.TYPE, RideKeyPayload.STREAM_CODEC, RideKeyPayload::handle)
                .playToClient(PetPagePayload.TYPE, PetPagePayload.STREAM_CODEC, PetPagePayload::handle)
                .playToServer(ArenaActPayload.TYPE, ArenaActPayload.STREAM_CODEC, ArenaActPayload::handle)
                .playToClient(ArenaPagePayload.TYPE, ArenaPagePayload.STREAM_CODEC, ArenaPagePayload::handle)
                .playToClient(SwordOfferPayload.TYPE, SwordOfferPayload.STREAM_CODEC, SwordOfferPayload::handle)
                .playToServer(SwordActPayload.TYPE, SwordActPayload.STREAM_CODEC, SwordActPayload::handle)
                .playToServer(ClosetActPayload.TYPE, ClosetActPayload.STREAM_CODEC, ClosetActPayload::handle)
                .playToClient(ClosetPagePayload.TYPE, ClosetPagePayload.STREAM_CODEC, ClosetPagePayload::handle)
                .playToServer(KitchenActPayload.TYPE, KitchenActPayload.STREAM_CODEC, KitchenActPayload::handle)
                .playToClient(KitchenPagePayload.TYPE, KitchenPagePayload.STREAM_CODEC, KitchenPagePayload::handle)
                .playToClient(MatesPayload.TYPE, MatesPayload.STREAM_CODEC, MatesPayload::handle)
                .playToClient(FireworkPayload.TYPE, FireworkPayload.STREAM_CODEC, FireworkPayload::handle)
                .playToClient(HidePayload.TYPE, HidePayload.STREAM_CODEC, HidePayload::handle)
                .playToClient(SnowPayload.TYPE, SnowPayload.STREAM_CODEC, SnowPayload::handle)
                .playToClient(SplatPayload.TYPE, SplatPayload.STREAM_CODEC, SplatPayload::handle)
                .playToClient(SnowSidesPayload.TYPE, SnowSidesPayload.STREAM_CODEC, SnowSidesPayload::handle)
                .playToServer(SnowActPayload.TYPE, SnowActPayload.STREAM_CODEC, SnowActPayload::handle)
                .playToClient(SnowPagePayload.TYPE, SnowPagePayload.STREAM_CODEC, SnowPagePayload::handle)
                .playToServer(HideActPayload.TYPE, HideActPayload.STREAM_CODEC, HideActPayload::handle)
                .playToClient(HidePagePayload.TYPE, HidePagePayload.STREAM_CODEC, HidePagePayload::handle)
                .playToClient(RacePayload.TYPE, RacePayload.STREAM_CODEC, RacePayload::handle)
                .playToServer(RaceActPayload.TYPE, RaceActPayload.STREAM_CODEC, RaceActPayload::handle)
                .playToClient(RacePagePayload.TYPE, RacePagePayload.STREAM_CODEC, RacePagePayload::handle)
                .playToClient(TournamentPayload.TYPE, TournamentPayload.STREAM_CODEC, TournamentPayload::handle)
                .playToServer(TournamentActPayload.TYPE, TournamentActPayload.STREAM_CODEC, TournamentActPayload::handle)
                .playToClient(TournamentPagePayload.TYPE, TournamentPagePayload.STREAM_CODEC, TournamentPagePayload::handle)
                .playToClient(HuntPayload.TYPE, HuntPayload.STREAM_CODEC, HuntPayload::handle)
                .playToServer(HuntActPayload.TYPE, HuntActPayload.STREAM_CODEC, HuntActPayload::handle)
                .playToClient(HuntPagePayload.TYPE, HuntPagePayload.STREAM_CODEC, HuntPagePayload::handle)
                .playToClient(StoryPayload.TYPE, StoryPayload.STREAM_CODEC, StoryPayload::handle)
                .playToClient(StoryEndPayload.TYPE, StoryEndPayload.STREAM_CODEC, StoryEndPayload::handle)
                .playToClient(StoryTalkPayload.TYPE, StoryTalkPayload.STREAM_CODEC, StoryTalkPayload::handle)
                .playToServer(StoryReadPayload.TYPE, StoryReadPayload.STREAM_CODEC, StoryReadPayload::handle)
                .playToServer(StoryActPayload.TYPE, StoryActPayload.STREAM_CODEC, StoryActPayload::handle)
                .playToClient(StoryPagePayload.TYPE, StoryPagePayload.STREAM_CODEC, StoryPagePayload::handle)
                .playToServer(EmoteActPayload.TYPE, EmoteActPayload.STREAM_CODEC, EmoteActPayload::handle)
                .playToServer(EmoteJoinPayload.TYPE, EmoteJoinPayload.STREAM_CODEC, EmoteJoinPayload::handle)
                .playToClient(EmotePayload.TYPE, EmotePayload.STREAM_CODEC, EmotePayload::handle)
                .playToClient(BowOutPayload.TYPE, BowOutPayload.STREAM_CODEC, BowOutPayload::handle)
                .playToClient(OpenEmotesPayload.TYPE, OpenEmotesPayload.STREAM_CODEC, OpenEmotesPayload::handle)
                .playToClient(OpenCameraPayload.TYPE, OpenCameraPayload.STREAM_CODEC, OpenCameraPayload::handle)
                .playToServer(CameraSoundPayload.TYPE, CameraSoundPayload.STREAM_CODEC, CameraSoundPayload::handle)
                .playToServer(PictureTakePayload.TYPE, PictureTakePayload.STREAM_CODEC, PictureTakePayload::handle)
                .playToServer(PictureWantPayload.TYPE, PictureWantPayload.STREAM_CODEC, PictureWantPayload::handle)
                .playToClient(PicturePayload.TYPE, PicturePayload.STREAM_CODEC, PicturePayload::handle)
                .playToServer(AlbumActPayload.TYPE, AlbumActPayload.STREAM_CODEC, AlbumActPayload::handle)
                .playToClient(AlbumPagePayload.TYPE, AlbumPagePayload.STREAM_CODEC, AlbumPagePayload::handle)
                .playToServer(PrintActPayload.TYPE, PrintActPayload.STREAM_CODEC, PrintActPayload::handle)
                .playToClient(PrintPagePayload.TYPE, PrintPagePayload.STREAM_CODEC, PrintPagePayload::handle)
                .playToServer(RollPayload.TYPE, RollPayload.STREAM_CODEC, RollPayload::handle);
    }

    /** Sends a player their own soul data and marks it as up to date. */
    public static void syncSoul(ServerPlayer player, SoulData data) {
        PacketDistributor.sendToPlayer(player, SyncSoulPayload.of(data));
        data.clearDirty();
    }

    /**
     * Tells everyone tracking this player how their soul looks now, and the player too: some of a
     * Hollow's look (the jaw open as it devours, the mask cracked) is known only to the server.
     */
    public static void broadcastAppearance(ServerPlayer player, SoulAppearance appearance) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SoulAppearancePayload(player.getId(), appearance));
    }

    /** Tells one player how another player's soul looks, when they start seeing them. */
    public static void sendAppearance(ServerPlayer viewer, Entity target, SoulAppearance appearance) {
        PacketDistributor.sendToPlayer(viewer, new SoulAppearancePayload(target.getId(), appearance));
    }

    /**
     * Opens an NPC's dialogue for one player. See {@link OpenDialoguePayload}. Lists longer than the
     * payload carries are cut short here, since the codec would refuse them on the way out.
     */
    public static void openDialogue(ServerPlayer visitor, Entity npc, DialogueView view, List<Integer> required,
                                    List<NpcAction> unready, List<Component> notes) {
        PacketDistributor.sendToPlayer(visitor, new OpenDialoguePayload(npc.getId(), view,
                first(required, OpenDialoguePayload.MAX_REQUIRED), first(unready, OpenDialoguePayload.MAX_UNREADY),
                first(notes, OpenDialoguePayload.MAX_NOTES)));
    }

    /** At most the first {@code max} entries of a list. */
    private static <T> List<T> first(List<T> list, int max) {
        return list.size() <= max ? list : list.subList(0, max);
    }

    /** Sends the answer the player picked in an NPC's dialogue. */
    public static void requestNpcAction(int entityId, NpcAction action) {
        PacketDistributor.sendToServer(new NpcActionPayload(entityId, action));
    }

    /**
     * Tells a soul whom it just felt, to outline for this many ticks. See {@link SensedPayload};
     * past {@link Pesquisa#MAX_MARKS} the list is cut short here, as the codec would refuse it on the way out.
     */
    public static void sendSensed(ServerPlayer player, List<SensedPayload.Mark> marks, int ticks) {
        PacketDistributor.sendToPlayer(player, new SensedPayload(first(marks, Pesquisa.MAX_MARKS), ticks));
    }

    /** Sends a player the guide's page as it stands for them, cut short past what the payload carries. */
    public static void sendGuide(ServerPlayer player, List<GuideRow> rows) {
        PacketDistributor.sendToPlayer(player, new GuidePayload(first(rows, GuidePayload.MAX_ROWS)));
    }

    /** Asks the server what the guide's page says now. */
    public static void requestGuide() {
        PacketDistributor.sendToServer(GuideRequestPayload.INSTANCE);
    }

    /** Sends a player the page of fun things as it stands for it. */
    public static void sendFun(ServerPlayer player, List<FunBook.Row> rows) {
        PacketDistributor.sendToPlayer(player, new FunPagePayload(rows));
    }

    /** Asks the server how the page of fun things stands now. */
    public static void requestFun() {
        PacketDistributor.sendToServer(FunRequestPayload.INSTANCE);
    }

    /** Sends a player the Friends page as it stands for it, cut short past what the payload carries. */
    public static void sendFriendsPage(ServerPlayer player, List<FriendsPage.Row> rows, boolean leads) {
        PacketDistributor.sendToPlayer(player, new FriendsPagePayload(first(rows, FriendsPage.MAX_ROWS), leads));
    }

    /** Sends a player the page of its squad, and opens it there if asked to. */
    public static void sendSquadPage(ServerPlayer player, SquadPage.Board board, boolean opens) {
        PacketDistributor.sendToPlayer(player, new SquadPagePayload(board, opens));
    }

    /** Tells the server what was pressed on the page of the player's squad. */
    public static void requestSquadAct(SquadPage.Act act) {
        PacketDistributor.sendToServer(new SquadActPayload(act));
    }

    /** Tells the server the name and the flag the player gives its squad. */
    public static void requestSquadMade(SquadLook look) {
        PacketDistributor.sendToServer(new SquadMakePayload(look));
    }

    /** Tells a player how the squad looks that this player made, or that there is none. */
    public static void sendSquadLook(ServerPlayer player, UUID owner, Optional<Squad> squad) {
        PacketDistributor.sendToPlayer(player, new SquadLookPayload(owner, squad));
    }

    /** Tells everybody in the game what badges this player wears. */
    public static void sendSquadWorn(MinecraftServer server, UUID who, Badges.Worn worn) {
        server.getPlayerList().getPlayers().forEach(player -> sendSquadWorn(player, who, worn));
    }

    /** Tells one player what badges another wears. */
    public static void sendSquadWorn(ServerPlayer player, UUID who, Badges.Worn worn) {
        PacketDistributor.sendToPlayer(player, new SquadWornPayload(who, worn));
    }

    /** Tells the server where the player wants to wear its squad's badges. */
    public static void requestSquadWear(int where) {
        PacketDistributor.sendToServer(new SquadWearPayload(where));
    }

    public static void requestSquadStyle(FlagStyle style) {
        PacketDistributor.sendToServer(new SquadStylePayload(style));
    }

    /** Asks the server how the squads of these players look. */
    public static void requestSquadLooks(List<UUID> owners) {
        PacketDistributor.sendToServer(new SquadWantPayload(owners));
    }

    /** Tells a player how its friends in the game are. */
    public static void sendMates(ServerPlayer player, List<FriendsPage.Mate> mates) {
        PacketDistributor.sendToPlayer(player, new MatesPayload(first(mates, FriendsPage.MAX_ROWS)));
    }

    /** Tells the server what was pressed on the Friends page, and about whom. */
    public static void requestFriendsAct(FriendsPage.Act act, UUID about) {
        PacketDistributor.sendToServer(new FriendsActPayload(act, about));
    }

    /** Sends a player the Trophies page as it stands for it, and what came of its last press. */
    public static void sendTrophies(ServerPlayer player, List<TrophyPage.Stand> stands, TrophyPage.Answer answer) {
        PacketDistributor.sendToPlayer(player, new TrophyPagePayload(stands, answer));
    }

    /** Tells the server what was pressed on the Trophies page, and about which. */
    public static void requestTrophyAct(TrophyPage.Act act, Trophy about) {
        PacketDistributor.sendToServer(new TrophyActPayload(act, about));
    }

    /** Sends a player the Hollow arena's page as it stands for it, to open or to put right, and why what it last asked for was not done. */
    public static void sendArena(ServerPlayer player, ArenaPage.Board board, boolean open, @Nullable Component answer) {
        PacketDistributor.sendToPlayer(player, new ArenaPagePayload(board, open, Optional.ofNullable(answer)));
    }

    /** Tells the server what was pressed on the Hollow arena's page, with the wave to begin with or the friend to join. */
    public static void requestArenaAct(ArenaPage.Act act, int wave, UUID friend) {
        PacketDistributor.sendToServer(new ArenaActPayload(act, wave, friend));
    }

    /** Sends a player the races' page as it stands for it, to open or to put right, and why what it last asked for was not done. */
    public static void sendRacePage(ServerPlayer player, RacePage.Board board, boolean open, @Nullable Component answer) {
        PacketDistributor.sendToPlayer(player, new RacePagePayload(board, open, Optional.ofNullable(answer)));
    }

    /** Tells the server what was pressed on the races' page, with the track to race on or the friend to join. */
    public static void requestRaceAct(RacePage.Act act, RaceTrack track, UUID friend) {
        PacketDistributor.sendToServer(new RaceActPayload(act, track, friend));
    }

    /** Tells a player how the race it is in stands, or with null that it is in none. */
    public static void sendRace(ServerPlayer player, @Nullable RaceView view) {
        PacketDistributor.sendToPlayer(player, new RacePayload(Optional.ofNullable(view)));
    }

    /** Sends a player the page of hide-and-seek as it stands for it, to open or to put right, and why what it last asked for was not done. */
    public static void sendHidePage(ServerPlayer player, HidePage.Board board, boolean open, @Nullable Component answer) {
        PacketDistributor.sendToPlayer(player, new HidePagePayload(board, open, Optional.ofNullable(answer)));
    }

    /** Tells the server what was pressed on the page of hide-and-seek, with the playground and what one wants to be there, or the friend to join. */
    public static void requestHideAct(HidePage.Act act, HidePlace place, HideWish wish, UUID friend) {
        PacketDistributor.sendToServer(new HideActPayload(act, place, wish, friend));
    }

    /** Tells a player how the game of hide-and-seek it is in stands, or with null that it is in none. */
    public static void sendHide(ServerPlayer player, @Nullable HideView view) {
        PacketDistributor.sendToPlayer(player, new HidePayload(Optional.ofNullable(view)));
    }

    /** Tells a player on which town it snows, and since when, or with null that it snows on none. */
    public static void sendSnow(ServerPlayer player, @Nullable SnowGround.Fall fall) {
        PacketDistributor.sendToPlayer(player, new SnowPayload(Optional.ofNullable(fall)));
    }

    /** Tells the server how far this client's player has rolled a big ball of snow. */
    public static void sendRoll(int ball, double x, double z) {
        PacketDistributor.sendToServer(new RollPayload(ball, x, z));
    }

    /** Tells a player who is on which side of the snowball fight, and whether it has begun. */
    public static void sendSnowSides(ServerPlayer player, Map<UUID, SnowSide> sides, boolean begun) {
        PacketDistributor.sendToPlayer(player, new SnowSidesPayload(sides, begun));
    }

    /** Sends a player the page of snow days as it stands for it, to open or to put right, and why what it last asked for was not done. */
    public static void sendSnowPage(ServerPlayer player, SnowPage.Board board, boolean open, @Nullable Component answer) {
        PacketDistributor.sendToPlayer(player, new SnowPagePayload(board, open, Optional.ofNullable(answer)));
    }

    /** Tells the server what was pressed on the page of snow days. */
    public static void requestSnowAct(SnowPage.Act act) {
        PacketDistributor.sendToServer(new SnowActPayload(act));
    }

    /** Puts snow in the face of a player a snowball has hit. */
    public static void sendSplat(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SplatPayload());
    }

    /** Sends a player the tournaments' page as it stands for it, to open or to put right, and why what it last asked for was not done. */
    public static void sendTournamentPage(ServerPlayer player, TournamentPage.Board board, boolean open, @Nullable Component answer) {
        PacketDistributor.sendToPlayer(player, new TournamentPagePayload(board, open, Optional.ofNullable(answer)));
    }

    /** Tells the server what was pressed on the tournaments' page, with the cup to play for or the friend to join. */
    public static void requestTournamentAct(TournamentPage.Act act, Cup cup, UUID friend) {
        PacketDistributor.sendToServer(new TournamentActPayload(act, cup, friend));
    }

    /** Tells a player how the tournament it is in stands, or with null that it is in none. */
    public static void sendTournament(ServerPlayer player, @Nullable TournamentView view) {
        PacketDistributor.sendToPlayer(player, new TournamentPayload(Optional.ofNullable(view)));
    }

    /** Tells a player how the treasure hunt it is in stands, or with null that it is in none, and which little treasure it has just dug up, if any. */
    public static void sendHunt(ServerPlayer player, @Nullable HuntView view, @Nullable Curio found) {
        PacketDistributor.sendToPlayer(player, new HuntPayload(Optional.ofNullable(view), Optional.ofNullable(found)));
    }

    /** Sends a player the page of the treasure hunts as it stands for it, to open or to put right, and why what it last asked for was not done. */
    public static void sendHuntPage(ServerPlayer player, HuntPage.Board board, boolean open, @Nullable Component answer) {
        PacketDistributor.sendToPlayer(player, new HuntPagePayload(board, open, Optional.ofNullable(answer)));
    }

    /** Tells the server what was pressed on the page of the treasure hunts, with the friend to go along with. */
    public static void requestHuntAct(HuntPage.Act act, UUID friend) {
        PacketDistributor.sendToServer(new HuntActPayload(act, friend));
    }

    /** Tells a player what there is to do in the story adventure it is in, or with null that it is in none. */
    public static void sendStory(ServerPlayer player, @Nullable StoryView view) {
        PacketDistributor.sendToPlayer(player, new StoryPayload(Optional.ofNullable(view)));
    }

    /** Has somebody of the story adventure say this to a player; with no lines, that one has said enough. */
    public static void sendStoryTalk(ServerPlayer player, int id, List<StoryLine> lines) {
        PacketDistributor.sendToPlayer(player, new StoryTalkPayload(id, lines));
    }

    /** Tells a player that a chapter of the story adventure is over, and what it may do now. */
    public static void sendStoryEnd(ServerPlayer player, StoryEnd end) {
        PacketDistributor.sendToPlayer(player, new StoryEndPayload(end));
    }

    /** Tells the server that what was said under this number is read. */
    public static void requestStoryRead(int id) {
        PacketDistributor.sendToServer(new StoryReadPayload(id));
    }

    /** Sends a player the page of the story adventure as it stands, and why what it asked for last was not done. */
    public static void sendStoryPage(ServerPlayer player, StoryPage.Board board, @Nullable Component answer) {
        PacketDistributor.sendToPlayer(player, new StoryPagePayload(board, Optional.ofNullable(answer)));
    }

    /** Client side: asks for something on the page of the story adventure, for a chapter by its place or a friend by its id where that needs one. */
    public static void requestStoryAct(StoryPage.Act act, int chapter, UUID friend) {
        PacketDistributor.sendToServer(new StoryActPayload(act, chapter, friend));
    }

    /** Tells all who see this player, and itself, what pose it strikes now or what it dances, or that it has stopped. */
    public static void broadcastEmote(ServerPlayer player, Optional<Emote> emote) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new EmotePayload(player.getId(), emote, player.level().getGameTime()));
    }

    /** Tells all who see this Quincy, and itself, that it holds its own bow drawn for so many ticks. */
    public static void broadcastBowOut(ServerPlayer player, int ticks) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new BowOutPayload(player.getId(), ticks));
    }

    /** Tells one player what another does, when it starts seeing it. */
    public static void sendEmote(ServerPlayer viewer, ServerPlayer target, Emotes.Doing doing) {
        PacketDistributor.sendToPlayer(viewer, new EmotePayload(target.getId(), Optional.of(doing.emote()), doing.since()));
    }

    /** Tells the server to strike this pose or dance this, or with none, to stop. */
    public static void requestEmote(Optional<Emote> emote) {
        PacketDistributor.sendToServer(new EmoteActPayload(emote));
    }

    /** Tells the server to do what this player does, with it. */
    public static void requestEmoteJoin(int entityId) {
        PacketDistributor.sendToServer(new EmoteJoinPayload(entityId));
    }

    /** Opens a player's page of poses and dances. */
    public static void openEmotes(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, OpenEmotesPayload.INSTANCE);
    }

    /** Has this player look through its camera. */
    public static void openCamera(ServerPlayer player, int have, int most) {
        PacketDistributor.sendToPlayer(player, new OpenCameraPayload(have, most));
    }

    /** Tells the server that the camera clicks, or, above 0, that it counts down and is at this. */
    public static void tellCamera(int count) {
        PacketDistributor.sendToServer(new CameraSoundPayload(count));
    }

    /** Asks the server to keep this picture, which {@link io.github.masteryoga1.bleach.camera.PictureCode} has written, under this name. */
    public static void requestPictureKept(byte[] picture, String name) {
        PacketDistributor.sendToServer(new PictureTakePayload(picture, name));
    }

    /** Asks for what this picture shows. */
    public static void requestPicture(UUID picture) {
        PacketDistributor.sendToServer(new PictureWantPayload(picture));
    }

    /** Sends a player what this picture shows; no bytes if there is no such picture. */
    public static void sendPicture(ServerPlayer player, UUID picture, byte[] bytes) {
        PacketDistributor.sendToPlayer(player, new PicturePayload(picture, bytes));
    }

    /** Asks for something in the album, for this picture. */
    public static void requestAlbumAct(AlbumPage.Act act, UUID picture) {
        PacketDistributor.sendToServer(new AlbumActPayload(act, picture));
    }

    /** Sends a player its album, and opens it there if asked to. */
    public static void sendAlbum(ServerPlayer player, AlbumPage.Board board, boolean opens) {
        PacketDistributor.sendToPlayer(player, new AlbumPagePayload(board, opens));
    }

    /** Sends a player the page of a printed picture, and opens it there if asked to. */
    public static void sendPrint(ServerPlayer player, PrintPage.Board board, boolean opens) {
        PacketDistributor.sendToPlayer(player, new PrintPagePayload(board, opens));
    }

    /** Asks for something on the page of the printed picture there ({@link PrintPage.Board#where}). */
    public static void requestPrintAct(int where, PrintPage.Act act) {
        PacketDistributor.sendToServer(new PrintActPayload(where, act));
    }

    /** Sends a player the looks it has kept, for the page of the closet here, which it opens or not. */
    public static void sendCloset(ServerPlayer player, BlockPos closet, Outfits outfits, boolean open) {
        PacketDistributor.sendToPlayer(player, new ClosetPagePayload(closet, outfits, open));
    }

    /** Tells the server what was chosen at the closet here. */
    public static void requestClosetAct(BlockPos closet, Closet.Act act) {
        PacketDistributor.sendToServer(new ClosetActPayload(closet, act));
    }

    /** Sends a player what it can cook on a stove, to open its page or for the one open. */
    public static void sendKitchen(ServerPlayer player, Kitchen.Board board, boolean open) {
        PacketDistributor.sendToPlayer(player, new KitchenPagePayload(board, open));
    }

    /** Asks the server to cook this dish so many times on the stove here, or, for none, how things are. */
    public static void requestKitchenAct(BlockPos stove, Optional<ResourceLocation> recipe, int times) {
        PacketDistributor.sendToServer(new KitchenActPayload(stove, recipe, times));
    }

    /** Sends a player the Missions page as it stands for it. */
    public static void sendMissions(ServerPlayer player, MissionPage.Board board) {
        PacketDistributor.sendToPlayer(player, new MissionPagePayload(board));
    }

    /** Tells the server what was pressed on the Missions page, and about which. */
    public static void requestMissionAct(MissionPage.Act act, Mission about) {
        PacketDistributor.sendToServer(new MissionActPayload(act, about));
    }

    /** Sends a player the Little Friends page as it stands for it, and opens it there if it is to. */
    public static void sendPets(ServerPlayer player, PetPage.Board board, boolean opens) {
        PacketDistributor.sendToPlayer(player, new PetPagePayload(board, opens));
    }

    /** Tells the server that the player whistles for its beast. */
    public static void requestRide() {
        PacketDistributor.sendToServer(new RideKeyPayload());
    }

    /** Sends a player the page of its animals to ride as it stands for it, and opens it there if it is to. */
    public static void sendRides(ServerPlayer player, RidePage.Board board, boolean opens) {
        PacketDistributor.sendToPlayer(player, new RidePagePayload(board, opens));
    }

    /** Tells the server what was pressed on the page of the animals to ride, and about which. */
    public static void requestRideAct(RidePage.Act act, RideKind about, String name) {
        PacketDistributor.sendToServer(new RideActPayload(act, about, name));
    }

    /** Tells the server what this player made its Hollow up as; none, and it is to look as it did at first. */
    public static void requestOwnHollow(Optional<HollowDesign> design) {
        PacketDistributor.sendToServer(new OwnHollowPayload(design));
    }

    /** The same of its spirit bow. */
    public static void requestOwnBow(Optional<BowDesign> design) {
        PacketDistributor.sendToServer(new OwnBowPayload(design));
    }

    /** And of its Fullbring. */
    public static void requestOwnFullbring(Optional<FullbringDesign> design) {
        PacketDistributor.sendToServer(new OwnFullbringPayload(design));
    }

    /** Tells a player whether it has what it made up on this page, and why not. */
    static void answerOwnDesign(ServerPlayer player, String page, Optional<Component> no, boolean made) {
        PacketDistributor.sendToPlayer(player, new OwnDesignAnswerPayload(page, no, made));
    }

    /** Sends a player its fish book as it stands, and opens it there if it is to. */
    public static void sendFish(ServerPlayer player, FishPage.Board board, boolean opens) {
        PacketDistributor.sendToPlayer(player, new FishPagePayload(board, opens));
    }

    /** Shows a player the first of a kind it has caught. */
    public static void sendNewFish(ServerPlayer player, SpiritFish fish) {
        PacketDistributor.sendToPlayer(player, new NewFishPayload(fish));
    }

    /** Asks the server for the fish book. */
    public static void requestFish() {
        PacketDistributor.sendToServer(new FishLookPayload());
    }

    /** Tells the server what was pressed on the Little Friends page, and about which. */
    public static void requestPetAct(PetPage.Act act, PetKind about, String name) {
        PacketDistributor.sendToServer(new PetActPayload(act, about, name));
    }

    /** Tells the server the advanced art key was pressed. */
    public static void requestAdvancedArt() {
        PacketDistributor.sendToServer(AdvancedArtPayload.INSTANCE);
    }

    /** Tells the server the Sense key went down, or came up. */
    public static void requestSense(boolean down) {
        PacketDistributor.sendToServer(new SenseKeyPayload(down));
    }

    /** Tells a player whether their reishi footing holds, and at what height. */
    public static void sendFooting(ServerPlayer player, boolean active, int anchorY) {
        PacketDistributor.sendToPlayer(player, new ReishiFootingStatePayload(active, anchorY));
    }

    /** Asks the server for a flash step, steering this way. */
    public static void requestFlashStep(float forward, float left) {
        PacketDistributor.sendToServer(new FlashStepPayload(forward, left));
    }

    /** Asks the server for reishi footing. */
    public static void requestFooting(boolean viaJump) {
        PacketDistributor.sendToServer(new ReishiFootingPayload(viaJump));
    }

    /** Asks the server to toggle the reiatsu release. */
    public static void requestReiatsuToggle() {
        PacketDistributor.sendToServer(ToggleReiatsuPayload.INSTANCE);
    }

    /** Shows a player a page of the world inside their blade. See {@link OpenJinzenPayload}. */
    public static void openJinzen(ServerPlayer player, int session, JinzenPage page) {
        PacketDistributor.sendToPlayer(player, new OpenJinzenPayload(session, page));
        JinzenLogic.offer(player, SoulLogic.get(player), session, player.level().getGameTime()).ifPresent(offer -> offerSword(player, session, offer));
    }

    /** Tells a player whose Jinzen page is open what it may do about a sword of its own making. */
    public static void offerSword(ServerPlayer player, int session, SwordOffer offer) {
        PacketDistributor.sendToPlayer(player, new SwordOfferPayload(session, offer));
    }

    /** Asks the server for something about a sword of one's own making. */
    public static void requestSword(int session, SwordOffer.Act act, SwordDesign design) {
        PacketDistributor.sendToServer(new SwordActPayload(session, act, design));
    }

    /** Sends the soul's answer to a step of its spirit's test. */
    public static void answerJinzen(int session, int step, int value) {
        PacketDistributor.sendToServer(new JinzenAnswerPayload(session, step, value));
    }

    /** Tells the server a zanpakutō key was pressed or let go. */
    public static void requestZanpakutoKey(ZanpakutoKey key) {
        PacketDistributor.sendToServer(new ZanpakutoKeyPayload(key));
    }

    /** Asks a player whether Quincy blood runs in them. See {@link OpenBloodlinePayload}. */
    public static void openBloodline(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, OpenBloodlinePayload.INSTANCE);
    }

    /** Sends the player's answer to the bloodline question. */
    public static void requestBloodline(BloodlineChoice choice) {
        PacketDistributor.sendToServer(new BloodlineChoicePayload(choice));
    }

    /** Tells the server a Quincy key was pressed. */
    public static void requestQuincyKey(QuincyKey key) {
        PacketDistributor.sendToServer(new QuincyKeyPayload(key));
    }

    /**
     * Tells the server the Devour key went down (with the creature under the crosshair, or -1) or came up, or
     * the Cero key went down or came up, or a gathering Cero should fizzle (the target is then -1).
     */
    public static void requestHollowKey(HollowKey key, int target) {
        PacketDistributor.sendToServer(new HollowKeyPayload(key, target));
    }

    /**
     * Tells the server the Kidō key went down (to cast the chosen spell, or to choose the next one while sneaking) or
     * came up, or that a screen opened while it was held. Only the Kidō page names a spell; the key sends none.
     */
    public static void requestKidoKey(KidoKeyPayload.KidoKey key, Optional<ResourceLocation> spell) {
        PacketDistributor.sendToServer(new KidoKeyPayload(key, spell));
    }

    /** Tells the server the Gate key went down or came up, or that a screen opened while it was held. */
    public static void requestGateKey(GateKeyPayload.GateKey key) {
        PacketDistributor.sendToServer(new GateKeyPayload(key));
    }
}
