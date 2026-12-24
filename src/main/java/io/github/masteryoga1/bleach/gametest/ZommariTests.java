package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Szayelaporro;
import io.github.masteryoga1.bleach.entity.Zommari;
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
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what makes Zommari himself, his row, his look and his fall, on the frame Grimmjow's tests pin. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ZommariTests extends NamedEspadaSupport {
    private static final String ID = "zommari";

    private ZommariTests() {
    }

    /**
     * Test Z3. His kept body holds the seventh seat with 1,800 reiryoku, at 390 health or what his own key sets, both
     * between his neighbours' in the seats, with no Gran Rey Cero, his ground his hall, his bar yellow. No mark is drawn on
     * him, he wears his own cut and holds Brujería in the Arrancar blade's model 5, its command his own, and his art's
     * files and his lines are there. His row's one release is at half and leaves him whole; released, in his covering, his
     * floor is a tenth; there he falls, crediting both souls who struck him, and is away the days his own key sets, 3 by
     * default, his seat with the Arrancar who did him most harm, as his status says. All in one tick, on the server's
     * ledger and roster, both put back as it ends. Kills: his health, days, bar or ground read from another's; a release at
     * another share, or in his sealed cut; his row or his keeper left out of its list; the blade's model, name or command
     * wrong or its override missing; and a file, a line or his advancement missing.
     */
    @GameTest(template = "field", batch = "zommari")
    public static void zommariHasHisOwnRowAndBody(GameTestHelper helper) {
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
        Zommari body = keptBody(helper, made, ModEntities.ZOMMARI.get(), ID, 4, 4);
        NamedEspada.Row row = Zommari.ROW, under = Szayelaporro.ROW, over = Grimmjow.ROW;
        EspadaKeeper keeper = EspadaKeeper.ZOMMARI;
        helper.assertTrue(NamedEspada.rows().contains(row) && body.rank().equals(new ArrancarRank(0, 7))
                        && EspadaKeeper.keeping(body) == keeper && keeper.seat() == 7
                        && body.soul().maxReiryoku() == 1_800.0F && !row.granReyCero()
                        && row.colour() == BossEvent.BossBarColor.YELLOW,
                "he holds " + body.rank() + " with " + body.soul().maxReiryoku() + ", his bar " + row.colour()
                        + ", kept by " + EspadaKeeper.keeping(body));
        EspadaGround ground = row.ground();
        helper.assertTrue(keeper.ground() == ground && ground.palace() == HuecoMundoPlan.Palace.ZOMMARI
                        && ground.post().equals(HuecoMundoPlan.ZOMMARI_POST)
                        && ground.yaw() == HuecoMundoPlan.ZOMMARI_YAW, "his ground is " + ground);
        float whole = body.getMaxHealth();
        HollowPlayerTests.assertClose(helper, whole, 390.0, "his health");
        helper.assertTrue(under.health().getDefault() < row.health().getDefault()
                        && row.health().getDefault() < over.health().getDefault() && under.maxReiryoku() < row.maxReiryoku()
                        && row.maxReiryoku() < over.maxReiryoku(), "his health or reiryoku is not between his neighbours'");
        KidoTests.withConfig(BleachConfig.ZOMMARI_HEALTH, 300.0, () -> {
            Zommari weaker = espada(helper, ModEntities.ZOMMARI.get(), 9, 2, 9);
            made.add(weaker);
            HollowPlayerTests.assertClose(helper, weaker.getMaxHealth(), 300.0, "his health with zommari_health at 300");
        });

        ItemStack blade = body.getMainHandItem();
        helper.assertTrue(body.holePlace() < 0 && body.tattooSpot() == null && body.remnantShape() < 0,
                "an NPC's mark is drawn on him");
        helper.assertTrue(ZanpakutoTests.model(blade) == 5 && Component.translatable("arrancar_blade.bleach.brujeria")
                        .withColor(body.look().bladeColour()).equals(blade.get(DataComponents.ITEM_NAME)),
                "he holds " + blade.getHoverName().getString() + " in model " + ZanpakutoTests.model(blade));
        String jacket = "textures/models/armor/zommari_uniform_layer_1.png",
                hakama = "textures/models/armor/zommari_uniform_layer_2.png";
        helper.assertTrue(BleachMod.id(jacket).equals(body.uniform().texture(false))
                        && BleachMod.id(hakama).equals(body.uniform().texture(true)),
                "he wears " + body.uniform().texture(false) + " and " + body.uniform().texture(true));
        for (String path : List.of(jacket, hakama, body.look().releasedUniform().texture(false).getPath(),
                body.look().releasedUniform().texture(true).getPath(), "textures/entity/zommari.png",
                "textures/entity/zommari_look.png", "textures/item/brujeria.png", "models/item/brujeria.json")) {
            BankaiFormTests.asset(helper, path);
        }
        String blades = new String(BankaiFormTests.asset(helper, "models/item/arrancar_blade.json"), StandardCharsets.UTF_8);
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8);
        helper.assertTrue(blades.contains("{\"custom_model_data\": 5}, \"model\": \"bleach:item/brujeria\""),
                "the Arrancar blade's model 5 is not Brujería: " + blades);
        for (String key : List.of("challenge", "taunt", "still", "fall")) {
            helper.assertTrue(lang.contains("\"" + body.line(key) + "\": "), "the lang has no line " + body.line(key));
        }
        helper.assertTrue(lang.contains("\"arrancar_blade.bleach.brujeria.command\": \"Shizumare\""),
                "Brujería's command is not its own");

        seatAbove(server, row, souls);
        ServerPlayer most = joined(helper, GameType.SURVIVAL, 1.5, 8.5);
        most.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR,
                ArrancarRank.espadaMinMaxReiryoku() + 100.0F));
        ServerPlayer felling = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        souls.add(most.getUUID());
        body.release(0);
        helper.assertTrue(row.releases().equals(List.of(0.5F)) && row.releasedHealth() == 1.0F
                        && body.form() == NamedEspada.RELEASED
                        && body.uniform().texture(false).getPath().endsWith("_layer_1_released.png")
                        && Math.abs(body.floor() - whole * 0.1F) < 1.0E-3 && strike(body, most, 60.0F),
                "released, from " + row.releases() + " to " + row.releasedHealth() + ", he is in form " + body.form() + " in "
                        + body.uniform().texture(false) + ", his floor " + body.floor() + ", or no blow lands");
        helper.assertTrue(BleachConfig.ZOMMARI_RETURN_DAYS.getDefault() == 3, "his return days' default is not 3");
        KidoTests.withConfig(BleachConfig.ZOMMARI_RETURN_DAYS, 5, () -> helper.assertTrue(
                fell(body, felling.damageSources().playerAttack(felling)) && body.isBeaten()
                        && Math.abs(body.getHealth() - body.floor()) < 1.0E-3
                        && DangaiTests.earned(most, Milestones.ZOMMARI)
                        && DangaiTests.earned(felling, Milestones.ZOMMARI)
                        && BossLedger.get(server).waitLeft(ID, now) == 5L * BossLedger.TICKS_PER_DAY,
                "felled at " + body.getHealth() + " he is beaten " + body.isBeaten() + ", a soul has not his advancement, or"
                        + " he is away " + BossLedger.get(server).waitLeft(ID, now) + " ticks, not his key's 5 days"));
        List<Component> status = GateTests.run(helper.getLevel(), "bleach boss zommari status");
        helper.assertTrue(ArrancarRank.of(SoulLogic.get(most)).seat() == 7
                        && status.stream().anyMatch(line -> GateTests.says(line, "commands.bleach.boss.status.seat", -1)),
                "the Arrancar who did him most harm is " + ArrancarRank.of(SoulLogic.get(most)) + ", and the status said "
                        + status);
        helper.succeed();
    }
}
