package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.RoyalGuard;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.ReiokyuPlan;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

/**
 * What the palaces of the Royal Guard do for whoever comes, canon's own gifts to Ichigo and his friends. Tenjirō Kirinji's
 * springs heal: the white one mends the body and draws one ill after another out of it, and the red one draws the spent
 * reiatsu out and fresh into its place. In the thick air about Ichibē Hyōsube's dojo all training counts for more. And at a
 * soul's own asking Kirio Hikifune feeds it, Ōetsu Nimaiya reforges its zanpakutō and Senjumaru Shutara weaves its garb anew.
 */
public final class RoyalGifts {
    /** How often a soul in a spring is looked at, and the share of its reiryoku the red one gives it each time. */
    private static final int CHECK_TICKS = 10;
    private static final float FRESH = 0.04F;
    /** Regeneration III, for as long as {@link HotSpring}'s, and for the same reason. */
    private static final int MENDS = 2;

    /** What Senjumaru Shutara asks for each piece, in gold ingots and in string; and how the names of what she weaves in begin. */
    static final int GOLD = 8, THREAD = 8;
    private static final String WEAVE = "royal_weave/";

    private RoyalGifts() {
    }

    /** A living soul's tick in the palace. */
    static void tick(ServerPlayer soul) {
        if (soul.tickCount % CHECK_TICKS == 0 && !soul.isSpectator() && soul.isInWater()) {
            BlockPos at = soul.blockPosition();
            if (ReiokyuPlan.WHITE_SPRING.wets(at)) {
                mend(soul);
            } else if (ReiokyuPlan.BLOOD_SPRING.wets(at)) {
                refresh(soul);
            }
        }
    }

