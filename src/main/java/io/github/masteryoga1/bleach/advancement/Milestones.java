package io.github.masteryoga1.bleach.advancement;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.item.ArrancarUniformItem;
import io.github.masteryoga1.bleach.item.QuincyGarbItem;
import io.github.masteryoga1.bleach.item.ShihakushoItem;
import io.github.masteryoga1.bleach.quincy.QuincyStage;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.BankaiMastery;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.HuntRecord;
import io.github.masteryoga1.bleach.soul.QuincyArts;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.QuincyTeaching;
import io.github.masteryoga1.bleach.soul.SanreiProgress;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.ZanpakutoBond;
import io.github.masteryoga1.bleach.squad.SquadStars;
import io.github.masteryoga1.bleach.story.Chapter;
import java.util.List;
import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/** The milestone names advancements can ask for, and the checks that grant them. */
public final class Milestones {
    /** Any of the four Zankensoki arts at level 5. */
    public static final String TRAINED = "trained";
    /** 100 maximum reiryoku. */
    public static final String RISING_REIATSU = "rising_reiatsu";
    /** Released reiatsu weighed down a weaker creature. Granted when it happens, not by {@link #check}. */
    public static final String CRUSHING_PRESSURE = "crushing_pressure";
    /** Down to the last links of the Chain of Fate. */
    public static final String ENCROACHMENT = "encroachment";
    /** Studying at the Academy. */
    public static final String ENROLLED = "enrolled";
    /** A living Human holding a Shinigami's power. */
    public static final String SUBSTITUTE = "substitute";
    /** Wearing the full Shihakushō. */
    public static final String SHIHAKUSHO = "shihakusho";
    /** Passed the Academy's exams. Granted when it happens, as are the three below. */
    public static final String GRADUATED = "graduated";
    /** Sent a Plus on. */
    public static final String KONSO = "konso";
    /** Flash stepped. */
    public static final String SHUNPO = "shunpo";
    /** Left an image behind with Utsusemi. */
    public static final String UTSUSEMI = "utsusemi";
    /** Stepped behind a foe with Senka. */
    public static final String SENKA = "senka";
    /** Called up Shunkō. */
    public static final String SHUNKO = "shunko";
    /** Stood on hardened reishi in mid-air. */
    public static final String REISHI_FOOTING = "reishi_footing";
    /** Holding a seat in a division of the Gotei 13, or a post. */
    public static final String SEATED = "seated";
    /** Holding the Third Seat of a division, or a post, which stands above it. */
    public static final String THIRD_SEAT = "third_seat";
    /** Holding a post: a division's lieutenant, or its captain. */
    public static final String LIEUTENANT = "lieutenant";
    /** Holding a division's captaincy. */
    public static final String CAPTAIN = "captain";
    /** Saw a Garganta open. Granted when it happens, as are the three below. */
    public static final String GARGANTA = "garganta";
    /** Lived through the first Hollow, Fishbone D. */
    public static final String FIRST_HOLLOW = "first_hollow";
    /** Struck a Hollow's mask. */
    public static final String MASK_STRIKE = "mask_strike";
    /** Purified Fishbone D. */
    public static final String FISHBONE_D = "fishbone_d";
    /** Purified a Hollow with a zanpakutō. Granted when it happens and by {@link #check}. */
    public static final String PURIFIED = "purified";
    /** Sent ten Pluses on. */
    public static final String SOUL_BURIAL = "soul_burial";
    /** Sat in Jinzen until the world inside the blade opened. */
    public static final String JINZEN = "jinzen";
    /** Bonded with an Asauchi until its voice came through clearly. */
    public static final String ASAUCHI_BOND = "asauchi_bond";
    /** Passed the spirit's test and learned the zanpakutō's name. */
    public static final String ZANPAKUTO_NAME = "zanpakuto_name";
    /** Released a zanpakutō for the first time. */
    public static final String SHIKAI = "shikai";
    /** Loosed enough Getsuga Tenshō that Zangetsu named the technique. */
    public static final String GETSUGA_TENSHO = "getsuga_tensho";
    /** Released a Bankai. Granted when it happens, with no catch-up, as nothing saved says it ever was. */
    public static final String BANKAI = "bankai";
    /** Called an art out of a mastered Bankai. Granted when it happens, as Bankai is. */
    public static final String BANKAI_ART = "bankai_art";
    /** Came to the last stage of its Bankai's mastery. */
    public static final String BANKAI_MASTERED = "bankai_mastered";
    /** Awakened the Quincy power: Quincy tier 1. */
    public static final String QUINCY = "quincy";
    /** Struck a spirit with a Heilig Pfeil. Granted when it happens, as are the four below. */
    public static final String HEILIG_PFEIL = "heilig_pfeil";
    /** Rode a current of reishi with Hirenkyaku. */
    public static final String HIRENKYAKU = "hirenkyaku";
    /** Awakened a Fullbring. */
    public static final String FULLBRING = "fullbring";
    /** Drew out the soul of its cherished object. Granted when it happens, not by {@link #check}. */
    public static final String FULLBRING_RELEASE = "fullbring_release";
    /** Got into a gigai. */
    public static final String GIGAI = "gigai";
    /** Was given a Substitute's badge. */
    public static final String SUBSTITUTE_BADGE = "substitute_badge";
    /** Left its own living body. */
    public static final String OUT_OF_BODY = "out_of_body";
    /** Pushed off the soul of the ground with Bringer Light. */
    public static final String BRINGER_LIGHT = "bringer_light";
    /** Reached Complete Fullbring. */
    public static final String COMPLETE_FULLBRING = "complete_fullbring";
    /** Called on Blut Vene. */
    public static final String BLUT_VENE = "blut_vene";
    /** Called on Blut Arterie. */
    public static final String BLUT_ARTERIE = "blut_arterie";
    /** Let Hollow poison reach halfway. */
    public static final String HOLLOW_POISON = "hollow_poison";
    /** Wearing the full Quincy garb. */
    public static final String QUINCY_GARB = "quincy_garb";
    /** Reached the third Quincy tier, the highest. */
    public static final String LAST_QUINCY = "last_quincy";
    /** Put on the Sanrei Glove (and still counted once it has been torn off). */
    public static final String SANREI_GLOVE = "sanrei_glove";
    /** Trained in the Sanrei Glove on enough days to master it. */
    public static final String SANREI_MASTERED = "sanrei_mastered";
    /** Tore the mastered glove off and burned the power out in Letzt Stil (and counted ever after). */
    public static final String LETZT_STIL = "letzt_stil";
    /** Won the sealed power back as Ginrei Kojaku. */
    public static final String RESTORED = "restored";
    /** Cast a spell from a Gintō. Granted when it happens, as are the five below. */
    public static final String GINTO = "ginto";
    /** Rained a volley of arrows from Ginrei Kojaku. */
    public static final String LICHT_REGEN = "licht_regen";
    /** Formed a Seele Schneider's blade. */
    public static final String SEELE_SCHNEIDER = "seele_schneider";
    /** Set off five Seele Schneider with Sprenger. */
    public static final String SPRENGER = "sprenger";
    /** Took the full Quincy form. */
    public static final String VOLLSTANDIG = "vollstandig";
    /** Bent the reishi around them to their will with Sklaverei. */
    public static final String SKLAVEREI = "sklaverei";
    /** Drank of the emperor's cup, and had a letter carved into the soul; called on it; and mastered one. */
    public static final String SCHRIFT = "schrift", SCHRIFT_CALLED = "schrift_called", SCHRIFT_MASTERED = "schrift_mastered";
    /** Crushed a Hollow Bait, or had a site opened by command. Granted when it happens, as are the three below. */
    public static final String HOLLOW_BAIT = "hollow_bait";
    /** Was hunted at a bait when the sky above it cracked, and saw it through. */
    public static final String SKY_CRACKED = "sky_cracked";
    /** Saw a bait through to the cracked sky, with ten Hollows come and no Plus devoured. */
    public static final String BAIT_NO_LOSS = "bait_no_loss";
    /** Beat the young Quincy Hunter at his contest. */
    public static final String RIVAL_BESTED = "rival_bested";
    /** Talked with the Quincy Elder. Granted when it happens and by {@link #check}, as is the one below. */
    public static final String ELDER_MET = "elder_met";
    /** Learned Ransōtengai in the Elder's trial. */
    public static final String RANSOTENGAI = "ransotengai";
    /** Wearing the Wandenreich coat, trousers and boots. */
    public static final String WANDENREICH = "wandenreich";
    /** Devoured a soul as a Hollow. Granted when it happens and by {@link #check}, as is the one below. */
    public static final String DEVOURED = "devoured";
    /** Devoured a Hollow, mob or player. */
    public static final String CANNIBAL = "cannibal";
    /** Has grown a body part from the Hollows it devoured. */
    public static final String MUTATED = "mutated";
    /** Struck a foe with the leap of an Adjuchas or a Vasto Lorde. Granted when it happens, as is the one below. */
    public static final String POUNCE = "pounce";
    /** Grew its flesh back at once, as only a Menos that keeps its mask can. */
    public static final String REGROWTH = "regrowth";
    /** Called on the power of a kind of Hollow it has eaten enough of. Granted when it happens. */
    public static final String GIFT = "gift";
    /** Made a common Hollow kneel and follow it. Granted when it happens. */
    public static final String PACK = "pack";
    /** Won the crown of Hueco Mundo, and fired its Cero ({@link io.github.masteryoga1.bleach.soul.HollowCrown}). */
    public static final String CROWN = "crown", CERO_ASTADO = "cero_astado";
    /** Holds {@link HollowPlayerLogic#SOULS_WITHIN} devoured souls. */
    public static final String SOULS_WITHIN = "souls_within";
    /** A Hollow cleansed back into a soul, by the Academy's instructor or a Shinigami's blade. Granted when it happens. */
    public static final String CLEANSED = "cleansed";
    /**
     * Bested a Menos Grande: killed, purified or devoured a Gillian or Adjuchas, or drove a Gillian back into the sky.
     * Granted when it happens.
     */
    public static final String MENOS_GRANDE = "menos_grande";
    /** Cut down a sinner, whom the Gate of Hell rises to take. Granted at the killing blow, beside {@link #PURIFIED}. */
    public static final String HELL_GATE = "hell_gate";
    /** Felled a Kushanada, a warden of Hell. Granted when it happens (HellDeeds). */
    public static final String KUSHANADA = "kushanada";
    /** Went out of Hell by its own Gate, the toll paid. Granted when it happens (HellTravel). */
    public static final String HELL_LEFT = "hell_left";
    /** Felled a Togabito in Hell or anywhere. Granted when it happens (HellDeeds). */
    public static final String TOGABITO = "togabito";
    /** Felled a Soldat, a foot soldier of the Wandenreich. Granted when it happens (WarDeeds). */
    public static final String SOLDAT = "soldat";
    /** Stood out an invasion of the Wandenreich to its last wave. Granted as it is won (Invasion). */
    public static final String INVASION = "invasion";
    /** Had a stolen Bankai back, whichever way. Granted when it happens (Medallion). */
    public static final String BANKAI_BACK = "bankai_back";
    /** Felled Bazz-B of the Sternritter. Granted when it happens (WarDeeds). */
    public static final String BAZZ_B = "bazz_b";
    /** Felled Bambietta Basterbine of the Sternritter. Granted when it happens (WarDeeds). */
    public static final String BAMBIETTA = "bambietta";
    /** Felled Äs Nödt of the Sternritter. Granted when it happens (WarDeeds). */
    public static final String AS_NODT = "as_nodt";
    /** Felled Mask De Masculine of the Sternritter. Granted when it happens (WarDeeds). */
    public static final String MASK_DE_MASCULINE = "mask_de_masculine";
    /** Felled Candice Catnipp of the Sternritter. Granted when it happens (WarDeeds). */
    public static final String CANDICE = "candice";
    /** Felled Askin Nakk Le Vaar of the Sternritter. Granted when it happens (WarDeeds). */
    public static final String ASKIN = "askin";
    /** Felled Gremmy Thoumeaux of the Sternritter. Granted when it happens (WarDeeds). */
    public static final String GREMMY = "gremmy";
    /** Felled Lille Barro of the emperor's guard. Granted when it happens (WarDeeds). */
    public static final String LILLE_BARRO = "lille_barro";
    /** Felled Pernida Parnkgjas of the emperor's guard. Granted when it happens (WarDeeds). */
    public static final String PERNIDA = "pernida";
    /** Felled Gerard Valkyrie of the emperor's guard, for good. Granted when it happens (WarDeeds). */
    public static final String GERARD = "gerard";
    /** Felled Jugram Haschwalth, the emperor's right hand. Granted when it happens (WarDeeds). */
    public static final String HASCHWALTH = "haschwalth";
    /** Shut the eyes of The Almighty with still silver. Granted when it happens (Yhwach). */
    public static final String STILL_SILVER = "still_silver";
    /** Fought Yhwach, the emperor, to his end. Granted when it happens (WarDeeds). */
    public static final String YHWACH = "yhwach";
    /** Ate at Kirio Hikifune's table in the Soul King Palace. Granted when it happens (RoyalGifts), as are the two below. */
    public static final String FEAST = "feast";
    /** Had its zanpakutō reforged by Ōetsu Nimaiya. */
    public static final String REFORGED = "reforged";
    /** Had its garb woven anew by Senjumaru Shutara. */
    public static final String WOVEN = "woven";
    /** Beat one of the Royal Guard in a bout, and all five of them. */
    public static final String ROYAL_BOUT = "royal_bout", ROYAL_BOUTS = "royal_bouts";
    /** Talked with one who leads a division, in person. Granted when it happens (Captain). */
    public static final String CAPTAIN_MET = "captain_met";
    /** Beat one of them in their training hall, six, the twelve, and the Captain-Commander. Granted when it happens (CaptainGame). */
    public static final String CAPTAIN_SPAR = "captain_spar", CAPTAINS_SIX = "captains_six", CAPTAINS_TWELVE = "captains_twelve",
            CAPTAIN_COMMANDER = "captain_commander";
    /** Was taught the first of the great Kidō by Tessai, and the last. Granted when it happens (KidoLessons). */
    public static final String GREAT_KIDO = "great_kido", GREAT_KIDO_ALL = "great_kido_all";
    /** Cast a Hadō or Bakudō, and one with its whole incantation. Granted when it happens (KidoEvents). */
    public static final String KIDO = "kido", KIDO_CHANT = "kido_chant";
    /** Mended another with Kaidō. Granted when it happens (KidoHeal). */
    public static final String KAIDO = "kaido";
    /** Talked with one of the Visored in their hideout. Granted when it happens (VisoredMember). */
    public static final String VISORED_MET = "visored_met";
    /** Beat one of them on the stage under it, all seven whom Shinji leads, and him. Granted when it happens (VisoredGame). */
    public static final String VISORED_SPAR = "visored_spar", VISORED_SEVEN = "visored_seven", VISORED_SHINJI = "visored_shinji";
    /** Came onto a team with a friend. Granted when it happens (FriendsEvents). */
    public static final String FRIENDS = "friends";
    /** A trophy put up somewhere. */
    public static final String TROPHY = "trophy";
    /** Gave a piece of its clothes a look of its own. Granted when it happens (Closet). */
    public static final String CLOSET = "closet";
    /** Made up a sword of its own. Granted when it happens. */
    public static final String OWN_SWORD = "own_sword";
    public static final String OWN_HOLLOW = "own_hollow", OWN_BOW = "own_bow", OWN_FULLBRING = "own_fullbring";
    /** Made friends with a little spirit, had the last heart of one, and has one of every kind. Granted when it happens (Pets). */
    public static final String PET = "pet", PET_BEST = "pet_best", PET_ALL = "pet_all";
    /** Made friends with a beast to ride, has one that runs as fast as it ever will, and has one of every kind. Granted when it happens (Rides). */
    public static final String RIDE = "ride", RIDE_BEST = "ride_best", RIDE_ALL = "ride_all";
    /** Cooked a dish, one extra yummy, and every one. Granted as it is done (Kitchen). */
    public static final String COOK = "cook", COOK_YUMMY = "cook_yummy", COOK_ALL = "cook_all", COOK_SHARED = "cook_shared";
    /** Picked a ripe plant of a garden, and had all there is to have in one. Granted as it is done (Garden). */
    public static final String GARDEN = "garden", GARDEN_ALL = "garden_all";
    /** Caught a spirit fish, one out of Hueco Mundo's sand, a king of them, and one of every kind. Granted as it is caught (Fishing). */
    public static final String FISH = "fish", FISH_SAND = "fish_sand", FISH_KING = "fish_king", FISH_ALL = "fish_all";
    /** Put a spirit fish in a tank. Granted as it is done (FishTankBlock). */
    public static final String FISH_TANK = "fish_tank";
    /** Sent a firework up. Granted as it is lit (FireworkTubeBlock). */
    public static final String FIREWORK = "firework";
    /** Came to the festival in Karakura Town, and saw its great fireworks. Granted when it happens (Festival). */
    public static final String FESTIVAL = "festival", FESTIVAL_FINALE = "festival_finale";
    /** Played one of its games; and won the most tickets there are at the one named after this. Granted as a round ends (FestivalRound). */
    public static final String FESTIVAL_GAME = "festival_game", FESTIVAL_BEST = "festival_best_";
    /** The advancement for the most tickets at each of them, which has a trophy. */
    public static final String FESTIVAL_CHAMPION = "festival_champion";
    /** Came to Karakura Town while it snowed there, and hit somebody with a snowball. Granted when it happens (SnowDay, SnowPlay). */
    public static final String SNOW_DAY = "snow_day", SNOWBALL = "snowball";
    /** Made a snowman with a face, two arms and something to wear, alone or with others. Granted as it gets the last of it (Snowman). */
    public static final String SNOWMAN = "snowman";
    /** Rode a sled down the town's hill through the finish, and through all its flags as well. Granted as it gets there (Sled). */
    public static final String SLED = "sled", SLED_FLAGS = "sled_flags";
    /** Won a snowball fight by the town's river, and hit the others ten times in one. Granted as it ends, and at the tenth (SnowBattle). */
    public static final String SNOW_FIGHT = "snow_fight", SNOW_FIGHT_TEN = "snow_fight_ten";
    /** A mission done, all of a day's, and as many as {@link io.github.masteryoga1.bleach.soul.Missions#MASTERED}. Granted as one is. */
    public static final String MISSION = "mission", MISSION_DAY = "mission_day", MISSION_MASTER = "mission_master";
    /** Fought a practice duel with another player, and beat one. Granted when it happens (Duel). */
    public static final String DUEL = "duel", DUEL_WON = "duel_won";
    /** Beat a wave of the Hollow arena, and one with friends beside it. Granted when it happens (WaveArena). */
    public static final String ARENA = "arena", ARENA_FRIENDS = "arena_friends";
    /** Its tenth wave, its twentieth and its thirtieth, given once home. */
    public static final List<String> ARENA_TENS = List.of("arena_ten", "arena_twenty", "arena_thirty");
    /** Won a match of a tournament, and was in one with friends; and each of its cups. Given once home (Tournament). */
    public static final String TOURNAMENT = "tournament", TOURNAMENT_FRIENDS = "tournament_friends";
    public static final List<String> TOURNAMENT_CUPS = List.of("tournament_bronze", "tournament_silver", "tournament_gold");
    /** Played hide-and-seek to the end, and with friends; was never found, and found all; and had all the stars. Given once home (HideGame). */
    public static final String HIDE = "hide", HIDE_FRIENDS = "hide_friends", HIDE_UNSEEN = "hide_unseen", HIDE_FOUND = "hide_found", HIDE_STARS = "hide_stars";
    /** Ran a ring race to its end, and one with others in it; a gold medal on one track, and on all. Given once home (Race). */
    public static final String RACE = "race", RACE_FRIENDS = "race_friends", RACE_GOLD = "race_gold", RACE_GOLD_ALL = "race_gold_all";
    /** Dug up a treasure; with friends in the hunt; with no help; and had all the little treasures there are (Hunts). */
    public static final String HUNT = "hunt", HUNT_FRIENDS = "hunt_friends", HUNT_CLEVER = "hunt_clever", HUNT_ALL = "hunt_all";
    /** Has been through a chapter of the story adventure to its end, each time (Stories). */
    public static String story(Chapter chapter) {
        return "story_" + chapter.key();
    }

