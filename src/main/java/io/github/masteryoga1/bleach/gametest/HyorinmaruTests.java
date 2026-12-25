package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.Dart;
import io.github.masteryoga1.bleach.entity.DragonSpirit;
import io.github.masteryoga1.bleach.entity.IceDragon;
import io.github.masteryoga1.bleach.entity.MaterialisedSpirit;
import io.github.masteryoga1.bleach.entity.Tenshintai;
import io.github.masteryoga1.bleach.entity.UraharaCounter;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.BankaiLogic;
import io.github.masteryoga1.bleach.soul.BankaiRecord;
import io.github.masteryoga1.bleach.soul.BankaiTrial;
import io.github.masteryoga1.bleach.soul.Hyorinmaru;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.Materialisation;
import io.github.masteryoga1.bleach.soul.RimeEffect;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SlowRoad;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.SpiritArts;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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

/**
 * Tests for the coats of rime that Hyōrinmaru's blows, dragon and chain lay on husks, which tick and never move, and for the
 * dragon he is when he is drawn out.
 */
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
     * harms. They last 5 seconds each. A third stays on, as the husk is wary of its hold; a fourth blow adds none but has all
     * three last again, by then a second each, and they go one by one, all the pace back with the last; neither milk nor a
     * totem lifts one. Kills: a coat from a sealed blade, or a hurried blow; none by a sweep; a fourth; a cure; coats that
     * all go at once, or that a blow does not hold; a time not the config's; pace taken on land alone, or not given back.
     */
    @GameTest(template = "field", timeoutTicks = 240)
    public static void coldBuildsAndFallsAwayCoatByCoat(GameTestHelper helper) {
        Husk foe = MenosTests.husk(helper, 9, 4), beside = MenosTests.husk(helper, 9, 5);
        double pace = foe.getAttributeValue(Attributes.MOVEMENT_SPEED);
        KidoLogic.markWary(foe, RimeEffect.HOLD, helper.getLevel().getGameTime(), 240);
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
        KidoLogic.markWary(cold, RimeEffect.HOLD, helper.getLevel().getGameTime(), 1);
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

    /** For how many ticks more this body is held. */
    private static int held(LivingEntity body) {
        MobEffectInstance on = body.getEffect(ModEffects.BAKUDO_HELD);
        return on == null ? 0 : on.getDuration();
    }

    /** What this husk wears each time, as these souls in turn lay it a coat, and then for how long it is held. */
    private static List<Integer> laid(Husk foe, Player... souls) {
        List<Integer> log = new ArrayList<>();
        for (Player soul : souls) {
            log.add(RimeEffect.lay(foe, 1, soul));
        }
        log.add(held(foe));
        return log;
    }

    /**
     * The third coat holds for 30 ticks and comes off with the others, whoever laid them. Until 60 ticks from then a body
     * bears three and no hold takes, his or another's; then the next touch holds it. One in a longer bind keeps its three,
     * and is held at the first touch once that is off. Asked of the hold itself, a soul half again as strong is held 20 ticks
     * and one past twice as strong not at all. Kills: no wariness, one for each wielder, or one not twice the hold; the coats
     * kept, or lost to a hold that failed; the ratio left out of the hold.
     */
    @GameTest(template = "field")
    public static void theThirdCoatHoldsOnceAndThenHeIsWary(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player toshiro = ZanpakutoTests.named(helper, ZanpakutoSpirits.HYORINMARU);
        Player other = ZanpakutoTests.named(helper, ZanpakutoSpirits.HYORINMARU);
        Husk foe = MenosTests.husk(helper, 9, 4), bound = MenosTests.husk(helper, 5, 10);
        long now = level.getGameTime();
        List<List<Integer>> log = new ArrayList<>(List.of(laid(foe, toshiro, toshiro, other)));
        bound.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 31, 0, false, false, false));
        log.add(laid(bound, toshiro, toshiro, toshiro));
        bound.removeEffect(ModEffects.BAKUDO_HELD);
        log.add(laid(bound, toshiro));
        for (float reiryoku : new float[] {765.0F, 1_030.0F}) {
            Player soul = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, reiryoku));
            log.add(List.of(SpiritArts.hold(toshiro, soul, "test", 1.5, 0) ? 1 : 0, held(soul)));
        }
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(level.getGameTime() >= now + 40, "too soon"))
                .thenExecute(() -> log.add(laid(foe, other, other, toshiro)))
                .thenWaitUntil(() -> helper.assertTrue(level.getGameTime() >= now + 59, "too soon"))
                .thenExecute(() -> log.add(laid(foe, other)))
                .thenExecuteAfter(1, () -> log.add(laid(foe, toshiro)))
                .thenExecute(() -> helper.assertTrue(log.equals(List.of(List.of(1, 2, 0, 30), List.of(1, 2, 3, 31),
                        List.of(0, 30), List.of(1, 20), List.of(0, 0), List.of(1, 2, 3, 0), List.of(3, 0), List.of(0, 30))),
                        "a husk; one in a longer bind, and out of it; a stronger soul and one far stronger; and the first"
                                + " husk 40, 59 and 60 ticks on wore, and were held: " + log)).thenSucceed();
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
     * Throws the chain, with no wait, from a key let go at once, and with the blade out of his hand in its 4th tick if
     * parted: the tick it harmed the first of these on, or 9, its cost, in tenths, and then what each lost, in tenths, its
     * coats, and for how long it is held. Each is whole after it.
     */
    private static List<Integer> thrown(GameTestHelper helper, Player toshiro, boolean parted, Husk... foes) {
        SoulData data = SoulLogic.get(toshiro);
        ItemStack blade = toshiro.getMainHandItem();
        data.setReiryoku(100.0F);
        toshiro.setShiftKeyDown(true);
        KidoTests.withConfig(BleachConfig.HYORINMARU_CHAIN_WAIT_SECONDS, 0, () -> ShikaiEvents.gather(toshiro));
        ShikaiEvents.fire(toshiro);
        int tick = 0;
        while (tick < 9 && foes[0].getHealth() == 100.0F) {
            tick++;
            toshiro.setItemInHand(InteractionHand.MAIN_HAND, parted && tick == 4 ? ItemStack.EMPTY : blade);
            ShikaiEvents.tickArt(helper.getLevel(), toshiro, data, helper.getLevel().getGameTime() + tick);
        }
        List<Integer> log = new ArrayList<>(List.of(tick, Math.round(10.0F * (100.0F - data.reiryoku()))));
        for (Husk foe : foes) {
            log.addAll(List.of(Math.round(10.0F * (100.0F - foe.getHealth())), RimeEffect.of(foe), held(foe)));
            foe.setHealth(100.0F);
            foe.invulnerableTime = 0;
            foe.removeEffect(ModEffects.RIME);
        }
        return log;
    }

    /**
     * Sneaking, the key throws the chain on its 8th tick, though let go, for 8% of maximum: a quarter of a Getsuga Tenshō's
     * base and two coats on the first husk, and nothing on the next; no more coats with snow at its feet, so it holds nobody
     * by itself, but one that wore a coat is held. It reaches 12 blocks, and a raised shield takes it whole. With the blade
     * out of his hand as it whirls it is never thrown. Kills: another whirl, reach, price or harm; piercing; a hold from one
     * touch, or none from the third; coats on an unhurt body; a throw that nothing stops.
     */
    @GameTest(template = "field")
    public static void theChainLaysTwoCoatsAndHoldsWhoWoreOne(GameTestHelper helper) {
        Husk foe = tough(helper, 9), next = tough(helper, 11);
        GrimmjowKitTests.face(foe, 90.0F);
        foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        foe.startUsingItem(InteractionHand.MAIN_HAND);
        Player toshiro = wielder(helper);
        Vec3 spot = foe.position();
        helper.runAfterDelay(8, () -> {
            boolean blocking = foe.isBlocking();
            List<List<Integer>> log = new ArrayList<>(List.of(thrown(helper, toshiro, false, foe, next)));
            foe.stopUsingItem();
            log.add(thrown(helper, toshiro, false, foe, next));
            next.discard();
            helper.setBlock(9, 2, 4, Blocks.SNOW);
            foe.baseTick();
            log.add(thrown(helper, toshiro, false, foe));
            log.add(thrown(helper, toshiro, true, foe));
            for (double on : new double[] {5.0, 5.4}) {
                foe.setPos(spot.add(on, 0.0, 0.0));
                log.add(thrown(helper, toshiro, false, foe));
            }
            foe.setPos(spot);
            // By one too weak to lay the second that the snow gives.
            RimeEffect.lay(foe, 1, ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 5.0F)));
            log.add(thrown(helper, toshiro, false, foe));
            helper.assertTrue(blocking && log.equals(List.of(List.of(9, 408, 0, 0, 0, 0, 0, 0),
                    List.of(8, 408, 64, 2, 0, 0, 0, 0), List.of(8, 408, 64, 2, 0), List.of(9, 408, 0, 0, 0),
                    List.of(8, 408, 64, 2, 0), List.of(9, 408, 0, 0, 0), List.of(8, 408, 64, 0, 30))), "at a shield, past it,"
                    + " in snow, out of hand, 13 and 13.4 blocks off, and at one that wore a coat, his chain did " + log);
            helper.succeed();
        });
    }

    /**
     * A blast of 8 harm through him as he whirls it stops the chain. He is told so, and its wait runs, but the dragon can be
     * gathered at once. Kills: a chain that no blast stops, or one thrown again; the petals' line, or their 3 seconds.
     */
    @GameTest(template = "field")
    public static void aBlastStopsTheWhirlAndNotTheDragon(GameTestHelper helper) {
        ServerPlayer toshiro = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false);
        toshiro.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        ZanpakutoEvents.learnName(toshiro, SoulLogic.get(toshiro), ZanpakutoSpirits.HYORINMARU.location(),
                ZanpakutoTests.spirit(helper, ZanpakutoSpirits.HYORINMARU), toshiro.getMainHandItem());
        BankaiSpiritTests.stand(helper, toshiro, new Vec3(7.5, 2.0, 4.5));
        BankaiReleaseTests.released(helper, toshiro, ShikaiEvents.Result.RELEASED, "Hyōrinmaru's Shikai");
        toshiro.setShiftKeyDown(true);
        List<ShikaiEvents.GatherResult> log = new ArrayList<>(List.of(ShikaiEvents.gather(toshiro)));
        CeroBeam.fire(helper.getLevel(), ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU), null,
                toshiro.position().add(4.0, 1.0, 0.0), new Vec3(-1.0, 0.0, 0.0),
                new CeroBeam.Spec(8.0F, 8.0, 0.5F, 0.0F, 0.0F, 0, 0.0F, 0, 1, 0, false));
        log.add(ShikaiEvents.gather(toshiro));
        toshiro.setShiftKeyDown(false);
        log.add(ShikaiEvents.gather(toshiro));
        String said = "message.bleach.art.chain_stopped";
        helper.assertTrue(log.equals(List.of(ShikaiEvents.GatherResult.GATHERING, ShikaiEvents.GatherResult.COOLDOWN,
                ShikaiEvents.GatherResult.GATHERING)) && Language.getInstance().has(said) && TestPlayers.actionBar(toshiro)
                .contains(Component.translatable(said).withStyle(ChatFormatting.GRAY)), "his chain, and it again and the"
                + " dragon after a blast through him, gave " + log + ", or he was not told");
        helper.succeed();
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
     * down or as it came up. The next gathers 40 ticks on, the chain thrown in between or not, and that has a wait of its
     * own, here 3 seconds, and asks for none of the dragon's. Behind a mask it does half as much again, and at the edge of
     * death calls no Hollow; in the Nether, three quarters. Kills: two coats at any charge; a Getsuga Tenshō's 6%; the price
     * not asked as it goes; no wait, that one's, one for both, or one the chain cuts short; a mask left out, or losing
     * control; the heat left out.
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
        toshiro.setShiftKeyDown(true);
        KidoTests.withConfig(BleachConfig.HYORINMARU_CHAIN_WAIT_SECONDS, 3, () -> log.add(ShikaiEvents.gather(toshiro)));
        for (int tick = 1; tick <= 8; tick++) {
            ShikaiEvents.tickArt(level, toshiro, data, now + tick);
        }
        toshiro.setShiftKeyDown(false);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(level.getGameTime() >= now + 39, "too soon"))
                .thenExecute(() -> log.add(ShikaiEvents.gather(toshiro)))
                .thenExecuteAfter(1, () -> {
                    log.add(ShikaiEvents.gather(toshiro));
                    ShikaiEvents.cancelGather(toshiro, data);
                    toshiro.setShiftKeyDown(true);
                }).thenWaitUntil(() -> helper.assertTrue(level.getGameTime() >= now + 59, "too soon"))
                .thenExecute(() -> log.add(ShikaiEvents.gather(toshiro)))
                .thenExecuteAfter(1, () -> log.add(ShikaiEvents.gather(toshiro)))
                .thenExecute(() -> helper.assertTrue(log.subList(9, 14).equals(List.of(ShikaiEvents.GatherResult.GATHERING,
                        ShikaiEvents.GatherResult.COOLDOWN, ShikaiEvents.GatherResult.GATHERING,
                        ShikaiEvents.GatherResult.COOLDOWN, ShikaiEvents.GatherResult.GATHERING)), "sneaking at once, 39 and"
                        + " 40 ticks on, and sneaking 59 and 60 on, his key gave " + log)).thenSucceed();
    }

    /** By this road Hyōrinmaru came, over the ground his soul strikes him from; beaten, he yields his Bankai. */
    private static void yieldsHisBankai(GameTestHelper helper, Player soul, String road) {
        BankaiTrial.Trial trial = BankaiTrial.trial(soul.getUUID());
        helper.assertTrue(trial != null && trial.spirit() instanceof DragonSpirit, "by the " + road + " came " + trial);
        MaterialisedSpirit dragon = trial.spirit();
        // As the server asks of a blow: how far the eye is from the body's nearest point.
        double far = Math.sqrt(dragon.getBoundingBox().distanceToSqr(soul.getEyePosition()));
        soul.attack(dragon);
        helper.assertTrue(far < 3.0 && dragon.getY() - soul.getY() == DragonSpirit.LIFT
                        && RimeEffect.lay(dragon, 2, soul) == 0 && dragon.getHealth() < dragon.getMaxHealth()
                        && BankaiTrialTests.clock(dragon, "bossbar.bleach.hyorinmaru_spirit", BankaiTrial.boutSeconds()),
                "by the " + road + " he hangs at " + dragon.position() + " before " + soul.position() + ", " + far
                        + " from its eye, has " + dragon.getHealth() + " health and wears " + RimeEffect.of(dragon));
        dragon.hurt(helper.getLevel().damageSources().playerAttack(soul), 10_000.0F);
        Materialisation.upkeep(dragon);
        BankaiRecord record = BankaiTrialTests.record(soul);
        helper.assertTrue(record.achieved() && BankaiSpiritTests.gone(soul, dragon)
                && record.name().equals(BankaiLogic.nameOf(ZanpakutoTests.spirit(helper, ZanpakutoSpirits.HYORINMARU))
                        .orElseThrow()), "beaten by the " + road + ", he left " + record);
    }

    /**
     * Urahara sells his soul a Tenshintai, and by it, or past the slow road's gates, Hyōrinmaru himself comes out: a dragon a
     * block and a half off the ground, whom a blade swung from there reaches and hurts, and on whom no rime lies. Beaten by
     * either road he yields Daiguren Hyōrinmaru. Kills: a body on the ground, or out of a sword's reach; rime on him; the
     * doll kept from his soul; a bar with no name of its own.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void hisDragonIsFoughtFromTheGroundAndWon(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player toshiro = ZanpakutoTests.named(helper, ZanpakutoSpirits.HYORINMARU);
        Player sitter = ZanpakutoTests.named(helper, ZanpakutoSpirits.HYORINMARU);
        BankaiSpiritTests.stand(helper, toshiro, BankaiTrialTests.MIDDLE);
        BankaiSpiritTests.stand(helper, sitter, BankaiTrialTests.FLOOR);
        if (BankaiTrialTests.refusedOnPeaceful(helper, toshiro, now)) {
            return;
        }
        helper.assertTrue(UraharaCounter.waresFor(SoulLogic.get(toshiro), now, helper.getLevel())
                .contains(ModItems.TENSHINTAI.get()), "Urahara keeps his doll from Hyōrinmaru's soul");
        HihioZabimaruTests.clearingOnFailure(() -> SlowRoadTests.clear(toshiro, sitter), () -> {
            Tenshintai doll = TenshintaiTests.setDown(helper, toshiro, TenshintaiTests.DOLL);
            BankaiReleaseTests.released(helper, toshiro, ShikaiEvents.Result.RELEASED, "Hyōrinmaru's Shikai");
            TenshintaiTests.struck(helper, toshiro, doll);
            yieldsHisBankai(helper, toshiro, "doll");
            SlowRoadTests.pass(SoulLogic.get(sitter), SlowRoad.hoursTicks());
            sitter.setShiftKeyDown(true);
            sitter.setOnGround(true);
            SlowRoadTests.sit(sitter, now);
            yieldsHisBankai(helper, sitter, "slow road");
            SlowRoadTests.clear(toshiro, sitter);
        });
        helper.succeed();
    }

    /**
     * Under a roof five blocks up he has no room, as he hangs over the ground, nor over a layer of stone where he would hang,
     * and under a roof six up he has. Kills: room asked for his box on the ground alone, or where he hangs and not under it;
     * a dragon drawn out into a roof.
     */
    @GameTest(template = "field")
    public static void aLowRoofLeavesHimNoRoom(GameTestHelper helper) {
        Player toshiro = ZanpakutoTests.named(helper, ZanpakutoSpirits.HYORINMARU);
        BankaiSpiritTests.stand(helper, toshiro, BankaiTrialTests.MIDDLE);
        if (HollowPlayerTests.peaceful(helper)) {
            helper.succeed();
            return;
        }
        List<Materialisation.Call> calls = new ArrayList<>();
        for (int stone : new int[] {7, 2, 8}) {
            for (int cell = 0; cell < 13 * 13; cell++) {
                for (int y : new int[] {2, 7, 8}) {
                    helper.setBlock(2 + cell % 13, y, 2 + cell / 13, y == stone ? Blocks.STONE : Blocks.AIR);
                }
            }
            calls.add(Materialisation.callOut(toshiro));
        }
        MaterialisedSpirit dragon = Materialisation.of(toshiro.getUUID());
        boolean clear = dragon != null && helper.getLevel().noCollision(dragon);
        if (dragon != null) {
            Materialisation.sendHome(dragon);
        }
        helper.assertTrue(calls.equals(List.of(Materialisation.Call.NO_ROOM, Materialisation.Call.NO_ROOM,
                Materialisation.Call.CALLED)) && clear, "under a roof five blocks up, over a layer of stone and under a"
                + " roof six up he came to " + calls + ", and was clear of it: " + clear);
        helper.succeed();
    }

    /**
     * Left to himself he comes on through the air, still a block and a half over his wielder's feet, and his bites lay a coat
     * each. In all three his wielder has two thirds of its pace, but is not held, and strikes him. His dragon then harms his
     * wielder, and neither harms nor chills the husk within its burst. Kills: a dragon that sinks, walks, or never bites; a
     * hold by a spirit's cold; an ice dragon that strikes whoever is by.
     */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void hisColdSlowsHisWielderAndHoldsNobody(GameTestHelper helper) {
        if (HollowPlayerTests.peaceful(helper)) {
            helper.succeed();
            return;
        }
        ServerPlayer toshiro = BankaiReleaseTests.joined(helper, ZanpakutoSpirits.HYORINMARU, BankaiTrialTests.MIDDLE);
        toshiro.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000.0);
        toshiro.setHealth(1_000.0F);
        Husk by = MenosTests.husk(helper, 9, 8);
        DragonSpirit[] his = new DragonSpirit[1];
        double[] pace = new double[1];
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, toshiro.tickCount > 61, "newly come"))
                .thenExecute(() -> {
            pace[0] = toshiro.getAttributeValue(Attributes.MOVEMENT_SPEED);
            his[0] = (DragonSpirit) BankaiSpiritTests.drawOut(helper, toshiro);
        }).thenWaitUntil(() -> helper.assertTrue(RimeEffect.of(toshiro) == RimeEffect.MOST, "in "
                + RimeEffect.of(toshiro) + " coats, he at " + his[0].position())).thenExecute(() -> {
            double over = his[0].getY() - toshiro.getY();
            double left = toshiro.getAttributeValue(Attributes.MOVEMENT_SPEED) / pace[0];
            float whole = his[0].getHealth();
            toshiro.attack(his[0]);
            helper.assertTrue(Math.abs(over - DragonSpirit.LIFT) < 0.3 && Math.abs(left - 0.64) < 0.001
                    && held(toshiro) == 0 && his[0].getHealth() < whole, "he hangs " + over + " up, his wielder keeps "
                    + left + " of its pace, is held for " + held(toshiro) + ", and left him " + his[0].getHealth() + " of "
                    + whole);
            his[0].setNoAi(true);
            toshiro.setHealth(1_000.0F);
            toshiro.invulnerableTime = 0;
            by.setHealth(by.getMaxHealth()); // The blow's sweep may have met it.
            by.invulnerableTime = 0;
            his[0].looseAt(helper.getLevel(), toshiro.getBoundingBox().getCenter());
        }).thenExecuteAfter(12, () -> helper.assertTrue(toshiro.getHealth() < 1_000.0F && held(toshiro) == 0
                && by.getHealth() == by.getMaxHealth() && RimeEffect.of(by) == 0, "his dragon left his wielder "
                + toshiro.getHealth() + ", held for " + held(toshiro) + ", and a husk by " + by.getHealth() + " and "
                + RimeEffect.of(by) + " coats")).thenExecute(() -> Materialisation.sendHome(his[0])).thenSucceed();
    }
}