    private static void mend(ServerPlayer soul) {
        MobEffectInstance held = soul.getEffect(MobEffects.REGENERATION);
        if (held == null || held.getAmplifier() < MENDS || held.endsWithin(CHECK_TICKS)) {
            soul.addEffect(new MobEffectInstance(MobEffects.REGENERATION, HotSpring.EFFECT_TICKS, MENDS, true, false, true));
        }
        SoulData data = SoulLogic.get(soul);
        boolean drawn = soul.getActiveEffects().stream().filter(ill -> ill.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
                .findFirst().map(ill -> soul.removeEffect(ill.getEffect())).orElse(false);
        if (!drawn && data.quincy().poison() > 0.0F) {
            data.setQuincy(data.quincy().withPoison(0.0F));
            drawn = true;
        }
        if (drawn) {
            bubble(soul);
        }
    }

    /** It fills whatever keeps the soul's own from coming back, a release too. */
    private static void refresh(ServerPlayer soul) {
        SoulData data = SoulLogic.get(soul);
        if (data.reiryoku() < data.maxReiryoku()) {
            data.setReiryoku(Math.min(data.maxReiryoku(), data.reiryoku() + data.maxReiryoku() * FRESH));
            if (data.reiryoku() >= data.maxReiryoku()) {
                bubble(soul);
            }
        }
    }

    private static void bubble(ServerPlayer soul) {
        soul.serverLevel().sendParticles(ParticleTypes.CLOUD, soul.getX(), soul.getY() + 1.0, soul.getZ(), 12, 0.4, 0.3, 0.4, 0.03);
        soul.level().playSound(null, soul.getX(), soul.getY(), soul.getZ(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    /** What this much training comes to where this one trains: more in the thick air about the dojo, as ever elsewhere. */
    public static int lesson(LivingEntity trainee, int points) {
        return points > 0 && trainee.level().dimension() == BleachWorlds.REIOKYU && ReiokyuPlan.thick(trainee.blockPosition())
                ? (int) Math.round(points * BleachConfig.get(BleachConfig.DOJO_TRAINING)) : points;
    }

    // ---- What three of them give by hand ----

    /** The view this one takes of this soul: with a button for its gift, if it has one that the soul could be given. */
    public static DialogueView viewFor(RoyalGuard.Person person, Player soul, SoulData data) {
        return switch (person) {
            case HIKIFUNE -> DialogueView.ROYAL_TABLE;
            case NIMAIYA -> data.zanpakuto().named() && !soul.getData(SoulAttachments.ROYAL).reforged() ? DialogueView.ROYAL_FORGE : DialogueView.ROYAL;
            case SENJUMARU -> unwoven(soul).isEmpty() ? DialogueView.ROYAL : DialogueView.ROYAL_LOOM;
            default -> DialogueView.ROYAL;
        };
    }

    /** The gifts this soul has to wait for, or lacks the price of. */
    public static List<NpcAction> unready(Player soul, SoulData data) {
        List<NpcAction> unready = new ArrayList<>();
        if (soul.getData(SoulAttachments.ROYAL).mealDay() == today(soul)) {
            unready.add(NpcAction.FEAST);
        }
        if (ZanpakutoLogic.findOwnBlade(soul).isEmpty() || !soul.getAbilities().instabuild && soul.experienceLevel < BleachConfig.get(BleachConfig.REFORGE_LEVELS)) {
            unready.add(NpcAction.REFORGE);
        }
        int pieces = unwoven(soul).size();
        if (!soul.getAbilities().instabuild && (soul.getInventory().countItem(Items.GOLD_INGOT) < pieces * GOLD
                || soul.getInventory().countItem(Items.STRING) < pieces * THREAD)) {
            unready.add(NpcAction.WEAVE);
        }
        return unready;
    }

    /** What this one's gift is, and how the soul stands with it. */
    public static List<Component> notes(RoyalGuard.Person person, Player soul, SoulData data) {
        String words = "screen.bleach.dialogue.royal." + person.key() + ".";
        RoyalRecord record = soul.getData(SoulAttachments.ROYAL);
        int feasts = BleachConfig.get(BleachConfig.FEASTS);
        Component gift = switch (person) {
            case NIMAIYA -> Component.translatable(words + "gift", BleachConfig.get(BleachConfig.REFORGE_LEVELS),
                    Math.round(100.0 * (BleachConfig.get(BleachConfig.REFORGED) - 1.0)));
            case SENJUMARU -> Component.translatable(words + "gift", GOLD, THREAD);
            default -> Component.translatable(words + "gift");
        };
        Component standing = switch (person) {
            case HIKIFUNE -> record.meals() < feasts ? Component.translatable(words + "meals", record.meals(), feasts) : Component.translatable(words + "full");
            case NIMAIYA -> record.reforged() ? Component.translatable(words + "done") : data.zanpakuto().named() ? null : Component.translatable(words + "nameless");
            case SENJUMARU -> unwoven(soul).isEmpty() ? Component.translatable(words + "done") : null;
            default -> null;
        };
        return standing == null ? List.of(gift) : List.of(gift, standing);
    }

    /** Gives this soul what it asked this Guard for, if it is ready for it. */
    public static void give(LivingEntity guard, ServerPlayer soul, SoulData data, NpcAction gift) {
        if (unready(soul, data).contains(gift)) {
            return;
        }
        ServerLevel level = soul.serverLevel();
        switch (gift) {
            case FEAST -> feast(soul, data);
            case REFORGE -> {
                soul.giveExperienceLevels(soul.getAbilities().instabuild ? 0 : -BleachConfig.get(BleachConfig.REFORGE_LEVELS));
                soul.setData(SoulAttachments.ROYAL, soul.getData(SoulAttachments.ROYAL).withReforged(true));
                level.playSound(null, guard.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 1.0F, 0.8F);
                level.sendParticles(ParticleTypes.LAVA, guard.getX(), guard.getY() + 1.0, guard.getZ(), 20, 0.5, 0.3, 0.5, 0.1);
                given(soul, "reforged", Milestones.REFORGED);
            }
            case WEAVE -> {
                List<EquipmentSlot> slots = unwoven(soul);
                if (!soul.getAbilities().instabuild) {
                    soul.getInventory().clearOrCountMatchingItems(stack -> stack.is(Items.GOLD_INGOT), slots.size() * GOLD, soul.inventoryMenu.getCraftSlots());
                    soul.getInventory().clearOrCountMatchingItems(stack -> stack.is(Items.STRING), slots.size() * THREAD, soul.inventoryMenu.getCraftSlots());
                }
                for (EquipmentSlot slot : slots) {
                    weave(soul.getItemBySlot(slot), slot);
                }
                level.playSound(null, guard.blockPosition(), SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.NEUTRAL, 1.0F, 1.0F);
                level.sendParticles(ParticleTypes.END_ROD, soul.getX(), soul.getY() + 1.0, soul.getZ(), 24, 0.4, 0.6, 0.4, 0.02);
                given(soul, "woven", Milestones.WOVEN);
            }
            default -> { }
        }
    }

    private static void feast(ServerPlayer soul, SoulData data) {
        RoyalRecord record = soul.getData(SoulAttachments.ROYAL);
        float before = data.maxReiryoku();
        if (record.meals() < BleachConfig.get(BleachConfig.FEASTS)) {
            SoulLogic.grow(data, before * BleachConfig.get(BleachConfig.FEAST_SHARE));
        }
        float grown = data.maxReiryoku() - before;
        soul.setData(SoulAttachments.ROYAL, record.withMeal(today(soul), grown > 0.0F));
        soul.getFoodData().eat(20, 1.0F);
        if (data.hollow().hungerStarted()) {
            data.setHollow(data.hollow().withSatiety(HollowProgress.MAX_SATIETY));
        }
        data.setReiryoku(data.maxReiryoku());
        soul.level().playSound(null, soul.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.8F, 1.0F);
        soul.serverLevel().sendParticles(ParticleTypes.HEART, soul.getX(), soul.getY() + 2.0, soul.getZ(), 6, 0.4, 0.3, 0.4, 0.0);
        soul.sendSystemMessage((grown > 0.0F ? Component.translatable("message.bleach.royal.feast", Math.max(1, Math.round(grown)))
                : Component.translatable("message.bleach.royal.fed")).withStyle(ChatFormatting.GOLD));
        BleachTriggers.SOUL_MILESTONE.get().trigger(soul, Milestones.FEAST);
    }

    /** One of them has fought this soul to an end: its word on it, and what the soul has of beating each of them the first time. */
    static void fought(RoyalGuard guard, Player soul, SoulData data, Bout.End how) {
        RoyalGuard.Person person = guard.person();
        soul.sendSystemMessage(Component.translatable("chat.type.text", guard.getDisplayName(),
                Component.translatable("message.bleach.royal." + person.key() + (how == Bout.End.WON ? ".won" : ".held"))));
        RoyalRecord record = soul.getData(SoulAttachments.ROYAL);
        if (how != Bout.End.WON || record.hasBeaten(person)) {
            return;
        }
        RoyalRecord now = record.withBeaten(person);
        soul.setData(SoulAttachments.ROYAL, now);
        float before = data.maxReiryoku();
        SoulLogic.grow(data, before * BleachConfig.get(BleachConfig.VICTORY_SHARE));
        int all = RoyalGuard.Person.values().length;
        soul.sendSystemMessage(Component.translatable("message.bleach.royal.grown", Math.round(data.maxReiryoku() - before), now.victories(), all).withStyle(ChatFormatting.GOLD));
        if (soul instanceof ServerPlayer player) {
            BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.ROYAL_BOUT);
            if (now.victories() == all) {
                BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.ROYAL_BOUTS);
            }
        }
    }

    // ---- The Soul King ----

    /** This soul has come into the Soul King's hall, and his eyes are on it. One that may kneel to him is told so. */
    public static void beheld(ServerPlayer soul) {
        RoyalRecord record = soul.getData(SoulAttachments.ROYAL);
        soul.displayClientMessage(Component.translatable("message.bleach.royal.king." + (record.regarded() ? "knows" : isWorthy(record) ? "waits" : "beholds"))
                .withStyle(ChatFormatting.GOLD), true);
        BleachTriggers.SOUL_MILESTONE.get().trigger(soul, Milestones.SOUL_KING);
    }

    /** This soul has knelt before him long enough: once in its life, all five of his guard beaten, he makes it greater. */
    public static void regard(ServerPlayer soul) {
        RoyalRecord record = soul.getData(SoulAttachments.ROYAL);
        if (record.regarded() || !isWorthy(record)) {
            soul.displayClientMessage(Component.translatable("message.bleach.royal.king." + (record.regarded() ? "knows" : "unworthy"), record.victories(),
                    RoyalGuard.Person.values().length).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        soul.setData(SoulAttachments.ROYAL, record.withRegard());
        SoulData data = SoulLogic.get(soul);
        float before = data.maxReiryoku();
        SoulLogic.grow(data, before * BleachConfig.get(BleachConfig.KINGS_SHARE));
        data.setReiryoku(data.maxReiryoku());
        ServerLevel level = soul.serverLevel();
        level.playSound(null, soul.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 2.0F, 0.6F);
        level.sendParticles(ParticleTypes.END_ROD, soul.getX(), soul.getY() + 1.0, soul.getZ(), 60, 0.5, 1.0, 0.5, 0.08);
        soul.sendSystemMessage(Component.translatable("message.bleach.royal.king.regards", Math.round(data.maxReiryoku() - before)).withStyle(ChatFormatting.GOLD));
        BleachTriggers.SOUL_MILESTONE.get().trigger(soul, Milestones.REGARDED);
    }

    private static boolean isWorthy(RoyalRecord record) {
        return record.victories() == RoyalGuard.Person.values().length;
    }

    private static void given(ServerPlayer soul, String line, String milestone) {
        soul.sendSystemMessage(Component.translatable("message.bleach.royal." + line).withStyle(ChatFormatting.GOLD));
        BleachTriggers.SOUL_MILESTONE.get().trigger(soul, milestone);
    }

    private static long today(Player soul) {
        return KidoLogic.lessonDay(soul.level().getGameTime(), soul.level().getDayTime());
    }

    // ---- The blade ----

    /** How many times as hard this soul's zanpakutō's arts strike for being reforged. */
    static double fire(SoulData data) {
        return data.reforged && data.zanpakuto().named() ? BleachConfig.get(BleachConfig.REFORGED) : 1.0;
    }

    /** The same for its cuts, with the blade itself in hand. */
    static float edge(Player wielder, SoulData data) {
        return ZanpakutoLogic.isOwnBlade(wielder.getMainHandItem(), wielder) ? (float) fire(data) : 1.0F;
    }

    // ---- The garb ----

    /** Where this soul wears a piece of the mod's own cloth, which turns no blade, that Senjumaru has not woven anew. */
    static List<EquipmentSlot> unwoven(Player soul) {
        return Arrays.stream(EquipmentSlot.values()).filter(slot -> slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR).filter(slot -> {
            ItemStack stack = soul.getItemBySlot(slot);
            return stack.getItem() instanceof ArmorItem cloth && cloth.getEquipmentSlot() == slot && cloth.getDefense() == 0
                    && BuiltInRegistries.ITEM.getKey(cloth).getNamespace().equals(BleachMod.MODID) && !isWoven(stack);
        }).toList();
    }

    public static boolean isWoven(ItemStack stack) {
        return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().stream()
                .anyMatch(entry -> entry.modifier().id().getNamespace().equals(BleachMod.MODID) && entry.modifier().id().getPath().startsWith(WEAVE));
    }

    /** Weaves this piece anew: it guards as a diamond one would, and says who made it. */
    static void weave(ItemStack stack, EquipmentSlot slot) {
        ItemAttributeModifiers worn = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (worn.modifiers().isEmpty()) {
            worn = stack.getItem().getDefaultAttributeModifiers(stack);
        }
        ArmorItem.Type type = ((ArmorItem) stack.getItem()).getType();
        ArmorMaterial diamond = ArmorMaterials.DIAMOND.value();
        ResourceLocation id = BleachMod.id(WEAVE + slot.getName());
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(slot);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, worn
                .withModifierAdded(Attributes.ARMOR, new AttributeModifier(id, diamond.getDefense(type), AttributeModifier.Operation.ADD_VALUE), group)
                .withModifierAdded(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, diamond.toughness(), AttributeModifier.Operation.ADD_VALUE), group));
        stack.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("tooltip.bleach.royal_weave")
                .withStyle(style -> style.withColor(ChatFormatting.GOLD).withItalic(false)))));
    }
}
