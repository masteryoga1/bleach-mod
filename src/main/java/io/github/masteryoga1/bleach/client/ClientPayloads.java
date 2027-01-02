package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.camera.PrintPage;
import io.github.masteryoga1.bleach.entity.DialogueNpc;
import io.github.masteryoga1.bleach.network.AlbumPagePayload;
import io.github.masteryoga1.bleach.network.ArenaPagePayload;
import io.github.masteryoga1.bleach.network.ClosetPagePayload;
import io.github.masteryoga1.bleach.network.BowOutPayload;
import io.github.masteryoga1.bleach.network.EmotePayload;
import io.github.masteryoga1.bleach.network.FireworkPayload;
import io.github.masteryoga1.bleach.network.FishPagePayload;
import io.github.masteryoga1.bleach.network.FriendsPagePayload;
import io.github.masteryoga1.bleach.network.FunPagePayload;
import io.github.masteryoga1.bleach.network.GuidePayload;
import io.github.masteryoga1.bleach.network.KitchenPagePayload;
import io.github.masteryoga1.bleach.network.MatesPayload;
import io.github.masteryoga1.bleach.network.MissionPagePayload;
import io.github.masteryoga1.bleach.network.OpenCameraPayload;
import io.github.masteryoga1.bleach.network.OpenDialoguePayload;
import io.github.masteryoga1.bleach.network.OpenJinzenPayload;
import io.github.masteryoga1.bleach.network.SnowPagePayload;
import io.github.masteryoga1.bleach.network.SnowPayload;
import io.github.masteryoga1.bleach.network.StoryPagePayload;
import io.github.masteryoga1.bleach.network.SwordOfferPayload;
import io.github.masteryoga1.bleach.network.OwnDesignAnswerPayload;
import io.github.masteryoga1.bleach.network.PetPagePayload;
import io.github.masteryoga1.bleach.network.PicturePayload;
import io.github.masteryoga1.bleach.network.SquadLookPayload;
import io.github.masteryoga1.bleach.network.SquadPagePayload;
import io.github.masteryoga1.bleach.network.HuntPagePayload;
import io.github.masteryoga1.bleach.network.HuntPayload;
import io.github.masteryoga1.bleach.network.NewFishPayload;
import io.github.masteryoga1.bleach.network.HidePagePayload;
import io.github.masteryoga1.bleach.network.HidePayload;
import io.github.masteryoga1.bleach.network.RacePagePayload;
import io.github.masteryoga1.bleach.network.RacePayload;
import io.github.masteryoga1.bleach.network.RidePagePayload;
import io.github.masteryoga1.bleach.network.SensedPayload;
import io.github.masteryoga1.bleach.network.SquadWornPayload;
import io.github.masteryoga1.bleach.network.StoryEndPayload;
import io.github.masteryoga1.bleach.network.StoryPayload;
import io.github.masteryoga1.bleach.network.StoryTalkPayload;
import io.github.masteryoga1.bleach.network.TournamentPagePayload;
import io.github.masteryoga1.bleach.network.TournamentPayload;
import io.github.masteryoga1.bleach.network.TrophyPagePayload;
import io.github.masteryoga1.bleach.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Client halves of payload handlers that need client-only classes. Common code may call these, but
 * only from handlers that run on the client; the signatures use common types only.
 */
public final class ClientPayloads {
    private ClientPayloads() {
    }

    /** Opens the dialogue with the NPC the payload names, if this client still knows it as one that talks. */
    public static void openDialogue(OpenDialoguePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(payload.entityId());
        if (entity instanceof LivingEntity living && entity instanceof DialogueNpc) {
            minecraft.setScreen(new NpcDialogueScreen(living, payload));
        }
    }

