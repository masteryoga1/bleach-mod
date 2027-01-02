package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.camera.Album;
import io.github.masteryoga1.bleach.camera.AlbumPage;
import io.github.masteryoga1.bleach.camera.Photo;
import io.github.masteryoga1.bleach.camera.Picture;
import io.github.masteryoga1.bleach.camera.PictureCode;
import io.github.masteryoga1.bleach.camera.PictureStore;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Contender;
import io.github.masteryoga1.bleach.entity.CupFighter;
import io.github.masteryoga1.bleach.friends.DuelCommand;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Bracket;
import io.github.masteryoga1.bleach.soul.Cup;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.Tournament;
import io.github.masteryoga1.bleach.soul.TournamentChampions;
import io.github.masteryoga1.bleach.soul.TournamentPage;
import io.github.masteryoga1.bleach.soul.TournamentRecord;
import io.github.masteryoga1.bleach.soul.TournamentView;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** Tests for the tournament ({@link Tournament}): who meets whom, how it goes on until there is a champion, and what all have of it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TournamentTests {
    private static final String BATCH = "tournament";

    private TournamentTests() {
    }

    private static List<Bracket.Entry> souls(int many) {
        return IntStream.range(0, many).mapToObj(each -> new Bracket.Entry(UUID.randomUUID(), null, "soul" + each)).toList();
    }

    /** Eight places however many players there are: no two of these meet before they have to, no contender is there twice, and every match leads to the next. */
    @GameTest(template = "empty")
    public static void whoMeetsWhom(GameTestHelper helper) {
        RandomSource random = RandomSource.create(82L);
        for (int many = 1; many <= Bracket.SIZE; many++) {
            for (int again = 0; again < 20; again++) {
                Cup cup = Cup.of(again % Cup.values().length);
                List<Bracket.Entry> souls = souls(many);
                Bracket bracket = Bracket.draw(souls, cup.contenders(), random);
                helper.assertTrue(new HashSet<>(bracket.entries()).size() == Bracket.SIZE && bracket.entries().containsAll(souls), "not eight: " + bracket.entries());
                helper.assertTrue(bracket.entries().stream().map(Bracket.Entry::contender).filter(Objects::nonNull).allMatch(cup.contenders()::contains), "a stranger to the " + cup);
                int between = 0;
                for (int match = 0; match < 4; match++) {
                    between += bracket.entry(bracket.side(match, true)).soul() != null && bracket.entry(bracket.side(match, false)).soul() != null ? 1 : 0;
                }
                helper.assertTrue(between == Math.max(0, many - 4), many + " players, and " + between + " first matches between two");
                helper.assertTrue(bracket.side(4, true) < 0 && bracket.champion() == null && bracket.next() == 0, "it is known beforehand who wins");
                for (int match = 0; match < Bracket.MATCHES; match++) {
                    helper.assertTrue(bracket.next() == match && Bracket.round(match) == (match < 4 ? 0 : match < 6 ? 1 : 2), "after " + match + " comes " + bracket.next());
                    int one = bracket.side(match, true), two = bracket.side(match, false);
                    helper.assertTrue(one >= 0 && two >= 0 && one != two, "nobody for match " + match);
                    if (match % 2 == 0) {
                        bracket.lost(match, one);
                        helper.assertTrue(bracket.winner(match) == two, "who lost goes on");
                    } else {
                        bracket.settle(match, random);
                    }
                }
                helper.assertTrue(bracket.next() < 0 && bracket.champion() == bracket.entry(bracket.winner(6)), "no champion");
            }
        }
        Bracket bracket = Bracket.draw(souls(2), Cup.GOLD.contenders(), random);
        try {
            bracket.won(0, 5);
            helper.fail("one wins a match that it does not fight");
        } catch (IllegalArgumentException expected) {
            helper.assertTrue(bracket.next() == 0, "it is won all the same");
        }
        // The better one wins oftener, but not always.
        int better = 0;
        for (int again = 0; again < 400; again++) {
            Bracket each = Bracket.draw(List.of(), Cup.SILVER.contenders(), random);
            int one = each.entry(0).contender().rank(), two = each.entry(1).contender().rank();
            each.settle(0, random);
            better += one == two ? 0 : one > two == (each.winner(0) == 0) ? 1 : -1;
        }
        helper.assertTrue(better > 40 && better < 300, "the better one wins oftener by " + better);
        helper.succeed();
    }

    /** Each cup is harder than the one before, each round than the last, and a cup is open to who has won the one before. */
    @GameTest(template = "empty")
    public static void cupsGetHarder(GameTestHelper helper) {
        for (Cup cup : Cup.values()) {
            helper.assertTrue(cup.contenders().size() >= Bracket.SIZE && Language.getInstance().has("message.bleach.tournament.cup." + cup.key()) && !cup.treasure().isEmpty(), "what is the " + cup);
            for (Contender who : cup.contenders()) {
                for (int round = 1; round < Bracket.ROUNDS; round++) {
                    helper.assertTrue(cup.strength(who, round) > cup.strength(who, round - 1) && cup.toughness(who, round) > cup.toughness(who, round - 1), cup + " gets no harder");
                }
                helper.assertTrue(cup.before() == null || cup.strength(who, 0) > cup.before().strength(who, 0) && cup.toughness(who, 0) > cup.before().toughness(who, 0), cup + " is no harder than the last");
            }
        }
        for (Contender who : Contender.values()) {
            helper.assertTrue(Arrays.stream(Cup.values()).anyMatch(cup -> cup.contenders().contains(who)), who + " never comes");
        }
        TournamentRecord none = TournamentRecord.NONE;
        helper.assertTrue(none.open(Cup.BRONZE) && !none.open(Cup.SILVER) && !none.open(Cup.GOLD), "all are open at once");
        ServerPlayer soul = FriendsTests.soul(helper, 0.5, 0.5);
        helper.assertTrue(TournamentPage.start(soul, Cup.GOLD, false) != null && Tournament.of(soul) == null, "it may begin with gold");
        helper.succeed();
    }

    /** What a screen is told of a tournament comes to it as it was sent, the longest name too, and who has won is kept with the world, but for what nobody can read. */
    @GameTest(template = "empty")
    public static void whatIsToldAndKept(GameTestHelper helper) {
        RegistryFriendlyByteBuf wire = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        for (Cup cup : Cup.values()) {
            Bracket bracket = Bracket.draw(List.of(new Bracket.Entry(null, null, "ANameOfSixteen16")), cup.contenders(), helper.getLevel().getRandom());
            bracket.settle(0, helper.getLevel().getRandom());
            bracket.settle(1, helper.getLevel().getRandom());
            TournamentView view = new TournamentView(cup, bracket.entries(), bracket.winners(), 2, 0, true);
            TournamentView.STREAM_CODEC.encode(wire, view);
            TournamentView told = TournamentView.STREAM_CODEC.decode(wire);
            helper.assertTrue(told.equals(view) && told.bracket().next() == 2 && told.bracket().winner(1) == bracket.winner(1), "what is told of the " + cup + ": " + told);
        }
        ServerPlayer soul = FriendsTests.soul(helper, 0.5, 0.5);
        TournamentPage.Board board = TournamentPage.of(soul);
        helper.assertTrue(board.lanes().size() == Cup.values().length && board.lane(Cup.BRONZE).open() && !board.lane(Cup.SILVER).open() && board.lane(Cup.BRONZE).won() == 0 && !board.playing(), "its page: " + board);
        TournamentPage.Board full = new TournamentPage.Board(board.lanes(), List.of(new TournamentPage.Mate(soul.getUUID(), "friend", Cup.GOLD, true)), true, Optional.of(Component.literal("no")));
        TournamentPage.Board.STREAM_CODEC.encode(wire, full);
        helper.assertTrue(TournamentPage.Board.STREAM_CODEC.decode(wire).equals(full) && wire.readableBytes() == 0, "the page is not as it was sent");

        TournamentChampions champions = new TournamentChampions();
        UUID often = UUID.randomUUID(), once = UUID.randomUUID();
        champions.won(Cup.SILVER, once, "once", 1);
        champions.won(Cup.SILVER, often, "often", 1);
        champions.won(Cup.SILVER, often, "renamed", 2);
        CompoundTag kept = champions.save(new CompoundTag(), helper.getLevel().registryAccess());
        CompoundTag nobody = new CompoundTag();
        nobody.putString("soul", "nobody");
        nobody.putString("name", "nobody");
        nobody.putInt("wins", 9);
        kept.getList(Cup.SILVER.key(), Tag.TAG_COMPOUND).add(nobody);
        List<TournamentChampions.Champion> again = TournamentChampions.load(kept, helper.getLevel().registryAccess()).of(Cup.SILVER);
        helper.assertTrue(again.equals(champions.of(Cup.SILVER)) && again.size() == 2 && again.getFirst().name().equals("renamed") && again.getFirst().wins() == 2 && champions.of(Cup.GOLD).isEmpty(), "who has won: " + again);
        helper.succeed();
    }

    /** Strikes down whoever this soul fights just now, if the count is over. */
    private static void strike(ServerPlayer soul) {
        Duel duel = Duel.of(soul);
        if (duel == null || !duel.running()) {
            return;
        }
        for (CupFighter foe : soul.serverLevel().getEntitiesOfClass(CupFighter.class, duel.stage().room())) {
            if (Duel.opposed(soul, foe)) {
                foe.setHealth(2.0F);
                foe.invulnerableTime = 0;
                foe.hurt(soul.damageSources().playerAttack(soul), 1000.0F);
            }
        }
    }

    /** One alone fights its way through three rounds, whole again and with its bag in each, is champion, and has its prize at home and the next cup open. */
    @GameTest(template = "field", timeoutTicks = 2400, batch = BATCH)
    public static void oneAloneWinsACup(GameTestHelper helper) {
        ServerPlayer soul = FriendsTests.soul(helper, 4.5, 4.5);
        soul.getInventory().clearContent();
        soul.getInventory().add(new ItemStack(Items.APPLE, 7));
        float most = SoulLogic.get(soul).maxReiryoku();
        Vec3 from = soul.position();
        int[] rounds = {0};
        int[] match = {-1};
        helper.startSequence().thenExecuteAfter(62, () -> {
            helper.assertTrue(TournamentPage.start(soul, Cup.BRONZE, false) == null && Tournament.of(soul) != null, "no tournament: " + Tournament.refusal(soul));
            helper.assertTrue(Duel.isGuest(soul) && soul.level().dimension() == BleachWorlds.DIGITAL_SPACE && !Tournament.of(soul).stage().inRing(soul.position()), "it is not in the stands");
            helper.assertTrue(TournamentPage.start(soul, Cup.BRONZE, false) != null && XcutionGame.taken(soul.server, Tournament.of(soul).stage()), "it may begin another");
        }).thenWaitUntil(() -> {
            Tournament game = Tournament.of(soul);
            helper.assertTrue(game != null, "it is over at once");
            if (game.phase() == Tournament.Phase.FIGHT && game.match() != match[0]) {
                match[0] = game.match();
                rounds[0]++;
                helper.assertTrue(soul.getHealth() == soul.getMaxHealth() && !soul.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && soul.getInventory().countItem(Items.APPLE) == 7
                        && SoulLogic.get(soul).reiryoku() == SoulLogic.get(soul).maxReiryoku() && game.stage().inRing(soul.position()), "it is not as it came in round " + rounds[0]);
                soul.getInventory().clearContent();
                soul.setHealth(9.0F);
                soul.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 9000));
                SoulLogic.get(soul).setReiryoku(3.0F);
            }
            strike(soul);
            helper.assertTrue(game.phase() == Tournament.Phase.CHEER, "round " + rounds[0]);
        }).thenExecute(() -> {
            Tournament game = Tournament.of(soul);
            helper.assertTrue(rounds[0] == 3 && game.bracket().next() < 0 && soul.getUUID().equals(game.bracket().champion().soul()) && Tournament.record(soul).won(Cup.BRONZE) == 1 && Tournament.record(soul).wins() == 3,
                    "it won " + rounds[0] + " rounds: " + Tournament.record(soul));
            TournamentPage.Board page = TournamentPage.of(soul);
            helper.assertTrue(page.playing() && page.lane(Cup.BRONZE).won() == 1 && page.lane(Cup.SILVER).open() && page.lane(Cup.SILVER).champions().stream().noneMatch(TournamentPage.Line::own)
                    && TournamentChampions.get(soul.server).of(Cup.BRONZE).stream().anyMatch(each -> each.soul().equals(soul.getUUID()) && each.wins() == 1), "what its page says: " + page);
        }).thenWaitUntil(() -> helper.assertTrue(Tournament.of(soul) == null, "it is not let go")).thenExecute(() -> {
            helper.assertTrue(!Duel.isGuest(soul) && soul.level() == helper.getLevel() && soul.position().distanceTo(from) < 2.0 && soul.getInventory().countItem(Items.APPLE) == 7, "it is not as it was");
            helper.assertTrue(soul.getInventory().countItem(Items.EMERALD) == BleachConfig.get(BleachConfig.TOURNAMENT_PAY) && soul.getInventory().countItem(Items.GOLDEN_APPLE) == 3 && SoulLogic.get(soul).maxReiryoku() > most && soul.totalExperience > 0,
                    "what it has of it: " + soul.getInventory().items);
            helper.assertTrue(DangaiTests.earned(soul, Milestones.TOURNAMENT) && DangaiTests.earned(soul, Milestones.TOURNAMENT_CUPS.getFirst()) && !DangaiTests.earned(soul, Milestones.TOURNAMENT_CUPS.get(1)) && !DangaiTests.earned(soul, Milestones.TOURNAMENT_FRIENDS), "its advancements");
            helper.assertTrue(Tournament.record(soul).open(Cup.SILVER) && !Tournament.record(soul).open(Cup.GOLD) && Tournament.record(soul).entered() == 1, "the next cup is not open");
        }).thenSucceed();
    }

    private static boolean told(ServerPlayer soul, String last) {
        return TestPlayers.chat(soul).stream().anyMatch(line -> line.getContents() instanceof TranslatableContents words && words.getKey().equals("message.bleach.tournament." + last));
    }

    /** Lets its reiatsu out, far more of it than all others have, for as long as it takes to weigh on whoever is near. */
    private static void released(ServerPlayer soul) {
        SoulData data = SoulLogic.get(soul);
        float most = data.maxReiryoku();
        data.setMaxReiryoku(1_000_000.0F);
        data.setReiryoku(1_000_000.0F);
        data.setReiatsuReleased(true);
        int ticks = soul.tickCount;
        soul.tickCount = ticks - ticks % 20;
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(soul));
        soul.tickCount = ticks;
        data.setReiatsuReleased(false);
        data.setMaxReiryoku(most);
        data.setReiryoku(most);
    }

    /** What one in the stands lets out reaches neither who fights nor who waits, whether it is of their team or not. */
    private static void whoLooksOnHarmsNobody(GameTestHelper helper, ServerPlayer looksOn, ServerPlayer fights, ServerPlayer waits) {
        Friends friends = Friends.get(looksOn.server);
        friends.leave(looksOn.getUUID());
        Vec3 from = looksOn.position();
        for (ServerPlayer near : List.of(waits, fights)) {
            looksOn.setPos(near.position().add(3.0, 0.0, 0.0));
            FriendsTests.withPvp(helper, () -> released(looksOn));
        }
        looksOn.setPos(from);
        helper.assertTrue(friends.join(fights.getUUID(), "first", looksOn.getUUID(), "friend"), "it is not of their team again");
        helper.assertFalse(fights.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "its reiatsu reaches who fights");
        helper.assertFalse(waits.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "its reiatsu reaches who waits");
    }

    /** It may take a picture there, which counts; but what it printed or hung there would not come home with it, so it does neither. */
    private static void whoLooksOnTakesPictures(GameTestHelper helper, ServerPlayer looksOn) {
        PictureStore store = PictureStore.get(looksOn.server);
        looksOn.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CAMERA.get()));
        looksOn.getInventory().add(new ItemStack(Items.PAPER, 2));
        try {
            Album.take(looksOn, PictureCode.write(new Picture(false, new int[Picture.LONG * Picture.SHORT])), "The final");
            List<Photo> album = store.album(looksOn.getUUID());
            helper.assertTrue(album.size() == 1 && DangaiTests.earned(looksOn, Milestones.PICTURE), "a picture of the fight does not count");
            Album.act(looksOn, AlbumPage.Act.PRINT, album.getFirst().id());
            helper.assertTrue(looksOn.getInventory().countItem(Items.PAPER) == 2 && looksOn.getInventory().countItem(ModItems.PICTURE.get()) == 0, "it printed what it can't take home");
        } finally {
            store.album(looksOn.getUUID()).forEach(photo -> store.remove(photo.id()));
        }
        for (Item item : List.of(ModItems.PICTURE.get(), Items.PAINTING, Items.ITEM_FRAME, Items.ARMOR_STAND)) {
            looksOn.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            BlockPos floor = looksOn.blockPosition().below();
            helper.assertTrue(NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(looksOn, InteractionHand.MAIN_HAND, floor, new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false))).isCanceled(),
                    item + " can be put up where it is lost");
        }
        looksOn.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_BOAT));
        helper.assertTrue(NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(looksOn, InteractionHand.MAIN_HAND)).isCanceled(), "a boat can be left there");
    }

    /** With friends: who is out looks on, who comes late does too, whoever meets one that left goes on, and when no player is left to fight it ends by itself. */
    @GameTest(template = "field", timeoutTicks = 2400, batch = BATCH)
    public static void withFriends(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 2.5, 2.5), two = FriendsTests.soul(helper, 4.5, 2.5), late = FriendsTests.soul(helper, 6.5, 2.5);
        FriendsTests.team(helper, one, two, late);
        UUID[] sat = new UUID[1];
        helper.startSequence().thenExecuteAfter(62, () -> {
            helper.assertTrue(TournamentPage.start(one, Cup.BRONZE, true) == null && TournamentPage.join(two, one) == null && Tournament.of(two) == Tournament.of(one) && Tournament.of(one).names().size() == 2, "they are not in it together");
            ServerPlayer stranger = FriendsTests.soul(helper, 8.5, 2.5);
            helper.assertTrue(TournamentPage.of(stranger).mates().isEmpty() && TournamentPage.of(late).mates().getFirst().fights(), "a team's own is shown to others, or not to the team");
            helper.assertTrue(TournamentPage.join(two, one) != null && TournamentPage.go(two) == null && TournamentPage.go(late) != null, "who begins it");
        }).thenWaitUntil(() -> helper.assertTrue(Tournament.of(one).phase() == Tournament.Phase.FIGHT, "no fight")).thenExecute(() -> {
            Tournament game = Tournament.of(one);
            List<TournamentPage.Mate> mates = TournamentPage.of(late).mates();
            helper.assertTrue(mates.size() == 1 && mates.getFirst().cup() == Cup.BRONZE && !mates.getFirst().fights() && List.of(one.getUUID(), two.getUUID()).contains(mates.getFirst().id()), "whom its page shows: " + mates);
            helper.assertTrue(TournamentPage.join(late, one) == null && Tournament.of(late) == game && game.names().size() == 2 && !game.stage().inRing(late.position()), "who is late does not look on");
            helper.assertTrue(game.match() == 0 && (Duel.of(one) == null) != (Duel.of(two) == null), "two fight at once");
            ServerPlayer sits = Duel.of(one) == null ? one : two;
            sat[0] = sits.getUUID();
            helper.assertTrue(!game.stage().inRing(sits.position()) && game.watchers().size() == 2 && game.watchers().containsAll(List.of(sits, late)), "who waits does not sit");
            Vec3 middle = Vec3.atBottomCenterOf(game.stage().middle().above());
            late.teleportTo(middle.x, middle.y, middle.z);
        }).thenExecuteAfter(2, () -> {
            helper.assertTrue(!Tournament.of(late).stage().inRing(late.position()), "who looks on stands in the ring");
        }).thenWaitUntil(() -> helper.assertTrue(Duel.of(one.getUUID().equals(sat[0]) ? two : one).running(), "the count is not over")).thenExecute(() -> {
            ServerPlayer fights = one.getUUID().equals(sat[0]) ? two : one;
            whoLooksOnHarmsNobody(helper, late, fights, one.getUUID().equals(sat[0]) ? one : two);
            whoLooksOnTakesPictures(helper, late);
            helper.assertTrue(DuelCommand.stop(fights) && Tournament.of(fights) != null && Tournament.record(fights).wins() == 0, "the one who gives up is gone");
            helper.assertTrue(told(late, "beat") && !told(late, "walks") && told(fights, "out.chat"), "who gives up is told of as one that is gone");
            // The other goes home before its turn: nobody is left to fight.
            ServerPlayer sits = one.getUUID().equals(sat[0]) ? one : two;
            helper.assertTrue(TournamentPage.stop(sits) == null && !Duel.isGuest(sits) && Tournament.of(sits) == null && sits.level() == helper.getLevel(), "it can't go home");
            helper.assertTrue(TournamentPage.join(sits, late) == null && Tournament.of(late).names().size() == 1 && Tournament.of(late).watchers().contains(sits), "it can't come back to look on");
        }).thenWaitUntil(() -> helper.assertTrue(Tournament.of(late).phase() == Tournament.Phase.CHEER, "it goes on for nobody")).thenExecute(() -> {
            Bracket bracket = Tournament.of(late).bracket();
            helper.assertTrue(bracket.champion().contender() != null && one.serverLevel().getServer().getLevel(BleachWorlds.DIGITAL_SPACE)
                    .getEntitiesOfClass(CupFighter.class, Tournament.of(late).stage().room()).stream().anyMatch(each -> each.contender() == bracket.champion().contender()), "no champion stands there");
        }).thenWaitUntil(() -> helper.assertTrue(Tournament.of(late) == null, "they are not let go")).thenExecute(() -> {
            for (ServerPlayer each : List.of(one, two, late)) {
                helper.assertTrue(!Duel.isGuest(each) && each.level() == helper.getLevel() && each.getInventory().countItem(Items.EMERALD) == 0 && Tournament.record(each).won(Cup.BRONZE) == 0, "one is not home as it was");
                helper.assertTrue(DangaiTests.earned(each, Milestones.TOURNAMENT_FRIENDS) == (each != late) && !DangaiTests.earned(each, Milestones.TOURNAMENT), "who has an advancement");
            }
            helper.assertTrue(Tournament.all().stream().noneMatch(game -> game.names().isEmpty()), "one goes on with nobody in it");
        }).thenSucceed();
    }

    /** Two players meet in the last match, and the one who is left there alone wins it without a blow. */
    @GameTest(template = "field", timeoutTicks = 3600, batch = BATCH + "_final")
    public static void twoFriendsMeetInTheFinal(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 2.5, 2.5), two = FriendsTests.soul(helper, 4.5, 2.5);
        FriendsTests.team(helper, one, two);
        helper.startSequence().thenExecuteAfter(62, () -> helper.assertTrue(TournamentPage.start(one, Cup.BRONZE, true) == null && TournamentPage.join(two, one) == null && Tournament.go(one), "no tournament"))
                .thenWaitUntil(() -> {
                    strike(one);
                    strike(two);
                    helper.assertTrue(Duel.opposed(one, two) && Duel.of(one).running(), "they have not met");
                }).thenExecute(() -> {
                    helper.assertTrue(Tournament.of(one).match() == Bracket.MATCHES - 1 && Tournament.record(one).wins() == 2 && Tournament.record(two).wins() == 2, "they meet in match " + Tournament.of(one).match());
                    one.hurt(two.damageSources().playerAttack(two), 10.0F);
                    helper.assertTrue(one.getHealth() < one.getMaxHealth() && one.getHealth() > one.getMaxHealth() * 0.5F, "friends of one team do not fight");
                    released(two);
                    helper.assertTrue(one.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the reiatsu of the one it fights does not weigh on it");
                    helper.assertTrue(TournamentPage.stop(one) == null && told(two, "walks") && !told(one, "out.chat"), "one can't leave, or is told to stay and watch as it is gone");
                }).thenWaitUntil(() -> helper.assertTrue(Tournament.of(two).phase() == Tournament.Phase.CHEER, "no champion")).thenExecute(() -> {
                    helper.assertTrue(two.getUUID().equals(Tournament.of(two).bracket().champion().soul()) && Tournament.record(two).won(Cup.BRONZE) == 1 && Tournament.record(one).won(Cup.BRONZE) == 0, "who is champion");
                    XcutionGame.leave(two);
                    helper.assertTrue(Tournament.of(two) == null && Tournament.all().isEmpty() && DangaiTests.earned(two, Milestones.TOURNAMENT_CUPS.getFirst()) && DangaiTests.earned(one, Milestones.TOURNAMENT), "what they have of it");
                    helper.assertTrue(!XcutionGame.taken(two.server, GameStage.CUP), "the stage is still taken");
                }).thenSucceed();
    }
}
