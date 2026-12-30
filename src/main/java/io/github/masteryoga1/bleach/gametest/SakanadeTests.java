package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.HollowEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.Nature;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Sakanade, whose wielder is a mock with its ticks given it one by one, and for its inverted world. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SakanadeTests {
    private SakanadeTests() {
    }

    /** The ticks each of these has yet to spend in the inverted world. */
    private static List<Integer> turned(List<? extends LivingEntity> bodies) {
        return bodies.stream().map(each -> each.hasEffect(ModEffects.INVERTED)
                ? each.getEffect(ModEffects.INVERTED).getDuration() : 0).toList();
    }

    private static <T extends LivingEntity> T turn(T body) {
        body.addEffect(new MobEffectInstance(ModEffects.INVERTED, 200, 0, false, false, false));
        return body;
    }

    /**
     * It spins, for 8%, and whoever is near smells it, before him and behind, the nearer the sooner, and unhurt; nobody
     * further off does, nor behind a wall. Whoever has just been in the inverted world does not go in again. Kills: a scent
     * that is everywhere at once; one that goes through stone; one that keeps a body in there for ever.
     */
    @GameTest(template = "field")
    public static void whoSmellsItIsTurnedRound(GameTestHelper helper) {
        for (int y = 2; y < 6; y++) {
            for (int z = 2; z < 5; z++) {
                helper.setBlock(5, y, z, Blocks.STONE);
            }
        }
        List<Husk> foes = List.of(WhirlTests.husk(helper, 6.5, 8.0), WhirlTests.husk(helper, 5.0, 14.0),
                WhirlTests.husk(helper, 5.5, 1.5), WhirlTests.husk(helper, 14.5, 8.0));
        Player shinji = WhirlTests.wielder(helper, ZanpakutoSpirits.SAKANADE, 5.0);
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(shinji, true).getFirst(), KazeshiniTests.press(shinji, false),
                turned(foes), KazeshiniTests.run(helper, shinji, 0, 5, foes), turned(foes)));
        log.addAll(List.of(KazeshiniTests.run(helper, shinji, 6, 40, foes), turned(foes),
                KazeshiniTests.press(shinji, false).getFirst()));
        foes.forEach(LivingEntity::removeAllEffects);
        ShikaiEvents.forgetWaits(SoulLogic.get(shinji));
        KazeshiniTests.press(shinji, false);
        KazeshiniTests.run(helper, shinji, 0, 40, foes);
        log.add(turned(foes));
        List<Integer> none = List.of(0, 0, 0, 0);
        helper.assertTrue(log.equals(List.of(GatherResult.UNTURNED, List.of(GatherResult.GATHERING, 408), none, List.of(),
                List.of(120, 0, 0, 0), List.of(), List.of(120, 120, 0, 0), GatherResult.COOLDOWN, none)), "the scent gave " + log);
        helper.succeed();
    }

    /**
     * Sneaking, for 7%, he cuts all who are in there, before him and behind, a raised shield or no, and nobody who is not.
     * A shield keeps off what comes from behind in there, and nothing from before. Kills: a cut for whoever is near; one that a shield held as it should be stops; no wait.
     */
    @GameTest(template = "field")
    public static void heCutsWhoIsInThere(GameTestHelper helper) {
        List<Husk> foes = List.of(turn(WhirlTests.husk(helper, 13.0, 8.0)), WhirlTests.husk(helper, 9.0, 11.0),
                turn(WhirlTests.husk(helper, 3.0, 6.0)));
        foes.getFirst().setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        foes.getFirst().startUsingItem(InteractionHand.OFF_HAND);
        Player shinji = WhirlTests.wielder(helper, ZanpakutoSpirits.SAKANADE, 6.0);
        helper.runAfterDelay(8, () -> {
            foes.getFirst().startUsingItem(InteractionHand.OFF_HAND);
            Vec3 at = foes.getFirst().position(), look = Vec3.directionFromRotation(0.0F, foes.getFirst().getYHeadRot());
            List<Object> log = new ArrayList<>();
            // As a shield is: one blow from before him, and one from behind.
            for (Vec3 from : List.of(at.add(look), at.subtract(look))) {
                foes.getFirst().hurt(new DamageSource(helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(DamageTypes.MOB_ATTACK), from), 4.0F);
                log.add(WhirlTests.lost(foes.getFirst()));
            }
            log.addAll(List.of(KazeshiniTests.press(shinji, true), foes.stream().map(WhirlTests::lost).toList(),
                    KazeshiniTests.press(shinji, true).getFirst(), KazeshiniTests.press(shinji, false).getFirst()));
            helper.assertTrue(log.equals(List.of(40, 0, List.of(GatherResult.GATHERING, 357), List.of(156, 0, 156), GatherResult.COOLDOWN,
                    GatherResult.GATHERING)), "the cut gave " + log);
            helper.succeed();
        });
    }

    /**
     * In there a creature's blow at who is before it falls on who is behind it, and on nobody if nobody is; its arrow and its
     * Cero go backwards; and it walks away from where it means to go. Kills: a blow that lands on both, or that is turned
     * round again and again; any of these for one who is not in there.
     */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void inThereBeforeIsBehind(GameTestHelper helper) {
        Husk him = WhirlTests.husk(helper, 8.0, 8.0);
        List<Husk> about = List.of(WhirlTests.husk(helper, 9.5, 8.0), WhirlTests.husk(helper, 6.5, 8.0),
                WhirlTests.husk(helper, 8.0, 9.5));
        List<Object> log = new ArrayList<>();
        Vec3 east = new Vec3(1.0, 0.0, 0.0);
        for (boolean in : new boolean[] {false, true}) {
            if (in) {
                turn(him);
            }
            about.getFirst().hurt(him.damageSources().mobAttack(him), 5.0F);
            log.add(about.stream().map(WhirlTests::lost).toList());
            Arrow arrow = new Arrow(helper.getLevel(), him, new ItemStack(Items.ARROW), null);
            arrow.setDeltaMovement(east);
            helper.getLevel().addFreshEntity(arrow);
            log.add(Math.round(arrow.getDeltaMovement().x));
            arrow.discard();
            CeroBeam.fire(helper.getLevel(), him, null, him.getEyePosition(), east,
                    new CeroBeam.Spec(3.0F, 6.0, 0.3F, 0.0F, 0.0F, 0, 0.0F, 0, 1, 0, false));
            log.add(about.stream().map(WhirlTests::lost).toList());
        }
        about.get(1).discard();
        about.getFirst().hurt(him.damageSources().mobAttack(him), 5.0F);
        log.add(Stream.of(about.get(0), about.get(2)).map(WhirlTests::lost).toList());
        List<Husk> walkers = Stream.of(3.0, 13.0).map(z -> {
            Husk each = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(8.0, 2.0, z));
            each.targetSelector.removeAllGoals(goal -> true);
            return each;
        }).toList();
        turn(walkers.getLast());
        helper.onEachTick(() -> walkers.forEach(each -> {
            Vec3 goal = each.position().add(4.0, 0.0, 0.0);
            each.getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, 1.0);
        }));
        helper.runAfterDelay(20, () -> {
            double middle = helper.absoluteVec(new Vec3(8.0, 2.0, 8.0)).x;
            log.addAll(walkers.stream().map(each -> (int) Math.signum(each.getX() - middle)).toList());
            helper.assertTrue(log.equals(List.of(List.of(50, 0, 0), 1L, List.of(30, 0, 0), List.of(0, 50, 0), -1L, List.of(0, 30, 0),
                    List.of(0, 0), 1, -1)), "it gave " + log);
            helper.succeed();
        });
    }

    /**
     * A blow meant for a player falls on the one behind for what it was, however the difficulty weighs a player's. Kills: a
     * blow that is passed on as it was weighed for him.
     */
    @GameTest(template = "field")
    public static void aTurnedBlowIsWeighedOnce(GameTestHelper helper) {
        Husk him = turn(WhirlTests.husk(helper, 8.0, 8.0)), other = WhirlTests.husk(helper, 6.5, 8.0);
        Player soul = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 40.0F));
        soul.moveTo(helper.absoluteVec(new Vec3(9.5, 2.0, 8.0)));
        MinecraftServer server = helper.getLevel().getServer();
        Difficulty difficulty = server.getWorldData().getDifficulty();
        List<Integer> log = new ArrayList<>();
        try {
            for (Difficulty each : new Difficulty[] {Difficulty.EASY, Difficulty.NORMAL, Difficulty.HARD}) {
                server.setDifficulty(each, true); // Within this one call, so no tick sees it.
                for (float blow : new float[] {1.0F, 5.0F}) {
                    soul.hurt(him.damageSources().mobAttack(him), blow);
                    log.add(WhirlTests.lost(other));
                }
            }
        } finally {
            server.setDifficulty(difficulty, true);
        }
        helper.assertTrue(log.equals(List.of(10, 50, 10, 50, 10, 50)) && soul.getHealth() == soul.getMaxHealth(), "it gave " + log);
        helper.succeed();
    }

    /** A Hollow purified on the way back from it stirs what leads to it, and one gone for, or stood up to, does not. */
    @GameTest(template = "field")
    public static void goingBackLeadsToIt(GameTestHelper helper) {
        List<Integer> log = new ArrayList<>();
        for (double x : new double[] {-0.2, 0.0, 0.2}) {
            SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 40.0F);
            Player soul = ZanpakutoTests.mock(helper, data);
            soul.moveTo(helper.absoluteVec(new Vec3(5.5, 2.0, 3.5)));
            soul.setDeltaMovement(x, 0.0, 0.0);
            soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
            HollowEvents.onPurified(soul, HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 8, 3), soul.getMainHandItem());
            log.add(data.zanpakuto().affinity(Nature.RETREAT));
        }
        helper.assertTrue(log.equals(List.of(2, 0, 0)), "it gave " + log);
        helper.succeed();
    }
}
