package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.BleachMod;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

/** The mod's eight worlds, and the one place travel code looks a world up, which a game test can point elsewhere. */
public final class BleachWorlds {
    public static final ResourceKey<Level> SOUL_SOCIETY = world("soul_society");
    /** Hueco Mundo's key: white dunes under an endless midnight, over the Forest of Menos. */
    public static final ResourceKey<Level> HUECO_MUNDO = world("hueco_mundo");
    /** The Dangai's key: the corridor between the worlds, which the Senkaimon's unguided cross. */
    public static final ResourceKey<Level> DANGAI = world("dangai");
    /** Hell's key: black rock over a sea of lava, where the Gate of Hell leads. */
    public static final ResourceKey<Level> HELL = world("hell");
    /** The Schatten Bereich's key: the hidden city of the Quincy, in Seireitei's shadow. */
    public static final ResourceKey<Level> SCHATTEN_BEREICH = world("schatten_bereich");
    /** The Soul King Palace's key: islands in the sky over Soul Society, where the Royal Guard keeps the Soul King. */
    public static final ResourceKey<Level> REIOKYU = world("reiokyu");
    /** Wahrwelt's key: what Yhwach made of that palace, a star of rock in a dark sky with his castle on it. */
    public static final ResourceKey<Level> WAHRWELT = world("wahrwelt");
    /** The key of Yukio's world: a dark with nothing in it but the stages of his game ({@link GameStage}). No spirit world. */
    public static final ResourceKey<Level> DIGITAL_SPACE = world("digital_space");
    public static final ResourceKey<DimensionType> SOUL_SOCIETY_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, BleachMod.id("soul_society"));
    public static final ResourceKey<NoiseGeneratorSettings> SOUL_SOCIETY_NOISE =
            ResourceKey.create(Registries.NOISE_SETTINGS, BleachMod.id("soul_society"));
    public static final ResourceKey<DimensionType> HUECO_MUNDO_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, BleachMod.id("hueco_mundo"));
    public static final ResourceKey<NoiseGeneratorSettings> HUECO_MUNDO_NOISE =
            ResourceKey.create(Registries.NOISE_SETTINGS, BleachMod.id("hueco_mundo"));
    public static final ResourceKey<DimensionType> HELL_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, BleachMod.id("hell"));
    public static final ResourceKey<NoiseGeneratorSettings> HELL_NOISE =
            ResourceKey.create(Registries.NOISE_SETTINGS, BleachMod.id("hell"));
    public static final ResourceKey<DimensionType> SCHATTEN_BEREICH_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, BleachMod.id("schatten_bereich"));
    public static final ResourceKey<NoiseGeneratorSettings> SCHATTEN_BEREICH_NOISE =
            ResourceKey.create(Registries.NOISE_SETTINGS, BleachMod.id("schatten_bereich"));
    public static final ResourceKey<DimensionType> REIOKYU_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, BleachMod.id("reiokyu"));
    public static final ResourceKey<NoiseGeneratorSettings> REIOKYU_NOISE =
            ResourceKey.create(Registries.NOISE_SETTINGS, BleachMod.id("reiokyu"));

    public static final ResourceKey<DimensionType> WAHRWELT_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, BleachMod.id("wahrwelt"));
    public static final ResourceKey<NoiseGeneratorSettings> WAHRWELT_NOISE =
            ResourceKey.create(Registries.NOISE_SETTINGS, BleachMod.id("wahrwelt"));

    private static final Map<ResourceKey<Level>, ResourceKey<Level>> STAND_INS = new ConcurrentHashMap<>();

    private BleachWorlds() {
    }

    /** The server's world for this key, or for its stand-in while a test has set one; null if it has neither. */
    @Nullable
    public static ServerLevel level(MinecraftServer server, ResourceKey<Level> world) {
        return server.getLevel(STAND_INS.getOrDefault(world, world));
    }

    /** For game tests only: looks up {@code standIn} wherever {@code world} is asked for, or stops when it is null. */
    public static void standIn(ResourceKey<Level> world, @Nullable ResourceKey<Level> standIn) {
        if (standIn == null) {
            STAND_INS.remove(world);
        } else {
            STAND_INS.put(world, standIn);
        }
    }

    /** Whether this is one of the mod's spirit worlds: Soul Society and its palace, Hueco Mundo, the Dangai, Hell, the Schatten Bereich or Wahrwelt. */
    public static boolean isSpiritWorld(ResourceKey<Level> world) {
        return world == SOUL_SOCIETY || world == HUECO_MUNDO || world == DANGAI || world == HELL
                || world == SCHATTEN_BEREICH || world == REIOKYU || world == WAHRWELT;
    }

    private static ResourceKey<Level> world(String name) {
        return ResourceKey.create(Registries.DIMENSION, BleachMod.id(name));
    }
}
