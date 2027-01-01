package io.github.masteryoga1.bleach.zanpakuto;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.OwnSwords;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

/**
 * The zanpakutō spirits a world knows, read from data packs at
 * {@code data/<namespace>/bleach/zanpakuto_spirit/<id>.json} when the world loads (not on
 * {@code /reload}). The registry stays on the server and is never sent to clients, so joining needs
 * no matching data and nothing on the client may look a spirit up: there, every lookup finds nothing.
 */
public final class ZanpakutoSpirits {
    public static final ResourceKey<Registry<ZanpakutoSpirit>> REGISTRY =
            ResourceKey.createRegistryKey(BleachMod.id("zanpakuto_spirit"));

    /** Ichigo's: a constant release whose technique is Getsuga Tenshō. */
    public static final ResourceKey<ZanpakutoSpirit> ZANGETSU = ResourceKey.create(REGISTRY, BleachMod.id("zangetsu"));
    /** Renji's: a power type whose blade lashes out in segments. */
    public static final ResourceKey<ZanpakutoSpirit> ZABIMARU = ResourceKey.create(REGISTRY, BleachMod.id("zabimaru"));

    /** Byakuya's: a power type whose blade scatters into petals. */
    public static final ResourceKey<ZanpakutoSpirit> SENBONZAKURA =
            ResourceKey.create(REGISTRY, BleachMod.id("senbonzakura"));

    /** Tōshirō Hitsugaya's: a kidō type whose blade is ice. */
    public static final ResourceKey<ZanpakutoSpirit> HYORINMARU =
            ResourceKey.create(REGISTRY, BleachMod.id("hyorinmaru"));

    /** Rukia Kuchiki's: a kidō type whose blade dances, and leaves ice. */
    public static final ResourceKey<ZanpakutoSpirit> SODE_NO_SHIRAYUKI =
            ResourceKey.create(REGISTRY, BleachMod.id("sode_no_shirayuki"));

    /** Soi Fon's: a power type whose sting must meet the same side twice. */
    public static final ResourceKey<ZanpakutoSpirit> SUZUMEBACHI =
            ResourceKey.create(REGISTRY, BleachMod.id("suzumebachi"));

    /** Kaien Shiba's: a kidō type whose blade is a trident, and brings water. */
    public static final ResourceKey<ZanpakutoSpirit> NEJIBANA =
            ResourceKey.create(REGISTRY, BleachMod.id("nejibana"));

    /** Rangiku Matsumoto's: a kidō type whose blade falls to ash. */
    public static final ResourceKey<ZanpakutoSpirit> HAINEKO = ResourceKey.create(REGISTRY, BleachMod.id("haineko"));

    /** Izuru Kira's: a power type whose blade makes heavy what it touches. */
    public static final ResourceKey<ZanpakutoSpirit> WABISUKE = ResourceKey.create(REGISTRY, BleachMod.id("wabisuke"));

    /** Gin Ichimaru's: a power type whose short blade runs out a hundred times its length. */
    public static final ResourceKey<ZanpakutoSpirit> SHINSO = ResourceKey.create(REGISTRY, BleachMod.id("shinso"));
    /** Momo Hinamori's: a kidō type that throws balls of fire. */
    public static final ResourceKey<ZanpakutoSpirit> TOBIUME = ResourceKey.create(REGISTRY, BleachMod.id("tobiume"));
    /** Mayuri Kurotsuchi's: a kidō type, by its poison, that takes the use of whatever limb it cuts. */
    public static final ResourceKey<ZanpakutoSpirit> ASHISOGI_JIZO =
            ResourceKey.create(REGISTRY, BleachMod.id("ashisogi_jizo"));
    /** Genryūsai Yamamoto's: a kidō type, the strongest of fire, which comes only to a soul that has burnt for it. */
    public static final ResourceKey<ZanpakutoSpirit> RYUJIN_JAKKA =
            ResourceKey.create(REGISTRY, BleachMod.id("ryujin_jakka"));
    /** Shūhei Hisagi's: a power type, two sickles on one chain, whose wielder is afraid of him. */
    public static final ResourceKey<ZanpakutoSpirit> KAZESHINI = ResourceKey.create(REGISTRY, BleachMod.id("kazeshini"));
    /** Jūshirō Ukitake's: a kidō type, two blades on one cord that turn a foe's own power on it. */
    public static final ResourceKey<ZanpakutoSpirit> SOGYO_NO_KOTOWARI =
            ResourceKey.create(REGISTRY, BleachMod.id("sogyo_no_kotowari"));
    /** Shunsui Kyōraku's: a power type, two blades, and two women who make their foes play. */
    public static final ResourceKey<ZanpakutoSpirit> KATEN_KYOKOTSU =
            ResourceKey.create(REGISTRY, BleachMod.id("katen_kyokotsu"));
    /** Ikkaku Madarame's: a power type, a spear that comes apart into three staves on chains. */
    public static final ResourceKey<ZanpakutoSpirit> HOZUKIMARU = ResourceKey.create(REGISTRY, BleachMod.id("hozukimaru"));
    /** Sajin Komamura's: a power type, and a giant that strikes as its wielder does. */
    public static final ResourceKey<ZanpakutoSpirit> TENKEN = ResourceKey.create(REGISTRY, BleachMod.id("tenken"));
    /** Kaname Tōsen's: a kidō type, the cricket whose song fells who hears it. */
    public static final ResourceKey<ZanpakutoSpirit> SUZUMUSHI = ResourceKey.create(REGISTRY, BleachMod.id("suzumushi"));
    /** Shinji Hirako's: a kidō type, whose scent turns the world upside down. */
    public static final ResourceKey<ZanpakutoSpirit> SAKANADE = ResourceKey.create(REGISTRY, BleachMod.id("sakanade"));
    /** Rōjūrō Ōtoribashi's: a kidō type, a golden whip that is played like a string. */
    public static final ResourceKey<ZanpakutoSpirit> KINSHARA = ResourceKey.create(REGISTRY, BleachMod.id("kinshara"));
    /** Kensei Muguruma's: a power type, a combat knife whose cuts explode. */
    public static final ResourceKey<ZanpakutoSpirit> TACHIKAZE = ResourceKey.create(REGISTRY, BleachMod.id("tachikaze"));

    private ZanpakutoSpirits() {
    }

    /** Registers the spirits as a data pack registry, with no network codec, so it is never synced. */
    public static void register(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(REGISTRY, ZanpakutoSpirit.CODEC);
    }

    /** The world's spirits; empty on a client, which never receives them. */
    public static Optional<Registry<ZanpakutoSpirit>> registry(Level level) {
        return level.registryAccess().registry(REGISTRY);
    }

    /** The spirit with this id, if the world has it: one out of a file, or one that a player made up ({@link OwnSwords}). */
    public static Optional<ZanpakutoSpirit> get(Level level, ResourceLocation id) {
        return registry(level).flatMap(spirits -> spirits.getOptional(id)).or(() -> OwnSwords.spirit(level, id));
    }

    /** The spirit with this id, if there is an id and the world has it. */
    public static Optional<ZanpakutoSpirit> get(Level level, Optional<ResourceLocation> id) {
        return id.flatMap(found -> get(level, found));
    }

    /** Whether the world has the spirit with this id, and it gives no Bankai: not asked of one the world has lost. */
    public static boolean givesNoBankai(Level level, Optional<ResourceLocation> id) {
        return get(level, id).filter(spirit -> spirit.bankai().isEmpty()).isPresent();
    }
}
