package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Edrad;
import io.github.masteryoga1.bleach.entity.Raider;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.GrimmjowRaid;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests of the raid of Grimmjow's five Fracción ({@link GrimmjowRaid}). */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GrimmjowRaidTests {
    private static final Vec3 MIDDLE = new Vec3(8.5, 2.0, 8.5);

    private GrimmjowRaidTests() {
    }

    /** Test GR1. They come by twos, then Shawlong alone, each wave once the last is beaten; whoever stands it out gains. */
    @GameTest(template = "field", skyAccess = true, batch = "raid_won", timeoutTicks = 900)
    public static void theFiveComeAndAreBeaten(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, MIDDLE);
        double most = SoulLogic.get(soul).maxReiryoku();
        GrimmjowRaid raid = GrimmjowRaid.begin(soul, 5, 2.0, 6.0);
        helper.assertTrue(raid != null && GrimmjowRaid.begin(soul, 5) == null && raid.souls().equals(List.of(soul)),
                "none began, or a second did beside it");
        List<EntityType<?>> came = new ArrayList<>();
        helper.onEachTick(() -> {
            soul.setHealth(soul.getMaxHealth());
            for (Raider raider : raid.raiders()) {
                if (raider.isAddedToLevel() && !raider.isBeaten()) {
                    helper.assertTrue(raider.getTarget() == soul, raider + " comes for " + raider.getTarget());
                    helper.assertTrue(raid.wave() == (came.size() < 2 ? 1 : came.size() < 4 ? 2 : 3), raider + " comes in wave " + raid.wave());
                    came.add(raider.getType());
                    NamedEspadaSupport.fell(raider, helper.getLevel().damageSources().playerAttack(soul));
                }
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(raid.over(), "still fought: wave " + raid.wave() + ", " + raid.raiders());
            helper.assertTrue(raid.wave() == 3 && came.equals(List.of(ModEntities.DI_ROY.get(), ModEntities.NAKEEM.get(),
                    ModEntities.EDRAD.get(), ModEntities.YYLFORDT.get(), ModEntities.SHAWLONG.get())), "there came " + came);
            helper.assertTrue(DangaiTests.earned(soul, "grimmjow_raid") && DangaiTests.earned(soul, "grimmjow_fraccion")
                    && SoulLogic.get(soul).maxReiryoku() > most, "it was won for nothing");
            helper.assertTrue(GrimmjowRaid.at(helper.getLevel(), soul.position(), 200.0) == null, "it is over and goes on");
        });
    }

    /** Test GR2. One whose chunk goes from under it comes again as hurt as it was, and released if it was; called off, they go back, and nobody has won. */
    @GameTest(template = "field", skyAccess = true, batch = "raid_ended", timeoutTicks = 400)
    public static void calledOffTheyGoBack(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, MIDDLE);
        soul.addTag("raided");
        List<String> said = GateTests.run(helper.getLevel(), "bleach raid @a[tag=raided,limit=1] begin").stream().map(Object::toString).toList();
        GrimmjowRaid called = GrimmjowRaid.at(helper.getLevel(), soul.position(), 1.0);
        helper.assertTrue(called != null, "the command called none: " + said);
        called.end(false);
        GrimmjowRaid raid = GrimmjowRaid.begin(soul, 1, 2.0, 6.0);
        helper.onEachTick(() -> soul.setHealth(soul.getMaxHealth()));
        Edrad was = ModEntities.EDRAD.get().create(helper.getLevel()), is = ModEntities.EDRAD.get().create(helper.getLevel());
        for (Edrad each : List.of(was, is)) {
            QuincyTests.still(each);
            each.setPos(helper.absoluteVec(MIDDLE.add(4.0, 0.0, 4.0)));
            each.setUp(ArrancarRank.NONE, helper.getLevel().random, ArrancarNpc.NEVER);
        }
        was.release(0);
        was.setHealth(33.0F);
        is.goesOnFrom(was);
        helper.assertTrue(is.isReleased() && is.getHealth() == 33.0F, "one who was released comes again as " + is.form() + ", at " + is.getHealth());
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(raid.wave() == 1 && raid.raiders().size() == 2 && raid.raiders().stream().allMatch(Entity::isAddedToLevel),
                    "the first wave did not come: " + raid.raiders());
            raid.raiders().forEach(each -> {
                each.setHealth(60.0F);
                each.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            });
        });
        helper.runAfterDelay(130, () -> {
            List<Raider> again = raid.raiders();
            helper.assertTrue(raid.wave() == 1 && again.size() == 2 && again.stream().allMatch(each -> each.isAddedToLevel() && !each.isRemoved()
                    && each.getHealth() <= 60.0F), "those unloaded did not come again: " + again + " in wave " + raid.wave());
            GateTests.run(helper.getLevel(), "bleach raid @a[tag=raided,limit=1] end");
            helper.assertTrue(raid.over() && again.stream().allMatch(Raider::isDeparting) && !DangaiTests.earned(soul, "grimmjow_raid"),
                    "called off, they stay, or it was won");
        });
        helper.runAfterDelay(160, () -> {
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(Raider.class, soul.getBoundingBox().inflate(40.0)).isEmpty(), "one is left");
            helper.succeed();
        });
    }

    /** Test GR3. They come for one they hunt, not twice at once, and by themselves only for a strong one, about so often. */
    @GameTest(template = "field")
    public static void theyComeForWhoTheyHunt(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, MIDDLE), other = TestPlayers.join(helper, GameType.CREATIVE, MIDDLE);
        helper.assertTrue(GrimmjowRaid.mayCome(soul) && !GrimmjowRaid.mayCome(other), "they come for the wrong ones");
        int least = BleachConfig.get(BleachConfig.RAID_LEAST_REIRYOKU);
        SoulLogic.get(soul).setMaxReiryoku(least - 1.0F);
        helper.assertTrue(!GrimmjowRaid.worthIt(soul), "they come for a weak one");
        SoulLogic.get(soul).setMaxReiryoku(least);
        helper.assertTrue(GrimmjowRaid.worthIt(soul), "they come for no strong one");
        helper.assertTrue(GrimmjowRaid.chance(0.0) == 0.0 && GrimmjowRaid.chance(0.01) == 1.0
                && Math.abs(GrimmjowRaid.chance(6.0) - 0.01) < 1.0E-9, "the chance of a look is off");
        helper.succeed();
    }
}
