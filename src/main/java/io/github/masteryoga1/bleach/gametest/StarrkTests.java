package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Baraggan;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Starrk;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what makes Starrk himself, his row, look and ground, and for the seats, none left open once he has his. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class StarrkTests extends NamedEspadaSupport {
    private static final String ID = "starrk";
    private static final String WON = "message.bleach.arrancar.rank.won";
    private static final String NAMED = "message.bleach.arrancar.rank.named_seat";

    private StarrkTests() {
    }

    /** An Arrancar joined in the field with this much maximum reiryoku, as his 3,000 would cut the blows of STRIKER. */
    private static ServerPlayer arrancar(GameTestHelper helper, float reiryoku) {
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 1.5, 8.5);
        soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR, reiryoku));
        return soul;
    }

    /** His kept body, his ledger row reset now and as the test ends, when this soul leaves the roster and he the field. */
    private static Starrk kept(GameTestHelper helper, ServerPlayer soul) {
        BossLedger ledger = BossLedger.get(soul.server);
        ledger.reset(ID);
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            ledger.reset(ID);
            ArrancarRoster.get(soul.server).remove(soul.getUUID());
            sweep(helper, made.toArray(new Entity[0]));
        });
        return keptBody(helper, made, ModEntities.STARRK.get(), ID, 4, 4);
    }

    /** How often this soul was told the line with this key. */
    private static long told(ServerPlayer soul, String key) {
        return TestPlayers.chat(soul).stream().filter(line -> GateTests.says(line, key, -1)).count();
    }

    /**
     * Test S3. His kept body holds the first seat, over Baraggan in reiryoku and health, his feet on his bed's wool, no hole
     * or number drawn on him, his cut, blade, art and lines his own. At half his health he is due to release; at a tenth he
     * falls to an Arrancar his equal, who has his advancement and his seat. Kills: his health, days, bar or ground read from
     * another's; a row with no release or the Gran Rey Cero, or left out of its list, as his keeper; a hole or a number
     * drawn; the blade's name, model or command wrong; and a file, a line or his advancement missing.
     */
    @GameTest(template = "field", batch = "starrk")
    public static void starrkHasHisOwnRowBodyAndGround(GameTestHelper helper) {
        NamedEspada.Row row = Starrk.ROW, under = Baraggan.ROW;
        ServerPlayer soul = arrancar(helper, row.maxReiryoku());
        Starrk body = kept(helper, soul);
        EspadaKeeper keeper = EspadaKeeper.STARRK;
        helper.assertTrue(NamedEspada.rows().contains(row) && body.rank().equals(new ArrancarRank(0, 1))
                        && EspadaKeeper.keeping(body) == keeper && keeper.seat() == 1 && !row.granReyCero()
                        && row.colour() == BossEvent.BossBarColor.WHITE && under.maxReiryoku() < row.maxReiryoku(),
                "he holds " + body.rank() + ", his bar " + row.colour() + ", kept by " + EspadaKeeper.keeping(body));
        EspadaGround ground = row.ground();
        BlockPos feet = BlockPos.containing(ground.post()).below();
        helper.assertTrue(keeper.ground() == ground && ground.palace() == HuecoMundoPlan.Palace.STARRK && ground.yaw() == -90
                        && ground.palace().at(feet.getX(), feet.getY(), feet.getZ()) == HuecoMundoPlan.Hall.CUSHION,
                "his ground is " + ground + ", or his feet, over " + feet.toShortString() + ", are not on his bed");
        float whole = body.getMaxHealth();
        helper.assertTrue(whole == 660.0F && under.health().getDefault() < whole && row.health() == BleachConfig.STARRK_HEALTH
                        && body.soul().maxReiryoku() == 3_000.0F, "he has " + whole + " health, or not his own key's, and "
                + body.soul().maxReiryoku() + " reiryoku");
        helper.assertTrue(body.holePlace() < 0 && body.tattooSpot() == null && body.remnantShape() < 0
                && body.getBbWidth() == 0.6F && body.getBbHeight() == 1.8F, "a hole, a number or an NPC's remnant is drawn on"
                + " him, or he is " + body.getBbHeight() + " tall");
        ItemStack blade = body.getMainHandItem();
        String jacket = "textures/models/armor/starrk_uniform_layer_1.png";
        helper.assertTrue(ZanpakutoTests.model(blade) == 11 && Component.translatable("arrancar_blade.bleach.los_lobos")
                        .withColor(0x3E7FD6).equals(blade.get(DataComponents.ITEM_NAME))
                        && BleachMod.id(jacket).equals(body.uniform().texture(false)), "he wears another's uniform, or holds "
                + blade.getHoverName().getString() + " in model " + ZanpakutoTests.model(blade));
        for (String path : List.of(jacket, jacket.replace("_1", "_2"), "textures/entity/starrk.png",
                "textures/entity/starrk_released.png", jacket.replace(".", "_released."), jacket.replace("1.", "2_released."),
                "textures/entity/starrk_look.png", "textures/item/los_lobos.png", "models/item/los_lobos.json")) {
            BankaiFormTests.asset(helper, path);
        }
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8)
                + new String(BankaiFormTests.asset(helper, "models/item/arrancar_blade.json"), StandardCharsets.UTF_8);
        for (String key : List.of("message.bleach.lilynette.greet", "message.bleach.lilynette.ducks", body.line("taunt"),
                "message.bleach.lilynette.volley", "death.attack.bleach.cero_metralleta", body.line("fall"),
                body.line("to_bed"), body.line("fellow"), body.line("fellows"), "message.bleach.lilynette.guns",
                "message.bleach.lilynette.home", "bossbar.bleach.starrk.released", "bossbar.bleach.starrk",
                "death.attack.bleach.wolf_burst", "death.attack.bleach.wolf_burst.item", body.line("pack"),
                "arrancar_blade.bleach.los_lobos.command\": \"Kechirase", body.line("empty"), body.line("both"),
                "model_data\": 11}, \"model\": \"bleach:item/los_lobos")) {
            helper.assertTrue(lang.contains(key + "\""), "the lang or the blade's models have not " + key);
        }
        float half = body.floor();
        body.release(0);
        helper.assertTrue(half == whole * 0.5F && Math.abs(body.floor() - body.getMaxHealth() * 0.1F) < 1.0E-3
                && body.tattooSpot() == ArrancarRank.Spot.HAND_LEFT, "he is to release at " + half + ", and then his floor"
                + " is " + body.floor() + ", his number on his " + body.tattooSpot());
        KidoTests.withConfig(BleachConfig.STARRK_RETURN_DAYS, 5, () -> helper.assertTrue(
                fell(body, soul.damageSources().playerAttack(soul)) && body.isBeaten() && BossLedger.get(soul.server)
                        .waitLeft(ID, BossLedger.now(soul.server)) == 5L * BossLedger.TICKS_PER_DAY
                        && DangaiTests.earned(soul, Milestones.STARRK) && ArrancarRank.of(SoulLogic.get(soul)).seat() == 1,
                "felled he is not beaten or not away his key's 5 days, or the soul has not his advancement or his seat"));
        helper.succeed();
    }

    /**
     * Test S4. Ten Arrancar of 9,000 and a stronger player are dealt all ten seats by a roster that holds none, and not one
     * by the server's, read from what that saved: the player, the first by strength, is Privaron Espada 101 on it, told once.
     * Felling his kept body wins it the first seat, told once; the rank command refuses to seat it in any of the ten, by
     * name; and once he may come again it is 101 again. Kills: a seat still dealt by strength; {@code holdsSeat} forgetting
     * the last row; a seat the command gives; the old holder untold or told at each deal; a win that never comes or lapses.
     */
    @GameTest(template = "field", batch = "starrk_seats")
    public static void everySeatIsWonNow(GameTestHelper helper) {
        ServerPlayer first = arrancar(helper, 9_001.0F);
        Starrk body = kept(helper, first);
        long now = BossLedger.now(first.server);
        ArrancarRoster open = new ArrancarRoster(seat -> false);
        for (int n = 1; n <= ArrancarRank.SEATS; n++) {
            open.note(new UUID(0L, n), "soul" + n, 0, 9_000.0F, now);
        }
        int before = ArrancarRoster.keep(first, SoulLogic.get(first), open, now).seat();
        ArrancarRoster read = ArrancarRoster.factory(first.server).deserializer()
                .apply(open.save(new CompoundTag(), first.registryAccess()), first.registryAccess());
        List<Long> seated = Stream.of(open, read).map(roster -> roster.entries(now).stream()
                .filter(entry -> entry.rank().kind() == ArrancarRank.Kind.ESPADA).count()).toList();
        helper.assertTrue(before == 1 && seated.equals(List.of(10L, 0L)), "by strength the player held seat " + before
                + ", and the roster with every seat open, then the server's, seated " + seated);
        ArrancarRoster.keep(first, SoulLogic.get(first), read, now);
        int lost = ArrancarRoster.keep(first, SoulLogic.get(first), read, now).seat();
        helper.assertTrue(lost == 101 && told(first, NAMED) == 1, "who held the first by strength is " + lost
                + ", told " + told(first, NAMED) + " times");
        helper.assertTrue(fell(body, first.damageSources().playerAttack(first)) && body.isBeaten(), "he was not felled");
        String command = "bleach rank " + BossLedgerTests.named(first, "bleach_every_seat") + " espada ";
        for (int seat = 1; seat <= ArrancarRank.SEATS; seat++) {
            List<Component> said = GateTests.run(helper.getLevel(), command + seat);
            helper.assertTrue(said.size() == 1 && GateTests.says(said.get(0), "commands.bleach.rank.named_seat", -1),
                    "asked to seat an Arrancar of 9,000 in seat " + seat + ", the rank command said " + said);
        }
        int won = ArrancarRoster.keep(first, SoulLogic.get(first), now).seat();
        BossLedger.get(first.server).reset(ID);
        int after = ArrancarRoster.keep(first, SoulLogic.get(first), now).seat();
        helper.assertTrue(won == 1 && told(first, WON) == 1 && after == 101 && told(first, NAMED) == 2,
                "who beat him held seat " + won + ", told " + told(first, WON) + " times, then " + after + ", told "
                        + told(first, NAMED) + " times in all");
        helper.succeed();
    }
}
