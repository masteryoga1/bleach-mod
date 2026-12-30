package io.github.masteryoga1.bleach.zanpakuto;

import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/**
 * What a soul wears for its Bankai, as everyone who sees it draws it: read from the blade in its main hand alone (its
 * owner, its stage and its model number, which every client is sent with the held stack), never from a payload or the
 * spirit's file, which no client is sent. A look belongs to a Bankai's model number, as a sheath does to a sealed or
 * Shikai blade's: Tensa Zangetsu's coat, Hihiō Zabimaru's pelt, Senbonzakura Kageyoshi's empty hand, Daiguren
 * Hyōrinmaru's wings, Hakka no Togame's robe, and Tekken Tachikaze's bands.
 */
public enum BankaiLook {
    /** Nothing: no blade of one's own in Bankai in hand, or a Bankai with no look of its own. */
    NONE(-1),
    /** Tensa Zangetsu's long black coat, its hem in tatters, by the model Zangetsu's file gives its Bankai. */
    TENSA_ZANGETSU(4),
    /** Hihiō Zabimaru's baboon pelt over the shoulders, mane and back, by the model Zabimaru's file gives its Bankai. */
    HIHIO_ZABIMARU(5),
    /** Senbonzakura Kageyoshi's empty hand: nothing is worn, and nobody, its owner included, sees a blade in it. */
    SENBONZAKURA_KAGEYOSHI(20),
    /** Daiguren Hyōrinmaru's two wings and tail of ice, by the model Hyōrinmaru's file gives its Bankai. */
    DAIGUREN_HYORINMARU(21),
    /** Hakka no Togame's white robe, closed from collar to foot, by the model Sode no Shirayuki's file gives its Bankai. */
    HAKKA_NO_TOGAME(22),
    /** Tekken Tachikaze's bands about the arms and over the head, by the model Tachikaze's file gives its Bankai. */
    TEKKEN_TACHIKAZE(60);

    private final int model;

    BankaiLook(int model) {
        this.model = model;
    }

    /** The model number of the Bankai this look goes with, as its spirit's file gives it; -1 for {@link #NONE}. */
    public int model() {
        return model;
    }

    /** Whether this look is a coat, a pelt or a robe over body and arms, which covers what its wearer has on. */
    public boolean coat() {
        return switch (this) {
            case TENSA_ZANGETSU, HIHIO_ZABIMARU, HAKKA_NO_TOGAME -> true;
            case SENBONZAKURA_KAGEYOSHI, DAIGUREN_HYORINMARU, TEKKEN_TACHIKAZE, NONE -> false;
        };
    }

    /** The look of a blade of this model number in Bankai, or {@link #NONE}. */
    public static BankaiLook forModel(int model) {
        for (BankaiLook look : values()) {
            if (look != NONE && look.model == model) {
                return look;
            }
        }
        return NONE;
    }

    /** The look of this blade if it is in Bankai, whoever holds it, or {@link #NONE}. */
    public static BankaiLook of(ItemStack blade) {
        CustomModelData model = blade.get(DataComponents.CUSTOM_MODEL_DATA);
        return model == null || ZanpakutoItem.blade(blade).stage() != ZanpakutoStage.BANKAI ? NONE : forModel(model.value());
    }

    /**
     * What this player wears for its Bankai: the look of its own blade in Bankai in its main hand, or {@link #NONE}
     * with no blade there, another's blade, a blade in Shikai or one only in the off hand. The same on the server and
     * on every client, as it reads only the held stack and the player's own id.
     */
    public static BankaiLook worn(Player player) {
        ItemStack held = player.getMainHandItem();
        return held.getItem() instanceof ZanpakutoItem && ZanpakutoItem.isOwnedBy(held, player.getUUID()) ? of(held) : NONE;
    }
}
