package io.github.masteryoga1.bleach.registry;

import com.mojang.serialization.Codec;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.Print;
import io.github.masteryoga1.bleach.closet.ClothesLook;
import io.github.masteryoga1.bleach.closet.Cover;
import io.github.masteryoga1.bleach.festival.Firework;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.squad.SquadMark;
import io.github.masteryoga1.bleach.trophy.WonBy;
import io.github.masteryoga1.bleach.zanpakuto.SwordColours;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoBlade;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's item data components. They register before items, so item properties may use them. */
public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, BleachMod.MODID);

    /** Whose zanpakutō an Asauchi has become, and how far it is released. Saved, and sent to clients. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ZanpakutoBlade>> ZANPAKUTO_BLADE =
            COMPONENTS.registerComponentType("zanpakuto_blade",
                    builder -> builder.persistent(ZanpakutoBlade.CODEC).networkSynchronized(ZanpakutoBlade.STREAM_CODEC));

    /** The colours of a zanpakutō its owner made up. Saved, and sent to clients, so that all who see it see it so. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordColours>> SWORD_COLOURS =
            COMPONENTS.registerComponentType("sword_colours",
                    builder -> builder.persistent(SwordColours.CODEC).networkSynchronized(SwordColours.STREAM_CODEC));

    /**
     * A Fullbringer's bond with an object it cherishes: whose, which object, and how long it has been held. Saved,
     * and sent to clients.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FullbringBond>> FULLBRING_BOND =
            COMPONENTS.registerComponentType("fullbring_bond",
                    builder -> builder.persistent(FullbringBond.CODEC).networkSynchronized(FullbringBond.STREAM_CODEC));

    /**
     * Whether a Seele Schneider hilt has a blade of reishi formed on it. Only the server sets it, in a
     * restored Quincy's main hand, and takes it away anywhere else. Saved, and sent to clients.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> SEELE_FORMED =
            COMPONENTS.registerComponentType("seele_formed",
                    builder -> builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /**
     * Which forging of its owner's blade an Arrancar's blade is: only the newest is its own, so every older copy
     * crumbles (see
     * {@link io.github.masteryoga1.bleach.soul.ArrancarEvents#reconcileBlades}). Saved, and sent to clients, so
     * a creative player's inventory edit keeps it.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ARRANCAR_FORGING =
            COMPONENTS.registerComponentType("arrancar_forging",
                    builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Who won a trophy, and when. Saved, and sent to clients. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WonBy>> WON_BY =
            COMPONENTS.registerComponentType("won_by",
                    builder -> builder.persistent(WonBy.CODEC).networkSynchronized(WonBy.STREAM_CODEC));

    /** On a flag: whose squad's it is. Saved, and sent to clients. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SquadMark>> SQUAD =
            COMPONENTS.registerComponentType("squad",
                    builder -> builder.persistent(SquadMark.CODEC).networkSynchronized(SquadMark.STREAM_CODEC));

    /** How a piece of the mod's clothes was made its wearer's own at a closet. Saved, and sent to clients, so that all who see it worn see it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ClothesLook>> CLOTHES_LOOK =
            COMPONENTS.registerComponentType("clothes_look",
                    builder -> builder.persistent(ClothesLook.CODEC).networkSynchronized(ClothesLook.STREAM_CODEC));

    /** On a piece of armour: what is seen in its place, one of the mod's garments or nothing (see {@link Cover}). Saved, and sent to clients. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Cover>> COVER =
            COMPONENTS.registerComponentType("cover", builder -> builder.persistent(Cover.CODEC).networkSynchronized(Cover.STREAM_CODEC));

    /** On a dish: it was stirred well, and is extra yummy. Saved, and sent to clients. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> YUMMY =
            COMPONENTS.registerComponentType("yummy", builder -> builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** What a festival's rocket bursts into. Saved, and sent to clients. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Firework>> FIREWORK =
            COMPONENTS.registerComponentType("firework", builder -> builder.persistent(Firework.CODEC).networkSynchronized(Firework.STREAM_CODEC));

    /** How much water there is in a watering can. Saved, and sent to clients. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WATER =
            COMPONENTS.registerComponentType("water", builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Which picture is printed on this, and in what frame it is. Saved, and sent to clients. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Print>> PRINT =
            COMPONENTS.registerComponentType("print", builder -> builder.persistent(Print.CODEC).networkSynchronized(Print.STREAM_CODEC));

    private ModComponents() {
    }
}
