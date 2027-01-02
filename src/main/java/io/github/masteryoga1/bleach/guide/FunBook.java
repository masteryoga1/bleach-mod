package io.github.masteryoga1.bleach.guide;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.fish.FishLand;
import io.github.masteryoga1.bleach.fish.Fishing;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.food.CookRecord;
import io.github.masteryoga1.bleach.food.Kitchen;
import io.github.masteryoga1.bleach.garden.Garden;
import io.github.masteryoga1.bleach.hunt.Curio;
import io.github.masteryoga1.bleach.hunt.Hunt;
import io.github.masteryoga1.bleach.hunt.HuntLand;
import io.github.masteryoga1.bleach.hunt.Hunts;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.pet.Pets;
import io.github.masteryoga1.bleach.hide.HideRecord;
import io.github.masteryoga1.bleach.race.RaceMedal;
import io.github.masteryoga1.bleach.race.RaceRecord;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.ride.RideKind;
import io.github.masteryoga1.bleach.ride.Rides;
import io.github.masteryoga1.bleach.snow.SnowDay;
import io.github.masteryoga1.bleach.soul.ArenaRecord;
import io.github.masteryoga1.bleach.soul.Cup;
import io.github.masteryoga1.bleach.soul.MissionRecord;
import io.github.masteryoga1.bleach.soul.MenosBody;
import io.github.masteryoga1.bleach.soul.Missions;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.OwnBows;
import io.github.masteryoga1.bleach.soul.OwnFullbrings;
import io.github.masteryoga1.bleach.soul.OwnHollows;
import io.github.masteryoga1.bleach.soul.OwnSwords;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.HideGame;
import io.github.masteryoga1.bleach.soul.Race;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Tournament;
import io.github.masteryoga1.bleach.soul.TournamentRecord;
import io.github.masteryoga1.bleach.soul.WaveArena;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadPage;
import io.github.masteryoga1.bleach.squad.Squads;
import io.github.masteryoga1.bleach.story.Chapter;
import io.github.masteryoga1.bleach.story.Stories;
import io.github.masteryoga1.bleach.story.StoryRecord;
import io.github.masteryoga1.bleach.story.StoryRun;
import io.github.masteryoga1.bleach.trophy.Trophies;
import io.github.masteryoga1.bleach.trophy.Trophy;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;

/**
 * The page of all there is to do for fun ({@link FunThing}), as it stands for a player: what it has tried, how far it is, and
 * what is good to know now, such as when the festival is. Worked out on the server each time it is asked; nothing is saved.
 */
