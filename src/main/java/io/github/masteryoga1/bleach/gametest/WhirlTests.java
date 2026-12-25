package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Nejibana in a soul's hands. What the two arts share with Aaroniero's, {@link AaronieroTests} asks. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class WhirlTests {
    private WhirlTests() {
    }

    /** A mock so far along the floor, looking level to the east, this spirit's blade released. */
    private static Player wielder(GameTestHelper helper, ResourceKey<ZanpakutoSpirit> spirit, double x) {
        Player kaien = ZanpakutoTests.named(helper, spirit);
        BankaiSpiritTests.stand(helper, kaien, new Vec3(x, 2.0, 8.0));
        GrimmjowKitTests.face(kaien, -90.0F);
        BankaiReleaseTests.released(helper, kaien, ShikaiEvents.Result.RELEASED, "his Shikai");
        return kaien;
    }

    /** A still husk here with no armour and 100 health. */
    private static Husk husk(GameTestHelper helper, double x, double z) {
        Husk foe = MenosTests.husk(helper, 8, 8);
        foe.setPos(helper.absoluteVec(new Vec3(x, 2.0, z)));
        foe.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
        foe.setHealth(100.0F);
        return foe;
    }

    /** The key's answer to this soul, whole, as it goes down; it sneaks as said then, and the other way once it is down. */
    private static GatherResult press(Player kaien, boolean sneaks) {
        SoulLogic.get(kaien).setReiryoku(SoulLogic.get(kaien).maxReiryoku());
        kaien.setShiftKeyDown(sneaks);
        GatherResult result = ShikaiEvents.gather(kaien);
        kaien.setShiftKeyDown(!sneaks);
        return result;
    }

    /** What this husk has lost, in tenths. It is whole after it, and can be hurt again at once. */
    private static int lost(Husk foe) {
        int lost = Math.round(1000.0F - 10.0F * foe.getHealth());
        foe.setHealth(100.0F);
        foe.invulnerableTime = 0;
        return lost;
    }

    /** Lets the key go: what that cost him, in tenths, and what each of these lost. */
    private static List<Integer> letGo(Player kaien, List<Husk> foes) {
        ShikaiEvents.fire(kaien);
        SoulData data = SoulLogic.get(kaien);
        return Stream.concat(Stream.of(Math.round(10.0F * (data.maxReiryoku() - data.reiryoku()))),
                foes.stream().map(WhirlTests::lost)).toList();
    }

    /**
     * Husks 3, 5 and 6.6 blocks ahead, 4 to his side and 5 behind. Let go on the 12th tick the wave takes the first two, and
     * throws them; from water the third as well. Sneaking as the key went down, and not after, he thrusts on the 20th into
     * the first alone. A tick sooner either comes to nothing, for nothing, and he can press again at once. Kills: a full
     * ring, or half of one; both in line; a tick off; another price or harm, or reach of the wave, wet or dry; a sneak read as
     * the key comes up; no wait after a wave, or one after none.
     */
    @GameTest(template = "field")
    public static void theWaveAndTheThrustAreHisToo(GameTestHelper helper) {
        List<Husk> foes = List.of(husk(helper, 9.5, 8.0), husk(helper, 11.5, 8.0), husk(helper, 13.1, 8.0),
                husk(helper, 7.0, 12.0), husk(helper, 1.5, 8.0));
        List<Player> souls = Stream.generate(() -> wielder(helper, ZanpakutoSpirits.NEJIBANA, 6.5)).limit(5).toList();
        Player waves = souls.get(0), wet = souls.get(1), sneaks = souls.get(2), early = souls.get(3), hasty = souls.get(4);
        List<Object> log = new ArrayList<>(List.of(press(waves, false), press(wet, false), press(sneaks, true)));
        helper.startSequence().thenExecuteAfter(1, () -> log.addAll(List.of(press(early, false), press(hasty, true))))
                .thenExecuteAfter(11, () -> {
                    log.addAll(List.of(letGo(early, foes), press(early, false), letGo(waves, foes), press(waves, false)));
                    Vec3 thrown = foes.get(1).getDeltaMovement();
                    helper.assertTrue(thrown.distanceTo(new Vec3(0.8, 0.5, 0.0)) < 0.05, "a husk was thrown " + thrown);
                    helper.setBlock(6, 2, 8, Blocks.WATER);
                    wet.baseTick();
                    log.add(letGo(wet, foes));
                    helper.setBlock(6, 2, 8, Blocks.AIR);
                })
                .thenExecuteAfter(8, () -> {
                    log.addAll(List.of(letGo(hasty, foes), letGo(sneaks, foes)));
                    GatherResult yes = GatherResult.GATHERING;
                    List<Integer> none = List.of(0, 0, 0, 0, 0, 0);
                    helper.assertTrue(log.equals(List.of(yes, yes, yes, yes, yes, none, yes, List.of(408, 130, 130, 0, 0, 0),
                            GatherResult.COOLDOWN, List.of(408, 130, 130, 130, 0, 0), none, List.of(510, 235, 0, 0, 0, 0))),
                            "the key gave " + log);
                })
                .thenSucceed();
    }

    /** What a full blow of 10 by this soul takes from the husk, from so far west of its middle and so far over its feet. */
    private static int blow(Player soul, Husk foe, double west, double over) {
        soul.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1024.0);
        soul.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(10.0);
        soul.setPos(foe.position().add(-west, over, 0.0));
        soul.attack(foe);
        return lost(foe);
    }

    /**
     * Whole at 4 blocks and just past 2 from his middle to the husk's box, 0.6 just within, at 1.5, and on one below him
     * whose head is over 2 from his eyes. One beside it that his sweep takes, near him, loses its whole 1. A sealed
     * Nejibana, and another's Shikai, are whole at 1.5. Kills: no near half; one asked of his eyes or its middle; one that
     * cuts sweeps, a sealed blade or any Shikai.
     */
    @GameTest(template = "field")
    public static void theTridentIsBestAtItsEnd(GameTestHelper helper) {
        Husk foe = husk(helper, 9.5, 8.0), beside = husk(helper, 8.9, 8.9);
        Player kaien = wielder(helper, ZanpakutoSpirits.NEJIBANA, 3.5);
        List<Integer> log = List.of(blow(kaien, foe, 2.35, 0.0), lost(beside), blow(kaien, foe, 4.0, 0.0),
                blow(kaien, foe, 2.25, 0.0), blow(kaien, foe, 1.5, 0.0), blow(kaien, foe, 0.7, 2.4),
                blow(ZanpakutoTests.named(helper, ZanpakutoSpirits.NEJIBANA), foe, 1.5, 0.0),
                blow(wielder(helper, ZanpakutoSpirits.HYORINMARU, 3.5), foe, 1.5, 0.0));
        helper.assertTrue(log.equals(List.of(100, 10, 100, 60, 60, 60, 100, 100)), "his blows took " + log);
        helper.succeed();
    }

    /**
     * A joined soul is pushed along the ground, by 0.8 and not up, and not at all with a wall close behind it. Kills: the
     * throw a creature gets; the nudge of a blow, which asks after no edge, left on top of the push or in its place.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aSoulIsWashedOnlyWhereThereIsGround(GameTestHelper helper) {
        ServerPlayer soul = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false);
        BankaiSpiritTests.stand(helper, soul, new Vec3(7.5, 2.0, 8.0));
        List<Player> two = Stream.generate(() -> wielder(helper, ZanpakutoSpirits.NEJIBANA, 3.5)).limit(2).toList();
        two.forEach(each -> press(each, false));
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, soul.tickCount > 61, "newly joined"))
                .thenExecute(() -> {
                    boolean pvp = helper.getLevel().getServer().isPvpAllowed();
                    helper.getLevel().getServer().setPvpAllowed(true);
                    try {
                        for (Player each : two) {
                            soul.setHealth(20.0F);
                            soul.invulnerableTime = 0;
                            soul.setDeltaMovement(Vec3.ZERO);
                            letGo(each, List.of());
                            Vec3 pushed = soul.getDeltaMovement(), due = new Vec3(each == two.get(0) ? 0.8 : 0.0, 0.0, 0.0);
                            helper.assertTrue(soul.getHealth() < 20.0F && pushed.distanceTo(due) < 0.05,
                                    "at " + soul.getHealth() + " health it was pushed " + pushed + ", not " + due);
                            helper.setBlock(9, 2, 8, Blocks.STONE);
                        }
                    } finally {
                        helper.getLevel().getServer().setPvpAllowed(pvp);
                    }
                })
                .thenSucceed();
    }
}
