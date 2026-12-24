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
import io.github.masteryoga1.bleach.soul.Negacion;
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
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what makes Aaroniero himself: his row, look, heads, arts and release, on the frame Grimmjow's pin. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class AaronieroTests extends NamedEspadaSupport {
    private static final String ID = "aaroniero";

    private AaronieroTests() {
    }

    /**
     * Test N1. His kept body holds the ninth seat, risen from a Gillian with 1,600 reiryoku, at 370 health or what his own
     * key sets, with no Gran Rey Cero. No hole, 9 or remnant is drawn on him, he wears his own cut and holds Glotonería,
     * his own, in the Arrancar blade's model 2, and his art's files, his lines and Nejibana are there. Released, once, at a
     * half, he falls at a tenth, crediting both souls who struck him, and is away the days his own key sets, 3 by default,
     * his seat with the Arrancar who did him most harm, as his status says. All in one tick, on the server's ledger and
     * roster, both put back as it ends. Kills: a row of no release, or of two; his health, days or ground read from
     * Grimmjow's; his row or his keeper left out of its list; a look his id picks, or his sealed uniform released; the
     * blade's model or name wrong or its override missing; a file, a line or his advancement missing; and his last word
     * unheard by one of the two, or no glass bursting at his eyes as he falls with the face on.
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
        for (String path : List.of(jacket, hakama, body.look().releasedUniform().texture(false).getPath(),
                body.look().releasedUniform().texture(true).getPath(), "textures/entity/aaroniero.png",
                "textures/entity/aaroniero_look.png", "textures/item/glotoneria.png", "models/item/glotoneria.json",
                "textures/item/nejibana.png", "models/item/nejibana.json")) {
            BankaiFormTests.asset(helper, path);
        }
        String blades = new String(BankaiFormTests.asset(helper, "models/item/arrancar_blade.json"), StandardCharsets.UTF_8);
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8);
        helper.assertTrue(blades.contains("{\"custom_model_data\": 2}, \"model\": \"bleach:item/glotoneria\"")
                        && lang.contains("\"arrancar_blade.bleach.glotoneria.command\": \"Kuitsukuse\""),
                "the Arrancar blade's model 2 is not Glotonería, or its call is another: " + blades);
        helper.assertTrue(blades.contains("{\"custom_model_data\": 3}, \"model\": \"bleach:item/nejibana\"")
                        && lang.contains("\"arrancar_blade.bleach.nejibana\": \"Nejibana\"")
                        && lang.contains("\"arrancar_blade.bleach.nejibana.command\": \"Suiten sakamake\"")
                        && lang.contains("\"death.attack.bleach.nejibana\": ")
                        && lang.contains("\"death.attack.bleach.nejibana.item\": ")
                        && lang.contains("\"death.attack.bleach.glotoneria\": ")
                        && lang.contains("\"death.attack.bleach.glotoneria.item\": "),
                "the Arrancar blade's model 3 is not Nejibana, or its name, its call or a death line is missing");
        for (String key : List.of("challenge", "unmask", "bared", "taunt", "fall")) {
            helper.assertTrue(lang.contains("\"" + body.line(key) + "\": "), "the lang has no line " + body.line(key));
        }

        seatAbove(server, Aaroniero.ROW, souls);
        ServerPlayer most = joined(helper, GameType.SURVIVAL, 1.5, 8.5);
        most.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR,
                ArrancarRank.espadaMinMaxReiryoku() + 100.0F));
        ServerPlayer felling = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        souls.add(most.getUUID());
        body.release(0);
        helper.assertTrue(Aaroniero.ROW.releases().equals(List.of(0.5F)) && body.form() == NamedEspada.RELEASED
                        && body.uniform().texture(false).getPath().endsWith("_layer_1_released.png")
                        && Math.abs(body.floor() - whole * 0.1F) < 1.0E-3 && strike(body, most, 60.0F),
                "released, from " + Aaroniero.ROW.releases() + ", he is in form " + body.form() + " in "
                        + body.uniform().texture(false) + ", his floor " + body.floor() + ", or no blow lands");
        helper.assertTrue(BleachConfig.AARONIERO_RETURN_DAYS.getDefault() == 3, "his return days' default is not 3");
        body.setHead(Aaroniero.FACE);
        TestPlayers.watchEffects(most);
        KidoTests.withConfig(BleachConfig.AARONIERO_RETURN_DAYS, 5, () -> helper.assertTrue(
                fell(body, felling.damageSources().playerAttack(felling)) && body.isBeaten()
                        && Math.abs(body.getHealth() - body.floor()) < 1.0E-3
                        && DangaiTests.earned(most, Milestones.AARONIERO)
                        && DangaiTests.earned(felling, Milestones.AARONIERO)
                        && BossLedger.get(server).waitLeft(ID, now) == 5L * BossLedger.TICKS_PER_DAY,
                "felled at " + body.getHealth() + " he is beaten " + body.isBeaten() + ", a soul has not his advancement, or"
                        + " he is away " + BossLedger.get(server).waitLeft(ID, now) + " ticks, not his key's 5 days"));
        List<Vec3> glass = GranReyCeroTests.heard(TestPlayers.takeEffects(most), SoundEvents.GLASS_BREAK,
                body.getSoundSource());
        helper.assertTrue(said(TestPlayers.chat(most), body.line("fall")) == 1
                        && said(TestPlayers.chat(felling), body.line("fall")) == 1 && GranReyCeroTests.near(glass,
                        GranReyCeroTests.asSent(body.getEyePosition()), GranReyCeroTests.HEARD_NEAR) == 1,
                "his last word was not heard once by each soul that struck him, or no glass burst at his eyes");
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
     * of 1.5, or his key's, times it takes on the face, sealed and released, but /kill's no more. Released with the mask on
     * he turns at once, before his AI steps. With no AI, in the world, he keeps the head he is given. Kills: a turn or a
     * step dropped, or at another time or place, or in his plain tick; a line to the strikers alone, to all or each time;
     * the multiplier missing, on the face, asked twice or on /kill.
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
        his.shows(sky, 0, Aaroniero.CAPSULE, "released with the mask on in the day");
        helper.assertTrue(his.told(foe, "bared") == 2, "the day of his next fight was not told");
        costs(helper, his, striker);
        Stepped masked = new Stepped(helper);
        masked.shows(Blocks.STONE, 0, Aaroniero.MASK, "as he is made");
        masked.release(0);
        masked.shows(Blocks.STONE, 0, Aaroniero.FACE, "released with the mask on in the dark");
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
     * Him, never added, in the column at 4, 4, his post at 8, 4, on his ground when told. His Sonído is only counted, as 1
     * the whole way to his post and as 100 any other.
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
                    ground, ROW.look(), ROW.releases(), ROW.releasedHealth(), ROW.numbers(), ROW.granReyCero());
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

        /** Asserts the head he shows this many ticks after this roof is laid over him, and over all his great body covers. */
        void shows(Block roof, int ticks, byte head, String when) {
            for (BlockPos column : BlockPos.betweenClosed(3, 0, 3, 5, 0, 5)) {
                roof(helper, column.getX(), column.getZ(), roof, Blocks.AIR);
            }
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

    // ---- Nejibana ----

    /**
     * Test N5. Thrown south with a damage of 6, his wave strikes his foe and what last hurt him, both in its arc, once
     * each, by its own type from a stand-in, he the cause, and throws each straight away from him and up; a second on its
     * heels, which hurts neither, throws neither. Then his foe alone, moved about him: struck 67 degrees aside, 5.9 blocks
     * off or in the open, and not 72 degrees aside, 6.2 off, behind him or behind a wall, but behind him if thrown north.
     * Kills: an arc of Desgarrón's 150 degrees or half a turn, a reach half a block out, the way ignored for his facing, no
     * wall; the lift or the throw missing, or along his way; what it did not hurt thrown; he himself the direct cause.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void nejibanasWaveFlingsWhatItMeets(GameTestHelper helper) {
        Aaroniero his = espada(helper, ModEntities.AARONIERO.get(), 8, 2, 6);
        Husk foe = MenosTests.husk(helper, 8, 10), hurter = MenosTests.husk(helper, 11, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe, hurter));
        Vec3 south = new Vec3(0.0, 0.0, 1.0);
        his.setTarget(foe);
        his.setLastHurtByMob(hurter);
        KidoTests.withConfig(BleachConfig.AARONIERO_NEJIBANA_DAMAGE, 6.0, () -> {
            List<LivingEntity> struck = his.wave(south);
            helper.assertTrue(struck.size() == 2 && struck.containsAll(List.of(foe, hurter)),
                    "his wave struck " + struck + ", not the two husks before him");
            flung(helper, his, foe, Aaroniero.NEJIBANA_DAMAGE, 6.0F);
            flung(helper, his, hurter, Aaroniero.NEJIBANA_DAMAGE, 6.0F);
            helper.assertTrue(his.wave(south).isEmpty() && foe.getDeltaMovement().equals(Vec3.ZERO)
                    && hurter.getDeltaMovement().equals(Vec3.ZERO), "a second wave at once struck or threw a husk again");
        });
        helper.assertTrue(BleachConfig.AARONIERO_NEJIBANA_DAMAGE.getDefault() == 8.0, "his wave's default damage is not 8");
        his.setLastHurtByMob(null);
        meets(helper, his, foe, south, 5.0, 2.0, true);
        meets(helper, his, foe, south, 5.0, 1.5, false);
        meets(helper, his, foe, south, 0.0, 5.9, true);
        meets(helper, his, foe, south, 0.0, 6.5, false);
        meets(helper, his, foe, south, 0.0, -4.0, false);
        meets(helper, his, foe, south.reverse(), 0.0, -4.0, true);
        meets(helper, his, foe, south, -3.0, 4.0, true);
        SekkisekiTests.Restore.on(helper).fill(5, 2, 8, 7, 3, 8, Blocks.STONE);
        meets(helper, his, foe, south, -3.0, 4.0, false);
        helper.succeed();
    }

    /** Asserts whether a wave thrown this way meets this husk, his foe, whole and stood this far east and south of him. */
    private static void meets(GameTestHelper helper, Aaroniero his, Husk foe, Vec3 way, double x, double z, boolean met) {
        meets(helper, his, foe, () -> his.wave(way), x, z, met);
    }

    /** The same of any art of his. */
    private static void meets(GameTestHelper helper, Aaroniero his, Husk foe, Supplier<List<LivingEntity>> art, double x,
                              double z, boolean met) {
        Vec3 at = his.position().add(x, 0.0, z);
        foe.moveTo(at.x, at.y, at.z);
        foe.setHealth(foe.getMaxHealth());
        foe.invulnerableTime = 0;
        List<LivingEntity> struck = art.get();
        helper.assertTrue(struck.equals(met ? List.of(foe) : List.of()),
                "his art struck " + struck + " with his foe " + x + " east and " + z + " south of him");
    }

    /**
     * Asserts that this husk, whole and still before, took one blow of this type and of this much less armour, from a
     * stand-in of his, and was thrown straight away from him and up. It is stilled again.
     */
    private static void flung(GameTestHelper helper, Aaroniero his, Husk husk, ResourceKey<DamageType> type, float damage) {
        DamageSource source = husk.getLastDamageSource();
        float lost = husk.getMaxHealth() - husk.getHealth();
        helper.assertTrue(source != null && source.is(type) && source.getEntity() == his
                        && source.getDirectEntity() instanceof Marker && lost > damage - 1.0F && lost <= damage,
                "a husk was struck by " + source + " and lost " + lost + ", not one blow of " + damage + " less armour");
        Vec3 thrown = husk.getDeltaMovement(), away = husk.position().subtract(his.position());
        helper.assertTrue(thrown.y > 0.45 && thrown.horizontalDistance() > 0.7 && husk.hurtMarked
                        && new Vec3(thrown.x, 0.0, thrown.z).normalize().dot(away.normalize()) > 0.99,
                "a husk " + away + " from him was thrown " + thrown + ", not away from him and up");
        husk.setDeltaMovement(Vec3.ZERO);
    }

    /**
     * Test N6. His wave's goal, on a body never added, may begin at a foe 4 blocks off with the face on, and not in the
     * mask, the capsule, 5.5 blocks off or, face and all, released. As it begins his hands rise, the blade in them is
     * Nejibana by name and model, and the soul that struck him and the one he challenged hear it called, not a third. The
     * day baring him 10 ticks in lowers his hands and puts Glotonería back, and nothing is loosed; the face back, he holds
     * it still. Begun again 2 seconds on, Nejibana is back uncalled, and the wave strikes on the 16th tick alone. A rest
     * puts Glotonería back, and his next fight's first wave is called again. Kills: a gate dropped; the model or the name
     * left behind; the trident back with the face; a wind-up the day does not end; the call to all, to the strikers alone,
     * each time or once for good; another wait, wind-up or key.
     */
    @GameTest(template = "field", timeoutTicks = 120)
    public static void nejibanaNeedsTheFace(GameTestHelper helper) {
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 1.5, 12.5);
        ServerPlayer challenged = joined(helper, GameType.SURVIVAL, 3.5, 12.5);
        ServerPlayer third = joined(helper, GameType.SURVIVAL, 5.5, 12.5);
        Husk foe = MenosTests.husk(helper, 4, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, foe));
        Stepped his = new Stepped(helper), released = new Stepped(helper);
        helper.assertTrue(strike(his, striker, 40.0F), "the first blow never landed");
        his.challenge(List.of(challenged));
        released.release(0);
        for (Stepped body : List.of(his, released)) {
            body.setTarget(foe);
            body.setLastHurtByMob(foe);
        }
        Goal wave = wave(his);
        for (byte head : new byte[] {Aaroniero.MASK, Aaroniero.CAPSULE}) {
            his.setHead(head);
            helper.assertTrue(his.mayArt(foe) && !wave.canUse(), "showing head " + head + " he would begin a wave");
        }
        released.setHead(Aaroniero.FACE);
        helper.assertTrue(released.mayArt(foe) && !wave(released).canUse(), "released he would begin a sealed wave");
        his.setHead(Aaroniero.FACE);
        Vec3 near = foe.position();
        foe.setPos(near.add(0.0, 0.0, 1.5));
        helper.assertTrue(his.mayArt(foe) && !wave.canUse(), "he would begin a wave at a foe 5.5 blocks off");
        foe.setPos(near);
        helper.assertTrue(wave.canUse(), "with the face on he would begin no wave");
        holds(helper, his, 2, "glotoneria", "before his first wave");

        KidoTests.withConfig(BleachConfig.AARONIERO_NEJIBANA_SECONDS, 1, wave::start);
        helper.assertTrue(his.raisesArms(), "winding up, his hands are not raised");
        holds(helper, his, 3, "nejibana", "winding up his first wave");
        calls(helper, striker, challenged, third, 1);
        for (int n = 0; n < 10; n++) {
            wave.tick();
        }
        helper.assertTrue(wave.canContinueToUse(), "his wave ended before the day came");
        his.shows(ModBlocks.LAS_NOCHES_SKY.get(), 10, Aaroniero.CAPSULE, "as the day falls on him winding up");
        holds(helper, his, 2, "glotoneria", "bared");
        helper.assertTrue(!his.windingUp() && !wave.canContinueToUse(), "bared, he winds up still");
        for (int n = 0; n < 20; n++) {
            wave.tick();
        }
        wave.stop();
        helper.assertTrue(foe.getHealth() == foe.getMaxHealth(), "bared, he loosed the wave he wound up to");
        his.setHead(Aaroniero.FACE);
        holds(helper, his, 2, "glotoneria", "the face back, no wave begun");

        int windUp = BleachConfig.get(BleachConfig.AARONIERO_NEJIBANA_WIND_UP_TICKS);
        helper.assertTrue(windUp == 16 && BleachConfig.AARONIERO_NEJIBANA_SECONDS.getDefault() == 10,
                "his wave is wound up to for " + windUp + " ticks, or its default wait is not 10 seconds");
        helper.startSequence().thenExecuteAfter(41, () -> {
            helper.assertTrue(wave.canUse(), "2 seconds on, with aaroniero_nejibana_seconds at 1, he would begin no wave");
            KidoTests.withConfig(BleachConfig.AARONIERO_NEJIBANA_SECONDS, 1, wave::start);
            holds(helper, his, 3, "nejibana", "winding up his next wave");
            for (int n = 1; n < windUp; n++) {
                wave.tick();
            }
            helper.assertTrue(foe.getHealth() == foe.getMaxHealth() && his.windingUp(), "he loosed his wave early");
            wave.tick();
            helper.assertTrue(foe.getHealth() < foe.getMaxHealth() && !his.windingUp() && !wave.canContinueToUse(),
                    "on its last tick he loosed no wave, or winds up still");
            wave.stop();
            calls(helper, striker, challenged, third, 1);
            his.setTarget(null);
            his.setHealth(his.getMaxHealth());
            his.shows(Blocks.STONE, 10, Aaroniero.MASK, "whole, with no foe");
            holds(helper, his, 2, "glotoneria", "at rest");
            his.setTarget(foe);
            his.setHead(Aaroniero.FACE);
        }).thenExecuteAfter(41, () -> {
            helper.assertTrue(wave.canUse(), "in his next fight he would begin no wave");
            wave.start();
            calls(helper, striker, challenged, third, 2);
        }).thenSucceed();
    }

    /** His wave's goal. */
    private static Goal wave(Aaroniero his) {
        return goal(his, Aaroniero.NejibanaGoal.class);
    }

    private static Goal goal(Aaroniero his, Class<? extends Goal> art) {
        return his.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(art::isInstance).findFirst().orElseThrow();
    }

    /** Asserts which blade he holds, by the Arrancar blade's model and by its name. */
    private static void holds(GameTestHelper helper, Aaroniero his, int model, String name, String when) {
        ItemStack blade = his.getMainHandItem();
        helper.assertTrue(ZanpakutoTests.model(blade) == model
                        && GateTests.says(blade.getHoverName(), "arrancar_blade.bleach." + name, -1),
                when + " he holds " + blade.getHoverName().getString() + " in model " + ZanpakutoTests.model(blade));
    }

    /** Asserts that the first two of these souls have heard Nejibana called this often, and the third never. */
    private static void calls(GameTestHelper helper, ServerPlayer one, ServerPlayer two, ServerPlayer third, int times) {
        String blade = "arrancar_blade.bleach.nejibana";
        long first = GrimmjowReleaseTests.called(one, blade), second = GrimmjowReleaseTests.called(two, blade);
        helper.assertTrue(first == times && second == times && GrimmjowReleaseTests.called(third, blade) == 0,
                "Nejibana was called " + first + " times to the soul that struck him and " + second
                        + " to the one he challenged, not " + times + ", or to a third");
    }

    // ---- Glotonería ----

    /**
     * Test N7. A long day on his capsule at a hair over half his health leaves him sealed, in his type's box. The blow that
     * then brings him to half is his release, called once to the soul that struck him: whole again at the same health, his
     * box 2.4 by 4.0, his eyes 3.4 up. The face on, he has the trident at once, which he never called; the day takes it, and
     * the dark gives it back. Released winding up a wave, he looses nothing. Kills: a release at another share or to another
     * health, the day releasing him, a great box before it or his type's after, the trident only from a wave's call or kept
     * in the day, the wave under way kept, his Cero left at his face.
     */
    @GameTest(template = "field")
    public static void glotoneriaIsCalledAtHalf(GameTestHelper helper) {
        Block sky = ModBlocks.LAS_NOCHES_SKY.get();
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 4.5, 11.5);
        Husk foe = MenosTests.husk(helper, 4, 7);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, foe));
        Stepped his = new Stepped(helper), winding = new Stepped(helper);
        float whole = his.getMaxHealth();
        for (Stepped body : List.of(his, winding)) {
            body.setTarget(foe);
            body.setLastHurtByMob(foe);
            body.setHead(Aaroniero.FACE);
        }
        his.setHealth(whole * 0.5F + 1.0F);
        his.shows(sky, 100, Aaroniero.CAPSULE, "just over half his health in a long day");
        helper.assertTrue(!his.isReleased() && Math.abs(his.floor() - whole * 0.5F) < 1.0E-3,
                "the day released him, or his sealed floor is " + his.floor() + " of " + whole);
        stands(helper, his, 0.6, 1.8, 1.62, "sealed");
        his.shows(Blocks.STONE, 50, Aaroniero.FACE, "back in the dark");
        holds(helper, his, 2, "glotoneria", "sealed, with no wave begun");
        helper.assertTrue(strike(his, striker, 60.0F) && his.form() == NamedEspada.RELEASED && his.getMaxHealth() == whole
                        && his.getHealth() == whole
                        && GrimmjowReleaseTests.called(striker, "arrancar_blade.bleach.glotoneria") == 1,
                "brought to half he is in form " + his.form() + " at " + his.getHealth() + " of " + whole
                        + ", or his release was not called once");
        stands(helper, his, 2.4, 4.0, 3.4, "released");
        helper.assertTrue(his.ceroMuzzle(1.0F).equals(his.hand(HumanoidArm.LEFT, 1.0F)), "released, his Cero gathers at "
                + his.ceroMuzzle(1.0F) + ", not in his free hand");
        holds(helper, his, 3, "nejibana", "released with the face on");
        his.shows(sky, 10, Aaroniero.CAPSULE, "released, as the day falls on him");
        holds(helper, his, 2, "glotoneria", "released and bared");
        his.shows(Blocks.STONE, 50, Aaroniero.FACE, "released, back in the dark");
        holds(helper, his, 3, "nejibana", "released, the face back");

        WrappedGoal wave = winding.goalSelector.getAvailableGoals().stream()
                .filter(goal -> goal.getGoal() instanceof Aaroniero.NejibanaGoal).findFirst().orElseThrow();
        wave.start();
        helper.assertTrue(winding.windingUp(), "he winds up no wave");
        winding.release(0);
        for (int n = 0; n < 20; n++) {
            wave.tick();
        }
        helper.assertTrue(!winding.windingUp() && foe.getHealth() == foe.getMaxHealth(),
                "released, he winds up a wave still, or loosed it");
        helper.succeed();
    }

    /** Asserts the box he stands in, this wide and high, and how far up his eyes are. */
    private static void stands(GameTestHelper helper, Aaroniero his, double width, double height, double eyes, String when) {
        AABB box = his.getBoundingBox();
        helper.assertTrue(Math.abs(box.getXsize() - width) < 1.0E-5 && Math.abs(box.getZsize() - width) < 1.0E-5
                        && Math.abs(box.getYsize() - height) < 1.0E-5 && Math.abs(his.getEyeHeight() - eyes) < 1.0E-5,
                when + " he stands in " + box + ", his eyes " + his.getEyeHeight() + " up");
    }

    /**
     * Test N8. Released in a corner, and flush to a wall, under a roof 10 over the floor, he stands clear of every block, may
     * be lifted by the light his fall calls, and finds a way to a foe on the open floor. Kills: a height over 4, for which
     * the game looks for no room beside him and no light has any, and his box left his type's.
     */
    @GameTest(template = "field")
    public static void glotoneriaStandsFree(GameTestHelper helper) {
        SekkisekiTests.Restore blocks = SekkisekiTests.Restore.on(helper);
        blocks.fill(0, 2, 0, 0, 11, 13, Blocks.STONE);
        blocks.fill(1, 2, 0, 5, 11, 0, Blocks.STONE);
        blocks.fill(0, 12, 0, 5, 12, 13, Blocks.STONE);
        Aaroniero corner = espada(helper, ModEntities.AARONIERO.get(), 1, 2, 1);
        Aaroniero wall = espada(helper, ModEntities.AARONIERO.get(), 1, 2, 9);
        Husk foe = MenosTests.husk(helper, 11, 6);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, corner, wall, foe));
        // Sealed he is 0.6 wide: 0.3 from a block's face, he touches it.
        corner.setPos(helper.absoluteVec(new Vec3(1.3, 2.0, 1.3)));
        wall.setPos(helper.absoluteVec(new Vec3(1.3, 2.0, 9.5)));
        // The game moves no body clear in its first tick.
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(corner.tickCount > 1 && wall.tickCount > 1,
                "the two have not ticked")).thenExecute(() -> {
            for (Aaroniero his : List.of(corner, wall)) {
                String where = his == corner ? "released in a corner" : "released by a wall";
                his.release(0);
                stands(helper, his, 2.4, 4.0, 3.4, where);
                helper.assertTrue(helper.getLevel().noCollision(his, his.getBoundingBox().deflate(1.0E-5))
                        && Negacion.mayHold(his), where + " he stands in a block at " + helper.relativeVec(his.position())
                        + ", or no light may lift him");
                // No AI moves him, so nothing has told him that he stands on the floor.
                his.setOnGround(true);
                Path way = his.getNavigation().createPath(foe, 1);
                helper.assertTrue(way != null && way.canReach(), where + " he finds no way to his foe: " + way);
            }
        }).thenSucceed();
    }

    /**
     * Test N9. His lash's goal may begin released in the capsule, not sealed or at a foe 5.5 blocks off. His arms stay down,
     * the day baring him 10 ticks in ends nothing, and on the 20th tick alone it strikes his foe before him and what last
     * hurt him behind, once each, by its own type, and hurls each away. Then his foe alone: struck to either side and 5.9
     * blocks off, not 6.2 off nor behind a wall. Kills: a gate dropped, or the face asked; the lash ended by the day; the
     * wave's arc, type or arms; a reach half a block out; no wall; another wind-up, wait or damage.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void hisTentaclesHurlAllAboutHim(GameTestHelper helper) {
        Aaroniero his = espadaWithGoals(helper, ModEntities.AARONIERO.get(), 7, 2, 7);
        Husk foe = MenosTests.husk(helper, 7, 11), hurter = MenosTests.husk(helper, 7, 3);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe, hurter));
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        Goal lash = goal(his, Aaroniero.LashGoal.class);
        helper.assertTrue(his.mayArt(foe) && !lash.canUse(), "sealed, he would lash with tentacles he has not");
        his.release(0);
        his.setHead(Aaroniero.CAPSULE);
        helper.assertTrue(lash.canUse(), "released, in the capsule, he would not lash");
        Vec3 near = foe.position();
        foe.setPos(near.add(0.0, 0.0, 1.5));
        helper.assertTrue(his.mayArt(foe) && !lash.canUse(), "he would lash at a foe 5.5 blocks off");
        foe.setPos(near);

        his.setLastHurtByMob(hurter);
        lash.start();
        int windUp = BleachConfig.get(BleachConfig.AARONIERO_LASH_WIND_UP_TICKS);
        for (int n = 1; n < windUp; n++) {
            his.setHead(n < 10 ? Aaroniero.FACE : Aaroniero.CAPSULE);
            lash.tick();
        }
        helper.assertTrue(his.winds() == Aaroniero.LASH && !his.raisesArm(true) && !his.raisesArm(false)
                        && foe.getHealth() == foe.getMaxHealth() && hurter.getHealth() == hurter.getMaxHealth(),
                "bared a tick before his lash he winds up to " + his.winds() + ", raises an arm or has struck already");
        lash.tick();
        flung(helper, his, foe, Aaroniero.GLOTONERIA_DAMAGE, 8.0F);
        flung(helper, his, hurter, Aaroniero.GLOTONERIA_DAMAGE, 8.0F);
        helper.assertTrue(!his.windingUp() && windUp == 20 && BleachConfig.AARONIERO_LASH_SECONDS.getDefault() == 8,
                "he winds up still, or for " + windUp + " ticks, or his lash's default wait is not 8 seconds");

        his.setLastHurtByMob(null);
        meets(helper, his, foe, his::lash, 4.0, 0.0, true);
        meets(helper, his, foe, his::lash, -4.0, 0.0, true);
        meets(helper, his, foe, his::lash, 0.0, -6.2, true);
        meets(helper, his, foe, his::lash, 0.0, -6.5, false);
        SekkisekiTests.Restore.on(helper).fill(4, 2, 6, 4, 3, 8, Blocks.STONE);
        meets(helper, his, foe, his::lash, -5.0, 0.0, false);
        helper.succeed();
    }

    /**
     * Test N10. His thrust's goal may begin released with the face on, and not sealed, in the capsule, at a foe 3 blocks up,
     * nor within 40 ticks of his lash's beginning. The trident's arm alone is raised. His foe steps a block off the line as
     * he winds up: on the 30th tick alone he thrusts down it still, and strikes the one that stood behind. Bared 10 ticks
     * in, he looses nothing. With both on the line the nearer alone is struck, and then his foe alone 0.6 aside or 7.6 off,
     * not 0.9 aside or 8 off. Kills: his form, that face or the height unasked; the line turned after his foe, or run on
     * past the first; half a block more or less of it, or more of its width; the day ignored; both arms raised; another
     * wind-up, wait or damage; and the two arts' gap dropped.
     */
    @GameTest(template = "field", timeoutTicks = 60)
    public static void nejibanaRunsOneSoulThrough(GameTestHelper helper) {
        Aaroniero his = espadaWithGoals(helper, ModEntities.AARONIERO.get(), 7, 2, 5);
        Husk foe = MenosTests.husk(helper, 7, 9), behind = MenosTests.husk(helper, 7, 11);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe, behind));
        Supplier<List<LivingEntity>> south = () -> his.thrust(new Vec3(0.0, 0.0, 1.0));
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        Goal thrust = goal(his, Aaroniero.ThrustGoal.class), lash = goal(his, Aaroniero.LashGoal.class);
        his.setHead(Aaroniero.FACE);
        helper.assertTrue(his.mayArt(foe) && !thrust.canUse(), "sealed, he would thrust");
        his.release(0);
        helper.assertTrue(thrust.canUse(), "released with the face on, he would not thrust");
        Vec3 near = foe.position();
        foe.setPos(near.add(0.0, 3.0, 0.0));
        helper.assertTrue(his.mayArt(foe) && !thrust.canUse(), "he would thrust under a foe 3 blocks up");
        foe.setPos(near);
        his.setHead(Aaroniero.CAPSULE);
        helper.assertTrue(his.mayArt(foe) && !thrust.canUse(), "in the capsule he would thrust a trident he has not");
        his.setHead(Aaroniero.FACE);
        lash.start();
        lash.stop();
        helper.startSequence().thenExecuteAfter(39, () -> helper.assertFalse(thrust.canUse(),
                "he would thrust 39 ticks after his lash began")).thenExecuteAfter(1, () -> {
            helper.assertTrue(thrust.canUse(), "he would not thrust 40 ticks after his lash began");
            his.setLastHurtByMob(behind);
            thrust.start();
            helper.assertTrue(his.raisesArm(true) && !his.raisesArm(false), "he draws back not his main arm alone");
            foe.setPos(near.add(1.0, 0.0, 0.0));
            int windUp = BleachConfig.get(BleachConfig.AARONIERO_THRUST_WIND_UP_TICKS);
            for (int n = 1; n < windUp; n++) {
                thrust.tick();
            }
            helper.assertTrue(behind.getHealth() == behind.getMaxHealth(), "he loosed his thrust early");
            thrust.tick();
            DamageSource source = behind.getLastDamageSource();
            float lost = behind.getMaxHealth() - behind.getHealth();
            helper.assertTrue(foe.getHealth() == foe.getMaxHealth() && source != null && lost > 13.0F && lost <= 14.0F
                            && source.is(Aaroniero.NEJIBANA_DAMAGE) && source.getDirectEntity() instanceof Marker,
                    "he struck the foe that stepped off his line, or the one behind by " + source + " for " + lost);
            helper.assertTrue(!his.windingUp() && windUp == 30 && BleachConfig.AARONIERO_THRUST_SECONDS.getDefault() == 15,
                    "he winds up still, or for " + windUp + " ticks, or his thrust's default wait is not 15 seconds");

            foe.setPos(near);
            thrust.start();
            for (int n = 0; n < windUp; n++) {
                his.setHead(n < 10 ? Aaroniero.FACE : Aaroniero.CAPSULE);
                thrust.tick();
            }
            helper.assertTrue(!his.windingUp() && foe.getHealth() == foe.getMaxHealth(), "bared, he thrust all the same");

            behind.invulnerableTime = 0;
            meets(helper, his, foe, south, 0.0, 4.0, true);
            his.setLastHurtByMob(null);
            meets(helper, his, foe, south, 0.6, 4.0, true);
            meets(helper, his, foe, south, 0.9, 4.0, false);
            meets(helper, his, foe, south, 0.0, 7.6, true);
            meets(helper, his, foe, south, 0.0, 8.0, false);
        }).thenSucceed();
    }
}
