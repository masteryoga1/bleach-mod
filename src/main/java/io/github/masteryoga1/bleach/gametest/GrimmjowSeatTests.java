package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for winning Grimmjow's seat at the fall of his kept body, each in a batch of its own, as it marks the server's
 * ledger and roster: souls of no player hold every seat over the Sexta that no named Espada holds, so none of its own sits
 * higher, and as it ends his row is reset and its souls taken off. All in one tick, so no keep of its souls runs between.
 * And one, in no batch, for the words every seat shares.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GrimmjowSeatTests extends NamedEspadaSupport {
    private static final String ID = "grimmjow";
    private static final String WON = "message.bleach.arrancar.rank.won";
    private static final String NAMED = "message.bleach.arrancar.rank.named_seat";
    private static final String SEAT = "commands.bleach.boss.status.seat";
    private static final String HIS = "commands.bleach.boss.status.seat.his";
    /** The keys of the lines every Espada shares: a number's rank, /bleach boss, /bleach rank and the frame's own. */
    private static final Pattern SHARED = Pattern.compile(
            "(message\\.bleach\\.(arrancar\\.rank|named_espada)|commands\\.bleach\\.(boss|rank))\\..+");

    private GrimmjowSeatTests() {
    }

    // ---- Helpers ----

    /** His row reset and souls of no player seated above the test's; all undone, its bodies swept, as it ends. */
    private static void seated(GameTestHelper helper, List<UUID> souls, List<Entity> made) {
        MinecraftServer server = helper.getLevel().getServer();
        BossLedger.get(server).reset(ID);
        seatAbove(server, Grimmjow.ROW, souls);
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            BossLedger.get(server).reset(ID);
            souls.forEach(ArrancarRoster.get(server)::remove);
            sweep(helper, made.toArray(new Entity[0]));
        });
    }

    /** A real player joined in survival here, a soul of this state and maximum reiryoku, listed in these souls. */
    private static ServerPlayer joinedAs(GameTestHelper helper, List<UUID> souls, SoulState state, float reiryoku, double x) {
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, x, 8.5);
        soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(state, reiryoku));
        souls.add(soul.getUUID());
        return soul;
    }

    /** A blow of this much from this soul, which must land: the health it took. */
    private static float blow(GameTestHelper helper, Grimmjow body, ServerPlayer soul, float amount) {
        float before = body.getHealth();
        helper.assertTrue(strike(body, soul, amount), "a blow of " + amount + " never landed on him");
        return before - body.getHealth();
    }

    /** Fells him with this soul's blow, which must fell him. */
    private static void felled(GameTestHelper helper, Grimmjow body, ServerPlayer soul) {
        helper.assertTrue(fell(body, soul.damageSources().playerAttack(soul)) && body.isBeaten(), "he was not felled");
    }

    /** How many of these lines have this key. */
    private static long count(List<Component> lines, String key) {
        return lines.stream().filter(line -> GateTests.says(line, key, -1)).count();
    }

    private static long told(ServerPlayer soul, String key) {
        return count(TestPlayers.chat(soul), key);
    }

    private static int seat(ServerPlayer soul) {
        return ArrancarRank.of(SoulLogic.get(soul)).seat();
    }

    // ---- V1. The seat won ----

    /**
     * Test V1. At his kept body's fall the credited soul whose blows took the most of his health takes his seat, read as
     * his fall's growth leaves it: an Arrancar just under the line, whose two blows beat the second's one greater blow. A
     * blow struck before he was whole again counts for nothing, a soul in creative at his fall is skipped, and the felling
     * blow counts only the health it took. The winner wears the 6, told once; the ledger lists the souls credited, the
     * status names a holder and the rank command refuses the seat. A body set at his post while he is away moves no seat.
     * After a reset his fall lapses the win: the winner is told the seat is his, and the status says so. Kills: the harm
     * put not summed, kept when whole, credited to a soul not credited or the felling blow's whole; the line read before
     * the growth; the seat offered before he is away, while he was away or with no lapse before the mark; the won line
     * missing or twice; and the status or the rank command blind to the won seat.
     */
    @GameTest(template = "field", batch = "grimmjow_seat_won")
    public static void theSoulThatDidMostHarmTakesHisSeat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        List<UUID> souls = new ArrayList<>();
        List<Entity> made = new ArrayList<>();
        seated(helper, souls, made);
        float line = ArrancarRank.espadaMinMaxReiryoku();
        ServerPlayer most = joinedAs(helper, souls, SoulState.ARRANCAR, line - 10.0F, 1.5);
        ServerPlayer second = joinedAs(helper, souls, SoulState.ARRANCAR, line + 100.0F, 3.5);
        ServerPlayer creative = joinedAs(helper, souls, SoulState.ARRANCAR, line + 200.0F, 5.5);
        ServerPlayer felling = joinedAs(helper, souls, SoulState.ARRANCAR, 1_000.0F, 7.5);
        int sexta = Grimmjow.ROW.seat();
        long now = BossLedger.now(server);
        Grimmjow body = keptBody(helper, made, ModEntities.GRIMMJOW.get(), ID, 4, 4);
        // Whole again while sealed on a 20th tick of his, he forgets the second's first blow.
        float forgotten = blow(helper, body, second, 90.0F);
        body.setHealth(body.getMaxHealth());
        body.tickCount = 20;
        body.everySecond(List.of());
        float skipped = blow(helper, body, creative, 90.0F);
        creative.setGameMode(GameType.CREATIVE);
        float first = blow(helper, body, most, 30.0F), again = blow(helper, body, most, 30.0F);
        float greater = blow(helper, body, second, 33.0F);
        helper.assertTrue(greater > Math.max(first, again) && greater < first + again && forgotten + greater > first + again
                        && skipped > first + again && !ArrancarRank.ofTheLine(SoulLogic.get(most)),
                "the blows took " + forgotten + ", " + skipped + ", " + first + ", " + again + " and " + greater
                        + ", or the soul under the line was of it before the fall");
        felled(helper, body, felling);
        ArrancarRank kept = ArrancarRoster.keep(felling, SoulLogic.get(felling), now);
        helper.assertTrue(seat(most) == sexta && ArrancarRank.of(SoulLogic.get(most)).tattooNumber() == sexta
                        && told(most, WON) == 1 && told(second, WON) + told(creative, WON) + told(felling, WON) == 0
                        && kept.seat() != sexta && BossLedger.get(server).beatenBy(ID)
                        .equals(Set.of(most.getUUID(), second.getUUID(), felling.getUUID())),
                "the soul that did most harm is " + ArrancarRank.of(SoulLogic.get(most)) + ", told the won line "
                        + told(most, WON) + " times; the felling soul is " + kept + "; beaten by "
                        + BossLedger.get(server).beatenBy(ID));
        List<Component> status = GateTests.run(level, "bleach boss grimmjow status");
        List<Component> refused = GateTests.run(level,
                "bleach rank " + BossLedgerTests.named(most, "bleach_seat_won") + " espada " + sexta);
        helper.assertTrue(count(status, SEAT) == 1 && count(status, HIS) == 0 && refused.size() == 1
                        && GateTests.says(refused.get(0), "commands.bleach.rank.named_seat", -1),
                "while the seat is won the status said " + status + " and the rank command " + refused);

        // A body set at his post while he is away: the second does it the most harm, and no seat moves.
        body.discard();
        Grimmjow set = keptBody(helper, made, ModEntities.GRIMMJOW.get(), ID, 4, 10);
        blow(helper, set, second, 60.0F);
        felled(helper, set, felling);
        helper.assertTrue(ArrancarRoster.keep(most, SoulLogic.get(most), now).seat() == sexta && told(most, WON) == 1
                        && told(second, WON) == 0,
                "a body set at his post while he is away moved his seat, or the winner was told again");

        // A reset, then a kept body felled by no soul of the line, with no keep between: his fall lapses the win.
        BossLedger.get(server).reset(ID);
        set.discard();
        felled(helper, keptBody(helper, made, ModEntities.GRIMMJOW.get(), ID, 10, 10), felling);
        ArrancarRank lapsed = ArrancarRoster.keep(most, SoulLogic.get(most), now);
        List<Component> after = GateTests.run(level, "bleach boss grimmjow status");
        helper.assertTrue(lapsed.seat() != sexta && told(most, NAMED) == 1 && told(most, WON) == 1
                        && count(after, HIS) == 1 && count(after, SEAT) == 0,
                "after a reset and a fall the winner is " + lapsed + ", told the seat is his " + told(most, NAMED)
                        + " times, and the status said " + after);
        helper.succeed();
    }

    // ---- V2. Harm not of the line ----

    /**
     * Test V2. No greater harm by a soul not of the line moves his seat at his kept body's fall: a Shinigami's of the
     * line's reiryoku over an Arrancar of the line's, then, after a reset, an Arrancar's under the line even with the
     * growth. The line is at its reiryoku, whole, and an Arrancar's alone. Kills: the seat to the first of the line in
     * place of the top, to an Arrancar under it or to a soul of its reiryoku that is no Arrancar; the edge read wrong.
     */
    @GameTest(template = "field", batch = "grimmjow_seat_kept")
    public static void aGreaterHarmNotOfTheLineMovesNoSeat(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        List<UUID> souls = new ArrayList<>();
        List<Entity> made = new ArrayList<>();
        seated(helper, souls, made);
        float line = ArrancarRank.espadaMinMaxReiryoku();
        ServerPlayer shinigami = joinedAs(helper, souls, SoulState.SHINIGAMI, line + 100.0F, 1.5);
        ServerPlayer arrancar = joinedAs(helper, souls, SoulState.ARRANCAR, line + 100.0F, 3.5);
        ServerPlayer weak = joinedAs(helper, souls, SoulState.ARRANCAR, 1_000.0F, 5.5);
        int sexta = Grimmjow.ROW.seat();
        long now = BossLedger.now(server);
        Grimmjow body = keptBody(helper, made, ModEntities.GRIMMJOW.get(), ID, 4, 4);
        float lesser = blow(helper, body, arrancar, 30.0F);
        helper.assertTrue(blow(helper, body, shinigami, 60.0F) > lesser, "the Shinigami's blow took no more");
        felled(helper, body, weak);
        helper.assertTrue(ArrancarRoster.get(server).holder(sexta, now) == null && told(arrancar, WON) == 0,
                "the Shinigami's greater harm gave his seat to the Arrancar of the line");
        BossLedger.get(server).reset(ID);
        body.discard();
        Grimmjow next = keptBody(helper, made, ModEntities.GRIMMJOW.get(), ID, 4, 10);
        lesser = blow(helper, next, arrancar, 30.0F);
        helper.assertTrue(blow(helper, next, weak, 60.0F) > lesser, "the weak Arrancar's blow took no more");
        felled(helper, next, shinigami);
        helper.assertTrue(ArrancarRoster.get(server).holder(sexta, now) == null && told(arrancar, WON) == 0
                        && told(weak, WON) == 0 && !ArrancarRank.ofTheLine(SoulLogic.get(weak)),
                "the greater harm of an Arrancar under the line moved his seat");
        helper.assertTrue(ArrancarRank.ofTheLine(ShinigamiTests.soul(SoulState.ARRANCAR, line))
                        && !ArrancarRank.ofTheLine(ShinigamiTests.soul(SoulState.ARRANCAR, line - 0.5F))
                        && !ArrancarRank.ofTheLine(ShinigamiTests.soul(SoulState.SHINIGAMI, line))
                        && !ArrancarRank.ofTheLine(SoulLogic.get(shinigami)),
                "the line is not an Arrancar's at its reiryoku, whole");
        helper.succeed();
    }

    // ---- The words every seat shares ----

    /**
     * A line told of any Espada names the seat or its Espada, never "he" or "she", so that it fits every one of them: each
     * line of a number's rank, of /bleach boss and /bleach rank and of the frame the Espada share, the five that tell of a
     * seat won among them. Kills: one of the five left as it was, or a later shared line that says "his".
     */
    @GameTest(template = "empty")
    public static void noSharedLineSaysHe(GameTestHelper helper) {
        JsonObject lang = JsonParser.parseString(new String(BankaiFormTests.asset(helper, "lang/en_us.json"),
                StandardCharsets.UTF_8)).getAsJsonObject();
        List<String> shared = lang.keySet().stream().filter(key -> SHARED.matcher(key).matches()).toList();
        helper.assertTrue(shared.containsAll(List.of(WON, NAMED, SEAT, HIS, "commands.bleach.rank.named_seat")),
                "a line of a seat won is not among the shared lines " + shared);
        Pattern one = Pattern.compile("\\b(he|him|his|she|her|hers)\\b", Pattern.CASE_INSENSITIVE);
        for (String key : shared) {
            String line = lang.get(key).getAsString();
            helper.assertFalse(one.matcher(line).find(), key + " does not fit every Espada: " + line);
        }
        helper.succeed();
    }
}
