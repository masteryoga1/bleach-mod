package io.github.masteryoga1.bleach.ride;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.Tags;

/** The beasts a soul can make friends with and ride: how fast each is, what it eats, where it is met, and how it is called at first. */
public enum RideKind implements StringRepresentable {
    /** A great red-brown boar of the Rukongai, such as the Shiba and their friends ride. */
    BOAR(12.0, 0.58F, 2, 1.28, 0.05, Items.APPLE, 0xC2332B, ModSounds.BOAR_GRUNTS, ModSounds.BOAR_SQUEALS, List.of("Botan", "Truffle", "Rumble", "Kuri", "Tank", "Momo")),
    /** An eel of the dunes, small beside Bawabawa: it swims through sand, with three on its back. */
    EEL(16.0, 0.62F, 3, 0.7, 0.0, Items.CACTUS, 0x9A55D6, ModSounds.EEL_CALLS, ModSounds.EEL_GIGGLES, List.of("Noodle", "Sandy", "Wiggle", "Churro", "Slinky", "Unagi")),
    /** A ray of the sky, of Minazuki's kind: it flies and swims. */
    RAY(13.0, 0.0F, 2, 0.72, 0.15, Items.COD, 0xF2B632, ModSounds.RAY_SINGS, ModSounds.RAY_CHIRPS, List.of("Breeze", "Kite", "Pancake", "Nami", "Cloud", "Sora"));

    public static final StreamCodec<ByteBuf, RideKind> STREAM_CODEC = ByteBufCodecs.idMapper(RideKind::byId, RideKind::ordinal);
    private static final Map<String, RideKind> BY_NAME = Arrays.stream(values()).collect(Collectors.toMap(RideKind::getSerializedName, Function.identity()));

    private final double speed, seatHigh, seatAhead;
    private final float leap;
    private final int seats, cloth;
    private final Item snack;
    private final Supplier<SoundEvent> voice, glad;
    private final List<String> names;
    private final TagKey<Item> food;

    /**
     * @param speed     how many blocks a second it runs at full speed with one heart
     * @param leap      how hard it jumps
     * @param seats     how many it bears
     * @param seatHigh  how high over its feet they sit
     * @param seatAhead how far before its middle the first does
     * @param cloth     the colour of what it wears once it is somebody's, until it is dyed
     */
    RideKind(double speed, float leap, int seats, double seatHigh, double seatAhead, Item snack, int cloth, Supplier<SoundEvent> voice, Supplier<SoundEvent> glad, List<String> names) {
        this.speed = speed;
        this.leap = leap;
        this.seats = seats;
        this.seatHigh = seatHigh;
        this.seatAhead = seatAhead;
        this.snack = snack;
        this.cloth = cloth;
        this.voice = voice;
        this.glad = glad;
        this.names = names;
        this.food = TagKey.create(Registries.ITEM, BleachMod.id("ride_food/" + getSerializedName()));
    }

    public static RideKind byId(int id) {
        return values()[Mth.clamp(id, 0, values().length - 1)];
    }

    /** The one of this name, or null. */
    @Nullable
    public static RideKind named(String name) {
        return BY_NAME.get(name);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("ride.bleach." + getSerializedName());
    }

    /** Where it is met, in words. */
    public Component home() {
        return Component.translatable("ride.bleach." + getSerializedName() + ".home");
    }

    /** What it can do, in words. */
    public Component help() {
        return Component.translatable("ride.bleach." + getSerializedName() + ".help");
    }

    public double speed() {
        return speed;
    }

    public float leap() {
        return leap;
    }

    public int seats() {
        return seats;
    }

    public double seatHigh() {
        return seatHigh;
    }

    public double seatAhead() {
        return seatAhead;
    }

    /** What it loves best, which it is seen thinking of. Whatever is in its tag will do as well. */
    public Item snack() {
        return snack;
    }

    public boolean eats(ItemStack stack) {
        return stack.is(food) || stack.is(PetKind.TREATS);
    }

    public TagKey<Item> food() {
        return food;
    }

    public int cloth() {
        return cloth;
    }

    public SoundEvent voice() {
        return voice.get();
    }

    public SoundEvent glad() {
        return glad.get();
    }

    public List<String> names() {
        return names;
    }

    /** Whether it goes along to this world: none flies between the islands of the Soul King Palace, or up the castle that was made of them. */
    public boolean goesTo(Level level) {
        return this != RAY || level.dimension() != BleachWorlds.REIOKYU && level.dimension() != BleachWorlds.WAHRWELT;
    }

    /** Whether one may be met at this place. Not every soul finds a way into Soul Society, so each kind has a home elsewhere too. */
    public boolean livesIn(Level level, BlockPos place) {
        ResourceKey<Level> world = level.dimension();
        Holder<Biome> land = level.getBiome(place);
        return switch (this) {
            case BOAR -> world == BleachWorlds.SOUL_SOCIETY || world == Level.OVERWORLD
                    && (land.is(BiomeTags.IS_FOREST) || land.is(BiomeTags.IS_TAIGA) || land.is(BiomeTags.IS_JUNGLE) || land.is(BiomeTags.IS_SAVANNA) || land.is(Tags.Biomes.IS_PLAINS));
            case EEL -> world == BleachWorlds.HUECO_MUNDO || world == Level.OVERWORLD && (land.is(Tags.Biomes.IS_DESERT) || land.is(BiomeTags.IS_BADLANDS));
            case RAY -> world == BleachWorlds.SOUL_SOCIETY || world == Level.OVERWORLD
                    && (land.is(BiomeTags.IS_BEACH) || land.is(BiomeTags.IS_OCEAN) || land.is(BiomeTags.IS_RIVER) || land.is(Tags.Biomes.IS_MOUNTAIN_PEAK));
        };
    }
}
