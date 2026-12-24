package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Harribel;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.OlaAzulGoal;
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

/** Tests for what makes Harribel herself, her row, look and ground, and what she does without, on the frame of the rest. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HarribelTests extends NamedEspadaSupport {
    private static final String ID = "harribel";

    private HarribelTests() {
    }

    /**
     * Test H1. Her kept body holds the third seat, over Ulquiorra in reiryoku and health, on the court outside the dome, her
     * bar yellow, no larger than an Arrancar. Neither hole nor number is drawn on her, and her cut, her blade, her art's
     * files and her lines are her own. She releases once, at half, to her key's 0.7; a tenth fells her, crediting both souls
     * who struck her, her seat with the Arrancar who did her most harm. All in one tick, on the server's ledger and roster,
     * both put back as it ends. Kills: her health, days, bar or ground read from another's; a row given two releases or the
     * Gran Rey Cero, or left out of its list, as her keeper; a hole or a number drawn; the blade's name, model or command
     * wrong; and a file, a line or her advancement missing.
     */
    @GameTest(template = "field", batch = "harribel")
    public static void harribelHasHerOwnRowBodyAndGround(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        BossLedger.get(server).reset(ID);
        List<UUID> souls = new ArrayList<>();
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            BossLedger.get(server).reset(ID);
            souls.forEach(ArrancarRoster.get(server)::remove);
            sweep(helper, made.toArray(new Entity[0]));
        });
        Harribel body = keptBody(helper, made, ModEntities.HARRIBEL.get(), ID, 4, 4);
        NamedEspada.Row row = Harribel.ROW, under = Ulquiorra.ROW;
        EspadaKeeper keeper = EspadaKeeper.HARRIBEL;
        helper.assertTrue(NamedEspada.rows().contains(row) && body.rank().equals(new ArrancarRank(0, 3))
                        && EspadaKeeper.keeping(body) == keeper && keeper.seat() == 3 && !row.granReyCero()
                        && row.colour() == BossEvent.BossBarColor.YELLOW && under.maxReiryoku() < row.maxReiryoku(),
                "she holds " + body.rank() + ", her bar " + row.colour() + ", kept by " + EspadaKeeper.keeping(body));
        helper.assertTrue(keeper.ground() == row.ground() && row.ground().equals(new EspadaGround(
                HuecoMundoPlan.Palace.HARRIBEL, HuecoMundoPlan.HARRIBEL_POST, HuecoMundoPlan.HARRIBEL_YAW)),
                "her ground is " + row.ground());
        float whole = body.getMaxHealth();
        helper.assertTrue(whole == 540.0F && body.soul().maxReiryoku() == 2_600.0F
                        && row.health() == BleachConfig.HARRIBEL_HEALTH && under.health().getDefault() < whole, "she has "
                + whole + " health and " + body.soul().maxReiryoku() + " reiryoku, or another's key, or no more than he");

        ItemStack blade = body.getMainHandItem();
        helper.assertTrue(body.holePlace() < 0 && body.tattooSpot() == null && body.remnantShape() < 0
                        && body.getBbWidth() == 0.6F && body.getBbHeight() == 1.8F, "a hole at place " + body.holePlace()
                + ", a number or an NPC's remnant is drawn on her, or she is " + body.getBbHeight() + " tall");
        helper.assertTrue(ZanpakutoTests.model(blade) == 8 && Component.translatable("arrancar_blade.bleach.tiburon")
                        .withColor(0x3F9FD8).equals(blade.get(DataComponents.ITEM_NAME)),
                "she holds " + blade.getHoverName().getString() + " in model " + ZanpakutoTests.model(blade));
        String jacket = "textures/models/armor/harribel_uniform_layer_1.png";
        helper.assertTrue(BleachMod.id(jacket).equals(body.uniform().texture(false)), "she wears another's uniform");
        for (String path : List.of(jacket, jacket.replace("_1", "_2"), jacket.replace("_1", "_1_released"),
                jacket.replace("_1", "_2_released"), "textures/entity/harribel.png",
                "textures/entity/harribel_look.png", "textures/item/tiburon.png", "models/item/tiburon.json")) {
            BankaiFormTests.asset(helper, path);
        }
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8)
                + new String(BankaiFormTests.asset(helper, "models/item/arrancar_blade.json"), StandardCharsets.UTF_8);
        for (String key : List.of(body.line("challenge"), body.line("taunt"), body.line("fall"), body.line("mercy"),
                body.line("again"), "bossbar.bleach.harribel",
                "arrancar_blade.bleach.tiburon.command\": \"Ute", "model_data\": 8}, \"model\": \"bleach:item/tiburon")) {
            helper.assertTrue(lang.contains(key + "\""), "the lang or the blade's models have not " + key);
        }

        seatAbove(server, row, souls);
        ServerPlayer most = joined(helper, GameType.SURVIVAL, 1.5, 8.5);
        ServerPlayer felling = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        most.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR, ArrancarRank.espadaMinMaxReiryoku() + 1));
        // A third of her reiryoku is over STRIKER, which would cut a blow of it.
        felling.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 900.0F));
        souls.add(most.getUUID());
        body.release(0);
        helper.assertTrue(row.releases().equals(List.of(0.5F)) && body.isReleased() && strike(body, most, 60.0F)
                        && row.releasedHealth() == BleachConfig.HARRIBEL_RELEASED_HEALTH_SHARE.getDefault().floatValue()
                        && Math.abs(body.floor() - whole * 0.07F) < 1.0E-3
                        && body.uniform().texture(false).getPath().endsWith("_layer_1_released.png"),
                "released, from " + row.releases() + " to " + row.releasedHealth() + ", she is in form " + body.form()
                        + " in " + body.uniform().texture(false) + ", her floor " + body.floor() + ", or no blow lands");
        KidoTests.withConfig(BleachConfig.HARRIBEL_RETURN_DAYS, 5, () -> helper.assertTrue(
                fell(body, felling.damageSources().playerAttack(felling)) && body.isBeaten()
                        && DangaiTests.earned(most, Milestones.HARRIBEL) && DangaiTests.earned(felling, Milestones.HARRIBEL)
                        && BossLedger.get(server).waitLeft(ID, BossLedger.now(server)) == 5L * BossLedger.TICKS_PER_DAY,
                "felled she is not beaten, a soul has not her advancement, or she is not away her key's 5 days"));
        helper.assertTrue(ArrancarRank.of(SoulLogic.get(most)).seat() == 3, "who did her most harm has not her seat");
        helper.succeed();
    }

    /**
     * Test H2. Rooted by Slowness 12 blocks from a husk that struck her, in 200 ticks, past every wait, she begins no Cero
     * and nothing of hers harms it; Ulquiorra, placed so beside her, harms his with a Bala and begins his Cero in that time,
     * and is taken away before it fires. In a batch of its own, as both hunt. Kills: either of her hooks left at its default.
     */
    @GameTest(template = "field", batch = "harribel_sealed", timeoutTicks = 260)
    public static void sheFiresNothingSealed(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 4, 2, 1);
        Ulquiorra his = espadaWithGoals(helper, ModEntities.ULQUIORRA.get(), 11, 2, 1);
        // The one thing she looses sealed is HarribelArtsTests' own.
        her.goalSelector.removeAllGoals(goal -> goal instanceof OlaAzulGoal);
        Husk hers = MenosTests.husk(helper, 4, 13), foe = MenosTests.husk(helper, 11, 13);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, his, hers, foe));
        // More health than all his Balas take meanwhile.
        for (Husk husk : List.of(hers, foe)) {
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000.0);
            husk.setHealth(1_000.0F);
        }
        for (NamedEspada espada : List.of(her, his)) {
            espada.setNoAi(false);
            espada.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1_000, 9));
        }
        boolean[] began = new boolean[2];
        helper.onEachTick(() -> {
            began[0] |= her.chargingBeam() != null;
            began[1] |= his.chargingBeam() != null;
            if (began[1]) {
                TravelTests.discard(his.chargingBeam(), his);
            }
            her.setLastHurtByMob(hers);
            her.setTarget(hers);
            his.setLastHurtByMob(foe);
            his.setTarget(foe);
        });
        helper.startSequence()
                .thenExecuteAfter(200, () -> {
                    helper.assertTrue(began[1] && foe.getHealth() < 1_000.0F, "beside her Ulquiorra began a Cero: "
                            + began[1] + ", and his foe has " + foe.getHealth() + ", so her quiet shows nothing");
                    helper.assertTrue(!began[0] && hers.getHealth() == 1_000.0F && her.getTarget() == hers,
                            "sealed she began a Cero: " + began[0] + ", or harmed her foe, now at " + hers.getHealth());
                })
                .thenSucceed();
    }

    /**
     * Test H3. Struck to just over half her health she is sealed. A blow that would take her past it releases her: her
     * hollow dark, whole at 378, her bar blue and renamed, no larger, her call heard once; and while the hold lasts the next
     * does nothing. The config's share is hers, read as she releases. Kills: a release at another share, to all her health or
     * by a key unread; a bar that stays yellow; a light that outlasts it; a larger body; a hold that lets a blow by.
     */
    @GameTest(template = "field", batch = "harribel")
    public static void tiburonIsAWholeOtherForm(GameTestHelper helper) {
        Harribel her = espada(helper, ModEntities.HARRIBEL.get(), 4, 2, 4);
        Harribel other = espada(helper, ModEntities.HARRIBEL.get(), 12, 2, 12);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, other));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 8.5, 8.5);
        striker.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 900.0F));
        float whole = her.getMaxHealth();
        her.setHealth(whole * 0.7F);
        helper.assertTrue(strike(her, striker, 60.0F) && her.getHealth() < whole * 0.7F && !her.isReleased()
                && Math.abs(her.floor() - whole * 0.5F) < 1.0E-3, "over half her health she is in form " + her.form()
                + " at " + her.getHealth() + ", her floor " + her.floor());
        her.setAct(Harribel.LIT);
        boolean struck = strike(her, striker, FELLING);
        BossEvent bar = her.bossBar().event();
        helper.assertTrue(struck && her.form() == NamedEspada.RELEASED && Math.abs(her.getMaxHealth() - 378.0F) < 1.0E-3
                        && her.getHealth() == her.getMaxHealth() && her.act() == Harribel.EMPTY
                        && ZanpakutoTests.model(her.getMainHandItem()) == 8 && bar.getColor() == BossEvent.BossBarColor.BLUE
                        && bar.getName().equals(Component.translatable("bossbar.bleach.harribel.released"))
                        && her.getBbWidth() == 0.6F && her.getBbHeight() == 1.8F
                        && GrimmjowReleaseTests.called(striker, "arrancar_blade.bleach.tiburon") == 1,
                "struck past half she is in form " + her.form() + " at " + her.getHealth() + " of " + her.getMaxHealth()
                        + ", doing " + her.act() + ", her bar " + bar.getName() + ", or her call was not heard once");
        helper.assertTrue(her.isImmobile() && !strike(her, striker, 60.0F) && her.getHealth() == her.getMaxHealth(),
                "held by her release she may act, or a blow took her to " + her.getHealth());
        KidoTests.withConfig(BleachConfig.HARRIBEL_RELEASED_HEALTH_SHARE, 0.6, () -> other.release(0));
        helper.assertTrue(Math.abs(other.getMaxHealth() - whole * 0.6F) < 1.0E-3 && strike(other, striker, 60.0F),
                "released to 0.6 of her health she has " + other.getMaxHealth() + ", or no blow lands on her unheld");
        helper.succeed();
    }
}
