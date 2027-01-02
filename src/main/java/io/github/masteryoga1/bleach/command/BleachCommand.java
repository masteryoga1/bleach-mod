package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.serialization.Codec;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Captain;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.entity.QuincyNpc;
import io.github.masteryoga1.bleach.entity.SpiritFloat;
import io.github.masteryoga1.bleach.entity.VisoredMember;
import io.github.masteryoga1.bleach.entity.XcutionMember;
import io.github.masteryoga1.bleach.fish.Fishing;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.item.HollowBaitItem;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.quincy.BlutMode;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import io.github.masteryoga1.bleach.quincy.GintoSpell;
import io.github.masteryoga1.bleach.quincy.QuincyStage;
import io.github.masteryoga1.bleach.quincy.Schrift;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.pet.Pet;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.pet.Pets;
import io.github.masteryoga1.bleach.pet.WildPets;
import io.github.masteryoga1.bleach.ride.Ride;
import io.github.masteryoga1.bleach.ride.RideKind;
import io.github.masteryoga1.bleach.ride.Rides;
import io.github.masteryoga1.bleach.ride.WildRides;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.ArrancarNpcEvents;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BaitEvents;
import io.github.masteryoga1.bleach.soul.BaitLogic;
import io.github.masteryoga1.bleach.soul.BaitSite;
import io.github.masteryoga1.bleach.soul.BaitSites;
import io.github.masteryoga1.bleach.soul.BankaiLogic;
import io.github.masteryoga1.bleach.soul.BankaiMastery;
import io.github.masteryoga1.bleach.soul.BankaiRecord;
import io.github.masteryoga1.bleach.soul.BankaiTrial;
import io.github.masteryoga1.bleach.soul.Boss;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.CaptainGame;
import io.github.masteryoga1.bleach.soul.DevourEvents;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.EmperorsCup;
import io.github.masteryoga1.bleach.soul.Exequias;
import io.github.masteryoga1.bleach.soul.FieldTrialEvents;
import io.github.masteryoga1.bleach.soul.AspectEvents;
import io.github.masteryoga1.bleach.soul.AspectLogic;
import io.github.masteryoga1.bleach.soul.AspectRecord;
import io.github.masteryoga1.bleach.soul.DeathAspect;
import io.github.masteryoga1.bleach.soul.EspadaRecord;
import io.github.masteryoga1.bleach.soul.FullHollow;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringShare;
import io.github.masteryoga1.bleach.soul.GargantaEvents;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.GranReyCero;
import io.github.masteryoga1.bleach.soul.GrimmjowRaid;
import io.github.masteryoga1.bleach.soul.HellTravel;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.HollowCero;
import io.github.masteryoga1.bleach.soul.HollowCrown;
import io.github.masteryoga1.bleach.soul.HollowGift;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.soul.HollowGifts;
import io.github.masteryoga1.bleach.soul.HollowMutation;
import io.github.masteryoga1.bleach.soul.HollowMutations;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.HuntRecord;
import io.github.masteryoga1.bleach.soul.Invasion;
import io.github.masteryoga1.bleach.soul.JinzenLogic;
import io.github.masteryoga1.bleach.soul.KidoEvents;
import io.github.masteryoga1.bleach.soul.KidoLessons;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.Materialisation;
import io.github.masteryoga1.bleach.soul.Medallion;
import io.github.masteryoga1.bleach.soul.MenosEvolution;
import io.github.masteryoga1.bleach.soul.NelBond;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.Missions;
import io.github.masteryoga1.bleach.soul.Orders;
import io.github.masteryoga1.bleach.soul.OwnBows;
import io.github.masteryoga1.bleach.soul.OwnFullbrings;
import io.github.masteryoga1.bleach.soul.OwnHollows;
import io.github.masteryoga1.bleach.soul.OwnSwords;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.QuincyArts;
import io.github.masteryoga1.bleach.soul.QuincyArtsEvents;
import io.github.masteryoga1.bleach.soul.QuincyArtsLogic;
import io.github.masteryoga1.bleach.soul.QuincyEvents;
import io.github.masteryoga1.bleach.soul.QuincyForms;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.QuincyNpcEvents;
import io.github.masteryoga1.bleach.soul.QuincyNpcLogic;
import io.github.masteryoga1.bleach.soul.QuincyProgress;
import io.github.masteryoga1.bleach.soul.QuincyRansotengai;
import io.github.masteryoga1.bleach.soul.QuincyTeaching;
import io.github.masteryoga1.bleach.soul.ReiokyuTravel;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SanreiProgress;
import io.github.masteryoga1.bleach.soul.SchattenTravel;
import io.github.masteryoga1.bleach.soul.SchriftLogic;
import io.github.masteryoga1.bleach.soul.SchriftRecord;
import io.github.masteryoga1.bleach.soul.SegundaEtapa;
import io.github.masteryoga1.bleach.soul.ShareEvents;
import io.github.masteryoga1.bleach.soul.ShareLogic;
import io.github.masteryoga1.bleach.soul.ShareRecord;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulEvents;
import io.github.masteryoga1.bleach.soul.SoulForm;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.TownFavours;
import io.github.masteryoga1.bleach.soul.TownStories;
import io.github.masteryoga1.bleach.soul.TownTrouble;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredGame;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.soul.VisoredMask;
import io.github.masteryoga1.bleach.soul.WahrweltTravel;
import io.github.masteryoga1.bleach.soul.WandenreichComing;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import io.github.masteryoga1.bleach.soul.ZanpakutoBond;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.soul.ZanpakutoLogic;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.github.masteryoga1.bleach.world.AcademyLocator;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.EndlessTag;
import io.github.masteryoga1.bleach.world.GameStage;
import io.github.masteryoga1.bleach.world.GateState;
import io.github.masteryoga1.bleach.world.NelCompany;
import io.github.masteryoga1.bleach.world.Rukongai;
import io.github.masteryoga1.bleach.zanpakuto.Nature;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoBlade;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoType;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.CompoundTagArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /bleach}: admin tools for testing and running servers.
 *
 * <pre>
 * /bleach info [player]
 * /bleach soul &lt;players&gt; &lt;state&gt;      (a Shinigami also gets their first tier; arrancar tears the mask, below)
 * /bleach enroll &lt;players&gt;           (Rukongai souls only)
 * /bleach trial &lt;players&gt;            (a student's field trial begins where it stands in the Human World)
 * /bleach reiryoku &lt;players&gt; &lt;max&gt; [current]
 * /bleach stat &lt;players&gt; &lt;stat&gt; &lt;level&gt;
 * /bleach tier &lt;players&gt; &lt;path&gt; &lt;tier&gt;   (on an Arrancar, hollow sets the form it rose from)
 * /bleach chain &lt;players&gt; &lt;seconds&gt;
 * /bleach reset &lt;players&gt;
 * /bleach academy                   (where the Academy stands in Soul Society; a click suggests the teleport there)
 * /bleach gate &lt;gate&gt; &lt;lift|drop|status&gt;   (hakutomon, kokuryomon, shoryumon or shuwaimon, from any world)
 * /bleach boss &lt;boss&gt; &lt;status|reset|summon [player]&gt;   (shrieker; summon skips the wait, never on Peaceful
 *                                    or with one about; reset lets it come now and forgets who beat it)
 * /bleach garganta &lt;players&gt; [kind|numero|privaron]   (a tear now; not on Peaceful)
 *                                    (kind: spider|hexapodus|hound|serpent|fishbone_d|gillian|adjuchas|shrieker)
 *                                    (numero: a lone Número; privaron: a Privaron Espada and its Fracción)
 * /bleach hell &lt;players&gt; &lt;enter|leave&gt;   (into Hell from any world, or out of it to the Human World, past
 *                                    the Gate of Hell)
 * /bleach schatten &lt;players&gt; &lt;enter|leave&gt;   (into the Schatten Bereich from any world, or out of it to where
 *                                    each came in)
 * /bleach palace &lt;players&gt; &lt;enter|leave&gt;   (up to the Soul King Palace from any world, or down from it to where
 *                                    each came up)
 * /bleach wahrwelt &lt;players&gt; &lt;enter|leave&gt;   (into Wahrwelt from any world, or out of it to where each came in)
 * /bleach karakura where|build   (where Karakura Town stands; or sets it down here, in a world that has none)
 * /bleach karakura goto &lt;players&gt;   (to the crossing in its middle)
 * /bleach karakura trouble &lt;players&gt;   (Hollows come to the town, for one who is there)
 * /bleach karakura calm   (and leave it)
 * /bleach karakura story &lt;players&gt; girl|boy|parakeet|show|menos|leave   (one of the town's little stories, or out of it)
 * /bleach karakura forget &lt;players&gt;   (all they had and did there: favours, parcels)
 * /bleach festival start|finale|stop   (begins the festival by the town's river now, or its great fireworks; or sends all home)
 * /bleach snow start|white|melt|stop   (it begins to snow on the town now; everything is white at once; the snow melts; it is gone)
 * /bleach mission &lt;players&gt; give &lt;mission&gt;|done|new   (sends each on a mission, ends the one it is on as done, or
 *                                    makes a new board for today)
 * /bleach pictures   (how many pictures cameras have taken in this world)
 * /bleach pictures remove   (the one in hand or looked at is gone, out of every album and off every wall)
 * /bleach pictures clear &lt;players&gt;   (so is every one in the album of these, whether they are in the game or not)
 * /bleach squads   (which squads players have made)
 * /bleach squads remove &lt;players&gt;   (theirs are no more, whether they are in the game or not)
 * /bleach pet &lt;players&gt; give|forget &lt;kind&gt;   (a little spirit for a friend, or no more)
 * /bleach pet &lt;players&gt; hearts &lt;kind&gt; &lt;1-5&gt;|hungry|gift|wild   (how fond one is; the one along is hungry, or has found
 *                                    something; a wild one comes)
 * /bleach xcution &lt;players&gt; play|beaten|unbeaten &lt;member&gt;   (a game of Yukio's against this one of Xcution, from
 *                                    anywhere; or whether it has been beaten, and nothing else)
 * /bleach xcution &lt;players&gt; leave   (out of his world, to where each was taken from)
 * /bleach wandenreich &lt;players&gt; &lt;invade|patrol|end&gt;   (an invasion or a patrol of the Wandenreich
 *     on each now, or the end of the invasion about it)
 * /bleach firsthollow &lt;players&gt; &lt;reset|skip|start&gt;   (the Fishbone D encounter)
 * /bleach hollow &lt;players&gt; satiety &lt;0..100&gt;   (soul hunger, started if it had not; Hollow players only)
 * /bleach hollow &lt;players&gt; souls &lt;0..100000&gt;   (the souls devoured, for any soul)
 * /bleach hollow &lt;players&gt; part &lt;part&gt; &lt;grow|wear|off|lose&gt;   (the body parts of devoured Hollows)
 * /bleach hollow &lt;players&gt; crown|uncrown   (makes a Vasto Lorde the king of Hueco Mundo, or takes its crown)
 * /bleach hollow &lt;players&gt; gift &lt;gift&gt; [0..1000]   (as if so many Hollows of its kind were eaten: ten give their power)
 * /bleach hollow &lt;players&gt; seat &lt;1..10&gt;   (that Espada's seat counts as once held, for an Arrancar; no rank changes)
 * /bleach hollow &lt;players&gt; aspect &lt;aspect&gt; [0..100]   (the power of an Espada's
 *     seat is won and taken up by an Arrancar, and how well it is mastered; it need not wait for the last call)
 * /bleach hollow &lt;players&gt; segunda &lt;wake|forget&gt;   (an Arrancar's second release wakes and is entered at once, or is
 *                                    as if it never had)
 * /bleach hollow &lt;players&gt; segunda fought &lt;0..1440&gt;   (minutes fought in Resurrección towards it)
 * /bleach hollow &lt;players&gt; reset   (the Hollow record starts over; a Hollow's hunger starts again on its next tick)
 *                                    (an Arrancar's failed tears and release cooldowns go too, but not its blade, its rank or its second release)
 * /bleach rank list   (every Arrancar on the server's roster, with its rank and maximum reiryoku)
 * /bleach rank &lt;players&gt; espada &lt;1..10&gt;   (one Arrancar, in an open seat; each is a named Espada's now)
 * /bleach rank &lt;players&gt; clear   (each is a Número again: any seat it won, was given or lost is forgotten)
 * /bleach gotei seat &lt;players&gt; &lt;division&gt; &lt;seat&gt;   (sixth or 6; a seat from 20 up to 3, or 0 for a member
 *                                    without one, or a post, 2 its lieutenant and 1 its captain, for one player, over
 *                                    whoever holds it; never the First's captain; Shinigami only)
 * /bleach gotei leave &lt;players&gt;   (each is out of its division, its post too, and nothing of its service is kept)
 * /bleach gotei list [division]   (who holds the posts, online or not; of one division, both its posts, held or not)
 * /bleach gotei vacate &lt;division&gt; &lt;lieutenant|captain&gt;   (its holder, online or not, is a Third Seat then)
 * /bleach gotei order &lt;players&gt; &lt;hunt|konso|marked|menos|hueco_mundo|duty|done|drop&gt;   (each member gets that
 *                                    order, over any it has, or the one it has ends, finished or taken back)
 * /bleach gotei bout &lt;player&gt; [stop]   (a bout with the nearest division's officer, within 16 blocks, or its end)
 * /bleach bait &lt;players&gt; &lt;start|stop|wave|finale|status&gt;   (start skips every refusal but the world and Peaceful, and counts as a crush)
 * /bleach bait list
 * /bleach npc &lt;players&gt; &lt;elder|hunter&gt;   (a visit now, with no gates, chance or cooldown)
 * /bleach zanpakuto &lt;players&gt; bond &lt;0..1000&gt;   (the Asauchi bond, with no gates or multiplier)
 * /bleach zanpakuto &lt;players&gt; affinity &lt;power|kido|constant_release&gt; &lt;0..10000&gt;   (the hidden leaning)
 * /bleach zanpakuto &lt;players&gt; affinity &lt;fang|poise|hornet|burden|spear|reap|height|brawl|guard|frost|still|tide|ash|spark|venom|pyre|mirror|gloom|retreat|melody|clinch&gt; &lt;0..10000&gt;   (ways)
 * /bleach zanpakuto &lt;players&gt; spirit &lt;id&gt;
 * /bleach zanpakuto &lt;players&gt; name    (as if the spirit's test was passed)
 * /bleach zanpakuto &lt;players&gt; seal    (a constant release can be released for the first time again)
 * /bleach zanpakuto &lt;players&gt; bankai &lt;grant|revoke&gt;   (as if the spirit was subjugated; revoke starts the
 *                                    road over)
 * /bleach kido &lt;players&gt; teach [spell]          (as if Tessai had taught it one of the great Kidō, or all of them)
 * /bleach kido &lt;players&gt; forget                 (all he taught it, and his task)
 * /bleach kido &lt;players&gt; task                   (the task he set it is done)
 * /bleach zanpakuto &lt;players&gt; bankai spirit   (draws the spirit out before its wielder)
 * /bleach zanpakuto &lt;players&gt; bankai trial    (begins the Bankai trial: a bout with the spirit, beaten to win)
 * /bleach zanpakuto &lt;players&gt; bankai mastery &lt;0..3&gt;   (how well a Bankai already reached is mastered)
 * /bleach zanpakuto &lt;players&gt; reset
 * /bleach visored &lt;players&gt; &lt;root|ready|duel|subdue|mask|unmask|takeover|reset&gt;
 *                                    (duel fights here, rooting as needed)
 * /bleach visored &lt;players&gt; train &lt;0..86400&gt;   (seconds the mask has been worn)
 * /bleach visored &lt;players&gt; shape &lt;shape&gt;   (the shape of its mask, one on included)
 * /bleach visored &lt;players&gt; spar|beaten|unbeaten &lt;member&gt;   (a fight with this one of the eight on their
 *                                    stage, from anywhere; or whether it has been beaten, and nothing else)
 * /bleach quincy &lt;players&gt; bloodline &lt;none|gemischt|echt&gt;   (as if chosen, with no word and no Cross)
 * /bleach quincy &lt;players&gt; training &lt;0..100000&gt;   (raises the tier to match, never lowers it)
 * /bleach quincy &lt;players&gt; reishi &lt;amount&gt;   (up to the soul's maximum)
 * /bleach quincy &lt;players&gt; poison &lt;0..100&gt;
 * /bleach quincy &lt;players&gt; blut &lt;off|vene|arterie&gt;   (skips the unlock, cost and poison checks; upkeep still applies)
 * /bleach quincy &lt;players&gt; glove &lt;none|worn|mastered&gt;   (none takes it away and starts its days over; worn and mastered need tier 3)
 * /bleach quincy &lt;players&gt; letzt &lt;start|seal|ready|restore|reset&gt;   (ready skips the sealed wait, restore every condition)
 * /bleach quincy &lt;players&gt; vollstandig &lt;on|off&gt;   (on skips the unlock, cost and cooldown; restored power only)
 * /bleach quincy &lt;players&gt; ginto &lt;gritz|wolke|heizen|sprenger&gt;   (the spell Gintō cast, known or not)
 * /bleach quincy &lt;players&gt; ransotengai &lt;learn|forget|start|stop&gt;   (start skips whether it is known and the wait after a collapse)
 * /bleach quincy &lt;players&gt; schrift &lt;none|antithesis|wind|power|glutton|zombie|love&gt; [0..100]   (the letter carved into the soul, and how well it is mastered)
 * /bleach quincy &lt;players&gt; lessons reset   (the Elder's lessons and visits start over; Ransōtengai stays known)
 * /bleach quincy &lt;players&gt; reset   (no Quincy power, and the bloodline is asked again)
 * </pre>
 *
 * <p>{@code /bleach soul … arrancar} makes an Arrancar, with its blade, from the Hollow form the player holds,
 * as if it had torn its own mask: anything below a Gillian (a plain Hollow, or a soul with no Hollow tier)
 * counts as Gillian-born. Setting any other state on an Arrancar ends its Resurrección first, and its blade
 * crumbles within a second.
 */
public final class BleachCommand {
    /** The most Quincy training the command sets. */
    private static final int MAX_TRAINING = 100000;
    /** The most souls devoured the command sets. */
    private static final int MAX_SOULS = 100000;
    /** The most seconds of mask time {@code /bleach visored … train} sets: a day, all of it counted. */
    private static final int MAX_TRAIN_SECONDS = 86_400;
    /** The {@code /bleach garganta} kinds that bring Arrancar: a lone Número, or a Privaron Espada and its Fracción. */
    private static final String NUMERO = "numero";
    private static final String PRIVARON = "privaron";
    private static final SuggestionProvider<CommandSourceStack> STATES = suggest(SoulState.values());
    private static final SuggestionProvider<CommandSourceStack> STATS = suggest(Stat.values());
    private static final SuggestionProvider<CommandSourceStack> DIVISIONS = suggest(Division.values());
    private static final SuggestionProvider<CommandSourceStack> PARTS = suggest(HollowMutation.values());
    private static final SuggestionProvider<CommandSourceStack> PATHS = suggest(PowerPath.values());
    /** What a Garganta can bring: the Hollow kinds that come by tear, and the Arrancar. */
    private static final SuggestionProvider<CommandSourceStack> GARGANTA_KINDS = (context, builder) ->
            SharedSuggestionProvider.suggest(Stream.concat(Arrays.stream(HollowKind.values()).filter(HollowKind::comesByTear)
                    .map(HollowKind::getSerializedName), Stream.of(NUMERO, PRIVARON)), builder);
    private static final SuggestionProvider<CommandSourceStack> LEANINGS = suggest(Stream.<StringRepresentable>concat(
            Arrays.stream(ZanpakutoType.values()), Arrays.stream(Nature.values())).toArray(StringRepresentable[]::new));
    private static final SuggestionProvider<CommandSourceStack> BLOODLINES = suggest(Bloodline.values());
    private static final SuggestionProvider<CommandSourceStack> BLUT_MODES = suggest(BlutMode.values());
    private static final SuggestionProvider<CommandSourceStack> GLOVE_SETTINGS = suggest(GloveSetting.values());
    private static final SuggestionProvider<CommandSourceStack> LETZT_ACTIONS = suggest(LetztAction.values());
    private static final SuggestionProvider<CommandSourceStack> VISORED_ACTIONS = suggest(VisoredAction.values());
    private static final SuggestionProvider<CommandSourceStack> VISORED_MASKS = suggest(VisoredMask.values());
    private static final SuggestionProvider<CommandSourceStack> TOGGLES = suggest(Toggle.values());
    private static final SuggestionProvider<CommandSourceStack> GINTO_SPELLS = suggest(GintoSpell.values());
    private static final SuggestionProvider<CommandSourceStack> BAIT_ACTIONS = suggest(BaitAction.values());
    private static final SuggestionProvider<CommandSourceStack> LETTERS = suggest(Schrift.values());
    private static final SuggestionProvider<CommandSourceStack> ASPECTS = suggest(DeathAspect.values());
    private static final SuggestionProvider<CommandSourceStack> GIFTS = suggest(HollowGift.values());
    private static final SuggestionProvider<CommandSourceStack> RANSOTENGAI_ACTIONS = suggest(RansotengaiAction.values());
    /** The great gates, by the names a command takes. */
    private static final SuggestionProvider<CommandSourceStack> GATES = (context, builder) ->
            SharedSuggestionProvider.suggest(GateState.NAMES, builder);
    /** The bosses the ledger lists, by the ids a command takes. */
    private static final SuggestionProvider<CommandSourceStack> BOSSES = (context, builder) ->
            SharedSuggestionProvider.suggest(BossLedger.bosses().stream().map(Boss::id), builder);
    /** The spirits the world loaded, read from the server's registry. */
    private static final SuggestionProvider<CommandSourceStack> SPIRITS = (context, builder) ->
            SharedSuggestionProvider.suggestResource(ZanpakutoSpirits.registry(context.getSource().getLevel())
                    .map(Registry::keySet).orElse(Set.of()), builder);

    private static final SuggestionProvider<CommandSourceStack> GREAT_KIDO = (context, builder) ->
            SharedSuggestionProvider.suggestResource(KidoSpell.registry(context.getSource().getLevel()).map(spells -> KidoLessons.all(spells)
                    .stream().map(spell -> spell.key().location()).toList()).orElse(List.of()), builder);

    private BleachCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        MissionsCommand.register(event.getDispatcher());
        PetsCommand.register(event.getDispatcher());
        RidesCommand.register(event.getDispatcher());
        FishCommand.register(event.getDispatcher());
        ArenaCommand.register(event.getDispatcher());
        RaceCommand.register(event.getDispatcher());
        HideCommand.register(event.getDispatcher());
        TournamentCommand.register(event.getDispatcher());
        TreasureCommand.register(event.getDispatcher());
        FestivalCommand.register(event.getDispatcher());
        SnowCommand.register(event.getDispatcher());
        EmoteCommand.register(event.getDispatcher());
        AlbumCommand.register(event.getDispatcher());
        SquadCommand.register(event.getDispatcher());
        StoryCommand.register(event.getDispatcher());
        event.getDispatcher().register(Commands.literal("bleach")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(AlbumCommand.pictures())
                .then(SquadCommand.squads())
                .then(Commands.literal("info")
                        .executes(context -> info(context.getSource(), context.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context -> info(context.getSource(),
                                        EntityArgument.getPlayer(context, "player")))))
                .then(Commands.literal("soul")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("state", StringArgumentType.word())
                                        .suggests(STATES)
                                        .executes(BleachCommand::setState))))
                .then(Commands.literal("enroll")
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(BleachCommand::enroll)))
                .then(Commands.literal("trial")
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(BleachCommand::trial)))
                .then(Commands.literal("reiryoku")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("max", FloatArgumentType.floatArg(0.0F))
                                        .executes(context -> setReiryoku(context, -1.0F))
                                        .then(Commands.argument("current", FloatArgumentType.floatArg(0.0F))
                                                .executes(context -> setReiryoku(context,
                                                        FloatArgumentType.getFloat(context, "current")))))))
                .then(Commands.literal("stat")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("stat", StringArgumentType.word())
                                        .suggests(STATS)
                                        .then(Commands.argument("level", IntegerArgumentType.integer(0))
                                                .executes(BleachCommand::setStat)))))
                .then(Commands.literal("tier")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("path", StringArgumentType.word())
                                        .suggests(PATHS)
                                        .then(Commands.argument("tier", IntegerArgumentType.integer(0, 100))
                                                .executes(BleachCommand::setTier)))))
                .then(Commands.literal("chain")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1))
                                        .executes(BleachCommand::setChain))))
                .then(Commands.literal("reset")
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(BleachCommand::reset)))
                .then(Commands.literal("academy")
                        .executes(context -> academy(context.getSource())))
                .then(Commands.literal("gate")
                        .then(Commands.argument("gate", StringArgumentType.word())
                                .suggests(GATES)
                                .then(Commands.literal("lift").executes(context -> gate(context, true, true)))
                                .then(Commands.literal("drop").executes(context -> gate(context, true, false)))
                                .then(Commands.literal("status").executes(context -> gate(context, false, false)))))
                .then(Commands.literal("boss")
                        .then(Commands.argument("boss", StringArgumentType.word())
                                .suggests(BOSSES)
                                .then(Commands.literal("status").executes(BleachCommand::bossStatus))
                                .then(Commands.literal("reset").executes(BleachCommand::bossReset))
                                .then(Commands.literal("summon")
                                        .executes(context -> bossSummon(context, context.getSource().getPlayer()))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(context -> bossSummon(context,
                                                        EntityArgument.getPlayer(context, "player")))))))
                .then(Commands.literal("garganta")
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(context -> garganta(context, null))
                                .then(Commands.argument("kind", StringArgumentType.word())
                                        .suggests(GARGANTA_KINDS)
                                        .executes(context -> garganta(context,
                                                StringArgumentType.getString(context, "kind"))))))
                .then(Commands.literal("hell")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("enter").executes(context -> hell(context, true)))
                                .then(Commands.literal("leave").executes(context -> hell(context, false)))))
                .then(Commands.literal("nel")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("meet").executes(context ->
                                        moved(context, "nel.meet", "nel.failed", player -> EndlessTag.come(player) != null)))
                                .then(Commands.literal("friend").executes(context -> nel(context, new NelBond(true, false))))
                                .then(Commands.literal("along").executes(context -> nel(context, new NelBond(true, true))))
                                .then(Commands.literal("grow").executes(context -> moved(context, "nel.grow", "nel.failed", NelCompany::growUp)))
                                .then(Commands.literal("forget").executes(context -> nel(context, NelBond.NONE)))))
                .then(Commands.literal("raid")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("begin").executes(context -> moved(context, "raid.begin", "raid.begin.failed",
                                        player -> GrimmjowRaid.begin(player, GrimmjowRaid.FIRST_TICKS) != null)))
                                .then(Commands.literal("end").executes(context -> moved(context, "raid.end", "raid.end.failed", player -> {
                                    GrimmjowRaid fought = GrimmjowRaid.at(player.serverLevel(), player.position(), GrimmjowRaid.REACH * 2.0);
                                    if (fought != null) {
                                        fought.end(false);
                                    }
                                    return fought != null;
                                })))))
                .then(Commands.literal("exequias")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("begin").executes(context -> moved(context, "exequias.begin", "exequias.begin.failed",
                                        player -> Exequias.begin(player, 60) != null)))
                                .then(Commands.literal("end").executes(context -> moved(context, "exequias.end", "exequias.end.failed", player -> {
                                    Exequias hunt = Exequias.of(player);
                                    if (hunt != null) {
                                        hunt.end();
                                    }
                                    return hunt != null;
                                })))))
                .then(Commands.literal("schatten")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("enter").executes(context -> schatten(context, true)))
                                .then(Commands.literal("leave").executes(context -> schatten(context, false)))))
                .then(Commands.literal("palace")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("enter").executes(context -> palace(context, true)))
                                .then(Commands.literal("leave").executes(context -> palace(context, false)))))
                .then(Commands.literal("wahrwelt")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("enter").executes(context -> wahrwelt(context, true)))
                                .then(Commands.literal("leave").executes(context -> wahrwelt(context, false)))))
                .then(xcution())
                .then(Commands.literal("mission").then(missions()))
                .then(Commands.literal("pet").then(pets()))
                .then(Commands.literal("ride").then(rides()))
                .then(Commands.literal("fish").then(fishes()))
                .then(FestivalCommand.operators())
                .then(SnowCommand.operators())
                .then(StoryCommand.operators())
                .then(Commands.literal("karakura")
                        .then(Commands.literal("where").executes(context -> karakura(context.getSource())))
                        .then(Commands.literal("build").executes(context -> buildKarakura(context.getSource())))
                        .then(Commands.literal("goto").then(Commands.argument("players", EntityArgument.players())
                                .executes(context -> moved(context, "karakura.goto", "karakura.goto.failed", KarakuraTown::take))))
                        .then(Commands.literal("trouble").then(Commands.argument("players", EntityArgument.players())
                                .executes(context -> moved(context, "karakura.trouble", "karakura.trouble.failed",
                                        player -> TownTrouble.begin(player, TownTrouble.FIRST_TICKS) != null))))
                        .then(Commands.literal("calm").executes(context -> calmKarakura(context.getSource())))
                        .then(Commands.literal("story").then(karakuraStories()))
                        .then(Commands.literal("forget").then(Commands.argument("players", EntityArgument.players())
                                .executes(context -> moved(context, "karakura.forget", "karakura.forget.failed", TownFavours::forget)))))
                .then(Commands.literal("wandenreich")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("invade").executes(context -> wandenreich(context, "invade",
                                        player -> Invasion.begin(player, Invasion.FIRST_TICKS) != null)))
                                .then(Commands.literal("patrol").executes(context -> wandenreich(context, "patrol",
                                        player -> player.level().getDifficulty() != Difficulty.PEACEFUL
                                                && !WandenreichComing.patrol(player, 12.0, 24.0).isEmpty())))
                                .then(Commands.literal("end").executes(context -> wandenreich(context, "end", player -> {
                                    Invasion fought = Invasion.at(player.serverLevel(), player.position(), Invasion.REACH * 2.0);
                                    if (fought != null) {
                                        fought.end(false);
                                    }
                                    return fought != null;
                                })))))
                .then(Commands.literal("firsthollow")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("reset")
                                        .executes(context -> changeFirstHollow(context, "reset", hunt -> hunt
                                                .withAwareSincePlayTicks(-1)
                                                .withFirstHollowDone(false)
                                                .withLastArrivalAt(HuntRecord.NEVER))))
                                .then(Commands.literal("skip")
                                        .executes(context -> changeFirstHollow(context, "skip",
                                                hunt -> hunt.withFirstHollowDone(true))))
                                .then(Commands.literal("start")
                                        .executes(BleachCommand::startFirstHollow))))
                .then(Commands.literal("hollow")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("satiety")
                                        .then(Commands.argument("satiety",
                                                        FloatArgumentType.floatArg(0.0F, HollowProgress.MAX_SATIETY))
                                                .executes(BleachCommand::setSatiety)))
                                .then(Commands.literal("souls")
                                        .then(Commands.argument("souls", IntegerArgumentType.integer(0, MAX_SOULS))
                                                .executes(BleachCommand::setSouls)))
                                .then(Commands.literal("part")
                                        .then(Commands.argument("part", StringArgumentType.word())
                                                .suggests(PARTS)
                                                .then(Commands.literal("grow")
                                                        .executes(context -> changePart(context, "grow", (player, data, part) -> {
                                                            HollowMutations.grow(player, data, part);
                                                            HollowMutations.wear(player, data, part, true);
                                                        })))
                                                .then(Commands.literal("wear")
                                                        .executes(context -> changePart(context, "wear", (player, data, part) ->
                                                                HollowMutations.wear(player, data, part, true))))
                                                .then(Commands.literal("off")
                                                        .executes(context -> changePart(context, "off", (player, data, part) ->
                                                                HollowMutations.wear(player, data, part, false))))
                                                .then(Commands.literal("lose")
                                                        .executes(context -> changePart(context, "lose",
                                                                HollowMutations::lose)))))
                                .then(Commands.literal("own")
                                        .then(Commands.literal("make")
                                                .then(Commands.argument("design", CompoundTagArgument.compoundTag())
                                                        .executes(context -> ownHollow(context, was -> Optional.of(
                                                                designed(context, HollowDesign.CODEC, was))))))
                                        .then(Commands.literal("random")
                                                .executes(context -> ownHollow(context, was -> Optional.of(
                                                        HollowDesign.random(context.getSource().getLevel().random)))))
                                        .then(Commands.literal("forget")
                                                .executes(context -> ownHollow(context, was -> Optional.empty()))))
                                .then(Commands.literal("crown").executes(context -> crown(context, true)))
                                .then(Commands.literal("uncrown").executes(context -> crown(context, false)))
                                .then(Commands.literal("gift")
                                        .then(Commands.argument("gift", StringArgumentType.word())
                                                .suggests(GIFTS)
                                                .executes(context -> giveGift(context, HollowGifts.needed()))
                                                .then(Commands.argument("eaten", IntegerArgumentType.integer(0, 1_000))
                                                        .executes(context -> giveGift(context,
                                                                IntegerArgumentType.getInteger(context, "eaten"))))))
                                .then(Commands.literal("seat")
                                        .then(Commands.argument("seat", IntegerArgumentType.integer(1, ArrancarRank.SEATS))
                                                .executes(context -> {
                                                    int seat = IntegerArgumentType.getInteger(context, "seat");
                                                    return changeEspada(context, "seat", ArrancarRank.seatName(seat),
                                                            (player, data) -> SegundaEtapa.hold(player, data, seat));
                                                })))
                                .then(Commands.literal("aspect")
                                        .then(Commands.argument("aspect", StringArgumentType.word())
                                                .suggests(ASPECTS)
                                                .executes(context -> takeAspect(context, -1))
                                                .then(Commands.argument("mastery", IntegerArgumentType.integer(0, AspectRecord.FULL))
                                                        .executes(context -> takeAspect(context,
                                                                IntegerArgumentType.getInteger(context, "mastery"))))))
                                .then(Commands.literal("segunda")
                                        .then(Commands.literal("wake")
                                                .executes(context -> changeEspada(context, "segunda.wake", "",
                                                        SegundaEtapa::enter)))
                                        .then(Commands.literal("forget")
                                                .executes(context -> changeEspada(context, "segunda.forget", "",
                                                        SegundaEtapa::forget)))
                                        .then(Commands.literal("fought")
                                                .then(Commands.argument("minutes", IntegerArgumentType.integer(0, 1440))
                                                        .executes(context -> {
                                                            int minutes = IntegerArgumentType.getInteger(context, "minutes");
                                                            return changeEspada(context, "segunda.fought", minutes,
                                                                    (player, data) -> SegundaEtapa.fight(player, data, minutes));
                                                        }))))
                                .then(Commands.literal("reset")
                                        .executes(BleachCommand::resetHollow))))
                .then(Commands.literal("rank")
                        .then(Commands.literal("list")
                                .executes(context -> rankList(context.getSource())))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("espada")
                                        .then(Commands.argument("seat", IntegerArgumentType.integer(1, ArrancarRank.SEATS))
                                                .executes(BleachCommand::seatEspada)))
                                .then(Commands.literal("clear")
                                        .executes(BleachCommand::clearRank))))
                .then(Commands.literal("gotei")
                        .then(Commands.literal("seat")
                                .then(Commands.argument("players", EntityArgument.players())
                                        .then(Commands.argument("division", StringArgumentType.word())
                                                .suggests(DIVISIONS)
                                                .then(Commands.argument("seat", IntegerArgumentType.integer(0,
                                                                ShinigamiProgress.Gotei.LOWEST_SEAT))
                                                        .executes(BleachCommand::seatGotei)))))
                        .then(Commands.literal("leave")
                                .then(Commands.argument("players", EntityArgument.players())
                                        .executes(BleachCommand::leaveGotei)))
                        .then(Commands.literal("list")
                                .executes(context -> listGotei(context.getSource(), null))
                                .then(Commands.argument("division", StringArgumentType.word())
                                        .suggests(DIVISIONS)
                                        .executes(context -> listGotei(context.getSource(),
                                                StringArgumentType.getString(context, "division")))))
                        .then(Commands.literal("vacate")
                                .then(Commands.argument("division", StringArgumentType.word())
                                        .suggests(DIVISIONS)
                                        .then(Commands.literal("lieutenant").executes(context ->
                                                vacateGotei(context, ShinigamiProgress.Gotei.LIEUTENANT)))
                                        .then(Commands.literal("captain").executes(context ->
                                                vacateGotei(context, ShinigamiProgress.Gotei.CAPTAIN)))))
                        .then(Commands.literal("order").then(goteiOrders()))
                        .then(Commands.literal("bout")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(BleachCommand::beginBout)
                                        .then(Commands.literal("stop").executes(BleachCommand::stopBout)))))
                .then(Commands.literal("kido")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("teach")
                                        .executes(context -> teachKido(context, null))
                                        .then(Commands.argument("spell", ResourceLocationArgument.id())
                                                .suggests(GREAT_KIDO)
                                                .executes(context -> teachKido(context, ResourceLocationArgument.getId(context, "spell")))))
                                .then(Commands.literal("forget")
                                        .executes(context -> eachKido(context, "forget", (player, data) -> {
                                            KidoLessons.forget(data);
                                            return true;
                                        })))
                                .then(Commands.literal("task")
                                        .executes(context -> eachKido(context, "task", (player, data) -> KidoLessons.finish(data,
                                                player.level()))))))
                .then(Commands.literal("bait")
                        .then(Commands.literal("list")
                                .executes(context -> baitList(context.getSource())))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("action", StringArgumentType.word())
                                        .suggests(BAIT_ACTIONS)
                                        .executes(context -> bait(context,
                                                StringArgumentType.getString(context, "action"))))))
                .then(Commands.literal("npc")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("elder")
                                        .executes(context -> spawnNpc(context, true)))
                                .then(Commands.literal("hunter")
                                        .executes(context -> spawnNpc(context, false)))))
                .then(Commands.literal("zanpakuto")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("bond")
                                        .then(Commands.argument("bond", IntegerArgumentType.integer(0, ZanpakutoBond.FULL))
                                                .executes(BleachCommand::setBond)))
                                .then(Commands.literal("affinity")
                                        .then(Commands.argument("type", StringArgumentType.word())
                                                .suggests(LEANINGS)
                                                .then(Commands.argument("value",
                                                                IntegerArgumentType.integer(0, ZanpakutoBond.MAX_AFFINITY))
                                                        .executes(BleachCommand::setAffinity))))
                                .then(Commands.literal("spirit")
                                        .then(Commands.argument("spirit", ResourceLocationArgument.id())
                                                .suggests(SPIRITS)
                                                .executes(BleachCommand::setSpirit)))
                                .then(Commands.literal("name")
                                        .executes(BleachCommand::learnName))
                                .then(Commands.literal("seal")
                                        .executes(BleachCommand::sealZanpakuto))
                                .then(Commands.literal("bankai")
                                        .then(Commands.literal("grant")
                                                .executes(context -> bankai(context, true)))
                                        .then(Commands.literal("revoke")
                                                .executes(context -> bankai(context, false)))
                                        .then(Commands.literal("spirit")
                                                .executes(BleachCommand::callSpirit))
                                        .then(Commands.literal("trial")
                                                .executes(BleachCommand::beginBankaiTrial))
                                        .then(Commands.literal("mastery")
                                                .then(Commands.argument("stage",
                                                                IntegerArgumentType.integer(0, BankaiMastery.STAGES))
                                                        .executes(BleachCommand::setBankaiMastery))))
                                .then(Commands.literal("own")
                                        .then(Commands.literal("sleep")
                                                .executes(context -> ownSword(context, null)))
                                        .then(Commands.literal("random")
                                                .executes(context -> ownSword(context, was -> SwordDesign.random(
                                                        context.getSource().getLevel().random))))
                                        .then(Commands.literal("make")
                                                .then(Commands.argument("design", CompoundTagArgument.compoundTag())
                                                        .executes(context -> ownSword(context, was -> designed(context,
                                                                SwordDesign.CODEC, was))))))
                                .then(Commands.literal("reset")
                                        .executes(BleachCommand::resetZanpakuto))))
                .then(Commands.literal("captain")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(thirteen("spar", person -> context -> spar(context, person)))
                                .then(thirteen("beaten", person -> context -> beaten(context, person, true)))
                                .then(thirteen("unbeaten", person -> context -> beaten(context, person, false)))))
                .then(Commands.literal("visored")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("train")
                                        .then(Commands.argument("seconds", IntegerArgumentType.integer(0, MAX_TRAIN_SECONDS))
                                                .executes(BleachCommand::visoredTrain)))
                                .then(Commands.literal("shape")
                                        .then(Commands.argument("shape", StringArgumentType.word())
                                                .suggests(VISORED_MASKS)
                                                .executes(BleachCommand::visoredShape)))
                                .then(Commands.literal("full")
                                        .then(Commands.literal("wake")
                                                .executes(context -> visoredFull(context, "wake", FullHollow::wake)))
                                        .then(Commands.literal("won")
                                                .executes(context -> visoredFull(context, "won", (player, data, now) -> {
                                                    FullHollow.win(player, data);
                                                    return true;
                                                })))
                                        .then(Commands.literal("enter")
                                                .executes(context -> visoredFull(context, "enter", FullHollow::enter)))
                                        .then(Commands.literal("forget")
                                                .executes(context -> visoredFull(context, "forget", (player, data, now) -> {
                                                    FullHollow.forget(player, data, now);
                                                    return true;
                                                }))))
                                .then(eight("spar", person -> context -> spar(context, person)))
                                .then(eight("beaten", person -> context -> beaten(context, person, true)))
                                .then(eight("unbeaten", person -> context -> beaten(context, person, false)))
                                .then(Commands.argument("action", StringArgumentType.word())
                                        .suggests(VISORED_ACTIONS)
                                        .executes(BleachCommand::visored))))
                .then(Commands.literal("body")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("leave").executes(BleachCommand::leaveBody))
                                .then(Commands.literal("return").executes(BleachCommand::returnToBody))))
                .then(Commands.literal("fullbring")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("born")
                                        .then(Commands.argument("born", StringArgumentType.word())
                                                .suggests(TOGGLES)
                                                .executes(BleachCommand::setBorn)))
                                .then(Commands.literal("own")
                                        .then(Commands.literal("make")
                                                .then(Commands.argument("design", CompoundTagArgument.compoundTag())
                                                        .executes(context -> ownFullbring(context, was -> Optional.of(
                                                                designed(context, FullbringDesign.CODEC, was))))))
                                        .then(Commands.literal("random")
                                                .executes(context -> ownFullbring(context, was -> Optional.of(
                                                        FullbringDesign.random(context.getSource().getLevel().random)))))
                                        .then(Commands.literal("forget")
                                                .executes(context -> ownFullbring(context, was -> Optional.empty()))))))
                .then(Commands.literal("quincy")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("bloodline")
                                        .then(Commands.argument("bloodline", StringArgumentType.word())
                                                .suggests(BLOODLINES)
                                                .executes(BleachCommand::setBloodline)))
                                .then(Commands.literal("training")
                                        .then(Commands.argument("training",
                                                        IntegerArgumentType.integer(0, MAX_TRAINING))
                                                .executes(BleachCommand::setTraining)))
                                .then(Commands.literal("own")
                                        .then(Commands.literal("make")
                                                .then(Commands.argument("design", CompoundTagArgument.compoundTag())
                                                        .executes(context -> ownBow(context, was -> Optional.of(
                                                                designed(context, BowDesign.CODEC, was))))))
                                        .then(Commands.literal("random")
                                                .executes(context -> ownBow(context, was -> Optional.of(
                                                        BowDesign.random(context.getSource().getLevel().random)))))
                                        .then(Commands.literal("forget")
                                                .executes(context -> ownBow(context, was -> Optional.empty()))))
                                .then(Commands.literal("reishi")
                                        .then(Commands.argument("reishi", FloatArgumentType.floatArg(0.0F))
                                                .executes(BleachCommand::setReishi)))
                                .then(Commands.literal("poison")
                                        .then(Commands.argument("poison",
                                                        FloatArgumentType.floatArg(0.0F, QuincyProgress.MAX_POISON))
                                                .executes(BleachCommand::setPoison)))
                                .then(Commands.literal("blut")
                                        .then(Commands.argument("blut", StringArgumentType.word())
                                                .suggests(BLUT_MODES)
                                                .executes(BleachCommand::setBlut)))
                                .then(Commands.literal("glove")
                                        .then(Commands.argument("glove", StringArgumentType.word())
                                                .suggests(GLOVE_SETTINGS)
                                                .executes(BleachCommand::setGlove)))
                                .then(Commands.literal("letzt")
                                        .then(Commands.argument("action", StringArgumentType.word())
                                                .suggests(LETZT_ACTIONS)
                                                .executes(BleachCommand::letzt)))
                                .then(Commands.literal("vollstandig")
                                        .then(Commands.argument("vollstandig", StringArgumentType.word())
                                                .suggests(TOGGLES)
                                                .executes(BleachCommand::setVollstandig)))
                                .then(Commands.literal("ginto")
                                        .then(Commands.argument("spell", StringArgumentType.word())
                                                .suggests(GINTO_SPELLS)
                                                .executes(BleachCommand::setGinto)))
                                .then(Commands.literal("ransotengai")
                                        .then(Commands.argument("action", StringArgumentType.word())
                                                .suggests(RANSOTENGAI_ACTIONS)
                                                .executes(context -> ransotengai(context,
                                                        StringArgumentType.getString(context, "action")))))
                                .then(Commands.literal("schrift")
                                        .then(Commands.literal("none").executes(BleachCommand::takeSchrift))
                                        .then(Commands.argument("letter", StringArgumentType.word())
                                                .suggests(LETTERS)
                                                .executes(context -> setSchrift(context, -1))
                                                .then(Commands.argument("mastery", IntegerArgumentType.integer(0, SchriftRecord.FULL))
                                                        .executes(context -> setSchrift(context,
                                                                IntegerArgumentType.getInteger(context, "mastery"))))))
                                .then(Commands.literal("lessons")
                                        .then(Commands.literal("reset")
                                                .executes(BleachCommand::resetLessons)))
                                .then(Commands.literal("reset")
                                        .executes(BleachCommand::resetQuincy)))));
    }

    private static int info(CommandSourceStack source, ServerPlayer player) {
        SoulData data = SoulLogic.get(player);
        Consumer<Component> line = text -> source.sendSuccess(() -> text, false);
        line.accept(Component.translatable("commands.bleach.info.header", player.getDisplayName()));
        line.accept(Component.translatable("commands.bleach.info.state", data.state().displayName()));
        line.accept(Component.translatable("commands.bleach.info.reiryoku",
                format(data.reiryoku()), format(data.maxReiryoku())));
        if (data.chainMaxTicks() > 0) {
            line.accept(Component.translatable("commands.bleach.info.chain",
                    data.chainTicks() / 20, data.chainMaxTicks() / 20));
        }
        if (data.isReiatsuReleased()) {
            line.accept(Component.translatable("commands.bleach.info.released"));
        }
        if (ShinigamiLogic.isStudent(data)) {
            line.accept(Component.translatable("commands.bleach.info.enrolled"));
        }
        long now = player.level().getGameTime();
        if (ShinigamiLogic.isPowerLent(data, now)) {
            line.accept(Component.translatable("commands.bleach.info.power_lent",
                    (data.shinigami().powerLentUntil() - now) / 20));
        }
        for (Stat stat : Stat.values()) {
            int level = data.level(stat);
            line.accept(Component.translatable("commands.bleach.info.stat", stat.displayName(), level,
                    data.xp(stat), SoulData.xpToNextLevel(level)));
        }
        for (PowerPath path : PowerPath.values()) {
            if (data.tier(path) > 0) {
                line.accept(Component.translatable("commands.bleach.info.tier", path.displayName(), data.tier(path)));
            }
        }
        HuntRecord hunt = data.hunt();
        line.accept(Component.translatable("commands.bleach.info.hunt", hunt.purified(), hunt.slain(), hunt.sentOn(),
                Component.translatable(hunt.firstHollowDone()
                        ? "commands.bleach.info.first_hollow.done" : "commands.bleach.info.first_hollow.pending")));
        if (!data.hollow().equals(HollowProgress.NONE)) {
            line.accept(hollowLine(data));
        }
        if (ArrancarLogic.isArrancar(data)) {
            line.accept(arrancarLine(player, data, now));
        } else if (HollowPlayerLogic.isHollow(data) && data.hollow().arrancar().failures() > 0) {
            line.accept(tearLine(data, now));
        }
        ZanpakutoBond bond = data.zanpakuto();
        line.accept(Component.translatable("commands.bleach.info.zanpakuto", bond.bond(), ZanpakutoBond.FULL,
                bond.spirit().map(ResourceLocation::toString).orElse("-"),
                bond.named() ? Component.translatable("commands.bleach.info.zanpakuto.named", bond.name())
                        : Component.translatable("commands.bleach.info.zanpakuto.unnamed")));
        Map<ZanpakutoType, Integer> effective = ZanpakutoLogic.effectiveAffinity(data);
        line.accept(Component.translatable("commands.bleach.info.affinity",
                bond.affinity(ZanpakutoType.POWER), effective.get(ZanpakutoType.POWER),
                bond.affinity(ZanpakutoType.KIDO), effective.get(ZanpakutoType.KIDO),
                bond.affinity(ZanpakutoType.CONSTANT_RELEASE), effective.get(ZanpakutoType.CONSTANT_RELEASE)));
        line.accept(Component.translatable("commands.bleach.info.natures", Arrays.stream(Nature.values())
                .map(nature -> nature.getSerializedName() + " " + bond.affinity(nature)).collect(Collectors.joining(", "))));
        Component body = SoulForm.screenLine(data, player.level().dimension());
        if (body != null) {
            line.accept(body);
        }
        QuincyProgress quincy = data.quincy();
        line.accept(Component.translatable("commands.bleach.info.quincy", QuincyLogic.bloodline(data).displayName(),
                Component.translatable(quincy.decided()
                        ? "commands.bleach.info.quincy.chosen" : "commands.bleach.info.quincy.undecided"),
                quincy.training(), format(quincy.reishi()), format(QuincyLogic.maxReishi(data)),
                format(quincy.poison()), quincy.blut().displayName(), quincy.destroyed()));
        line.accept(Component.translatable("commands.bleach.info.fullbring",
                Component.translatable(FullbringLogic.isBorn(data)
                        ? "commands.bleach.info.fullbring.born" : "commands.bleach.info.fullbring.not_born"),
                Component.translatable(data.fullbring().cherished().isPresent()
                        ? "commands.bleach.info.fullbring.cherishing" : "commands.bleach.info.fullbring.nothing"),
                data.fullbring().mastery(), FullbringLogic.completeMastery()));
        QuincyArts arts = quincy.arts();
        SanreiProgress glove = arts.glove();
        line.accept(Component.translatable("commands.bleach.info.quincy_arts", arts.stage().getSerializedName(),
                gloveWord(glove), glove.days(), BleachConfig.get(BleachConfig.SANREI_DAYS_TO_MASTER),
                QuincyArtsLogic.gloveToday(glove, now, player.level().getDayTime()),
                artsClock(arts, now), formsWord(data), QuincyArtsLogic.formatTicks(arts.forms().vollReadyAt() - now),
                QuincyArtsLogic.formatTicks(arts.forms().lichtRegenReadyAt() - now)));
        return 1;
    }

    /**
     * The Hollow record for {@code /bleach info}: soul hunger as it stands now, less what is still owed,
     * and its band (or a dash and "not started"), the souls devoured, the diet and the sight.
     */
    private static Component hollowLine(SoulData data) {
        HollowProgress hollow = data.hollow();
        float satiety = HollowBody.satiety(data);
        String band = hollow.hungerStarted() ? HollowPlayerLogic.band(satiety).name().toLowerCase(Locale.ROOT) : "unset";
        return Component.translatable("commands.bleach.info.hollow", hollow.hungerStarted() ? format(satiety) : "-",
                Component.translatable("commands.bleach.info.hollow.band." + band), hollow.souls(), hollow.pluses(),
                hollow.totalHollows(), hollow.players(), Component.translatable(hollow.sight()
                        ? "commands.bleach.info.hollow.sight.on" : "commands.bleach.info.hollow.sight.off"));
    }

    /**
     * The Arrancar for {@code /bleach info}: the form it rose from, whether it tore free or was perfected, its
     * blade, whether it is released (or in its second release), settling after a release (with the seconds left) or sealed, and its rank.
     */
    private static Component arrancarLine(ServerPlayer player, SoulData data, long now) {
        HollowProgress.Arrancar record = data.hollow().arrancar();
        Component release;
        if (SegundaEtapa.in(data)) {
            release = Component.translatable("commands.bleach.info.arrancar.segunda");
        } else if (ArrancarLogic.released(data)) {
            release = Component.translatable("commands.bleach.info.arrancar.released");
        } else if (now < record.releaseReadyAt()) {
            release = Component.translatable("commands.bleach.info.arrancar.settling",
                    secondsUntil(record.releaseReadyAt(), now));
        } else {
            release = Component.translatable("commands.bleach.info.arrancar.sealed");
        }
        return Component.translatable("commands.bleach.info.arrancar", ArrancarLogic.origin(data).displayName(),
                Component.translatable(record.perfected()
                        ? "commands.bleach.info.arrancar.perfected" : "commands.bleach.info.arrancar.natural"),
                OwnHollows.called(player).name(), release, ArrancarRank.of(data).label());
    }

    /** A Hollow's failed tries at its own mask for {@code /bleach info}, and the seconds before it may try again. */
    private static Component tearLine(SoulData data, long now) {
        HollowProgress.Arrancar record = data.hollow().arrancar();
        long retryAt = record.lastTearAt()
                + BleachConfig.get(BleachConfig.TEAR_RETRY_MINUTES) * (long) MenosEvolution.MINUTE_TICKS;
        return Component.translatable("commands.bleach.info.tear", record.failures(), secondsUntil(retryAt, now));
    }

    /** Whole seconds, rounded up, from now until a game time; 0 once it has passed. */
    private static long secondsUntil(long time, long now) {
        long ticks = time - now;
        return ticks <= 0L ? 0L : (ticks + 19L) / 20L;
    }

    /** The glove in a word for {@code /bleach info}: none, given, worn, mastered (on the hand) or torn (off it, after Letzt Stil). */
    private static String gloveWord(SanreiProgress glove) {
        if (glove.worn()) {
            return glove.mastered() ? "mastered" : "worn";
        }
        if (glove.mastered()) {
            return "torn";
        }
        return glove.given() ? "given" : "none";
    }

    /** The time Letzt Stil has left, or the time sealed against the wait before the power can return, or a dash. */
    private static String artsClock(QuincyArts arts, long now) {
        return switch (arts.stage()) {
            case LETZT_STIL -> QuincyArtsLogic.formatTicks(arts.letztEndsAt() - now) + " left";
            case SEALED -> QuincyArtsLogic.formatTicks(now - arts.stageSince()) + " / "
                    + QuincyArtsLogic.formatTicks(QuincyArtsLogic.sealedWaitTicks()) + " sealed";
            case UNTOUCHED, RESTORED -> "-";
        };
    }

    /** Vollständig in a few words: on with what goes with it, off, or locked with the training left. */
    private static String formsWord(SoulData data) {
        QuincyForms forms = QuincyArtsLogic.arts(data).forms();
        StringBuilder words = new StringBuilder();
        if (forms.vollstandig()) {
            words.append("on");
            if (forms.sklaverei()) {
                words.append(", Sklaverei");
            }
            if (forms.haloBroken()) {
                words.append(", halo broken");
            }
        } else if (QuincyArtsLogic.isRestored(data) && !QuincyArtsLogic.vollUnlocked(data)) {
            words.append("locked, ").append(QuincyArtsLogic.vollTrainingLeft(data)).append(" training to go");
        } else {
            words.append("off");
        }
        if (forms.landingGrace()) {
            words.append(", landing cushioned");
        }
        return words.toString();
    }

    /** Reports where the Academy stands in Soul Society, with a click that suggests the command to go there. */
    private static int academy(CommandSourceStack source) {
        if (BleachWorlds.level(source.getServer(), BleachWorlds.SOUL_SOCIETY) == null) {
            source.sendFailure(Component.translatable("commands.bleach.academy.none"));
            return 0;
        }
        BlockPos gate = AcademyLocator.GATE;
        Component coordinates = ComponentUtils.wrapInSquareBrackets(
                        Component.translatable("chat.coordinates", gate.getX(), gate.getY(), gate.getZ()))
                .withStyle(style -> style.withColor(ChatFormatting.GREEN)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, AcademyLocator.teleportCommand()))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                Component.translatable("chat.coordinates.tooltip"))));
        source.sendSuccess(() -> Component.translatable("commands.bleach.academy.success", coordinates), false);
        return 1;
    }

    /**
     * Lifts or drops one of the Seireiheki's great gates, or says where it is, from any world: a gate not yet laid, or
     * already lifted or rising, or down or falling, is only reported.
     */
    private static int gate(CommandContext<CommandSourceStack> context, boolean move, boolean lift) {
        CommandSourceStack source = context.getSource();
        String name = StringArgumentType.getString(context, "gate");
        int gate = GateState.NAMES.indexOf(name.toLowerCase(Locale.ROOT));
        if (gate < 0) {
            source.sendFailure(Component.translatable("commands.bleach.unknown_gate", name));
            return 0;
        }
        // The level the gates tick in, as the stamp has it: no test's stand-in.
        ServerLevel soulSociety = source.getServer().getLevel(BleachWorlds.SOUL_SOCIETY);
        if (soulSociety == null) {
            source.sendFailure(Component.translatable("commands.bleach.academy.none"));
            return 0;
        }
        GateState gates = GateState.get(soulSociety);
        Component gateName = Rukongai.Region.values()[gate].gateName();
        if (move && gates.laid(gate) && (lift ? gates.lift(soulSociety, gate) : gates.drop(soulSociety, gate))) {
            source.sendSuccess(() -> Component.translatable(lift ? "commands.bleach.gate.lift" : "commands.bleach.gate.drop",
                    gateName), true);
            return 1;
        }
        String key = switch (gates.status(gate)) {
            case DOWN -> "commands.bleach.gate.status.down";
            case LIFTED -> "commands.bleach.gate.status.lifted";
            case RISING -> "commands.bleach.gate.status.rising";
            case FALLING -> "commands.bleach.gate.status.falling";
            case WAITING -> "commands.bleach.gate.status.waiting";
            case NOT_LAID -> "commands.bleach.gate.status.not_laid";
        };
        source.sendSuccess(() -> Component.translatable(key, gateName), false);
        return 1;
    }

    /** The boss this command names, in any case, or null, the operator told so. */
    @Nullable
    private static Boss boss(CommandContext<CommandSourceStack> context) {
        String name = StringArgumentType.getString(context, "boss");
        Boss boss = BossLedger.boss(name.toLowerCase(Locale.ROOT));
        if (boss == null) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.unknown_boss", name));
        }
        return boss;
    }

    /**
     * Says how a boss stands, to the one who asked only: how many are about, whether it may come again or how long it
     * is away, how many souls have beaten it, its kept id if it has one, then its own lines.
     */
    private static int bossStatus(CommandContext<CommandSourceStack> context) {
        Boss boss = boss(context);
        if (boss == null) {
            return 0;
        }
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        BossLedger ledger = BossLedger.get(server);
        Consumer<Component> line = text -> source.sendSuccess(() -> text, false);
        line.accept(Component.translatable("commands.bleach.boss.status", boss.name(), boss.present(server)));
        long left = ledger.waitLeft(boss.id(), BossLedger.now(server));
        line.accept(left <= 0L ? Component.translatable("commands.bleach.boss.status.free")
                : Component.translatable("commands.bleach.boss.status.away",
                        String.format(Locale.ROOT, "%.1f", left / (double) BossLedger.TICKS_PER_DAY), left));
        int beaten = ledger.beatenBy(boss.id()).size();
        line.accept(beaten == 0 ? Component.translatable("commands.bleach.boss.status.unbeaten")
                : Component.translatable("commands.bleach.boss.status.beaten", beaten));
        UUID kept = ledger.kept(boss.id());
        if (kept != null) {
            line.accept(Component.translatable("commands.bleach.boss.status.kept", kept.toString()));
        }
        boss.status(server).forEach(line);
        return 1;
    }

    /** Lets a boss come again now and forgets who beat it; a kept boss keeps its one id. */
    private static int bossReset(CommandContext<CommandSourceStack> context) {
        Boss boss = boss(context);
        if (boss == null) {
            return 0;
        }
        BossLedger.get(context.getSource().getServer()).reset(boss.id());
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.boss.reset", boss.name()), true);
        return 1;
    }

    /**
     * Brings a boss now, for the player given or else the one who ran it (none from the console), whatever its wait,
     * which it leaves as it was. Peaceful refuses it, since it would vanish at once, and so does whatever the boss
     * itself refuses for ({@link Boss#summonRefusal}): by default one already about, as the server holds one at a time.
     */
    private static int bossSummon(CommandContext<CommandSourceStack> context, @Nullable ServerPlayer near) {
        Boss boss = boss(context);
        CommandSourceStack source = context.getSource();
        if (boss == null || peaceful(source, "commands.bleach.boss.peaceful")) {
            return 0;
        }
        Component refused = boss.summonRefusal(source.getServer());
        if (refused == null) {
            refused = boss.summon(source.getServer(), near);
        }
        if (refused != null) {
            source.sendFailure(refused);
            return 0;
        }
        source.sendSuccess(() -> boss.summoned(near), true);
        return 1;
    }

    /** Does this of the Wandenreich's for each player, and tells whom it could not be done for. How many it was done for. */
    private static int wandenreich(CommandContext<CommandSourceStack> context, String what, Predicate<ServerPlayer> deed)
            throws CommandSyntaxException {
        int done = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            if (deed.test(player)) {
                done++;
            } else {
                context.getSource().sendFailure(Component.translatable("commands.bleach.wandenreich." + what + ".failed",
                        player.getDisplayName()));
            }
        }
        if (done > 0) {
            int count = done;
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.wandenreich." + what, count), true);
        }
        return done;
    }

    /** Sets each player down in Hell, or one that is in Hell down in the Human World. */
    private static int hell(CommandContext<CommandSourceStack> context, boolean enter) throws CommandSyntaxException {
        return moved(context, enter ? "hell.enter" : "hell.leave", "hell.failed", enter ? HellTravel::enter : HellTravel::leave);
    }

    /** Sets each player down in the Schatten Bereich, or one that is in it down where it came in. */
    private static int schatten(CommandContext<CommandSourceStack> context, boolean enter) throws CommandSyntaxException {
        return moved(context, enter ? "schatten.enter" : "schatten.leave", "schatten.failed",
                enter ? SchattenTravel::enter : SchattenTravel::leave);
    }

    /** Sets each player down in the Soul King Palace, or one that is in it down where it came up from. */
    private static int palace(CommandContext<CommandSourceStack> context, boolean enter) throws CommandSyntaxException {
        return moved(context, enter ? "palace.enter" : "palace.leave", "palace.failed",
                enter ? ReiokyuTravel::enter : ReiokyuTravel::leave);
    }

    /** Sets each player down in Wahrwelt, or one that is in it down where it came in. */
    private static int wahrwelt(CommandContext<CommandSourceStack> context, boolean enter) throws CommandSyntaxException {
        return moved(context, enter ? "wahrwelt.enter" : "wahrwelt.leave", "wahrwelt.failed",
                enter ? WahrweltTravel::enter : WahrweltTravel::leave);
    }

    /** Where Karakura Town stands. */
    private static int karakura(CommandSourceStack source) {
        BlockPos middle = KarakuraTown.middle(source.getServer());
        if (middle == null) {
            source.sendFailure(Component.translatable("commands.bleach.karakura." + (KarakuraTown.seeking() ? "seeking" : "none")));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.bleach.karakura.where", middle.toShortString()), false);
        return 1;
    }

    /** The little stories of Karakura Town, each by its name, and the way out of the one a player is in. */
    private static RequiredArgumentBuilder<CommandSourceStack, ?> karakuraStories() {
        var players = Commands.argument("players", EntityArgument.players());
        for (TownStories.Tale tale : TownStories.Tale.values()) {
            players.then(Commands.literal(tale.key()).executes(context -> moved(context, "karakura.story", "karakura.story.failed",
                    player -> TownStories.begin(player, tale))));
        }
        return players.then(Commands.literal("leave").executes(context -> moved(context, "karakura.story.leave", "karakura.story.leave.failed",
                TownStories::leave)));
    }

    /** Sends the Hollows away that are in Karakura Town. */
    private static int calmKarakura(CommandSourceStack source) {
        TownTrouble trouble = TownTrouble.active();
        if (trouble == null) {
            source.sendFailure(Component.translatable("commands.bleach.karakura.calm.failed"));
            return 0;
        }
        trouble.end(false);
        source.sendSuccess(() -> Component.translatable("commands.bleach.karakura.calm"), true);
        return 1;
    }

    /** Sets Karakura Town down about where this was said, in a world of the living that has none. */
    private static int buildKarakura(CommandSourceStack source) {
        ServerLevel overworld = source.getServer().overworld();
        BlockPos middle = KarakuraTown.middle(source.getServer());
        if (middle != null || source.getLevel() != overworld) {
            source.sendFailure(middle == null ? Component.translatable("commands.bleach.karakura.none")
                    : Component.translatable("commands.bleach.karakura.stands", middle.toShortString()));
            return 0;
        }
        BlockPos corner = KarakuraTown.about(BlockPos.containing(source.getPosition()));
        KarakuraTown.found(overworld, corner);
        source.sendSuccess(() -> Component.translatable("commands.bleach.karakura.build", corner.toShortString()), true);
        return 1;
    }

    /** What there is to try of Xcution. */
    private static LiteralArgumentBuilder<CommandSourceStack> xcution() {
        var players = Commands.argument("players", EntityArgument.players())
                .then(Commands.literal("leave").executes(context -> moved(context, "xcution.leave", "xcution.not_in", XcutionGame::leave)));
        var play = Commands.literal("play");
        var beaten = Commands.literal("beaten");
        var unbeaten = Commands.literal("unbeaten");
        for (XcutionMember.Person person : XcutionMember.Person.values()) {
            if (GameStage.of(person) != null) {
                play.then(Commands.literal(person.key()).executes(context -> moved(context, "xcution.play", "xcution.failed",
                        player -> XcutionGame.play(player, person, player.level().getGameTime()) == Bout.Start.STARTED)));
            }
            beaten.then(Commands.literal(person.key()).executes(context -> beaten(context, person, true)));
            unbeaten.then(Commands.literal(person.key()).executes(context -> beaten(context, person, false)));
        }
        var share = Commands.literal("share");
        for (FullbringShare each : FullbringShare.values()) {
            share.then(Commands.literal(each.person().key()).executes(context -> takeShare(context, each, -1))
                    .then(Commands.argument("mastery", IntegerArgumentType.integer(0, ShareRecord.FULL))
                            .executes(context -> takeShare(context, each, IntegerArgumentType.getInteger(context, "mastery")))));
        }
        return Commands.literal("xcution").then(players.then(play).then(beaten).then(unbeaten).then(share));
    }

    /** An awakened Fullbringer has this share, takes it up, and, unless {@code mastery} is below 0, has mastered it so far. */
    private static int takeShare(CommandContext<CommandSourceStack> context, FullbringShare share, int mastery) throws CommandSyntaxException {
        return moved(context, "xcution.share", "xcution.no_share", player -> {
            SoulData data = SoulLogic.get(player);
            if (!FullbringLogic.isAwakened(data)) {
                return false;
            }
            player.setData(SoulAttachments.XCUTION, player.getData(SoulAttachments.XCUTION).withBeaten(share.person(), true));
            ShareEvents.heed(player, data);
            ShareEvents.take(player, data, share);
            ShareRecord record = ShareLogic.record(data).rested();
            ShareLogic.set(data, mastery < 0 ? record : record.withMastered(share, mastery));
            return true;
        });
    }

    /** This word with each of the eight Visored after it. */
    private static LiteralArgumentBuilder<CommandSourceStack> eight(String word, Function<VisoredMember.Person, Command<CommandSourceStack>> does) {
        var literal = Commands.literal(word);
        for (VisoredMember.Person person : VisoredMember.Person.values()) {
            literal.then(Commands.literal(person.key()).executes(does.apply(person)));
        }
        return literal;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> thirteen(String word, Function<Captain.Person, Command<CommandSourceStack>> does) {
        var literal = Commands.literal(word);
        for (Captain.Person person : Captain.Person.values()) {
            literal.then(Commands.literal(person.key()).executes(does.apply(person)));
        }
        return literal;
    }

    private static int spar(CommandContext<CommandSourceStack> context, Captain.Person person) throws CommandSyntaxException {
        return moved(context, "captain.spar", "captain.no_spar",
                player -> CaptainGame.spar(player, person, player.level().getGameTime()) == Bout.Start.STARTED);
    }

    private static int beaten(CommandContext<CommandSourceStack> context, Captain.Person person, boolean now) throws CommandSyntaxException {
        return moved(context, now ? "xcution.beaten" : "xcution.unbeaten", "xcution.failed", player -> {
            SoulData data = SoulLogic.get(player);
            CaptainGame.setBeaten(data, person, now);
            SoulLogic.applyStatModifiers(player, data);
            BleachNetwork.syncSoul(player, data);
            return true;
        });
    }

    private static int spar(CommandContext<CommandSourceStack> context, VisoredMember.Person person) throws CommandSyntaxException {
        return moved(context, "visored.spar", "visored.no_spar",
                player -> VisoredGame.spar(player, person, player.level().getGameTime()) == Bout.Start.STARTED);
    }

    private static int beaten(CommandContext<CommandSourceStack> context, VisoredMember.Person person, boolean now) throws CommandSyntaxException {
        return moved(context, now ? "xcution.beaten" : "xcution.unbeaten", "xcution.failed", player -> {
            SoulData data = SoulLogic.get(player);
            VisoredGame.setBeaten(data, person, now);
            BleachNetwork.syncSoul(player, data);
            return true;
        });
    }

    private static int beaten(CommandContext<CommandSourceStack> context, XcutionMember.Person person, boolean now) throws CommandSyntaxException {
        return moved(context, now ? "xcution.beaten" : "xcution.unbeaten", "xcution.failed", player -> {
            player.setData(SoulAttachments.XCUTION, player.getData(SoulAttachments.XCUTION).withBeaten(person, now));
            return true;
        });
    }

    /** From now on little Nel thinks this of these players. */
    private static int nel(CommandContext<CommandSourceStack> context, NelBond bond) throws CommandSyntaxException {
        return moved(context, bond.along() ? "nel.along" : bond.friend() ? "nel.friend" : "nel.forget", "nel.failed", player -> {
            NelBond.set(player, bond);
            return true;
        });
    }

    /** Moves each player so and tells how many went; one that cannot be moved is named. */
    private static int moved(CommandContext<CommandSourceStack> context, String done, String failed, Predicate<ServerPlayer> move)
            throws CommandSyntaxException {
        int moved = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            if (move.test(player)) {
                moved++;
            } else {
                context.getSource().sendFailure(Component.translatable("commands.bleach." + failed, player.getDisplayName()));
            }
        }
        if (moved > 0) {
            int count = moved;
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach." + done, count), true);
        }
        return moved;
    }

    /**
     * Opens a Garganta near each player now, with Hollows of the kind given or of one their reiatsu
     * draws. It ignores the chance, the cooldown, the cap on nearby Hollows and whether the soul could
     * draw one at all, and leaves the cooldown as it was; it only needs open ground to land on. Peaceful
     * refuses it, since the Hollows would vanish at once. {@code numero} and {@code privaron} bring
     * Arrancar instead (see {@link #arrancarGarganta}).
     */
    private static int garganta(CommandContext<CommandSourceStack> context, @Nullable String name)
            throws CommandSyntaxException {
        if (NUMERO.equals(name) || PRIVARON.equals(name)) {
            return arrancarGarganta(context, PRIVARON.equals(name));
        }
        HollowKind kind = null;
        if (name != null) {
            kind = byName(HollowKind.values(), name);
            // Grand Fisher comes by no tear: it is no kind a Garganta knows.
            if (kind == null || !kind.comesByTear()) {
                context.getSource().sendFailure(Component.translatable("commands.bleach.unknown_hollow", name));
                return 0;
            }
        }
        if (peaceful(context.getSource(), "commands.bleach.garganta.peaceful")) {
            return 0;
        }
        int opened = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            if (GargantaEvents.openArrival(player, SoulLogic.get(player), kind, player.level().getGameTime(), true)) {
                opened++;
            } else {
                context.getSource().sendFailure(Component.translatable("commands.bleach.garganta.failed",
                        player.getDisplayName()));
            }
        }
        if (opened == 0) {
            return 0;
        }
        int count = opened;
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.garganta.success", count), true);
        return count;
    }

    /**
     * Opens a Garganta near each player now that brings Arrancar: a lone Número, or with {@code group} a
     * Privaron Espada and its Fracción. It ignores the chance, the night, the soul's reiatsu, the cooldown,
     * the server's limit and the spacing, and leaves the cooldown as it was; they still leave after their
     * lifetime, or once idle. Peaceful refuses it, since they would vanish at once.
     */
    private static int arrancarGarganta(CommandContext<CommandSourceStack> context, boolean group)
            throws CommandSyntaxException {
        if (peaceful(context.getSource(), "commands.bleach.garganta.peaceful")) {
            return 0;
        }
        int opened = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            if (ArrancarNpcEvents.openArrival(player, SoulLogic.get(player), group, player.level().getGameTime(), true)) {
                opened++;
            } else {
                context.getSource().sendFailure(Component.translatable("commands.bleach.garganta.failed",
                        player.getDisplayName()));
            }
        }
        if (opened == 0) {
            return 0;
        }
        int count = opened;
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.garganta.success", count), true);
        return count;
    }

    /** Resets or skips the first Hollow: {@code key} is the last part of the success message's key. */
    private static int changeFirstHollow(CommandContext<CommandSourceStack> context, String key,
                                         UnaryOperator<HuntRecord> change) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            data.setHunt(change.apply(data.hunt()));
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.firsthollow." + key,
                players.size()), true);
        return players.size();
    }

    /** Sends Fishbone D after each player now, as if their first Hollow were due. */
    private static int startFirstHollow(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (peaceful(context.getSource(), "commands.bleach.garganta.peaceful")) {
            return 0;
        }
        int started = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            if (GargantaEvents.startFirstHollow(player, SoulLogic.get(player), player.level().getGameTime(), false)) {
                started++;
            } else {
                context.getSource().sendFailure(Component.translatable("commands.bleach.firsthollow.failed",
                        player.getDisplayName()));
            }
        }
        if (started == 0) {
            return 0;
        }
        int count = started;
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.firsthollow.start", count), true);
        return count;
    }

    /** Refuses, with this key's line, when the world is on Peaceful, where every Hollow and boss would vanish at once. */
    private static boolean peaceful(CommandSourceStack source, String key) {
        if (source.getLevel().getDifficulty() != Difficulty.PEACEFUL) {
            return false;
        }
        source.sendFailure(Component.translatable(key));
        return true;
    }

    // ---- /bleach hollow ----

    /**
     * Sets a Hollow's soul hunger, starting it if it had not started, with nothing still owed. Anyone
     * who is not a Hollow is left alone, and if no one is, the command fails. The band and its
     * messages follow on the next tick.
     */
    private static int setSatiety(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        float satiety = FloatArgumentType.getFloat(context, "satiety");
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (!HollowPlayerLogic.isHollow(data)) {
                continue;
            }
            HollowBody.setSatiety(data, satiety);
            BleachNetwork.syncSoul(player, data);
            changed++;
        }
        if (changed == 0) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.hollow.not_hollow"));
            return 0;
        }
        int count = changed;
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.hollow.satiety.success",
                format(satiety), count), true);
        return count;
    }

    /** Sets the count of souls devoured, for any soul, so the milestones it gates can be tried. */
    private static int setSouls(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int souls = IntegerArgumentType.getInteger(context, "souls");
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            data.setHollow(data.hollow().withSouls(souls));
            Milestones.check(player, data);
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.hollow.souls.success",
                souls, players.size()), true);
        return players.size();
    }

    /** What {@code /bleach hollow part} does to one soul. */
    @FunctionalInterface
    private interface PartChange {
        void apply(ServerPlayer player, SoulData data, HollowMutation part);
    }

    /** Grows a body part on each soul, puts it on or away, or takes it back (see {@link HollowMutations}). */
    private static int changePart(CommandContext<CommandSourceStack> context, String key, PartChange change)
            throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "part");
        HollowMutation part = byName(HollowMutation.values(), name);
        if (part == null) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.hollow.part.unknown", name));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            change.apply(player, data, part);
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.hollow.part." + key + ".success",
                part.title(), players.size()), true);
        return players.size();
    }

    /** Crowns every Vasto Lorde among the players, or takes the crown of each that has it ({@link HollowCrown}). */
    private static int crown(CommandContext<CommandSourceStack> context, boolean on) throws CommandSyntaxException {
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (on ? HollowTier.of(data) == HollowTier.VASTO_LORDE : data.hollow().powers().crowned()) {
                if (on) {
                    HollowCrown.crown(player, data);
                } else {
                    HollowCrown.uncrown(player, data);
                }
                BleachNetwork.syncSoul(player, data);
                changed++;
            }
        }
        if (changed == 0) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.hollow.crown.none"));
            return 0;
        }
        int players = changed;
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.hollow." + (on ? "crown" : "uncrown") + ".success", players), true);
        return players;
    }

    /** Counts so many Hollows of this gift's kind as eaten by each soul, which takes the gift up if they are enough (see {@link HollowGifts}). */
    private static int giveGift(CommandContext<CommandSourceStack> context, int eaten) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "gift");
        HollowGift gift = byName(HollowGift.values(), name);
        if (gift == null) {
            context.getSource().sendFailure(Component.translatable("argument.enum.invalid", name));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            HollowGifts.give(player, data, gift, eaten);
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.hollow.gift.success",
                players.size(), eaten, gift.part.sourceTitle()), true);
        return players.size();
    }

    /** Changes how far each Arrancar among the players has come on the Espada's road; the rest are left alone, and counted out. */
    private static int changeEspada(CommandContext<CommandSourceStack> context, String key, Object what,
                                    BiConsumer<ServerPlayer, SoulData> change) throws CommandSyntaxException {
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (ArrancarLogic.isArrancar(data)) {
                change.accept(player, data);
                BleachNetwork.syncSoul(player, data);
                changed++;
            }
        }
        if (changed == 0) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.hollow.espada.none"));
            return 0;
        }
        int count = changed;
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.hollow." + key + ".success", count,
                what), true);
        return changed;
    }

    /** An Arrancar wins this aspect's seat, takes it up, and, unless {@code mastery} is below 0, masters it so far. */
    private static int takeAspect(CommandContext<CommandSourceStack> context, int mastery) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "aspect");
        DeathAspect aspect = byName(DeathAspect.values(), name);
        if (aspect == null) {
            context.getSource().sendFailure(Component.translatable("argument.enum.invalid", name));
            return 0;
        }
        return changeEspada(context, "aspect", aspect.displayName(), (player, data) -> {
            SegundaEtapa.hold(player, data, aspect.seat());
            AspectEvents.take(player, data, aspect);
            AspectRecord record = AspectLogic.record(data).rested();
            AspectLogic.set(data, mastery < 0 ? record : record.withMastered(aspect.seat(), mastery));
        });
    }

    /**
     * Starts the Hollow record over: no hunger, no souls, no meals, sight on. A Hollow's hunger starts
     * again at the start value on its next tick. An Arrancar's failed tears and release cooldown go too,
     * but its blade's forging is kept, so the blade it holds stays its own, its rank, so the roster
     * does not number it again as if it were newly born, and how far it has come on the Espada's road.
     */
    private static int resetHollow(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            // Settle what is still owed first, so none of it comes off the fresh hunger.
            HollowBody.flushDebt(data);
            int forging = data.hollow().arrancar().forging();
            ArrancarRank rank = data.hollow().arrancar().rank();
            EspadaRecord espada = data.hollow().arrancar().espada().withSegundaReadyAt(HollowProgress.NEVER);
            data.setHollow(HollowProgress.NONE.withArrancar(HollowProgress.Arrancar.NONE.withForging(forging)
                    .withRank(rank).withEspada(espada)));
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.hollow.reset.success",
                players.size()), true);
        return players.size();
    }

    // ---- /bleach rank ----

    /**
     * Lists every Arrancar on the server's roster, online or not: its name, rank and maximum reiryoku, and whether
     * it is seated by command or away. The Espada come first by seat, then the Privaron Espada, the Números and
     * the unnumbered. Only the one who asked sees it.
     */
    private static int rankList(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        long now = server.overworld().getGameTime();
        List<ArrancarRoster.Entry> entries = ArrancarRoster.get(server).entries(now);
        int needs = Math.round(ArrancarRank.espadaMinMaxReiryoku());
        source.sendSuccess(() -> Component.translatable("commands.bleach.rank.list", entries.size(), needs), false);
        for (ArrancarRoster.Entry entry : entries) {
            Component suffix = entry.pinned() ? Component.translatable("commands.bleach.rank.list.pinned")
                    : entry.away() ? Component.translatable("commands.bleach.rank.list.away") : Component.empty();
            Component line = Component.translatable("commands.bleach.rank.list.entry", entry.name(),
                    entry.rank().label(), entry.strength(), suffix);
            source.sendSuccess(() -> line, false);
        }
        return entries.size();
    }

    /**
     * Seats one Arrancar in this seat among the Espada whatever its strength, standing in for Aizen's own choice.
     * It holds the seat until it is cleared, stops being an Arrancar or stays away too long, and whoever was seated
     * there by command before is unpinned. The record is put right and sent at once, not a second later. Once one
     * player is named, a seat the server's roster says a named Espada holds is refused by name before its soul is asked
     * about, as no command seats a soul there.
     */
    private static int seatEspada(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        if (players.size() > 1) {
            source.sendFailure(Component.translatable("commands.bleach.rank.one_player"));
            return 0;
        }
        int seat = IntegerArgumentType.getInteger(context, "seat");
        if (ArrancarRoster.get(source.getServer()).holds(seat)) {
            source.sendFailure(Component.translatable("commands.bleach.rank.named_seat", ArrancarRank.seatName(seat)));
            return 0;
        }
        ServerPlayer player = players.iterator().next();
        SoulData data = SoulLogic.get(player);
        if (!ArrancarLogic.isArrancar(data)) {
            source.sendFailure(Component.translatable("commands.bleach.rank.not_arrancar"));
            return 0;
        }
        MinecraftServer server = source.getServer();
        long now = server.overworld().getGameTime();
        ArrancarRoster roster = ArrancarRoster.get(server);
        // On the roster first, so there is a place to pin.
        ArrancarRoster.keep(player, data, roster, now);
        roster.pin(player.getUUID(), seat);
        ArrancarRank rank = ArrancarRoster.keep(player, data, roster, now);
        BleachNetwork.syncSoul(player, data);
        source.sendSuccess(() -> Component.translatable("commands.bleach.rank.espada.success", player.getDisplayName(),
                rank.label()), true);
        return 1;
    }

    /**
     * Unpins each Arrancar among these players and forgets any seat it won, was given or lost, so that each is a
     * Número again. Anyone who is not an Arrancar is left alone, and if no one is, the command fails.
     */
    private static int clearRank(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        long now = server.overworld().getGameTime();
        ArrancarRoster roster = ArrancarRoster.get(server);
        int cleared = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (!ArrancarLogic.isArrancar(data)) {
                continue;
            }
            ArrancarRoster.keep(player, data, roster, now);
            roster.clear(player.getUUID());
            ArrancarRoster.keep(player, data, roster, now);
            BleachNetwork.syncSoul(player, data);
            cleared++;
        }
        if (cleared == 0) {
            source.sendFailure(Component.translatable("commands.bleach.rank.not_arrancar"));
            return 0;
        }
        int count = cleared;
        source.sendSuccess(() -> Component.translatable("commands.bleach.rank.clear.success", count), true);
        return count;
    }

    // ---- /bleach gotei ----

    /** Teaches this great spell, or all of them for none named. */
    private static int teachKido(CommandContext<CommandSourceStack> context, @Nullable ResourceLocation id) throws CommandSyntaxException {
        List<Holder.Reference<KidoSpell>> spells = KidoSpell.registry(context.getSource().getLevel()).map(KidoLessons::all).orElse(List.of())
                .stream().filter(spell -> id == null || spell.key().location().equals(id)).toList();
        if (spells.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.kido.unknown", String.valueOf(id)));
            return 0;
        }
        return eachKido(context, "teach", (player, data) -> {
            spells.forEach(spell -> KidoLessons.teach(player, spell));
            return true;
        });
    }

    /** Does this to each of these players that may use Kidō, and tells how many it was done to. */
    private static int eachKido(CommandContext<CommandSourceStack> context, String word, BiPredicate<ServerPlayer, SoulData> does)
            throws CommandSyntaxException {
        int count = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (KidoLogic.trained(data) && does.test(player, data)) {
                BleachNetwork.syncSoul(player, data);
                count++;
            }
        }
        int done = count;
        if (done == 0) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.kido.none"));
        } else {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.kido." + word, done), true);
        }
        return done;
    }

    /**
     * Gives each Shinigami among these players this seat in this division, over any place it held, with no order served
     * towards the next. One whose power is lent away or whose Hollow holds its body is seated all the same, as a member in
     * that plight stays one; any other soul is refused, saying why. A post goes to one player, over whoever holds it, who is
     * named and is a Third Seat at the next look at them, on their return if they are away.
     */
    private static int seatGotei(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        String name = StringArgumentType.getString(context, "division");
        Division division = Division.named(name);
        int seat = IntegerArgumentType.getInteger(context, "seat");
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        DivisionPosts.Post post = Gotei.isPost(seat) && division != null ? new DivisionPosts.Post(division, seat) : null;
        Component refusal = !Gotei.enabled() ? Component.translatable("commands.bleach.gotei.off")
                : division == null ? Component.translatable("commands.bleach.unknown_division", name)
                : post != null && Gotei.closed(post)
                ? Component.translatable("commands.bleach.gotei.closed", Gotei.label(division, seat))
                : post != null && players.size() > 1 ? Component.translatable("commands.bleach.gotei.one_player") : null;
        if (refusal != null) {
            source.sendFailure(refusal);
            return 0;
        }
        DivisionPosts posts = DivisionPosts.get(source.getServer());
        long now = BossLedger.now(source.getServer());
        DivisionPosts.Holder before = post != null ? posts.holder(post) : null;
        int seated = 0;
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            String outsider = Gotei.outsider(data);
            if (outsider != null) {
                source.sendFailure(Component.translatable("commands.bleach.gotei." + outsider, player.getDisplayName()));
                continue;
            }
            Gotei.place(player, data, posts, division, seat, now);
            BleachNetwork.syncSoul(player, data);
            seated++;
        }
        int count = seated;
        if (count > 0) {
            source.sendSuccess(() -> Component.translatable("commands.bleach.gotei.seat.success",
                    Gotei.label(division, seat), count), true);
        }
        if (before != null && posts.postOf(before.id()) == null) {
            source.sendSuccess(() -> Component.translatable("commands.bleach.gotei.seat.before", before.name()), true);
        }
        return count;
    }

    /**
     * Takes each member among these players out of its division, its seat, its service and any post with it. Anyone in none
     * is left alone, and if no one is in one, the command fails.
     */
    private static int leaveGotei(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!Gotei.enabled()) {
            source.sendFailure(Component.translatable("commands.bleach.gotei.off"));
            return 0;
        }
        DivisionPosts posts = DivisionPosts.get(source.getServer());
        int left = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (Gotei.division(data) == null) {
                continue;
            }
            Gotei.leave(player, data, posts);
            BleachNetwork.syncSoul(player, data);
            left++;
        }
        if (left == 0) {
            source.sendFailure(Component.translatable("commands.bleach.gotei.no_member"));
            return 0;
        }
        int count = left;
        source.sendSuccess(() -> Component.translatable("commands.bleach.gotei.leave.success", count), true);
        return count;
    }

    /**
     * Lists the posts that players hold, each with its holder's name when last seen, online or not, and whether the post lies
     * open for want of service. Of one division it lists both, held or not. Only the one who asked sees it.
     */
    private static int listGotei(CommandSourceStack source, @Nullable String name) {
        if (refusesGotei(source, name)) {
            return 0;
        }
        DivisionPosts posts = DivisionPosts.get(source.getServer());
        long now = BossLedger.now(source.getServer());
        int hours = BleachConfig.get(BleachConfig.POST_HOURS), held = 0;
        for (Division division : name == null ? Division.values() : new Division[] {Division.named(name)}) {
            for (int seat = ShinigamiProgress.Gotei.CAPTAIN; seat <= ShinigamiProgress.Gotei.LIEUTENANT; seat++) {
                DivisionPosts.Post post = new DivisionPosts.Post(division, seat);
                DivisionPosts.Holder holder = posts.holder(post);
                if (holder == null && name == null) {
                    continue;
                }
                boolean open = posts.open(post, now) && !Gotei.closed(post);
                Component who = holder != null && !open ? Component.literal(holder.name())
                        : holder != null ? Component.translatable("commands.bleach.gotei.list.open", holder.name(), hours)
                        : Component.translatable(Gotei.closed(post) ? "commands.bleach.gotei.list.canon"
                        : "commands.bleach.gotei.list.none");
                Component line = Component.translatable("commands.bleach.gotei.list.entry", Gotei.label(division, seat), who);
                source.sendSuccess(() -> line, false);
                held += holder == null ? 0 : 1;
            }
        }
        if (held == 0 && name == null) {
            source.sendSuccess(() -> Component.translatable("commands.bleach.gotei.list.empty"), false);
        }
        return held;
    }

    /** Empties a division's post and strikes its holder, here or away, who is a Third Seat at the next look at them. */
    private static int vacateGotei(CommandContext<CommandSourceStack> context, int seat) {
        CommandSourceStack source = context.getSource();
        String name = StringArgumentType.getString(context, "division");
        if (refusesGotei(source, name)) {
            return 0;
        }
        Component post = Gotei.label(Division.named(name), seat);
        DivisionPosts.Holder holder = DivisionPosts.get(source.getServer())
                .vacate(new DivisionPosts.Post(Division.named(name), seat));
        if (holder == null) {
            source.sendFailure(Component.translatable("commands.bleach.gotei.vacate.empty", post));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.bleach.gotei.vacate.success", holder.name(), post), true);
        return 1;
    }

    /** What follows {@code /bleach gotei order}: the players, then a kind of order, a duty, or a way to end what is out. */
    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> missions() {
        LiteralArgumentBuilder<CommandSourceStack> give = Commands.literal("give");
        for (Mission mission : Mission.values()) {
            give.then(Commands.literal(mission.getSerializedName()).executes(context -> moved(context, "mission.give", "mission.give.failed",
                    player -> Missions.give(player, SoulLogic.get(player), mission))));
        }
        return Commands.argument("players", EntityArgument.players()).then(give)
                .then(Commands.literal("done").executes(context -> moved(context, "mission.done", "mission.done.failed",
                        player -> Missions.finish(player, SoulLogic.get(player)))))
                .then(Commands.literal("new").executes(context -> moved(context, "mission.anew", "mission.anew.failed",
                        player -> Missions.anew(player, SoulLogic.get(player)))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> pets() {
        LiteralArgumentBuilder<CommandSourceStack> give = Commands.literal("give"), forget = Commands.literal("forget"), hearts = Commands.literal("hearts");
        for (PetKind kind : PetKind.values()) {
            give.then(Commands.literal(kind.getSerializedName()).executes(context -> moved(context, "pet.give", "pet.give.failed", player -> {
                boolean friends = Pets.befriend(player, kind, null);
                Pets.look(player);
                return friends;
            })));
            forget.then(Commands.literal(kind.getSerializedName()).executes(context -> moved(context, "pet.forget", "pet.failed", player -> Pets.forget(player, kind))));
            hearts.then(Commands.literal(kind.getSerializedName()).then(Commands.argument("hearts", IntegerArgumentType.integer(1, Pet.MOST_HEARTS)).executes(context ->
                    moved(context, "pet.hearts", "pet.failed", player -> Pets.setHearts(player, kind, IntegerArgumentType.getInteger(context, "hearts"))))));
        }
        return Commands.argument("players", EntityArgument.players()).then(give).then(forget).then(hearts)
                .then(Commands.literal("hungry").executes(context -> moved(context, "pet.hungry", "pet.none_along", Pets::starve)))
                .then(Commands.literal("gift").executes(context -> moved(context, "pet.gift", "pet.none_along", Pets::giftNow)))
                .then(Commands.literal("wild").executes(context -> moved(context, "pet.wild", "pet.wild.failed", player -> WildPets.come(player) != null)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> rides() {
        LiteralArgumentBuilder<CommandSourceStack> give = Commands.literal("give"), forget = Commands.literal("forget"), hearts = Commands.literal("hearts");
        for (RideKind kind : RideKind.values()) {
            give.then(Commands.literal(kind.getSerializedName()).executes(context -> moved(context, "ride.give", "ride.give.failed", player -> Rides.befriend(player, kind, null))));
            forget.then(Commands.literal(kind.getSerializedName()).executes(context -> moved(context, "ride.forget", "ride.failed", player -> Rides.forget(player, kind))));
            hearts.then(Commands.literal(kind.getSerializedName()).then(Commands.argument("hearts", IntegerArgumentType.integer(1, Ride.MOST_HEARTS)).executes(context ->
                    moved(context, "ride.hearts", "ride.failed", player -> Rides.setHearts(player, kind, IntegerArgumentType.getInteger(context, "hearts"))))));
        }
        return Commands.argument("players", EntityArgument.players()).then(give).then(forget).then(hearts)
                .then(Commands.literal("wild").executes(context -> moved(context, "ride.wild", "ride.wild.failed", player -> WildRides.come(player) != null)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> fishes() {
        LiteralArgumentBuilder<CommandSourceStack> give = Commands.literal("give"), bite = Commands.literal("bite");
        for (SpiritFish fish : SpiritFish.values()) {
            give.then(Commands.literal(fish.getSerializedName()).executes(context -> moved(context, "fish.give", "fish.failed", player -> Fishing.give(player, fish))));
            bite.then(Commands.literal(fish.getSerializedName()).executes(context -> moved(context, "fish.bite", "fish.bite.failed",
                    player -> player.fishing instanceof SpiritFloat thrown && thrown.biteNow(fish))));
        }
        give.then(Commands.literal("all").executes(context -> moved(context, "fish.give", "fish.failed", player -> {
            for (SpiritFish fish : SpiritFish.values()) {
                Fishing.give(player, fish);
            }
            return true;
        })));
        return Commands.argument("players", EntityArgument.players()).then(give).then(bite)
                .then(Commands.literal("forget").executes(context -> moved(context, "fish.forget", "fish.failed", Fishing::forget)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> goteiOrders() {
        RequiredArgumentBuilder<CommandSourceStack, EntitySelector> players =
                Commands.argument("players", EntityArgument.players());
        for (Orders.Kind kind : Orders.Kind.values()) {
            players.then(Commands.literal(kind.getSerializedName()).executes(context ->
                    orderGotei(context, "given", "no_member", (player, data) -> Orders.give(player, data, kind))));
        }
        return players.then(Commands.literal("duty").executes(context ->
                        orderGotei(context, "given", "no_member", Orders::giveDuty)))
                .then(Commands.literal("done").executes(context ->
                        orderGotei(context, "done", "order.none", Orders::finish)))
                .then(Commands.literal("drop").executes(context ->
                        orderGotei(context, "drop", "order.none", (player, data) -> Orders.drop(data))));
    }

    /**
     * Does this to the orders of these players: gives each member one, over any it has out, or ends those that are out, as
     * finished or as if never given. If it reaches none of them, the command fails, saying why.
     */
    private static int orderGotei(CommandContext<CommandSourceStack> context, String success, String failure,
                                  BiPredicate<Player, SoulData> change) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (refusesGotei(source, null)) {
            return 0;
        }
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (change.test(player, data)) {
                BleachNetwork.syncSoul(player, data);
                changed++;
            }
        }
        if (changed == 0) {
            source.sendFailure(Component.translatable("commands.bleach.gotei." + failure));
            return 0;
        }
        int count = changed;
        source.sendSuccess(() -> Component.translatable("commands.bleach.gotei.order." + success, count), true);
        return count;
    }

    /** Begins this soul's bout with the division's officer nearest it ({@link Bout#begin}), or says why it may have none. */
    private static int beginBout(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        DivisionOfficer officer = Bout.officerNear(player);
        Bout.Start start = Bout.begin(player, officer, player.level().getGameTime());
        if (start != Bout.Start.STARTED) {
            refuseArts(context.getSource(), player, Component.translatable(start.key()));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.gotei.bout.success",
                player.getDisplayName(), officer.getDisplayName()), true);
        return 1;
    }

    /** Calls this soul's bout off, which costs it no try. */
    private static int stopBout(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        if (!Bout.end(player, Bout.End.CALLED_OFF)) {
            refuseArts(context.getSource(), player, Component.translatable("commands.bleach.gotei.bout.none"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.gotei.bout.stopped",
                player.getDisplayName()), true);
        return 1;
    }

    /** Refuses a command about the posts or orders while the ranks are off, or of a division there is not. */
    private static boolean refusesGotei(CommandSourceStack source, @Nullable String division) {
        Component refusal = !Gotei.enabled() ? Component.translatable("commands.bleach.gotei.off")
                : division != null && Division.named(division) == null
                ? Component.translatable("commands.bleach.unknown_division", division) : null;
        if (refusal != null) {
            source.sendFailure(refusal);
        }
        return refusal != null;
    }

    // ---- /bleach bait ----

    /**
     * A Hollow Bait action for each player's site. {@code start} opens one where they stand, as if
     * they had crushed a bait: only another world or Peaceful refuses it, a site they already own is
     * stopped first, and it counts as a crush. {@code stop} ends their site; {@code wave} sends a wave
     * now, still within the cap on Hollows, at them if they are hunted there; {@code finale} cracks
     * the sky over their bait now; {@code status} says how it stands.
     */
    private static int bait(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
        BaitAction action = byName(BaitAction.values(), name);
        CommandSourceStack source = context.getSource();
        if (action == null) {
            source.sendFailure(Component.translatable("argument.enum.invalid", name));
            return 0;
        }
        // A wave's Hollows, like the ones a bait draws, would vanish at once.
        if ((action == BaitAction.START || action == BaitAction.WAVE)
                && peaceful(source, "commands.bleach.garganta.peaceful")) {
            return 0;
        }
        ServerLevel overworld = source.getServer().overworld();
        BaitSites sites = BaitSites.get(source.getServer());
        int done = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            if (baitFor(source, overworld, sites, player, action)) {
                done++;
            }
        }
        String key = switch (action) {
            case START -> "commands.bleach.bait.started";
            case STOP -> "commands.bleach.bait.stopped";
            case WAVE -> "commands.bleach.bait.wave";
            case FINALE -> "commands.bleach.bait.finale";
            case STATUS -> null;
        };
        int count = done;
        if (count > 0 && key != null) {
            source.sendSuccess(() -> Component.translatable(key, count), true);
        }
        return count;
    }

    /** Does one bait action for one player, or says why it cannot. Sites live in the Overworld. */
    private static boolean baitFor(CommandSourceStack source, ServerLevel overworld, BaitSites sites,
                                   ServerPlayer player, BaitAction action) {
        long now = overworld.getGameTime();
        if (action == BaitAction.START) {
            SoulData data = SoulLogic.get(player);
            if (BaitEvents.crushRefusal(player, data, player.blockPosition(), true) != null
                    || BaitEvents.start(player, player.blockPosition(), false, null, now) == null) {
                source.sendFailure(Component.translatable("commands.bleach.bait.failed", player.getDisplayName()));
                return false;
            }
            HollowBaitItem.countCrush(player, data);
            BleachNetwork.syncSoul(player, data);
            return true;
        }
        BaitSite site = sites.ownedBy(player.getUUID());
        // A contest is a site too, but has no sky to crack.
        if (site == null || (action == BaitAction.FINALE && site.contest())) {
            source.sendFailure(Component.translatable("commands.bleach.bait.none", player.getDisplayName()));
            return false;
        }
        switch (action) {
            case STOP -> BaitEvents.end(overworld, sites, site, BaitLogic.End.STOPPED);
            case WAVE -> {
                if (BaitEvents.wave(overworld, sites, site, now, waveSouls(overworld, site, player)) == 0) {
                    source.sendFailure(Component.translatable("commands.bleach.garganta.failed", player.getDisplayName()));
                    return false;
                }
            }
            case FINALE -> {
                if (!BaitEvents.startFinale(overworld, sites, site, now)) {
                    source.sendFailure(Component.translatable("commands.bleach.garganta.failed", player.getDisplayName()));
                    return false;
                }
            }
            case STATUS -> source.sendSuccess(() -> baitStatus(player, site), false);
            case START -> {
                // Handled above.
            }
        }
        return true;
    }

    /**
     * The souls a commanded wave counts as hunted: the site's own, all of them the player when the
     * player is among them, so the wave comes for them. The list keeps its length, so the cap on the
     * site's Hollows is the one those souls give.
     */
    private static List<? extends Player> waveSouls(ServerLevel level, BaitSite site, ServerPlayer player) {
        List<Player> hunted = BaitEvents.hunted(level, site);
        boolean huntedHere = hunted.stream().anyMatch(soul -> soul.getUUID().equals(player.getUUID()));
        return huntedHere ? Collections.nCopies(hunted.size(), player) : hunted;
    }

    private static Component baitStatus(ServerPlayer player, BaitSite site) {
        return Component.translatable("commands.bleach.bait.status", player.getDisplayName(), site.arrived(),
                site.waves(), site.ownerKills(), site.rivalKills(), baitTimeLeft(site),
                site.frozenTicks() > 0 ? Component.translatable("commands.bleach.bait.frozen") : Component.empty());
    }

    /** Lists every open site: whose it is, where, what kind, how many Hollows have come and how long it has left. */
    private static int baitList(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        List<BaitSite> all = List.copyOf(BaitSites.get(server).all());
        source.sendSuccess(() -> Component.translatable("commands.bleach.bait.list", all.size()), false);
        for (BaitSite site : all) {
            ServerPlayer owner = server.getPlayerList().getPlayer(site.owner());
            Component who = owner != null ? owner.getDisplayName() : Component.literal(site.owner().toString());
            BlockPos centre = site.centre();
            String kind = site.contest() ? "contest" : site.inFinale() ? "finale" : "bait";
            Component entry = Component.translatable("commands.bleach.bait.list_entry", who,
                    Component.translatable("chat.coordinates", centre.getX(), centre.getY(), centre.getZ()), kind,
                    site.arrived(), baitTimeLeft(site));
            source.sendSuccess(() -> entry, false);
        }
        return all.size();
    }

    private static String baitTimeLeft(BaitSite site) {
        return QuincyArtsLogic.formatTicks(site.durationTicks() - site.activeTicks());
    }

    // ---- /bleach npc ----

    /**
     * Sends a visiting Quincy to each player now, with none of a visit's gates, chance or cooldown:
     * the Elder, for whatever reason he would come (with none he still comes, with nothing to give),
     * or the Hunter, near them but not for a contest. Either way the visit counts as a natural one:
     * the player is told, and the wait before the next one starts. Each needs open ground near the
     * player.
     */
    private static int spawnNpc(CommandContext<CommandSourceStack> context, boolean elder) throws CommandSyntaxException {
        int sent = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            ServerLevel level = player.serverLevel();
            long now = level.getGameTime();
            QuincyNpc npc;
            if (elder) {
                QuincyNpcLogic.Visit reason = QuincyNpcLogic.visitReason(data, now,
                        QuincyArtsLogic.gloveDay(now, level.getDayTime()));
                npc = QuincyNpcEvents.spawnElder(player, data, reason, now);
            } else {
                npc = QuincyNpcEvents.spawnHunter(level, player, player, now);
            }
            if (npc == null) {
                context.getSource().sendFailure(Component.translatable("commands.bleach.npc.failed",
                        player.getDisplayName()));
                continue;
            }
            if (!elder) {
                // Met as when he follows a Garganta: noted, and told. The Elder's visit does both itself.
                HuntRecord hunt = data.hunt();
                data.setHunt(hunt.withBait(hunt.bait().withHunterMet(true).withLastHunterAt(now)));
                player.sendSystemMessage(Component.translatable("message.bleach.hunter.arrives")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
            BleachNetwork.syncSoul(player, data);
            sent++;
        }
        if (sent == 0) {
            return 0;
        }
        int count = sent;
        Component kind = elder ? ModEntities.QUINCY_ELDER.get().getDescription()
                : ModEntities.QUINCY_HUNTER.get().getDescription();
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.npc.spawned", kind, count), true);
        return count;
    }

    /**
     * Sets each player's state. {@code arrancar} makes one through the tear's own road, blade and all, unless it
     * is one already; any other state ends an Arrancar's release first and puts its body right after.
     */
    private static int setState(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "state");
        SoulState state = byName(SoulState.values(), name);
        if (state == null) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.unknown_state", name));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            if (state == SoulState.ARRANCAR) {
                if (!ArrancarLogic.isArrancar(data)) {
                    ArrancarEvents.become(player, data, ArrancarLogic.originFor(data), false);
                }
                continue;
            }
            boolean was = ArrancarLogic.isArrancar(data);
            if (was) {
                ResurreccionEvents.end(player, data, player.level().getGameTime(), null);
            }
            SoulLogic.changeState(data, state);
            if (was) {
                HollowBody.reconcile(player, data);
            }
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.soul.success",
                state.displayName(), players.size()), true);
        return players.size();
    }

    private static int enroll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int enrolled = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (data.state() == SoulState.RUKONGAI) {
                ShinigamiLogic.enroll(data);
                Milestones.check(player, data);
                enrolled++;
            }
        }
        if (enrolled == 0) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.enroll.not_soul"));
            return 0;
        }
        int count = enrolled;
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.enroll.success", count), true);
        return count;
    }

    /**
     * Begins each student's field trial where it stands, past the exams' mark and a failed day's wait; refuses, saying
     * why, a soul that is no student, one on the death screen, one out of the Human World and one whose trial is under
     * way.
     */
    private static int trial(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int begun = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            String refusal = !ShinigamiLogic.isStudent(SoulLogic.get(player)) ? "commands.bleach.trial.not_student"
                    : !player.isAlive() ? "commands.bleach.trial.dead"
                    : player.level().dimension() != Level.OVERWORLD ? "commands.bleach.trial.not_human_world"
                    : FieldTrialEvents.running(player) ? "commands.bleach.trial.running" : null;
            if (refusal != null) {
                context.getSource().sendFailure(Component.translatable(refusal, player.getDisplayName()));
                continue;
            }
            FieldTrialEvents.begin(player, player.level().getGameTime());
            begun++;
        }
        int count = begun;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.trial.success", count), true);
        }
        return count;
    }

    /** Sets maximum reiryoku and either refills it ({@code current < 0}) or sets the current amount too. */
    private static int setReiryoku(CommandContext<CommandSourceStack> context, float current)
            throws CommandSyntaxException {
        float max = FloatArgumentType.getFloat(context, "max");
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            if (!data.isInitialized()) {
                data.markInitialized();
            }
            data.setMaxReiryoku(max);
            data.setReiryoku(current < 0.0F ? max : current);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.reiryoku.success",
                format(max), players.size()), true);
        return players.size();
    }

    private static int setStat(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "stat");
        Stat stat = byName(Stat.values(), name);
        if (stat == null) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.unknown_stat", name));
            return 0;
        }
        int level = Math.min(IntegerArgumentType.getInteger(context, "level"), SoulLogic.maxStatLevel());
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            data.setLevel(stat, level);
            SoulLogic.applyStatModifiers(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.stat.success",
                stat.displayName(), level, players.size()), true);
        return players.size();
    }

    private static int setTier(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "path");
        PowerPath path = byName(PowerPath.values(), name);
        if (path == null) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.unknown_path", name));
            return 0;
        }
        int tier = IntegerArgumentType.getInteger(context, "tier");
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            // A Complete Fullbringer set back below Complete masters it again from the start, not at its next point.
            if (path == PowerPath.FULLBRING && FullbringLogic.isComplete(data) && tier < FullbringLogic.COMPLETE) {
                data.setFullbring(data.fullbring().withMastery(0).withRegained(false));
            }
            data.setTier(path, tier);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.tier.success",
                path.displayName(), tier, players.size()), true);
        return players.size();
    }

    /** Sets how long a Plus's Chain of Fate has left, lengthening the whole chain if needed. */
    private static int setChain(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int seconds = IntegerArgumentType.getInteger(context, "seconds");
        int ticks = (int) Math.min(Integer.MAX_VALUE, seconds * 20L);
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (data.state() != SoulState.PLUS) {
                continue;
            }
            if (ticks > data.chainMaxTicks()) {
                data.startChain(ticks);
            } else {
                data.setChainTicks(ticks);
            }
            changed++;
        }
        if (changed == 0) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.chain.not_plus"));
            return 0;
        }
        int count = changed;
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.chain.success",
                seconds, count), true);
        return count;
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            // What the old soul had released goes with it, so nothing it held lingers on the body.
            ShikaiEvents.forceSeal(player, SoulLogic.get(player), null);
            ResurreccionEvents.end(player, SoulLogic.get(player), player.level().getGameTime(), null);
            QuincyArtsEvents.endAll(player, SoulLogic.get(player));
            QuincyRansotengai.closeTrial(player, SoulLogic.get(player));
            DevourEvents.stopDevour(player, SoulLogic.get(player), null, player.level().getGameTime());
            DevourEvents.stopGnaw(SoulLogic.get(player));
            HollowCero.cancel(player, SoulLogic.get(player));
            GranReyCero.cancel(player, SoulLogic.get(player));
            KidoEvents.dropGather(player, SoulLogic.get(player));
            HollowBody.leaveBodyIfWorn(player, SoulLogic.get(player));
            VisoredEvents.endAll(player, SoulLogic.get(player), player.level().getGameTime());
            FieldTrialEvents.forget(player);
            OwnSwords.forget(player);
            SoulData fresh = new SoulData();
            QuincyArtsLogic.keepLandingGrace(QuincyArtsLogic.arts(SoulLogic.get(player)), fresh);
            player.setData(SoulAttachments.SOUL, fresh);
            SoulEvents.refresh(player);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.reset.success",
                players.size()), true);
        return players.size();
    }

    // ---- /bleach zanpakuto ----

    /** Sets the Asauchi bond straight, with no gates or multiplier. A full bond locks in the spirit. */
    private static int setBond(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int value = IntegerArgumentType.getInteger(context, "bond");
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            data.setZanpakuto(data.zanpakuto().withBond(value).withWhispered(ZanpakutoLogic.quarterOf(value)));
            if (value >= ZanpakutoBond.FULL) {
                ZanpakutoEvents.ensureSpirit(player, data);
            }
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.zanpakuto.bond",
                value, players.size()), true);
        return players.size();
    }

    /** Sets the raw leaning towards one kind of spirit, or the points of one nature. */
    private static int setAffinity(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "type");
        ZanpakutoType type = byName(ZanpakutoType.values(), name);
        Nature nature = byName(Nature.values(), name);
        if (type == null && nature == null) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.unknown_type", name));
            return 0;
        }
        int value = IntegerArgumentType.getInteger(context, "value");
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            ZanpakutoBond bond = data.zanpakuto();
            data.setZanpakuto(type != null ? bond.withAffinity(type, value) : bond.withAffinity(nature, value));
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.zanpakuto.affinity",
                type != null ? type.displayName() : name, value, players.size()), true);
        return players.size();
    }

    /**
     * Sets the spirit the blade becomes, which Jinzen then does not ask a nameless soul about. A soul that already knows
     * its name learns the new one's instead, and its blades take the new spirit's form at once.
     */
    private static int setSpirit(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, "spirit");
        Optional<ZanpakutoSpirit> spirit = ZanpakutoSpirits.get(context.getSource().getLevel(), id);
        if (spirit.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.unknown_spirit", id.toString()));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            boolean changed = !data.zanpakuto().spirit().equals(Optional.of(id));
            ZanpakutoBond bond = data.zanpakuto().withSpirit(Optional.of(id));
            if (bond.named()) {
                ShikaiEvents.forceSeal(player, data, null);
                if (changed) {
                    // A new spirit starts over: its first release, its technique and its Bankai are still to come.
                    bond = bond.withFirstReleaseDone(false).withGetsugaFired(0).withGetsugaNamed(false)
                            .withBankai(BankaiRecord.NONE);
                }
                bond = bond.asNamed(spirit.get().name().copy().withColor(spirit.get().colour()), spirit.get().isConstant());
            } else {
                bond = bond.withBankai(bond.bankai().withAnswered(Optional.of(id)));
            }
            data.setZanpakuto(bond);
            ZanpakutoEvents.reconcile(player, data);
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.zanpakuto.spirit",
                id.toString(), players.size()), true);
        return players.size();
    }

    /**
     * Teaches the name as if the spirit's test was passed: the bond fills, a spirit is chosen if there
     * is none, and the blade in hand, the first nameless Asauchi carried or a new one is bound.
     */
    private static int learnName(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int named = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            data.setZanpakuto(data.zanpakuto().withBond(ZanpakutoBond.FULL).withWhispered(4));
            ZanpakutoEvents.ensureSpirit(player, data);
            Optional<ResourceLocation> id = data.zanpakuto().spirit();
            Optional<ZanpakutoSpirit> spirit = ZanpakutoSpirits.get(player.level(), id);
            if (spirit.isEmpty()) {
                BleachNetwork.syncSoul(player, data);
                context.getSource().sendFailure(Component.translatable("commands.bleach.zanpakuto.name.failed",
                        player.getDisplayName()));
                continue;
            }
            ItemStack stack = bladeToName(player);
            boolean fresh = stack.isEmpty();
            if (fresh) {
                stack = new ItemStack(ModItems.ASAUCHI.get());
            }
            ZanpakutoEvents.learnName(player, data, id.get(), spirit.get(), stack);
            if (fresh && !player.getInventory().add(stack) && !stack.isEmpty()) {
                player.drop(stack, false);
            }
            BleachNetwork.syncSoul(player, data);
            named++;
        }
        if (named == 0) {
            return 0;
        }
        int count = named;
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.zanpakuto.name", count), true);
        return count;
    }

    /** The nameless Asauchi or own blade in hand, else the first one carried, else none. */
    private static ItemStack bladeToName(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (ZanpakutoLogic.isUnboundAsauchi(held) || ZanpakutoLogic.isOwnBlade(held, player)) {
            return held;
        }
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (ZanpakutoLogic.isUnboundAsauchi(stack) || ZanpakutoLogic.isOwnBlade(stack, player)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Seals the zanpakutō. A constant release, which never seals otherwise, goes back to waiting for
     * its first release, so it can be replayed.
     */
    private static int sealZanpakuto(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            // A constant release is sealed below, so its Bankai is not told it falls back to Shikai.
            ShikaiEvents.forceSeal(player, data, data.zanpakuto().constant() ? null : "message.bleach.shikai.sealed");
            if (data.zanpakuto().constant()) {
                data.setZanpakuto(data.zanpakuto().withFirstReleaseDone(false));
                Inventory inventory = player.getInventory();
                for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                    unreleaseConstant(player, inventory.getItem(slot));
                }
            }
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.zanpakuto.seal",
                players.size()), true);
        return players.size();
    }

    /** Puts a released constant blade of the player's own back in its sealed form. */
    private static void unreleaseConstant(ServerPlayer player, ItemStack stack) {
        ZanpakutoBlade blade = ZanpakutoItem.blade(stack);
        if (!ZanpakutoLogic.isOwnBlade(stack, player) || !blade.released() || !blade.constant()) {
            return;
        }
        Optional<ZanpakutoSpirit> spirit = ZanpakutoSpirits.get(player.level(), blade.spirit());
        if (spirit.isPresent()) {
            ZanpakutoItem.setReleased(stack, spirit.get(), false);
        } else {
            ZanpakutoItem.applyForm(stack, ZanpakutoSpirit.Form.ASAUCHI);
            stack.set(ModComponents.ZANPAKUTO_BLADE.get(), blade.withStage(ZanpakutoStage.SEALED));
        }
    }

    /**
     * Grants Bankai as if the spirit had been subjugated, by the name its spirit gives it, or takes it away and starts
     * the road to it over. Grant says why it passes over a soul without a Shinigami's power, one that does not know its
     * zanpakutō's name, one that has Bankai already and one whose spirit has none in this world, and counts the rest;
     * revoke never refuses and counts every soul named, as seal and reset do. Grant changes no blade; revoke ends a
     * Bankai that is released, back to the Shikai under it.
     */
    private static int bankai(CommandContext<CommandSourceStack> context, boolean grant) throws CommandSyntaxException {
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (grant) {
                Component refusal = grantBankai(player, data);
                if (refusal != null) {
                    refuseArts(context.getSource(), player, refusal);
                    continue;
                }
            } else {
                ShikaiEvents.endBankai(player, data, ShikaiEvents.BANKAI_ENDED);
                BankaiLogic.forget(data);
            }
            BleachNetwork.syncSoul(player, data);
            changed++;
        }
        int count = changed;
        if (count > 0) {
            String key = grant ? "commands.bleach.zanpakuto.bankai.grant" : "commands.bleach.zanpakuto.bankai.revoke";
            context.getSource().sendSuccess(() -> Component.translatable(key, count), true);
        }
        return count;
    }

    /** Sets how well each soul has mastered its Bankai: as if it had fought in it just so long. None for one without. */
    private static int setBankaiMastery(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int stage = IntegerArgumentType.getInteger(context, "stage"), changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            ZanpakutoBond bond = data.zanpakuto();
            if (!bond.bankai().achieved()) {
                refuseArts(context.getSource(), player, Component.translatable("commands.bleach.zanpakuto.bankai.mastery.none"));
                continue;
            }
            data.setZanpakuto(bond.withBankai(bond.bankai().withMastery(BankaiMastery.ticksFor(stage))));
            BleachNetwork.syncSoul(player, data);
            changed++;
        }
        int count = changed;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.zanpakuto.bankai.mastery", stage,
                    count), true);
        }
        return count;
    }

    /** Gives one soul its Bankai now, or says why it cannot. */
    @Nullable
    private static Component grantBankai(ServerPlayer player, SoulData data) {
        ZanpakutoBond bond = data.zanpakuto();
        if (!ZanpakutoLogic.canWield(data)) {
            return Component.translatable("commands.bleach.zanpakuto.bankai.no_power");
        }
        if (!bond.named()) {
            return Component.translatable("commands.bleach.zanpakuto.bankai.nameless");
        }
        if (Medallion.giveBack(player, "message.bleach.medallion.back")) {
            return null;
        }
        if (bond.bankai().achieved()) {
            return Component.translatable("commands.bleach.zanpakuto.bankai.already");
        }
        Optional<Component> name = ZanpakutoSpirits.get(player.level(), bond.spirit()).flatMap(BankaiLogic::nameOf);
        if (name.isEmpty()) {
            return Component.translatable("commands.bleach.zanpakuto.bankai.none");
        }
        BankaiLogic.reach(data, name.get(), player.level().getGameTime());
        return null;
    }

    /**
     * Draws each soul's zanpakutō spirit out before it ({@link Materialisation#callOut}), saying why it passes over a
     * soul it cannot, and counts the rest.
     */
    private static int callSpirit(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int called = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            Materialisation.Call call = Materialisation.callOut(player);
            if (call == Materialisation.Call.CALLED) {
                called++;
            } else {
                refuseArts(context.getSource(), player, Component.translatable(call.key()));
            }
        }
        int count = called;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.zanpakuto.bankai.spirit",
                    count), true);
        }
        return count;
    }

    /**
     * Begins each soul's Bankai trial where it stands ({@link BankaiTrial#begin}), saying why it passes over a soul it
     * cannot, and counts the rest. It skips no rule of the trial's.
     */
    private static int beginBankaiTrial(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int begun = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            BankaiTrial.Start start = BankaiTrial.begin(player, player.level().getGameTime());
            if (start == BankaiTrial.Start.STARTED) {
                begun++;
            } else {
                refuseArts(context.getSource(), player, Component.translatable(start.key()));
            }
        }
        int count = begun;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.zanpakuto.bankai.trial",
                    count), true);
        }
        return count;
    }

    /** The design that a player has, or a plain one, with whatever of it this command names changed: a part, a colour, a name. */
    private static <T> T designed(CommandContext<CommandSourceStack> context, Codec<T> codec, T was) {
        CompoundTag said = CompoundTagArgument.getCompoundTag(context, "design");
        return codec.encodeStart(NbtOps.INSTANCE, was).map(tag -> ((CompoundTag) tag).merge(said))
                .flatMap(tag -> codec.parse(NbtOps.INSTANCE, tag)).result().orElse(was);
    }

    /** Gives each a Hollow of its own making, this way from the one it has, or takes that from it. */
    private static int ownHollow(CommandContext<CommandSourceStack> context, Function<HollowDesign, Optional<HollowDesign>> how)
            throws CommandSyntaxException {
        int done = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            Optional<HollowDesign> next = how.apply(data.hollow().design().orElse(HollowDesign.PLAIN));
            OwnHollows.rested(data); // Nobody has to wait for an operator.
            String no = OwnHollows.make(player, data, next);
            if (no != null) {
                context.getSource().sendFailure(Component.translatable("commands.bleach.hollow.own.not", player.getDisplayName(),
                        OwnHollows.told(no, data, player.level().getGameTime())));
                continue;
            }
            done++;
            context.getSource().sendSuccess(() -> next.isEmpty()
                    ? Component.translatable("commands.bleach.hollow.own.forgot", player.getDisplayName())
                    : Component.translatable("commands.bleach.hollow.own.made", player.getDisplayName(), next.get().name()), true);
        }
        return done;
    }

    /** The same of a Fullbringer's Fullbring. */
    private static int ownFullbring(CommandContext<CommandSourceStack> context, Function<FullbringDesign, Optional<FullbringDesign>> how) throws CommandSyntaxException {
        int done = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            Optional<FullbringDesign> next = how.apply(data.fullbring().design().orElse(FullbringDesign.PLAIN));
            OwnFullbrings.rested(data); // Nobody has to wait for an operator.
            String no = OwnFullbrings.make(player, data, next);
            if (no != null) {
                context.getSource().sendFailure(Component.translatable("commands.bleach.fullbring.own.not", player.getDisplayName(),
                        OwnFullbrings.told(no, data, player.level().getGameTime())));
                continue;
            }
            done++;
            context.getSource().sendSuccess(() -> next.isEmpty()
                    ? Component.translatable("commands.bleach.fullbring.own.forgot", player.getDisplayName())
                    : Component.translatable("commands.bleach.fullbring.own.made", player.getDisplayName(), next.get().name()), true);
        }
        return done;
    }

    /** The same of a Quincy's spirit bow. */
    private static int ownBow(CommandContext<CommandSourceStack> context, Function<BowDesign, Optional<BowDesign>> how) throws CommandSyntaxException {
        int done = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            Optional<BowDesign> next = how.apply(data.quincy().bow().orElse(BowDesign.PLAIN));
            OwnBows.rested(data); // Nobody has to wait for an operator.
            String no = OwnBows.make(player, data, next);
            if (no != null) {
                context.getSource().sendFailure(Component.translatable("commands.bleach.quincy.own.not", player.getDisplayName(),
                        OwnBows.told(no, data, player.level().getGameTime())));
                continue;
            }
            done++;
            context.getSource().sendSuccess(() -> next.isEmpty()
                    ? Component.translatable("commands.bleach.quincy.own.forgot", player.getDisplayName())
                    : Component.translatable("commands.bleach.quincy.own.made", player.getDisplayName(), next.get().name()), true);
        }
        return done;
    }

    /** Gives each a sword of its own making, this way from the one it has, or, with none, puts that to sleep. Nobody has to wait. */
    private static int ownSword(CommandContext<CommandSourceStack> context, @Nullable UnaryOperator<SwordDesign> how)
            throws CommandSyntaxException {
        int done = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            long now = player.level().getGameTime();
            OwnSwords.rested(player);
            SwordDesign next = how == null ? null : how.apply(OwnSwords.design(player).orElse(SwordDesign.PLAIN));
            String no = next == null ? OwnSwords.sleep(player, data, now) : OwnSwords.make(player, data, next, now);
            if (no != null) {
                context.getSource().sendFailure(Component.translatable("commands.bleach.zanpakuto.own.not", player.getDisplayName(),
                        OwnSwords.told(no, player, now)));
                continue;
            }
            done++;
            context.getSource().sendSuccess(() -> next == null
                    ? Component.translatable("commands.bleach.zanpakuto.own.slept", player.getDisplayName())
                    : Component.translatable("commands.bleach.zanpakuto.own.made", player.getDisplayName(), next.name()), true);
        }
        return done;
    }

    /** Forgets the bond, the leaning and the name. The soul's blades go back to nameless Asauchi. */
    private static int resetZanpakuto(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            ShikaiEvents.forceSeal(player, data, null);
            if (data.jinzen() != null) {
                player.stopUsingItem();
                JinzenLogic.end(player, data);
            }
            data.setZanpakuto(ZanpakutoBond.NONE);
            OwnSwords.forget(player);
            ShikaiEvents.forgetWaits(data);
            ZanpakutoEvents.reconcile(player, data);
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.zanpakuto.reset",
                players.size()), true);
        return players.size();
    }

    // ---- /bleach visored ----

    /**
     * Drives the road to a Visored one step at a time: {@code root} plants the Hollow now, with its signs;
     * {@code ready} also lets it be faced now, or a Visored call its mask again now; {@code duel} starts the fight
     * where the player stands, rooting and readying as needed, though never on Peaceful or with the path turned off;
     * {@code subdue} makes the soul a Visored, winning a fight under way; {@code mask} puts a Visored's mask on with
     * no cost and no wait, and {@code unmask} takes it off; {@code takeover} lets the Hollow seize the body now, with no
     * roll, health or spacing: the 5-second kind behind a mask that is on; never with the path off, unrooted, lent, in a
     * fight, in creative or spectator mode or held by Negación, nor on a beaten Hollow without its mask on; and
     * {@code reset} ends any takeover and fight, takes any mask off and takes the Hollow away.
     */
    private static int visored(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "action");
        VisoredAction action = byName(VisoredAction.values(), name);
        if (action == null) {
            context.getSource().sendFailure(Component.translatable("argument.enum.invalid", name));
            return 0;
        }
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            Component refusal = visoredFor(player, data, action, player.level().getGameTime());
            if (refusal != null) {
                refuseArts(context.getSource(), player, refusal);
                continue;
            }
            BleachNetwork.syncSoul(player, data);
            changed++;
        }
        int count = changed;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.visored.success",
                    action.getSerializedName(), count), true);
        }
        return count;
    }

    /** What {@code /bleach visored <players> full <does>} does to one Visored; false when it cannot be done now. */
    @FunctionalInterface
    private interface FullChange {
        boolean apply(ServerPlayer player, SoulData data, long now);
    }

    /**
     * The Hollow whole ({@link FullHollow}): has it come by itself, be won, come out under its host's hand, or be
     * forgotten. Refused for a soul that is no Visored.
     */
    private static int visoredFull(CommandContext<CommandSourceStack> context, String does, FullChange change)
            throws CommandSyntaxException {
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (!VisoredLogic.isVisored(data)) {
                refuseArts(context.getSource(), player, Component.translatable("message.bleach.visored.mask.not_subdued"));
            } else if (!change.apply(player, data, player.level().getGameTime())) {
                refuseArts(context.getSource(), player, Component.literal("refused"));
            } else {
                BleachNetwork.syncSoul(player, data);
                changed++;
            }
        }
        int count = changed;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.visored.success",
                    "full " + does, count), true);
        }
        return count;
    }

    /** Does one {@code visored} action for one player, or says why it cannot. */
    @Nullable
    private static Component visoredFor(ServerPlayer player, SoulData data, VisoredAction action, long now) {
        if (action != VisoredAction.DUEL && action != VisoredAction.RESET && !ShinigamiLogic.hasShinigamiPower(data)) {
            return Component.translatable("message.bleach.visored.no_power");
        }
        switch (action) {
            case ROOT, READY -> {
                if (!VisoredLogic.isRooted(data)) {
                    VisoredEvents.takeRoot(player, data, now);
                }
                ShinigamiProgress.Visored record = VisoredLogic.record(data);
                if (action == VisoredAction.READY) {
                    // A beaten Hollow's mask can be called now, its whole form too, and it can be faced for that.
                    VisoredLogic.setRecord(data, record.subdued() ? record.withMaskReadyAt(now)
                            .withFull(record.full().withDuelReadyAt(now).withReadyAt(now))
                            : record.withDuelReadyAt(now));
                }
            }
            case DUEL -> {
                String held = BankaiTrial.duelRefusal(player);
                if (held != null) {
                    return Component.translatable(held);
                }
                // The line the player would have seen on its action bar; a forced start is never NOT_READY.
                VisoredEvents.DuelStart start = VisoredEvents.beginDuel(player, data, now, true);
                if (start != VisoredEvents.DuelStart.STARTED) {
                    String key = start.messageKey();
                    return key != null
                            ? Component.translatable(key)
                            : Component.literal(start.name().toLowerCase(Locale.ROOT));
                }
            }
            case SUBDUE -> {
                if (VisoredEvents.isDuelling(player)) {
                    VisoredEvents.endDuel(player, data, VisoredEvents.DuelEnd.WIN, now);
                } else if (!VisoredLogic.record(data).subdued()) {
                    // The record only: a Hollow beaten by command never spoke, so it takes root without its signs.
                    if (!VisoredLogic.isRooted(data)) {
                        VisoredLogic.setRecord(data, VisoredLogic.record(data).withRootedAt(now));
                    }
                    VisoredEvents.subdue(player, data, now);
                }
            }
            case MASK -> {
                // The line the player would have seen; a forced mask is never HELD, WAITING or TOO_WEAK.
                VisoredEvents.MaskStart start = VisoredEvents.putOnMask(player, data, now, true);
                if (start != VisoredEvents.MaskStart.PUT_ON) {
                    String key = start.messageKey();
                    return key != null
                            ? Component.translatable(key)
                            : Component.literal(start.name().toLowerCase(Locale.ROOT));
                }
            }
            case UNMASK -> {
                if (!VisoredLogic.isMasked(data)) {
                    return Component.translatable("message.bleach.visored.mask.not_worn");
                }
                VisoredEvents.endMask(player, data, VisoredEvents.MaskEnd.TAKEN_OFF, now);
            }
            case TAKEOVER -> {
                if (!VisoredLogic.enabled()) {
                    return Component.translatable("message.bleach.visored.disabled");
                }
                // The kind that fits the soul: behind its mask if one is on, else the half mask, which a beaten Hollow
                // never forms.
                if (!VisoredEvents.startTakeover(player, data, VisoredLogic.isMasked(data), now)) {
                    return Component.literal("refused");
                }
            }
            case RESET -> {
                VisoredEvents.endAll(player, data, now);
                VisoredLogic.setRecord(data, ShinigamiProgress.Visored.NONE);
            }
        }
        return null;
    }

    /**
     * Sets how many seconds a soul's masks have been worn, which sets how long its next mask lasts; a mask on keeps
     * its length. Refused for a soul with no Shinigami power.
     */
    private static int visoredTrain(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        long ticks = IntegerArgumentType.getInteger(context, "seconds") * 20L;
        return setVisored(context, "train", record -> record.withMaskTrainedTicks(ticks));
    }

    /**
     * Sets the shape a soul's mask takes, whatever it had, at once for a mask that is on. Refused for a soul with no
     * Shinigami power.
     */
    private static int visoredShape(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "shape");
        VisoredMask shape = byName(VisoredMask.values(), name);
        if (shape == null) {
            context.getSource().sendFailure(Component.translatable("argument.enum.invalid", name));
            return 0;
        }
        return setVisored(context, "shape", record -> record.withMaskShape(Optional.of(shape)));
    }

    /** Changes the Visored record of each soul named that has a Shinigami's power, and says what was set for how many. */
    private static int setVisored(CommandContext<CommandSourceStack> context, String what,
                                  UnaryOperator<ShinigamiProgress.Visored> change) throws CommandSyntaxException {
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (!ShinigamiLogic.hasShinigamiPower(data)) {
                refuseArts(context.getSource(), player, Component.translatable("message.bleach.visored.no_power"));
                continue;
            }
            VisoredLogic.setRecord(data, change.apply(VisoredLogic.record(data)));
            BleachNetwork.syncSoul(player, data);
            changed++;
        }
        int count = changed;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.visored.success",
                    what, count), true);
        }
        return count;
    }

    // ---- /bleach body ----

    /** These souls leave their bodies, by the rules a soul leaves its own by; the first that cannot is named, and why. */
    private static int leaveBody(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int left = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            String refusal = SoulForm.leave(player, false);
            if (refusal == null) {
                left++;
            } else {
                context.getSource().sendFailure(Component.translatable("commands.bleach.body.refused",
                        player.getDisplayName(), SoulForm.line(refusal, player.getDisplayName())));
            }
        }
        return bodies(context, "leave", left);
    }

    /** These souls are in their bodies again, where the souls stand, wherever the bodies lay. */
    private static int returnToBody(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int back = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            if (SoulForm.recall(player)) {
                back++;
            } else {
                context.getSource().sendFailure(Component.translatable("commands.bleach.body.not_out",
                        player.getDisplayName()));
            }
        }
        return bodies(context, "return", back);
    }

    private static int bodies(CommandContext<CommandSourceStack> context, String action, int count) {
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.body." + action, count), true);
        }
        return count;
    }

    // ---- /bleach fullbring ----

    /**
     * Sets or clears the Fullbring birth trait, quietly, and settles the bloodline question as answered. Quincy
     * blood stays as it is, as a soul may have both. Clearing the trait of a soul whose Fullbring has awakened is
     * refused.
     */
    private static int setBorn(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "born");
        Toggle value = byName(Toggle.values(), name);
        if (value == null) {
            context.getSource().sendFailure(Component.translatable("argument.enum.invalid", name));
            return 0;
        }
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (value == Toggle.OFF && data.tier(PowerPath.FULLBRING) > 0) {
                context.getSource().sendFailure(Component.translatable("commands.bleach.fullbring.born.awakened",
                        player.getDisplayName()));
                continue;
            }
            data.setFullbring(data.fullbring().withBorn(value == Toggle.ON));
            data.setQuincy(data.quincy().withDecided(true));
            BleachNetwork.syncSoul(player, data);
            changed++;
        }
        int count = changed;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.fullbring.born",
                    value.getSerializedName(), count), true);
        }
        return count;
    }

    // ---- /bleach quincy ----

    /**
     * Settles the bloodline as if it had been chosen, but quietly: no word to the player and no Cross.
     * Awakened power cannot be left without blood, so taking the blood from an awakened Quincy is
     * refused, pointing to the reset.
     */
    private static int setBloodline(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "bloodline");
        Bloodline bloodline = byName(Bloodline.values(), name);
        if (bloodline == null) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.unknown_bloodline", name));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        int changed = 0;
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            if (bloodline == Bloodline.NONE && QuincyLogic.isAwakened(data)) {
                context.getSource().sendFailure(Component.translatable("commands.bleach.quincy.bloodline.awakened",
                        player.getDisplayName()));
                continue;
            }
            QuincyEvents.setBloodline(player, data, bloodline, false);
            BleachNetwork.syncSoul(player, data);
            changed++;
        }
        int count = changed;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.quincy.bloodline",
                    bloodline.displayName(), count), true);
        }
        return count;
    }

    /**
     * Sets Quincy training, then raises the tier to match as if it had been earned (with its title and
     * growth); a tier is never lowered. A soul without the blood, or one that may not awaken, only
     * keeps the points.
     */
    private static int setTraining(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int training = IntegerArgumentType.getInteger(context, "training");
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            data.setQuincy(data.quincy().withTraining(training));
            QuincyEvents.train(player, data, 0);
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.quincy.training",
                training, players.size()), true);
        return players.size();
    }

    /** Sets reishi, up to each soul's maximum: none at all before the power awakens. */
    private static int setReishi(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        float reishi = FloatArgumentType.getFloat(context, "reishi");
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            QuincyLogic.setReishi(data, reishi);
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.quincy.reishi",
                format(reishi), players.size()), true);
        return players.size();
    }

    /** Sets Hollow poison straight. Its stages, and anything they bring, follow on the next tick. */
    private static int setPoison(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        float poison = FloatArgumentType.getFloat(context, "poison");
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            data.setQuincy(data.quincy().withPoison(poison));
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.quincy.poison",
                format(poison), players.size()), true);
        return players.size();
    }

    /**
     * Calls on Blut, or lets it go, without the unlock, settling, poison and start-cost checks. Its
     * upkeep still applies: the next tick ends it for a soul that cannot use Quincy powers, is poisoned
     * past the block or has no reishi left.
     */
    private static int setBlut(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "blut");
        BlutMode mode = byName(BlutMode.values(), name);
        if (mode == null) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.unknown_blut", name));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            QuincyEvents.setBlut(player, data, mode, true);
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.quincy.blut",
                mode.displayName(), players.size()), true);
        return players.size();
    }

    /**
     * Sets the Sanrei Glove. {@code none} takes it off the hand with no glove given back and starts
     * its training over, though it still counts as handed down; {@code worn} puts it on, keeping its
     * progress; {@code mastered} puts it on with every day counted. Both need a third-tier soul
     * whose power is untouched, and skip whether it can use its power now.
     */
    private static int setGlove(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "glove");
        GloveSetting setting = byName(GloveSetting.values(), name);
        if (setting == null) {
            context.getSource().sendFailure(Component.translatable("argument.enum.invalid", name));
            return 0;
        }
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            QuincyArts arts = QuincyArtsLogic.arts(data);
            SanreiProgress glove = arts.glove();
            if (setting == GloveSetting.NONE) {
                glove = glove.withWorn(false).withDays(0).withToday(0).withMastered(false);
            } else if (QuincyLogic.tier(data) < QuincyLogic.MAX_TIER) {
                refuseArts(context.getSource(), player, Component.translatable("message.bleach.sanrei_glove.tier"));
                continue;
            } else if (arts.stage() != QuincyStage.UNTOUCHED) {
                refuseArts(context.getSource(), player, Component.translatable("message.bleach.sanrei_glove.stage"));
                continue;
            } else {
                glove = glove.withGiven(true).withWorn(true);
                if (setting == GloveSetting.MASTERED) {
                    glove = glove.withDays(BleachConfig.get(BleachConfig.SANREI_DAYS_TO_MASTER)).withMastered(true);
                }
            }
            QuincyArtsLogic.setArts(data, arts.withGlove(glove));
            BleachNetwork.syncSoul(player, data);
            changed++;
        }
        int count = changed;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.quincy.glove",
                    setting.getSerializedName(), count), true);
        }
        return count;
    }

    /**
     * Moves the soul along the Letzt Stil path without the waits and rules: {@code start} tears the
     * glove (worn or not) for an untouched power that works now; {@code seal} burns it out now, from
     * Letzt Stil or straight from the untouched power; {@code ready} makes a sealed power able to
     * return now, by the rite or by an arrow; {@code restore} brings it back now with no conditions;
     * and {@code reset} ends every form and leaves the power untouched, with the glove still counted
     * as handed down.
     */
    private static int letzt(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "action");
        LetztAction action = byName(LetztAction.values(), name);
        if (action == null) {
            context.getSource().sendFailure(Component.translatable("argument.enum.invalid", name));
            return 0;
        }
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            Component refusal = letztFor(player, data, action, player.level().getGameTime());
            if (refusal != null) {
                refuseArts(context.getSource(), player, refusal);
                continue;
            }
            BleachNetwork.syncSoul(player, data);
            changed++;
        }
        int count = changed;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.quincy.letzt",
                    action.getSerializedName(), count), true);
        }
        return count;
    }

    /** Does one {@code letzt} action for one player, or says why it cannot. */
    @Nullable
    private static Component letztFor(ServerPlayer player, SoulData data, LetztAction action, long now) {
        QuincyArts arts = QuincyArtsLogic.arts(data);
        QuincyStage stage = arts.stage();
        switch (action) {
            case START -> {
                if (stage != QuincyStage.UNTOUCHED) {
                    return Component.translatable("message.bleach.letzt_stil.once");
                }
                if (!QuincyLogic.canUsePowers(data) || !QuincyArtsEvents.startLetzt(player, data, now, true)) {
                    return Component.translatable("message.bleach.letzt_stil.powerless");
                }
            }
            case SEAL -> {
                if (!QuincyLogic.isAwakened(data)) {
                    return Component.translatable("message.bleach.letzt_stil.powerless");
                }
                if (stage == QuincyStage.SEALED) {
                    return Component.translatable("message.bleach.letzt_stil.sealed");
                }
                if (stage == QuincyStage.RESTORED) {
                    return Component.translatable("message.bleach.letzt_stil.once");
                }
                if (arts.glove().worn()) {
                    // Straight from the untouched power, as if Letzt Stil had come and gone: the glove was torn.
                    QuincyArtsLogic.setArts(data, arts.withGlove(arts.glove().withWorn(false)));
                }
                QuincyArtsEvents.seal(player, data, now);
            }
            case READY -> {
                if (stage != QuincyStage.SEALED) {
                    return Component.literal(stage.getSerializedName());
                }
                long wait = Math.max(QuincyArtsLogic.sealedTicksNeeded(false), QuincyArtsLogic.sealedTicksNeeded(true));
                QuincyArtsLogic.setArts(data, arts.withStage(QuincyStage.SEALED, now - wait));
            }
            case RESTORE -> {
                if (stage != QuincyStage.SEALED) {
                    return Component.literal(stage.getSerializedName());
                }
                QuincyArtsEvents.restore(player, data, now, null);
            }
            case RESET -> {
                QuincyArtsEvents.endAll(player, data);
                QuincyArts ended = QuincyArtsLogic.arts(data);
                // Only the glove's handing down stays, and a landing still to cushion, so a reset in the air does not hurt.
                QuincyArtsLogic.setArts(data, QuincyArts.NONE
                        .withGlove(SanreiProgress.NONE.withGiven(ended.glove().given()))
                        .withForms(QuincyForms.NONE.withLandingGrace(ended.forms().landingGrace())));
            }
        }
        return null;
    }

    /** Starts Vollständig for a restored power that works now, skipping the unlock, cost and cooldown, or ends it. */
    private static int setVollstandig(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "vollstandig");
        Toggle value = byName(Toggle.values(), name);
        if (value == null) {
            context.getSource().sendFailure(Component.translatable("argument.enum.invalid", name));
            return 0;
        }
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            long now = player.level().getGameTime();
            if (value == Toggle.ON) {
                if (!QuincyArtsLogic.isRestored(data)) {
                    refuseArts(context.getSource(), player, Component.literal(QuincyArtsLogic.stage(data).getSerializedName()));
                    continue;
                }
                if (!QuincyLogic.canUsePowers(data) || (!QuincyArtsLogic.inVollstandig(data)
                        && !QuincyArtsEvents.startVollstandig(player, data, now, true))) {
                    refuseArts(context.getSource(), player, Component.translatable("message.bleach.vollstandig.powerless"));
                    continue;
                }
            } else if (QuincyArtsLogic.inVollstandig(data)) {
                QuincyArtsEvents.endVollstandig(player, data, now, false);
            }
            BleachNetwork.syncSoul(player, data);
            changed++;
        }
        int count = changed;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.quincy.vollstandig",
                    value.getSerializedName(), count), true);
        }
        return count;
    }

    /** Chooses the spell Gintō cast, known or not: one not known yet casts the first known instead. */
    private static int setGinto(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "spell");
        GintoSpell spell = byName(GintoSpell.values(), name);
        if (spell == null) {
            context.getSource().sendFailure(Component.translatable("argument.enum.invalid", name));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            QuincyArtsLogic.setArts(data, QuincyArtsLogic.arts(data).withGinto(spell));
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.quincy.ginto",
                spell.displayName(), players.size()), true);
        return players.size();
    }

    /** Carves a letter into the soul as the emperor's cup would, and, unless {@code mastery} is below 0, says how well it is mastered. */
    private static int setSchrift(CommandContext<CommandSourceStack> context, int mastery) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "letter");
        Schrift letter = byName(Schrift.values(), name);
        if (letter == null) {
            context.getSource().sendFailure(Component.translatable("argument.enum.invalid", name));
            return 0;
        }
        int count = 0, mastered = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            if (!QuincyLogic.isAwakened(data)) {
                refuseArts(context.getSource(), player, Component.translatable("message.bleach.emperors_cup.no_quincy"));
                continue;
            }
            EmperorsCup.carve(player, data, letter);
            if (mastery >= 0) {
                SchriftLogic.set(data, SchriftLogic.record(data).withMastered(mastery));
                BleachNetwork.syncSoul(player, data);
            }
            if (SchriftLogic.record(data).mastered() >= SchriftRecord.FULL) {
                Milestones.grant(player, Milestones.SCHRIFT_MASTERED);
            }
            mastered = SchriftLogic.record(data).mastered();
            count++;
        }
        if (count > 0) {
            int carved = count, known = mastered;
            context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.quincy.schrift",
                    EmperorsCup.name(letter), carved, known), true);
        }
        return count;
    }

    /** Takes the letter out of the soul, and with it all that was mastered. */
    private static int takeSchrift(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            SchriftLogic.set(data, SchriftRecord.NONE);
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.quincy.schrift.none", players.size()), true);
        return players.size();
    }

    /**
     * Ransōtengai by command: {@code learn} or {@code forget} the art (forgetting also closes an open
     * trial and lets a weave go); {@code start} weaves it, known or not, skipping the wait after a
     * collapse but no other refusal, which the player is told; {@code stop} lets it go. A weave let go
     * by command never collapses the body or starts the wait.
     */
    private static int ransotengai(CommandContext<CommandSourceStack> context, String name)
            throws CommandSyntaxException {
        RansotengaiAction action = byName(RansotengaiAction.values(), name);
        if (action == null) {
            context.getSource().sendFailure(Component.translatable("argument.enum.invalid", name));
            return 0;
        }
        int changed = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            SoulData data = SoulLogic.get(player);
            long now = player.level().getGameTime();
            switch (action) {
                case LEARN -> {
                    // Learned outright: an open trial has nothing left to teach, so it closes and lets go.
                    QuincyRansotengai.closeTrial(player, data);
                    data.setQuincy(data.quincy().withTeaching(data.quincy().teaching().withRansotengaiKnown(true)));
                    Milestones.check(player, data);
                }
                case FORGET -> {
                    if (QuincyRansotengai.isWoven(data)) {
                        QuincyRansotengai.end(player, data, now, QuincyRansotengai.End.COMMAND);
                    }
                    QuincyRansotengai.closeTrial(player, data);
                    // Read again: letting the weave go and closing the trial changed the record.
                    data.setQuincy(data.quincy().withTeaching(data.quincy().teaching().withRansotengaiKnown(false)));
                }
                case START -> {
                    if (!QuincyRansotengai.start(player, data, now, true)) {
                        context.getSource().sendFailure(Component.translatable("commands.bleach.ransotengai.failed",
                                player.getDisplayName()));
                        continue;
                    }
                }
                case STOP -> {
                    if (QuincyRansotengai.isWoven(data)) {
                        QuincyRansotengai.end(player, data, now, QuincyRansotengai.End.COMMAND);
                    }
                }
            }
            BleachNetwork.syncSoul(player, data);
            changed++;
        }
        int count = changed;
        if (count > 0) {
            context.getSource().sendSuccess(() -> Component.translatable(
                    "commands.bleach.ransotengai." + action.getSerializedName(), count), true);
        }
        return count;
    }

    /**
     * Starts the Elder's teaching over: no lessons given and none today, never visited and never met,
     * so his next visit can come as soon as the gates allow. Ransōtengai stays known.
     */
    private static int resetLessons(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            SoulData data = SoulLogic.get(player);
            QuincyTeaching teaching = data.quincy().teaching();
            data.setQuincy(data.quincy().withTeaching(teaching.withLessons(0).withLessonDay(-1L)
                    .withLastVisitAt(QuincyTeaching.NEVER).withElderMet(false)));
            BleachNetwork.syncSoul(player, data);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.lessons.reset",
                players.size()), true);
        return players.size();
    }

    /** Says a Quincy arts command was refused for this player, and why. */
    private static void refuseArts(CommandSourceStack source, ServerPlayer player, Component reason) {
        source.sendFailure(Component.translatable("commands.bleach.quincy.arts_refused", player.getDisplayName(), reason));
    }

    /** Takes the Quincy power away and leaves the bloodline open, so the soul is asked about it again. */
    private static int resetQuincy(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            QuincyEvents.resetQuincy(player);
            BleachNetwork.syncSoul(player, SoulLogic.get(player));
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.quincy.reset",
                players.size()), true);
        return players.size();
    }

    private static String format(float value) {
        return Integer.toString((int) Math.floor(value));
    }

    private static <T extends StringRepresentable> T byName(T[] values, String name) {
        for (T value : values) {
            if (value.getSerializedName().equals(name)) {
                return value;
            }
        }
        return null;
    }

    private static SuggestionProvider<CommandSourceStack> suggest(StringRepresentable[] values) {
        return (context, builder) -> SharedSuggestionProvider.suggest(
                Arrays.stream(values).map(StringRepresentable::getSerializedName), builder);
    }

    /** What {@code /bleach quincy <players> glove} sets the Sanrei Glove to. */
    private enum GloveSetting implements StringRepresentable {
        NONE, WORN, MASTERED;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What {@code /bleach quincy <players> letzt} does. */
    private enum LetztAction implements StringRepresentable {
        START, SEAL, READY, RESTORE, RESET;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What {@code /bleach visored <players>} does. */
    private enum VisoredAction implements StringRepresentable {
        ROOT, READY, DUEL, SUBDUE, MASK, UNMASK, TAKEOVER, RESET;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** On or off, for {@code /bleach quincy <players> vollstandig}. */
    private enum Toggle implements StringRepresentable {
        ON, OFF;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What {@code /bleach bait <players>} does to each player's site. */
    private enum BaitAction implements StringRepresentable {
        START, STOP, WAVE, FINALE, STATUS;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What {@code /bleach quincy <players> ransotengai} does. */
    private enum RansotengaiAction implements StringRepresentable {
        LEARN, FORGET, START, STOP;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