    /** Struck a pose or danced, and danced with another. Granted when it happens (Emotes). */
    public static final String EMOTE = "emote", DANCE_FRIENDS = "dance_friends";
    /** A picture taken with a camera, and one with another player close by. */
    public static final String PICTURE = "picture", PICTURE_FRIENDS = "picture_friends", PICTURE_WALL = "picture_wall";
    /** Made a squad, and put up a squad's flag. */
    public static final String SQUAD = "squad", SQUAD_FLAG = "squad_flag", SQUAD_STARS = "squad_stars";
    /** Those that are won where a player has all it came with back afterwards, and where it wins no other. A picture stays in its album. */
    public static final Set<String> OF_THE_STAGES = Set.of(DUEL, DUEL_WON, ARENA, ARENA_FRIENDS, PICTURE, PICTURE_FRIENDS);
    /** Came to Karakura Town, and kept its people safe from Hollows. Granted when it happens (KarakuraEvents, TownTrouble). */
    public static final String KARAKURA = "karakura", KARAKURA_GUARD = "karakura_guard", KARAKURA_STORIES = "karakura_stories";
    /** Talked with one of Xcution. Granted when it happens (XcutionMember). */
    public static final String XCUTION = "xcution";
    /** Beat one of Xcution in Yukio's game. Granted when it happens (XcutionGame). */
    public static final String XCUTION_GAME = "xcution_game";
    /** Beat all of Xcution there but the two who lead them. */
    public static final String XCUTION_FIVE = "xcution_five";
    /** Beat Tsukishima there, and Ginjō. */
    public static final String XCUTION_TSUKISHIMA = "xcution_tsukishima", XCUTION_GINJO = "xcution_ginjo";
    /** A Fullbringer called on a share of the Fullbring of one it beat there; and mastered one. */
    public static final String SHARE = "share", SHARE_MASTERED = "share_mastered";
    /** Stood before the Soul King, and was regarded by him. */
    public static final String SOUL_KING = "soul_king", REGARDED = "regarded";
    /** Brought a Shrieker down: killed or purified one by a blow of one's own. Granted when it happens. */
    public static final String SHRIEKER = "shrieker";
    /** Brought Grand Fisher down: killed or purified it by a blow of one's own. Granted when it happens. */
    public static final String GRAND_FISHER = "grand_fisher";
    /** Brought a Vasto Lorde down: killed, purified or devoured one by a blow of one's own. Granted when it happens. */
    public static final String VASTO_LORDE_FALLEN = "vasto_lorde_fallen";
    /** Brought Runuganga down: a blow of one's own slew or purified him while water soaked him. Granted when it happens. */
    public static final String RUNUGANGA = "runuganga";
    /** Beat Grimmjow: a blow of one's own took his health since he was last whole, and he fell. Granted at his fall. */
    public static final String GRIMMJOW = "grimmjow";
    /** Beat Aaroniero, as {@link #GRIMMJOW} is beaten. Granted at his fall. */
    public static final String AARONIERO = "aaroniero";
    /** Beat Szayelaporro, as {@link #GRIMMJOW} is beaten. Granted at his fall. */
    public static final String SZAYELAPORRO = "szayelaporro";
    /** Beat Zommari, as {@link #GRIMMJOW} is beaten. Granted at his fall. */
    public static final String ZOMMARI = "zommari";
    /** Beat Nnoitra, as {@link #GRIMMJOW} is beaten. Granted at his fall. */
    public static final String NNOITRA = "nnoitra";
    /** Beat Ulquiorra, as {@link #GRIMMJOW} is beaten. Granted at his fall. */
    public static final String ULQUIORRA = "ulquiorra";
    /** Beat Yammy, as {@link #GRIMMJOW} is beaten. Granted at his fall. */
    public static final String YAMMY = "yammy";
    /** Beat Harribel, as {@link #GRIMMJOW} is beaten. Granted at her fall. */
    public static final String HARRIBEL = "harribel";
    /** Beat one of Harribel's Tres Bestias, as {@link #GRIMMJOW} is beaten. Granted at the fall. */
    public static final String TRES_BESTIAS = "tres_bestias";
    /** A blow of the player's own had landed on Rudbornn, the head of the Exequias, before he fell. */
    public static final String EXEQUIAS = "exequias";
    /** Healed under Orihime's shield in her cell. */
    public static final String ORIHIME = "orihime";
    /** Mended by Roka in the medical wing. */
    public static final String ROKA = "roka";
    /** A blow of the player's own had landed on Loly or Menoly before she fell. */
    public static final String CELL_WARDENS = "cell_wardens";
    /** Beat Wonderweiss, as {@link #GRIMMJOW} is beaten. Granted at his fall. */
    public static final String WONDERWEISS = "wonderweiss";
    /** Taken somewhere by the hallway in Gin's control room. */
    public static final String GIN_HALLWAY = "gin_hallway";
    /** Stood out the raid of Grimmjow's five Fracción to the last of them. Granted as it is won (GrimmjowRaid). */
    public static final String GRIMMJOW_RAID = "grimmjow_raid";
    /** A blow of the player's own had landed on one of Grimmjow's Fracción before he fell. */
    public static final String GRIMMJOW_FRACCION = "grimmjow_fraccion";
    /** A blow of the player's own had landed on one of Baraggan's Fracción before he fell. */
    public static final String BARAGGAN_FRACCION = "baraggan_fraccion";
    /** A blow of the player's own had landed on Ayon before it fell. */
    public static final String AYON = "ayon";
    /** Beat Baraggan, as {@link #GRIMMJOW} is beaten. Granted at his fall. */
    public static final String BARAGGAN = "baraggan";
    /** Beat Starrk, as {@link #GRIMMJOW} is beaten. Granted at his fall. */
    public static final String STARRK = "starrk";
    /** Beat Dordoni, as {@link #GRIMMJOW} is beaten. Granted at the fall. */
    public static final String DORDONI = "dordoni";
    /** Beat Cirucci, as {@link #GRIMMJOW} is beaten. Granted at the fall. */
    public static final String CIRUCCI = "cirucci";
    /** Beat Gantenbainne, as {@link #GRIMMJOW} is beaten. Granted at the fall. */
    public static final String GANTENBAINNE = "gantenbainne";
    /** Beat Luppi, as {@link #GRIMMJOW} is beaten. Granted at the fall. */
    public static final String LUPPI = "luppi";
    /** Won little Nel's Endless Tag. Granted when it happens (EndlessTag). */
    public static final String NEL = "nel";
    /** Nel grew up for the soul. Granted when it happens (NelCompany). */
    public static final String NELLIEL = "nelliel";
    /**
     * Became a Gillian by devouring. Granted when it happens and by {@link #check}, as are the two below,
     * which also count a form set by command or reached before a purification.
     */
    public static final String GILLIAN = "gillian";
    /** Rose from a Gillian to an Adjuchas. */
    public static final String ADJUCHAS = "adjuchas";
    /** Became a Vasto Lorde. */
    public static final String VASTO_LORDE = "vasto_lorde";
    /**
     * Became an Arrancar. It is the state's own milestone, which {@link #check} already grants under the state's
     * name; the constant only names it.
     */
    public static final String ARRANCAR = "arrancar";
    /** Called out an Arrancar's Resurrección. Granted when it happens. */
    public static final String RESURRECCION = "resurreccion";
    /** Used Sonído. Granted when it happens, as are the two below. */
    public static final String SONIDO = "sonido";
    /** Fired a Bala. */
    public static final String BALA = "bala";
    /** Felt another soul with the Sense key, or an Arrancar with its Pesquisa. Granted when it happens. */
    public static final String SENSED = "sensed";
    /** Sent out a Pesquisa. */
    public static final String PESQUISA = "pesquisa";
    /** Fired a Gran Rey Cero. Granted when it happens, as is the one below. */
    public static final String GRAN_REY_CERO = "gran_rey_cero";
    /** Called down Negación on a comrade, as a Gillian. */
    public static final String NEGACION = "negacion";
    /** Took a seat among the Espada. Granted when it happens (ArrancarRoster.keep), and caught up here from the record. */
    public static final String ESPADA = "espada";
    /** The second release has woken, for an Arrancar ({@link io.github.masteryoga1.bleach.soul.SegundaEtapa}). */
    public static final String SEGUNDA_ETAPA = "segunda_etapa";
    /** An Arrancar called on the power of an Espada's seat; and mastered one ({@link io.github.masteryoga1.bleach.soul.DeathAspect}). */
    public static final String ASPECT = "aspect", ASPECT_MASTERED = "aspect_mastered";
    /** As an Arrancar, wore the white jacket, hakama and zōri. */
    public static final String ARRANCAR_UNIFORM = "arrancar_uniform";
    /** Slew an Arrancar NPC. Granted when it happens (ArrancarNpcEvents), as is the one below. */
    public static final String ARRANCAR_SLAIN = "arrancar_slain";
    /** Saw a beaten Privaron Espada and its Fracción lifted away by Negación. */
    public static final String ARRANCAR_RECALLED = "arrancar_recalled";
    /** As an Espada, shut someone away in a Caja Negación. Granted when it happens (CajaNegacion), as is the one below. */
    public static final String CAJA_NEGACION = "caja_negacion";
    /** As an Espada, took a beaten Número as its Fracción (ArrancarNpcEvents). */
    public static final String FRACCION = "fraccion";
    /** A Hollow took root in the soul's wounds (VisoredLogic). */
    public static final String HOLLOWFIED = "hollowfied";
    /** Beat its inner Hollow and became a Visored. */
    public static final String VISORED = "visored";
    /** Put its beaten Hollow's mask on for the first time: Hollowfication as the Visored mean it (Ch. 253). */
    public static final String MASKED = "masked";
    /** Its inner Hollow seized its body in a fight, before or after the win. Granted when it happens (VisoredEvents). */
    public static final String TAKEN_OVER = "taken_over";
    /** Its Hollow came out whole at the edge of death. Granted when it happens (FullHollow), as is the one below. */
    public static final String FULL_HOLLOW = "full_hollow";
    /** Beat its Hollow whole, so that the whole form answers it. */
    public static final String FULL_HOLLOW_WON = "full_hollow_won";
    /** Roared in the whole form, and loosed Cero and Getsuga Tenshō as one (FullHollowArts). */
    public static final String FULL_HOLLOW_ROAR = "full_hollow_roar";
    public static final String CERO_CRECIENTE = "cero_creciente";
    /** Reached the end of a Dangai lane before the Kōtotsu caught it. Granted when it happens (DangaiEvents). */
    public static final String DANGAI = "dangai";
    // Each soul state is also a milestone under its own name: "plus", "hollow", "rukongai" and so on.

