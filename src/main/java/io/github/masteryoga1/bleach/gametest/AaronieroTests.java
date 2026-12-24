package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Aaroniero;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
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

/** Tests for what makes Aaroniero himself: his row, his look and his one phase, on the frame Grimmjow's tests pin. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class AaronieroTests extends NamedEspadaSupport {
    private static final String ID = "aaroniero";

    private AaronieroTests() {
    }

    /**
     * Test N1. His kept body holds the ninth seat, risen from a Gillian with 1,600 reiryoku, at 370 health or what his own
     * key sets, with no Gran Rey Cero. No hole, 9 or remnant is drawn on him, he wears his own cut and holds Glotonería,
     * his own, in the Arrancar blade's model 2, and his art's files and his lines are there. A blow past half his health,
     * and a release asked of him, leave him sealed as he was, his floor a tenth; there he falls, crediting both souls who
     * struck him, and is away the days his own key sets, 3 by default, his seat with the Arrancar who did him most harm,
     * as his status says. All in one tick, on the server's ledger and roster, both put back as it ends. Kills: a row of no
     * release floored at a half, or given one; his health, days or ground read from Grimmjow's; his row or his keeper left
     * out of its list; a look his id picks; the blade's model or name wrong or its override missing; and a file, a line or
     * his advancement missing.
     */
    @GameTest(template = "field", batch = "aaroniero")
    public static void aaronieroHasHisOwnRowAndBody(GameTestHelper helper) {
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
        Aaroniero body = keptBody(helper, made, ModEntities.AARONIERO.get(), ID, 4, 4);
        float whole = body.getMaxHealth();
        helper.assertTrue(NamedEspada.rows().contains(Aaroniero.ROW) && body.rank().equals(new ArrancarRank(0, 9))
                        && EspadaKeeper.keeping(body) == EspadaKeeper.AARONIERO && EspadaKeeper.AARONIERO.seat() == 9
                        && body.soul().tier(PowerPath.HOLLOW) == HollowTier.GILLIAN.tier()
                        && body.soul().maxReiryoku() == 1_600.0F && !Aaroniero.ROW.granReyCero(),
                "he holds " + body.rank() + " from Hollow tier " + body.soul().tier(PowerPath.HOLLOW) + " with "
                        + body.soul().maxReiryoku() + ", kept by " + EspadaKeeper.keeping(body));
        HollowPlayerTests.assertClose(helper, whole, 370.0, "his health");
        KidoTests.withConfig(BleachConfig.AARONIERO_HEALTH, 300.0, () -> {
            Aaroniero weaker = espada(helper, ModEntities.AARONIERO.get(), 9, 2, 9);
            made.add(weaker);
            HollowPlayerTests.assertClose(helper, weaker.getMaxHealth(), 300.0, "his health with aaroniero_health at 300");
        });

        ItemStack blade = body.getMainHandItem();
        helper.assertTrue(body.holePlace() < 0 && body.tattooSpot() == null && body.remnantShape() < 0
                        && ZanpakutoTests.model(blade) == 2 && Component.translatable("arrancar_blade.bleach.glotoneria")
                        .withColor(body.look().bladeColour()).equals(blade.get(DataComponents.ITEM_NAME)),
                "his hole is at " + body.holePlace() + " and his number at " + body.tattooSpot() + ", and he holds "
                        + blade.getHoverName().getString() + " in model " + ZanpakutoTests.model(blade));
        String jacket = "textures/models/armor/aaroniero_uniform_layer_1.png",
                hakama = "textures/models/armor/aaroniero_uniform_layer_2.png";
        helper.assertTrue(BleachMod.id(jacket).equals(body.uniform().texture(false))
                        && BleachMod.id(hakama).equals(body.uniform().texture(true)),
                "he wears " + body.uniform().texture(false) + " and " + body.uniform().texture(true));
        for (String path : List.of(jacket, hakama, "textures/entity/aaroniero.png", "textures/entity/aaroniero_look.png",
                "textures/item/glotoneria.png", "models/item/glotoneria.json")) {
            BankaiFormTests.asset(helper, path);
        }
        String blades = new String(BankaiFormTests.asset(helper, "models/item/arrancar_blade.json"), StandardCharsets.UTF_8);
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8);
        helper.assertTrue(blades.contains("{\"custom_model_data\": 2}, \"model\": \"bleach:item/glotoneria\""),
                "the Arrancar blade's model 2 is not Glotonería: " + blades);
        for (String key : List.of("challenge", "taunt", "fall")) {
            helper.assertTrue(lang.contains("\"" + body.line(key) + "\": "), "the lang has no line " + body.line(key));
        }

        // Seven souls of no player over the striker, in the seats over his that no named Espada holds.
        for (int n = 0; n < 7; n++) {
            souls.add(UUID.randomUUID());
            ArrancarRoster.get(server).note(souls.get(n), "above" + n, 0, 1.0E6F, now);
        }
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
        helper.assertTrue(BleachConfig.AARONIERO_RETURN_DAYS.getDefault() == 3, "his return days' default is not 3");
        KidoTests.withConfig(BleachConfig.AARONIERO_RETURN_DAYS, 5, () -> helper.assertTrue(
                fell(body, felling.damageSources().playerAttack(felling)) && body.isBeaten()
                        && Math.abs(body.getHealth() - body.floor()) < 1.0E-3
                        && DangaiTests.earned(most, Milestones.AARONIERO)
                        && DangaiTests.earned(felling, Milestones.AARONIERO)
                        && BossLedger.get(server).waitLeft(ID, now) == 5L * BossLedger.TICKS_PER_DAY,
                "felled at " + body.getHealth() + " he is beaten " + body.isBeaten() + ", a soul has not his advancement, or"
                        + " he is away " + BossLedger.get(server).waitLeft(ID, now) + " ticks, not his key's 5 days"));
        List<Component> status = GateTests.run(helper.getLevel(), "bleach boss aaroniero status");
        helper.assertTrue(ArrancarRank.of(SoulLogic.get(most)).seat() == 9
                        && status.stream().anyMatch(line -> GateTests.says(line, "commands.bleach.boss.status.seat", -1)),
                "the Arrancar who did him most harm is " + ArrancarRank.of(SoulLogic.get(most)) + ", and the status said "
                        + status);
        helper.succeed();
    }
}
