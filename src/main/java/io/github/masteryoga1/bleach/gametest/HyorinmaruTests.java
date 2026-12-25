package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.Dart;
import io.github.masteryoga1.bleach.entity.IceDragon;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.Hyorinmaru;
import io.github.masteryoga1.bleach.soul.RimeEffect;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the coats of rime that Hyōrinmaru's blows, and his dragon, lay on husks, which tick and never move. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HyorinmaruTests {
    private HyorinmaruTests() {
    }

    /** How many coats this husk wears once this soul has swung at it, the husk whole and open to the blow. */
    private static int swing(Player soul, Husk foe) {
        foe.invulnerableTime = 0;
        foe.setHealth(20.0F);
        soul.setOnGround(true);
        soul.attack(foe);
        return RimeEffect.of(foe);
    }

    private static void wears(GameTestHelper helper, Husk foe, int coats, double pace) {
        double left = 1.0 - 0.12 * coats;
        helper.assertTrue(RimeEffect.of(foe) == coats, "for " + coats + " coats it wears " + RimeEffect.of(foe));
        HollowPlayerTests.assertClose(helper, foe.getAttributeValue(Attributes.MOVEMENT_SPEED), pace * left, "its pace");
        HollowPlayerTests.assertClose(helper, foe.getAttributeValue(NeoForgeMod.SWIM_SPEED), left, "its pace in water");
    }

    /**
     * A joined soul's own swings, so that its blade's speed counts. Sealed, he lays nothing. Released, a full swing lays a
     * coat on the husk it meets and on the one beside it that it sweeps, and one swung at once after it none, though it
     * harms. They last 5 seconds each. A fourth blow adds none but has all three last again, by then a second each, and they
     * go one by one, all the pace back with the last; neither milk nor a totem lifts one. Kills: a coat from a sealed blade,
     * or a hurried blow; none by a sweep; a fourth; a cure; coats that all go at once, or that a blow does not hold; a time
     * not the config's; pace taken on land alone, or not given back.
     */
    @GameTest(template = "field", timeoutTicks = 240)
    public static void coldBuildsAndFallsAwayCoatByCoat(GameTestHelper helper) {
        Husk foe = MenosTests.husk(helper, 9, 4), beside = MenosTests.husk(helper, 9, 5);
        double pace = foe.getAttributeValue(Attributes.MOVEMENT_SPEED);
        ServerPlayer toshiro = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false);
        toshiro.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        ZanpakutoEvents.learnName(toshiro, SoulLogic.get(toshiro), ZanpakutoSpirits.HYORINMARU.location(),
                ZanpakutoTests.spirit(helper, ZanpakutoSpirits.HYORINMARU), toshiro.getMainHandItem());
        BankaiSpiritTests.stand(helper, toshiro, new Vec3(7.5, 2.0, 4.5));
        GameTestSequence fall = helper.startSequence().thenExecuteAfter(20, () -> {
            helper.assertTrue(swing(toshiro, foe) == 0 && foe.getHealth() < 16.0F, "a sealed blade laid rime, or hit weakly");
            BankaiReleaseTests.released(helper, toshiro, ShikaiEvents.Result.RELEASED, "Hyōrinmaru's Shikai");
        }).thenExecuteAfter(20, () -> helper.assertTrue(swing(toshiro, foe) == 1 && RimeEffect.of(beside) == 1
                && swing(toshiro, foe) == 1 && foe.getHealth() < 20.0F, "a full swing and a hurried one laid "
                + RimeEffect.of(foe) + ", and " + RimeEffect.of(beside) + " beside")).thenExecuteAfter(20, () ->
                helper.assertTrue(swing(toshiro, foe) == 2, "a second lays " + RimeEffect.of(foe))).thenExecuteAfter(20, () ->
                helper.assertTrue(swing(toshiro, foe) == 3 && foe.getEffect(ModEffects.RIME).getDuration() == 100,
                        "a third lays " + foe.getEffect(ModEffects.RIME))).thenExecuteAfter(20, () -> {
            KidoTests.withConfig(BleachConfig.HYORINMARU_COAT_SECONDS, 1, () -> swing(toshiro, foe));
            foe.removeEffectsCuredBy(EffectCures.MILK);
            foe.removeEffectsCuredBy(EffectCures.PROTECTED_BY_TOTEM);
        });
        for (int coats = 3; coats > 0; coats--) {
            int worn = coats;
            fall.thenExecuteAfter(worn == 3 ? 18 : 16, () -> wears(helper, foe, worn, pace))
                    .thenExecuteAfter(4, () -> wears(helper, foe, worn - 1, pace));
        }
        fall.thenSucceed();
    }

    /** What a soul of so much reiryoku wears once this one has laid it a coat four times. */
    private static int bears(GameTestHelper helper, Player from, float reiryoku) {
        Player soul = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, reiryoku));
        return IntStream.range(0, 4).map(time -> RimeEffect.lay(soul, 1, from)).max().getAsInt();
    }

    /**
     * A soul of half again his reiatsu bears two coats, one of ten times it a single one; and a soul too weak to lay more
     * than one leaves the three there are. In water, with snow at its feet or under them, a husk is laid two at once; in the
     * Nether none. A blow on a raised shield lays none, and the same blow past it one. Kills: the ratio left out, or a body
     * it leaves with none; three made one by a weaker hand; a cold place not asked, or the Nether; a coat before the harm.
     */
    @GameTest(template = "field")
    public static void aBodyBearsWhatItsReiatsuLetsIt(GameTestHelper helper) {
        Player toshiro = ZanpakutoTests.named(helper, ZanpakutoSpirits.HYORINMARU);
        toshiro.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1024.0); // Every swing of one that never ticks is full.
        BankaiSpiritTests.stand(helper, toshiro, new Vec3(7.5, 2.0, 4.5));
        BankaiReleaseTests.released(helper, toshiro, ShikaiEvents.Result.RELEASED, "Hyōrinmaru's Shikai");
        Husk foe = MenosTests.husk(helper, 9, 4), cold = MenosTests.husk(helper, 5, 10);
        Player weak = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 5.0F));
        List<Integer> worn = new ArrayList<>(List.of(bears(helper, toshiro, 765.0F), bears(helper, toshiro, 5100.0F),
                RimeEffect.lay(cold, 3, toshiro), RimeEffect.lay(cold, 1, weak)));
        BlockPos feet = new BlockPos(5, 2, 10);
        for (Block at : List.of(Blocks.WATER, Blocks.SNOW, Blocks.AIR)) {
            helper.setBlock(feet, at);
            helper.setBlock(feet.below(), at == Blocks.AIR ? Blocks.SNOW_BLOCK : Blocks.STONE);
            cold.removeEffect(ModEffects.RIME);
            cold.baseTick();
            worn.add(RimeEffect.lay(cold, 1, toshiro));
        }
        Husk far = EntityType.HUSK.create(helper.getLevel().getServer().getLevel(Level.NETHER));
        worn.add(RimeEffect.lay(far, 1, toshiro));
        helper.assertTrue(worn.equals(List.of(2, 1, 3, 3, 2, 2, 2, 0)), "a stronger soul and one far stronger, a husk and"
                + " then by a weaker hand, one in water, in snow, on snow and in the Nether wear " + worn);
        GrimmjowKitTests.face(foe, 90.0F);
        foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        foe.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(foe.isBlocking() && swing(toshiro, foe) == 0, "its shield took the blow and not the cold");
            foe.stopUsingItem();
            helper.assertTrue(swing(toshiro, foe) == 1, "with its shield down it wears " + RimeEffect.of(foe));
            helper.succeed();
        });
    }

    /** A mock at the floor's west side, Hyōrinmaru released, looking level along the row of cells to the east of it. */
    private static Player wielder(GameTestHelper helper) {
        Player toshiro = ZanpakutoTests.named(helper, ZanpakutoSpirits.HYORINMARU);
        BankaiSpiritTests.stand(helper, toshiro, new Vec3(1.5, 2.0, 4.5));
        QuincyArtsTests.face(toshiro, toshiro.getEyePosition().add(1.0, 0.0, 0.0));
        BankaiReleaseTests.released(helper, toshiro, ShikaiEvents.Result.RELEASED, "Hyōrinmaru's Shikai");
        return toshiro;
    }

    /** A still husk in this cell of that row, of 100 health, so that no dragon is the death of it. */
    private static Husk tough(GameTestHelper helper, int x) {
        Husk foe = MenosTests.husk(helper, x, 4);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
        foe.setHealth(100.0F);
        return foe;
    }

    /**
     * Flies the dragon out here by hand, set back here each tick if held, or with none out one loosed east from here for 10
     * and one coat: the tick it ended on, then what each of these lost, in tenths, and its coats. Each is whole after it.
     */
    private static List<Integer> flown(GameTestHelper helper, Player toshiro, Vec3 here, boolean held, Husk... foes) {
        AABB about = AABB.ofSize(here, 1.0, 1.0, 1.0);
        if (helper.getLevel().getEntitiesOfClass(Dart.class, about).isEmpty()) {
            IceDragon.loose(helper.getLevel(), toshiro, here, new Vec3(1.0, 0.0, 0.0), 10.0F, 1);
        }
        Dart dragon = helper.getLevel().getEntitiesOfClass(Dart.class, about).getFirst();
        while (!dragon.isRemoved() && dragon.tickCount < 40) {
            dragon.tickCount++;
            dragon.tick();
            dragon.setPos(held ? here : dragon.position());
        }
        List<Integer> log = new ArrayList<>(List.of(dragon.tickCount));
        for (Husk foe : foes) {
            log.addAll(List.of(Math.round(10.0F * (100.0F - foe.getHealth())), RimeEffect.of(foe)));
            foe.setHealth(100.0F);
            foe.invulnerableTime = 0;
            foe.removeEffect(ModEffects.RIME);
        }
        return log;
    }

    /**
     * Nine tenths gathered, a dragon meets the first husk 8 blocks off on its 9th tick, for all its 27.37 and two coats; one
     * a block behind takes half and one coat, and one 5 behind nothing. It bursts in the air after its 27 ticks, and at
     * stone, not at Sekkiseki. A Dankū that would hold a Getsuga Tenshō holds it, even from a husk close behind; one too weak
     * breaks. Kills: a pace, time or width not its own; piercing; the burst whole, or left out at an end;
     * one coat at any charge; a Dankū that weighs it as a Bala, or is reached through.
     */
    @GameTest(template = "field")
    public static void theDragonFreezesWhatItMeetsFirst(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Husk foe = tough(helper, 9), next = tough(helper, 10), far = tough(helper, 14);
        Player toshiro = wielder(helper);
        Player ward = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F));
        BankaiSpiritTests.stand(helper, ward, new Vec3(7.5, 2.0, 4.5));
        GrimmjowKitTests.face(ward, 90.0F);
        Vec3 from = toshiro.getEyePosition().subtract(0.0, 0.4, 0.0), spot = foe.position();
        long pressed = level.getGameTime();
        helper.assertTrue(ShikaiEvents.gather(toshiro) == ShikaiEvents.GatherResult.GATHERING, "his key gathers nothing");
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(level.getGameTime() >= pressed + 9, "too soon"))
                .thenExecute(() -> {
            List<List<Integer>> log = new ArrayList<>();
            KidoTests.withConfig(BleachConfig.GETSUGA_FULL_CHARGE_TICKS, 10, () -> ShikaiEvents.fire(toshiro));
            log.add(flown(helper, toshiro, from, false, foe, next, far));
            foe.setPos(spot.add(-2.0, 0.0, 1.1));
            log.add(flown(helper, toshiro, from.add(5.5, 0.0, 0.0), true, foe));
            for (Block wall : List.of(Blocks.STONE, ModBlocks.SEKKISEKI.get())) {
                helper.setBlock(8, 3, 4, wall);
                log.add(flown(helper, toshiro, from, false, foe));
            }
            helper.setBlock(8, 3, 4, Blocks.AIR);
            for (float strength : new float[] {500.0F, 300.0F}) {
                SoulLogic.get(ward).setMaxReiryoku(strength);
                DankuWall wall = DankuWall.raise(level, ward, KidoTests.spells(helper).getOrThrow(KidoSpell.DANKU), 1.0F,
                        level.getGameTime());
                foe.setPos(spot.add(strength == 500.0F ? -3.4 : 0.0, 0.0, 0.6));
                log.add(flown(helper, toshiro, from, false, foe));
                log.add(List.of(wall.isRemoved() ? 1 : 0));
                wall.discard();
            }
            helper.assertTrue(log.equals(List.of(List.of(9, 269, 2, 135, 1, 0, 0), List.of(28, 49, 1), List.of(8, 49, 1),
                    List.of(8, 0, 0), List.of(5, 0, 0), List.of(0), List.of(9, 98, 1), List.of(1)))
                    && DankuWall.artOf(new CeroBeam.Kind(Dart.Kind.ICE_DRAGON.damage(), true, 1)) == DankuWall.Art.GETSUGA,
                    "gathered, in the air, at stone, at Sekkiseki and at two Dankū: " + log);
        }).thenSucceed();
    }

    /**
     * It passes his own wolf and ends at the husk behind, whose shield, turned to it, takes harm and cold; the next one takes
     * the burst. Kills: no {@code mayStrike}; a coat on a blocked blow.
     */
    @GameTest(template = "field")
    public static void theDragonAsksWhomItMayStrike(GameTestHelper helper) {
        Husk foe = tough(helper, 11), next = tough(helper, 12);
        GrimmjowKitTests.face(foe, 90.0F);
        foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        foe.startUsingItem(InteractionHand.MAIN_HAND);
        Player toshiro = wielder(helper);
        Wolf wolf = QuincyTests.still(helper.spawnWithNoFreeWill(EntityType.WOLF, 7, 2, 4));
        wolf.tame(toshiro);
        helper.runAfterDelay(8, () -> {
            List<Integer> took = flown(helper, toshiro, toshiro.position().add(0.0, 0.6, 0.0), false, foe, next);
            helper.assertTrue(foe.isBlocking() && took.equals(List.of(11, 0, 0, 49, 1)), "its end, and what the husk behind"
                    + " its shield and the one behind that took, are " + took);
            helper.succeed();
        });
    }

    /**
     * A tap lays one coat for 8% of maximum, and with less there is no dragon, and no wait, whether it lacked as the key went
     * down or as it came up. The next gathers 40 ticks on. Behind a mask it does half as much again, and at the edge of death
     * calls no Hollow; in the Nether, three quarters. Kills: two coats at any charge; a Getsuga Tenshō's 6%; the price not
     * asked as it goes; no wait, or that one's; a mask left out, or losing control; the heat left out.
     */
    @GameTest(template = "field")
    public static void theDragonHasItsPriceAndItsWait(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player toshiro = wielder(helper);
        SoulData data = SoulLogic.get(toshiro);
        long now = level.getGameTime();
        float heat = Hyorinmaru.harm(FakePlayerFactory.getMinecraft(level.getServer().getLevel(Level.NETHER)), data, 1.0F)
                / Hyorinmaru.harm(toshiro, data, 1.0F);
        VisoredLogic.setRecord(data, VisoredLogic.record(data).withRootedAt(now - 24_000L).withSubduedAt(now - 1L));
        VisoredEvents.putOnMask(toshiro, data, now, true);
        toshiro.setHealth(1.0F);
        List<Object> log = new ArrayList<>();
        for (float[] had : new float[][] {{41.0F, 41.0F}, {42.0F, 41.0F}, {42.0F, 42.0F}}) { // 40.8, and the half he keeps.
            data.setReiryoku(had[0]);
            log.add(ShikaiEvents.gather(toshiro));
            data.setReiryoku(had[1]);
            ShikaiEvents.fire(toshiro);
            log.add(Math.round(10.0F * data.reiryoku()));
        }
        log.addAll(flown(helper, toshiro, toshiro.getEyePosition().subtract(0.0, 0.4, 0.0), false, tough(helper, 9)));
        helper.assertTrue(log.equals(List.of(ShikaiEvents.GatherResult.TOO_WEAK, 410, ShikaiEvents.GatherResult.GATHERING,
                410, ShikaiEvents.GatherResult.GATHERING, 12, 9, 231, 1)) && Math.abs(heat - 0.75F) < 0.01F
                && !VisoredLogic.takenOver(data), "masked taps went " + log + ", or called his Hollow; heat leaves " + heat);
        data.setReiryoku(100.0F);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(level.getGameTime() >= now + 39, "too soon"))
                .thenExecute(() -> log.add(ShikaiEvents.gather(toshiro)))
                .thenExecuteAfter(1, () -> log.add(ShikaiEvents.gather(toshiro)))
                .thenExecute(() -> helper.assertTrue(log.subList(9, 11).equals(List.of(ShikaiEvents.GatherResult.COOLDOWN,
                        ShikaiEvents.GatherResult.GATHERING)), "39 and 40 ticks on his key gave " + log)).thenSucceed();
    }
}
