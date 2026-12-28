package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.LeftBody;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.network.GateKeyPayload;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.DutyEvents;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.GargantaEvents;
import io.github.masteryoga1.bleach.soul.GrandFisherComing;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.JinzenLogic;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.Pesquisa;
import io.github.masteryoga1.bleach.soul.ReiatsuEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShinigamiEvents;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulOffer;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.TravelEvents;
import io.github.masteryoga1.bleach.soul.TravelLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the gigai: set down, got into and out of, folded, replaced and broken, and what it shuts away. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GigaiTests {
    private GigaiTests() {
    }

    /** This soul uses a gigai on the top of the floor here; whether it lies there now, the item spent on it. */
    private static boolean setsDown(GameTestHelper helper, ServerPlayer soul, Vec3 spot) {
        ItemStack gigai = new ItemStack(ModItems.GIGAI.get());
        soul.setItemInHand(InteractionHand.MAIN_HAND, gigai);
        Vec3 at = helper.absoluteVec(spot);
        gigai.useOn(new UseOnContext(soul, InteractionHand.MAIN_HAND,
                new BlockHitResult(at, Direction.UP, BlockPos.containing(at).below(), false)));
        LeftBody body = LeftBody.standing(soul.getUUID());
        boolean lies = body != null && body.isAlive() && body.isGigai() && body.position().closerThan(at, 0.1);
        helper.assertTrue(lies == gigai.isEmpty(), "a gigai " + (lies ? "lies there and is" : "refused is not") + " in hand");
        soul.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return lies;
    }

    /** This soul gets into its gigai, which has lain there a while; that it is in it. */
    static void getsIn(GameTestHelper helper, ServerPlayer soul) {
        LeftBody body = LeftBody.standing(soul.getUUID());
        body.tickCount = LeftBody.SETTLE_TICKS;
        soul.interactOn(body, InteractionHand.MAIN_HAND);
        helper.assertTrue(SoulFormTests.record(soul).equals(BodyRecord.WORN) && body.isRemoved() && !SoulLogic.isSpirit(soul),
                "it is not in its gigai, but " + SoulFormTests.record(soul) + ", told " + TestPlayers.actionBar(soul));
    }

    /** How often this soul was told this line on its action bar. */
    private static long told(ServerPlayer soul, String key) {
        return TestPlayers.actionBar(soul).stream()
                .filter(line -> GateTests.says(line, "message.bleach.body." + key, -1)).count();
    }

    /**
     * A Shinigami and a soul that has passed on set a gigai down, get in, and are no spirits; the release key gets them out
     * with bare hands, their health their own throughout; sneaking, they fold it up. A living Human and a Plus can do
     * nothing with one, nor anyone while soul form is off, though one in a gigai still gets out.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void intoAGigaiAndOut(GameTestHelper helper) {
        for (SoulState state : List.of(SoulState.HUMAN, SoulState.PLUS)) {
            ServerPlayer soul = SoulFormTests.joined(helper, ShinigamiTests.soul(state, 80.0F));
            helper.assertTrue(!setsDown(helper, soul, SoulFormTests.THERE) && told(soul, "gigai.none") == 1,
                    "a " + state + " set a gigai down, or was told " + TestPlayers.actionBar(soul));
        }
        for (SoulState state : List.of(SoulState.SHINIGAMI, SoulState.RUKONGAI)) {
            ServerPlayer soul = SoulFormTests.joined(helper, ShinigamiTests.soul(state, 80.0F));
            KidoTests.withConfig(BleachConfig.SOUL_FORM_ENABLED, false, () -> helper.assertTrue(
                    !setsDown(helper, soul, SoulFormTests.THERE), "with soul form off a gigai was set down"));
            soul.setHealth(9.0F);
            helper.assertTrue(setsDown(helper, soul, SoulFormTests.THERE) && SoulLogic.isSpirit(soul),
                    "a " + state + " set no gigai down: " + TestPlayers.actionBar(soul));
            LeftBody.standing(soul.getUUID()).setHealth(3.0F);
            getsIn(helper, soul);
            helper.assertTrue(soul.position().closerThan(helper.absoluteVec(SoulFormTests.THERE), 0.1)
                    && soul.getHealth() == 9.0F && !setsDown(helper, soul, SoulFormTests.HERE)
                    && told(soul, "gigai.worn") == 1, "in it its health is " + soul.getHealth() + ", at " + soul.position());
            soul.setOnGround(true);
            KidoTests.withConfig(BleachConfig.SOUL_FORM_ENABLED, false,
                    () -> ShikaiEvents.onKey(soul, ZanpakutoKey.RELEASE));
            LeftBody body = LeftBody.standing(soul.getUUID());
            helper.assertTrue(SoulLogic.isSpirit(soul) && body != null && body.isGigai() && !body.isDriven()
                            && body.healthShare() == 1.0F && soul.getHealth() == 9.0F && told(soul, "gigai.left") == 1,
                    "the release key left it " + SoulFormTests.record(soul) + ", told " + TestPlayers.actionBar(soul));
            body.tickCount = LeftBody.SETTLE_TICKS;
            soul.setShiftKeyDown(true);
            soul.interactOn(body, InteractionHand.MAIN_HAND);
            soul.setShiftKeyDown(false);
            helper.assertTrue(body.isRemoved() && SoulFormTests.record(soul).equals(BodyRecord.NONE)
                    && soul.getInventory().countItem(ModItems.GIGAI.get()) == 1, "it was not folded up");
        }
        helper.succeed();
    }

    /**
     * Getting in ends a Shikai, a released reiatsu and a gate being turned, and in it no key, spell, step, Jinzen or Konsō does anything but say
     * so, and an offer made before is worth nothing; out of it again each works.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void aGigaiShutsEveryArtAway(GameTestHelper helper) {
        ServerPlayer soul = BankaiReleaseTests.joined(helper, ZanpakutoSpirits.ZABIMARU, SoulFormTests.HERE);
        SoulData data = SoulLogic.get(soul);
        SoulFormTests.stood(helper, soul, data);
        data.setLevel(Stat.HOHO, 50);
        long now = helper.getLevel().getGameTime();
        ItemStack blade = soul.getMainHandItem().copy();
        helper.assertTrue(setsDown(helper, soul, SoulFormTests.THERE), "no gigai was set down");
        soul.setItemInHand(InteractionHand.MAIN_HAND, blade);
        ShikaiEvents.onKey(soul, ZanpakutoKey.RELEASE);
        data.setReiatsuReleased(true);
        helper.assertTrue(BankaiReleaseTests.stage(soul.getMainHandItem()) == ZanpakutoStage.SHIKAI, "no Shikai came");
        // Turned and let go, so that the turn after it is known to have begun.
        helper.assertTrue(TravelEvents.onKey(soul, GateKeyPayload.GateKey.PRESS, now) == null
                && TravelEvents.onKey(soul, GateKeyPayload.GateKey.CANCEL, now) == TravelLogic.Refusal.SLIPPED
                && TravelEvents.onKey(soul, GateKeyPayload.GateKey.PRESS, now) == null, "no gate was turned");
        ServerPlayer lost = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.PLUS, 20.0F));
        helper.assertTrue(ShinigamiEvents.offer(soul, lost, SoulOffer.Kind.KONSO), "no Konsō was offered");
        getsIn(helper, soul);
        helper.assertTrue(TravelEvents.onKey(soul, GateKeyPayload.GateKey.RELEASE, now) == null, "the gate still turns");
        helper.assertTrue(ShinigamiEvents.accept(lost, soul) && SoulLogic.get(lost).state() == SoulState.PLUS,
                "a Konsō offered before was given from the gigai");
        helper.assertTrue(BankaiReleaseTests.stage(soul.getMainHandItem()) == ZanpakutoStage.SEALED
                && !data.isReiatsuReleased(), "its Shikai or its pressure went on in the gigai");
        PlusSpirit plus = helper.spawn(ModEntities.PLUS.get(), SoulFormTests.HERE);
        List<Runnable> arts = List.of(() -> ShikaiEvents.onKey(soul, ZanpakutoKey.TECHNIQUE_PRESS),
                () -> ShikaiEvents.onKey(soul, ZanpakutoKey.MASK), () -> FlashStep.perform(soul, 1.0F, 0.0F),
                () -> ReiatsuEvents.toggleRelease(soul), () -> ShinigamiEvents.konsoPlus(soul, plus));
        soul.tickCount += 200;
        for (int art = 0; art < arts.size(); art++) {
            Vec3 at = soul.position();
            arts.get(art).run();
            helper.assertTrue(told(soul, "gigai.shut") == art + 1 && soul.position().equals(at) && !plus.isDeparting()
                    && !data.isReiatsuReleased(), "art " + art + " was not shut away: " + TestPlayers.actionBar(soul));
        }
        helper.assertTrue(KidoLogic.mayCast(soul, data, now, KidoLogic.Form.NAME) == KidoLogic.Refusal.GIGAI
                        && KidoLogic.mayCast(soul, data, now, KidoLogic.Form.CHANT) == KidoLogic.Refusal.GIGAI
                        && "gigai".equals(JinzenLogic.refusal(soul, data, soul.getMainHandItem(), now)),
                "a spell or Jinzen is not shut away");
        soul.setOnGround(true);
        ShikaiEvents.onKey(soul, ZanpakutoKey.RELEASE);
        helper.assertTrue(SoulLogic.isSpirit(soul)
                        && BankaiReleaseTests.stage(soul.getMainHandItem()) == ZanpakutoStage.SEALED
                        && KidoLogic.mayCast(soul, data, now, KidoLogic.Form.NAME) == null
                        && JinzenLogic.refusal(soul, data, soul.getMainHandItem(), now) == null
                        && ShinigamiEvents.konsoPlus(soul, plus), "out of it an art is still shut away");
        helper.succeed();
    }

    /** A gigai broken while it lies empty is gone, its soul told and unharmed; a new one set down takes an old one's place. */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void anEmptyGigaiBreaks(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.SHINIGAMI, 80.0F));
        helper.assertTrue(setsDown(helper, soul, SoulFormTests.HERE), "no gigai was set down");
        LeftBody first = LeftBody.standing(soul.getUUID());
        helper.assertTrue(setsDown(helper, soul, SoulFormTests.THERE) && first.isRemoved() && told(soul, "gigai.replaced") == 1,
                "the first gigai is there still, or its soul was told " + TestPlayers.actionBar(soul));
        LeftBody second = LeftBody.standing(soul.getUUID());
        second.hurt(helper.getLevel().damageSources().lava(), 1000.0F);
        helper.assertTrue(SoulFormTests.record(soul).equals(BodyRecord.NONE) && soul.getHealth() == soul.getMaxHealth()
                        && SoulLogic.get(soul).state() == SoulState.SHINIGAMI && TestPlayers.chat(soul).stream()
                        .anyMatch(line -> GateTests.says(line, "message.bleach.body.gigai.broken", -1)),
                "a gigai broken left its soul " + SoulFormTests.record(soul) + ", told " + TestPlayers.chat(soul));
        helper.succeed();
    }

    /** Whether Hollows, Arrancar, Grand Fisher, a tear, a Pesquisa and the Shinigami on duty would each find this soul now. */
    private static List<Boolean> found(ServerPlayer soul, ServerPlayer hollow, long now) {
        SoulData data = SoulLogic.get(soul);
        // Past the grace a player who has just joined is given.
        long later = now + 100_000L;
        List<Boolean> found = new ArrayList<>();
        ShriekerComingTests.inPlay(soul.serverLevel(), () -> found.addAll(List.of(HollowLogic.isPrey(soul),
                ArrancarNpcLogic.isPrey(soul), GrandFisherComing.hunts(soul), GargantaEvents.mayArriveInPlay(soul, data, later),
                Pesquisa.senses(hollow, soul, now), DutyEvents.dueHome(data, Level.OVERWORLD, false, now - 10_000_000L, now))));
        return found;
    }

    /**
     * In a gigai a soul is found by nobody that hunts, feels or fetches souls, a hunt begun before included, and refills
     * faster; out of it, by all.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void nobodyFindsASoulInAGigai(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        ServerPlayer soul = SoulFormTests.joined(helper, ShinigamiTests.student(300.0F));
        ServerPlayer hollow = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.HOLLOW, 80.0F));
        helper.assertTrue(setsDown(helper, soul, SoulFormTests.THERE), "no gigai was set down");
        double refill = ShinigamiLogic.regenMultiplier(soul, SoulLogic.get(soul), now);
        helper.assertTrue(found(soul, hollow, now).equals(Collections.nCopies(6, true)),
                "out of its gigai it is found by " + found(soul, hollow, now));
        Hollow hunter = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), SoulFormTests.HERE);
        hunter.setTarget(soul);
        helper.assertTrue(hunter.getTarget() == soul, "the Hollow would not hunt it");
        getsIn(helper, soul);
        helper.assertTrue(hunter.getTarget() == null, "the Hollow that hunted it still does");
        hunter.discard();
        helper.assertTrue(found(soul, hollow, now).equals(Collections.nCopies(6, false)),
                "in its gigai it is found by " + found(soul, hollow, now));
        helper.assertTrue(Math.abs(ShinigamiLogic.regenMultiplier(soul, SoulLogic.get(soul), now) - refill * 1.5) < 1.0E-6,
                "in its gigai it refills " + ShinigamiLogic.regenMultiplier(soul, SoulLogic.get(soul), now) + " times as fast");
        AdvancementHolder earned = helper.getLevel().getServer().getAdvancements().get(BleachMod.id("gigai"));
        helper.assertTrue(earned != null && soul.getAdvancements().getOrStartProgress(earned).isDone(), "no advancement");
        helper.succeed();
    }

    /**
     * A lesser blow hurts a soul in a gigai as any. One that would kill it breaks the gigai, and leaves the soul out of it
     * at half its health; a totem in hand goes first, and the void takes both.
     */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void aKillingBlowBreaksTheGigai(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.SHINIGAMI, 80.0F));
        DamageSources sources = helper.getLevel().damageSources();
        helper.assertTrue(setsDown(helper, soul, SoulFormTests.THERE), "no gigai was set down");
        getsIn(helper, soul);
        // A joined player cannot be hurt for its first 60 ticks of its own.
        helper.runAfterDelay(65L, () -> {
            strike(soul, sources.lava(), 4.0F);
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth() && SoulFormTests.record(soul).equals(BodyRecord.WORN),
                    "a lesser blow broke the gigai, or did nothing");
            soul.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            strike(soul, sources.lava(), 1000.0F);
            helper.assertTrue(soul.isAlive() && soul.getOffhandItem().isEmpty() && SoulFormTests.record(soul).equals(BodyRecord.WORN),
                    "with a totem in hand it was left " + SoulFormTests.record(soul) + ", holding " + soul.getOffhandItem());
            soul.removeAllEffects();
            soul.setAbsorptionAmount(0.0F);
            strike(soul, sources.lava(), 1000.0F);
            helper.assertTrue(soul.isAlive() && soul.getHealth() == soul.getMaxHealth() / 2.0F && SoulLogic.isSpirit(soul)
                            && SoulFormTests.record(soul).equals(BodyRecord.NONE) && TestPlayers.chat(soul).stream()
                            .anyMatch(line -> GateTests.says(line, "message.bleach.body.gigai.burst", -1)),
                    "a killing blow left it " + SoulFormTests.record(soul) + " at " + soul.getHealth());
            helper.assertTrue(setsDown(helper, soul, SoulFormTests.THERE), "no second gigai was set down");
            getsIn(helper, soul);
            strike(soul, sources.genericKill(), Float.MAX_VALUE);
            helper.assertTrue(soul.isDeadOrDying(), "the gigai took what nothing withstands");
            helper.succeed();
        });
    }

    private static void strike(ServerPlayer soul, DamageSource source, float amount) {
        soul.invulnerableTime = 0;
        soul.hurt(source, amount);
    }
}
