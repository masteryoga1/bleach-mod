package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.AdvancedArt;
import io.github.masteryoga1.bleach.soul.Crests;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Senka: where the step ends, what the thrusts do and leave, and what keeps it from being done. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SenkaTests {
    private SenkaTests() {
    }

    private static SoulData soul(int hoho, int zanjutsu) {
        SoulData soul = ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F);
        soul.setLevel(Stat.HOHO, hoho);
        soul.setLevel(Stat.ZANJUTSU, zanjutsu);
        return soul;
    }

    /** A soul at {@link SoulFormTests#HERE} that looks at this body, with a nameless zanpakutō in hand. */
    private static ServerPlayer facing(GameTestHelper helper, ServerPlayer soul, LivingEntity foe) {
        Vec3 from = helper.absoluteVec(SoulFormTests.HERE);
        soul.teleportTo(from.x, from.y, from.z);
        soul.setOnGround(true);
        soul.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
        soul.lookAt(EntityAnchorArgument.Anchor.EYES, foe.getEyePosition());
        looked(soul);
        return soul;
    }

    /** What a soul looks at is found by where it looked a tick ago. */
    private static void looked(ServerPlayer soul) {
        soul.setYHeadRot(soul.getYRot());
        soul.setOldPosAndRot();
        soul.yHeadRotO = soul.getYHeadRot();
    }

    /** Turns a body's trunk to this soul, or away from it. */
    private static void turn(LivingEntity foe, ServerPlayer soul, boolean away) {
        Vec3 way = soul.position().subtract(foe.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z)) + (away ? 180.0F : 0.0F);
        foe.setYRot(yaw);
        foe.setYBodyRot(yaw);
        foe.setYHeadRot(yaw);
        foe.setOnGround(true);
    }

    /** Presses the key: what it cost in reiryoku. */
    private static float press(ServerPlayer soul) {
        float before = SoulLogic.get(soul).reiryoku();
        AdvancedArt.onKey(soul);
        return before - SoulLogic.get(soul).reiryoku();
    }

    /**
     * It ends at the foe's back, as near as a blade reaches, looking at it; both thrusts strike, and they leave the foe a
     * quarter weaker for six seconds. Within the wait the key does nothing.
     */
    @GameTest(template = "field", batch = "senka", timeoutTicks = 200)
    public static void itStepsBehindAndThrustsTwice(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, soul(20, 15));
        Husk foe = WhirlTests.husk(helper, 8.25, 4.0);
        facing(helper, soul, foe);
        turn(foe, soul, false);
        // The blade counts from the soul's next tick on.
        helper.runAfterDelay(3, () -> thrustsTwice(helper, soul, foe));
    }

    private static void thrustsTwice(GameTestHelper helper, ServerPlayer soul, Husk foe) {
        float reiatsu = SoulLogic.reiatsu(foe);
        double strength = foe.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double thrust = 0.75 * soul.getAttributeValue(Attributes.ATTACK_DAMAGE) * SoulLogic.zanjutsuMultiplier(SoulLogic.get(soul));
        HollowPlayerTests.assertClose(helper, press(soul), 24.0, "Senka's price");
        Vec3 way = foe.getEyePosition().subtract(soul.getEyePosition());
        helper.assertTrue(Crests.Side.of(foe, soul.position()) == Crests.Side.BACK && way.horizontalDistance() < 1.6
                && soul.getLookAngle().dot(way.normalize()) > 0.8, "it ended at " + soul.position() + " looking "
                + soul.getLookAngle() + ", the foe at " + foe.position());
        HollowPlayerTests.assertClose(helper, 100.0 - foe.getHealth(), 2.0 * thrust, "what the two thrusts took");
        HollowPlayerTests.assertClose(helper, SoulLogic.reiatsu(foe), 0.75 * reiatsu, "the foe's reiatsu");
        HollowPlayerTests.assertClose(helper, foe.getAttributeValue(Attributes.ATTACK_DAMAGE), 0.75 * strength, "its strength");
        float health = foe.getHealth();
        facing(helper, soul, foe);
        helper.assertTrue(press(soul) == 0.0F && foe.getHealth() == health, "it was done again within the wait");
        helper.runAfterDelay(125, () -> {
            helper.assertTrue(!foe.hasEffect(ModEffects.SAKETSU) && SoulLogic.reiatsu(foe) == reiatsu, "it never healed");
            helper.succeed();
        });
    }

    /** Another player loses a fifth of its reiryoku by it, and gets none back meanwhile. */
    @GameTest(template = "field", batch = "senka", timeoutTicks = 120)
    public static void itSealsAnotherSoul(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, soul(20, 15));
        ServerPlayer other = SoulFormTests.joined(helper, soul(0, 0));
        // Nothing hurts a player for its first 60 ticks.
        helper.runAfterDelay(65, () -> {
            Vec3 at = helper.absoluteVec(new Vec3(8.25, 2.0, 4.0));
            other.teleportTo(at.x, at.y, at.z);
            facing(helper, soul, other);
            turn(other, soul, false);
            SoulData his = SoulLogic.get(other);
            his.setReiryoku(200.0F);
            helper.assertTrue(SoulEvents.mayRegenerate(other, his), "he got no reiryoku back before");
            boolean pvp = helper.getLevel().getServer().isPvpAllowed();
            helper.getLevel().getServer().setPvpAllowed(true);
            try {
                press(soul);
            } finally {
                helper.getLevel().getServer().setPvpAllowed(pvp);
            }
            helper.assertTrue(other.hasEffect(ModEffects.SAKETSU), "he was not pierced: " + TestPlayers.actionBar(soul));
            HollowPlayerTests.assertClose(helper, his.reiryoku(), 160.0, "his reiryoku");
            HollowPlayerTests.assertClose(helper, SoulLogic.reiatsu(other), 150.0, "his reiatsu");
            helper.assertFalse(SoulEvents.mayRegenerate(other, his, helper.getLevel().getGameTime() + 10L), "it comes back meanwhile");
            helper.succeed();
        });
    }

    /** Unlearned, unarmed, bound, with nobody in sight or no room behind the foe, it is not done and costs nothing. */
    @GameTest(template = "field", batch = "senka", timeoutTicks = 60)
    public static void whatKeepsItFromBeingDone(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, soul(20, 14));
        Husk foe = WhirlTests.husk(helper, 8.25, 4.35);
        facing(helper, soul, foe);
        turn(foe, soul, false);
        refused(helper, soul, foe, "a soul with Zanjutsu 14");
        SoulLogic.get(soul).setLevel(Stat.ZANJUTSU, 15);
        soul.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        refused(helper, soul, foe, "an empty hand");
        facing(helper, soul, foe);
        for (var bind : List.of(ModEffects.BAKUDO_BOUND, ModEffects.BAKUDO_HELD, ModEffects.GRITZ)) {
            soul.addEffect(new MobEffectInstance(bind, 100));
            refused(helper, soul, foe, bind.getId() + "");
            soul.removeEffect(bind);
        }
        soul.setXRot(-80.0F);
        looked(soul);
        refused(helper, soul, foe, "a look at the sky");
        facing(helper, soul, foe);
        for (BlockPos pane : BlockPos.betweenClosed(6, 2, 6, 10, 5, 6)) {
            helper.setBlock(pane, pane.getX() == 8 && pane.getY() == 3 ? Blocks.AIR : Blocks.STONE);
        }
        soul.lookAt(EntityAnchorArgument.Anchor.EYES, foe.getEyePosition());
        refused(helper, soul, foe, "a look through a window");
        helper.assertTrue(TestPlayers.actionBar(soul).stream().anyMatch(line -> GateTests.says(line, "message.bleach.senka.no_way", -1)),
                "it did not see the foe through the window: " + TestPlayers.actionBar(soul));
        for (BlockPos pane : BlockPos.betweenClosed(6, 2, 6, 10, 5, 6)) {
            helper.setBlock(pane, Blocks.AIR);
        }
        for (int x = 7; x <= 9; x++) {
            for (int y = 2; y <= 4; y++) {
                helper.setBlock(new BlockPos(x, y, 3), Blocks.STONE);
            }
        }
        refused(helper, soul, foe, "a foe with its back to a wall");
        turn(foe, soul, true);
        helper.assertTrue(press(soul) > 0.0F && Crests.Side.of(foe, soul.position()) == Crests.Side.BACK,
                "one that turned its back was not stepped behind");
        helper.succeed();
    }

    /**
     * A foe that stands higher is reached, by a step that need not climb to it on foot; but not with its back to a drop of
     * more than three blocks.
     */
    @GameTest(template = "field", batch = "senka", timeoutTicks = 60)
    public static void onALedge(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, soul(20, 15));
        for (BlockPos stone : BlockPos.betweenClosed(6, 2, 4, 10, 5, 4)) {
            helper.setBlock(stone, Blocks.STONE);
        }
        helper.setBlock(new BlockPos(8, 1, 8), Blocks.DIRT_PATH);
        Husk foe = WhirlTests.husk(helper, 8.25, 4.35);
        foe.setPos(helper.absoluteVec(new Vec3(8.25, 6.0, 4.35)));
        facing(helper, soul, foe);
        turn(foe, soul, false);
        refused(helper, soul, foe, "a foe with its back to a drop");
        for (BlockPos stone : BlockPos.betweenClosed(6, 2, 2, 10, 4, 3)) {
            helper.setBlock(stone, Blocks.STONE);
        }
        helper.assertTrue(press(soul) > 0.0F && Crests.Side.of(foe, soul.position()) == Crests.Side.BACK
                && soul.getY() >= foe.getY() - 1.0, "it is at " + soul.position() + ", told " + TestPlayers.actionBar(soul));
        helper.succeed();
    }

    /** One that sits in a boat is stepped behind too, and one that falls keeps how far it has fallen. */
    @GameTest(template = "field", batch = "senka", timeoutTicks = 60)
    public static void aFoeInABoat(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, soul(20, 15));
        Husk foe = WhirlTests.husk(helper, 8.25, 4.0);
        Boat boat = helper.spawn(EntityType.BOAT, new Vec3(8.25, 2.0, 4.0));
        helper.assertTrue(foe.startRiding(boat, true), "the husk would not sit");
        facing(helper, soul, foe);
        turn(foe, soul, false);
        foe.setOnGround(false);
        soul.setOnGround(false);
        soul.fallDistance = 7.0F;
        helper.assertTrue(press(soul) > 0.0F && Crests.Side.of(foe, soul.position()) == Crests.Side.BACK
                && !soul.getBoundingBox().intersects(boat.getBoundingBox()), "it is at " + soul.position() + ", told "
                + TestPlayers.actionBar(soul));
        helper.assertTrue(soul.fallDistance == 7.0F, "its fall was broken: " + soul.fallDistance);
        helper.succeed();
    }

    private static void refused(GameTestHelper helper, ServerPlayer soul, Husk foe, String who) {
        Vec3 stood = soul.position();
        helper.assertTrue(press(soul) == 0.0F && soul.position().equals(stood) && foe.getHealth() == 100.0F, who + " did it");
    }
}
