package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.entity.Ulquiorra;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what makes Ulquiorra himself, his row, look and terrace, and his way back to it, on the frame of the rest. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class UlquiorraTests extends NamedEspadaSupport {
    private static final String ID = "ulquiorra";

    private UlquiorraTests() {
    }

    /** A Shinigami of 900: a third of his reiryoku is over {@link #STRIKER}, which would cut a blow of it. */
    private static ServerPlayer striker(GameTestHelper helper, double x) {
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, x, 8.5);
        striker.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 900.0F));
        return striker;
    }

    /**
     * Test U1. His kept body holds the fourth seat, over Nnoitra in reiryoku and health, on the terrace, his bar green and
     * his Cero the frame's in another green. His hole is at his throat, no number is drawn on him, and his cut, his blade,
     * his art's files and his lines are his own. Past half his health he is still sealed; at a tenth he falls, crediting
     * both souls who struck him, his seat with the Arrancar who did him most harm. All in one tick, on the server's ledger
     * and roster, both put back as it ends. Kills: his health, days, bar or ground read from another's; a row given a release
     * or the Gran Rey Cero, or left out of its list, as his keeper; his Cero red, or its harm not his numbers'; the blade's
     * name, model or command wrong; and a file, a line or his advancement missing.
     */
    @GameTest(template = "field", batch = "ulquiorra")
    public static void ulquiorraHasHisOwnRowBodyAndGround(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        BossLedger.get(server).reset(ID);
        List<UUID> souls = new ArrayList<>();
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            BossLedger.get(server).reset(ID);
            souls.forEach(ArrancarRoster.get(server)::remove);
            sweep(helper, made.toArray(new Entity[0]));
        });
        Ulquiorra body = keptBody(helper, made, ModEntities.ULQUIORRA.get(), ID, 4, 4);
        NamedEspada.Row row = Ulquiorra.ROW, under = Nnoitra.ROW;
        EspadaKeeper keeper = EspadaKeeper.ULQUIORRA;
        helper.assertTrue(NamedEspada.rows().contains(row) && body.rank().equals(new ArrancarRank(0, 4))
                        && EspadaKeeper.keeping(body) == keeper && keeper.seat() == 4 && !row.granReyCero()
                        && row.colour() == BossEvent.BossBarColor.GREEN && under.maxReiryoku() < row.maxReiryoku(),
                "he holds " + body.rank() + ", his bar " + row.colour() + ", kept by " + EspadaKeeper.keeping(body));
        helper.assertTrue(keeper.ground() == row.ground() && row.ground().equals(new EspadaGround(
                HuecoMundoPlan.Palace.CROWN, HuecoMundoPlan.ULQUIORRA_POST, HuecoMundoPlan.ULQUIORRA_YAW)),
                "his ground is " + row.ground());
        float whole = body.getMaxHealth();
        HollowPlayerTests.assertClose(helper, whole, 480.0, "his health");
        helper.assertTrue(body.soul().maxReiryoku() == 2_400.0F && row.health() == BleachConfig.ULQUIORRA_HEALTH
                        && under.health().getDefault() < row.health().getDefault(), "his reiryoku is "
                + body.soul().maxReiryoku() + ", or his health is not his own key's, or not over Nnoitra's");
        CeroBeam.Spec cero = body.ceroSpec(), frame = ArrancarNpcLogic.ceroSpec(body.soul(), row.numbers(), true);
        helper.assertTrue(cero.colour() == 0x5CF08C && cero.colour() != body.look().bladeColour()
                && cero.damage() == frame.damage(), "his Cero is " + cero + ", the frame's " + frame);

        ItemStack blade = body.getMainHandItem();
        helper.assertTrue(body.holePlace() == 0 && body.tattooSpot() == null && body.remnantShape() < 0,
                "his hole is at place " + body.holePlace() + ", or a number or an NPC's remnant is drawn on him");
        helper.assertTrue(ZanpakutoTests.model(blade) == 7 && Component.translatable("arrancar_blade.bleach.murcielago")
                        .withColor(body.look().bladeColour()).equals(blade.get(DataComponents.ITEM_NAME)),
                "he holds " + blade.getHoverName().getString() + " in model " + ZanpakutoTests.model(blade));
        String jacket = "textures/models/armor/ulquiorra_uniform_layer_1.png", hakama = jacket.replace("_1", "_2");
        helper.assertTrue(BleachMod.id(jacket).equals(body.uniform().texture(false)), "he wears another's uniform");
        for (String path : List.of(jacket, hakama, "textures/entity/ulquiorra.png", "textures/entity/ulquiorra_look.png",
                "textures/item/murcielago.png", "models/item/murcielago.json")) {
            BankaiFormTests.asset(helper, path);
        }
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8);
        helper.assertTrue(new String(BankaiFormTests.asset(helper, "models/item/arrancar_blade.json"), StandardCharsets.UTF_8)
                .contains("{\"custom_model_data\": 7}, \"model\": \"bleach:item/murcielago\""), "model 7 is not Murciélago");
        for (String key : List.of(body.line("challenge"), body.line("draw"), body.line("taunt"), body.line("fall"),
                "bossbar.bleach.ulquiorra", "arrancar_blade.bleach.murcielago.command\": \"Tozase")) {
            helper.assertTrue(lang.contains("\"" + key + "\""), "the lang has not " + key);
        }

        seatAbove(server, row, souls);
        ServerPlayer most = joined(helper, GameType.SURVIVAL, 1.5, 8.5), felling = striker(helper, 3.5);
        most.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR,
                ArrancarRank.espadaMinMaxReiryoku() + 100.0F));
        souls.add(most.getUUID());
        body.setHealth(whole * 0.5F + 1.0F);
        helper.assertTrue(strike(body, most, 60.0F) && body.getHealth() < whole * 0.5F && !body.isReleased()
                && Math.abs(body.floor() - whole * 0.1F) < 1.0E-3, "past half his health he is in form " + body.form()
                + " at " + body.getHealth() + ", his floor " + body.floor());
        KidoTests.withConfig(BleachConfig.ULQUIORRA_RETURN_DAYS, 5, () -> helper.assertTrue(
                fell(body, felling.damageSources().playerAttack(felling)) && body.isBeaten()
                        && DangaiTests.earned(most, Milestones.ULQUIORRA) && DangaiTests.earned(felling, Milestones.ULQUIORRA)
                        && BossLedger.get(server).waitLeft(ID, BossLedger.now(server)) == 5L * BossLedger.TICKS_PER_DAY,
                "felled he is not beaten, a soul has not his advancement, or he is not away his key's 5 days"));
        helper.assertTrue(ArrancarRank.of(SoulLogic.get(most)).seat() == 4, "who did him most harm has not his seat");
        helper.succeed();
    }

    /**
     * Test U2. What sends him home: 2 seconds off his ground and not a tick less, on the dome under a stair's foot or the
     * rail or at the wall's own foot, or in the door; and never at his post, on a stair's lowest step or on the rail. Then
     * the act: falling, in a cart, with a foe who struck him, he stands at the post it is given, out of the cart, still, at
     * the health he had, his foe his foe yet, and another soul's felling blow credits that foe too. That the act follows the
     * rule at home is by reading alone, as no test loads the crown. Kills: a rule by height, which takes the step; one that
     * leaves out the door; a tick more or less; an act that keeps his fall or the cart, heals him, or forgets the foe or the
     * harm.
     */
    @GameTest(template = "field", batch = "ulquiorra")
    public static void offHisTerraceHeIsSetBack(GameTestHelper helper) {
        for (BlockPos on : List.of(new BlockPos(0, 144, -21), new BlockPos(28, 138, 0), new BlockPos(0, 145, -30))) {
            helper.assertFalse(Ulquiorra.mustGoBack(on, 4_000), "on his ground at " + on.toShortString() + " he is set back");
        }
        for (BlockPos off : List.of(new BlockPos(30, 136, 0), new BlockPos(0, 136, -31), new BlockPos(5, 137, 29),
                new BlockPos(0, 144, -9))) {
            helper.assertTrue(!Ulquiorra.mustGoBack(off, 39) && Ulquiorra.mustGoBack(off, 40),
                    "off his ground at " + off.toShortString() + " he is not set back at 2 seconds, or is before");
        }

        Ulquiorra body = espada(helper, ModEntities.ULQUIORRA.get(), 4, 2, 4);
        Entity cart = helper.spawn(EntityType.MINECART, 4, 2, 4);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, cart));
        ServerPlayer foe = striker(helper, 1.5), felling = striker(helper, 3.5);
        helper.assertTrue(strike(body, foe, 60.0F) && body.getHealth() < body.getMaxHealth(), "the foe's blow took nothing");
        float left = body.getHealth();
        body.setTarget(foe);
        body.setDeltaMovement(0.3, -1.5, 0.0);
        body.fallDistance = 8.0F;
        helper.assertTrue(body.startRiding(cart, true) && body.getTarget() == foe, "he rides no cart, or has no foe");
        Vec3 post = helper.absoluteVec(new Vec3(9.5, 2.0, 9.5));
        body.setBack(helper.getLevel(), post);
        helper.assertTrue(body.position().distanceTo(post) < 1.0E-6 && !body.isPassenger() && body.fallDistance == 0.0F
                        && body.getDeltaMovement().equals(Vec3.ZERO) && body.getHealth() == left && body.getTarget() == foe,
                "set back he is at " + body.position() + ", his foe " + body.getTarget() + ", at " + body.getHealth());
        helper.assertTrue(fell(body, felling.damageSources().playerAttack(felling)) && body.isBeaten()
                && DangaiTests.earned(foe, Milestones.ULQUIORRA), "his fall forgot who struck him before he was set back");
        helper.succeed();
    }
}
