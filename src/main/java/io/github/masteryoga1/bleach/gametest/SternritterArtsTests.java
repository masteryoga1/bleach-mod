package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Candice;
import io.github.masteryoga1.bleach.registry.ModEntities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The letters of the Sternritter who came last: Candice's lightning. What all of them share is {@link SternritterTests}'. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SternritterArtsTests {
    private static final Vec3 HERE = new Vec3(7.5, 2.0, 3.5);
    private static final int THEN = TogabitoTests.HURTABLE;

    private SternritterArtsTests() {
    }

    /** A shield turns her javelin and her cut, not her bolt; a javelin that misses stays, and lightning runs between two. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void candicesJavelinsStayInTheGround(GameTestHelper helper) {
        Candice knight = SternritterTests.knight(helper, ModEntities.CANDICE.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 9.5));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(9.0, 2.0, 9.5));
        var level = helper.getLevel();
        helper.runAtTickTime(THEN, () -> {
            knight.setTarget(soul);
            knight.begin(Candice.JAVELIN);
            helper.assertTrue(knight.javelin(level) != null, "no javelin flew");
        });
        helper.runAtTickTime(THEN + 8, () -> {
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth() && knight.rods() == 0, "the javelin did not meet its foe: "
                    + soul.getHealth() + ", " + knight.rods() + " in the ground");
            SternritterTests.heal(soul);
            // Its foe gone from where she aimed, it comes to stand behind.
            soul.setPos(soul.position().add(4.0, 0.0, 0.0));
            knight.javelin(level);
        });
        helper.runAtTickTime(THEN + 20, () -> {
            helper.assertTrue(knight.rods() == 1 && knight.arcs(level).isEmpty(), knight.rods() + " javelins stand in the ground");
            Vec3 middle = soul.position();
            knight.plant(level, middle.add(0.0, 1.0, 3.0));
            knight.plant(level, middle.add(0.0, 1.0, -3.0));
            helper.assertTrue(knight.rods() == 3 && knight.arcs(level).contains(soul) && soul.getHealth() < soul.getMaxHealth()
                    && cow.getHealth() == cow.getMaxHealth(), "lightning did not run between two javelins, or struck a cow");
            SternritterTests.heal(soul);
            for (int i = 0; i < 9; i++) {
                knight.plant(level, middle.add(0.0, 1.0, 3.0));
            }
            helper.assertTrue(knight.rods() == Candice.MOST_RODS, knight.rods() + " javelins stand there at once");
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 200)
    public static void candicesLightningIsNoMatterForAShield(GameTestHelper helper) {
        Candice knight = SternritterTests.knight(helper, ModEntities.CANDICE.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 6.5));
        var level = helper.getLevel();
        // A shield is up some ticks after it is raised.
        helper.runAtTickTime(THEN - 10, () -> {
            soul.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            soul.setYRot(180.0F);
            soul.setYHeadRot(180.0F);
            soul.startUsingItem(InteractionHand.OFF_HAND);
        });
        helper.runAtTickTime(THEN, () -> {
            knight.setTarget(soul);
            knight.begin(Candice.BLADES);
            helper.assertTrue(soul.isBlocking() && knight.cut(level).contains(soul) && soul.getHealth() == soul.getMaxHealth(),
                    "a shield did not turn her cut: " + soul.getHealth());
            helper.assertTrue(knight.bolt(level, soul.position()).contains(soul) && soul.getHealth() < soul.getMaxHealth(),
                    "a shield held off a bolt from the sky");
            float dry = soul.getMaxHealth() - soul.getHealth();
            SternritterTests.heal(soul);
            helper.assertTrue(knight.bolt(level, soul.position().add(4.0, 0.0, 0.0)).isEmpty() && soul.getHealth() == soul.getMaxHealth(),
                    "a bolt four blocks off struck");
            helper.assertTrue(dry > 5.0F, "the bolt did only " + dry);
            soul.stopUsingItem();
            // Between her six wings, and out of them.
            knight.enclose(level, soul.position());
            helper.assertTrue(knight.electrocute(level).contains(soul) && soul.getHealth() < soul.getMaxHealth(), "her wings struck nobody between them");
            SternritterTests.heal(soul);
            soul.setPos(soul.position().add(0.0, 0.0, Candice.WINGS_REACH + 0.5));
            helper.assertTrue(knight.electrocute(level).isEmpty() && soul.getHealth() == soul.getMaxHealth(), "her wings struck one who had left them");
            soul.setPos(soul.position().subtract(0.0, 0.0, Candice.WINGS_REACH + 0.5));
            knight.setNoAi(false);
        });
        // She rides the lightning past her foe, through it.
        helper.runAtTickTime(THEN + 2, () -> {
            Vec3 stood = knight.position();
            knight.setTarget(soul);
            knight.begin(Candice.RIDE);
            helper.assertTrue(knight.ride(level, soul).contains(soul) && soul.getHealth() < soul.getMaxHealth()
                    && knight.position().distanceTo(stood) > 5.0, "her ride went " + knight.position().distanceTo(stood) + " blocks, and left her foe at "
                    + soul.getHealth());
            helper.succeed();
        });
    }
}
