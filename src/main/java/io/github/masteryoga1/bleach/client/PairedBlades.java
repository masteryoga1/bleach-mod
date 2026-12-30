package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ChainedSickle;
import io.github.masteryoga1.bleach.entity.SplitStaff;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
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
    /** Kazeshini, Fushi no Kōjō, Sōgyo no Kotowari, Katen Kyōkotsu and Karamatsu Shinjū. */
    private static final Set<Integer> PAIRS = Set.of(35, 36, 38, 40, 41);
    /** Hōzukimaru released, a spear. */
    private static final int HOZUKIMARU = 43;

    private PairedBlades() {
    }

    /** What is drawn in this holder's off hand, which has this in it. */
    public static ItemStack other(LivingEntity holder, ItemStack inHand) {
        ItemStack held = holder.getMainHandItem();
        if (!inHand.isEmpty() || !(held.getItem() instanceof ZanpakutoItem) || !paired(held)) {
            return inHand;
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

    private static boolean paired(ItemStack held) {
        CustomModelData model = held.get(DataComponents.CUSTOM_MODEL_DATA);
        return model != null && PAIRS.contains(model.value());
    }
}
