package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Baraggan;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Ulquiorra;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what makes Baraggan himself, his row, look and ground, and what he does without, on the frame of the rest. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BaragganTests extends NamedEspadaSupport {
    private static final String ID = "baraggan";

    private BaragganTests() {
    }

    /**
     * Test B3. His kept body holds the second seat, over Ulquiorra in reiryoku and health, before the throne of his hall, his
     * bar white, no larger than an Arrancar. Neither hole nor number is drawn on him, and his cut, his axe, his art's files
     * and his lines are his own. He releases once, at half, to his key's 0.6; a tenth fells him, crediting both souls who
     * struck him, his seat with the Arrancar who did him most harm. All in one tick, on the server's ledger and roster, both
     * put back as it ends. Kills: his health, days, bar or ground read from another's; a row given two releases or the Gran
     * Rey Cero, or left out of its list, as his keeper; a hole or a number drawn; the axe's name, model or command wrong; and
     * a file, a line or his advancement missing.
     */
    @GameTest(template = "field", batch = "baraggan")
    public static void baragganHasHisOwnRowBodyAndGround(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        BossLedger.get(server).reset(ID);
        List<UUID> souls = new ArrayList<>();
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            BossLedger.get(server).reset(ID);
            souls.forEach(ArrancarRoster.get(server)::remove);
            sweep(helper, made.toArray(new Entity[0]));
        });
        Baraggan body = keptBody(helper, made, ModEntities.BARAGGAN.get(), ID, 4, 4);
        NamedEspada.Row row = Baraggan.ROW, under = Ulquiorra.ROW;
        EspadaKeeper keeper = EspadaKeeper.BARAGGAN;
        helper.assertTrue(NamedEspada.rows().contains(row) && body.rank().equals(new ArrancarRank(0, 2))
                        && EspadaKeeper.keeping(body) == keeper && keeper.seat() == 2 && !row.granReyCero()
                        && row.colour() == BossEvent.BossBarColor.WHITE && under.maxReiryoku() < row.maxReiryoku(),
                "he holds " + body.rank() + ", his bar " + row.colour() + ", kept by " + EspadaKeeper.keeping(body));
        helper.assertTrue(keeper.ground() == row.ground() && row.ground().equals(new EspadaGround(
                HuecoMundoPlan.Palace.BARAGGAN, HuecoMundoPlan.BARAGGAN_POST, HuecoMundoPlan.BARAGGAN_YAW)),
                "his ground is " + row.ground());
        float whole = body.getMaxHealth();
        helper.assertTrue(whole == 600.0F && body.soul().maxReiryoku() == 2_800.0F
                        && row.health() == BleachConfig.BARAGGAN_HEALTH && under.health().getDefault() < whole, "he has "
                + whole + " health and " + body.soul().maxReiryoku() + " reiryoku, or another's key, or no more health");

        ItemStack axe = body.getMainHandItem();
        helper.assertTrue(body.holePlace() < 0 && body.tattooSpot() == null && body.remnantShape() < 0
                        && body.getBbWidth() == 0.6F && body.getBbHeight() == 1.8F, "a hole at place " + body.holePlace()
                + ", a number or an NPC's remnant is drawn on him, or he is " + body.getBbHeight() + " tall");
        helper.assertTrue(ZanpakutoTests.model(axe) == 10 && Component.translatable("arrancar_blade.bleach.arrogante")
                        .withColor(0x4B3B63).equals(axe.get(DataComponents.ITEM_NAME)),
                "he holds " + axe.getHoverName().getString() + " in model " + ZanpakutoTests.model(axe));
        String coat = "textures/models/armor/baraggan_uniform_layer_1.png";
        helper.assertTrue(BleachMod.id(coat).equals(body.uniform().texture(false)), "he wears another's uniform");
        for (String path : List.of(coat, coat.replace("_1", "_2"), coat.replace("_1", "_1_released"),
                coat.replace("_1", "_2_released"), "textures/entity/baraggan.png", "textures/entity/baraggan_look.png",
                "textures/entity/baraggan_released.png", "textures/entity/baraggan_released_look.png",
                "textures/item/arrogante.png", "models/item/arrogante.json")) {
            BankaiFormTests.asset(helper, path);
        }
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8)
                + new String(BankaiFormTests.asset(helper, "models/item/arrancar_blade.json"), StandardCharsets.UTF_8);
        for (String key : List.of(body.line("challenge"), body.line("taunt"), body.line("fall"), "bossbar.bleach.baraggan",
                body.line("taunt_released"), body.line("temper"), "bossbar.bleach.baraggan.released",
                "arrancar_blade.bleach.arrogante.command\": \"Kuchiro",
                "model_data\": 10}, \"model\": \"bleach:item/arrogante")) {
            helper.assertTrue(lang.contains(key + "\""), "the lang or the blade's models have not " + key);
        }

        seatAbove(server, row, souls);
        ServerPlayer most = joined(helper, GameType.SURVIVAL, 1.5, 8.5);
        ServerPlayer felling = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        most.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR, ArrancarRank.espadaMinMaxReiryoku() + 1));
        // A third of his reiryoku is over STRIKER, which would cut a blow of it: this soul is his equal.
        felling.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, row.maxReiryoku()));
        souls.add(most.getUUID());
        body.release(0);
        helper.assertTrue(row.releases().equals(List.of(0.5F)) && body.isReleased() && strike(body, most, 60.0F)
                        && row.releasedHealth() == BleachConfig.BARAGGAN_RELEASED_HEALTH_SHARE.getDefault().floatValue()
                        && Math.abs(body.floor() - whole * 0.06F) < 1.0E-3
                        && body.uniform().texture(false).getPath().endsWith("_layer_1_released.png"),
                "released, from " + row.releases() + " to " + row.releasedHealth() + ", he is in form " + body.form()
                        + " in " + body.uniform().texture(false) + ", his floor " + body.floor() + ", or no blow lands");
        KidoTests.withConfig(BleachConfig.BARAGGAN_RETURN_DAYS, 5, () -> helper.assertTrue(
                fell(body, felling.damageSources().playerAttack(felling)) && body.isBeaten()
                        && DangaiTests.earned(most, Milestones.BARAGGAN) && DangaiTests.earned(felling, Milestones.BARAGGAN)
                        && BossLedger.get(server).waitLeft(ID, BossLedger.now(server)) == 5L * BossLedger.TICKS_PER_DAY,
                "felled he is not beaten, a soul has not his advancement, or he is not away his key's 5 days"));
        helper.assertTrue(ArrancarRank.of(SoulLogic.get(most)).seat() == 2, "who did him most harm has not his seat");
        helper.succeed();
    }

    /**
     * Test B4. Rooted by Slowness 11 blocks from a husk that struck him, in 200 ticks, past every wait, he begins no Cero and
     * nothing of his harms it; Ulquiorra, placed so beside him, harms his own with a Bala and begins his Cero in that time,
     * and is taken away before it fires. In a batch of its own, as both hunt. Kills: either of his hooks left at its
     * default. So slowed, his one Sonído has no reach, and never brings him within his axe's.
     */
    @GameTest(template = "field", batch = "baraggan_sealed", timeoutTicks = 260)
    public static void heFiresNothing(GameTestHelper helper) {
        Baraggan his = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 4, 2, 2);
        Ulquiorra beside = espadaWithGoals(helper, ModEntities.ULQUIORRA.get(), 11, 2, 2);
        Husk foe = MenosTests.husk(helper, 4, 13), other = MenosTests.husk(helper, 11, 13);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, beside, foe, other));
        // More health than all Ulquiorra's Balas take meanwhile.
        for (Husk husk : List.of(foe, other)) {
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000.0);
            husk.setHealth(1_000.0F);
        }
        for (NamedEspada espada : List.of(his, beside)) {
            espada.setNoAi(false);
            espada.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1_000, 9));
        }
        boolean[] began = new boolean[2];
        helper.onEachTick(() -> {
            began[0] |= his.chargingBeam() != null;
            began[1] |= beside.chargingBeam() != null;
            if (beside.chargingBeam() != null) {
                TravelTests.discard(beside.chargingBeam(), beside);
            }
            his.setLastHurtByMob(foe);
            his.setTarget(foe);
            beside.setLastHurtByMob(other);
            beside.setTarget(other);
        });
        helper.startSequence()
                .thenExecuteAfter(200, () -> {
                    helper.assertTrue(began[1] && other.getHealth() < 1_000.0F, "beside him Ulquiorra began a Cero: "
                            + began[1] + ", and his foe has " + other.getHealth() + ", so his quiet shows nothing");
                    helper.assertTrue(!began[0] && foe.getHealth() == 1_000.0F && his.getTarget() == foe,
                            "he began a Cero: " + began[0] + ", or harmed his foe, now at " + foe.getHealth());
                })
                .thenSucceed();
    }
}
