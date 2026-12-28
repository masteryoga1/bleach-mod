package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Tsurigane;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.TsuriganeComing;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Tsurigane: its body and bar, and its row in the ledger. In a batch of its own, as one is about at a time. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TsuriganeTests {
    private static final String BATCH = "tsurigane";
    private static final Vec3 MIDDLE = new Vec3(8.0, 2.0, 8.0);

    private TsuriganeTests() {
    }

    private static Tsurigane still(GameTestHelper helper) {
        Tsurigane bell = ModEntities.TSURIGANE.get().create(helper.getLevel());
        bell.setNoAi(true);
        bell.moveTo(helper.absoluteVec(MIDDLE));
        helper.getLevel().addFreshEntity(bell);
        return bell;
    }

    /** A spirit and no Hollow, never saved, with the config's strength; its bar reaches an aware soul and leaves as it goes. */
    @GameTest(template = "field", batch = BATCH)
    public static void itStandsWithTheConfigsStrengthAndItsBar(GameTestHelper helper) {
        EntityType<Tsurigane> type = ModEntities.TSURIGANE.get();
        helper.assertTrue(type.is(SoulLogic.SPIRITS) && !type.is(BleachTags.HOLLOWS) && !type.canSerialize()
                && type.canSummon(), "bleach:tsurigane is no spirit, is a Hollow, is saved, or cannot be summoned");
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.0, 2.0, 3.0));
        soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 400.0F));
        Tsurigane bell = still(helper);
        try {
            helper.assertTrue(bell.getMaxHealth() == (float) BleachConfig.get(BleachConfig.TSURIGANE_HEALTH)
                    && bell.getHealth() == bell.getMaxHealth(), "it has " + bell.getHealth() + " of " + bell.getMaxHealth());
            bell.bossBar().refresh();
            helper.assertTrue(bell.bossBar().players().contains(soul), "an aware soul beside it is not shown its bar");
        } finally {
            bell.discard();
        }
        helper.assertTrue(bell.bossBar().players().isEmpty(), "its bar stayed up when it went");
        helper.succeed();
    }

    /** While one is about a second is refused; its death keeps it away its config's days. */
    @GameTest(template = "field", batch = BATCH, skyAccess = true, timeoutTicks = 200)
    public static void oneAtATimeAndItsFallKeepsItAway(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        BossLedger ledger = BossLedger.get(server);
        ledger.reset(TsuriganeComing.ID);
        Tsurigane bell = still(helper);
        try {
            helper.assertTrue(TsuriganeComing.BOSS.present(server) == 1
                    && TsuriganeComing.BOSS.summonRefusal(server) != null, "a second may be summoned beside the first");
            bell.kill();
            long left = ledger.waitLeft(TsuriganeComing.ID, BossLedger.now(server));
            helper.assertTrue(left == TsuriganeComing.BOSS.returnDays() * BossLedger.TICKS_PER_DAY,
                    "after its fall it stays away " + left + " ticks");
        } finally {
            ledger.reset(TsuriganeComing.ID);
            bell.discard();
        }
        helper.succeed();
    }
}
