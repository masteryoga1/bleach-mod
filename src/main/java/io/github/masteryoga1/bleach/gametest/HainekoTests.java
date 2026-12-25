package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.Cloud;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Haineko's ash, moved as Senbonzakura's petals are in theirs. Harm and costs are in tenths. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HainekoTests {
    private HainekoTests() {
    }

    /** This soul, or a mock for null, 4 blocks west of the husk with its eyes on its middle, and the ash just out. */
    private static Player sends(GameTestHelper helper, ServerPlayer joined, Husk foe) {
        Player rangiku = joined != null ? joined : ZanpakutoTests.named(helper, ZanpakutoSpirits.HAINEKO);
        rangiku.teleportTo(foe.getX() - 4.0, foe.getY(), foe.getZ());
        QuincyArtsTests.face(rangiku, foe.getBoundingBox().getCenter());
        BankaiReleaseTests.released(helper, rangiku, ShikaiEvents.Result.RELEASED, "Haineko's Shikai");
        helper.assertTrue(ShikaiEvents.gather(rangiku) == GatherResult.GATHERING, "no ash left Haineko's hilt");
        return rangiku;
    }

    /**
     * What this husk has lost by the 7th tick after the key is let go, and on the 8th, to ash held for so many ticks, with
     * this done at the end of the {@code at}th in all, or not for 0. The wait has then run for {@code ago} ticks.
     */
    private static List<Integer> cut(GameTestHelper helper, Player rangiku, Husk foe, int held, int ago, int at,
                                     Consumer<Player> then) {
        Vec3 home = foe.position();
        foe.baseTick(); // Reads whether it is in water, here and once it has moved.
        List<Integer> lost = new ArrayList<>();
        for (int tick = 1; tick <= held + 8; tick++) {
            if (tick == held + 1) {
                ShikaiEvents.fire(rangiku);
            }
            ShikaiEvents.tickArt(helper.getLevel(), rangiku, SoulLogic.get(rangiku), helper.getLevel().getGameTime()
                    + (tick <= held ? tick : tick - held - 8 - ago));
            if (tick == at) {
                then.accept(rangiku);
                foe.baseTick();
            }
            if (tick >= held + 7) {
                lost.add(WhirlTests.lost(foe));
            }
        }
        foe.setPos(home); // For the next.
        return lost;
    }

    /**
     * The ash comes to a husk 4 blocks off on its 13th tick, is about its middle by the 23rd, and dusts it each half second
     * from the first, for no harm. Let go, 7 ticks later it has done none, and on the 8th 0.3 for each of three dustings at
     * most. It costs 3% a second, and 6% more if anybody is dusted, and can go out again after 60 ticks and not 59. Sealed
     * or bound by the 8th he cuts nobody, and one close beside him never. Kills: harm as it drifts; another speed, count,
     * cap, share, price or wait; a drag; no ring; a cut a tick off, on all in reach, or without the blade.
     */
    @GameTest(template = "field")
    public static void ashDoesNothingUntilTheFlick(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 5.5, 8.5), near = WhirlTests.husk(helper, 2.5, 9.5);
        List<List<Integer>> log = new ArrayList<>();
        for (int held : new int[]{12, 13, 23, 33, 63}) {
            Player rangiku = sends(helper, null, foe);
            SoulData data = SoulLogic.get(rangiku);
            float full = data.reiryoku();
            List<Integer> row = new ArrayList<>();
            row.addAll(cut(helper, rangiku, foe, held, held == 13 ? 59 : 60, held, each -> row.add((int) Math.round(10.0
                    * Cloud.placeOf(data).distanceTo(foe.getBoundingBox().getCenter())))));
            row.add(Math.round(10.0F * (full - data.reiryoku())));
            row.add(ShikaiEvents.gather(rangiku) == GatherResult.GATHERING ? 1 : 0);
            log.add(row);
        }
        log.add(cut(helper, sends(helper, null, foe), foe, 33, 60, 40,
                each -> ShikaiEvents.forceSeal(each, SoulLogic.get(each), null)));
        log.add(cut(helper, sends(helper, null, foe), foe, 33, 60, 40,
                each -> each.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100))));
        helper.assertTrue(log.equals(List.of(List.of(16, 0, 0, 92, 1), List.of(14, 0, 78, 405, 0), List.of(0, 0, 156, 482, 1),
                List.of(0, 0, 235, 558, 1), List.of(0, 0, 235, 788, 1), List.of(0, 0), List.of(0, 0)))
                && WhirlTests.lost(near) == 0, "how far off, harm by 7 ticks, on the 8th, cost, and if it can again: " + log);
        helper.succeed();
    }

    /**
     * One dusting falls off after 160 ticks. Three are washed off by the 20th tick in water and not the 19th, those before
     * the cut among them, and so are two in ash that still drifts there, with no third; in water all along there is no
     * second. A stone before his eyes keeps the cut off, though the ash is all about the husk, and so do 24.1 blocks and not
     * 23.9; a shield raised to him does not. Kills: dust that lasts another time; no washing, or one a tick off, or put off
     * by ash about it; more on a wet body; no line, or one from the ash; another reach; a cut from where he stands.
     */
    @GameTest(template = "field", skyAccess = true)
    public static void theDustedCanStillGetAway(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 5.5, 8.5), guarded = WhirlTests.husk(helper, 5.5, 3.5);
        GrimmjowKitTests.face(guarded, 90.0F);
        guarded.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        guarded.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            List<Integer> log = new ArrayList<>();
            // How long it is held, when the husk steps aside, how far, and where there is water then, at first nowhere near.
            for (int[] row : new int[][]{{164, 13, 5, 1}, {165, 13, 5, 1}, {44, 33, 5, 13}, {45, 33, 5, 13}, {35, 24, 0, 8},
                    {36, 24, 0, 8}, {23, 1, 0, 8}}) {
                log.add(cut(helper, sends(helper, null, foe), foe, row[0], 60, row[1], each -> {
                    foe.setPos(foe.position().add(0.0, 0.0, row[2]));
                    helper.setBlock(5, 2, row[3], Blocks.WATER);
                }).getLast());
                helper.setBlock(5, 2, row[3], Blocks.AIR);
            }
            log.add(cut(helper, sends(helper, null, foe), foe, 33, 60, 33,
                    each -> helper.setBlock(3, 3, 8, Blocks.STONE)).getLast());
            helper.setBlock(3, 3, 8, Blocks.AIR);
            for (double off : new double[]{23.9, 24.1}) { // From his eyes straight down to the top of its head.
                log.add(cut(helper, sends(helper, null, foe), foe, 33, 60, 33, each -> each.setPos(foe.position().add(0.0,
                        off + foe.getBbHeight() - each.getEyeHeight(), 0.0))).getLast());
            }
            log.add(cut(helper, sends(helper, null, guarded), guarded, 33, 60, 0, null).getLast());
            helper.assertTrue(guarded.isBlocking() && log.equals(List.of(78, 0, 235, 0, 156, 0, 78, 0, 235, 0, 235)), "each"
                    + " row, then behind stone, 23.9 and 24.1 off and shielded: " + log);
            helper.succeed();
        });
    }

    /**
     * A soul is told as each of the three settles on it, and of no fourth. Another's Getsuga Tenshō through the ash scatters
     * it, and the key let go then costs and cuts nothing. Kills: no word, or one at each window; ash no blast scatters.
     */
    @GameTest(template = "field")
    public static void theDustedAreToldAndABlastFreesThem(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 5.5, 8.5);
        ServerPlayer soul = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false);
        BankaiSpiritTests.stand(helper, soul, new Vec3(5.5, 2.0, 9.5));
        cut(helper, sends(helper, null, foe), foe, 43, 60, 0, null);
        String word = "message.bleach.ash";
        List<Component> told = IntStream.rangeClosed(1, 3).mapToObj(dustings -> (Component) Component.translatable(word,
                dustings, 3).withStyle(ChatFormatting.GRAY)).toList();
        List<Component> heard = TestPlayers.actionBar(soul).stream().filter(line -> line.toString().contains(word)).toList();
        helper.assertTrue(heard.equals(told) && Language.getInstance().has(word), "of four windows it was told " + heard);
        ServerPlayer rangiku = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false);
        rangiku.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        SoulData data = SoulLogic.get(rangiku);
        ZanpakutoEvents.learnName(rangiku, data, ZanpakutoSpirits.HAINEKO.location(),
                ZanpakutoTests.spirit(helper, ZanpakutoSpirits.HAINEKO), rangiku.getMainHandItem());
        List<Float> log = new ArrayList<>();
        List<Integer> lost = cut(helper, sends(helper, rangiku, foe), foe, 33, 60, 33, each -> {
            log.add(data.reiryoku());
            log.add((float) SenbonzakuraTests.blown(helper, data, ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU),
                    0.0, -8.0, 1.0F, 20.0F));
            WhirlTests.lost(foe); // What the crescent did to it.
        });
        helper.assertTrue(log.get(1) > 0.0F && lost.equals(List.of(0, 0)) && data.reiryoku() == log.get(0), "scattered on"
                + " tick " + log.get(1) + " of the crescent, it cut " + lost + " for " + (log.get(0) - data.reiryoku()));
        helper.succeed();
    }
}
