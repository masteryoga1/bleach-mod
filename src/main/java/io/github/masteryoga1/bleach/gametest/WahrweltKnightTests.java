package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Haschwalth;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SternritterKeeper;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The knights of Wahrwelt. What they share with the other Sternritter is {@link SternritterTests}'. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class WahrweltKnightTests {
    private static final Vec3 HERE = new Vec3(7.5, 2.0, 3.5);
    private static final int THEN = TogabitoTests.HURTABLE;

    private WahrweltKnightTests() {
    }

    // ---- Haschwalth ----

    /** Who harms him has luck; weighed, it comes back as harm and mends him; a blow of his takes some of it away. */
    @GameTest(template = "field", batch = "haschwalth_1", timeoutTicks = 200)
    public static void haschwalthWeighsLuck(GameTestHelper helper) {
        Haschwalth knight = SternritterTests.knight(helper, ModEntities.HASCHWALTH.get(), HERE);
        ServerPlayer lucky = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 6.5)), other = SternritterTests.hardy(helper, new Vec3(9.5, 2.0, 12.5));
        ServerLevel level = helper.getLevel();
        helper.runAtTickTime(THEN, () -> {
            knight.setTarget(lucky);
            struck(knight, lucky, 60.0F);
            float luck = knight.luck(lucky);
            helper.assertTrue(luck > 0.05F && knight.luck(other) == 0.0F, "who struck him has " + luck + " luck, who did not " + knight.luck(other));
            knight.begin(Haschwalth.CUTS);
            helper.assertTrue(knight.cut(level, 0).equals(List.of(lucky)) && knight.luck(lucky) < luck, "his cut took no luck: " + knight.luck(lucky));
            for (int i = 0; i < 20; i++) {
                struck(knight, lucky, 60.0F);
            }
            helper.assertTrue(knight.luck(lucky) == 1.0F, "one has " + knight.luck(lucky) + " luck after all that");
            SternritterTests.heal(lucky);
            float had = knight.getHealth();
            helper.assertTrue(knight.weighOut(level) == 1.0F && lucky.getHealth() < lucky.getMaxHealth() - 20.0F && other.getHealth() == other.getMaxHealth()
                    && knight.getHealth() > had && knight.luck(lucky) == 0.0F, "all his luck did " + (lucky.getMaxHealth() - lucky.getHealth()) + " to him");
            helper.succeed();
        });
    }

    /** While he weighs nothing harms him: what strikes him meets his shield, and three blows, not all at once, cast off all luck. */
    @GameTest(template = "field", batch = "haschwalth_2", timeoutTicks = 200)
    public static void hisShieldTakesLuckAway(GameTestHelper helper) {
        Haschwalth knight = SternritterTests.knight(helper, ModEntities.HASCHWALTH.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 6.5));
        helper.runAtTickTime(THEN, () -> {
            for (int i = 0; i < 20; i++) {
                struck(knight, soul, 60.0F);
            }
            knight.setTarget(soul);
            knight.begin(Haschwalth.BALANCE);
            float had = knight.getHealth();
            struck(knight, soul, 20.0F);
            struck(knight, soul, 20.0F);
            helper.assertTrue(knight.weighing() && knight.getHealth() == had && Math.abs(knight.luck(soul) - 0.66F) < 0.01F,
                    "two blows at once left " + knight.luck(soul) + ", he lost " + (had - knight.getHealth()));
        });
        for (int i = 1; i <= 2; i++) {
            helper.runAtTickTime(THEN + 9 * i, () -> struck(knight, soul, 20.0F));
        }
        helper.runAtTickTime(THEN + 20, () -> {
            SternritterTests.heal(soul);
            helper.assertTrue(knight.luck(soul) == 0.0F && knight.weighOut(helper.getLevel()) == 0.0F && soul.getHealth() == soul.getMaxHealth(),
                    "there is luck left: " + knight.luck(soul));
            helper.succeed();
        });
    }

    /** An icicle comes down where one stood: who stays is struck, who steps aside is not. */
    @GameTest(template = "field", batch = "haschwalth_3", timeoutTicks = 200)
    public static void misfortuneCanBeSteppedOutOf(GameTestHelper helper) {
        Haschwalth knight = SternritterTests.knight(helper, ModEntities.HASCHWALTH.get(), HERE);
        ServerPlayer stays = SternritterTests.hardy(helper, new Vec3(3.5, 2.0, 10.5)), steps = SternritterTests.hardy(helper, new Vec3(11.5, 2.0, 10.5));
        helper.runAtTickTime(THEN, () -> {
            knight.setNoAi(false);
            knight.begin(Haschwalth.CUTS);
            helper.assertTrue(knight.befall(helper.getLevel()) == 2, "not one icicle for each");
        });
        helper.runAtTickTime(THEN + 10, () -> {
            Vec3 aside = steps.position().add(0.0, 0.0, 3.5);
            steps.connection.teleport(aside.x, aside.y, aside.z, 0.0F, 0.0F);
            knight.setNoAi(false);
        });
        helper.runAtTickTime(THEN + 24, () -> {
            helper.assertTrue(stays.getHealth() < stays.getMaxHealth() && steps.getHealth() == steps.getMaxHealth(),
                    "who stayed has " + stays.getHealth() + ", who stepped aside " + steps.getHealth());
            helper.succeed();
        });
    }

    /** He stands before the scales in the hall under the castle, a boss of the ledger's, and goes only for who comes in. */
    @GameTest(template = "empty", batch = "haschwalth_4", timeoutTicks = 700)
    public static void haschwalthKeepsTheHallOfScales(GameTestHelper helper) {
        ServerLevel wahrwelt = WahrweltTests.wahrwelt(helper);
        SternritterKeeper keeper = SternritterKeeper.all().stream().filter(each -> each.id().equals("haschwalth")).findFirst().orElseThrow();
        for (int x = -2; x <= 1; x++) {
            for (int z = -2; z <= 1; z++) {
                ShakonmakuTests.hold(helper, wahrwelt, x, z);
            }
        }
        ServerPlayer soul = ShakonmakuTests.soulAt(helper, wahrwelt, GameType.SURVIVAL, new Vec3(0.5, 120.0, 45.5));
        helper.succeedWhen(() -> {
            var body = keeper.keep(wahrwelt);
            GateTests.patiently(helper, body != null, "nobody stands in the hall");
            Vec3 post = keeper.post();
            helper.assertTrue(body.level().dimension() == BleachWorlds.WAHRWELT && body.position().distanceTo(post) < 0.1 && wahrwelt.noCollision(body)
                    && wahrwelt.getBlockState(BlockPos.containing(post).below()).isSolid() && SternritterKeeper.keeping(body) == keeper,
                    "he stands at " + body.position());
            helper.assertFalse(body.canAttack(soul), "he goes for one before his door");
            soul.teleportTo(0.5, 120.0, 20.5);
            helper.assertTrue(body.canAttack(soul), "he does not go for one in his hall");
            body.discard();
        });
    }

    /** One not made for this fight does him little: his reiatsu is far the greater. */
    private static void struck(Haschwalth knight, ServerPlayer by, float amount) {
        knight.invulnerableTime = 0;
        knight.hurt(knight.damageSources().playerAttack(by), amount);
    }
}
