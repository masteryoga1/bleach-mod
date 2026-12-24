package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BlackRainGoal;
import io.github.masteryoga1.bleach.entity.EspadaCreature;
import io.github.masteryoga1.bleach.entity.SoulCopy;
import io.github.masteryoga1.bleach.entity.Szayelaporro;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Szayelaporro's black rain and its copies. Off his ground he looks for souls within 16 blocks, so each test keeps
 * its own about the middle of its field, out of his reach from the next.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SoulCopyTests extends NamedEspadaSupport {
    private SoulCopyTests() {
    }

    /**
     * Test C1. Netherite things, each enchanted, named, filled and with a model, are copied with that model and a modifier
     * of nothing alone; the soul's stay as they were. A client, by what it is sent of a copy, knows whose it is. A copy's
     * numbers are the config's, its reiatsu his. Cut down, a totem in its hand, it leaves no thing, training or growth, and a
     * close call teaches nothing. One goes as its time is up, one with him. Kills: an empty list of modifiers; a component
     * too many; the soul's own stack in its hand; an id not sent, or not the soul's; a gain; a totem that saves it; one that
     * outlives either.
     */
    @GameTest(template = "field", batch = "soul_copy", timeoutTicks = 200)
    public static void aCopyIsALikenessAndGivesNothing(GameTestHelper helper) {
        Szayelaporro body = espada(helper, ModEntities.SZAYELAPORRO.get(), 8, 2, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 10.5, 10.5);
        List<SoulCopy> made = new ArrayList<>();
        for (Item item : List.of(Items.NETHERITE_BOOTS, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_SWORD)) {
            ItemStack own = new ItemStack(item);
            own.enchant(helper.getLevel().registryAccess().holderOrThrow(Enchantments.SHARPNESS), 5);
            own.set(DataComponents.CUSTOM_NAME, Component.literal("a name of its own"));
            own.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));
            own.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(7));
            EquipmentSlot slot = soul.getEquipmentSlotForItem(own);
            soul.setItemSlot(slot, own.copy());
            made.add(SoulCopy.of(body, soul, body.position().add(-2.0, 0.0, -2.0)));
            ItemStack look = made.getLast().getItemBySlot(slot);
            helper.assertTrue(ItemStack.matches(own, soul.getItemBySlot(slot)) && look.is(item)
                    && ZanpakutoTests.model(look) == 7 && look.getComponentsPatch().size() == 2, "it has " + look);
        }
        SoulCopy last = made.get(0), old = made.get(1), copy = made.get(2);
        SoulCopy seen = ModEntities.SOUL_COPY.get().create(helper.getLevel());
        seen.getEntityData().assignValues(copy.getEntityData().getNonDefaultValues());
        helper.assertTrue(seen.soulId().equals(Optional.of(soul.getUUID())), "a client has it as a copy of " + seen.soulId());
        old.tickCount = BleachConfig.SZAYELAPORRO_COPY_SECONDS.getDefault() * 20 - 80;
        SoulData data = SoulLogic.get(soul);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            helper.assertTrue(copy.getArmorValue() == 0 && copy.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == 0.0
                    && copy.getAttributeValue(Attributes.ATTACK_DAMAGE) == 5.0 && copy.getMaxHealth() == 40.0F
                    && SoulLogic.reiatsu(copy) == SoulLogic.reiatsu(body), "its armour is " + copy.getArmorValue()
                    + ", its blow " + copy.getAttributeValue(Attributes.ATTACK_DAMAGE));
            copy.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            helper.assertTrue(copy.hurt(soul.damageSources().playerAttack(soul), 100.0F) && !copy.isAlive(), "it lives");
        }).thenIdle(75).thenExecute(() -> {
            helper.assertTrue(copy.isRemoved() && old.isAlive() && helper.getLevel().getEntities(copy, copy.getBoundingBox()
                    .inflate(6.0), each -> !(each instanceof LivingEntity)).isEmpty(), "it left a thing, or one went early");
            long called = data.lastCloseCallTime();
            soul.invulnerableTime = 0;
            soul.setHealth(2.0F);
            helper.assertTrue(soul.hurt(old.damageSources().mobAttack(old), 1.0F) && data.lastCloseCallTime() == called
                    && data.maxReiryoku() == STRIKER && data.xp(Stat.ZANJUTSU) == 0, "no blow, or a copy taught the soul");
            soul.setHealth(soul.getMaxHealth());
        }).thenIdle(6).thenExecute(() -> {
            helper.assertTrue(old.isRemoved() && last.isAlive(), "its time up, one stands, or another went too");
            body.discard();
        }).thenIdle(3).thenExecute(() -> helper.assertTrue(last.isRemoved(), "one outlived him")).thenSucceed();
    }

    /**
     * Test C2. Of two copies each strikes its own soul, the first past the other's nearer one, for the whole 5. It would
     * fight neither him, his engine, his two nor the other copy, and its own soul out of the fight, it takes the other's.
     * A soul that sees spirits sees dark drops where they walk. Kills: the nearest first; his own as foes; a blow weighed by
     * its own 40 health; no drops.
     */
    @GameTest(template = "field", batch = "soul_copy", timeoutTicks = 400)
    public static void aCopyHuntsItsOwnSoulFirst(GameTestHelper helper) {
        Szayelaporro body = espada(helper, ModEntities.SZAYELAPORRO.get(), 8, 2, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body));
        ServerPlayer own = joined(helper, GameType.SURVIVAL, 11.5, 4.5), near = joined(helper, GameType.SURVIVAL, 5.5, 7.5);
        TestPlayers.watchEffects(own);
        Vec3 at = body.position(), heel = at.add(1.0, 0.0, 0.0);
        body.furnish(helper.getLevel(), heel, 6.0, heel, heel);
        SoulCopy first = SoulCopy.of(body, own, at.add(-3.0, 0.0, -3.0)),
                second = SoulCopy.of(body, near, at.add(-4.0, 0.0, 1.0));
        List<EspadaCreature> his = helper.getLevel().getEntitiesOfClass(EspadaCreature.class,
                body.getBoundingBox().inflate(8.0), each -> each.owner() == body);
        helper.assertTrue(his.size() == 5 && his.stream().noneMatch(first::canAttack) && !first.canAttack(body)
                && first.canAttack(near), "of him, " + his + " and a soul it would fight the wrong ones");
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(own.getLastHurtByMob() == first
                && near.getLastHurtByMob() == second, "they are after " + first.getTarget() + " and " + second.getTarget()))
                .thenExecute(() -> {
            // In this field alone: the rain of the test beside it is dust too.
            helper.assertTrue(GranReyCeroTests.dust(TestPlayers.takeEffects(own)).stream()
                    .anyMatch(helper.getBounds()::contains), "they left no drops as they walked");
            float before = own.getHealth();
            own.invulnerableTime = 0;
            helper.assertTrue(first.doHurtTarget(own) && Math.abs(before - own.getHealth() - 5.0F) < 1.0E-3,
                    "its blow took " + before + " to " + own.getHealth());
            own.setGameMode(GameType.CREATIVE);
        }).thenWaitUntil(() -> helper.assertTrue(first.getTarget() == near, "still after its own")).thenSucceed();
    }

    /**
     * Test C3. He makes no rain sealed or at 0 copies. Released, at a cap of 2, he says his line and rings the nearest two
     * souls, past one in creative and a blind one he may hunt here. One steps 2 blocks off, and at 30 ticks, not before, the
     * other is copied. His wait over, he copies the two with none and says no more. Kills: a ring that follows its soul; the
     * cap or a gate not asked; a second copy of one soul; copies made as he begins.
     */
    @GameTest(template = "field", batch = "soul_copy", timeoutTicks = 200)
    public static void theBlackRainCopiesWhoStandsInIt(GameTestHelper helper) {
        Szayelaporro body = espadaWithGoals(helper, ModEntities.SZAYELAPORRO.get(), 8, 2, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body));
        ServerPlayer stays = joined(helper, GameType.SURVIVAL, 10.5, 8.5),
                steps = joined(helper, GameType.SURVIVAL, 8.5, 11.0), far = joined(helper, GameType.SURVIVAL, 5.5, 5.5),
                blind = joined(helper, GameType.SURVIVAL, 6.5, 8.5);
        joined(helper, GameType.CREATIVE, 8.5, 6.5);
        blind.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 1.0F));
        WrappedGoal rain = body.goalSelector.getAvailableGoals().stream()
                .filter(goal -> goal.getGoal() instanceof BlackRainGoal).findFirst().orElseThrow();
        strike(body, stays, 1.0F);
        body.setTarget(stays);
        helper.assertFalse(rain.canUse(), "sealed, he would make it rain");
        body.release(0);
        body.setTarget(stays);
        KidoTests.withConfig(BleachConfig.SZAYELAPORRO_COPIES, 0, () -> helper.assertFalse(rain.canUse(), "he may at 0"));
        helper.assertTrue(rain.canUse(), "released, with a foe, he would not make it rain");
        KidoTests.withConfig(BleachConfig.HUNT_UNAWARE, true, () -> {
            KidoTests.withConfig(BleachConfig.SZAYELAPORRO_COPIES, 2,
                    () -> KidoTests.withConfig(BleachConfig.SZAYELAPORRO_RAIN_SECONDS, 3, rain::start));
            IntStream.range(0, 29).forEach(n -> rain.tick());
            steps.moveTo(steps.position().add(0.0, 0.0, 2.0));
            helper.assertTrue(SoulCopy.copied(body).isEmpty(), "he copied one before the rings closed");
            rain.tick();
        });
        rain.stop();
        helper.assertTrue(SoulCopy.copied(body).equals(List.of(stays.getUUID())), "he did not copy who stayed alone");
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(rain.canUse(), "no second rain")).thenExecute(() -> {
            rain.start();
            IntStream.range(0, 30).forEach(n -> rain.tick());
            rain.stop();
            List<UUID> all = SoulCopy.copied(body);
            helper.assertTrue(all.size() == 3 && all.containsAll(List.of(stays.getUUID(), steps.getUUID(), far.getUUID()))
                    && said(TestPlayers.chat(stays), body.line("rain")) == 1, "he copied " + all + ", or repeats himself");
        }).thenSucceed();
    }
}
