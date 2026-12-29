package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.entity.Soldat;
import io.github.masteryoga1.bleach.entity.WandenreichQuincy;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Invasion;
import io.github.masteryoga1.bleach.soul.QuincyNpcLogic;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Wandenreich's foot soldiers: their two kinds, whom they are at war with, their arrows, steps and Blut Vene, and their fall. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SoldatTests {
    private SoldatTests() {
    }

    /** One of this kind standing here, with no will of its own. */
    static Soldat soldier(GameTestHelper helper, Soldat.Kind kind, Vec3 at) {
        Soldat soldier = helper.spawnWithNoFreeWill(ModEntities.SOLDAT.get(), at);
        soldier.become(kind);
        return soldier;
    }

    /** A mock player with this soul: a Shinigami's, or a third-tier Quincy's. */
    static Player mock(GameTestHelper helper, boolean quincy) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        SoulData data = SoulLogic.get(player);
        if (quincy) {
            QuincyNpcLogic.initSoul(data, Bloodline.ECHT, 3, 300.0F);
        } else {
            SoulLogic.initialize(data);
            SoulLogic.changeState(data, SoulState.SHINIGAMI);
        }
        return player;
    }

    @GameTest(template = "field")
    public static void soldiersComeInTwoKinds(GameTestHelper helper) {
        for (Soldat.Kind kind : Soldat.Kind.values()) {
            Soldat soldier = soldier(helper, kind, new Vec3(7.5, 2.0, 5.5));
            boolean archer = kind == Soldat.Kind.ARCHER;
            helper.assertTrue(soldier.getMaxHealth() == (archer ? 36.0F : 48.0F) && soldier.getHealth() == soldier.getMaxHealth()
                            && soldier.getMainHandItem().is(archer ? ModItems.QUINCY_CROSS.get() : ModItems.SEELE_SCHNEIDER.get())
                            && soldier.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.WANDENREICH_CAP.get()),
                    "a soldier's " + kind + " is not set up as one: " + soldier.getMaxHealth() + " health");
            helper.assertTrue(SoulKind.of(soldier) == SoulKind.QUINCY && !SoulLogic.isSpirit(soldier)
                    && SoulLogic.reiatsu(soldier) >= 200.0F, "a soldier has no Quincy's soul in a living body");
            CompoundTag saved = new CompoundTag();
            soldier.addAdditionalSaveData(saved);
            Soldat loaded = ModEntities.SOLDAT.get().create(helper.getLevel());
            loaded.readAdditionalSaveData(saved);
            helper.assertTrue(loaded.kind() == kind, "a saved " + kind + " came back a " + loaded.kind());
            soldier.discard();
        }
        Soldat blade = soldier(helper, Soldat.Kind.BLADE, new Vec3(7.5, 2.0, 5.5));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(blade.getAttributeValue(Attributes.ATTACK_DAMAGE) == 8.0, "its weapon adds to a blade's cut: "
                    + blade.getAttributeValue(Attributes.ATTACK_DAMAGE));
            helper.succeed();
        });
    }

    @GameTest(template = "field")
    public static void soldiersKnowTheirWar(GameTestHelper helper) {
        Soldat soldier = soldier(helper, Soldat.Kind.ARCHER, new Vec3(7.5, 2.0, 5.5));
        Soldat other = soldier(helper, Soldat.Kind.BLADE, new Vec3(9.5, 2.0, 5.5));
        Player unaware = helper.makeMockPlayer(GameType.SURVIVAL), shinigami = mock(helper, false), quincy = mock(helper, true);
        helper.assertTrue(!soldier.canAttack(unaware) && soldier.canAttack(shinigami) && soldier.canAttack(quincy)
                && !soldier.canAttack(other), "a soldier goes for the unaware or its own, or not for a soul: "
                + soldier.canAttack(unaware) + ", " + soldier.canAttack(shinigami) + ", " + soldier.canAttack(quincy));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(4.5, 2.0, 5.5));
        helper.assertTrue(!soldier.canAttack(cow) && !SpiritProjectiles.mayStrike(soldier, cow)
                && !SpiritProjectiles.mayStrike(soldier, other) && SpiritProjectiles.mayStrike(soldier, shinigami),
                "a soldier's arrows strike whom it is not at war with, or pass whom it is");
        helper.assertTrue(soldier.canAttack(helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), new Vec3(4.5, 2.0, 9.5))),
                "a soldier leaves a Hollow be");
        // In the whole uniform a Quincy is taken for one of them; a Shinigami in it is not; and no longer once it strikes.
        for (Player player : new Player[] {shinigami, quincy}) {
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.WANDENREICH_COAT.get()));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.WANDENREICH_TROUSERS.get()));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.WANDENREICH_BOOTS.get()));
        }
        helper.assertTrue(WandenreichQuincy.passes(quincy) && Invasion.refusal(quincy) != null && !soldier.canAttack(quincy) && soldier.canAttack(shinigami),
                "the uniform hides a Shinigami, or hides no Quincy");
        other.hurt(helper.getLevel().damageSources().playerAttack(quincy), 1.0F);
        helper.assertTrue(soldier.canAttack(quincy) && other.canAttack(quincy) && soldier.getTarget() == quincy,
                "one in the uniform struck a soldier and the others did not hear of it");
        helper.succeed();
    }

    /** With its own will an archer draws and looses at the soul it sees. */
    @GameTest(template = "field", timeoutTicks = 260)
    public static void anArchersArrowFindsItsMark(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(7.5, 2.0, 11.5));
        Soldat archer = helper.spawn(ModEntities.SOLDAT.get(), new Vec3(7.5, 2.0, 2.5));
        archer.become(Soldat.Kind.ARCHER);
        helper.succeedWhen(() -> helper.assertTrue(soul.getHealth() < soul.getMaxHealth() && archer.getTarget() == soul,
                "no arrow has struck the soul before the archer"));
    }

    @GameTest(template = "field")
    public static void soldiersStepAsTheyNeed(GameTestHelper helper) {
        Player soul = mock(helper, false);
        Soldat archer = helper.spawn(ModEntities.SOLDAT.get(), new Vec3(7.5, 2.0, 5.5));
        Soldat blade = helper.spawn(ModEntities.SOLDAT.get(), new Vec3(3.5, 2.0, 2.5));
        archer.become(Soldat.Kind.ARCHER);
        blade.become(Soldat.Kind.BLADE);
        helper.runAfterDelay(2, () -> {
            soul.setPos(archer.position().add(0.0, 0.0, -2.5));
            helper.assertTrue(archer.stepAbout(soul) && archer.distanceTo(soul) > Soldat.SHY && !archer.stepAbout(soul),
                    "an archer did not step away from who came close, or stepped twice: " + archer.distanceTo(soul));
            soul.setPos(blade.position().add(0.0, 0.0, 9.0));
            helper.assertTrue(blade.stepAbout(soul) && blade.distanceTo(soul) < 2.5,
                    "a blade did not step up to its foe: " + blade.distanceTo(soul));
            helper.succeed();
        });
    }

    @GameTest(template = "field")
    public static void blutHardensAWoundedSoldier(GameTestHelper helper) {
        Soldat blade = soldier(helper, Soldat.Kind.BLADE, new Vec3(7.5, 2.0, 5.5));
        blade.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        blade.hurt(helper.getLevel().damageSources().magic(), 4.0F);
        helper.assertTrue(blade.getHealth() == 44.0F && !blade.veneShown(), "a whole soldier is hardened: " + blade.getHealth());
        blade.setHealth(24.0F);
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(blade.veneShown(), "its Blut Vene does not show at half its health");
            blade.hurt(helper.getLevel().damageSources().magic(), 4.0F);
            helper.assertTrue(blade.getHealth() == 21.0F, "its Blut Vene took nothing off: " + blade.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = "field")
    public static void aFelledSoldierTeaches(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(7.5, 2.0, 9.5));
        SoulData data = SoulLogic.get(soul);
        Soldat soldier = soldier(helper, Soldat.Kind.ARCHER, new Vec3(7.5, 2.0, 5.5));
        float before = data.maxReiryoku();
        soldier.hurt(helper.getLevel().damageSources().playerAttack(soul), 1000.0F);
        helper.assertTrue(soldier.isDeadOrDying() && data.maxReiryoku() > before && DangaiTests.earned(soul, "soldat"),
                "felling a soldier taught its slayer nothing");
        Soldat last = soldier(helper, Soldat.Kind.ARCHER, new Vec3(4.5, 2.0, 5.5));
        last.withdraw();
        helper.assertTrue(last.isRemoved(), "a soldier did not go back into the shadows");
        helper.succeed();
    }
}
