package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.AsNodt;
import io.github.masteryoga1.bleach.entity.Bambietta;
import io.github.masteryoga1.bleach.entity.BazzB;
import io.github.masteryoga1.bleach.entity.James;
import io.github.masteryoga1.bleach.entity.MaskDeMasculine;
import io.github.masteryoga1.bleach.entity.Sternritter;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.FearEffect;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Sternritter: what they share, the telling of an art and the Vollständig, and each one's letter. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SternritterTests {
    private static final Vec3 HERE = new Vec3(7.5, 2.0, 3.5);

    private SternritterTests() {
    }

    /** One of this type standing here, set up, with no will of its own. */
    static <T extends Sternritter> T knight(GameTestHelper helper, EntityType<T> type, Vec3 at) {
        T knight = helper.spawnWithNoFreeWill(type, at);
        // Without free will it would still pick a foe, and fight it.
        knight.setNoAi(true);
        return knight;
    }

    @GameTest(template = "field")
    public static void aSternritterIsSetUpAndSaved(GameTestHelper helper) {
        for (EntityType<? extends Sternritter> type : ModEntities.sternritter()) {
            Sternritter knight = knight(helper, type, HERE);
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(knight.getMaxHealth() >= 300.0F && knight.getHealth() == knight.getMaxHealth()
                        && SoulKind.of(knight) == SoulKind.QUINCY && SoulLogic.reiatsu(knight) >= 2000.0F && !knight.released()
                        && knight.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.WANDENREICH_COAT.get()) != (knight instanceof MaskDeMasculine), knight + " is not set up");
                Set<String> names = new HashSet<>();
                for (Sternritter.Art art : knight.arts()) {
                    helper.assertTrue(names.add(art.name()) && art.tell() >= 14 && art.ticks() > art.tell(), art + " comes untold, or twice");
                }
                helper.assertTrue(knight.arts().getFirst() == Sternritter.RELEASE && knight.arts().size() >= 4, "too few arts");
                knight.setReleased(true);
                knight.setHealth(100.0F);
                CompoundTag saved = new CompoundTag();
                knight.saveWithoutId(saved);
                Sternritter loaded = type.create(helper.getLevel());
                loaded.load(saved);
                helper.assertTrue(loaded.released() && Math.abs(loaded.getHealth() - 100.0F) < 0.5F, "it came back at "
                        + loaded.getHealth() + ", released: " + loaded.released());
                knight.discard();
            });
        }
        helper.runAfterDelay(4, helper::succeed);
    }

    @GameTest(template = "field", timeoutTicks = 120)
    public static void atHalfItsHealthItPutsOnItsVollstandig(GameTestHelper helper) {
        BazzB knight = helper.spawn(ModEntities.BAZZ_B.get(), HERE);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(knight.art() == null && !knight.released(), "it began at once");
            knight.setHealth(knight.getMaxHealth() * 0.4F);
        });
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(knight.art() == Sternritter.RELEASE && !knight.released(), "it does not release: " + knight.art());
            helper.assertTrue(!knight.hurt(helper.getLevel().damageSources().generic(), 50.0F), "it is harmed as it releases");
        });
        helper.runAfterDelay(15 + Sternritter.RELEASE.ticks(), () -> {
            helper.assertTrue(knight.released() && knight.art() != Sternritter.RELEASE, "its Vollständig is not on");
            helper.assertTrue(knight.hurt(helper.getLevel().damageSources().generic(), 5.0F), "nothing harms it any more");
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 160)
    public static void bazzBsFingersBurn(GameTestHelper helper) {
        BazzB knight = knight(helper, ModEntities.BAZZ_B.get(), HERE);
        ServerPlayer soul = hardy(helper, new Vec3(7.5, 2.0, 9.5));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(7.5, 2.0, 5.5));
        var level = helper.getLevel();
        helper.runAtTickTime(TogabitoTests.HURTABLE, () -> {
            knight.setTarget(soul);
            knight.begin(BazzB.FINGER_1);
            helper.assertTrue(knight.line(level).contains(soul) && soul.getHealth() < soul.getMaxHealth() && soul.isOnFire()
                    && cow.getHealth() == cow.getMaxHealth(), "one finger did not burn his foe, or burnt a cow");
            heal(soul);
            knight.begin(BazzB.FINGER_4);
            helper.assertTrue(knight.sweep(level).contains(soul) && soul.getHealth() < soul.getMaxHealth(), "the sword did not reach 6 blocks");
            heal(soul);
            // Aside of where he aimed, his line passes.
            soul.setPos(soul.position().add(3.0, 0.0, 0.0));
            helper.assertTrue(knight.line(level).isEmpty(), "his line turned after his foe");
            soul.setPos(soul.position().subtract(3.0, 0.0, 0.0));
            knight.begin(BazzB.FINGER_2);
            knight.pillar(level, soul.position());
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth(), "the pillar did not burn who stands in it");
            heal(soul);
            // The pillar burns on where it stands: out of it for the melted ground.
            soul.setPos(soul.position().subtract(0.0, 0.0, 3.6));
            knight.begin(BazzB.FINGER_3);
            knight.melt(level);
            helper.assertTrue(knight.melts() >= 3, "the ground melted in " + knight.melts() + " places");
            knight.setNoAi(false);
            knight.begin(BazzB.FULL_FINGERS);
        });
        helper.runAtTickTime(TogabitoTests.HURTABLE + 30, () -> {
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth() && cow.getHealth() == cow.getMaxHealth(),
                    "the melted ground burnt nobody, or a cow: " + soul.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 200)
    public static void bambiettaMakesABombOfWhatSheTouches(GameTestHelper helper) {
        Bambietta knight = knight(helper, ModEntities.BAMBIETTA.get(), HERE);
        ServerPlayer soul = hardy(helper, new Vec3(7.5, 2.0, 9.5));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(9.0, 2.0, 9.5));
        var level = helper.getLevel();
        // A shield held up to it, and up some ticks after it is raised, is only what goes off.
        helper.runAtTickTime(TogabitoTests.HURTABLE - 10, () -> {
            soul.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            soul.setYRot(180.0F);
            soul.setYHeadRot(180.0F);
            soul.startUsingItem(InteractionHand.OFF_HAND);
        });
        helper.runAtTickTime(TogabitoTests.HURTABLE, () -> {
            helper.assertTrue(soul.isBlocking(), "no shield is up");
            knight.setTarget(soul);
            knight.begin(Bambietta.SPHERES);
            helper.assertTrue(knight.sphere(level) != null, "no sphere flew");
        });
        helper.runAtTickTime(TogabitoTests.HURTABLE + 12, () -> {
            helper.assertTrue(soul.getMaxHealth() - soul.getHealth() > 3.0F, "the sphere did not go off through a shield: " + soul.getHealth());
            heal(soul);
            helper.assertTrue(knight.burst(level).isEmpty(), "what is close to her went off 6 blocks away");
            soul.setPos(soul.position().subtract(0.0, 0.0, 3.0));
            helper.assertTrue(knight.burst(level).contains(soul), "what is close to her did not go off");
            heal(soul);
            soul.setDeltaMovement(Vec3.ZERO);
            knight.setNoAi(false);
            knight.mine(level, soul.position());
            helper.assertTrue(knight.mines() >= 5 && soul.getHealth() == soul.getMaxHealth(), knight.mines() + " bombs in the ground");
        });
        helper.runAtTickTime(TogabitoTests.HURTABLE + 65, () -> {
            helper.assertTrue(knight.mines() == 0 && soul.getHealth() < soul.getMaxHealth(), "the ground did not go off: "
                    + knight.mines() + " left, " + soul.getHealth());
            helper.assertTrue(cow.getHealth() == cow.getMaxHealth(), "a cow was blasted");
            knight.setNoAi(true);
            heal(soul);
            knight.rain(level, soul.position(), true);
        });
        helper.runAtTickTime(TogabitoTests.HURTABLE + 85, () -> {
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth(), "the rain fell on nobody");
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 200)
    public static void asNodtFrightensAndIsStruckFearless(GameTestHelper helper) {
        AsNodt knight = knight(helper, ModEntities.AS_NODT.get(), HERE);
        ServerPlayer soul = hardy(helper, new Vec3(7.5, 2.0, 8.5));
        var level = helper.getLevel();
        // A shield is up some ticks after it is raised.
        helper.runAtTickTime(TogabitoTests.HURTABLE - 10, () -> {
            soul.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            soul.setYRot(180.0F);
            soul.setYHeadRot(180.0F);
            soul.startUsingItem(InteractionHand.OFF_HAND);
        });
        helper.runAtTickTime(TogabitoTests.HURTABLE, () -> {
            // Behind a shield, facing him, a thorn harms nobody and frightens all the same.
            knight.setTarget(soul);
            knight.begin(AsNodt.THORNS);
            knight.volley(level);
        });
        helper.runAtTickTime(TogabitoTests.HURTABLE + 10, () -> {
            helper.assertTrue(FearEffect.of(soul) == 1 && soul.getHealth() == soul.getMaxHealth(), "a volley on a shield left fear "
                    + FearEffect.of(soul) + ", " + soul.getHealth() + " health");
            soul.stopUsingItem();
            knight.setReleased(true);
            helper.assertTrue(knight.gaze(level).contains(soul) && FearEffect.of(soul) == 2, "looking at him left fear " + FearEffect.of(soul));
            double slowed = soul.getAttributeValue(Attributes.MOVEMENT_SPEED);
            soul.setYRot(0.0F);
            soul.setYHeadRot(0.0F);
            helper.assertTrue(knight.gaze(level).isEmpty() && FearEffect.of(soul) == 2, "looking away was no help");
            helper.assertTrue(knight.hurt(level.damageSources().playerAttack(soul), 10.0F) && FearEffect.of(soul) == 1
                    && soul.getAttributeValue(Attributes.MOVEMENT_SPEED) > slowed, "a blow on him took no fear away");
            float before = soul.getHealth();
            soul.setPos(soul.position().subtract(0.0, 0.0, 2.0));
            for (int i = 0; i < 3; i++) {
                knight.ring(level);
            }
            helper.assertTrue(FearEffect.of(soul) == 4 && before - soul.getHealth() < 20.0F, "three rings left fear " + FearEffect.of(soul));
            knight.ring(level);
            helper.assertTrue(FearEffect.of(soul) == 0 && before - soul.getHealth() > 100.0F && soul.isAlive(), "a heart did not stop at the fifth: fear "
                    + FearEffect.of(soul) + ", lost " + (before - soul.getHealth()));
            heal(soul);
            soul.setDeltaMovement(Vec3.ZERO);
            knight.setNoAi(false);
            knight.mark(level, soul.position());
            helper.assertTrue(knight.spikes() == 1, "no spike is coming");
        });
        helper.runAtTickTime(TogabitoTests.HURTABLE + 26, () -> {
            helper.assertTrue(knight.spikes() == 0 && soul.getHealth() < soul.getMaxHealth() && FearEffect.of(soul) >= 1,
                    "the spike pierced nobody");
            knight.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
            helper.assertTrue(!knight.isAlive() && FearEffect.of(soul) == 0, "the fear outlived him");
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 260)
    public static void theSuperstarGetsUpWhileJamesCheers(GameTestHelper helper) {
        MaskDeMasculine knight = knight(helper, ModEntities.MASK_DE_MASCULINE.get(), HERE);
        ServerPlayer soul = hardy(helper, new Vec3(7.5, 2.0, 9.5));
        var level = helper.getLevel();
        helper.runAtTickTime(TogabitoTests.HURTABLE, () -> {
            knight.setTarget(soul);
            knight.begin(MaskDeMasculine.FLASH);
            helper.assertTrue(knight.shine(level, 20.0, 0.9, 0.9).contains(soul) && soul.getHealth() < soul.getMaxHealth(), "his star passed his foe");
            heal(soul);
            helper.assertTrue(knight.land(level).isEmpty(), "his landing struck a foe six blocks off");
            knight.setNoAi(false);
            knight.begin(MaskDeMasculine.KICK);
        });
        helper.runAtTickTime(TogabitoTests.HURTABLE + MaskDeMasculine.KICK.tell() + MaskDeMasculine.KICK.times() + 1, () -> {
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth() && !knight.isNoGravity(), "his kick came down nowhere near: he is "
                    + knight.distanceTo(soul) + " blocks off");
            James james = knight.james();
            helper.assertTrue(james != null && james.isAlive() && james.isAddedToLevel() && !james.saveAsPassenger(new CompoundTag())
                    && SoulKind.of(james) == SoulKind.QUINCY, "James did not come: " + james);
            double before = knight.getAttributeValue(Attributes.ATTACK_DAMAGE);
            knight.setHealth(300.0F);
            knight.hearsCheer();
            helper.assertTrue(knight.cheers() >= 1 && knight.getHealth() > 300.0F && knight.getAttributeValue(Attributes.ATTACK_DAMAGE) > before,
                    "a cheer did nothing for him");
            knight.hurt(level.damageSources().playerAttack(soul), 10_000.0F);
            helper.assertTrue(knight.isAlive() && knight.art() == MaskDeMasculine.CHEERED && knight.getHealth() == 1.0F
                    && !knight.hurt(level.damageSources().playerAttack(soul), 10.0F), "he fell for good with James there");
            james.hurt(level.damageSources().playerAttack(soul), 10_000.0F);
        });
        helper.runAtTickTime(TogabitoTests.HURTABLE + 60, () -> {
            helper.assertTrue(knight.james() == null && knight.cheers() == 0 && knight.art() != MaskDeMasculine.CHEERED
                    && knight.getHealth() < 20.0F, "he got up with nobody to cheer: " + knight.getHealth());
            knight.setNoAi(true);
            knight.begin(null);
            knight.hurt(level.damageSources().playerAttack(soul), 10_000.0F);
            helper.assertTrue(!knight.isAlive() && DangaiTests.earned(soul, "mask_de_masculine"), "he did not fall without James");
            helper.succeed();
        });
    }

    /** A bind does not keep him down, a save forgets neither James's wait nor that he was getting up, and a kick at nobody stays where he is. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theSuperstarIsNotHeldDown(GameTestHelper helper) {
        MaskDeMasculine knight = knight(helper, ModEntities.MASK_DE_MASCULINE.get(), HERE);
        var level = helper.getLevel();
        Vec3 stood = knight.position();
        knight.setNoAi(false);
        knight.begin(MaskDeMasculine.KICK);
        helper.runAtTickTime(MaskDeMasculine.KICK.tell() + MaskDeMasculine.KICK.times() + 2, () -> {
            helper.assertTrue(knight.distanceTo(knight.james()) < 12.0 && knight.position().distanceTo(stood) < 4.0,
                    "with nobody to kick he flew off to " + knight.position());
            knight.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
            knight.hurt(level.damageSources().generic(), 10_000.0F);
            helper.assertTrue(knight.art() == MaskDeMasculine.CHEERED, "he was not called to his feet");
            MaskDeMasculine back = again(knight);
            helper.assertTrue(back.getHealth() > 100.0F, "saved on his way up, he came back at " + back.getHealth());
        });
        helper.runAtTickTime(100, () -> {
            helper.assertTrue(BakudoEffect.bound(knight) && knight.getHealth() > 100.0F, "a bind kept him down at " + knight.getHealth());
            knight.james().hurt(level.damageSources().generic(), 10_000.0F);
        });
        helper.runAtTickTime(105, () -> {
            MaskDeMasculine back = again(knight);
            helper.assertTrue(knight.james() == null && back.jamesIn() > 300, "James's wait was forgotten: " + back.jamesIn());
            helper.succeed();
        });
    }

    private static MaskDeMasculine again(MaskDeMasculine knight) {
        CompoundTag saved = new CompoundTag();
        knight.saveWithoutId(saved);
        MaskDeMasculine back = ModEntities.MASK_DE_MASCULINE.get().create(knight.level());
        back.load(saved);
        return back;
    }

    /** A joined soul with more health than any of them takes in a test. */
    private static ServerPlayer hardy(GameTestHelper helper, Vec3 at) {
        ServerPlayer soul = TogabitoTests.soul(helper, at);
        soul.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        soul.setHealth(400.0F);
        return soul;
    }

    private static void heal(ServerPlayer soul) {
        soul.setHealth(soul.getMaxHealth());
        soul.invulnerableTime = 0;
        soul.clearFire();
    }
}
