package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Aaroniero;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.WindUpGoal;
import io.github.masteryoga1.bleach.registry.ModBlocks;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what makes Aaroniero himself: his row, look, one phase and three heads, on the frame Grimmjow's tests pin. */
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
        for (String key : List.of("challenge", "unmask", "bared", "taunt", "fall")) {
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

    /**
     * Test N2. The day falls on a box when, in any column it stands in, the first full opaque cube over it is Las Noches'
     * sky, or there is none and it is day: with nothing over him, and stone, the sky and glass under each other; a torch
     * and a sky block beside him; and the sky over a column at his edge, or one he only touches (half a block wide here, to
     * touch exactly). Kills: isDay asked under a roof or not at all, the sky found through a roof or missed under one, glass
     * taken for a roof, a cube beside him asked, only his middle's column walked or one he touches, a walk short of 7 blocks.
     */
    @GameTest(template = "field")
    public static void theDayFallsThroughHisRoof(GameTestHelper helper) {
        Block sky = ModBlocks.LAS_NOCHES_SKY.get();
        AABB his = AABB.ofSize(helper.absoluteVec(new Vec3(4.5, 2.9, 4.5)), 0.5, 1.8, 0.5);
        falls(helper, his, false, true, "nothing over him");
        roof(helper, 4, 4, Blocks.STONE, Blocks.AIR);
        helper.setBlock(new BlockPos(5, 2, 4), Blocks.TORCH);
        helper.setBlock(new BlockPos(5, 3, 4), sky);
        roof(helper, 5, 4, sky, sky);
        roof(helper, 4, 5, sky, sky);
        falls(helper, his, false, false, "stone over him, a torch and the sky beside him");
        falls(helper, his.move(0.25, 0.0, 0.0), false, false, "the sky over a column he only touches");
        falls(helper, his.move(0.4, 0.0, 0.0), true, true, "the sky over a column at his side");
        falls(helper, his.move(0.0, 0.0, 0.4), true, true, "the sky over a column at his front");
        for (Block high : List.of(sky, Blocks.STONE)) {
            roof(helper, 4, 4, sky, high);
            falls(helper, his, true, true, "the sky under " + high);
            roof(helper, 4, 4, Blocks.STONE, high);
            falls(helper, his, false, false, "stone under " + high);
            roof(helper, 4, 4, Blocks.GLASS, high);
            falls(helper, his, high == sky, high == sky, "glass under " + high);
        }
        helper.succeed();
    }

    /** Lays these two blocks over this column of the field, 4 and 7 blocks over its floor. */
    private static void roof(GameTestHelper helper, int x, int z, Block low, Block high) {
        helper.setBlock(new BlockPos(x, 6, z), low);
        helper.setBlock(new BlockPos(x, 9, z), high);
    }

    private static void falls(GameTestHelper helper, AABB his, boolean night, boolean day, String where) {
        helper.assertTrue(Aaroniero.dayFalls(helper.getLevel(), his, false) == night
                        && Aaroniero.dayFalls(helper.getLevel(), his, true) == day,
                "with " + where + ", the day falls on him not " + night + " by night and " + day + " by day");
    }

    /**
     * Test N3. His head turns as his class says, on a body never added whose AI is stepped by hand, the day a sky block
     * over it: each turn at its time, a dark that the day breaks counted afresh, and the rest only whole, sealed and with
     * no foe. Each line is said once before that rest, to the soul that struck him and one he challenged that has struck
     * nothing, never to a third. The day neither releases nor harms him; 60 ticks into it, and each 20 after, he tries a
     * step the way of his post, but off his ground or with the day on that post none. A blow on the capsule takes what one
     * of 1.5, or his key's, times it takes on the face, sealed and released, but /kill's no more. With no AI, in the world,
     * he keeps the head he is given. Kills: a turn or a step dropped, or at another time or place, or in his plain tick; a
     * line to the strikers alone, to all or each time; the multiplier missing, on the face, asked twice or on /kill.
     */
    @GameTest(template = "field")
    public static void heShowsHisFaceOnlyInTheDark(GameTestHelper helper) {
        Block sky = ModBlocks.LAS_NOCHES_SKY.get();
        Aaroniero still = espada(helper, ModEntities.AARONIERO.get(), 11, 2, 11);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, still));
        still.setHead(Aaroniero.FACE);
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 3.5, 6.5);
        ServerPlayer foe = joined(helper, GameType.SURVIVAL, 5.5, 6.5);
        ServerPlayer third = joined(helper, GameType.SURVIVAL, 7.5, 6.5);
        Stepped his = new Stepped(helper);
        his.shows(Blocks.STONE, 60, Aaroniero.MASK, "in the dark with no foe");
        his.setTarget(foe);
        his.challenge(List.of(foe));
        helper.assertTrue(strike(his, striker, 40.0F), "the first blow never landed");
        float left = his.getHealth();
        his.shows(Blocks.STONE, 49, Aaroniero.MASK, "39 ticks after he first asked with a foe");
        his.shows(Blocks.STONE, 1, Aaroniero.FACE, "40 ticks after he first asked with a foe");
        his.steps = 0;
        roof(helper, 8, 4, Blocks.STONE, Blocks.AIR);
        his.steps(10, 0, "as the day falls on his face");
        his.steps(120, 0, "in a long day off his ground");
        helper.assertTrue(!his.isReleased() && his.getHealth() == left, "the day released him or harmed him");
        his.shows(Blocks.STONE, 40, Aaroniero.CAPSULE, "30 ticks after he first asked in the dark");
        his.home = true;
        his.steps(60, 0, "on his ground, 50 ticks after the day came again");
        his.steps(10, 1, "60 ticks after it");
        his.steps(20, 2, "20 ticks after his first try");
        roof(helper, 8, 4, sky, Blocks.AIR);
        his.steps(40, 2, "with the day on his post too");
        his.shows(Blocks.STONE, 49, Aaroniero.CAPSULE, "39 ticks after the day broke the dark");
        his.shows(Blocks.STONE, 1, Aaroniero.FACE, "40 ticks into the dark again");
        his.setTarget(null);
        his.shows(Blocks.STONE, 50, Aaroniero.FACE, "hurt, with no foe");
        his.setHealth(his.getMaxHealth());
        his.setTarget(foe);
        his.shows(Blocks.STONE, 50, Aaroniero.FACE, "whole, with a foe");
        for (String line : List.of("unmask", "bared")) {
            helper.assertTrue(his.told(striker, line) == 1 && his.told(foe, line) == 1 && his.told(third, line) == 0,
                    "his line " + line + " was not heard once by the soul that struck him and the one he challenged alone");
        }
        costs(helper, his, striker);
        his.setTarget(null);
        his.shows(Blocks.STONE, 10, Aaroniero.MASK, "whole, with no foe");
        his.setTarget(foe);
        his.shows(sky, 100, Aaroniero.MASK, "masked in the day");
        his.release(0);
        his.shows(sky, 10, Aaroniero.CAPSULE, "released with the mask on in the day");
        helper.assertTrue(his.told(foe, "bared") == 2, "the day of his next fight was not told");
        costs(helper, his, striker);
        Stepped masked = new Stepped(helper);
        masked.release(0);
        masked.shows(Blocks.STONE, 10, Aaroniero.FACE, "released with the mask on in the dark");
        masked.shows(Blocks.STONE, 50, Aaroniero.FACE, "released and whole, with no foe");
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(still.head() == Aaroniero.FACE, "with no AI his head turned to " + still.head());
            helper.succeed();
        });
    }

    /** What the capsule adds to this soul's blow on him, in his form now, and not to a command's. It leaves him whole. */
    private static void costs(GameTestHelper helper, Aaroniero his, ServerPlayer striker) {
        DamageSource blow = striker.damageSources().playerAttack(striker), kill = striker.damageSources().genericKill();
        float bare = taken(his, Aaroniero.CAPSULE, blow, 40.0F);
        helper.assertTrue(bare > taken(his, Aaroniero.FACE, blow, 40.0F) && bare == taken(his, Aaroniero.FACE, blow, 60.0F)
                        && taken(his, Aaroniero.CAPSULE, kill, 40.0F) == taken(his, Aaroniero.FACE, kill, 40.0F),
                "in form " + his.form() + " a blow of 40 takes " + bare + " of the capsule, not what 60 takes of the face, or"
                        + " a command's takes more");
        KidoTests.withConfig(BleachConfig.AARONIERO_BARE_MULTIPLIER, 2.0, () -> helper.assertTrue(
                taken(his, Aaroniero.CAPSULE, blow, 40.0F) == taken(his, Aaroniero.FACE, blow, 80.0F),
                "with aaroniero_bare_multiplier at 2, a blow of 40 takes of the capsule not what 80 takes of the face"));
        his.setHealth(his.getMaxHealth());
    }

    /** The health a blow of this much takes from him, whole and showing this head. */
    private static float taken(Aaroniero his, byte head, DamageSource source, float amount) {
        his.setHead(head);
        his.setHealth(his.getMaxHealth());
        strike(his, source, amount);
        return his.getMaxHealth() - his.getHealth();
    }

    /**
     * Him, never added, in the column at 4, 4, his post at 8, 4, on his ground when told, with one release at a half in his
     * row. His Sonído is only counted, as 1 the whole way to his post and as 100 any other.
     */
    private static final class Stepped extends Aaroniero {
        private final GameTestHelper helper;
        private int steps;
        private boolean home;

        Stepped(GameTestHelper helper) {
            super(ModEntities.AARONIERO.get(), helper.getLevel());
            this.helper = helper;
            setPos(helper.absoluteVec(new Vec3(4.5, 2.0, 4.5)));
            setUp(ArrancarRank.NONE, helper.getLevel().getRandom(), ArrancarNpc.NEVER);
        }

        @Override
        protected Row row() {
            // Built on each call: his constructor reads it before any field of this body is set.
            EspadaGround ground = helper == null ? ROW.ground() : new EspadaGround(ROW.ground().palace(),
                    helper.absoluteVec(new Vec3(8.5, 2.0, 4.5)), ROW.ground().yaw());
            return new Row(ROW.seat(), ROW.origin(), ROW.maxReiryoku(), ROW.health(), ROW.colour(), ROW.releasedColour(),
                    ground, ROW.look(), List.of(0.5F), 1.0F, ROW.numbers(), false);
        }

        @Override
        public boolean sonido(Vec3 direction, double distance, double minDistance) {
            Vec3 way = row().ground().post().subtract(position());
            steps += direction.equals(way) && distance == way.horizontalDistance() ? 1 : 100;
            return false;
        }

        @Override
        protected boolean standsOnGround(LivingEntity creature) {
            return home && creature == this;
        }

        /** Asserts the capsule and how many steps he has tried this many ticks after the sky is over him. */
        void steps(int ticks, int tried, String when) {
            shows(ModBlocks.LAS_NOCHES_SKY.get(), ticks, CAPSULE, when);
            helper.assertTrue(steps == tried, when + " he has tried " + steps + " steps, not " + tried);
        }

        /** Asserts the head he shows this many ticks after this roof is laid over him. */
        void shows(Block roof, int ticks, byte head, String when) {
            roof(helper, 4, 4, roof, Blocks.AIR);
            for (int n = 0; n < ticks; n++) {
                tickCount++;
                customServerAiStep();
            }
            helper.assertTrue(head() == head, when + " he shows head " + head() + ", not " + head);
        }

        /** How many times this soul has heard this line of his. */
        long told(ServerPlayer soul, String line) {
            return said(TestPlayers.chat(soul), line(line));
        }
    }

    /** An art of no Espada's, wound up to as Grimmjow's rake is but at any foe, that shows and looses nothing. */
    private static final class Feint extends WindUpGoal {
        Feint(NamedEspada espada) {
            super(espada, BleachConfig.GRIMMJOW_DESGARRON_SECONDS, BleachConfig.GRIMMJOW_DESGARRON_WIND_UP_TICKS);
        }

        @Override
        protected boolean mayBegin(LivingEntity target) {
            return true;
        }

        @Override
        protected void begins() {
        }

        @Override
        protected void loose(Vec3 way) {
        }
    }

    /**
     * Test N4. The 2 seconds between arts are the body's, whatever his row or form. Sealed, he may begin either of two arts
     * at his foe; one begun, and stopped 10 ticks in, the other is refused 39 ticks after that start and allowed at 40.
     * Kills: the gap kept by each art, counted from its end, dropped or changed, and a form test left in {@code mayArt}.
     */
    @GameTest(template = "field", timeoutTicks = 60)
    public static void artsKeepTheirGapOnAnyRow(GameTestHelper helper) {
        Aaroniero body = espada(helper, ModEntities.AARONIERO.get(), 4, 2, 4);
        Husk foe = MenosTests.husk(helper, 4, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        body.setTarget(foe);
        body.setLastHurtByMob(foe);
        Goal first = new Feint(body), second = new Feint(body);
        helper.assertTrue(!body.isReleased() && body.mayArt(foe) && first.canUse() && second.canUse(),
                "sealed and free, he may not begin each of his arts at his foe");
        first.start();
        helper.startSequence().thenExecuteAfter(10, first::stop)
                .thenExecuteAfter(29, () -> helper.assertFalse(second.canUse(), "he may begin an art 39 ticks after another"))
                .thenExecuteAfter(1, () -> helper.assertTrue(second.canUse(), "he may begin none 40 ticks after another"))
                .thenSucceed();
    }
}
