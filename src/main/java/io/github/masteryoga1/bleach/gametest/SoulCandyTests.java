package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.LeftBody;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.Pesquisa;
import io.github.masteryoga1.bleach.soul.SoulForm;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Soul Candy: eaten, refused, fed to an empty body, and what its Gikon does with a body. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SoulCandyTests {
    private SoulCandyTests() {
    }

    /** As {@link #eats(ServerPlayer, double)}, with an ordinary Gikon in the pill. */
    private static ItemStack eats(ServerPlayer soul) {
        return eats(soul, 0.0);
    }

    /**
     * This soul eats a pill of two from its main hand, as holding use does to its end, Kon being in it with this chance;
     * what is left.
     */
    private static ItemStack eats(ServerPlayer soul, double konChance) {
        ItemStack candy = new ItemStack(ModItems.SOUL_CANDY.get(), 2);
        soul.setItemInHand(InteractionHand.MAIN_HAND, candy);
        candy.use(soul.level(), soul, InteractionHand.MAIN_HAND);
        if (soul.isUsingItem()) {
            KidoTests.withConfig(BleachConfig.SOUL_FORM_KON_CHANCE, konChance,
                    () -> candy.finishUsingItem(soul.level(), soul));
            soul.stopUsingItem();
        }
        return candy;
    }

    private static boolean told(ServerPlayer soul, String key) {
        for (Component line : TestPlayers.actionBar(soul)) {
            if (line.getContents() instanceof TranslatableContents words
                    && words.getKey().startsWith("message.bleach.body." + key)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A pill eaten puts the soul out and its body on its feet with a Gikon in it, for one pill, and it answers another who
     * uses it; a soul out already, or with no body of its own, keeps its pill and is told why. Its soul goes back in as into
     * an empty one, though not with the very press it ate with. No Pesquisa feels the body.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void aPillPutsTheSoulOut(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        ServerPlayer other = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.SHINIGAMI, 80.0F));
        helper.assertTrue(eats(soul).getCount() == 1 && told(soul, "left.driven"), "a pill eaten did not put the soul out");
        LeftBody body = LeftBody.standing(soul.getUUID());
        helper.assertTrue(body != null && body.isOf(soul) && body.isDriven() && SoulFormTests.record(soul).driven()
                && body.getBbHeight() > 1.5F, "the body is not on its feet with a Gikon in it: " + body);
        helper.assertTrue(eats(soul).getCount() == 2 && told(soul, "already"), "a soul out of its body spent a pill");
        helper.assertTrue(eats(other).getCount() == 2 && told(other, "gigai.outside"), "a Shinigami spent a pill");
        other.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        other.interactOn(body, InteractionHand.MAIN_HAND);
        helper.assertTrue(told(other, "gikon"), "the Gikon said nothing: " + TestPlayers.actionBar(other));
        helper.assertTrue(!Pesquisa.senses(other, body, helper.getLevel().getGameTime()), "a Pesquisa feels the body");
        soul.interactOn(body, InteractionHand.MAIN_HAND);
        helper.assertTrue(body.isAlive() && SoulFormTests.record(soul).driven(), "the hand it ate with put it back in");
        body.tickCount = LeftBody.SETTLE_TICKS;
        soul.interactOn(body, InteractionHand.MAIN_HAND);
        helper.assertTrue(SoulFormTests.record(soul).equals(BodyRecord.NONE) && body.isRemoved()
                && soul.getMainHandItem().getCount() == 2, "the soul did not go back in, or spent a pill on it");
        helper.succeed();
    }

    /** An empty body fed a pill by its own soul, from either hand, gets up, as hurt as it lay; another's does nothing to it. */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void anEmptyBodyIsFedAPill(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        ServerPlayer other = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        LeftBody body = SoulFormTests.left(helper, soul);
        body.setHealth(7.0F);
        for (ServerPlayer each : new ServerPlayer[] {other, soul}) {
            InteractionHand hand = each == soul ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            each.setItemInHand(hand, new ItemStack(ModItems.SOUL_CANDY.get(), 2));
            KidoTests.withConfig(BleachConfig.SOUL_FORM_KON_CHANCE, 0.0,
                    () -> each.interactOn(body, InteractionHand.MAIN_HAND));
            helper.assertTrue(each.getItemInHand(hand).getCount() == (each == soul ? 1 : 2) && body.isRemoved() == (each == soul),
                    "a body fed by " + (each == soul ? "its soul" : "another") + " left " + each.getItemInHand(hand));
        }
        LeftBody up = LeftBody.standing(soul.getUUID());
        helper.assertTrue(up != null && up.isDriven() && Math.abs(up.getHealth() - 7.0F) < 0.01F
                && SoulLogic.isSpirit(soul), "the fed body is " + up);
        helper.succeed();
    }

    /**
     * A Gikon's body keeps the place its soul left it: that stays on the record as it walks, it is stood there again if it
     * strays far or is laid out anew, on top of what is built there. It runs from a husk.
     */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void aGikonStaysAboutAndRuns(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        helper.assertTrue(eats(soul).getCount() == 1, "the soul did not leave its body");
        LeftBody body = LeftBody.standing(soul.getUUID());
        Vec3 home = SoulFormTests.record(soul).at().orElseThrow().pos();
        body.setPos(home.x + 3.0, home.y, home.z);
        LeftBody.keep(soul, SoulLogic.get(soul));
        helper.assertTrue(SoulFormTests.record(soul).at().orElseThrow().pos().equals(home) && body.getX() > home.x + 2.0,
                "a step away moved its place, or it was brought back for it");
        body.setPos(home.x, home.y + 40.0, home.z);
        LeftBody.keep(soul, SoulLogic.get(soul));
        helper.assertTrue(body.position().distanceTo(home) < 0.01, "it strayed far and stayed at " + body.position());
        BlockPos built = BlockPos.containing(home);
        helper.getLevel().setBlockAndUpdate(built, Blocks.STONE.defaultBlockState());
        body.kill();
        LeftBody.keep(soul, SoulLogic.get(soul));
        LeftBody again = LeftBody.standing(soul.getUUID());
        boolean onTop = again != null && Math.abs(again.getY() - (built.getY() + 1.0)) < 0.01;
        helper.getLevel().removeBlock(built, false);
        helper.assertTrue(onTop, "built over, it stands at " + (again == null ? null : again.position()));
        again.setPos(home.x, home.y, home.z);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, SoulFormTests.HERE.add(1.5, 0.0, 0.0));
        helper.succeedWhen(() -> helper.assertTrue(again.goalSelector.getAvailableGoals().stream()
                .anyMatch(goal -> goal.isRunning() && goal.getGoal() instanceof AvoidEntityGoal<?>),
                "it does not run from a husk " + again.distanceTo(husk) + " blocks off"));
    }

    /**
     * Kon in the pill, the body goes for a Hollow by itself, kicks it away and hurts it, but never kills it, however often;
     * a practice Hollow and any other creature he leaves be, and all of them once the body is badly hurt. He has his say, and a word as his host comes back.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void konKicksButNeverKills(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        helper.assertTrue(eats(soul, 1.0).getCount() == 1 && told(soul, "left.kon"), "no Kon was in the pill");
        LeftBody body = LeftBody.standing(soul.getUUID());
        helper.assertTrue(body.isKon() && SoulFormTests.record(soul).kon()
                && body.chatter().toString().contains("message.bleach.body.kon."), "the body has no Kon in it");
        SpiderHollow prey = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), SoulFormTests.HERE.add(3.0, 0.0, 0.0));
        SpiderHollow practice = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), SoulFormTests.HERE.add(0.0, 0.0, 3.0));
        practice.makePractice(UUID.randomUUID(), helper.getLevel().getGameTime());
        // At once: a practice Hollow no trial keeps is soon gone.
        helper.assertTrue(!body.doHurtTarget(practice) && practice.isAlive() && practice.getDeltaMovement().y < 0.1,
                "he kicked a practice Hollow");
        practice.discard();
        Vec3 stood = prey.position();
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(
                prey.getHealth() < prey.getMaxHealth() && prey.position().distanceTo(stood) > 0.5,
                "the Hollow has " + prey.getHealth() + " health and is " + prey.position().distanceTo(stood) + " off")
        ).thenExecute(() -> {
            for (int kick = 0; kick < 60; kick++) {
                prey.invulnerableTime = 0;
                body.doHurtTarget(prey);
            }
            helper.assertTrue(prey.isAlive() && prey.getHealth() >= 1.0F && prey.getHealth() < 3.0F,
                    "sixty kicks left it " + prey.getHealth() + " health");
            // Not before: he runs from it, and may go on running for as long as this test lasts.
            Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, SoulFormTests.HERE.add(-3.0, 0.0, 0.0));
            helper.assertTrue(!body.doHurtTarget(husk) && husk.getHealth() == husk.getMaxHealth(), "he kicked a husk");
            body.setTarget(prey);
            body.setHealth(body.getMaxHealth() * 0.4F);
        }).thenExecuteAfter(3, () -> {
            helper.assertTrue(body.getTarget() == null, "with less than half its health left he fights on");
            body.tickCount = LeftBody.SETTLE_TICKS;
            helper.assertTrue(SoulForm.goBack(soul, body) == null && TestPlayers.chat(soul).stream()
                    .anyMatch(line -> GateTests.says(line, "message.bleach.body.kon.out", -1)), "Kon went without a word");
        }).thenSucceed();
    }
}
