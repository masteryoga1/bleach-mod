package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ChainedSickle;
import io.github.masteryoga1.bleach.entity.SplitStaff;
import io.github.masteryoga1.bleach.entity.SpunBlade;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModItems;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/**
 * Zanpakutō that are released as two blades and not one. The soul has one item, in its main hand; the other blade is only
 * drawn, in its other hand, if that is empty. A client knows no spirits, so they are told by their model numbers.
 */
public final class PairedBlades {
    /** Kazeshini, Fushi no Kōjō, Sōgyo no Kotowari, Katen Kyōkotsu, Karamatsu Shinjū, Ryūmon Hōzukimaru and Tekken Tachikaze. */
    private static final Set<Integer> PAIRS = Set.of(35, 36, 38, 40, 41, 44, 60);
    /** Hōzukimaru released, a spear, and in Bankai, whose other blade is not the same: it is the next model, and nobody's item; Sakanade. */
    private static final int HOZUKIMARU = 43, RYUMON = 44, SAKANADE = 53;
    private static ItemStack left = ItemStack.EMPTY;

    private PairedBlades() {
    }

    /** What is drawn in this holder's off hand, which has this in it. */
    public static ItemStack other(LivingEntity holder, ItemStack inHand) {
        ItemStack held = holder.getMainHandItem();
        if (!inHand.isEmpty() || !(held.getItem() instanceof ZanpakutoItem) || !paired(held)) {
            return inHand;
        }
        if (held.get(DataComponents.CUSTOM_MODEL_DATA).value() == RYUMON) {
            if (left.isEmpty()) {
                left = new ItemStack(ModItems.ASAUCHI.get());
                left.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(RYUMON + 1));
            }
            return left;
        }
        // The one he has thrown is not in his hand.
        return holder.level().getEntitiesOfClass(ChainedSickle.class, holder.getBoundingBox().inflate(32.0),
                sickle -> sickle.owner() == holder).isEmpty() ? held : inHand;
    }

    /** Whether this is Hōzukimaru, and its holder is swinging the rest of it in three on their chains. */
    static boolean isSplit(LivingEntity holder, ItemStack held) {
        CustomModelData model = held.get(DataComponents.CUSTOM_MODEL_DATA);
        return model != null && model.value() == HOZUKIMARU && !holder.level().getEntitiesOfClass(SplitStaff.class,
                holder.getBoundingBox().inflate(16.0), staff -> staff.owner() == holder).isEmpty();
    }

    /** Whether this is Sakanade, and spins by its ring in its holder's hand. */
    static boolean isSpun(LivingEntity holder, ItemStack held) {
        CustomModelData model = held.get(DataComponents.CUSTOM_MODEL_DATA);
        return model != null && model.value() == SAKANADE && !holder.level().getEntitiesOfClass(SpunBlade.class,
                holder.getBoundingBox().inflate(4.0), blade -> blade.owner() == holder).isEmpty();
    }

    private static boolean paired(ItemStack held) {
        CustomModelData model = held.get(DataComponents.CUSTOM_MODEL_DATA);
        return model != null && PAIRS.contains(model.value());
    }
}
