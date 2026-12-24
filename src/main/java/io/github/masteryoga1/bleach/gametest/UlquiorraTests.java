package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.GargantaRift;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.LanzaGoal;
import io.github.masteryoga1.bleach.entity.MendGoal;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.NegacionLight;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.entity.Ulquiorra;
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
import java.util.Set;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what makes Ulquiorra himself on the frame of the rest: his row, look, terrace, releases, mending and end. */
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
     * his art's files and his lines are his own, his second skin with the hole in it. His row's releases are at 0.6, to the
     * share its key sets by default, and at 0.3, his floor in his robe; felled after both he credits the two souls who
     * struck him, his seat with who did him the most harm. All in one tick, on the server's ledger and roster, both put back
     * as it ends. Kills: his health, days, bar or ground read from another's; a release at another share, or in his coat; a
     * row given the Gran Rey Cero, or left out of its list, as his keeper; his Cero red, or its harm not his numbers'; the
     * blade's name, model or command wrong; and a file, a line, his second skin's hole or his advancement missing.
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
        for (String path : List.of(jacket, hakama, jacket.replace(".png", "_released.png"),
                hakama.replace(".png", "_released.png"), jacket.replace(".png", "_segunda.png"),
                hakama.replace(".png", "_segunda.png"), "textures/entity/ulquiorra.png",
                "textures/entity/ulquiorra_look.png", "textures/entity/ulquiorra_segunda.png",
                "textures/entity/ulquiorra_segunda_look.png", "textures/item/murcielago.png",
                "models/item/murcielago.json")) {
            BankaiFormTests.asset(helper, path);
        }
        int[][] skin = GrimmjowLookTests.texels(helper, "textures/entity/ulquiorra_segunda.png", 64, 64);
        helper.assertTrue(skin[22][24] == 0xFF06040A && skin[22][36] == 0xFF06040A,
                "his second skin has no hole at his throat, before or behind, where no layer draws one either");
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8);
        helper.assertTrue(new String(BankaiFormTests.asset(helper, "models/item/arrancar_blade.json"), StandardCharsets.UTF_8)
                .contains("{\"custom_model_data\": 7}, \"model\": \"bleach:item/murcielago\""), "model 7 is not Murciélago");
        for (String key : List.of(body.line("challenge"), body.line("draw"), body.line("taunt"),
                body.line("taunt_released"), body.line("segunda"), body.line("fall"), "bossbar.bleach.ulquiorra",
                "bossbar.bleach.ulquiorra.released", "bossbar.bleach.ulquiorra.segunda",
                "arrancar_blade.bleach.murcielago.command\": \"Tozase")) {
            helper.assertTrue(lang.contains("\"" + key + "\""), "the lang has not " + key);
        }

        seatAbove(server, row, souls);
        ServerPlayer most = joined(helper, GameType.SURVIVAL, 1.5, 8.5), felling = striker(helper, 3.5);
        most.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR,
                ArrancarRank.espadaMinMaxReiryoku() + 100.0F));
        souls.add(most.getUUID());
        body.release(0);
        helper.assertTrue(row.releases().equals(List.of(0.6F, 0.3F)) && body.isReleased() && strike(body, most, 60.0F)
                        && row.releasedHealth() == BleachConfig.ULQUIORRA_RELEASED_HEALTH_SHARE.getDefault().floatValue()
                        && BleachMod.id(jacket.replace(".png", "_released.png")).equals(body.uniform().texture(false))
                        && Math.abs(body.floor() - body.getMaxHealth() * 0.3F) < 1.0E-3,
                "released, from " + row.releases() + " to " + row.releasedHealth() + ", he is in form " + body.form() + " in "
                        + body.uniform().texture(false) + ", his floor " + body.floor() + ", or no blow lands");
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

    // ---- Murciélago ----

    /** Whether he reaches this foe at his side, 1.3, 2.3 and 2.6 blocks from his middle. */
    private static List<Boolean> reaches(Ulquiorra his, Player foe) {
        List<Boolean> reached = new ArrayList<>();
        for (double far : new double[] {1.3, 2.3, 2.6}) {
            foe.setPos(his.position().add(far, 0.0, 0.0));
            reached.add(his.isWithinMeleeAttackRange(foe));
        }
        return reached;
    }

    /**
     * Test U5. A blow that leaves him over 0.6 of his health leaves him sealed. One that would take him from the whole of it
     * past that, his hand up, releases him, once: whole at 288, his bar purple, his call heard once and no word of a sword,
     * his hand down; and a foe a block past a man's reach is in his, where sealed it was not. The config's share is his,
     * read as he releases, and released he has a taunt of his own. Kills: a release at another share or to all his health;
     * the key unread; a lance's reach for the sealed man, or none; his hand up through the hold; the line of his drawing, or
     * his sealed taunt, said by the released one.
     */
    @GameTest(template = "field", batch = "ulquiorra")
    public static void aboveTheDomeHeReleases(GameTestHelper helper) {
        Ulquiorra his = espada(helper, ModEntities.ULQUIORRA.get(), 4, 2, 4);
        Ulquiorra other = espada(helper, ModEntities.ULQUIORRA.get(), 12, 2, 12);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, other));
        // Its back to him, so that his hand turns none of its blows, and past his release's push.
        ServerPlayer striker = striker(helper, 8.5);
        GrimmjowKitTests.face(his, 180.0F);
        Player foe = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 900.0F, his.position(),
                new ArrayList<>());
        float whole = his.getMaxHealth();
        his.setHealth(whole * 0.8F);
        helper.assertTrue(strike(his, striker, 60.0F) && his.getHealth() < whole * 0.8F && !his.isReleased()
                && Math.abs(his.floor() - whole * 0.6F) < 1.0E-3 && reaches(his, foe).equals(List.of(true, false, false)),
                "over 0.6 of his health he is in form " + his.form() + ", and reaches " + reaches(his, foe));
        his.setHealth(whole);
        his.setWinds(Ulquiorra.HAND);
        boolean struck = strike(his, striker, FELLING);
        helper.assertTrue(struck && his.form() == NamedEspada.RELEASED && Math.abs(his.getMaxHealth() - 288.0F) < 1.0E-3
                        && his.getHealth() == his.getMaxHealth() && his.winds() == Ulquiorra.NOTHING
                        && his.bossBar().event().getColor() == BossEvent.BossBarColor.PURPLE
                        && GrimmjowReleaseTests.called(striker, "arrancar_blade.bleach.murcielago") == 1
                        && said(TestPlayers.chat(striker), his.line("draw")) == 0,
                "struck past 0.6 he is in form " + his.form() + " at " + his.getHealth() + " of " + his.getMaxHealth()
                        + ", his hand " + his.winds() + ", or his call was not heard once, or he spoke of his sword");
        helper.assertTrue(reaches(his, foe).equals(List.of(true, true, false)), "released he reaches " + reaches(his, foe));

        long sealed = said(TestPlayers.chat(striker), his.line("taunt"));
        KidoTests.withConfig(BleachConfig.ULQUIORRA_RELEASED_HEALTH_SHARE, 0.5, () -> other.release(0));
        other.setHealth(other.getMaxHealth() * 0.75F + 1.0F);
        helper.assertTrue(strike(other, striker, 60.0F) && Math.abs(other.getMaxHealth() - whole * 0.5F) < 1.0E-3
                        && said(TestPlayers.chat(striker), his.line("taunt_released")) == 1
                        && said(TestPlayers.chat(striker), his.line("taunt")) == sealed,
                "released to half his health he has " + other.getMaxHealth() + ", or did not taunt as the released one");
        helper.succeed();
    }

    // ---- Segunda Etapa ----

    /**
     * Test U7. In Murciélago one blow of 1,000 stops at 0.3 of his health and is no fall. He releases again: whole at 240,
     * no taller, in his third uniform, with no hole drawn on him, as his second skin has it, his bar red under its own
     * name, his words heard once by each soul in the fight and his blade's command by none again. No advancement, seat or
     * days away come of it, and no blow lands in his hold. At a tenth of that he falls, and three souls, one who struck him
     * in each form, are credited, his seat with the one who did him most harm, in the second. Another's second release is
     * to its own key's share; in it he neither dives nor reaches past a man, as he did just before, and has a tenth more
     * pace, his Cero still black. All in one tick, as a kept body does not last out of Hueco Mundo, so his fall is brought
     * by hand while his hold is on. Kills: a win at the second floor, a form skipped, or harm forgotten by the heal; the
     * first release's share, name, colour, uniform, hole or call; a scale; the lance, the dive or the old pace kept; the
     * Cero green again.
     */
    @GameTest(template = "field", batch = "ulquiorra_segunda")
    public static void whenItLooksWonHeReleasesAgain(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        BossLedger ledger = BossLedger.get(server);
        ledger.reset(ID);
        List<UUID> souls = new ArrayList<>();
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            ledger.reset(ID);
            souls.forEach(ArrancarRoster.get(server)::remove);
            sweep(helper, made.toArray(new Entity[0]));
        });
        seatAbove(server, Ulquiorra.ROW, souls);
        Ulquiorra his = keptBody(helper, made, ModEntities.ULQUIORRA.get(), ID, 4, 4);
        ServerPlayer first = striker(helper, 1.5), last = striker(helper, 6.5);
        ServerPlayer most = joined(helper, GameType.SURVIVAL, 8.5, 8.5);
        most.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR,
                ArrancarRank.espadaMinMaxReiryoku() + 100.0F));
        souls.add(most.getUUID());
        helper.assertTrue(strike(his, first, 60.0F), "sealed he takes no blow");
        his.release(0);
        helper.assertTrue(his.form() == NamedEspada.RELEASED && his.holePlace() == 0 && strike(his, most, FELLING)
                        && his.form() == NamedEspada.SECOND && his.holePlace() < 0
                        && Math.abs(his.getMaxHealth() - 240.0F) < 1.0E-3 && his.getHealth() == his.getMaxHealth()
                        && his.getBbHeight() == ModEntities.ULQUIORRA.get().getHeight() && his.getScale() == 1.0F
                        && his.uniform().texture(false).getPath().endsWith("ulquiorra_uniform_layer_1_segunda.png")
                        && shows(his, "bossbar.bleach.ulquiorra.segunda", BossEvent.BossBarColor.RED),
                "a blow of 1,000 in Murciélago leaves him in form " + his.form() + " at " + his.getHealth() + " of "
                        + his.getMaxHealth() + ", his hole at " + his.holePlace() + ", his bar "
                        + his.bossBar().event().getName());
        for (ServerPlayer soul : List.of(first, most)) {
            helper.assertTrue(said(TestPlayers.chat(soul), his.line("segunda")) == 1 && (soul == first ? 1 : 0)
                            == GrimmjowReleaseTests.called(soul, "arrancar_blade.bleach.murcielago")
                            && !DangaiTests.earned(soul, Milestones.ULQUIORRA) && !his.isBeaten()
                            && ledger.mayCome(ID, BossLedger.now(server))
                            && ArrancarRank.of(SoulLogic.get(soul)).seat() != 4,
                    "his second release was not told once, was called, or was a win");
        }
        helper.assertTrue(!strike(his, last, 60.0F) && Math.abs(his.floor() - 24.0F) < 1.0E-3,
                "a blow lands in his hold, or his floor is " + his.floor());
        his.setHealth(his.floor() + 1.0F);
        his.atFloor(last.damageSources().playerAttack(last));
        helper.assertTrue(his.isBeaten() && List.of(first, most, last).stream().allMatch(soul ->
                        DangaiTests.earned(soul, Milestones.ULQUIORRA)) && !ledger.mayCome(ID, BossLedger.now(server))
                        && ArrancarRank.of(SoulLogic.get(most)).seat() == 4,
                "felled at last he is not beaten or away, a soul of one of his forms is forgotten, or his seat is not won");

        Husk near = MenosTests.husk(helper, 12, 12);
        Player foe = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 900.0F, near.position(),
                new ArrayList<>());
        Ulquiorra other = DiveTests.his(helper, 12, 4, foe, near);
        made.addAll(List.of(near, other));
        other.release(0);
        double pace = other.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(DiveTests.dives(other) && reaches(other, foe).equals(List.of(true, true, false)),
                "in Murciélago he does not dive, or reaches " + reaches(other, foe));
        foe.setPos(near.position());
        KidoTests.withConfig(BleachConfig.ULQUIORRA_SEGUNDA_HEALTH_SHARE, 0.25, () -> other.release(0));
        helper.assertTrue(Math.abs(other.getMaxHealth() - 120.0F) < 1.0E-3 && !DiveTests.dives(other)
                        && reaches(other, foe).equals(List.of(true, false, false))
                        && Math.abs(other.getAttributeValue(Attributes.MOVEMENT_SPEED) - pace * 1.1) < 1.0E-6
                        && other.ceroSpec().colour() == CeroBeam.OSCURAS_EDGE,
                "in his Segunda Etapa he has " + other.getMaxHealth() + ", dives, reaches " + reaches(other, foe)
                        + ", has a pace of " + other.getAttributeValue(Attributes.MOVEMENT_SPEED) + " to " + pace
                        + ", or a Cero of another colour");
        helper.succeed();
    }

    /** One whose terrace is this test's own, about this axis: its floor the field's, wherever he stands. */
    private static final class Perched extends Ulquiorra {
        private final Vec3 axis;

        Perched(GameTestHelper helper, Vec3 at, Vec3 axis) {
            super(ModEntities.ULQUIORRA.get(), helper.getLevel());
            this.axis = axis;
            setPos(at);
            setUp(ArrancarRank.NONE, helper.getLevel().getRandom(), ArrancarNpc.NEVER);
        }

        @Override
        protected void leavesTheEdge(ServerLevel server) {
            stepIn(server, axis, axis);
        }
    }

    /**
     * Test U6. A soul his release throws from the floor goes up to 2.9 blocks with its feet over a rail one high. From every
     * cell of his terrace, the rail and the stairs too, the step in stands him on the terrace's own floor, on the same side
     * of the tower and 19 out, or where he is if no further; so from the furthest a soul may then be thrown, the rail is
     * further than that. And each release makes the step, before it throws: 27 out from a terrace of the test's he ends 19
     * out, and a soul 3 from there and 5 from where he was is thrown. With none to come, or on no terrace, he steps nowhere.
     * That he asks for his own terrace only at home is by reading, as no test loads the crown. Kills: no step, or a shorter
     * one, or one into the tower, round it or into the air; a step after the throw; and a step at any call or anywhere.
     */
    @GameTest(template = "field", batch = "ulquiorra")
    public static void hisReleaseThrowsNobodyOver(GameTestHelper helper) {
        // Vanilla's: a push from the floor lifts by 0.4 at most, and plain ground keeps 0.546 of the first step across.
        double gone = 0.0, height = 0.0, over = 0.0, pace = NamedEspada.RELEASE_PUSH, lift = 0.4;
        for (int tick = 0; tick < 20; tick++) {
            gone += pace;
            height += lift;
            over = height >= 1.0 ? gone : over;
            pace *= tick == 0 ? 0.6 * 0.91 : 0.91;
            lift = (lift - 0.08) * 0.98;
        }
        double furthest = 0.0, rail = 30.0;
        for (int x = -30; x < 30; x++) {
            for (int z = -30; z < 30; z++) {
                if (HuecoMundoPlan.radius(x, z) < 10 || HuecoMundoPlan.radius(x, z) >= 30) {
                    continue;
                }
                if (HuecoMundoPlan.ulquiorraCrownAt(x, 144, z) != null) {
                    rail = Math.min(rail, Math.hypot(x < 0 ? -1 - x : x, z < 0 ? -1 - z : z));
                }
                int y = 146;
                while (!LaboratoryTests.stands(new BlockPos(x, y, z))) {
                    y--;
                }
                Vec3 at = new Vec3(x + 0.5, y, z + 0.5), post = HuecoMundoPlan.ULQUIORRA_POST;
                Vec3 in = Ulquiorra.steppedIn(at, post, Vec3.ZERO);
                double share = Math.min(1.0, 19.0 / at.horizontalDistance());
                helper.assertTrue(share == 1.0 ? in.equals(at)
                                : in.distanceTo(new Vec3(at.x * share, 144.0, at.z * share)) < 1.0E-6
                                && BlockPos.betweenClosedStream(BlockPos.containing(in.add(-0.3, 0.0, -0.3)),
                                BlockPos.containing(in.add(0.3, 0.0, 0.3))).allMatch(LaboratoryTests::stands),
                        "from " + at + " he steps in to " + in);
                furthest = Math.max(furthest, in.horizontalDistance());
            }
        }
        // Half a body, corner first.
        helper.assertTrue(over > 2.5 && furthest + NamedEspada.RELEASE_REACH + over + 0.43 < rail, "a soul is thrown " + over
                + " over the rail's height, from " + furthest + " and his push's reach, and the rail is at " + rail);

        ServerPlayer near = striker(helper, 7.5);
        Vec3 edge = helper.absoluteVec(new Vec3(12.5, 2.0, 8.5)), axis = edge.subtract(27.0, 0.0, 0.0);
        Perched his = new Perched(helper, edge, axis);
        his.release(0);
        helper.assertTrue(his.isReleased() && his.position().distanceTo(axis.add(19.0, 0.0, 0.0)) < 1.0E-6
                && near.getDeltaMovement().x > 0.7, "his release left him " + his.position().subtract(axis)
                + " from his axis, and threw the soul by him " + near.getDeltaMovement());
        his.setPos(edge);
        his.release(0);
        helper.assertTrue(his.form() == NamedEspada.SECOND && his.position().distanceTo(axis.add(19.0, 0.0, 0.0)) < 1.0E-6,
                "his second release left him " + his.position().subtract(axis) + " from his axis");
        his.setPos(edge);
        his.release(0);
        Ulquiorra away = espada(helper, ModEntities.ULQUIORRA.get(), 3, 2, 3);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, away));
        Vec3 stood = away.position();
        away.release(0);
        helper.assertTrue(his.position().equals(edge) && away.isReleased() && away.position().equals(stood),
                "with no release to come he stepped to " + his.position() + ", or away from home to " + away.position());
        helper.succeed();
    }

    // ---- He mends ----

    private static Goal mend(Ulquiorra his) {
        return YammyFistTests.goal(his, MendGoal.class);
    }

    /** What the 50th tick of his mending gives him, begun now, this done before it; none before gives him any. */
    private static float mends(GameTestHelper helper, Ulquiorra his, Runnable before) {
        Goal mend = mend(his);
        helper.assertTrue(mend.canUse(), "in form " + his.form() + " he may not mend at " + his.getHealth());
        float had = his.getHealth();
        mend.start();
        for (int tick = 1; tick < 50; tick++) {
            mend.tick();
            helper.assertTrue(his.winds() == Ulquiorra.MEND && his.windingUp() && his.getHealth() == had,
                    "after " + tick + " ticks he shows " + his.winds() + ", at " + his.getHealth());
        }
        before.run();
        had = his.getHealth();
        mend.tick();
        return his.windingUp() ? -1.0F : his.getHealth() - had;
    }

    /**
     * Test E1. Sealed, at 1 health, he may not mend; in Murciélago not a point over half, but at half. He steps 5 back from
     * a foe 3 off, and has 40 more on the 50th tick. Another goes on through a blow that takes nothing; at one that takes
     * something he stops, and has no more. 41 ticks on, either may begin an art, and neither this one again. In the first's
     * Segunda Etapa he may, and brought meanwhile to 10 short of the whole he gets 9; and his fall then credits a soul who
     * struck him before both. Kills: a second mending in a form, or one in all; one a blow only delays; one any blow ends;
     * a heal early, or to the whole; one sealed; no step; the harm done him forgotten.
     */
    @GameTest(template = "field", batch = "ulquiorra_end", timeoutTicks = 80)
    public static void heMendsOnceInEachForm(GameTestHelper helper) {
        SekkisekiTests.Restore.on(helper); // It takes his bodies away.
        Husk near = MenosTests.husk(helper, 14, 14);
        Player foe = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 900.0F,
                helper.absoluteVec(new Vec3(3.5, 2.0, 8.5)), new ArrayList<>());
        ServerPlayer first = striker(helper, 1.5);
        Ulquiorra his = DiveTests.his(helper, 6, 8, foe, near), struck = DiveTests.his(helper, 12, 3, foe, near);
        helper.assertTrue(strike(his, first, 60.0F) && his.getHealth() < his.getMaxHealth(), "the first blow took nothing");
        his.setHealth(1.0F);
        helper.assertTrue(his.mayArt(foe) && !mend(his).canUse(), "sealed he may mend, or begin no art");
        his.release(0);
        struck.release(0);
        float half = his.getMaxHealth() / 2.0F;
        his.setHealth(half + 1.0F);
        helper.assertFalse(mend(his).canUse(), "he may mend a point over half");
        his.setHealth(half);
        float mended = mends(helper, his, () -> { });
        helper.assertTrue(mended == 40.0F && Math.abs(his.position().distanceTo(foe.position()) - 8.0) < 0.1,
                "he mended " + mended + ", " + his.position().distanceTo(foe.position()) + " from his foe");
        struck.setHealth(half);
        Goal mending = mend(struck);
        helper.assertTrue(mending.canUse(), "the other may not mend");
        mending.start();
        strike(struck, foe, 0.0F);
        helper.assertTrue(struck.winds() == Ulquiorra.MEND, "a blow that took nothing ended it");
        strike(struck, foe, 30.0F);
        float left = struck.getHealth();
        for (int tick = 0; tick < 50; tick++) {
            mending.tick();
        }
        helper.assertTrue(left < half && struck.getHealth() == left && struck.winds() == Ulquiorra.NOTHING
                && !mending.canContinueToUse(), "struck to " + left + " he mends on, to " + struck.getHealth());
        his.setNoAi(true);
        struck.setNoAi(true);
        helper.runAfterDelay(41, () -> {
            for (Ulquiorra spent : List.of(his, struck)) {
                spent.setHealth(half);
                helper.assertTrue(spent.mayArt(foe) && !mend(spent).canUse(), "he may mend twice in it, or begin no art");
            }
            his.release(0);
            his.setHealth(his.getMaxHealth() / 2.0F);
            float last = mends(helper, his, () -> his.setHealth(his.getMaxHealth() - 10.0F));
            helper.assertTrue(last == 9.0F, "10 short of the whole he mended " + last);
            helper.assertTrue(fell(his, foe.damageSources().playerAttack(foe)) && DangaiTests.earned(first,
                    Milestones.ULQUIORRA), "his mendings forgot who struck him");
            helper.succeed();
        });
    }

    // ---- He goes ----

    /** Whether a light of a Negación or a Garganta's tear is about this test. */
    private static boolean lit(GameTestHelper helper) {
        return !helper.getLevel().getEntitiesOfClass(Entity.class, helper.getBounds().inflate(2.0, 24.0, 2.0),
                body -> body instanceof NegacionLight || body instanceof GargantaRift).isEmpty();
    }

    /**
     * Test E2. His kept body, felled 3 over the floor as he gathers his spear, shows his end and no wind-up, turned to the
     * soul who did him the most harm, not to who felled him, whatever his spear's goal does. Through 49 ticks he shows it,
     * takes no blow, comes straight down and has no light nor tear about him; on the 50th he is gone, discarded. His last
     * word, his souls' experience, his days away and his seat all come as he falls, and once. A Grimmjow felled there after
     * is in a light on his next tick. All in one of the world's ticks, as a kept body does not last out of Hueco Mundo.
     * Kills: the lift kept, or taken from the rest; his end put away by a goal or the frame; a hand held out to the last
     * striker; one a blow throws, or who hangs; a fall told twice, or marked only as he goes.
     */
    @GameTest(template = "field", batch = "ulquiorra_end")
    public static void heGoesToDust(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        BossLedger ledger = BossLedger.get(server);
        ledger.reset(ID);
        List<UUID> souls = new ArrayList<>();
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            ledger.reset(ID);
            souls.forEach(ArrancarRoster.get(server)::remove);
            sweep(helper, made.toArray(new Entity[0]));
        });
        seatAbove(server, Ulquiorra.ROW, souls);
        Ulquiorra his = keptBody(helper, made, ModEntities.ULQUIORRA.get(), ID, 3, 3);
        ServerPlayer most = striker(helper, 3.5), last = striker(helper, 14.5);
        most.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR,
                ArrancarRank.espadaMinMaxReiryoku() + 100.0F));
        souls.add(most.getUUID());
        his.release(0);
        his.release(0);
        helper.assertTrue(strike(his, most, 60.0F) && his.getHealth() < his.getMaxHealth(), "the first blow took nothing");
        Vec3 stood = his.position();
        his.setPos(stood.add(0.0, 3.0, 0.0));
        his.setTarget(last);
        his.setNoAi(false);
        his.tickCount = 1; // At a new body's 0, a kept one goes at once out of Hueco Mundo.
        Goal lanza = YammyFistTests.goal(his, LanzaGoal.class);
        lanza.start();
        lanza.tick();
        helper.assertTrue(his.winds() == Ulquiorra.LANCE && fell(his, last.damageSources().playerAttack(last)),
                "he gathers no spear, or is not felled");
        lanza.tick();
        Vec3 gaze = most.getEyePosition().subtract(his.getEyePosition()).normalize();
        int paid = most.totalExperience;
        helper.assertTrue(his.isBeaten() && his.winds() == Ulquiorra.END && !his.windingUp()
                        && his.getViewVector(1.0F).dot(gaze) > 0.99 && paid > 0 && !ledger.mayCome(ID, BossLedger.now(server))
                        && ArrancarRank.of(SoulLogic.get(most)).seat() == 4,
                "felled he shows " + his.winds() + " and looks " + his.getViewVector(1.0F) + ", where " + gaze
                        + " is, or is not marked away, his seat won and his soul paid " + paid);
        float left = his.getHealth();
        for (int tick = 1; tick < 50; tick++) {
            his.tick();
            helper.assertTrue(!his.isRemoved() && his.winds() == Ulquiorra.END && !strike(his, most, 60.0F)
                    && his.getHealth() == left && !lit(helper), "on tick " + tick + " he is gone or lifted, or shows "
                    + his.winds() + ", at " + his.getHealth());
        }
        helper.assertTrue(his.position().distanceTo(stood) < 0.01, "felled over " + stood + " he is at " + his.position());
        his.tick();
        helper.assertTrue(his.getRemovalReason() == Entity.RemovalReason.DISCARDED && !lit(helper)
                        && most.totalExperience == paid && said(TestPlayers.chat(most), his.line("fall")) == 1
                        && ledger.beatenBy(ID).equals(Set.of(most.getUUID(), last.getUUID())),
                "on the 50th tick he is there, or lifted, or his fall is told or paid again");
        Grimmjow other = GrimmjowFallTests.grimmjow(helper, 8, 2, 8);
        made.add(other);
        helper.assertTrue(fell(other, last.damageSources().playerAttack(last)), "Grimmjow is not felled");
        other.tick();
        helper.assertTrue(Negacion.held(other) && lit(helper), "a Grimmjow felled after him is not lifted");
        helper.succeed();
    }
}