    private static final int TRAINED_LEVEL = 5;
    private static final float RISING_REIATSU_AMOUNT = 100.0F;
    private static final int SOUL_BURIAL_COUNT = 10;

    private Milestones() {
    }

    /** Grants every milestone the soul currently meets. Cheap: already-earned criteria are skipped. */
    public static void check(ServerPlayer player, SoulData data) {
        SoulMilestoneTrigger trigger = BleachTriggers.SOUL_MILESTONE.get();
        trigger.trigger(player, data.state().getSerializedName());
        for (Stat stat : Stat.values()) {
            if (stat != Stat.REIATSU_CONTROL && data.level(stat) >= TRAINED_LEVEL) {
                trigger.trigger(player, TRAINED);
                break;
            }
        }
        if (data.maxReiryoku() >= RISING_REIATSU_AMOUNT) {
            trigger.trigger(player, RISING_REIATSU);
        }
        if (SoulLogic.isEncroaching(data)) {
            trigger.trigger(player, ENCROACHMENT);
        }
        if (ShinigamiLogic.isStudent(data)) {
            trigger.trigger(player, ENROLLED);
        }
        if (ShinigamiLogic.isSubstitute(data)) {
            trigger.trigger(player, SUBSTITUTE);
        }
        // Read from the record, so a seat an operator gave counts too.
        int seat = data.shinigami().gotei().seat();
        if (seat > 0) {
            trigger.trigger(player, SEATED);
            if (seat <= ShinigamiProgress.Gotei.THIRD_SEAT) {
                trigger.trigger(player, THIRD_SEAT);
            }
            if (seat <= ShinigamiProgress.Gotei.LIEUTENANT) {
                trigger.trigger(player, LIEUTENANT);
            }
            if (seat == ShinigamiProgress.Gotei.CAPTAIN) {
                trigger.trigger(player, CAPTAIN);
            }
        }
        if (ShihakushoItem.isFullSet(player)) {
            trigger.trigger(player, SHIHAKUSHO);
        }
        HuntRecord hunt = data.hunt();
        if (hunt.purified() >= 1) {
            trigger.trigger(player, PURIFIED);
        }
        if (hunt.sentOn() >= SOUL_BURIAL_COUNT) {
            trigger.trigger(player, SOUL_BURIAL);
        }
        ZanpakutoBond bond = data.zanpakuto();
        if (bond.jinzens() > 0) {
            trigger.trigger(player, JINZEN);
        }
        if (bond.isFull()) {
            trigger.trigger(player, ASAUCHI_BOND);
        }
        if (bond.named()) {
            trigger.trigger(player, ZANPAKUTO_NAME);
        }
        if (bond.bankai().achieved() && BankaiMastery.stage(data) == BankaiMastery.STAGES) {
            trigger.trigger(player, BANKAI_MASTERED);
        }
        if (bond.firstReleaseDone()) {
            trigger.trigger(player, SHIKAI);
        }
        if (bond.getsugaNamed()) {
            trigger.trigger(player, GETSUGA_TENSHO);
        }
        int quincyTier = QuincyLogic.tier(data);
        if (quincyTier >= 1) {
            trigger.trigger(player, QUINCY);
        }
        if (quincyTier >= QuincyLogic.MAX_TIER) {
            trigger.trigger(player, LAST_QUINCY);
        }
        int fullbringTier = FullbringLogic.tier(data);
        if (fullbringTier >= FullbringLogic.AWAKENED) {
            trigger.trigger(player, FULLBRING);
        }
        if (fullbringTier >= FullbringLogic.COMPLETE) {
            trigger.trigger(player, COMPLETE_FULLBRING);
        }
        if (QuincyGarbItem.isFullSet(player)) {
            trigger.trigger(player, QUINCY_GARB);
        }
        if (QuincyGarbItem.isWandenreichSet(player)) {
            trigger.trigger(player, WANDENREICH);
        }
        if (ArrancarRank.of(data).kind() == ArrancarRank.Kind.ESPADA) {
            trigger.trigger(player, ESPADA);
        }
        if (ArrancarLogic.isArrancar(data) && ArrancarUniformItem.isFullSet(player)) {
            trigger.trigger(player, ARRANCAR_UNIFORM);
        }
        // Read from the record, so a Hollow rooted or beaten by command counts too.
        ShinigamiProgress.Visored visored = data.shinigami().visored();
        if (visored.rooted()) {
            trigger.trigger(player, HOLLOWFIED);
        }
        if (visored.subdued()) {
            trigger.trigger(player, VISORED);
        }
        // Stamped by the first mask put on and by every ending, so a mask worn before this check, or by command, counts.
        if (visored.subdued() && visored.maskChangedAt() != ShinigamiProgress.NEVER) {
            trigger.trigger(player, MASKED);
        }
        if (visored.full().stirred()) {
            trigger.trigger(player, FULL_HOLLOW);
        }
        if (visored.full().won()) {
            trigger.trigger(player, FULL_HOLLOW_WON);
        }
        // Read from the record, so a soul taught or met by command counts too.
        QuincyTeaching teaching = data.quincy().teaching();
        if (teaching.elderMet()) {
            trigger.trigger(player, ELDER_MET);
        }
        if (teaching.ransotengaiKnown()) {
            trigger.trigger(player, RANSOTENGAI);
        }
        QuincyArts arts = data.quincy().arts();
        SanreiProgress glove = arts.glove();
        // Every later stage comes through the glove, so it counts for a soul set past it by command too.
        if (glove.worn() || glove.mastered() || arts.stage() != QuincyStage.UNTOUCHED) {
            trigger.trigger(player, SANREI_GLOVE);
        }
        if (glove.mastered()) {
            trigger.trigger(player, SANREI_MASTERED);
        }
        if (arts.stage() != QuincyStage.UNTOUCHED) {
            trigger.trigger(player, LETZT_STIL);
        }
        if (arts.stage() == QuincyStage.RESTORED) {
            trigger.trigger(player, RESTORED);
        }
        // Read from the record, so souls set by command count too.
        HollowProgress hollow = data.hollow();
        if (hollow.meals() > 0) {
            trigger.trigger(player, DEVOURED);
        }
        if (hollow.totalHollows() > 0) {
            trigger.trigger(player, CANNIBAL);
        }
        if (!hollow.mutations().earned().isEmpty()) {
            trigger.trigger(player, MUTATED);
        }
        if (hollow.souls() >= HollowPlayerLogic.SOULS_WITHIN) {
            trigger.trigger(player, SOULS_WITHIN);
        }
        // The highest form ever reached, so a soul purified since still counts, or the form set by command, or
        // the form an Arrancar rose from.
        int form = Math.max(hollow.evolution().peakTier(),
                Math.max(HollowTier.of(data).tier(), ArrancarLogic.origin(data).tier()));
        if (form >= HollowTier.GILLIAN.tier()) {
            trigger.trigger(player, GILLIAN);
        }
        if (form >= HollowTier.ADJUCHAS.tier()) {
            trigger.trigger(player, ADJUCHAS);
        }
        if (form >= HollowTier.VASTO_LORDE.tier()) {
            trigger.trigger(player, VASTO_LORDE);
        }
    }

    public static void grant(ServerPlayer player, String milestone) {
        BleachTriggers.SOUL_MILESTONE.get().trigger(player, milestone);
        // Whoever had a part in a boss's fall is granted its milestone each time, and its squad wins stars by it.
        SquadStars.earn(player, SquadStars.ofBoss(milestone));
    }

    /** Whether it has the advancement of this name. */
    public static boolean has(ServerPlayer player, String advancement) {
        AdvancementHolder holder = player.server.getAdvancements().get(BleachMod.id(advancement));
        return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
    }
}
