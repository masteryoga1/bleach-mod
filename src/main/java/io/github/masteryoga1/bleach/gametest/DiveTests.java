package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.DiveGoal;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Ulquiorra;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Ulquiorra's dive: where it falls, what it costs him, and that nothing leaves him in the air. His ticks are run by
 * hand, all in one of the world's, so nobody else moves and no wait of his ends.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class DiveTests extends NamedEspadaSupport {
    private DiveTests() {
    }

    /** Him with his goals, his Cero a while off, struck last by this husk, after this soul he hunts, not in the level. */
    static Ulquiorra his(GameTestHelper helper, int x, int z, Player foe, Husk near) {
        Ulquiorra his = espadaWithGoals(helper, ModEntities.ULQUIORRA.get(), x, 2, z);
        his.setTarget(foe);
        his.setLastHurtByMob(near);
        his.onCeroFired(null);
        his.setOnGround(true);
        his.setNoAi(false);
        near.setHealth(near.getMaxHealth());
        near.invulnerableTime = 0;
        return his;
    }

    static boolean dives(Ulquiorra his) {
        return his.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal).filter(DiveGoal.class::isInstance)
                .findFirst().orElseThrow().canUse();
    }

    /** Ticks him once, and then while this is what he shows, 80 times at most, this before each, and says how often. */
    private static int ticks(Ulquiorra his, byte shown, Runnable each) {
        int ticks = 0;
        do {
            each.run();
            his.tick();
        } while (++ticks < 80 && his.winds() == shown);
        return ticks;
    }

    /**
     * Test V1. He dives released, not sealed, at a foe 4.1 or 13.9 off, not 3.9 or 14.1, 5 over the floor, not 7, and not
     * under a roof. He rises 4 in 15 ticks, hangs 20, and is down within 8 where his foe stood as the hang began, gone though
     * it is. A husk there is struck, one 3.5 aside is not, nor one 2 aside behind stone. Then he is spent for 30 ticks, the
     * husk in his reach: he goes nowhere, does it no more harm, and has no Bala and no step, as he had. Kills: a place chosen
     * as he falls, or a ring that follows; harm through stone, twice or past the ring; a dive with no price; one sealed.
     */
    @GameTest(template = "field", batch = "ulquiorra", timeoutTicks = 20)
    public static void hisDiveFallsWhereItWasTold(GameTestHelper helper) {
        SekkisekiTests.Restore built = SekkisekiTests.Restore.on(helper);
        Husk near = MenosTests.husk(helper, 8, 9);
        Vec3 stand = near.position();
        Player foe = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 900.0F, stand, new ArrayList<>());
        Ulquiorra his = his(helper, 1, 1, foe, near);
        helper.assertFalse(dives(his), "sealed he dives");
        his.release(0);
        for (double[] at : new double[][] {{3.9, 0.0}, {14.1, 0.0}, {13.9, 0.0}, {4.1, 7.0}, {4.1, 5.0}}) {
            foe.setPos(his.position().add(new Vec3(1.0, 0.0, 1.0).normalize().scale(at[0])).add(0.0, at[1], 0.0));
            helper.assertTrue(dives(his) == (at[0] > 4.0 && at[0] < 14.0 && at[1] < 6.0),
                    "he is wrong at a foe " + at[0] + " off and " + at[1] + " up");
        }
        built.fill(1, 9, 1, 1, 9, 1, Blocks.STONE); // Over the last of those, at whom he would dive.
        helper.assertTrue(!dives(his) && his.fireBala(foe) && his.sonido(new Vec3(0.0, 0.0, 1.0), 3.0, 1.0),
                "he dives under a roof, or on his feet he has no Bala or no step");
        his.discard();
        built.fill(7, 2, 9, 7, 4, 9, Blocks.STONE);
        for (double aside : new double[] {0.0, 3.5, -2.0}) {
            foe.setPos(stand);
            near.setPos(stand.add(aside, 0.0, 0.0));
            Ulquiorra diving = his(helper, 8, 2, foe, near);
            diving.release(0);
            int rose = ticks(diving, Ulquiorra.RISE, () -> { });
            diving.tick(); // On this one his place is locked.
            double up = diving.getY() - stand.y;
            foe.setPos(stand.add(-6.0, 0.0, 0.0));
            int hung = 1 + ticks(diving, Ulquiorra.HANG, () -> { }), fell = 0;
            for (; diving.position().distanceTo(stand) > 0.01 && fell < 20; fell++) {
                diving.tick();
            }
            helper.assertTrue(rose == 15 && Math.abs(up - 4.0) < 0.01 && hung == 20 && fell <= 8, "he rose " + up + " in "
                    + rose + " ticks, hung " + hung + " and fell " + fell);
            float left = near.getHealth();
            near.setPos(stand.add(1.0, 0.0, 0.0));
            int spent = ticks(diving, Ulquiorra.SPENT, () -> {
                near.invulnerableTime = 0;
                helper.assertTrue(diving.position().distanceTo(stand) < 0.1 && near.getHealth() == left && !diving
                        .fireBala(foe) && !diving.sonido(new Vec3(0.0, 0.0, 1.0), 3.0, 1.0), "spent, he acts or goes");
            });
            helper.assertTrue(near.isAlive() && left < near.getMaxHealth() == (aside == 0.0) && spent >= 30 && spent <= 33,
                    "one " + aside + " aside is left at " + left + ", and he was spent " + spent);
            diving.discard();
        }
        helper.succeed();
    }

    /**
     * Test V2. Hanging he has no weight. A blow, a bind, a Bakudō's hold and the blow that brings his second release each
     * give it back by his next tick, and he comes to the floor. The first has him down where he rose, spent 30 ticks there,
     * and nobody in his ring harmed; the last leaves him nothing wound up. One read back from his tag in the air has weight
     * from his first tick; so has one his release holds. Kills: weight that only his dive gives back; a hold not asked; a
     * blow he hangs on through, or that sends him down on his ring; a dive that outlasts Murciélago.
     */
    @GameTest(template = "field", batch = "ulquiorra", timeoutTicks = 20)
    public static void nothingLeavesHimHanging(GameTestHelper helper) {
        SekkisekiTests.Restore.on(helper); // It takes his bodies away.
        Husk near = MenosTests.husk(helper, 8, 9);
        Player foe = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 900.0F, near.position(),
                new ArrayList<>());
        Map<String, Consumer<Ulquiorra>> ends = Map.of("a blow", his -> strike(his, foe, 40.0F),
                "a bind", his -> his.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 200)),
                "a hold", his -> his.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 200)),
                "his second release", his -> strike(his, foe, FELLING));
        CompoundTag saved = new CompoundTag();
        ends.forEach((name, end) -> {
            Ulquiorra his = his(helper, 8, 2, foe, near);
            his.release(0);
            ticks(his, Ulquiorra.RISE, () -> { });
            his.tick();
            his.saveWithoutId(saved);
            helper.assertTrue(his.winds() == Ulquiorra.HANG && his.isNoGravity(), "he does not hang before " + name);
            end.accept(his);
            his.setLastHurtByMob(near);
            his.tick();
            helper.assertTrue(!his.isNoGravity() && name.equals("his second release") == (his.form() == NamedEspada.SECOND
                    && his.winds() == Ulquiorra.NOTHING), name + " leaves him hanging, or in form " + his.form());
            if (name.equals("a blow")) {
                boolean[] down = {false};
                int spent = ticks(his, Ulquiorra.SPENT, () -> down[0] = his.onGround()
                        && near.getZ() - his.getZ() > 6.9 && near.getHealth() == near.getMaxHealth());
                helper.assertTrue(down[0] && spent > 35 && spent < 50, "struck, he is spent " + spent + ", " + down[0]);
            }
            helper.assertTrue(lands(his), name + " leaves him at " + his.position());
            his.discard();
        });
        Ulquiorra back = ModEntities.ULQUIORRA.get().create(helper.getLevel()), held = his(helper, 3, 3, foe, near);
        back.load(saved);
        held.setPos(held.position().add(0.0, 4.0, 0.0));
        held.setWinds(Ulquiorra.HANG);
        held.tick();
        helper.assertTrue(back.isNoGravity() && held.isNoGravity(), "his tag says nothing, or he hangs by his dive alone");
        held.release(40);
        held.tick();
        back.tick();
        helper.assertTrue(!back.isNoGravity() && lands(back) && !held.isNoGravity() && lands(held),
                "read back he hangs at " + back.position() + ", or in his release's hold at " + held.position());
        helper.succeed();
    }

    /** Whether he is on the floor within 2 seconds of his ticks. */
    private static boolean lands(Ulquiorra his) {
        for (int tick = 0; tick < 40 && !his.onGround(); tick++) {
            his.tick();
        }
        return his.onGround();
    }
}
