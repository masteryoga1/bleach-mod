package io.github.masteryoga1.bleach;

import com.mojang.logging.LogUtils;
import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.block.RakedSandBlock;
import io.github.masteryoga1.bleach.camera.Album;
import io.github.masteryoga1.bleach.command.BleachCommand;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.config.SettingsFile;
import io.github.masteryoga1.bleach.emote.Emotes;
import io.github.masteryoga1.bleach.entity.BossBar;
import io.github.masteryoga1.bleach.entity.BossFloor;
import io.github.masteryoga1.bleach.entity.Harribel;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModArmorMaterials;
import io.github.masteryoga1.bleach.registry.ModBlockEntities;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModCreativeTabs;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModMenus;
import io.github.masteryoga1.bleach.registry.ModParticles;
import io.github.masteryoga1.bleach.registry.ModRecipes;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.ModWorldgen;
import io.github.masteryoga1.bleach.soul.BankaiMastery;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.HuecoMundoSpawns;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulEvents;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(BleachMod.MODID)
public final class BleachMod {
    public static final String MODID = "bleach";
    public static final Logger LOGGER = LogUtils.getLogger();

    public BleachMod(IEventBus modEventBus, ModContainer modContainer) {
        ModArmorMaterials.ARMOR_MATERIALS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModWorldgen.DENSITY_FUNCTION_TYPES.register(modEventBus);
        ModWorldgen.FEATURES.register(modEventBus);
        ModWorldgen.STRUCTURE_PLACEMENTS.register(modEventBus);
        ModWorldgen.STRUCTURE_TYPES.register(modEventBus);
        ModWorldgen.STRUCTURE_PIECES.register(modEventBus);
        ModComponents.COMPONENTS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);
        ModParticles.PARTICLES.register(modEventBus);
        ModEffects.EFFECTS.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModRecipes.RECIPE_TYPES.register(modEventBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
        SoulAttachments.ATTACHMENT_TYPES.register(modEventBus);
        BleachTriggers.TRIGGERS.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.SERVER, new SettingsFile(BleachConfig.SPEC));
        modEventBus.addListener(BleachNetwork::register);
        modEventBus.addListener(ModEntities::onAttributes);
        modEventBus.addListener(HuecoMundoSpawns::registerPlacements);
        modEventBus.addListener(ZanpakutoSpirits::register);
        modEventBus.addListener(KidoSpell::register);
        modEventBus.addListener(ModBlocks::onCommonSetup);

        SoulEvents.register(NeoForge.EVENT_BUS);
        BossBar.register(NeoForge.EVENT_BUS);
        BankaiMastery.register(NeoForge.EVENT_BUS);
        BossFloor.register(NeoForge.EVENT_BUS);
        BossLedger.register(NeoForge.EVENT_BUS);
        Harribel.register(NeoForge.EVENT_BUS);
        Emotes.register(NeoForge.EVENT_BUS);
        Album.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(BleachCommand::register);
        NeoForge.EVENT_BUS.addListener(RakedSandBlock::onTool);
    }

    /** Builds a resource location in this mod's namespace, e.g. {@code bleach:asauchi}. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