public final class FunBook {
    /**
     * One thing on the page.
     *
     * @param may   whether it is for this player now; why not is in the notes
     * @param done  whether this player has tried it
     * @param have  how far it is of {@code need}, or 0 of 0 for what is not counted
     * @param notes what is good to know now
     */
    public record Row(FunThing thing, boolean may, boolean done, int have, int need, List<Component> notes) {
        private static final int MAX_NOTES = 4;
        public static final StreamCodec<RegistryFriendlyByteBuf, Row> STREAM_CODEC = StreamCodec.composite(FunThing.STREAM_CODEC, Row::thing,
                ByteBufCodecs.BOOL, Row::may, ByteBufCodecs.BOOL, Row::done, ByteBufCodecs.VAR_INT, Row::have, ByteBufCodecs.VAR_INT, Row::need,
                ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_NOTES)), Row::notes, Row::new);

        public Row {
            notes = List.copyOf(notes);
        }
    }

    private FunBook() {
    }

    /** The whole page for this player, without what its world has turned off: first what it can do now, then what has to wait. */
    public static List<Row> page(ServerPlayer player) {
        GuideView view = GuideView.of(player);
        return Arrays.stream(FunThing.values()).map(thing -> row(view, thing)).filter(Objects::nonNull)
                .sorted(Comparator.comparing(row -> !row.may())).toList();
    }

    @Nullable
    private static Row row(GuideView view, FunThing thing) {
        ServerPlayer player = view.player();
        return switch (thing) {
            case STORY -> {
                if (!Stories.enabled()) {
                    yield null;
                }
                StoryRecord record = Stories.record(player);
                if (Stories.isNowhere(player.server)) {
                    yield not(thing, record.count() > 0, "story.not.no_town");
                }
                StoryRun run = Stories.of(player);
                Chapter next = record.next();
                yield row(thing, record.count() > 0, record.count(), StoryRecord.ALL, Component.translatable("guide.bleach.fun.story.chapters"),
                        run != null ? Component.translatable("guide.bleach.fun.story.now", run.chapter().number(), run.chapter().title()) : next == null ? null : Component.translatable("guide.bleach.fun.story.next", next.number(), next.title()));
            }
            case MISSION -> {
                String not = SoulLogic.hasSoul(player) ? Missions.refusal(player, view.data()) : "no_power";
                if ("off".equals(not)) {
                    yield null;
                }
                if (not != null) {
                    yield not(thing, view.has(Milestones.MISSION), "mission.none." + not);
                }
                MissionRecord board = Missions.board(player, view.data());
                yield row(thing, view.has(Milestones.MISSION), board.finished(), board.offers().size());
            }
            case ARENA -> {
                String not = WaveArena.refusal(player);
                if ("off".equals(not)) {
                    yield null;
                }
                ArenaRecord record = WaveArena.record(player);
                // What only stands in the way for a moment, such as a fall, its own page says.
                yield "blind".equals(not) || "peaceful".equals(not) ? not(thing, view.has(Milestones.ARENA), "arena.not." + not)
                        : row(thing, view.has(Milestones.ARENA), 0, 0, record.best() > 0 ? Component.translatable("guide.bleach.fun.arena.best", record.best()) : null);
            }
            case TOURNAMENT -> {
                String not = Tournament.refusal(player);
                if ("off".equals(not)) {
                    yield null;
                }
                TournamentRecord record = Tournament.record(player);
                int cups = (int) Arrays.stream(Cup.values()).filter(cup -> record.won(cup) > 0).count();
                yield "blind".equals(not) || "peaceful".equals(not) ? not(thing, view.has(Milestones.TOURNAMENT), "tournament.not." + not)
                        : row(thing, view.has(Milestones.TOURNAMENT), cups, Cup.values().length, Component.translatable("guide.bleach.fun.tournament.cups"));
            }
            case RACE -> {
                if ("off".equals(Race.refusal(player))) {
                    yield null;
                }
                RaceRecord record = Race.record(player);
                int gold = (int) Arrays.stream(RaceTrack.values()).filter(track -> record.medal(track) == RaceMedal.GOLD).count();
                yield row(thing, view.has(Milestones.RACE), gold, RaceTrack.values().length, Component.translatable("guide.bleach.fun.race.gold"));
            }
            case HIDE -> {
                if ("off".equals(HideGame.refusal(player))) {
                    yield null;
                }
                HideRecord record = HideGame.record(player);
                yield row(thing, view.has(Milestones.HIDE), record.stars(false) + record.stars(true), HideRecord.ALL, Component.translatable("guide.bleach.fun.hide.stars"));
            }
            case HUNT -> {
                if (!BleachConfig.get(BleachConfig.HUNTS)) {
                    yield null;
                }
                Hunt hunt = Hunts.of(player);
                Component not = hunt == null ? Hunts.refusal(player) : null;
                yield row(thing, view.has(Milestones.HUNT), Hunts.record(player).had(), Curio.values().length, Component.translatable("guide.bleach.fun.hunt.found"),
                        hunt != null ? Component.translatable("guide.bleach.fun.hunt.now", hunt.clue(), Hunt.STOPS) : not != null ? not : Component.translatable("guide.bleach.fun.hunt.here", HuntLand.at(player).title()));
            }
            case PET -> Pets.enabled() ? row(thing, view.has(Milestones.PET), Pets.record(player).kinds().size(), PetKind.values().length, fog(player)) : null;
            case RIDE -> Rides.enabled() ? row(thing, view.has(Milestones.RIDE), Rides.record(player).kinds().size(), RideKind.values().length,
                    MenosBody.isGiant(player) ? Component.translatable("guide.bleach.fun.ride.giant").withStyle(ChatFormatting.GOLD) : null) : null;
            case FISH -> {
                FishLand here = FishLand.here(player.serverLevel(), player.blockPosition());
                yield BleachConfig.get(BleachConfig.FISHING) ? row(thing, view.has(Milestones.FISH), Fishing.record(player).kinds().size(), SpiritFish.values().length,
                        here == null ? null : Component.translatable("guide.bleach.fun.fish.here", here.title())) : null;
            }
            case EMOTE -> row(thing, view.has(Milestones.EMOTE), 0, 0);
            case CAMERA -> BleachConfig.get(BleachConfig.CAMERA) ? row(thing, view.has(Milestones.PICTURE), 0, 0) : null;
            case SWORD -> {
                String not = OwnSwords.refusal(player, view.data(), player.level().getGameTime());
                if ("off".equals(not)) {
                    yield null;
                }
                boolean has = view.has(Milestones.OWN_SWORD);
                yield not != null ? not(thing, has, "own_sword." + not) : row(thing, has, 0, 0,
                        OwnSwords.design(player).map(own -> Component.translatable("guide.bleach.fun.sword.mine", own.name())).orElse(null));
            }
            case HOLLOW -> {
                String not = OwnHollows.refusal(player, view.data());
                if ("off".equals(not)) {
                    yield null;
                }
                boolean has = view.has(Milestones.OWN_HOLLOW);
                yield not != null ? not(thing, has, "own_hollow." + not) : row(thing, has, 0, 0,
                        view.data().hollow().design().map(own -> Component.translatable("guide.bleach.fun.hollow.mine", own.name())).orElse(null));
            }
            case BOW -> {
                // Only for who has the blood: to anyone else it would be one more row it can do nothing with.
                String not = OwnBows.refusal(player, view.data());
                if ("off".equals(not) || !OwnBows.has(view.data()) && !QuincyLogic.isLatent(view.data())) {
                    yield null;
                }
                boolean has = view.has(Milestones.OWN_BOW);
                yield not != null ? not(thing, has, "own_bow." + not) : row(thing, has, 0, 0,
                        view.data().quincy().bow().map(own -> Component.translatable("guide.bleach.fun.bow.mine", own.name())).orElse(null));
            }
            case FULLBRING -> {
                // Only for who was born with it, as a bow is for who has the blood.
                String not = OwnFullbrings.refusal(player, view.data());
                if ("off".equals(not) || !FullbringLogic.isBorn(view.data())) {
                    yield null;
                }
                boolean has = view.has(Milestones.OWN_FULLBRING);
                yield not != null ? not(thing, has, "own_fullbring." + not) : row(thing, has, 0, 0,
                        view.data().fullbring().design().map(own -> Component.translatable("guide.bleach.fun.fullbring.mine", own.name())).orElse(null));
            }
            case FESTIVAL -> row(thing, view.has(Milestones.FESTIVAL), 0, 0, Festival.news(player.server.overworld()),
                    KarakuraTown.middle(player.server) == null || KarakuraTown.contains(player.level(), player.blockPosition()) ? null : view.karakura());
            case SNOW -> row(thing, view.has(Milestones.SNOW_DAY), 0, 0, SnowDay.news(player.server.overworld()),
                    KarakuraTown.middle(player.server) == null || KarakuraTown.contains(player.level(), player.blockPosition()) ? null : view.karakura());
            case COOK -> {
                CookRecord record = player.getData(SoulAttachments.COOKED);
                yield row(thing, view.has(Milestones.COOK), (int) Kitchen.menu().stream().filter(record::has).count(), Kitchen.menu().size(), fog(player));
            }
            case GARDEN -> row(thing, view.has(Milestones.GARDEN), Garden.had(player), Garden.all().size(), fog(player));
            // A Hollow's hide bears no clothes.
            case CLOSET -> view.data().state() == SoulState.HOLLOW ? null : row(thing, view.has(Milestones.CLOSET), 0, 0);
            case HOUSE -> row(thing, false, 0, 0, fog(player));
            case TROPHY -> row(thing, view.has(Milestones.TROPHY), (int) Arrays.stream(Trophy.values()).filter(trophy -> Trophies.isWon(player, trophy)).count(),
                    Trophy.values().length);
            case FRIENDS -> row(thing, view.has(Milestones.FRIENDS), 0, 0);
            case SQUAD -> {
                Squad squad = SquadPage.enabled() ? Squads.flownBy(player) : null;
                yield SquadPage.enabled() ? row(thing, view.has(Milestones.SQUAD), 0, 0, squad == null ? null : Component.translatable("guide.bleach.fun.squad.mine", squad.look().name())) : null;
            }
        };
    }

    /** What one is told of all that takes more than a bare hand, while it is a Gillian that can't think; or null. */
    @Nullable
    private static Component fog(ServerPlayer player) {
        return MenosBody.mindless(player) ? Component.translatable("guide.bleach.fun.fog").withStyle(ChatFormatting.GOLD) : null;
    }

    private static Row row(FunThing thing, boolean done, int have, int need, @Nullable Component... notes) {
        return new Row(thing, true, done, have, need, Stream.of(notes).filter(Objects::nonNull).toList());
    }

    /** One that is not for this player now, and why, in the words its own page has for it. */
    private static Row not(FunThing thing, boolean done, String why) {
        return new Row(thing, false, done, 0, 0, List.of(Component.translatable("message.bleach." + why).withStyle(ChatFormatting.GOLD)));
    }
}
