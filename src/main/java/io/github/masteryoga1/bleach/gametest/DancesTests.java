package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonParser;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.PersonSpirit;
import io.github.masteryoga1.bleach.entity.Tenshintai;
import io.github.masteryoga1.bleach.entity.UraharaCounter;
import io.github.masteryoga1.bleach.entity.Yammy;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.BankaiForms;
import io.github.masteryoga1.bleach.soul.BankaiLogic;
import io.github.masteryoga1.bleach.soul.BankaiRecord;
import io.github.masteryoga1.bleach.soul.BankaiTrial;
import io.github.masteryoga1.bleach.soul.Dances;
import io.github.masteryoga1.bleach.soul.Materialisation;
import io.github.masteryoga1.bleach.soul.RimeEffect;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SlowRoad;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Sode no Shirayuki's dances, begun by a mock and driven by the tick the game gives a soul with an art out. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class DancesTests {
    private DancesTests() {
    }

    /** A mock at the floor's west side, Sode no Shirayuki released. */
    private static Player wielder(GameTestHelper helper) {
        Player rukia = ZanpakutoTests.named(helper, ZanpakutoSpirits.SODE_NO_SHIRAYUKI);
        BankaiSpiritTests.stand(helper, rukia, new Vec3(2.5, 2.0, 8.0));
        BankaiReleaseTests.released(helper, rukia, ShikaiEvents.Result.RELEASED, "Sode no Shirayuki's Shikai");
        return rukia;
    }

    private static ShikaiEvents.GatherResult dance(Player rukia, Vec3 on) {
        QuincyArtsTests.face(rukia, on);
        return ShikaiEvents.gather(rukia);
    }

    /** A still husk, so far from a spot of the floor eight blocks in from either side. */
    private static Husk husk(GameTestHelper helper, double x, double y, double z) {
        Husk foe = MenosTests.husk(helper, 8, 8);
        foe.setPos(helper.absoluteVec(new Vec3(8.0 + x, 2.0 + y, 8.0 + z)));
        return foe;
    }

    /** So many ticks of the soul with her art out, after this game time. */
    private static void ticks(GameTestHelper helper, Player rukia, long after, int ticks) {
        for (int tick = 1; tick <= ticks; tick++) {
            ShikaiEvents.tickArt(helper.getLevel(), rukia, SoulLogic.get(rukia), after + tick);
        }
    }

    /** What each has lost, in tenths, and its coats. */
    private static List<Integer> took(List<Husk> foes) {
        return foes.stream().flatMap(foe -> Stream.of(Math.round(200 - 10 * foe.getHealth()), RimeEffect.of(foe))).toList();
    }

    /**
     * The ring closes on its 24th tick on who is in it then. One with its shield up towards the wielder and the middle, one
     * with only its edge inside, one on a step and one 4.9 up are struck, and wear two coats. One who left at the 20th tick,
     * one in the corner of the square about it, one just outside, one 5.1 up, one on a floor 4 up and his own wolf are not.
     * He gathers nothing, and has moved meanwhile. Kills: whom it strikes picked as it begins; a tick too soon; a square; no
     * height, or no end to it; one struck through a floor, or kept from it by a step; a ring that a shield stops, that asks
     * not whom he may strike, that holds the soul as a gather does or that ends or goes with him as he moves.
     */
    @GameTest(template = "field")
    public static void theRingClosesOnWhoStaysInIt(GameTestHelper helper) {
        helper.setBlock(6, 2, 6, Blocks.STONE);
        helper.setBlock(9, 5, 9, Blocks.STONE);
        List<Husk> foes = List.of(husk(helper, 1.5, 0.0, 0.0), husk(helper, 2.75, 0.0, 0.0), husk(helper, -1.5, 1.0, -1.5),
                husk(helper, 0.0, 4.9, 0.0), husk(helper, 0.0, 0.0, 1.5), husk(helper, 2.2, 0.0, 2.2),
                husk(helper, 0.0, 0.0, -2.85), husk(helper, 0.0, 5.1, -1.2), husk(helper, 1.5, 4.0, 1.4));
        Husk shield = foes.getFirst();
        GrimmjowKitTests.face(shield, 90.0F);
        shield.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        shield.startUsingItem(InteractionHand.MAIN_HAND);
        Player rukia = wielder(helper);
        Wolf wolf = QuincyTests.still(helper.spawnWithNoFreeWill(EntityType.WOLF, 6, 2, 9));
        wolf.tame(rukia);
        helper.runAfterDelay(8, () -> {
            Vec3 middle = helper.absoluteVec(new Vec3(8.0, 2.0, 8.0));
            helper.assertTrue(shield.isBlocking() && dance(rukia, middle) == ShikaiEvents.GatherResult.GATHERING
                    && !SoulLogic.get(rukia).isGathering(), "no ring was laid, or it holds the soul as a gather would");
            long now = helper.getLevel().getGameTime();
            ticks(helper, rukia, now, 19);
            foes.get(4).setPos(middle.add(0.0, 0.0, 3.5));
            BankaiSpiritTests.stand(helper, rukia, new Vec3(2.0, 2.0, 14.0));
            ticks(helper, rukia, now + 19, 4);
            List<Integer> before = took(foes);
            ticks(helper, rukia, now + 23, 1);
            helper.assertTrue(before.stream().allMatch(none -> none == 0) && took(foes).equals(List.of(180, 2, 180, 2, 180, 2,
                    180, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)) && wolf.getHealth() == wolf.getMaxHealth(), "a tick before it"
                    + " closed they had lost and wore " + before + ", then " + took(foes) + ", his wolf " + wolf.getHealth());
            helper.succeed();
        });
    }

    /**
     * No ring lies on Sekkiseki, more than 12 blocks off or under a husk 3.5 over a wall, and asking costs nothing. On the
     * wall under one 2 over it, it does, for 8% of maximum, which must be there. It comes to nothing if the wall is dug out,
     * or if a block is built over it on soul sand, and so does the order: the blade must rest. Kills: any of the three
     * allowed, or paid for; a ring where the husk is, or that no wall, a block and a half high, can bear; another price; a
     * ring that closes on air or in stone, or a beat after it.
     */
    @GameTest(template = "field")
    public static void aRingNeedsGroundAndAPrice(GameTestHelper helper) {
        helper.setBlock(5, 1, 8, ModBlocks.SEKKISEKI.get());
        helper.setBlock(8, 2, 8, Blocks.COBBLESTONE_WALL);
        helper.setBlock(5, 1, 12, Blocks.SOUL_SAND);
        Husk foe = husk(helper, 0.5, 5.0, 0.5);
        Player rukia = wielder(helper), other = wielder(helper), third = wielder(helper);
        SoulData data = SoulLogic.get(rukia);
        data.setReiryoku(500.0F);
        List<Object> log = new ArrayList<>(List.of(dance(rukia, helper.absoluteVec(new Vec3(5.5, 2.0, 8.5))),
                dance(rukia, helper.absoluteVec(new Vec3(14.9, 2.0, 8.0))), dance(rukia, foe.getEyePosition()),
                Math.round(data.reiryoku())));
        foe.setPos(foe.position().add(0.0, -1.5, 0.0));
        long now = helper.getLevel().getGameTime();
        for (float had : new float[] {41.0F, 42.0F}) { // It costs 40.8, and he keeps a half.
            data.setReiryoku(had);
            log.add(dance(rukia, foe.getEyePosition()));
        }
        log.add(Math.round(10.0F * data.reiryoku()));
        ticks(helper, rukia, now, 24);
        log.addAll(took(List.of(foe)));
        log.add(dance(other, foe.getEyePosition()));
        foe.setHealth(20.0F);
        foe.invulnerableTime = 0;
        helper.setBlock(8, 2, 8, Blocks.AIR);
        ticks(helper, other, now, 24);
        log.addAll(List.of(foe.getHealth(), dance(other, foe.getEyePosition()),
                dance(third, helper.absoluteVec(new Vec3(5.5, 1.875, 12.5)))));
        helper.setBlock(5, 2, 12, Blocks.STONE);
        ticks(helper, third, now, 1);
        log.add(dance(third, foe.getEyePosition()));
        ShikaiEvents.GatherResult no = ShikaiEvents.GatherResult.NO_GROUND, yes = ShikaiEvents.GatherResult.GATHERING;
        helper.assertTrue(log.equals(List.of(no, no, no, 500, ShikaiEvents.GatherResult.TOO_WEAK, yes, 12, 180, 2, yes, 20.0F,
                ShikaiEvents.GatherResult.COOLDOWN, yes, ShikaiEvents.GatherResult.COOLDOWN)), "on Sekkiseki, 12.5 blocks"
                + " off, 3.5 under a husk and 2 under it, and with its ground dug out or built over, her rings gave " + log);
        helper.succeed();
    }

    /** Ira's fist is in the floor, 3½ blocks past his box, and a ring there takes him. Kills: one that asks his box alone. */
    @GameTest(template = "field")
    public static void theRingTakesAGiantByHisFist(GameTestHelper helper) {
        Yammy his = NamedEspadaSupport.espada(helper, ModEntities.YAMMY.get(), 8, 2, 4);
        GrimmjowFallTests.Ends.atEnd(helper, () -> NamedEspadaSupport.sweep(helper, his));
        Player rukia = wielder(helper);
        Vec3 ring = his.position().add(0.0, 0.0, 6.0);
        his.release(0);
        his.setAct(Yammy.DRIVEN, ring);
        helper.runAfterDelay(3, () -> {
            float whole = his.getHealth();
            helper.assertTrue(dance(rukia, ring) == ShikaiEvents.GatherResult.GATHERING, "no ring was laid at his fist");
            ticks(helper, rukia, helper.getLevel().getGameTime(), 24);
            helper.assertTrue(his.getHealth() < whole && his.getBoundingBox().maxZ < ring.z - 3.0, "a ring about his fist"
                    + " left him at " + his.getHealth() + " of " + whole + ", his box " + his.getBoundingBox());
            helper.succeed();
        });
    }

    /** With 100 health, so that no dance kills it. */
    private static Husk tough(Husk foe) {
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
        foe.setHealth(100.0F);
        return foe;
    }

    /**
     * What each press gives, after so many ticks, then its price, and what the husk before him has lost since the last, in
     * tenths. The ring lands at 24, the wave at 50, the thrust at 118, and the next ring at 242, after which the beat is let
     * go. Kills: a dance out of its turn, or not begun again with the ring; a beat that opens or ends a tick early or late,
     * or is lost by a press before it; another wait after the third dance or a lost beat, or another word, price or harm.
     */
    @GameTest(template = "field", timeoutTicks = 450)
    public static void theDancesGoInOrderOrNotAtAll(GameTestHelper helper) {
        Husk foe = tough(husk(helper, -1.5, 0.0, 0.0));
        Player rukia = wielder(helper);
        SoulData data = SoulLogic.get(rukia);
        long begun = helper.getLevel().getGameTime();
        List<Long> presses = List.of(0L, 12L, 33L, 34L, 59L, 110L, 217L, 218L, 303L, 362L, 363L, 388L);
        List<String> log = new ArrayList<>();
        helper.onEachTick(() -> {
            long now = helper.getLevel().getGameTime();
            ticks(helper, rukia, now - 1, 1);
            if (presses.contains(now - begun)) {
                data.setReiryoku(data.maxReiryoku());
                log.add(now - begun + " " + dance(rukia, foe.getEyePosition()) + " " + Math.round(10.0F * (data.maxReiryoku()
                        - data.reiryoku())) + " " + Math.round(1000.0F - 10.0F * foe.getHealth()));
                foe.setHealth(100.0F);
            }
            if (log.size() == presses.size()) {
                helper.assertTrue(log.equals(List.of("0 GATHERING 408 0", "12 NOT_YET 0 0", "33 NOT_YET 0 180",
                        "34 GATHERING 408 0", "59 NOT_YET 0 154", "110 GATHERING 306 0", "217 COOLDOWN 0 231",
                        "218 GATHERING 408 0", "303 BEAT_LOST 0 180", "362 BEAT_LOST 0 0", "363 GATHERING 408 0",
                        "388 NOT_YET 0 180")), "her dances went " + log);
                helper.succeed();
            }
        });
    }

    /** A mock here who has just danced the ring, behind him and round nobody: from 12 ticks on the key gives the wave. */
    private static Player opened(GameTestHelper helper, double x, double y, double z) {
        Player rukia = wielder(helper);
        BankaiSpiritTests.stand(helper, rukia, new Vec3(x, y, z));
        KidoTests.withConfig(BleachConfig.SODE_NO_SHIRAYUKI_RING_TICKS, 2, () -> helper.assertTrue(dance(rukia,
                rukia.position().add(-1.0, 0.0, 0.0)) == ShikaiEvents.GatherResult.GATHERING, "no ring was laid"));
        ticks(helper, rukia, helper.getLevel().getGameTime(), 2);
        return rukia;
    }

    /**
     * From a stone stage of four lanes, two blocks high: one has a wall two higher 6 blocks off, one goes up a step and down
     * three, one drops by two, and one is flat for 10 blocks. The husks 5 off are struck at the 20th tick and one 9 off at
     * the 24th, but none past the wall or the drop, and one on whom two ticks of the front fall is struck once. It reaches
     * 10.5 off and 2 to either side, passes under one 2.1 up, and is stopped by a raised shield. He has turned and gone
     * meanwhile. On the floor beside it a second wave's lane ends on Sekkiseki, and all at a Dankū. Kills: a cone; a wave
     * past stone, down a drop, or stopped by a step; one that goes with him, or comes at once; two blows on one body; one
     * that a shield, Sekkiseki or a Dankū does not stop, or that breaks a Dankū strong enough for a Getsuga Tenshō.
     */
    @GameTest(template = "field")
    public static void theWaveStopsAtStone(GameTestHelper helper) {
        List<String> stage = List.of("2222224222222", "2222223210000", "2222220000000", "2222222222222");
        for (int block = 0; block < 4 * 13 * 4; block++) {
            int lane = block % 4, x = block / 4 % 13, y = block / 52;
            if (y < stage.get(lane).charAt(x) - '0') {
                helper.setBlock(2 + x, 2 + y, 6 + lane, Blocks.STONE);
            }
        }
        helper.setBlock(5, 1, 14, ModBlocks.SEKKISEKI.get());
        List<Husk> met = List.of(husk(helper, -0.5, 2.0, -1.5), husk(helper, -0.5, 2.0, -0.5), husk(helper, -0.5, 2.0, 0.5),
                husk(helper, -0.5, 2.0, 1.5), husk(helper, 3.5, 0.0, -0.5), husk(helper, 3.0, 2.0, 1.5),
                husk(helper, 5.25, 2.0, 1.5), husk(helper, -2.5, 2.0, 2.25), husk(helper, -1.5, 0.0, 4.5));
        List<Husk> spared = List.of(husk(helper, 3.5, 2.0, -1.5), husk(helper, 3.5, 0.0, 0.5), husk(helper, 5.35, 2.0, 1.5),
                husk(helper, -2.5, 2.0, 2.35), husk(helper, -2.5, 4.1, -0.5), husk(helper, 1.5, 2.0, 1.5),
                husk(helper, -1.5, 0.0, 6.5), husk(helper, 0.5, 0.0, 4.5));
        Husk shield = spared.get(5);
        GrimmjowKitTests.face(shield, 90.0F);
        shield.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        shield.startUsingItem(InteractionHand.MAIN_HAND);
        Player rukia = opened(helper, 2.5, 4.0, 8.0), second = opened(helper, 2.5, 2.0, 13.0);
        Player ward = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F));
        BankaiSpiritTests.stand(helper, ward, new Vec3(9.5, 2.0, 13.0));
        GrimmjowKitTests.face(ward, 90.0F);
        helper.runAfterDelay(14, () -> {
            long now = helper.getLevel().getGameTime();
            DankuWall wall = DankuWall.raise(helper.getLevel(), ward, KidoTests.spells(helper).getOrThrow(KidoSpell.DANKU),
                    1.0F, now);
            for (Player each : List.of(rukia, second)) {
                helper.assertTrue(dance(each, each.getEyePosition().add(1.0, 0.0, 0.0))
                        == ShikaiEvents.GatherResult.GATHERING, "no wave was laid");
            }
            BankaiSpiritTests.stand(helper, rukia, new Vec3(14.0, 2.0, 14.0));
            QuincyArtsTests.face(rukia, helper.absoluteVec(new Vec3(14.0, 4.0, 2.0)));
            List<Long> struck = new ArrayList<>();
            for (int tick = 1; tick <= 25; tick++) {
                ticks(helper, rukia, now + tick - 1, 1);
                struck.add(met.stream().filter(foe -> foe.getHealth() < 20.0F).count());
                met.forEach(foe -> foe.invulnerableTime = 0);
            }
            ticks(helper, second, now, 25);
            helper.assertTrue(shield.isBlocking() && struck.subList(16, 25).equals(List.of(0L, 1L, 1L, 5L, 5L, 5L, 6L, 7L,
                    8L)) && took(met).equals(Stream.generate(() -> List.of(154, 1)).limit(9).flatMap(List::stream).toList())
                    && took(spared).stream().allMatch(none -> none == 0) && !wall.isRemoved(), "from the 17th tick it had"
                    + " struck " + struck + "; those it should have met lost and wore " + took(met) + ", the others "
                    + took(spared) + ", and the wall is gone: " + wall.isRemoved());
            wall.discard();
            helper.succeed();
        });
    }

    /**
     * After the wave the thrust goes with him: 8 ticks on it runs out from where he is then, the way he looks then, into the
     * first husk of two, and not one 6.4 blocks off. One who had her blade out of his hand for a tick between two dances has
     * lost the order. Kills: a thrust from where the key went down, a tick early, through a body, farther than 6 blocks, with
     * no coat, or weighed on a Dankū as a Cero; an order that outlives the blade put away.
     */
    @GameTest(template = "field")
    public static void theThrustGoesWithHimAndTheOrderWithHerBlade(GameTestHelper helper) {
        List<Husk> foes = List.of(tough(husk(helper, 0.5, 0.0, 0.0)), tough(husk(helper, 2.0, 0.0, 0.0)),
                tough(husk(helper, 3.8, 0.0, 5.0)));
        List<Player> two = List.of(opened(helper, 2.5, 2.0, 2.5), opened(helper, 2.5, 2.0, 2.5));
        Player other = opened(helper, 2.5, 2.0, 8.0);
        Vec3 south = helper.absoluteVec(new Vec3(2.5, 3.62, 14.0)), up = south.add(0.0, 9.0, 0.0);
        helper.startSequence().thenExecuteAfter(14, () -> {
            ItemStack blade = other.getMainHandItem();
            other.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            ticks(helper, other, helper.getLevel().getGameTime(), 1);
            other.setItemInHand(InteractionHand.MAIN_HAND, blade);
            helper.assertTrue(dance(other, south) == ShikaiEvents.GatherResult.COOLDOWN, "the order outlived the blade");
            for (Player each : two) {
                helper.assertTrue(dance(each, south) == ShikaiEvents.GatherResult.GATHERING, "no wave was laid");
                ticks(helper, each, helper.getLevel().getGameTime(), 25);
            }
        }).thenExecuteAfter(28, () -> {
            long now = helper.getLevel().getGameTime();
            for (Player each : two) {
                helper.assertTrue(dance(each, up) == ShikaiEvents.GatherResult.GATHERING, "no thrust was begun");
                Husk foe = foes.get(2 * two.indexOf(each));
                BankaiSpiritTests.stand(helper, each, new Vec3(4.5, 2.0, foe == foes.getFirst() ? 8.0 : 13.0));
                QuincyArtsTests.face(each, foe.getEyePosition());
                ticks(helper, each, now, 7);
                helper.assertTrue(foe.getHealth() == 100.0F, "the thrust came a tick early");
                ticks(helper, each, now + 7, 1);
            }
            helper.assertTrue(foes.stream().map(foe -> Math.round(1000.0F - 10.0F * foe.getHealth())).toList()
                    .equals(List.of(231, 0, 0)) && RimeEffect.of(foes.getFirst()) == 1 && DankuWall.artOf(
                    new CeroBeam.Kind(Dances.DAMAGE, true, 1)) == DankuWall.Art.GETSUGA, "her thrust took " + took(foes));
        }).thenSucceed();
    }

    /** By this road her spirit came, by the sword in its hand and its bar; beaten, it yields its soul her Bankai. */
    private static void yieldsHerBankai(GameTestHelper helper, Player soul, String road) {
        BankaiTrial.Trial trial = BankaiTrial.trial(soul.getUUID());
        helper.assertTrue(trial != null && trial.spirit() instanceof PersonSpirit, "by the " + road + " came " + trial);
        PersonSpirit spirit = (PersonSpirit) trial.spirit();
        helper.assertTrue(spirit.shown().equals(Optional.of(ZanpakutoSpirits.SODE_NO_SHIRAYUKI.location()))
                        && ZanpakutoTests.model(spirit.getMainHandItem()) == 10
                        && BankaiTrialTests.clock(spirit, "zanpakuto.bleach.sode_no_shirayuki", BankaiTrial.boutSeconds()),
                "by the " + road + " she is " + spirit.shown() + ", her bar " + spirit.bar().event().getName());
        spirit.hurt(helper.getLevel().damageSources().playerAttack(soul), 10_000.0F);
        Materialisation.upkeep(spirit);
        BankaiRecord record = BankaiTrialTests.record(soul);
        helper.assertTrue(record.achieved() && BankaiSpiritTests.gone(soul, spirit) && Optional.of(record.name()).equals(
                BankaiLogic.nameOf(ZanpakutoTests.spirit(helper, ZanpakutoSpirits.SODE_NO_SHIRAYUKI)))
                && GateTests.says(record.name(), "zanpakuto.bleach.sode_no_shirayuki.bankai", -1), "beaten by the " + road
                + ", she left " + record);
    }

    /**
     * Urahara sells her soul a Tenshintai, and by it, or past the slow road's gates, her spirit stands out with her sword
     * sealed, in a skin of her own, for a plain bout. Beaten by either road she yields Hakka no Togame. Kills: the doll kept
     * from her soul; another spirit's skin or bar; a test asked of her soul that she has not; a win that gives nothing.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void herSpiritStandsOutAndMayBeWon(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player rukia = ZanpakutoTests.named(helper, ZanpakutoSpirits.SODE_NO_SHIRAYUKI);
        Player sitter = ZanpakutoTests.named(helper, ZanpakutoSpirits.SODE_NO_SHIRAYUKI);
        BankaiSpiritTests.stand(helper, rukia, BankaiTrialTests.MIDDLE);
        BankaiSpiritTests.stand(helper, sitter, BankaiTrialTests.FLOOR);
        if (BankaiTrialTests.refusedOnPeaceful(helper, rukia, now)) {
            return;
        }
        helper.assertTrue(UraharaCounter.waresFor(SoulLogic.get(rukia), now, helper.getLevel())
                .contains(ModItems.TENSHINTAI.get()), "Urahara keeps his doll from Sode no Shirayuki's soul");
        BankaiFormTests.asset(helper, "textures/entity/sode_no_shirayuki_spirit.png");
        HihioZabimaruTests.clearingOnFailure(() -> SlowRoadTests.clear(rukia, sitter), () -> {
            Tenshintai doll = TenshintaiTests.setDown(helper, rukia, TenshintaiTests.DOLL);
            BankaiReleaseTests.released(helper, rukia, ShikaiEvents.Result.RELEASED, "Sode no Shirayuki's Shikai");
            TenshintaiTests.struck(helper, rukia, doll);
            yieldsHerBankai(helper, rukia, "doll");
            SlowRoadTests.pass(SoulLogic.get(sitter), SlowRoad.hoursTicks());
            sitter.setShiftKeyDown(true);
            sitter.setOnGround(true);
            SlowRoadTests.sit(sitter, now);
            yieldsHerBankai(helper, sitter, "slow road");
            SlowRoadTests.clear(rukia, sitter);
        });
        helper.succeed();
    }

    /**
     * Hakka no Togame is her blade gone clear, model 22, in the pack a client loads, with a white robe for who holds it. It
     * strikes half as hard again, 9, and her ring does so too, at Shikai's price and coats. Sealed, it is the sealed blade
     * again. Kills: a model or a robe the client lacks; a Bankai whose key gives no dance; Shikai's harm in Bankai.
     */
    @GameTest(template = "field")
    public static void herBankaiKeepsHerDancesAtItsOwnHarm(GameTestHelper helper) {
        Husk foe = tough(husk(helper, 0.0, 0.0, 0.0));
        Player rukia = BankaiReleaseTests.reached(helper, ZanpakutoSpirits.SODE_NO_SHIRAYUKI);
        BankaiSpiritTests.stand(helper, rukia, new Vec3(2.5, 2.0, 8.0));
        BankaiReleaseTests.toBankai(helper, rukia);
        SoulData data = SoulLogic.get(rukia);
        ItemStack blade = rukia.getMainHandItem();
        rukia.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); // No white-out, whose thaw takes the dances away.
        ticks(helper, rukia, helper.getLevel().getGameTime(), 1);
        rukia.setItemInHand(InteractionHand.MAIN_HAND, blade);
        helper.assertTrue(BankaiLook.worn(rukia) == BankaiLook.HAKKA_NO_TOGAME && ZanpakutoTests.model(blade) == 22
                && Math.abs(BankaiReleaseTests.damageOf(blade) - 8.0) < 0.001, "in Bankai she shows " + BankaiLook.worn(rukia)
                + " on model " + ZanpakutoTests.model(blade) + ", and adds " + BankaiReleaseTests.damageOf(blade));
        float had = data.reiryoku();
        ShikaiEvents.GatherResult laid = dance(rukia, foe.getEyePosition());
        float paid = had - data.reiryoku();
        ticks(helper, rukia, helper.getLevel().getGameTime(), 24);
        helper.assertTrue(laid == ShikaiEvents.GatherResult.GATHERING && Math.abs(paid - 40.8F) < 0.01F
                && Math.round(1000.0F - 10.0F * foe.getHealth()) == 269 && RimeEffect.of(foe) == 2, "her ring in Bankai came"
                + " to " + laid + " for " + paid + ", and left a husk of 100 " + foe.getHealth() + " and "
                + RimeEffect.of(foe) + " coats");
        String drawn = JsonParser.parseString(new String(BankaiFormTests.asset(helper, "models/item/asauchi.json"),
                StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("overrides").get(21).toString();
        for (String each : List.of("models/item/hakka_no_togame.json", "textures/item/hakka_no_togame.png",
                "textures/entity/hakka_no_togame_robe.png")) {
            BankaiFormTests.asset(helper, each);
        }
        helper.assertTrue(drawn.equals("{\"predicate\":{\"custom_model_data\":22},\"model\":\"bleach:item/hakka_no_togame\"}")
                && ShikaiEvents.seal(rukia) == ShikaiEvents.Result.SEALED && ZanpakutoTests.model(blade) == 10,
                "it is drawn by " + drawn + ", and sealed it has model " + ZanpakutoTests.model(blade));
        helper.succeed();
    }

    /** A mock at the floor's west side, facing east, who can call Hakka no Togame. */
    private static Player reached(GameTestHelper helper) {
        Player rukia = BankaiReleaseTests.reached(helper, ZanpakutoSpirits.SODE_NO_SHIRAYUKI);
        BankaiSpiritTests.stand(helper, rukia, new Vec3(2.5, 2.0, 8.0));
        QuincyArtsTests.face(rukia, rukia.getEyePosition().add(1.0, 0.0, 0.0));
        return rukia;
    }

    /** What each of these with 100 health has lost, in tenths, its coats, and whether it is held. */
    private static List<String> frozen(List<Husk> foes) {
        return foes.stream().map(foe -> Math.round(1000.0F - 10.0F * foe.getHealth()) + " " + RimeEffect.of(foe)
                + (foe.hasEffect(ModEffects.BAKUDO_HELD) ? " held" : "")).toList();
    }

    /** His pace a tick later, in thousandths: 100 if nothing slows him. */
    private static long pace(Player rukia) {
        BankaiForms.keep(rukia, SoulLogic.get(rukia));
        return Math.round(1000.0 * rukia.getAttributeValue(Attributes.MOVEMENT_SPEED));
    }

    /**
     * As he calls her Bankai two lines run out from him over the ground, 30 degrees to either side, which stay as he turns
     * and goes. On the 40th tick all between them freeze and are held: one 5 off, one partly over the line, one 11.8 off and
     * one that came in on the 39th. One gone by then, one past the line, one behind him, one 12.4 off, one behind stone, one
     * with its shield up towards where he stood and his own wolf are spared. He has half his pace, and the key gives nothing,
     * until 160 ticks later; then it gives the ring, and no white-out. Kills: one given again by the key; no price, or one
     * that is over a tick early or late; one that strikes behind him, farther, through stone or past a shield, or his own;
     * no warning, or lines that lie elsewhere than it falls; one that goes with him, or whose struck are picked as he calls.
     */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theGreatColdComesOnceAndIsPaidFor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(7, 2, 9, Blocks.STONE);
        helper.setBlock(7, 3, 9, Blocks.STONE);
        List<Husk> foes = Stream.of(husk(helper, -0.5, 0.0, 0.0), husk(helper, 0.5, 0.0, 3.6), husk(helper, 6.3, 0.0, 0.0),
                husk(helper, -7.0, 0.0, -4.0), husk(helper, -2.5, 0.0, 0.9), husk(helper, 0.5, 0.0, -3.95),
                husk(helper, -7.0, 0.0, 0.0), husk(helper, 6.9, 0.0, -1.5), husk(helper, 2.5, 0.0, 2.0),
                husk(helper, -1.5, 0.0, -1.5)).map(DancesTests::tough).toList();
        Husk shield = foes.getLast();
        GrimmjowKitTests.face(shield, 90.0F);
        shield.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        shield.startUsingItem(InteractionHand.MAIN_HAND);
        Player rukia = reached(helper);
        SoulData data = SoulLogic.get(rukia);
        Wolf wolf = QuincyTests.still(helper.spawnWithNoFreeWill(EntityType.WOLF, 6, 2, 9));
        wolf.tame(rukia);
        ServerPlayer seer = TestPlayers.join(helper, GameType.CREATIVE, new Vec3(12.0, 2.0, 14.5));
        seer.setData(SoulAttachments.SOUL, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F));
        Vec3 here = rukia.position(), away = helper.absoluteVec(new Vec3(4.0, 2.0, 14.0));
        long[] falls = new long[1];
        helper.startSequence().thenExecuteAfter(8, () -> {
            long now = level.getGameTime();
            falls[0] = now + 40;
            TestPlayers.watchEffects(seer);
            BankaiReleaseTests.toBankai(helper, rukia);
            ticks(helper, rukia, now, 20);
            BankaiSpiritTests.stand(helper, rukia, new Vec3(2.0, 2.0, 14.0));
            QuincyArtsTests.face(rukia, away);
            ticks(helper, rukia, now + 20, 19);
            List<Vec3> lines = TestPlayers.takeEffects(seer).stream().filter(sent -> sent
                    instanceof ClientboundLevelParticlesPacket light && light.getParticle() == ParticleTypes.END_ROD)
                    .map(ClientboundLevelParticlesPacket.class::cast)
                    .map(light -> new Vec3(light.getX(), light.getY(), light.getZ()).subtract(here)).toList();
            List<Long> ways = lines.stream().map(at -> Math.round(Math.toDegrees(Math.atan2(at.z, at.x)))).distinct().sorted()
                    .toList();
            double far = lines.stream().mapToDouble(Vec3::horizontalDistance).max().orElse(0.0);
            helper.assertTrue(lines.size() == 4 * 46 && ways.equals(List.of(-30L, 30L)) && Math.abs(far - 12.0) < 0.01,
                    "in 39 ticks " + lines.size() + " lights lay at " + ways + " degrees, the farthest " + far + " off");
            foes.get(3).setPos(helper.absoluteVec(new Vec3(10.5, 2.0, 6.0)));
            foes.get(4).setPos(helper.absoluteVec(new Vec3(1.0, 2.0, 12.0)));
            List<String> before = frozen(foes);
            ticks(helper, rukia, now + 39, 1);
            helper.assertTrue(shield.isBlocking() && before.stream().allMatch("0 0"::equals) && frozen(foes).equals(List.of(
                    "462 0 held", "462 0 held", "462 0 held", "462 0 held", "0 0", "0 0", "0 0", "0 0", "0 0", "0 0"))
                    && wolf.getHealth() == wolf.getMaxHealth(), "a tick before it fell they had lost and wore " + before
                    + ", then " + frozen(foes) + ", his wolf " + wolf.getHealth());
            helper.assertTrue(Math.abs(rukia.getAttributeValue(Attributes.MOVEMENT_SPEED) - 0.05) < 1.0E-4, "as it fell his"
                    + " pace went to " + rukia.getAttributeValue(Attributes.MOVEMENT_SPEED));
        }).thenWaitUntil(() -> helper.assertTrue(level.getGameTime() >= falls[0] + 159, "too soon")).thenExecute(() -> {
            long pace = pace(rukia);
            ShikaiEvents.GatherResult given = dance(rukia, away);
            helper.assertTrue(level.getGameTime() == falls[0] + 159 && pace == 50
                    && given == ShikaiEvents.GatherResult.COOLDOWN, "a tick before he had thawed his pace was " + pace
                    + ", and the key gave " + given);
        }).thenExecuteAfter(1, () -> {
            long pace = pace(rukia), now = level.getGameTime();
            ShikaiEvents.GatherResult given = dance(rukia, away);
            ticks(helper, rukia, now, 60);
            helper.assertTrue(pace == 100 && given == ShikaiEvents.GatherResult.GATHERING && data.isBankaiActive()
                    && frozen(foes).subList(0, 4).stream().allMatch("462 0"::equals) && frozen(foes).subList(4, 10).stream()
                    .allMatch("0 0"::equals), "thawed, his pace was " + pace + " and the key gave " + given
                    + "; at the end they had lost and wore " + frozen(foes));
        }).thenSucceed();
    }

    /**
     * On the 38th tick he seals her, has his arms bound or his blade hand taken, puts her out of his hand or goes to another
     * world: nothing falls, nothing is given back, and he has his pace and, but for the seal, his dances at once. If only
     * his feet are held it falls. So it does with a Dankū raised before where he stood, which keeps it off the husk though he
     * is past it himself by then. Sealed, he has his pace again, but no dance from his Shikai, and called again so soon she
     * slows him at once. Kills: any of the five that lets it fall, or takes the price; held feet that stop it; a Dankū
     * weighed from where he is; a pace that stays halved with her sealed, or a seal that thaws him.
     */
    @GameTest(template = "field")
    public static void theWhiteOutIsUndoneWithHerBladeOrHand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long now = level.getGameTime();
        Vec3 aside = helper.absoluteVec(new Vec3(5.5, 2.0, 12.5));
        Husk foe = tough(husk(helper, -0.5, 0.0, 0.0));
        Player ward = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 2_000.0F));
        BankaiSpiritTests.stand(helper, ward, new Vec3(7.0, 2.0, 8.0));
        GrimmjowKitTests.face(ward, 90.0F);
        List<Consumer<Player>> ends = List.of(ShikaiEvents::seal,
                his -> his.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100)),
                his -> his.addEffect(new MobEffectInstance(ModEffects.AMOR_ARM, 100)),
                his -> his.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY),
                his -> NeoForge.EVENT_BUS.post(
                        new PlayerEvent.PlayerChangedDimensionEvent(his, Level.OVERWORLD, Level.NETHER)),
                his -> his.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 100)),
                his -> {
                    DankuWall.raise(level, ward, KidoTests.spells(helper).getOrThrow(KidoSpell.DANKU), 1.0F, now);
                    BankaiSpiritTests.stand(helper, his, new Vec3(6.0, 2.0, 8.0));
                });
        List<Object> log = new ArrayList<>();
        Player last = null;
        for (Consumer<Player> end : ends) {
            Player rukia = last = reached(helper);
            BankaiReleaseTests.toBankai(helper, rukia);
            ItemStack blade = rukia.getMainHandItem();
            ticks(helper, rukia, now, 37);
            end.accept(rukia);
            ticks(helper, rukia, now + 37, 5);
            rukia.removeAllEffects();
            rukia.setItemInHand(InteractionHand.MAIN_HAND, blade);
            log.add(Math.round(1000.0F - 10.0F * foe.getHealth()) + " " + Math.round(SoulLogic.get(rukia).reiryoku()) + " "
                    + pace(rukia) + " " + dance(rukia, aside));
            foe.setHealth(100.0F);
            foe.invulnerableTime = 0;
        }
        level.getEntitiesOfClass(DankuWall.class, foe.getBoundingBox().inflate(4.0)).forEach(DankuWall::discard);
        log.addAll(List.of(ShikaiEvents.seal(last), pace(last)));
        last.tickCount += ShikaiEvents.SETTLE_TICKS;
        log.addAll(List.of(ShikaiEvents.release(last), dance(last, aside)));
        last.tickCount += ShikaiEvents.SETTLE_TICKS;
        log.addAll(List.of(ShikaiEvents.release(last), pace(last)));
        helper.assertTrue(log.equals(List.of("0 361 100 NOT_RELEASED", "0 361 100 GATHERING", "0 361 100 GATHERING",
                "0 361 100 GATHERING", "0 361 100 GATHERING", "462 361 50 COOLDOWN", "0 361 50 COOLDOWN",
                ShikaiEvents.Result.SEALED, 100L, ShikaiEvents.Result.RELEASED, ShikaiEvents.GatherResult.COOLDOWN,
                ShikaiEvents.Result.BANKAI, 50L)), "the husk's loss, his reiryoku, his pace and what the key gave: sealed,"
                + " bound, taken, put away, gone, held by the feet and past a Dankū; then sealed and called again: " + log);
        helper.succeed();
    }
}
