package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.RimeEffect;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the coats of rime that Hyōrinmaru's blows lay on husks, which tick and never move. */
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
     * Nether none. A blow on a raised shield lays none, and the same blow past it one. The Technique key has nothing for him
     * yet. Kills: the ratio left out, or a body it leaves with none; three made one by a weaker hand; a cold place not asked,
     * or the Nether; a coat before the harm.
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
        helper.assertTrue(worn.equals(List.of(2, 1, 3, 3, 2, 2, 2, 0)) && ShikaiEvents.gather(toshiro)
                == ShikaiEvents.GatherResult.NO_TECHNIQUE, "a stronger soul and one far stronger, a husk and then by a weaker"
                + " hand, one in water, in snow, on snow and in the Nether wear " + worn + ", or his key has an art");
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
}
