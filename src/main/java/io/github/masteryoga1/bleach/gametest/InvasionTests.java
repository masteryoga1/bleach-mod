package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BluePillar;
import io.github.masteryoga1.bleach.entity.MaskDeMasculine;
import io.github.masteryoga1.bleach.entity.ShadowPool;
import io.github.masteryoga1.bleach.entity.Tenchuren;
import io.github.masteryoga1.bleach.entity.Soldat;
import io.github.masteryoga1.bleach.entity.Sternritter;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Exequias;
import io.github.masteryoga1.bleach.soul.GrimmjowRaid;
import io.github.masteryoga1.bleach.soul.Invasion;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.WandenreichComing;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Wandenreich's comings: the pillar of blue flame, an invasion's waves and ends, the patrol and its letter. Each
 * invasion is a batch of its own, as none is fought near another and every soul within 64 blocks is of it.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class InvasionTests {
    private static final Vec3 MIDDLE = new Vec3(7.5, 2.0, 7.5);

    private InvasionTests() {
    }

    @GameTest(template = "field", timeoutTicks = 120)
    public static void aPillarBurnsAndSetsDownWhomItBrings(GameTestHelper helper) {
        Vec3 at = helper.absoluteVec(MIDDLE);
        Soldat[] brought = {ModEntities.SOLDAT.get().create(helper.getLevel()), ModEntities.SOLDAT.get().create(helper.getLevel())};
        for (Soldat each : brought) {
            each.become(Soldat.Kind.BLADE);
            each.setNoAi(true);
            // Else it goes at once while the only souls about are another test's, over 128 blocks off.
            each.setPersistenceRequired();
        }
        brought[0].setPos(at);
        brought[1].setPos(at.add(4.0, 0.0, 0.0));
        BluePillar pillar = BluePillar.raise(helper.getLevel(), at, BluePillar.SMALL, List.of(brought[0]));
        BluePillar cut = BluePillar.raise(helper.getLevel(), at.add(4.0, 0.0, 0.0), BluePillar.SMALL, List.of(brought[1]));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, MIDDLE);
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(cow.getHealth() < cow.getMaxHealth() && pillar.halfWidth(0.0F) == BluePillar.SMALL,
                    "the pillar did not burn who stood in it, or did not rise: " + pillar.halfWidth(0.0F));
            helper.assertTrue(!brought[0].isAddedToLevel(), "the soldier came before its time");
            cut.discard();
        });
        helper.runAtTickTime(BluePillar.ARRIVE_AT + 4, () -> {
            helper.assertTrue(brought[0].isAddedToLevel() && brought[0].isAlive() && brought[0].getHealth() == brought[0].getMaxHealth(),
                    "the pillar did not set its soldier down whole");
            helper.assertTrue(brought[1].isRemoved(), "a pillar cut short let its soldier go nowhere");
        });
        helper.runAtTickTime(BluePillar.END_AGE + 4, () -> {
            helper.assertTrue(pillar.isRemoved(), "the pillar burns on");
            helper.succeed();
        });
    }

    @GameTest(template = "field", skyAccess = true, batch = "invasion_won", timeoutTicks = 700)
    public static void anInvasionComesInWavesAndIsWon(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, MIDDLE);
        double most = SoulLogic.get(soul).maxReiryoku();
        Invasion invasion = Invasion.begin(soul, 5, 2.0, 6.0);
        helper.assertTrue(invasion != null && Invasion.begin(soul, 5) == null && invasion.souls().equals(List.of(soul)),
                "no invasion began, or a second did beside it");
        int[] felled = {0, 0};
        helper.onEachTick(() -> {
            soul.setHealth(soul.getMaxHealth());
            for (var soldier : invasion.soldiers()) {
                if (soldier.isAddedToLevel() && soldier.isAlive()) {
                    helper.assertTrue(!soldier.saveAsPassenger(new net.minecraft.nbt.CompoundTag()), "an invasion's soldier is saved");
                    // With James there the Superstar would only get up again.
                    if (soldier instanceof MaskDeMasculine star && star.james() != null) {
                        star.james().hurt(helper.getLevel().damageSources().playerAttack(soul), 1000.0F);
                    }
                    soldier.hurt(helper.getLevel().damageSources().playerAttack(soul), 1000.0F);
                    felled[0]++;
                    felled[1] += soldier instanceof Sternritter ? 1 : 0;
                }
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(invasion.over(), "still fought: wave " + invasion.wave() + ", " + invasion.soldiers().size() + " left");
            helper.assertTrue(invasion.wave() == 3 && felled[0] >= 10 && felled[0] <= 15, "it ended after wave " + invasion.wave()
                    + " with " + felled[0] + " felled");
            helper.assertTrue(felled[1] == 1, felled[1] + " of the Sternritter came with it");
            helper.assertTrue(DangaiTests.earned(soul, "invasion") && DangaiTests.earned(soul, "soldat")
                    && SoulLogic.get(soul).maxReiryoku() > most, "it was won for nothing");
            helper.assertTrue(Invasion.at(helper.getLevel(), soul.position(), 200.0) == null, "it is over and goes on");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ShadowPool.class, soul.getBoundingBox().inflate(40.0)).size() == 1,
                    "no shadow was left open where they fell");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(Tenchuren.class, soul.getBoundingBox().inflate(16.0, 70.0, 16.0)).size() == 1,
                    "the Royal Guard sent nothing for it");
        });
    }

    @GameTest(template = "field", skyAccess = true, batch = "invasion_ended", timeoutTicks = 200)
    public static void anInvasionPutToItsEndLeavesNobody(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, MIDDLE);
        soul.addTag("invaded");
        List<String> said = GateTests.run(helper.getLevel(), "bleach wandenreich @a[tag=invaded,limit=1] invade").stream()
                .map(Object::toString).toList();
        Invasion invasion = Invasion.at(helper.getLevel(), soul.position(), 1.0);
        helper.assertTrue(invasion != null, "the command called no invasion: " + said);
        invasion.end(false);
        Invasion again = Invasion.begin(soul, 1, 2.0, 6.0);
        int[] sent = {0};
        helper.runAfterDelay(45, () -> {
            var soldiers = again.soldiers();
            helper.assertTrue(again.wave() == 1 && !soldiers.isEmpty() && soldiers.stream().allMatch(each -> each.isAlive()
                    && each.isAddedToLevel() && !each.canUsePortal(false)), "the first wave did not come: " + soldiers.size());
            // Their chunks go from under them: none has fallen.
            soldiers.getFirst().setHealth(7.0F);
            soldiers.forEach(each -> each.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK));
            sent[0] = soldiers.size();
        });
        helper.runAfterDelay(110, () -> {
            var soldiers = again.soldiers();
            helper.assertTrue(again.wave() == 1 && soldiers.size() == sent[0] && soldiers.stream().allMatch(each -> each.isAlive()
                    && each.isAddedToLevel()) && soldiers.stream().anyMatch(each -> each.getHealth() == 7.0F), "those unloaded did not come again: " + soldiers.size() + " in wave " + again.wave());
            GateTests.run(helper.getLevel(), "bleach wandenreich @a[tag=invaded,limit=1] end");
            helper.assertTrue(again.over() && soldiers.stream().allMatch(each -> each.isRemoved())
                    && !DangaiTests.earned(soul, "invasion"), "an invasion called off left its soldiers, or was won");
            helper.succeed();
        });
    }

    @GameTest(template = "field", skyAccess = true, batch = "invasion_letter", timeoutTicks = 100)
    public static void aPatrolsLeaderDropsTheDeclarationThatCallsAnInvasion(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, MIDDLE);
        List<Soldat> patrol = WandenreichComing.patrol(soul, 2.0, 5.0);
        helper.assertTrue(patrol.size() >= 2 && patrol.size() <= 3 && patrol.getFirst().kind() == Soldat.Kind.BLADE
                && patrol.getFirst().getOffhandItem().is(ModItems.WAR_DECLARATION.get()), "the patrol came as " + patrol.size());
        patrol.forEach(each -> each.hurt(helper.getLevel().damageSources().playerAttack(soul), 1000.0F));
        List<ItemEntity> letters = helper.getLevel().getEntitiesOfClass(ItemEntity.class, soul.getBoundingBox().inflate(12.0),
                each -> each.getItem().is(ModItems.WAR_DECLARATION.get()));
        helper.assertTrue(letters.size() == 1, "its fall left " + letters.size() + " letters");
        ServerPlayer blind = TestPlayers.join(helper, GameType.SURVIVAL, MIDDLE);
        SoulLogic.get(blind).setMaxReiryoku(10.0F);
        ItemStack letter = letters.getFirst().getItem().copyWithCount(2);
        letter.finishUsingItem(helper.getLevel(), blind);
        helper.assertTrue(letter.getCount() == 2 && Invasion.at(helper.getLevel(), soul.position(), 64.0) == null,
                "one who sees no spirits read it");
        soul.setItemInHand(InteractionHand.MAIN_HAND, letter);
        letter.finishUsingItem(helper.getLevel(), soul);
        letter.finishUsingItem(helper.getLevel(), soul);
        Invasion invasion = Invasion.at(helper.getLevel(), soul.position(), 1.0);
        helper.assertTrue(invasion != null && letter.getCount() == 1 && invasion.wave() == 0,
                "the letter called none, or was read twice: " + letter.getCount() + " left");
        invasion.end(false);
        helper.succeed();
    }

    @GameTest(template = "field")
    public static void theEmpireComesForWhoIsWorthIt(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, MIDDLE);
        helper.assertTrue(WandenreichComing.chance(0.0) == 0.0 && WandenreichComing.chance(1.0) == 1.0
                && Math.abs(WandenreichComing.chance(48000.0) - 0.0125) < 1.0E-9, "the chance of a look is off");
        // The test server lets no mobs spawn, and with that the empire stays away.
        helper.assertTrue(!WandenreichComing.draws(soul), "it comes where no mobs may spawn");
        // An invasion brings a Sternritter, so it waits for a soul stronger than a patrol does.
        int patrols = BleachConfig.get(BleachConfig.WANDENREICH_LEAST_REIRYOKU);
        int invasions = BleachConfig.get(BleachConfig.INVASION_LEAST_REIRYOKU);
        SoulLogic.get(soul).setMaxReiryoku(invasions - 1.0F);
        boolean early = WandenreichComing.drawsInvasion(soul);
        SoulLogic.get(soul).setMaxReiryoku(invasions);
        helper.assertTrue(patrols < invasions && !early && WandenreichComing.drawsInvasion(soul),
                "an invasion comes for one of " + invasions + " reiryoku or more: " + WandenreichComing.drawsInvasion(soul)
                        + ", for a weaker one: " + early);
        helper.succeed();
    }

    /** Whoever fights off Grimmjow's raid, the Exequias or an invasion is left alone by the empire till it is over. */
    @GameTest(template = "field", batch = "invasion_waits")
    public static void theEmpireWaitsTillOthersHaveDone(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, MIDDLE);
        helper.assertTrue(!WandenreichComing.busy(soul), "a soul left in peace is held to be fighting");
        GrimmjowRaid raid = GrimmjowRaid.begin(soul, 100);
        helper.assertTrue(raid != null && WandenreichComing.busy(soul), "the empire would come in the middle of a raid");
        raid.end(false);
        Exequias hunt = Exequias.begin(soul, 100);
        helper.assertTrue(hunt != null && WandenreichComing.busy(soul), "the empire would come in the middle of a hunt");
        hunt.end();
        Invasion invasion = Invasion.begin(soul, 100);
        helper.assertTrue(invasion != null && WandenreichComing.busy(soul), "a second invasion would come in the middle of the first");
        invasion.end(false);
        helper.assertTrue(!WandenreichComing.busy(soul), "it is left alone for good");
        helper.succeed();
    }
}