    /**
     * Opens Jinzen on the inner world, or turns the open Jinzen screen to the next page of the same
     * session. A page for a player who has already let go of the blade is a late reply to a Jinzen that
     * has ended, and opens nothing.
     */
    public static void openJinzen(OpenJinzenPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.player.isUsingItem()) {
            return;
        }
        if (minecraft.screen instanceof JinzenScreen screen && screen.session() == payload.session()) {
            screen.update(payload.page());
        } else {
            minecraft.setScreen(new JinzenScreen(payload.session(), payload.page()));
        }
    }

    /** Gives the page of the sitting, or the one a sword is drawn on in it, what it says about that sword. */
    public static void swordOffer(SwordOfferPayload payload) {
        if (Minecraft.getInstance().screen instanceof JinzenScreen screen && screen.session() == payload.session()) {
            screen.offer(payload.offer());
        } else if (Minecraft.getInstance().screen instanceof SwordScreen screen && screen.session() == payload.session()) {
            screen.update(payload.offer());
        }
    }

    /**
     * Asks the bloodline question. It waits for the world to finish loading and for any other screen
     * to close (see {@link QuincyClient}); asked again while it is already showing, it is not queued twice.
     */
    public static void openBloodline() {
        if (!(Minecraft.getInstance().screen instanceof BloodlineScreen)) {
            QuincyClient.bloodlinePending = true;
        }
    }

    /** Gives the guide's page, or the soul screen for its last lines, what it asked for, if it is still open. */
    public static void guide(GuidePayload payload) {
        if (Minecraft.getInstance().screen instanceof GuideScreen screen) {
            screen.update(payload.rows());
        } else if (Minecraft.getInstance().screen instanceof SoulStatsScreen screen) {
            screen.update(payload.rows());
        }
    }

    /** Gives the page of fun things how it stands, if it is still open. */
    public static void fun(FunPagePayload payload) {
        if (Minecraft.getInstance().screen instanceof FunScreen screen) {
            screen.update(payload.rows());
        }
    }

    /** Gives the Friends page how it stands, if it is still open. */
    public static void friends(FriendsPagePayload payload) {
        if (Minecraft.getInstance().screen instanceof FriendsScreen screen) {
            screen.update(payload.rows(), payload.leads());
        }
    }

    /** Gives the Trophies page how it stands, if it is still open. */
    public static void trophies(TrophyPagePayload payload) {
        if (Minecraft.getInstance().screen instanceof TrophyScreen screen) {
            screen.update(payload.stands(), payload.answer());
        }
    }

    /** Gives the Missions page how it stands, if it is still open. */
    public static void missions(MissionPagePayload payload) {
        if (Minecraft.getInstance().screen instanceof MissionScreen screen) {
            screen.update(payload.board());
        }
    }

    /** Opens the Little Friends page, or gives it how they are, if it is still open. */
    public static void pets(PetPagePayload payload) {
        if (!(Minecraft.getInstance().screen instanceof PetScreen) && payload.opens()) {
            Minecraft.getInstance().setScreen(new PetScreen(null));
        }
        if (Minecraft.getInstance().screen instanceof PetScreen screen) {
            screen.update(payload.board());
        }
    }

    /** Opens the page of the animals to ride, or gives it how they are, if it is still open. */
    public static void fish(FishPagePayload payload) {
        if (!(Minecraft.getInstance().screen instanceof FishScreen) && payload.opens()) {
            Minecraft.getInstance().setScreen(new FishScreen(null));
        }
        if (Minecraft.getInstance().screen instanceof FishScreen screen) {
            screen.update(payload.board());
        }
    }

    public static void newFish(NewFishPayload payload) {
        Minecraft.getInstance().gameRenderer.displayItemActivation(ModItems.SPIRIT_FISH.get(payload.fish()).toStack());
    }

    public static void rides(RidePagePayload payload) {
        if (!(Minecraft.getInstance().screen instanceof RideScreen) && payload.opens()) {
            Minecraft.getInstance().setScreen(new RideScreen(null));
        }
        if (Minecraft.getInstance().screen instanceof RideScreen screen) {
            screen.update(payload.board());
        }
    }

    /** Whether what was made up is the soul's now, for the page that asked, if it is still open. */
    public static void ownDesign(OwnDesignAnswerPayload payload) {
        if (Minecraft.getInstance().screen instanceof DesignScreen<?> screen && screen.page.equals(payload.page())) {
            screen.answer(payload.no(), payload.made());
        }
    }

    /** Opens the Hollow arena's page, or gives it how it stands, if it is still open. */
    public static void arena(ArenaPagePayload payload) {
        if (Minecraft.getInstance().screen instanceof ArenaScreen screen) {
            screen.update(payload.board(), payload.answer().orElse(null));
        } else if (payload.open()) {
            Minecraft.getInstance().setScreen(new ArenaScreen(payload.board()));
        }
    }

    /** Opens the page of the closet this player stands by, or gives it the looks it has kept, if it is still open. */
    public static void closet(ClosetPagePayload payload) {
        if (payload.open()) {
            Minecraft.getInstance().setScreen(new ClosetScreen(payload.closet(), payload.outfits()));
        } else if (Minecraft.getInstance().screen instanceof ClosetScreen screen) {
            screen.update(payload.outfits());
        }
    }

    /** Opens the page of the stove this player stands by, or tells the one open how things are. */
    public static void kitchen(KitchenPagePayload payload) {
        if (Minecraft.getInstance().screen instanceof KitchenScreen screen) {
            screen.update(payload.board());
        } else if (payload.open() && !payload.board().cards().isEmpty()) {
            Minecraft.getInstance().setScreen(new KitchenScreen(payload.board()));
        }
    }

    /** Opens the page of the player's squad, or gives it how it stands, if it is still open, or its flag is being painted. */
    public static void squadPage(SquadPagePayload payload) {
        if (Minecraft.getInstance().screen instanceof SquadScreen screen) {
            screen.update(payload.board());
        } else if (payload.opens()) {
            Minecraft.getInstance().setScreen(new SquadScreen(null, payload.board()));
        }
    }

    /** What badges a player wears. */
    public static void squadWorn(SquadWornPayload payload) {
        SquadBook.wears(payload.player(), payload.worn());
    }

    /** How a squad looks whose flag is seen here. */
    public static void squadLook(SquadLookPayload payload) {
        SquadBook.put(payload.owner(), payload.squad());
    }

    /** Opens the page of hide-and-seek, or gives it how it stands, if it is still open. */
    public static void hidePage(HidePagePayload payload) {
        if (Minecraft.getInstance().screen instanceof HideScreen screen) {
            screen.update(payload.board(), payload.answer().orElse(null));
        } else if (payload.open()) {
            Minecraft.getInstance().setScreen(new HideScreen(payload.board()));
        }
    }

    /** Opens the page of snow days, or gives it how it stands, if it is still open. */
    public static void snowPage(SnowPagePayload payload) {
        if (Minecraft.getInstance().screen instanceof SnowScreen screen) {
            screen.update(payload.board(), payload.answer().orElse(null));
        } else if (payload.open()) {
            Minecraft.getInstance().setScreen(new SnowScreen(payload.board()));
        }
    }

    /** Opens the races' page, or gives it how it stands, if it is still open. */
    public static void racePage(RacePagePayload payload) {
        if (Minecraft.getInstance().screen instanceof RaceScreen screen) {
            screen.update(payload.board(), payload.answer().orElse(null));
        } else if (payload.open()) {
            Minecraft.getInstance().setScreen(new RaceScreen(payload.board()));
        }
    }

    /** Tells the clock and the rings how the race stands this player is in, if it is in one. */
    public static void race(RacePayload payload) {
        RaceHud.set(payload.view().orElse(null));
    }

    /** On which town it snows, and since when. */
    public static void snow(SnowPayload payload) {
        SnowCover.set(payload.fall().orElse(null));
    }

    /** A snowball has hit this player. */
    public static void splat() {
        SnowSplats.add();
    }

    /** Tells the screen how the game of hide-and-seek stands this player is in, if it is in one. */
    public static void hide(HidePayload payload) {
        HideHud.set(payload.view().orElse(null));
    }

    /** Opens the tournaments' page, or gives it how it stands, if it is still open. */
    public static void tournamentPage(TournamentPagePayload payload) {
        if (Minecraft.getInstance().screen instanceof TournamentScreen screen) {
            screen.update(payload.board(), payload.answer().orElse(null));
        } else if (payload.open()) {
            Minecraft.getInstance().setScreen(new TournamentScreen(payload.board()));
        }
    }

    /** Tells the bracket how the tournament stands this player is in, if it is in one. */
    public static void tournament(TournamentPayload payload) {
        TournamentHud.set(payload.view().orElse(null));
    }

    /** Tells the map how the hunt stands this player is in, if it is in one, and holds up what it has dug up. */
    public static void hunt(HuntPayload payload) {
        HuntHud.set(payload.view().orElse(null));
        payload.found().ifPresent(curio -> Minecraft.getInstance().gameRenderer.displayItemActivation(ModItems.CURIOS.get(curio).toStack()));
    }

    /** What there is to do in the story adventure, and what somebody says there, and the end of a chapter. */
    public static void story(StoryPayload payload) {
        StoryHud.set(payload.view().orElse(null));
    }

    /** Only for the page that asked for it: none is opened by this. */
    public static void storyPage(StoryPagePayload payload) {
        if (Minecraft.getInstance().screen instanceof StoryScreen screen) {
            screen.update(payload.board(), payload.answer().orElse(null));
        }
    }

    public static void storyEnd(StoryEndPayload payload) {
        StoryEndScreen.comes(payload.end());
    }

    public static void storyTalk(StoryTalkPayload payload) {
        StoryTalkScreen.says(payload.id(), payload.lines());
    }

    /** Opens the page of the treasure hunts, or gives it how it stands, if it is still open. */
    public static void huntPage(HuntPagePayload payload) {
        if (Minecraft.getInstance().screen instanceof HuntScreen screen) {
            screen.update(payload.board(), payload.answer().orElse(null));
        } else if (payload.open()) {
            Minecraft.getInstance().setScreen(new HuntScreen(payload.board()));
        }
    }

    /** Sends a rocket up. */
    public static void firework(FireworkPayload payload) {
        FireworkSky.launch(payload);
    }

    /** How this player's friends are, for the corner of the screen. */
    public static void mates(MatesPayload payload) {
        MatesHud.set(payload.mates());
    }

    /** Outlines the souls this player just felt, in place of the last (see {@link SenseKeys#marked}). */
    public static void sensed(SensedPayload payload) {
        SenseKeys.mark(payload);
    }

    /** What a player in sight does, or this client's own. */
    public static void emote(EmotePayload payload) {
        if (Minecraft.getInstance().level instanceof ClientLevel level && level.getEntity(payload.entityId()) instanceof Player player) {
            ClientEmotes.set(player, payload.emote(), payload.since());
        }
    }

    /** A Quincy in sight draws the bow it made itself, or this client's own does. */
    public static void bowOut(BowOutPayload payload) {
        OwnBowArt.out(payload.entityId(), payload.ticks());
    }

    /** Opens the page of poses and dances. */
    public static void openEmotes() {
        Minecraft.getInstance().setScreen(new EmoteScreen(null));
    }

    /** Looks through the camera. */
    public static void openCamera(OpenCameraPayload payload) {
        CameraView.know(payload.have(), payload.most());
        Minecraft.getInstance().setScreen(new CameraScreen());
    }

    /** What a picture shows that was asked for. */
    public static void picture(PicturePayload payload) {
        PictureBook.put(payload.picture(), payload.bytes());
    }

    /** Opens the page of a printed picture, or gives it how it stands, if it is open. */
    public static void print(PrintPage.Board board, boolean opens) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof PrintScreen screen) {
            screen.update(board);
        } else if (opens && minecraft.screen == null) {
            minecraft.setScreen(new PrintScreen(board));
        }
    }

    /** Opens the player's album, or gives it how it stands, if it is open; the page of a picture just taken is told if it can't be kept. */
    public static void album(AlbumPagePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        CameraView.know(payload.board().photos().size(), payload.board().most());
        boolean told = CameraView.tellLeft(payload.board());
        if (minecraft.screen instanceof AlbumScreen screen) {
            screen.update(payload.board());
        } else if (told) {
            return;
        } else if (payload.opens()) {
            if (minecraft.screen instanceof PictureScreen screen) {
                payload.board().shown().ifPresent(screen::kept);
            }
            minecraft.setScreen(new AlbumScreen(minecraft.screen instanceof PictureScreen ? new CameraScreen() : null, payload.board()));
        } else if (minecraft.screen instanceof PictureScreen screen) {
            payload.board().said().ifPresent(screen::refused);
        }
    }
}
