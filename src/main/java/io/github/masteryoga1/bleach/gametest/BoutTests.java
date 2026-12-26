package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for a division's officer set to fight a soul. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BoutTests {
    private static final Vec3 MIDDLE = new Vec3(8.5, 2.0, 8.5), NEAR_IT = new Vec3(9.5, 2.0, 8.5);

    private BoutTests() {
    }

    /** An officer on the field's floor, who does nothing of himself unless he may think. */
    private static DivisionOfficer officer(GameTestHelper helper, Vec3 at, boolean thinks) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), at);
        officer.setNoAi(!thinks);
        return officer;
    }

    /** A mock Shinigami of this strength, standing here. */
    private static Player soul(GameTestHelper helper, float reiryoku, Vec3 at) {
        Player soul = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, reiryoku));
        soul.setPos(helper.absoluteVec(at));
        return soul;
    }

    private static boolean near(double value, double expected) {
        return Math.abs(value - expected) < 0.01;
    }

    /**
     * He is as strong a soul as his foe, with 45 health and three more for each root of its reiryoku, and a blow of 2 and a
     * tenth more, times its Zanjutsu and the config's shares. No blow takes him below a tenth of it, where he is beaten. Once
     * it is over he is whole again, himself, held and back where he stood and faced, with no bind, rime, weight or fire left.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void theOfficerYields(GameTestHelper helper) {
        DivisionOfficer officer = officer(helper, MIDDLE, false);
        DamageSources sources = helper.getLevel().damageSources();
        double[][] sums = {{100.0, 75.0, 3.0}, {400.0, 105.0, 4.0}, {1_000.0, 139.868, 5.162}, {2_500.0, 195.0, 7.0}};
        for (double[] row : sums) {
            Player soul = soul(helper, (float) row[0], NEAR_IT);
            double cut = SoulLogic.zanjutsuMultiplier(SoulLogic.get(soul));
            officer.takeUp(soul);
            helper.assertTrue(near(officer.getMaxHealth(), row[1]) && officer.getHealth() == officer.getMaxHealth()
                            && near(officer.getAttributeValue(Attributes.ATTACK_DAMAGE), row[2] * cut)
                            && SoulLogic.get(officer).maxReiryoku() == (float) row[0],
                    "against " + row[0] + " reiryoku he has " + officer.getMaxHealth() + " health and a blow of "
                            + officer.getAttributeValue(Attributes.ATTACK_DAMAGE));
        }
        Player soul = soul(helper, 400.0F, NEAR_IT);
        KidoTests.withConfig(BleachConfig.BOUT_HEALTH, 2.0, () -> KidoTests.withConfig(BleachConfig.BOUT_BLOW, 0.5,
                () -> officer.takeUp(soul)));
        helper.assertTrue(near(officer.getMaxHealth(), 210.0) && near(officer.getAttributeValue(Attributes.ATTACK_DAMAGE),
                2.0 * SoulLogic.zanjutsuMultiplier(SoulLogic.get(soul))), "the config's shares do not count");
        Vec3 home = officer.position();
        float yaw = officer.getYRot();
        officer.fight();
        officer.hurt(sources.playerAttack(soul), 10_000.0F);
        helper.assertTrue(officer.beaten() && officer.isAlive() && near(officer.getHealth(), 21.0),
                "a blow of 10,000 left him " + officer.getHealth() + ", beaten: " + officer.beaten());
        for (var effect : List.of(ModEffects.BAKUDO_HELD, ModEffects.BAKUDO_BOUND, ModEffects.RIME, ModEffects.WEIGHT)) {
            officer.addEffect(new MobEffectInstance(effect, 200), soul);
        }
        officer.igniteForSeconds(5.0F);
        officer.moveTo(home.x + 3.0, home.y, home.z, yaw + 90.0F, 0.0F);
        officer.standDown();
        helper.assertTrue(officer.position().equals(home) && officer.getYRot() == yaw && officer.getMaxHealth() == 40.0F
                        && officer.getHealth() == 40.0F && officer.getAttributeValue(Attributes.ATTACK_DAMAGE) == 2.0
                        && officer.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 1.0 && !officer.isOnFire()
                        && officer.getActiveEffects().isEmpty() && SoulLogic.get(officer).maxReiryoku() == 600.0F
                        && officer.foe() == null && !officer.isPushable() && officer.floor() == 0.0F
                        && !officer.hurt(sources.playerAttack(soul), 5.0F),
                "his fight left on him " + officer.getActiveEffects() + ", " + officer.getHealth() + " of "
                        + officer.getMaxHealth() + " health, or him at " + officer.position());
        officer.discard();
        helper.succeed();
    }

    /**
     * His foe's blow, arrow, Getsuga Tenshō and binds reach him while the fight runs, and neither before nor after. Nobody
     * else's ever do, nor do a creature's blow, fire, a fall, a potion or a blast his foe set off.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void onlyHisFoeReachesHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DamageSources sources = level.damageSources();
        DivisionOfficer officer = officer(helper, MIDDLE, false);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, 3, 2, 12);
        Player foe = soul(helper, 400.0F, NEAR_IT), other = soul(helper, 400.0F, NEAR_IT);
        Arrow arrow = new Arrow(EntityType.ARROW, level);
        for (String when : List.of("before", "in", "after")) {
            if (when.equals("before")) {
                officer.takeUp(foe);
            } else if (when.equals("in")) {
                officer.fight();
            } else {
                officer.standDown();
            }
            for (Player soul : List.of(foe, other)) {
                boolean may = soul == foe && when.equals("in");
                String who = (soul == foe ? "his foe's " : "another's ");
                for (DamageSource source : List.of(sources.playerAttack(soul), sources.arrow(arrow, soul),
                        BankaiSpiritTests.getsuga(level, arrow, soul))) {
                    officer.invulnerableTime = 0;
                    helper.assertTrue(officer.hurt(source, 1.0F) == may, who + source.getMsgId() + " " + when + " the fight");
                }
                helper.assertTrue(SpiritProjectiles.mayStrike(soul, officer) == may
                        && KidoLogic.mayBind(soul, officer) == may, who + "arts " + when + " the fight");
            }
            officer.invulnerableTime = 0;
            for (DamageSource source : List.of(sources.mobAttack(husk), sources.onFire(), sources.fall(), sources.magic(),
                    sources.indirectMagic(arrow, other))) {
                helper.assertFalse(officer.hurt(source, 1.0F), source.getMsgId() + " reached him " + when + " the fight");
            }
            float health = officer.getHealth();
            level.explode(foe, officer.getX() + 1.5, officer.getY() + 0.5, officer.getZ(), 2.0F,
                    Level.ExplosionInteraction.NONE);
            helper.assertTrue(officer.getHealth() == health && !officer.isAffectedByPotions() && !officer.canBeSeenAsEnemy(),
                    "he may be blown up, hunted or drugged " + when + " the fight");
        }
        husk.discard();
        officer.discard();
        helper.succeed();
    }

    /**
     * He walks to a foe on his own ground. One he cannot reach, on a ledge or on air, he comes to by a flash step once three
     * seconds have gone by and not before, at its height, and strikes; held by a Bakudō he does not.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void heComesToAFoeOutOfReach(GameTestHelper helper) {
        BlockPos.betweenClosed(new BlockPos(9, 5, 4), new BlockPos(11, 5, 6))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        List<Vec3> stands = List.of(new Vec3(6.5, 2.0, 1.5), new Vec3(10.5, 6.0, 5.5), new Vec3(10.5, 6.0, 9.5),
                new Vec3(10.5, 6.0, 13.5));
        List<Player> foes = stands.stream().map(at -> soul(helper, 400.0F, at)).toList();
        List<DivisionOfficer> officers = stands.stream().map(at -> officer(helper, new Vec3(2.5, 2.0, at.z), true)).toList();
        officers.get(3).addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 200));
        helper.startSequence().thenExecute(() -> {
            for (int row = 0; row < stands.size(); row++) {
                officers.get(row).takeUp(foes.get(row));
                officers.get(row).fight();
            }
        }).thenExecuteAfter(55, () -> assertHurt(helper, foes, List.of(true, false, false, false)))
                .thenExecuteAfter(10, () -> {
                    assertHurt(helper, foes, List.of(true, true, true, false));
                    helper.assertTrue(near(officers.get(1).getY(), foes.get(1).getY()), "he is not on the ledge, but at "
                            + helper.relativeVec(officers.get(1).position()));
                    QuincyArtsTests.discardAll(officers);
                }).thenSucceed();
    }

    /** Asserts which of these souls have been struck. */
    private static void assertHurt(GameTestHelper helper, List<Player> foes, List<Boolean> struck) {
        List<Boolean> hurt = foes.stream().map(foe -> foe.getHealth() < foe.getMaxHealth()).toList();
        helper.assertTrue(hurt.equals(struck), "walked to, on a ledge, on air, held off: struck " + hurt);
    }
}
