package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.CrescentGoal;
import io.github.masteryoga1.bleach.entity.GreatSweepGoal;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.entity.Tesla;
import io.github.masteryoga1.bleach.entity.ThrownCrescent;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.Negacion;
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
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what makes Nnoitra himself, his row, sizes, looks and bare ground, on the frame Grimmjow's tests pin. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class NnoitraTests extends NamedEspadaSupport {
    private static final String ID = "nnoitra";

    private NnoitraTests() {
    }

    /**
     * Test N1. His kept body holds the fifth seat with 2,200 reiryoku, at 430 health or what his own key sets, both over
     * Grimmjow's, with no Gran Rey Cero, his bar white, his ground the halls' bare floor. Before a tick of his he stands
     * 2.07 tall and sees from 1.863. His Cero is the frame's, but gold. No mark is drawn on him, he wears his own cut and
     * holds Santa Teresa in the Arrancar blade's model 6, its command his own, and his art's files and his lines are there.
     * His row's one release is at half and leaves him 0.85 of his health; released, his jacket gone, his floor is a tenth;
     * there he falls, crediting both souls who struck him, and is away the days his own key sets, 3 by default, his seat
     * with the Arrancar who did him most harm, as his status says. All in one tick, on the server's ledger and roster, both
     * put back as it ends. Kills: his health, days, bar or ground read from another's; a release at another share, or in his
     * sealed cut; his row or his keeper left out of its list; his ground given lays; his size left out of his attributes,
     * or taken up only by his first tick; his Cero red, or its harm not his numbers'; the blade's model, name or command
     * wrong or its override missing; and a file, a line or his advancement missing.
     */
    @GameTest(template = "field", batch = "nnoitra")
    public static void nnoitraHasHisOwnRowBodyAndGround(GameTestHelper helper) {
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
        Nnoitra body = keptBody(helper, made, ModEntities.NNOITRA.get(), ID, 4, 4);
        NamedEspada.Row row = Nnoitra.ROW, under = Grimmjow.ROW;
        EspadaKeeper keeper = EspadaKeeper.NNOITRA;
        helper.assertTrue(NamedEspada.rows().contains(row) && body.rank().equals(new ArrancarRank(0, 5))
                        && EspadaKeeper.keeping(body) == keeper && keeper.seat() == 5
                        && body.soul().maxReiryoku() == 2_200.0F && !row.granReyCero()
                        && row.colour() == BossEvent.BossBarColor.WHITE,
                "he holds " + body.rank() + " with " + body.soul().maxReiryoku() + ", his bar " + row.colour()
                        + ", kept by " + EspadaKeeper.keeping(body));
        EspadaGround ground = row.ground();
        helper.assertTrue(keeper.ground() == ground && ground.palace() == HuecoMundoPlan.Palace.NNOITRA
                && ground.palace().bare() && ground.post().equals(HuecoMundoPlan.NNOITRA_POST)
                && ground.yaw() == HuecoMundoPlan.NNOITRA_YAW, "his ground is " + ground);
        float whole = body.getMaxHealth();
        HollowPlayerTests.assertClose(helper, whole, 430.0, "his health");
        helper.assertTrue(under.health().getDefault() < row.health().getDefault() && under.maxReiryoku() < row.maxReiryoku(),
                "his health or his reiryoku is not over Grimmjow's");
        KidoTests.withConfig(BleachConfig.NNOITRA_HEALTH, 300.0, () -> {
            made.add(espada(helper, ModEntities.NNOITRA.get(), 9, 2, 9));
            HollowPlayerTests.assertClose(helper, ((Nnoitra) made.getLast()).getMaxHealth(), 300.0, "his health by his key");
        });
        HollowPlayerTests.assertClose(helper, body.getBbHeight(), 2.07, "his height as he is made");
        HollowPlayerTests.assertClose(helper, body.getEyeHeight(), 1.863, "his eyes' height as he is made");
        CeroBeam.Spec cero = body.ceroSpec(), frame = ArrancarNpcLogic.ceroSpec(body.soul(), row.numbers(), true);
        helper.assertTrue(cero.colour() == 0xE8C84A && frame.colour() != cero.colour() && cero.damage() == frame.damage()
                        && cero.chargeTicks() == frame.chargeTicks() && cero.breaksBlocks() == frame.breaksBlocks(),
                "his Cero is " + cero + ", the frame's " + frame);

        ItemStack blade = body.getMainHandItem();
        helper.assertTrue(body.holePlace() < 0 && body.tattooSpot() == null && body.remnantShape() < 0,
                "an NPC's mark is drawn on him");
        helper.assertTrue(ZanpakutoTests.model(blade) == 6 && Component.translatable("arrancar_blade.bleach.santa_teresa")
                        .withColor(body.look().bladeColour()).equals(blade.get(DataComponents.ITEM_NAME)),
                "he holds " + blade.getHoverName().getString() + " in model " + ZanpakutoTests.model(blade));
        String cut = "textures/models/armor/nnoitra_uniform_layer_", jacket = cut + "1.png", hakama = cut + "2.png";
        helper.assertTrue(BleachMod.id(jacket).equals(body.uniform().texture(false))
                        && BleachMod.id(hakama).equals(body.uniform().texture(true)),
                "he wears " + body.uniform().texture(false) + " and " + body.uniform().texture(true));
        for (String path : List.of(jacket, hakama, body.look().releasedUniform().texture(false).getPath(),
                body.look().releasedUniform().texture(true).getPath(), "textures/entity/nnoitra.png",
                "textures/entity/nnoitra_look.png", "textures/item/santa_teresa.png", "models/item/santa_teresa.json")) {
            BankaiFormTests.asset(helper, path);
        }
        String blades = new String(BankaiFormTests.asset(helper, "models/item/arrancar_blade.json"), StandardCharsets.UTF_8);
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8);
        helper.assertTrue(blades.contains("{\"custom_model_data\": 6}, \"model\": \"bleach:item/santa_teresa\""),
                "the Arrancar blade's model 6 is not Santa Teresa: " + blades);
        for (String key : List.of("challenge", "skin", "taunt", "mine", "six", "fall")) {
            helper.assertTrue(lang.contains("\"" + body.line(key) + "\": "), "the lang has no line " + body.line(key));
        }
        helper.assertTrue(lang.contains("\"arrancar_blade.bleach.santa_teresa.command\": \"Inore\"")
                        && lang.contains("\"death.attack.bleach.santa_teresa\": ")
                        && lang.contains("\"death.attack.bleach.santa_teresa.item\": "),
                "Santa Teresa's command is not its own, or a death line of its sweep's is missing");

        seatAbove(server, row, souls);
        ServerPlayer most = joined(helper, GameType.SURVIVAL, 1.5, 8.5);
        most.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR,
                ArrancarRank.espadaMinMaxReiryoku() + 100.0F));
        ServerPlayer felling = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        // A third of his reiryoku is over STRIKER, which would cut the felling blow.
        felling.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 800.0F));
        souls.add(most.getUUID());
        body.release(0);
        helper.assertTrue(row.releases().equals(List.of(0.5F)) && row.releasedHealth() == 0.85F
                        && body.form() == NamedEspada.RELEASED
                        && body.uniform().texture(false).getPath().endsWith("_layer_1_released.png")
                        && Math.abs(body.floor() - whole * 0.085F) < 1.0E-3 && strike(body, most, 60.0F),
                "released, from " + row.releases() + " to " + row.releasedHealth() + ", he is in form " + body.form() + " in "
                        + body.uniform().texture(false) + ", his floor " + body.floor() + ", or no blow lands");
        helper.assertTrue(BleachConfig.NNOITRA_RETURN_DAYS.getDefault() == 3, "his return days' default is not 3");
        KidoTests.withConfig(BleachConfig.NNOITRA_RETURN_DAYS, 5, () -> helper.assertTrue(
                fell(body, felling.damageSources().playerAttack(felling)) && body.isBeaten()
                        && Math.abs(body.getHealth() - body.floor()) < 1.0E-3
                        && DangaiTests.earned(most, Milestones.NNOITRA)
                        && DangaiTests.earned(felling, Milestones.NNOITRA)
                        && BossLedger.get(server).waitLeft(ID, now) == 5L * BossLedger.TICKS_PER_DAY,
                "felled at " + body.getHealth() + " he is beaten " + body.isBeaten() + ", a soul has not his advancement, or"
                        + " he is away " + BossLedger.get(server).waitLeft(ID, now) + " ticks, not his key's 5 days"));
        List<Component> status = GateTests.run(helper.getLevel(), "bleach boss nnoitra status");
        helper.assertTrue(ArrancarRank.of(SoulLogic.get(most)).seat() == 5
                        && status.stream().anyMatch(line -> GateTests.says(line, "commands.bleach.boss.status.seat", -1)),
                "the Arrancar who did him most harm is " + ArrancarRank.of(SoulLogic.get(most)) + ", and the status said "
                        + status);
        helper.succeed();
    }

    /** This goal of his. */
    static WrappedGoal goal(ArrancarNpc his, Class<? extends Goal> kind) {
        return his.goalSelector.getAvailableGoals().stream().filter(goal -> kind.isInstance(goal.getGoal())).findFirst()
                .orElseThrow();
    }

    /**
     * Test N5. A blow that leaves him just over half his health leaves him sealed; one that brings him to it releases him:
     * healed to 365.5, 2.7 tall and 0.9 wide, a light may lift him, his bar has its released name and colour, and his call
     * and his word to Tesla are heard once. His skin then turns nothing and his own blow is whole. Another's blade, out as he
     * releases, is gone, and he winds up no more. Tesla, who followed him, follows nobody and is soon 7 blocks off, the foe
     * of him who strikes him alone. His hold over, he would sweep at a foe but not throw, as he would have sealed. Loaded
     * from his save he is sealed, and 2.07 tall. His arms are six, three to a side, the upper first, the right before the
     * left. Kills: a higher share; his size or his box as it was, or his size a base value, which is saved; his skin, his
     * weak hand or his throw kept; an arm short, or on another side or in another turn; a blade left out; Tesla at his side,
     * or in his fight.
     */
    @GameTest(template = "field", batch = "nnoitra", timeoutTicks = 400)
    public static void halfHisHealthReleasesSantaTeresa(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Nnoitra his = espadaWithGoals(helper, ModEntities.NNOITRA.get(), 3, 2, 4);
        Nnoitra thrower = espadaWithGoals(helper, ModEntities.NNOITRA.get(), 12, 2, 1);
        Nnoitra loaded = ModEntities.NNOITRA.get().create(level);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, thrower));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 3.5, 9.5);
        ServerPlayer other = joined(helper, GameType.SURVIVAL, 8.5, 9.5);
        // He hunts it, but it is not in the level, so no blow of his meets it.
        Player foe = soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, his.position().add(0.0, 0.0, 8.0),
                new ArrayList<>());
        Tesla tesla = his.bring(level, his.position().add(1.5, 0.0, 0.0));
        DamageSource blow = striker.damageSources().playerAttack(striker);
        WrappedGoal haul = goal(his, CrescentGoal.class), out = goal(thrower, CrescentGoal.class);
        his.setTarget(foe);
        his.setHealth(his.getMaxHealth() * 0.51F);
        helper.assertTrue(strike(his, striker, 1.0F) && !his.isReleased() && his.skin(blow, FELLING) < 1.0F && haul.canUse()
                && his.getUUID().equals(tesla.leaderId()), "at " + his.getHealth() + " he is in form " + his.form()
                + ", his skin turns nothing, he would not throw or Tesla follows " + tesla.leaderId());
        out.start();
        IntStream.range(0, 20).forEach(i -> out.tick());
        List<ThrownCrescent> blades = level.getEntitiesOfClass(ThrownCrescent.class, thrower.getBoundingBox());
        helper.assertTrue(thrower.away() && blades.size() == 1, "the other threw " + blades);
        thrower.release(0);
        blades.forEach(ThrownCrescent::tick);
        helper.assertTrue(!thrower.windingUp() && blades.get(0).isRemoved(), "released, his blade is still out");

        helper.assertTrue(strike(his, striker, FELLING) && his.isReleased() && his.getHealth() == his.getMaxHealth()
                        && GrimmjowReleaseTests.called(striker, "arrancar_blade.bleach.santa_teresa") == 1
                        && said(TestPlayers.chat(striker), his.line("mine")) == 1
                        && GateTests.says(his.bossBar().event().getName(), "bossbar.bleach.nnoitra.released", -1)
                        && his.bossBar().event().getColor() == BossEvent.BossBarColor.YELLOW,
                "brought to half he is in form " + his.form() + " at " + his.getHealth() + " of " + his.getMaxHealth()
                        + ", his bar " + his.bossBar().event().getName() + ", or his call or his word was not heard once");
        HollowPlayerTests.assertClose(helper, his.getMaxHealth(), 365.5, "his released health");
        AaronieroTests.stands(helper, his, 0.9, 2.7, 2.43, "released");
        helper.assertTrue(Negacion.mayHold(his) && his.skin(blow, FELLING) == 1.0F && his.getAttributeValue(
                        Attributes.ATTACK_DAMAGE) == his.getAttribute(Attributes.ATTACK_DAMAGE).getValue(),
                "released, no light may lift him, his skin turns a blow or his own is weak");
        List<String> arms = Stream.of(Nnoitra.Arm.values()).map(arm -> arm.pair + (arm.left ? " left" : " right")).toList();
        helper.assertTrue(arms.equals(List.of("0 right", "0 left", "1 right", "1 left", "2 right", "2 left")),
                "his arms are, in order, " + arms);
        CompoundTag saved = new CompoundTag();
        his.addAdditionalSaveData(saved);
        loaded.readAdditionalSaveData(saved);
        loaded.refreshDimensions();
        helper.assertFalse(loaded.isReleased(), "a body loaded from his save is released");
        AaronieroTests.stands(helper, loaded, 0.69, 2.07, 1.863, "loaded");

        tesla.tickCount = 19; // His second is up on his next tick, before a stroll takes him.
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(tesla.distanceTo(his) > 7.0F, "Tesla stays by him"))
                .thenExecute(() -> helper.assertTrue(tesla.leaderId() == null && tesla.getTarget() == null
                                && his.canAttack(foe) && NamedEspadaTests.beat(tesla, other) && tesla.canAttack(other)
                                && !tesla.canAttack(foe), "off him, Tesla follows " + tesla.leaderId() + " and fights "
                                + tesla.getTarget() + ", or not him who struck him alone"))
                .thenIdle(NamedEspada.RELEASE_TICKS + 1).thenExecute(() -> {
                    helper.assertTrue(his.mayArt(foe) && !haul.canUse(), "released, he would throw");
                    foe.setPos(his.position().add(0.0, 0.0, 4.0));
                    helper.assertTrue(goal(his, GreatSweepGoal.class).canUse(), "released, he would not sweep");
                }).thenSucceed();
    }
}
