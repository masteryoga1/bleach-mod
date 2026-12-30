package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Askin;
import io.github.masteryoga1.bleach.entity.Candice;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.DoseEffect;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The letters of the Sternritter who came last: Candice's lightning and Askin's poison. What all of them share is {@link SternritterTests}'. */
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

    /** Each touch of Askin's Gift is a step of the dose: less and less heals, and at the last healing harms. Milk cures it. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void askinsDoseMakesHealingPoison(GameTestHelper helper) {
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 9.5));
        helper.runAtTickTime(THEN, () -> {
            soul.setHealth(300.0F);
            helper.assertTrue(DoseEffect.lay(soul) == 1 && DoseEffect.lay(soul) == 2, "two steps are " + DoseEffect.of(soul));
            soul.heal(20.0F);
            helper.assertTrue(soul.getHealth() == 310.0F, "at two steps 20 healed " + (soul.getHealth() - 300.0F));
            for (int i = 0; i < 4; i++) {
                DoseEffect.lay(soul);
            }
            float had = soul.getHealth();
            soul.heal(20.0F);
            helper.assertTrue(DoseEffect.of(soul) == DoseEffect.MOST && soul.getHealth() == had - 10.0F, "at " + DoseEffect.of(soul)
                    + " steps healing left " + soul.getHealth() + " of " + had);
        });
        // The steps wear off one by one, and take a little of its health as long as they last.
        helper.runAtTickTime(THEN + DoseEffect.STEP_LASTS + 5, () -> {
            helper.assertTrue(DoseEffect.of(soul) == DoseEffect.MOST - 1 && soul.getHealth() < 290.0F, DoseEffect.of(soul)
                    + " steps are left, and " + soul.getHealth() + " health");
            Items.MILK_BUCKET.finishUsingItem(new ItemStack(Items.MILK_BUCKET), helper.getLevel(), soul);
            helper.assertTrue(DoseEffect.of(soul) == 0, "milk left " + DoseEffect.of(soul) + " steps");
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 200)
    public static void askinsGiftReachesOnlyWhoIsThere(GameTestHelper helper) {
        Askin knight = SternritterTests.knight(helper, ModEntities.ASKIN.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 9.5));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(9.0, 2.0, 9.5));
        var level = helper.getLevel();
        helper.runAtTickTime(THEN, () -> {
            knight.setTarget(soul);
            knight.begin(Askin.BALL);
            helper.assertTrue(knight.ball(level) != null, "no ball flew");
        });
        helper.runAtTickTime(THEN + 20, () -> {
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth() && DoseEffect.of(soul) == 1 && cow.getHealth() == cow.getMaxHealth()
                    && DoseEffect.of(cow) == 0, "the ball left its foe " + soul.getHealth() + " health and " + DoseEffect.of(soul) + " steps");
            SternritterTests.heal(soul);
            soul.removeAllEffects();
            // The ring kills one point: whoever has left it is safe.
            Vec3 eyes = soul.getEyePosition();
            helper.assertTrue(knight.close(level, eyes.add(2.5, 0.0, 0.0)).isEmpty() && !soul.hasEffect(MobEffects.BLINDNESS)
                    && knight.close(level, eyes).contains(soul) && soul.hasEffect(MobEffects.BLINDNESS), "the ring did not close on one point alone");
            helper.assertTrue(knight.cloud(level).isEmpty(), "the cloud reached six blocks");
            SternritterTests.heal(soul);
            soul.removeAllEffects();
            knight.pool(level, soul.position());
            helper.assertTrue(knight.pools() == 1, "no pool lies there");
            knight.setNoAi(false);
            knight.setTarget(null);
        });
        helper.runAtTickTime(THEN + 20 + 50, () -> {
            helper.assertTrue(DoseEffect.of(soul) >= 2 && DoseEffect.of(cow) == 0, "the pool laid " + DoseEffect.of(soul) + " steps on who stands in it, "
                    + DoseEffect.of(cow) + " on a cow");
            helper.succeed();
        });
    }

    /** The same blow does less and less to him, and at last nothing; another weapon, or a rest, is as good as ever. */
    @GameTest(template = "field", timeoutTicks = 500)
    public static void askinGetsUsedToAWeapon(GameTestHelper helper) {
        Askin knight = SternritterTests.knight(helper, ModEntities.ASKIN.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 6.5));
        var level = helper.getLevel();
        ServerPlayer other = SternritterTests.hardy(helper, new Vec3(9.5, 2.0, 6.5));
        var blow = soul.damageSources().playerAttack(soul);
        float[] did = new float[Askin.USED_TO_IT];
        helper.runAtTickTime(THEN - 1, () -> soul.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD)));
        for (int i = 0; i < did.length; i++) {
            int now = i;
            // Two at once count for one.
            helper.runAtTickTime(THEN + 5L * i, () -> did[now] = struck(knight, soul) + 0.0F * struck(knight, soul));
        }
        helper.runAtTickTime(THEN + 50, () -> {
            float first = did[0];
            helper.assertTrue(first > did[1] && did[1] > did[8] && did[8] > 0.0F, "the first blow did " + first + ", the second " + did[1]
                    + ", the ninth " + did[8]);
            other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            helper.assertTrue(knight.usedTo(blow) == Askin.USED_TO_IT && struck(knight, soul) == 0.0F, "after ten blows he is used to "
                    + knight.usedTo(blow));
            helper.assertTrue(struck(knight, other) == first, "he was used to another's sword as well");
            helper.assertTrue(knight.usedTo(blow) == Askin.USED_TO_IT, "another's blow made him forget the first's");
            soul.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
            helper.assertTrue(struck(knight, soul) == first, "another weapon did less to him");
            soul.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            helper.assertTrue(knight.usedTo(blow) == Askin.USED_TO_IT - 3, "another weapon left him used to " + knight.usedTo(blow));
            // The great ball breaks once enough of his health is gone, not before.
            knight.setHealth(knight.getMaxHealth());
            knight.deluxe(level);
            knight.setNoAi(false);
        });
        helper.runAtTickTime(THEN + 55, () -> {
            helper.assertTrue(knight.inDeluxe(), "the great ball broke of itself");
            knight.setHealth(knight.getMaxHealth() * 0.91F);
        });
        helper.runAtTickTime(THEN + 58, () -> helper.assertTrue(!knight.inDeluxe(), "nothing broke the great ball"));
        helper.runAtTickTime(THEN + 280, () -> {
            helper.assertTrue(knight.usedTo(soul.damageSources().playerAttack(soul)) == 0, "a rest left him used to the sword");
            helper.succeed();
        });
    }

    /** What one blow of ten, with what the soul has in hand, takes off him. */
    private static float struck(Askin knight, ServerPlayer soul) {
        float had = knight.getHealth();
        knight.invulnerableTime = 0;
        knight.hurt(soul.damageSources().playerAttack(soul), 10.0F);
        return had - knight.getHealth();
    }
}
