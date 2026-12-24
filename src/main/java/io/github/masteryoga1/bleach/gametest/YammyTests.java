package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Aaroniero;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Yammy;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.LasNochesResidents;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.util.GoalUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what makes Yammy himself, his row, size, look and bare floor, on the frame of the rest. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class YammyTests extends NamedEspadaSupport {
    private static final String ID = "yammy";

    private YammyTests() {
    }

    /**
     * Test Y1. His kept body holds the tenth seat, under Aaroniero in reiryoku and health, on his bare floor; 0.77 by 2.3
     * blocks before his first tick; his Cero the frame's own, red, from his mouth; his look, blade and lines his own. Over
     * half his health he is sealed; released, at a tenth, he falls, crediting both souls who struck him, his seat with the
     * Arrancar who did him most harm. All in one tick, on the server's ledger and roster, both put back as it ends. Kills:
     * his health, days, bar or ground read from another's; the Gran Rey Cero in his row, or no release; his size left out,
     * drawn alone or taken up only by a tick; his Cero from his eyes; and a file, a line or his advancement missing.
     */
    @GameTest(template = "field", batch = "yammy")
    public static void yammyHasHisOwnRowBodyAndGround(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        BossLedger.get(server).reset(ID);
        List<UUID> souls = new ArrayList<>();
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            BossLedger.get(server).reset(ID);
            souls.forEach(ArrancarRoster.get(server)::remove);
            sweep(helper, made.toArray(new Entity[0]));
        });
        Yammy body = keptBody(helper, made, ModEntities.YAMMY.get(), ID, 4, 4);
        NamedEspada.Row row = Yammy.ROW, over = Aaroniero.ROW;
        EspadaKeeper keeper = EspadaKeeper.YAMMY;
        helper.assertTrue(body.rank().equals(new ArrancarRank(0, 10)) && EspadaKeeper.keeping(body) == keeper
                        && NamedEspada.rows().contains(row) && keeper.seat() == 10 && !row.granReyCero()
                        && row.colour() == BossEvent.BossBarColor.YELLOW,
                "he holds " + body.rank() + ", his bar " + row.colour() + ", kept by " + EspadaKeeper.keeping(body));
        helper.assertTrue(keeper.ground() == row.ground() && row.ground().palace() == HuecoMundoPlan.Palace.YAMMY
                && row.ground().palace().bare(), "his ground is " + row.ground());
        float whole = body.getMaxHealth();
        HollowPlayerTests.assertClose(helper, whole, 360.0, "his health");
        helper.assertTrue(body.soul().maxReiryoku() == 1_500.0F && row.health() == BleachConfig.YAMMY_HEALTH
                        && row.maxReiryoku() < over.maxReiryoku() && row.health().getDefault() < over.health().getDefault(),
                "his reiryoku is " + body.soul().maxReiryoku() + ", or his health another's, or he is over Aaroniero");
        HollowPlayerTests.assertClose(helper, body.getBoundingBox().getXsize(), 0.767, "his box's width as he is made");
        HollowPlayerTests.assertClose(helper, body.getBoundingBox().getYsize(), 2.3, "his box's height as he is made");
        HollowPlayerTests.assertClose(helper, body.ceroMuzzle(1.0F).y - body.getY(), 1.943, "his mouth's height");
        CeroBeam.Spec cero = body.ceroSpec(), frame = ArrancarNpcLogic.ceroSpec(body.soul(), row.numbers(), true);
        helper.assertTrue(cero.equals(frame) && cero.colour() == CeroBeam.MENOS_RED, "his Cero is " + cero);
        ItemStack blade = body.getMainHandItem();
        helper.assertTrue(body.holePlace() == 1 && body.tattooSpot() == ArrancarRank.Spot.SHOULDER_LEFT
                        && body.tattooNumber() == 10 && body.remnantShape() < 0, "his hole is at place " + body.holePlace()
                + ", " + body.tattooNumber() + " on " + body.tattooSpot() + ", or an NPC's remnant is drawn on him");
        helper.assertTrue(ZanpakutoTests.model(blade) == 0 && Component.translatable("arrancar_blade.bleach.ira")
                        .withColor(body.look().bladeColour()).equals(blade.get(DataComponents.ITEM_NAME)),
                "he has " + blade.getHoverName().getString() + " in model " + ZanpakutoTests.model(blade));
        String jacket = "textures/models/armor/yammy_uniform_layer_1.png", hakama = jacket.replace("_1", "_2");
        helper.assertTrue(BleachMod.id(jacket).equals(body.uniform().texture(false)), "he wears another's uniform");
        for (String path : List.of(jacket, hakama, jacket.replace("_1", "_1_released"), hakama.replace("_2", "_2_released"),
                "textures/entity/yammy.png", "textures/entity/yammy_look.png", "textures/entity/yammy_last.png",
                "textures/entity/yammy_last_look.png")) {
            BankaiFormTests.asset(helper, path);
        }
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8);
        for (String key : List.of(body.line("challenge"), body.line("taunt"), body.line("fall"), "bossbar.bleach.yammy",
                "death.attack.bleach.yammy_fist", "death.attack.bleach.yammy_fist.item", body.line("angry"),
                "death.attack.bleach.yammy_stamp", "death.attack.bleach.yammy_stamp.item", body.line("awake"),
                body.line("taunt_released"), "bossbar.bleach.yammy.released", "speech.bleach.yammy.last",
                "arrancar_blade.bleach.ira.command\": \"Buchikirero")) {
            helper.assertTrue(lang.contains("\"" + key + "\""), "the lang has not " + key);
        }
        seatAbove(server, row, souls);
        float enough = ArrancarRank.espadaMinMaxReiryoku() + 100.0F;
        ServerPlayer most = joined(helper, GameType.SURVIVAL, 1.5, 8.5);
        ServerPlayer felling = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        most.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR, enough));
        souls.add(most.getUUID());
        body.setHealth(whole * 0.5F + 61.0F);
        helper.assertTrue(strike(body, most, 60.0F) && body.getHealth() < whole * 0.5F + 59.0F && !body.isReleased()
                && Math.abs(body.floor() - whole * 0.5F) < 1.0E-3, "over half his health he is in form " + body.form()
                + " at " + body.getHealth() + ", his floor " + body.floor());
        KidoTests.withConfig(BleachConfig.YAMMY_RETURN_DAYS, 5, () -> helper.assertTrue(
                fell(body, felling.damageSources().playerAttack(felling)) && body.isBeaten()
                        && Math.abs(body.getHealth() - whole * 0.045F) < 1.0E-3
                        && DangaiTests.earned(most, Milestones.YAMMY) && DangaiTests.earned(felling, Milestones.YAMMY)
                        && BossLedger.get(server).waitLeft(ID, BossLedger.now(server)) == 5L * BossLedger.TICKS_PER_DAY,
                "felled he is not beaten, a soul has not his advancement, or he is not away his key's 5 days"));
        helper.assertTrue(ArrancarRank.of(SoulLogic.get(most)).seat() == 10, "who did him most harm has not his seat");
        helper.succeed();
    }

    /**
     * Test Y2. Asked as vanilla's stroll asks of the cell it would walk to, a resident may end one on every cell about his
     * floor and on none of it. None is set down on it, no Sonído lands there, and a soul it answers beside his floor it
     * leaves be on it. No chunk is loaded. Kills: his ground out of the bound, or a cell short or long.
     */
    @GameTest(template = "empty")
    public static void noResidentComesOntoHisFloor(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper);
        BoundingBox floor = HuecoMundoPlan.YAMMY_ROOMS;
        int y = floor.minY(), near = LasNochesResidents.SPOT_RADIUS;
        Vec3 beside = new Vec3(27.5, y, floor.maxZ() + 1.5), on = beside.add(0.0, 0.0, -1.0);
        ArrancarNpc resident = ModEntities.ARRANCAR.get().create(hueco);
        helper.assertTrue(resident != null, "no Arrancar could be made");
        resident.moveTo(beside.x, beside.y, beside.z, 0.0F, 0.0F);
        resident.setUp(ArrancarRank.NONE, hueco.getRandom(), ArrancarNpc.NEVER);
        resident.makeResident();
        boolean bound = GoalUtils.mobRestricted(resident, 10);
        for (BlockPos cell : BlockPos.betweenClosed(floor.minX() - 1, y, floor.minZ() - 1,
                floor.maxX() + 1, y, floor.maxZ() + 1)) {
            helper.assertTrue(GoalUtils.isRestricted(bound, resident, cell) == floor.isInside(cell)
                            && !(floor.isInside(cell) && HuecoMundoPlan.residentSpot(cell.getX(), y, cell.getZ(), near)),
                    "a resident's stroll may end on his floor, or not beside it, or one is set down on it, at " + cell);
        }
        helper.assertTrue(HuecoMundoPlan.residentSpot(27, y, floor.maxZ() + 1, near) && resident.mayLand(hueco, beside),
                "no resident is set down, or steps, beside his floor");
        helper.assertFalse(resident.mayLand(hueco, on), "a resident's Sonído may land on his floor");
        Player foe = soul(hueco, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, beside, new ArrayList<>());
        resident.setLastHurtByMob(foe);
        helper.assertTrue(resident.canAttack(foe), "a resident does not answer a soul beside his floor");
        foe.moveTo(on.x, on.y, on.z, 0.0F, 0.0F);
        helper.assertFalse(resident.canAttack(foe), "a resident fights on his floor");
        helper.succeed();
    }

    /** One standing here and added to no level, what he says kept in these by its keys' ends, in his order. */
    private static Yammy speaking(ServerLevel level, Vec3 at, List<String> said) {
        Yammy his = new Yammy(ModEntities.YAMMY.get(), level) {
            @Override
            protected void say(List<? extends Player> souls, String line) {
                super.say(souls, line);
                said.add(line);
            }
        };
        his.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        his.setUp(ArrancarRank.NONE, level.getRandom(), ArrancarNpc.NEVER);
        return his;
    }

    /** What he does once so many seconds of his have gone by, with these souls in his world. */
    private static byte after(Yammy his, int seconds, List<Player> souls) {
        for (int i = 0; i < seconds; i++) {
            his.tickCount += 20;
            his.everySecond(souls);
        }
        return his.act();
    }

    /**
     * Test Y15. Whole at his post, with only souls about whom he may not fight, he is up for 9 seconds and on his back asleep
     * in the 10th; off his floor, out of Hueco Mundo, hurt or released, never. A light blow has him up with a grumble, one of
     * over a quarter with that before his taunt, taking what it takes of him awake; and a soul's step onto his floor with it
     * before his challenge. Kills: a nap at any foe, or one that nothing ends; a first blow doubled; a line lost.
     */
    @GameTest(template = "empty")
    public static void heSleepsUntilSomebodyComes(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper);
        Vec3 post = Yammy.ROW.ground().post(), beside = new Vec3(27.5, post.y, HuecoMundoPlan.YAMMY_ROOMS.maxZ() + 1.5);
        List<Component> told = new ArrayList<>();
        Player foe = soul(hueco, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, post, told);
        List<Player> others = List.of(soul(hueco, GameType.SURVIVAL, SoulState.HUMAN, 10.0F, post, told),
                soul(hueco, GameType.CREATIVE, SoulState.SHINIGAMI, STRIKER, post, told),
                soul(hueco, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, beside, told));
        DamageSource blade = foe.damageSources().playerAttack(foe);
        List<String> said = new ArrayList<>();
        Yammy his = speaking(hueco, post, said);
        helper.assertTrue(after(his, 9, others) == Yammy.NOTHING && after(his, 1, others) == Yammy.ASLEEP
                && his.isImmobile() && his.getBbHeight() < 1.0F && his.position().equals(post) && after(his, 30, others)
                == Yammy.ASLEEP && said.isEmpty(), "he does " + his.act() + " in " + his.getBoundingBox() + ", says " + said);
        helper.assertTrue(after(speaking(hueco, beside, said), 12, List.of()) == Yammy.NOTHING && after(speaking(
                helper.getLevel(), post, said), 12, List.of()) == Yammy.NOTHING, "he sleeps off his floor, or away");
        helper.assertTrue(YammyDownTests.taken(his, blade, 40.0F) > 0.0F && his.act() == Yammy.NOTHING
                && said.equals(List.of("awake")) && after(his, 12, others) == Yammy.NOTHING, "struck he does " + his.act()
                + ", saying " + said + ", or hurt he sleeps");
        float heavy = 40.0F;
        while (YammyDownTests.taken(his, blade, heavy) < 0.27F * his.getMaxHealth()) {
            heavy += 20.0F;
        }
        float left = his.getHealth();
        his.setHealth(his.getMaxHealth());
        byte slept = after(his, 10, others);
        said.clear();
        YammyDownTests.taken(his, blade, heavy);
        helper.assertTrue(slept == Yammy.ASLEEP && his.getHealth() == left && his.act() == Yammy.NOTHING && !his.isReleased()
                && said.equals(List.of("awake", "taunt")), heavy + " leaves him " + his.getHealth() + ", awake " + left
                + ", and he says " + said);
        his.setHealth(his.getMaxHealth());
        slept = after(his, 10, others);
        said.clear();
        helper.assertTrue(slept == Yammy.ASLEEP && after(his, 2, List.of(others.get(0), foe)) == Yammy.NOTHING
                && said.equals(List.of("awake", "challenge")), "with a soul on his floor he says " + said);
        his.release(0);
        helper.assertTrue(after(his, 12, others) == Yammy.NOTHING && his.great(), "released he sleeps");
        helper.succeed();
    }
}
