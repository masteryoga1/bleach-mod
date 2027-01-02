package io.github.masteryoga1.bleach.pet;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The little spirits a soul can make friends with: how each goes, what it eats, where it is met, and what it is called until
 * it is given another name. Their pictures are in {@code tools/art/pets.py}, which names the same ones.
 */
public enum PetKind implements StringRepresentable {
    /** A small flame with a face. It lights the dark. */
    WISP(Gait.FLOAT, Items.SUGAR, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 1.5F, List.of("Lumi", "Hota", "Flick", "Akari", "Pip")),
    /** A black kitten with a bell. Falls hurt less beside it. */
    CAT(Gait.WALK, Items.COD, SoundEvents.CAT_AMBIENT, SoundEvents.CAT_PURREOW, 1.5F, List.of("Mochi", "Suzu", "Socks", "Bell", "Yoru")),
    /** A white fox cub with red ears and a shrine's marks. It brings what lies about. */
    FOX(Gait.WALK, Items.SWEET_BERRIES, SoundEvents.FOX_AMBIENT, SoundEvents.FOX_SNIFF, 1.5F, List.of("Maple", "Aki", "Kitsu", "Rusty", "Momiji")),
    /** A Hollow's pup that was never hungry for souls. It smells other Hollows. */
    PUP(Gait.WALK, Items.BONE, SoundEvents.WOLF_AMBIENT, SoundEvents.WOLF_PANT, 1.7F, List.of("Bones", "Poko", "Biscuit", "Hone", "Scamp")),
    /** A sparrow with a star on its breast. Reiryoku comes back faster beside it. */
    SPARROW(Gait.FLY, Items.WHEAT_SEEDS, SoundEvents.PARROT_AMBIENT, SoundEvents.PARROT_AMBIENT, 1.9F, List.of("Twinkle", "Piyo", "Chun", "Dart", "Skye")),
    /** A toad of black rock with fire in it. It swallows flames. */
    TOAD(Gait.HOP, Items.COAL, SoundEvents.FROG_AMBIENT, SoundEvents.FROG_EAT, 0.8F, List.of("Ember", "Kero", "Cinder", "Sumi", "Hibana")),
    /** Mugi the baku, out of the story adventure ({@link io.github.masteryoga1.bleach.story.Chapter}): a friend only of who has been through it. It eats bad dreams. */
    BAKU(Gait.WALK, Items.MELON_SLICE, SoundEvents.SNIFFER_IDLE, SoundEvents.SNIFFER_HAPPY, 1.8F, List.of("Mugi", "Nemu", "Yume"));

    /** How one gets about: on its feet, in hops, through the air and down again to rest, or never touching the ground. */
    public enum Gait {
        WALK, HOP, FLY, FLOAT
    }

    /** What every kind loves, and is merry of. */
    public static final TagKey<Item> TREATS = TagKey.create(Registries.ITEM, BleachMod.id("pet_food/treats"));
    public static final StreamCodec<ByteBuf, PetKind> STREAM_CODEC = ByteBufCodecs.idMapper(PetKind::byId, PetKind::ordinal);
    private static final Map<String, PetKind> BY_NAME = Arrays.stream(values()).collect(Collectors.toMap(PetKind::getSerializedName, Function.identity()));

    private final Gait gait;
    private final Item snack;
    private final SoundEvent voice, happy;
    private final float pitch;
    private final List<String> names;
    private final TagKey<Item> food;
    private final ResourceKey<LootTable> gifts;

    PetKind(Gait gait, Item snack, SoundEvent voice, SoundEvent happy, float pitch, List<String> names) {
        this.gait = gait;
        this.snack = snack;
        this.voice = voice;
        this.happy = happy;
        this.pitch = pitch;
        this.names = names;
        this.food = TagKey.create(Registries.ITEM, BleachMod.id("pet_food/" + getSerializedName()));
        this.gifts = ResourceKey.create(Registries.LOOT_TABLE, BleachMod.id("gifts/pet/" + getSerializedName()));
    }

    public static PetKind byId(int id) {
        return values()[Mth.clamp(id, 0, values().length - 1)];
    }

    /** The one of this name, or null. */
    @Nullable
    public static PetKind named(String name) {
        return BY_NAME.get(name);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("pet.bleach." + getSerializedName());
    }

    /** Where and when it is met, in words. */
    public Component home() {
        return Component.translatable("pet.bleach." + getSerializedName() + ".home");
    }

    /** What it does for its friend, in words. */
    public Component help() {
        return Component.translatable("pet.bleach." + getSerializedName() + ".help");
    }

    public Gait gait() {
        return gait;
    }

    /** What it loves best, which it is seen thinking of. Whatever is in its tag will do as well. */
    public Item snack() {
        return snack;
    }

    public boolean eats(ItemStack stack) {
        return stack.is(food) || stack.is(TREATS);
    }

    public TagKey<Item> food() {
        return food;
    }

    /** What it may bring its friend. */
    public ResourceKey<LootTable> gifts() {
        return gifts;
    }

    public SoundEvent voice() {
        return voice;
    }

    public SoundEvent happy() {
        return happy;
    }

    public float pitch() {
        return pitch;
    }

    public List<String> names() {
        return names;
    }

    /** Whether wild ones of it are about somewhere. */
    public boolean roams() {
        return this != BAKU;
    }

    /**
     * Whether one may be met at this place now. Not every soul finds a way into Soul Society or Hell, so those two kinds live in
     * a second place as well, where each can go.
     */
    public boolean livesIn(Level level, BlockPos place) {
        ResourceKey<Level> world = level.dimension();
        return switch (this) {
            case WISP -> world == Level.OVERWORLD && level.isNight();
            case CAT -> world == Level.OVERWORLD && level.isDay();
            case SPARROW -> world == Level.OVERWORLD && level.isDay() || world == BleachWorlds.SCHATTEN_BEREICH;
            case FOX -> world == BleachWorlds.SOUL_SOCIETY || world == Level.OVERWORLD && level.getBiome(place).is(BiomeTags.SPAWNS_SNOW_FOXES);
            case PUP -> world == BleachWorlds.HUECO_MUNDO;
            case TOAD -> world == BleachWorlds.HELL || world == Level.NETHER;
            case BAKU -> false;
        };
    }
}
