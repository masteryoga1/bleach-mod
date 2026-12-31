package io.github.masteryoga1.bleach.closet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EquipmentSlot;

/** The looks a player has kept at a closet to put on again, always {@link #PLACES} of them, each {@link Outfit#NONE} until it is used. */
public record Outfits(List<Outfit> kept) {
    public static final int PLACES = 3;

    /** What was seen in one place: which garment, and its look, or which armour, or nothing, for hidden armour. */
    public record Part(Cover garment, ClothesLook look) {
        static final Codec<Part> CODEC = RecordCodecBuilder.create(instance -> instance.group(Cover.CODEC.fieldOf("garment").forGetter(Part::garment),
                ClothesLook.CODEC.lenientOptionalFieldOf("look", ClothesLook.PLAIN).forGetter(Part::look)).apply(instance, Part::new));
        static final StreamCodec<ByteBuf, Part> STREAM_CODEC = StreamCodec.composite(Cover.STREAM_CODEC, Part::garment, ClothesLook.STREAM_CODEC, Part::look, Part::new);
    }

    /** One look kept, by where its parts are worn. What was bare has none, and is left alone when it is put on. */
    public record Outfit(Map<EquipmentSlot, Part> parts) {
        public static final Outfit NONE = new Outfit(Map.of());
        static final Codec<Outfit> CODEC = Codec.unboundedMap(EquipmentSlot.CODEC, Part.CODEC).xmap(Outfit::new, Outfit::parts);
        static final StreamCodec<ByteBuf, Outfit> STREAM_CODEC = ByteBufCodecs.<ByteBuf, EquipmentSlot, Part, Map<EquipmentSlot, Part>>map(
                size -> new EnumMap<>(EquipmentSlot.class), Closet.SLOT_CODEC, Part.STREAM_CODEC, Closet.SLOTS.size()).map(Outfit::new, Outfit::parts);
    }

    public static final Outfits NONE = new Outfits(List.of());
    public static final Codec<Outfits> CODEC = Outfit.CODEC.listOf().xmap(Outfits::new, Outfits::kept);
    public static final StreamCodec<ByteBuf, Outfits> STREAM_CODEC = Outfit.STREAM_CODEC.apply(ByteBufCodecs.list(PLACES)).map(Outfits::new, Outfits::kept);

    public Outfits {
        List<Outfit> all = new ArrayList<>(kept.subList(0, Math.min(kept.size(), PLACES)));
        while (all.size() < PLACES) {
            all.add(Outfit.NONE);
        }
        kept = List.copyOf(all);
    }

    /** With this one kept in this place. */
    Outfits with(int place, Outfit outfit) {
        List<Outfit> all = new ArrayList<>(kept);
        all.set(place, outfit);
        return new Outfits(all);
    }
}
