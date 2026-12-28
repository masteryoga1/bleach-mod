package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BankaiLogic;
import io.github.masteryoga1.bleach.soul.BankaiMastery;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.ZanpakutoLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for how a soul masters its Bankai ({@link BankaiMastery}). The numbers are the server config's defaults. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BankaiMasteryTests {
    private static final String MASTERY = "screen.bleach.soul.bankai.mastery", MASTERED = "screen.bleach.soul.bankai.mastered";
    private static final String RISEN = "message.bleach.bankai.mastery.risen";

    private BankaiMasteryTests() {
    }

    /** The soul's Bankai mastered to this stage, as the command sets it. */
    static void master(Player player, int stage) {
        SoulData data = SoulLogic.get(player);
        data.setZanpakuto(data.zanpakuto().withBankai(data.zanpakuto().bankai().withMastery(BankaiMastery.ticksFor(stage))));
    }

    /** A creature that only stands there, a block or two from the test's middle. */
    private static <T extends Mob> T stands(GameTestHelper helper, EntityType<T> type) {
        T mob = helper.spawnWithNoFreeWill(type, new Vec3(3.5, 1.0, 3.5));
        mob.setNoAi(true);
        return mob;
    }

    /** Runs so many of the soul's ticks from this game time on, and asserts what the count then is and has written. */
    private static void counted(GameTestHelper helper, Player player, long from, int ticks, long all, long written, String what) {
        SoulData data = SoulLogic.get(player);
        for (int i = 0; i < ticks; i++) {
            BankaiMastery.count(player, data, from + i);
        }
        long has = data.zanpakuto().bankai().masteryTicks();
        helper.assertTrue(BankaiMastery.ticks(data) == all && has == written, what + ": counted " + BankaiMastery.ticks(data)
                + " with " + has + " written, not " + all + " with " + written);
    }

    private static void reads(GameTestHelper helper, SoulData data, String key, List<Object> args) {
        Component line = BankaiMastery.screenLine(data);
        helper.assertTrue(line != null && line.getContents() instanceof TranslatableContents words && words.getKey().equals(key)
                && List.of(words.getArgs()).equals(args), "the soul screen reads " + line + ", not " + key + " of " + args);
    }

    /**
     * Only fighting in Bankai counts. In Bankai with no blow yet, after a blow on a cow or a training dummy, and in Shikai
     * after a blow on a zombie, nothing does. A blow on a zombie counts the 200 ticks from it, as a zombie's blow on the
     * soul does; the ticks are written twenty at a time and as the fight ends, so none is lost.
     */
    @GameTest(template = "empty")
    public static void onlyFightingInBankaiCounts(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        Player renji = BankaiReleaseTests.reached(helper, ZanpakutoSpirits.ZABIMARU);
        Mob zombie = stands(helper, EntityType.ZOMBIE);
        BankaiReleaseTests.released(helper, renji, ShikaiEvents.Result.RELEASED, "Shikai");
        strike(renji, zombie);
        counted(helper, renji, now, 5, 0L, 0L, "in Shikai");
        ShikaiEvents.forceSeal(renji, SoulLogic.get(renji), null);

        Player other = BankaiReleaseTests.reached(helper, ZanpakutoSpirits.ZABIMARU);
        BankaiReleaseTests.toBankai(helper, other);
        counted(helper, other, now, 5, 0L, 0L, "with no blow given");
        strike(other, stands(helper, EntityType.COW));
        LivingEntity dummy = helper.spawn(ModEntities.TRAINING_DUMMY.get(), new Vec3(5.5, 1.0, 5.5));
        strike(other, dummy);
        counted(helper, other, now, 5, 0L, 0L, "after a blow on a cow and a dummy");
        zombie.invulnerableTime = 0;
        strike(other, zombie);
        counted(helper, other, now, 25, 25L, 20L, "in a fight");
        counted(helper, other, now + 25, 200, 200L, 200L, "to the fight's end and past it");

        Player struck = BankaiReleaseTests.reached(helper, ZanpakutoSpirits.ZABIMARU);
        BankaiReleaseTests.toBankai(helper, struck);
        struck.hurt(struck.damageSources().mobAttack(zombie), 2.0F);
        counted(helper, struck, now, 7, 7L, 0L, "struck by a zombie");
        ShikaiEvents.forceSeal(struck, SoulLogic.get(struck), null);
        counted(helper, struck, now + 7, 3, 7L, 7L, "sealed");
        helper.succeed();
    }

    private static void strike(Player from, LivingEntity on) {
        on.hurt(from.damageSources().playerAttack(from), 1.0F);
    }

    /**
     * The three stages come at 5, 15 and 40 minutes fought, and with each the Bankai costs 15% less of what it did at first
     * to call and to hold: Shikai's cost and drain stay. The soul screen has the stage and the minutes, none before Bankai.
     * As a stage comes, the soul is told so, once; past the last nothing more is counted.
     */
    @GameTest(template = "empty")
    public static void eachStageMakesTheBankaiCheaper(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        ServerPlayer renji = BankaiReleaseTests.joined(helper, ZanpakutoSpirits.ZABIMARU, new Vec3(1.5, 1.0, 1.5));
        SoulData data = SoulLogic.get(renji);
        ZanpakutoSpirit zabimaru = ZanpakutoTests.spirit(helper, ZanpakutoSpirits.ZABIMARU);
        float cost = ZanpakutoLogic.bankaiReleaseCost(data, zabimaru), drain = ZanpakutoLogic.bankaiDrainPerTick(data, zabimaru);
        float shikai = ZanpakutoLogic.releaseCost(data, zabimaru), held = ZanpakutoLogic.shikaiDrainPerTick(data, zabimaru);
        long[] asks = {0L, 5L, 15L, 40L};
        for (int stage = 0; stage <= BankaiMastery.STAGES; stage++) {
            helper.assertTrue(BankaiMastery.ticksFor(stage) == asks[stage] * 1_200L, "stage " + stage + " asks "
                    + BankaiMastery.ticksFor(stage) + " ticks");
            master(renji, stage);
            double keeps = 1.0 - 0.15 * stage;
            helper.assertTrue(BankaiMastery.stage(data) == stage
                            && Math.abs(ZanpakutoLogic.bankaiReleaseCost(data, zabimaru) - cost * keeps) < 0.01
                            && Math.abs(ZanpakutoLogic.bankaiDrainPerTick(data, zabimaru) - drain * keeps) < 1.0E-4
                            && ZanpakutoLogic.releaseCost(data, zabimaru) == shikai
                            && ZanpakutoLogic.shikaiDrainPerTick(data, zabimaru) == held,
                    "at stage " + stage + " it reads " + BankaiMastery.stage(data) + " and costs "
                            + ZanpakutoLogic.bankaiReleaseCost(data, zabimaru) + " of " + cost);
        }
        reads(helper, data, MASTERED, List.of(3, 3));
        helper.assertTrue(!HellGateTests.done(renji, "bankai_mastered"), "the last stage was marked before it came");
        Milestones.check(renji, data);
        helper.assertTrue(HellGateTests.done(renji, "bankai_mastered"), "the last stage has no advancement");

        BankaiReleaseTests.toBankai(helper, renji);
        strike(renji, stands(helper, EntityType.ZOMBIE));
        long full = BankaiMastery.ticksFor(3);
        counted(helper, renji, now, 40, full, full, "past the last stage");
        data.setZanpakuto(data.zanpakuto().withBankai(data.zanpakuto().bankai().withMastery(BankaiMastery.ticksFor(2) - 20L)));
        reads(helper, data, MASTERY, List.of(1, 3, 14L, 15L));
        counted(helper, renji, now, 40, 18_020L, 18_020L, "over the second stage");
        reads(helper, data, MASTERY, List.of(2, 3, 15L, 40L));
        helper.assertTrue(BankaiReleaseTests.keys(TestPlayers.chat(renji)).stream().filter(RISEN::equals).count() == 1L,
                "the soul was told " + BankaiReleaseTests.keys(TestPlayers.chat(renji)));

        SoulData before = SoulLogic.get(ZanpakutoTests.named(helper, ZanpakutoSpirits.ZABIMARU));
        helper.assertTrue(BankaiMastery.screenLine(before) == null, "before Bankai the screen reads "
                + BankaiMastery.screenLine(before));
        for (String key : List.of(MASTERY, MASTERED, RISEN)) {
            helper.assertTrue(Language.getInstance().has(key), key + " has no words");
        }
        helper.succeed();
    }

    /**
     * The soul's own tick counts it, and `/bleach zanpakuto … bankai mastery` sets it for one that has reached Bankai and
     * says why not for one that has not. Bankai taken away takes the mastery with it.
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void theSoulsOwnTickCountsAndTheCommandSetsIt(GameTestHelper helper) {
        ServerPlayer renji = BankaiReleaseTests.joined(helper, ZanpakutoSpirits.ZABIMARU, new Vec3(1.5, 1.0, 1.5));
        SoulData data = SoulLogic.get(renji);
        renji.addTag("mastery");
        String command = "bleach zanpakuto @a[tag=mastery,limit=1] bankai ";
        List<Component> said = GateTests.run(helper.getLevel(), command + "mastery 2");
        helper.assertTrue(BankaiMastery.stage(data) == 2 && said.size() == 1, "set to 2, the mastery is "
                + BankaiMastery.stage(data) + " and the command said " + said);
        GateTests.run(helper.getLevel(), command + "revoke");
        said = GateTests.run(helper.getLevel(), command + "mastery 1");
        helper.assertTrue(BankaiMastery.ticks(data) == 0L && said.toString().contains("bankai.mastery.none"),
                "with no Bankai, the mastery is " + BankaiMastery.ticks(data) + " ticks and the command said " + said);

        BankaiLogic.reach(data, Component.empty(), helper.getLevel().getGameTime());
        BankaiReleaseTests.toBankai(helper, renji);
        strike(renji, stands(helper, EntityType.ZOMBIE));
        helper.succeedWhen(() -> GateTests.patiently(helper, data.zanpakuto().bankai().masteryTicks() >= 20L,
                "the soul's own ticks have counted " + BankaiMastery.ticks(data)));
    }
}
