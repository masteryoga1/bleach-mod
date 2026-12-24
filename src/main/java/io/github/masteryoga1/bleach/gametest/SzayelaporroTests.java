package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Aaroniero;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Szayelaporro;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.PowerPath;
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
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what makes Szayelaporro himself, his row, his look and his one phase, on the frame Grimmjow's tests pin. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SzayelaporroTests extends NamedEspadaSupport {
    private static final String ID = "szayelaporro";

    private SzayelaporroTests() {
    }

    /**
     * Test O1. His kept body holds the eighth seat, risen from an Adjuchas with 1,700 reiryoku, at 380 health or what his
     * own key sets, both between his neighbours' in the seats, with no Gran Rey Cero, his ground his laboratory. No mark is
     * drawn on him, he wears his own cut and holds Fornicarás in the Arrancar blade's model 4, and his art's files and his
     * lines are there. A blow past half his health, and a release asked of him, leave him sealed as he was, his floor a
     * tenth; there he falls, crediting both souls who struck him, and is away the days his own key sets, 3 by default, his
     * seat with the Arrancar who did him most harm, as his status says. All in one tick, on the server's ledger and roster,
     * both put back as it ends. Kills: his health, days or ground read from another's; a row given a release, or floored at
     * a half; his row or his keeper left out of its list; the blade's model or name wrong or its override missing; and a
     * file, a line or his advancement missing.
     */
    @GameTest(template = "field", batch = "szayelaporro")
    public static void szayelaporroHasHisOwnRowAndBody(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        long now = BossLedger.now(server);
        List<UUID> souls = new ArrayList<>();
        List<Entity> made = new ArrayList<>();
        BossLedger.get(server).reset(ID);
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            BossLedger.get(server).reset(ID);
            souls.forEach(ArrancarRoster.get(server)::remove);
            sweep(helper, made.toArray(new Entity[0]));
        });
        Szayelaporro body = keptBody(helper, made, ModEntities.SZAYELAPORRO.get(), ID, 4, 4);
        NamedEspada.Row row = Szayelaporro.ROW, under = Aaroniero.ROW, over = Grimmjow.ROW;
        EspadaKeeper keeper = EspadaKeeper.SZAYELAPORRO;
        helper.assertTrue(NamedEspada.rows().contains(row) && body.rank().equals(new ArrancarRank(0, 8))
                        && EspadaKeeper.keeping(body) == keeper && keeper.seat() == 8
                        && body.soul().tier(PowerPath.HOLLOW) == HollowTier.ADJUCHAS.tier()
                        && body.soul().maxReiryoku() == 1_700.0F && !row.granReyCero(),
                "he holds " + body.rank() + " from Hollow tier " + body.soul().tier(PowerPath.HOLLOW) + " with "
                        + body.soul().maxReiryoku() + ", kept by " + EspadaKeeper.keeping(body));
        EspadaGround ground = row.ground();
        helper.assertTrue(keeper.ground() == ground && ground.palace() == HuecoMundoPlan.Palace.LABORATORY
                        && ground.post().equals(HuecoMundoPlan.SZAYELAPORRO_POST)
                        && ground.yaw() == HuecoMundoPlan.SZAYELAPORRO_YAW, "his ground is " + ground);
        float whole = body.getMaxHealth();
        HollowPlayerTests.assertClose(helper, whole, 380.0, "his health");
        helper.assertTrue(under.health().getDefault() < row.health().getDefault()
                        && row.health().getDefault() < over.health().getDefault() && under.maxReiryoku() < row.maxReiryoku()
                        && row.maxReiryoku() < over.maxReiryoku(), "his health or reiryoku is not between his neighbours'");
        KidoTests.withConfig(BleachConfig.SZAYELAPORRO_HEALTH, 300.0, () -> {
            Szayelaporro weaker = espada(helper, ModEntities.SZAYELAPORRO.get(), 9, 2, 9);
            made.add(weaker);
            HollowPlayerTests.assertClose(helper, weaker.getMaxHealth(), 300.0, "his health with szayelaporro_health at 300");
        });

        ItemStack blade = body.getMainHandItem();
        helper.assertTrue(body.holePlace() < 0 && body.tattooSpot() == null && body.remnantShape() < 0,
                "an NPC's mark is drawn on him");
        helper.assertTrue(ZanpakutoTests.model(blade) == 4 && Component.translatable("arrancar_blade.bleach.fornicaras")
                        .withColor(body.look().bladeColour()).equals(blade.get(DataComponents.ITEM_NAME)),
                "he holds " + blade.getHoverName().getString() + " in model " + ZanpakutoTests.model(blade));
        String jacket = "textures/models/armor/szayelaporro_uniform_layer_1.png",
                hakama = "textures/models/armor/szayelaporro_uniform_layer_2.png";
        helper.assertTrue(BleachMod.id(jacket).equals(body.uniform().texture(false))
                        && BleachMod.id(hakama).equals(body.uniform().texture(true)),
                "he wears " + body.uniform().texture(false) + " and " + body.uniform().texture(true));
        for (String path : List.of(jacket, hakama, "textures/entity/szayelaporro.png",
                "textures/entity/szayelaporro_look.png", "textures/item/fornicaras.png", "models/item/fornicaras.json")) {
            BankaiFormTests.asset(helper, path);
        }
        String blades = new String(BankaiFormTests.asset(helper, "models/item/arrancar_blade.json"), StandardCharsets.UTF_8);
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8);
        helper.assertTrue(blades.contains("{\"custom_model_data\": 4}, \"model\": \"bleach:item/fornicaras\""),
                "the Arrancar blade's model 4 is not Fornicarás: " + blades);
        for (String key : List.of("challenge", "taunt", "mend_lumina", "mend_verona", "fall")) {
            helper.assertTrue(lang.contains("\"" + body.line(key) + "\": "), "the lang has no line " + body.line(key));
        }

        seatAbove(server, row, souls);
        ServerPlayer most = joined(helper, GameType.SURVIVAL, 1.5, 8.5);
        most.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR,
                ArrancarRank.espadaMinMaxReiryoku() + 100.0F));
        ServerPlayer felling = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        souls.add(most.getUUID());
        body.setHealth(whole * 0.5F + 1.0F);
        helper.assertTrue(strike(body, most, 60.0F) && body.getHealth() < whole * 0.5F, "the blow left him at "
                + body.getHealth() + ", not under half his health");
        float left = body.getHealth();
        body.release(0);
        helper.assertTrue(body.form() == NamedEspada.SEALED && !body.isImmobile() && !body.isBeaten()
                        && body.getHealth() == left && Math.abs(body.floor() - whole * 0.1F) < 1.0E-3,
                "under half his health he is in form " + body.form() + " at " + body.getHealth() + ", his floor "
                        + body.floor());
        helper.assertTrue(BleachConfig.SZAYELAPORRO_RETURN_DAYS.getDefault() == 3, "his return days' default is not 3");
        KidoTests.withConfig(BleachConfig.SZAYELAPORRO_RETURN_DAYS, 5, () -> helper.assertTrue(
                fell(body, felling.damageSources().playerAttack(felling)) && body.isBeaten()
                        && Math.abs(body.getHealth() - body.floor()) < 1.0E-3
                        && DangaiTests.earned(most, Milestones.SZAYELAPORRO)
                        && DangaiTests.earned(felling, Milestones.SZAYELAPORRO)
                        && BossLedger.get(server).waitLeft(ID, now) == 5L * BossLedger.TICKS_PER_DAY,
                "felled at " + body.getHealth() + " he is beaten " + body.isBeaten() + ", a soul has not his advancement, or"
                        + " he is away " + BossLedger.get(server).waitLeft(ID, now) + " ticks, not his key's 5 days"));
        List<Component> status = GateTests.run(helper.getLevel(), "bleach boss szayelaporro status");
        helper.assertTrue(ArrancarRank.of(SoulLogic.get(most)).seat() == 8
                        && status.stream().anyMatch(line -> GateTests.says(line, "commands.bleach.boss.status.seat", -1)),
                "the Arrancar who did him most harm is " + ArrancarRank.of(SoulLogic.get(most)) + ", and the status said "
                        + status);
        helper.succeed();
    }
}
