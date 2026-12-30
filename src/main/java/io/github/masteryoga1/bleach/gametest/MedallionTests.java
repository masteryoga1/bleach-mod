package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BazzB;
import io.github.masteryoga1.bleach.entity.Sternritter;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.BankaiTheft;
import io.github.masteryoga1.bleach.soul.Medallion;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.ZanpakutoBond;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.List;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Sternritter's medallions: a Bankai stolen, what the thief does with it, and every way it comes back. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class MedallionTests {
    private static final Vec3 HERE = new Vec3(7.5, 2.0, 3.5), THERE = new Vec3(7.5, 2.0, 11.5);
    private static final int TAKEN = TogabitoTests.HURTABLE + Sternritter.MEDALLION.tell() + 6;

    private MedallionTests() {
    }

    /** A soul hard to kill, that has reached Senbonzakura Kageyoshi and has it out once it can be harmed. */
    private static ServerPlayer inBankai(GameTestHelper helper) {
        ServerPlayer soul = BankaiReleaseTests.joined(helper, ZanpakutoSpirits.SENBONZAKURA, THERE);
        soul.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        soul.setHealth(400.0F);
        helper.runAtTickTime(TogabitoTests.HURTABLE - 1, () -> BankaiReleaseTests.toBankai(helper, soul));
        return soul;
    }

    private static BazzB thief(GameTestHelper helper, ServerPlayer soul) {
        BazzB thief = SternritterTests.knight(helper, ModEntities.BAZZ_B.get(), HERE);
        helper.runAtTickTime(TogabitoTests.HURTABLE, () -> {
            thief.setNoAi(false);
            thief.setTarget(soul);
        });
        return thief;
    }

    private static BankaiTheft theft(ServerPlayer soul) {
        return SoulLogic.get(soul).zanpakuto().bankai().theft();
    }

    /** Asks for the Bankai again, long enough after the last change. */
    private static ShikaiEvents.Result call(ServerPlayer soul) {
        soul.tickCount += ShikaiEvents.SETTLE_TICKS;
        return ShikaiEvents.release(soul);
    }

    @GameTest(template = "field", timeoutTicks = 260)
    public static void aMedallionTakesABankaiUntilTheThiefFalls(GameTestHelper helper) {
        ServerPlayer soul = inBankai(helper);
        BazzB thief = thief(helper, soul);
        helper.runAtTickTime(TogabitoTests.HURTABLE + 10, () -> helper.assertTrue(thief.art() == Sternritter.MEDALLION
                && !thief.holdsBankai() && SoulLogic.get(soul).isBankaiActive(), "he does not hold his medallion up, but " + thief.art()));
        helper.runAtTickTime(TAKEN, () -> {
            SoulData data = SoulLogic.get(soul);
            helper.assertTrue(thief.holdsBankai() && theft(soul).by(thief.getUUID()) && !data.isBankaiActive()
                    && BankaiReleaseTests.stage(soul.getMainHandItem()) == ZanpakutoStage.SHIKAI && data.zanpakuto().bankai().achieved(),
                    "the Bankai was not taken: " + theft(soul) + ", the blade in " + BankaiReleaseTests.stage(soul.getMainHandItem()));
            helper.assertTrue(call(soul) == ShikaiEvents.Result.STOLEN, "a stolen Bankai was called out");
            CompoundTag saved = new CompoundTag();
            thief.saveWithoutId(saved);
            BazzB loaded = ModEntities.BAZZ_B.get().create(helper.getLevel());
            loaded.load(saved);
            helper.assertTrue(loaded.holdsBankai(), "he forgot the Bankai as he was saved");
            // With a Bankai in his medallion he has no Vollständig.
            thief.setHealth(thief.getMaxHealth() * 0.3F);
            soul.setHealth(400.0F);
        });
        helper.runAtTickTime(TAKEN + 30, () -> helper.assertTrue(thief.art() != Sternritter.RELEASE && !thief.released(),
                "he put on his Vollständig with a Bankai in his medallion"));
        helper.runAtTickTime(TAKEN + 60, () -> {
            thief.setNoAi(true);
            thief.hurt(helper.getLevel().damageSources().playerAttack(soul), 10_000.0F);
            helper.assertTrue(!thief.isAlive() && !theft(soul).stolen() && DangaiTests.earned(soul, "bankai_back"),
                    "he fell, and the Bankai is not back: " + theft(soul));
            helper.assertTrue(call(soul) == ShikaiEvents.Result.BANKAI, "the Bankai that is back does not come");
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 300)
    public static void aStolenBankaiIsTurnedOnItsSoul(GameTestHelper helper) {
        ServerPlayer soul = inBankai(helper);
        BazzB thief = thief(helper, soul);
        helper.runAtTickTime(TAKEN, () -> {
            helper.assertTrue(thief.holdsBankai(), "the Bankai was not taken");
            thief.setNoAi(true);
            thief.begin(Sternritter.STOLEN);
            helper.assertTrue(thief.art() == Sternritter.STOLEN && !thief.arts().contains(Sternritter.STOLEN), "it is not his art: " + thief.art());
            thief.setNoAi(false);
            soul.setHealth(400.0F);
            soul.setDeltaMovement(Vec3.ZERO);
        });
        helper.runAtTickTime(TAKEN + Sternritter.STOLEN.tell() + 2, () -> {
            helper.assertTrue(soul.getHealth() < 400.0F, "it struck nobody where he stood");
            thief.setNoAi(true);
            // Shin'eiyaku: the pill is gone, the Bankai is back, and its thief is the worse for it.
            float had = thief.getHealth();
            ItemStack pills = new ItemStack(ModItems.SHINEIYAKU.get(), 2);
            pills.finishUsingItem(helper.getLevel(), soul);
            helper.assertTrue(pills.getCount() == 1 && !theft(soul).stolen() && theft(soul).safe(helper.getLevel().getGameTime())
                    && !thief.holdsBankai() && thief.getHealth() < had, "Shin'eiyaku brought nothing back: " + theft(soul) + ", "
                    + pills.getCount() + " pills, thief at " + thief.getHealth() + " of " + had);
            helper.assertTrue(call(soul) == ShikaiEvents.Result.BANKAI && Medallion.poisoned(soul) && !Medallion.take(thief, soul)
                    && SoulLogic.get(soul).isBankaiActive(), "a medallion took a Bankai with Shin'eiyaku in it");
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 200)
    public static void aMedallionIsShakenOff(GameTestHelper helper) {
        ServerPlayer soul = inBankai(helper);
        BazzB thief = thief(helper, soul);
        helper.runAtTickTime(TogabitoTests.HURTABLE + 20, () -> {
            helper.assertTrue(thief.art() == Sternritter.MEDALLION, "he does not hold his medallion up, but " + thief.art());
            thief.hurt(helper.getLevel().damageSources().playerAttack(soul), 60.0F);
        });
        helper.runAtTickTime(TAKEN, () -> {
            helper.assertTrue(!thief.holdsBankai() && thief.art() != Sternritter.MEDALLION && SoulLogic.get(soul).isBankaiActive(),
                    "a hard blow did not shake his medallion off");
            helper.succeed();
        });
    }

    @GameTest(template = "field")
    public static void hollowPowerIsPoisonToAMedallion(GameTestHelper helper) {
        BazzB thief = SternritterTests.knight(helper, ModEntities.BAZZ_B.get(), HERE);
        ServerPlayer zangetsu = BankaiReleaseTests.joined(helper, ZanpakutoSpirits.ZANGETSU, THERE);
        BankaiReleaseTests.toBankai(helper, zangetsu);
        helper.assertTrue(Medallion.tempts(zangetsu)
                && Medallion.poisoned(zangetsu) && !Medallion.take(thief, zangetsu) && SoulLogic.get(zangetsu).isBankaiActive(),
                "a medallion took Tensa Zangetsu");
        ServerPlayer soul = BankaiReleaseTests.joined(helper, ZanpakutoSpirits.HYORINMARU, THERE.add(2.0, 0.0, 0.0));
        BankaiReleaseTests.toBankai(helper, soul);
        KidoTests.withConfig(BleachConfig.MEDALLION, false, () -> helper.assertTrue(!Medallion.tempts(soul) && !Medallion.take(thief, soul),
                "medallions turned off still steal"));
        helper.assertTrue(!Medallion.poisoned(soul) && Medallion.take(thief, soul) && theft(soul).stolen(), "his Bankai was not taken");
        soul.addTag("robbed");
        List<String> said = GateTests.run(helper.getLevel(), "bleach zanpakuto @a[tag=robbed,limit=1] bankai grant").stream()
                .map(Object::toString).toList();
        helper.assertTrue(!theft(soul).stolen(), "the command did not give it back: " + said);
        // By itself once its days are over; and no pill for a soul without a Bankai.
        SoulData data = SoulLogic.get(soul);
        data.setZanpakuto(data.zanpakuto().withBankai(data.zanpakuto().bankai().withTheft(new BankaiTheft(
                Optional.of(thief.getUUID()), helper.getLevel().getGameTime() + 5L, ZanpakutoBond.NEVER))));
        ItemStack pill = new ItemStack(ModItems.SHINEIYAKU.get());
        pill.finishUsingItem(helper.getLevel(), TogabitoTests.soul(helper, THERE));
        helper.assertTrue(pill.getCount() == 1 && theft(soul).stolen(), "a pill was wasted, or the Bankai slipped out at once");
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(!theft(soul).stolen(), "it did not slip out of the medallion in time");
            helper.succeed();
        });
    }

    /** A thief whose chunk went from under it goes for good: the soul is told what is left to do, and again each time it comes back into the game. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void whoIsRobbedAndLeftIsToldSo(GameTestHelper helper) {
        BazzB thief = SternritterTests.knight(helper, ModEntities.BAZZ_B.get(), HERE);
        ServerPlayer soul = inBankai(helper);
        helper.runAtTickTime(TogabitoTests.HURTABLE + 1, () -> {
            Medallion.onLoggedIn(new PlayerEvent.PlayerLoggedInEvent(soul));
            helper.assertTrue(!heard(soul, "still"), "one that was not robbed is told that it was");
            thief.setTarget(soul);
            thief.setNoAi(false);
        });
        helper.runAtTickTime(TAKEN + 1, () -> {
            helper.assertTrue(thief.holdsBankaiOf(soul), "the Bankai was not taken");
            thief.setVisiting();
            thief.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            helper.assertTrue(!heard(soul, "gone"), "it is told that the thief is gone for good before it is");
            thief.withdraw();
            helper.assertTrue(heard(soul, "gone") && theft(soul).stolen(), "it is not told that the thief is gone with its Bankai");
            Medallion.onLoggedIn(new PlayerEvent.PlayerLoggedInEvent(soul));
            helper.assertTrue(heard(soul, "still"), "one that comes back into the game is not told that its Bankai is stolen yet");
            helper.succeed();
        });
    }

    private static boolean heard(ServerPlayer soul, String line) {
        return TestPlayers.chat(soul).stream().anyMatch(each -> each.toString().contains("message.bleach.medallion." + line));
    }
}
