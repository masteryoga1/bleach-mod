package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CascadaGoal;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Harribel;
import io.github.masteryoga1.bleach.entity.HirviendoGoal;
import io.github.masteryoga1.bleach.entity.OlaAzulGoal;
import io.github.masteryoga1.bleach.entity.TiburonWater;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for whom Harribel lets go. Each has a batch of its own, as a soul stands in both and in one she hunts. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HarribelMercyTests extends NamedEspadaSupport {
    private HarribelMercyTests() {
    }

    /** How often she has said this line of hers to this joined soul. */
    private static long told(Harribel her, ServerPlayer soul, String line) {
        return said(TestPlayers.chat(soul), her.line(line));
    }

    /** Whether this one's blow, past any soul's health, leaves a whole soul its last heart; else its totem goes instead. */
    private static boolean spares(GameTestHelper helper, LivingEntity striker, ServerPlayer soul) {
        soul.setHealth(soul.getMaxHealth());
        soul.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        soul.invulnerableTime = 0;
        boolean landed = soul.hurt(soul.damageSources().mobAttack(striker), 1.0E6F);
        boolean spared = soul.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
        helper.assertTrue(landed && soul.getHealth() == (spared ? 2.0F : 1.0F), "struck: " + landed + ", its totem kept: "
                + spared + ", it has " + soul.getHealth() + " health");
        return spared;
    }

    /**
     * Test HL1. Field, 62 ticks. A blow of hers that would not fell a soul spares nobody. Her cut would, and leaves it one
     * heart: her pose, her goal, her target and who struck her last are gone, her back is to it, and she says so once.
     * Released, her drops go through it to a husk; by the husk it stands in her pools as they burst, and before her wall, and
     * is whole. It strikes her, and is told once, not challenged again; her next blow fells it. Another body of hers spares
     * it by her wall, which lays no pool. At home one is let be till it has left her ground and come back. Kills: a mercy at
     * any blow, twice, or without an end; a pose the cut leaves; an art that asks nobody; a wall that goes on; a challenge
     * anew; a mercy kept for all her bodies.
     */
    @GameTest(template = "field", batch = "harribel_mercy", timeoutTicks = 200)
    public static void sheSparesEachSoulOnce(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 2, 2);
        Harribel next = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 2, 2, 2);
        LivingEntity foe = MenosTests.husk(helper, 8, 14);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, next, foe));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 8.5, 5.5);
        helper.startSequence()
                .thenWaitUntil(() -> GateTests.patiently(helper, soul.tickCount > 61, "newly joined, it cannot be hurt yet"))
                .thenExecute(() -> {
                    her.challenge(List.of(soul));
                    helper.assertTrue(strike(her, soul, 5.0F) && soul.hurt(soul.damageSources().mobAttack(her), 5.0F)
                            && soul.getHealth() > 2.0F && told(her, soul, "mercy") == 0, "a lesser blow spared it");
                    WrappedGoal ola = NnoitraTests.goal(her, OlaAzulGoal.class);
                    soul.setHealth(3.0F);
                    soul.invulnerableTime = 0;
                    her.setTarget(soul);
                    her.setAct(Harribel.LIT);
                    ola.start();
                    IntStream.range(0, 14).forEach(i -> ola.tick());
                    double facing = her.getViewVector(1.0F).dot(soul.position().subtract(her.position()).normalize());
                    helper.assertTrue(soul.getHealth() == 2.0F && her.act() == Harribel.EMPTY && !ola.isRunning()
                            && her.getTarget() == null && her.getLastHurtByMob() == null && facing < -0.99
                            && told(her, soul, "mercy") == 1, "it has " + soul.getHealth() + ", and she does " + her.act()
                            + " at " + her.getTarget() + ", facing it by " + facing);
                    helper.assertTrue(!her.hunts(soul) && !CeroBeam.mayStrike(her, soul), "she does not let it be");
                    her.setLastHurtByMob(soul);
                    helper.assertFalse(her.canAttack(soul), "her target goals would go back to it");
                    her.challenge(List.of(soul));
                    leavesAlone(helper, her, foe, soul);
                    helper.assertTrue(strike(her, soul, 5.0F) && her.hunts(soul), "it struck her, and she lets it be");
                    her.challenge(List.of(soul));
                    helper.assertTrue(!spares(helper, her, soul) && told(her, soul, "again") == 1
                            && told(her, soul, "mercy") == 1 && told(her, soul, "challenge") == 1,
                            "she spared it twice, or told it " + TestPlayers.chat(soul));
                    wallSpares(helper, next, soul);
                    comesBack(helper);
                }).thenSucceed();
    }

    /** Has her throw, boil and bring down her water at this foe, the soul before it, then by it: only the foe is hurt. */
    private static void leavesAlone(GameTestHelper helper, Harribel her, LivingEntity foe, ServerPlayer soul) {
        her.release(0);
        her.setTarget(foe);
        her.setLastHurtByMob(null);
        HarribelArtsTests.stand(soul, her.position(), 0.0, 0.0, 6.0);
        helper.assertTrue(HarribelArtsTests.volley(helper, her, foe, turn -> { }).equals(List.of(16, 26, 36)),
                "her drops did not go through whom she spared");
        for (Class<? extends Goal> art : List.of(HirviendoGoal.class, CascadaGoal.class)) {
            HarribelArtsTests.stand(foe, foe.position(), 0.0, 0.0, 0.0);
            HarribelArtsTests.stand(soul, foe.position(), 0.3, 0.0, 0.0);
            Goal water = HarribelArtsTests.art(her, art);
            water.start();
            IntStream.range(0, 81).forEach(i -> water.tick());
            helper.assertTrue(foe.getHealth() < foe.getMaxHealth() && soul.getHealth() == soul.getMaxHealth(), art
                    + " left her foe " + foe.getHealth() + ", and whom she spared " + soul.getHealth());
        }
    }

    /** This body of hers spares the soul by her wall, as its front comes to where the pools would lie: none is laid. */
    private static void wallSpares(GameTestHelper helper, Harribel next, ServerPlayer soul) {
        next.release(0);
        next.setTarget(soul);
        HarribelArtsTests.stand(soul, next.position(), 0.0, 0.0, 6.0);
        WrappedGoal wall = NnoitraTests.goal(next, CascadaGoal.class);
        wall.start();
        KidoTests.withConfig(BleachConfig.HARRIBEL_CASCADA_DAMAGE, 200.0,
                () -> IntStream.range(0, 81).forEach(i -> wall.tick()));
        helper.assertTrue(soul.getHealth() == 2.0F && next.act() == Harribel.EMPTY && TiburonWater.of(next).isEmpty(),
                "her wall left it " + soul.getHealth() + ", and her pools are " + TiburonWater.of(next));
    }

    /** At her post, one she has spared she lets be there, silent, and hunts and challenges once it has gone and come back. */
    private static void comesBack(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper);
        Vec3 on = Harribel.ROW.ground().post().add(3.0, 0.0, 0.0);
        Harribel home = QuincyTests.still(ModEntities.HARRIBEL.get().create(hueco));
        home.moveTo(Harribel.ROW.ground().post());
        home.setUp(ArrancarRank.NONE, hueco.getRandom(), ArrancarNpc.NEVER);
        List<Component> told = new ArrayList<>();
        Player walker = soul(hueco, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, on, told);
        helper.assertTrue(home.hunts(walker) && walker.hurt(walker.damageSources().mobAttack(home), FELLING)
                && walker.getHealth() == 2.0F, "at home she did not spare it: it has " + walker.getHealth());
        home.challenge(List.of(walker));
        helper.assertTrue(!home.hunts(walker) && said(told, home.line("challenge")) == 0, "it is hunted there");
        walker.moveTo(on.add(100.0, 0.0, 0.0));
        home.challenge(List.of(walker));
        walker.moveTo(on);
        home.challenge(List.of(walker));
        helper.assertTrue(home.hunts(walker) && said(told, home.line("challenge")) == 1
                && said(told, home.line("mercy")) == 1, "back there it is not hunted, or was told " + told);
    }

    /**
     * Test HL2. Field, some 170 ticks. Rooted, two souls within one cut of hers, she hunts the nearer by her own goals. She
     * spares it, and is lit: for 100 ticks it is never her target nor struck, and the other is. Another's hand that fells the
     * other is not held back, nor hers with the setting off, and she has a mercy for it still. Kills: a mercy that drops her
     * target alone; a cut that asks nobody; a mercy for whoever strikes, or for one soul in all; the setting unread.
     */
    @GameTest(template = "field", batch = "harribel_turns", timeoutTicks = 500)
    public static void sheTurnsToTheOther(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 2, 8);
        LivingEntity husk = MenosTests.husk(helper, 2, 2);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, husk));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 8.5, 10.5);
        ServerPlayer other = joined(helper, GameType.SURVIVAL, 10.0, 11.0);
        other.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000.0);
        her.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1_000, 9));
        helper.startSequence()
                .thenWaitUntil(() -> GateTests.patiently(helper, soul.tickCount > 61 && other.tickCount > 61, "newly joined"))
                .thenExecute(() -> her.setNoAi(false))
                .thenWaitUntil(() -> helper.assertTrue(her.getTarget() == soul, "she hunts " + her.getTarget()))
                .thenExecute(() -> {
                    other.setHealth(1_000.0F);
                    helper.assertTrue(spares(helper, her, soul) && her.getTarget() == null, "she did not spare the nearer");
                    her.setAct(Harribel.LIT);
                }).thenExecuteFor(100, () -> helper.assertTrue(her.getTarget() != soul && soul.getHealth() >= 2.0F,
                        "she hunts " + her.getTarget() + ", and whom she spared has " + soul.getHealth()))
                .thenWaitUntil(() -> helper.assertTrue(other.getLastHurtByMob() == her, "she left the other alone too"))
                .thenExecute(() -> {
                    her.setNoAi(true);
                    helper.assertTrue(!spares(helper, husk, other), "another's hand was held back");
                    KidoTests.withConfig(BleachConfig.HARRIBEL_MERCY, false,
                            () -> helper.assertTrue(!spares(helper, her, other), "with the setting off she spared one"));
                    helper.assertTrue(told(her, other, "mercy") == 0 && spares(helper, her, other)
                            && told(her, other, "mercy") == 1, "she had no mercy left for the other");
                }).thenSucceed();
    }
}
