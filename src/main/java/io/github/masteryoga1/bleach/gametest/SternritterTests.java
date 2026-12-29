package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.BazzB;
import io.github.masteryoga1.bleach.entity.Sternritter;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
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
        knight.setPersistenceRequired();
        return knight;
    }

    @GameTest(template = "field")
    public static void aSternritterIsSetUpAndSaved(GameTestHelper helper) {
        for (EntityType<? extends Sternritter> type : ModEntities.sternritter()) {
            Sternritter knight = knight(helper, type, HERE);
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(knight.getMaxHealth() >= 300.0F && knight.getHealth() == knight.getMaxHealth()
                        && SoulKind.of(knight) == SoulKind.QUINCY && SoulLogic.reiatsu(knight) >= 2000.0F && !knight.released()
                        && knight.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.WANDENREICH_COAT.get()), knight + " is not set up");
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
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(7.5, 2.0, 9.5));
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

    private static void heal(ServerPlayer soul) {
        soul.setHealth(soul.getMaxHealth());
        soul.invulnerableTime = 0;
        soul.clearFire();
    }
}
