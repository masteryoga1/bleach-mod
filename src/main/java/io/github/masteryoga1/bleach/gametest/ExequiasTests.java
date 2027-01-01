package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Calavera;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Rudbornn;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Exequias;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests of the Exequias ({@link Exequias}), Rudbornn who leads them and his Calaveras. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ExequiasTests {
    private static final Vec3 MIDDLE = new Vec3(8.5, 2.0, 8.5);

    private ExequiasTests() {
    }

    /** Test EX1. He comes with four soldiers, all after the soul they were sent for; he beaten, they are gone and it is won. */
    @GameTest(template = "field", skyAccess = true, batch = "exequias_won", timeoutTicks = 400)
    public static void theyComeAndAreBeaten(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, MIDDLE), other = TogabitoTests.soul(helper, MIDDLE.add(2.0, 0.0, 0.0));
        Exequias hunt = Exequias.begin(soul, 5, 2.0, 6.0);
        helper.assertTrue(hunt != null && Exequias.begin(soul, 5) == null && Exequias.of(soul) == hunt, "none came, or twice as many");
        helper.onEachTick(() -> {
            soul.setHealth(soul.getMaxHealth());
            other.setHealth(other.getMaxHealth());
        });
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(hunt.leader() != null && hunt.leader().tickCount > 25
                && hunt.leader().soldiers().size() == Rudbornn.COMES_WITH, "he has not come: " + hunt.leader()))
                .thenExecute(() -> {
                    Rudbornn his = hunt.leader();
                    List<Calavera> soldiers = his.soldiers();
                    helper.assertTrue(his.getTarget() == soul && his.bossBar().players().contains(soul) && soldiers.stream().allMatch(each -> each.getTarget() == soul
                            && !each.canAttack(his) && !each.canAttack(soldiers.getFirst())), "they are not after it: " + his.getTarget());
                    helper.assertTrue(his.hunts(soul) && !his.hunts(other), "he hunts one he was not sent for");
                    his.setLastHurtByMob(other);
                    helper.assertTrue(his.hunts(other), "who strikes him, he lets be");
                    helper.assertTrue(NamedEspadaSupport.fell(his, helper.getLevel().damageSources().playerAttack(soul)), "he does not fall");
                    helper.runAfterDelay(3, () -> {
                        helper.assertTrue(soldiers.stream().noneMatch(Calavera::isAlive), "his soldiers stand without him");
                        helper.assertTrue(hunt.over() && Exequias.of(soul) == null && DangaiTests.earned(soul, "exequias"), "it is not won");
                        helper.succeed();
                    });
                });
    }

    /** Test EX2. Called off by the command, or with their quarry long out of reach, they go, and nobody has won. */
    @GameTest(template = "field", skyAccess = true, batch = "exequias_gone", timeoutTicks = 800)
    public static void theyGoAgain(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, MIDDLE);
        soul.addTag("hunted");
        List<String> said = GateTests.run(helper.getLevel(), "bleach exequias @a[tag=hunted,limit=1] begin").stream().map(Object::toString).toList();
        Exequias called = Exequias.of(soul);
        helper.assertTrue(called != null, "the command called none: " + said);
        GateTests.run(helper.getLevel(), "bleach exequias @a[tag=hunted,limit=1] end");
        helper.assertTrue(called.over() && Exequias.of(soul) == null, "called off, they still come");
        Exequias hunt = Exequias.begin(soul, 1, 2.0, 6.0);
        int[] gone = {0};
        List<Calavera> soldiers = new ArrayList<>();
        helper.onEachTick(() -> {
            soul.setHealth(soul.getMaxHealth());
            if (hunt.leader() != null && !hunt.over()) {
                hunt.leader().soldiers().stream().filter(each -> !soldiers.contains(each)).forEach(soldiers::add);
                hunt.leader().setPos(soul.position().add(0.0, Exequias.REACH + 5.0, 0.0));
                gone[0]++;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(hunt.over() && gone[0] >= Exequias.GONE_TICKS - 5, "they stay, " + gone[0] + " ticks out of reach");
            helper.assertTrue(hunt.leader().isRemoved() && soldiers.size() == Rudbornn.COMES_WITH
                            && soldiers.stream().noneMatch(Calavera::isAlive) && !DangaiTests.earned(soul, "exequias"),
                    "one is left, or it was won");
        });
    }

    /** Test EX6. No ground binds him in Hueco Mundo, where every other keeps to his; and one gone to creative they leave. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void heGoesAnywhere(GameTestHelper helper) {
        ServerLevel land = helper.getLevel().getServer().getLevel(BleachWorlds.HUECO_MUNDO);
        BlockPos dunes = new BlockPos(3000, 80, 3000);
        for (EntityType<? extends NamedEspada> type : List.of(ModEntities.RUDBORNN.get(), ModEntities.DI_ROY.get())) {
            NamedEspada body = type.create(land);
            body.setHealth(body.getMaxHealth() * 0.5F);
            helper.assertTrue(body.barReaches(land, dunes) == body instanceof Rudbornn, body + " is bound, or is not");
            helper.assertTrue(!body.ceroSpec().breaksBlocks(), body + "'s Cero breaks Las Noches");
        }
        ServerPlayer soul = TogabitoTests.soul(helper, MIDDLE);
        Exequias hunt = Exequias.begin(soul, 100);
        soul.setGameMode(GameType.CREATIVE);
        helper.succeedWhen(() -> helper.assertTrue(hunt.over() && hunt.leader() == null, "they come for one in creative"));
    }

    /** Test EX3. They are sent by the chance in the config, and only for one who sees spirits and lives by survival's rules. */
    @GameTest(template = "field")
    public static void theyAreSentByChance(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, MIDDLE), other = TestPlayers.join(helper, GameType.CREATIVE, MIDDLE);
        helper.assertTrue(Exequias.mayCome(soul) && !Exequias.mayCome(other), "they come for the wrong ones");
        double chance = BleachConfig.EXEQUIAS_CHANCE.get();
        try {
            BleachConfig.EXEQUIAS_CHANCE.set(0.0);
            helper.assertTrue(!Exequias.maySend(soul), "they come and never do");
            BleachConfig.EXEQUIAS_CHANCE.set(1.0);
            Exequias.hears(FraccionTests.espada(helper, ModEntities.DI_ROY.get(), 4, 2, 4), List.of(soul.getUUID()));
            helper.assertTrue(Exequias.of(soul) == null, "they heard of a fall in the Overworld");
            helper.assertTrue(Exequias.maySend(soul) && Exequias.of(soul) != null, "they do not come and always do");
        } finally {
            BleachConfig.EXEQUIAS_CHANCE.set(chance);
        }
        Exequias.of(soul).end();
        helper.succeed();
    }

    /** Test EX4. A harvest shakes three soldiers out of his tree, but never more than six stand, and none grow under frost. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void heHarvestsSoldiers(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            Rudbornn his = (Rudbornn) FormerEspadaTests.ready(helper, ModEntities.RUDBORNN.get(), Rudbornn.COSECHA);
            // In the middle: those shaken out beside the field run about its edge, and may stand still for ever where no land is held.
            his.setPos(helper.absoluteVec(new Vec3(8.5, 2.0, 7.5)));
            LivingEntity foe = MenosTests.husk(helper, 8, 12);
            FormerEspadaTests.foe(his, foe);
            FormerEspada.ArtGoal harvest = FormerEspadaTests.goal(his, Rudbornn.COSECHA);
            his.addEffect(new MobEffectInstance(ModEffects.RIME, 100, 0));
            helper.assertTrue(his.frozen() && !harvest.canUse(), "his branches grow under frost");
            his.removeEffect(ModEffects.RIME);
            helper.assertTrue(harvest.canUse(), "he does not harvest");
            for (int grown = Rudbornn.HARVEST; grown <= Rudbornn.MOST; grown += Rudbornn.HARVEST) {
                harvest.start();
                GantenbainneTests.ticks(harvest, Rudbornn.COSECHA.tell() + 1);
                harvest.stop();
                helper.assertTrue(his.soldiers().size() == grown, his.soldiers().size() + " stand, not " + grown);
            }
            helper.runAfterDelay(60, () -> {
                his.soldiers().forEach(QuincyTests::still);
                helper.assertTrue(his.soldiers().size() == Rudbornn.MOST && !harvest.canUse(), "he shakes out more than enough");
                Calavera one = his.soldiers().getFirst();
                foe.invulnerableTime = 0;
                foe.setHealth(foe.getMaxHealth());
                helper.assertTrue(one.doHurtTarget(foe) && foe.getHealth() < foe.getMaxHealth()
                        && foe.getHealth() >= foe.getMaxHealth() - BleachConfig.get(BleachConfig.CALAVERA_DAMAGE), "its cut left " + foe.getHealth());
                List<Calavera> all = his.soldiers();
                his.discard();
                helper.runAfterDelay(2, () -> {
                    helper.assertTrue(all.stream().noneMatch(Calavera::isAlive), "his soldiers stand without him");
                    foe.discard();
                    helper.succeed();
                });
            });
        });
    }

    /** Test EX5. His branches burst one after another, each further off: one far down the row is struck by the last alone, one beside it by none. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisBranchesGoInARow(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            Rudbornn his = (Rudbornn) FormerEspadaTests.ready(helper, ModEntities.RUDBORNN.get(), Rudbornn.RAMAS);
            LivingEntity foe = MenosTests.husk(helper, 8, 12), beside = MenosTests.husk(helper, 12, 7);
            FormerEspadaTests.foe(his, foe);
            FormerEspada.ArtGoal goal = FormerEspadaTests.goal(his, Rudbornn.RAMAS);
            goal.start();
            GantenbainneTests.ticks(goal, Rudbornn.RAMAS.tell() + 1);
            for (int branch = 0; branch < 3; branch++) {
                helper.assertTrue(foe.getHealth() == foe.getMaxHealth(), "branch " + branch + " reaches it");
                GantenbainneTests.ticks(goal, Rudbornn.EVERY);
            }
            helper.assertTrue(foe.getHealth() < foe.getMaxHealth() && beside.getHealth() == beside.getMaxHealth(),
                    "the last misses it, or one strikes beside: " + foe.getHealth() + ", " + beside.getHealth());
            goal.stop();
            NamedEspadaSupport.sweep(helper, his, foe, beside);
            helper.succeed();
        });
    }
}
