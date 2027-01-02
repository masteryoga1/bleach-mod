package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.block.DivisionBannerBlock;
import io.github.masteryoga1.bleach.entity.AcademyInstructor;
import io.github.masteryoga1.bleach.entity.Adjuchas;
import io.github.masteryoga1.bleach.entity.BatHollow;
import io.github.masteryoga1.bleach.entity.Bawabawa;
import io.github.masteryoga1.bleach.entity.BruteHollow;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.DutyShinigami;
import io.github.masteryoga1.bleach.entity.FestivalProp;
import io.github.masteryoga1.bleach.entity.FishboneD;
import io.github.masteryoga1.bleach.entity.Fraccion;
import io.github.masteryoga1.bleach.entity.Gillian;
import io.github.masteryoga1.bleach.entity.GrandFisher;
import io.github.masteryoga1.bleach.entity.Hexapodus;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.entity.HoundHollow;
import io.github.masteryoga1.bleach.entity.InnerHollow;
import io.github.masteryoga1.bleach.entity.KisukeUrahara;
import io.github.masteryoga1.bleach.entity.LetztPfeil;
import io.github.masteryoga1.bleach.entity.NelFriend;
import io.github.masteryoga1.bleach.entity.QuincyElder;
import io.github.masteryoga1.bleach.entity.QuincyHunter;
import io.github.masteryoga1.bleach.entity.RideBeast;
import io.github.masteryoga1.bleach.entity.Runuganga;
import io.github.masteryoga1.bleach.entity.SandLizard;
import io.github.masteryoga1.bleach.entity.ScorpionHollow;
import io.github.masteryoga1.bleach.entity.SeeleSchneiderPfeil;
import io.github.masteryoga1.bleach.entity.SerpentHollow;
import io.github.masteryoga1.bleach.entity.Shrieker;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
import io.github.masteryoga1.bleach.entity.TownFolk;
import io.github.masteryoga1.bleach.entity.VastoLorde;
import io.github.masteryoga1.bleach.entity.WoundedShinigami;
import io.github.masteryoga1.bleach.item.FireworkShellItem;
import io.github.masteryoga1.bleach.item.SledItem;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModBlockEntities;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModMenus;
import io.github.masteryoga1.bleach.ride.RideKind;
import io.github.masteryoga1.bleach.ride.Rides;
import io.github.masteryoga1.bleach.snow.SnowSides;
import io.github.masteryoga1.bleach.soul.AmorEffect;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.zanpakuto.SwordColours;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/**
 * Client-only entry point: HUD, screens, key bindings, and how souls, zanpakutō techniques, the
 * Quincy's reishi, a Hollow's body (a Menos player's whole body too) and a Cero are drawn.
 */
@Mod(value = BleachMod.MODID, dist = Dist.CLIENT)
public final class BleachClient {
    public static final String KEY_CATEGORY = "key.categories.bleach";

    public static final KeyMapping SOUL_SCREEN_KEY = new KeyMapping("key.bleach.soul_screen",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, KEY_CATEGORY);
    public static final KeyMapping REIATSU_RELEASE_KEY = new KeyMapping("key.bleach.reiatsu_release",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, KEY_CATEGORY);

    public static final KeyMapping FLASH_STEP_KEY = new KeyMapping("key.bleach.flash_step",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, KEY_CATEGORY);
    public static final KeyMapping ADVANCED_ART_KEY = new KeyMapping("key.bleach.advanced_art",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, KEY_CATEGORY);

    /** Opens the page of poses and dances. */
    public static final KeyMapping EMOTE_KEY = new KeyMapping("key.bleach.emote",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, KEY_CATEGORY);

    /** The inner Hollow's placeholder skin, drawn by the art script: its host's white double, unmasked. */
    private static final ResourceLocation INNER_HOLLOW_TEXTURE = BleachMod.id("textures/entity/inner_hollow.png");

    /** Whether the release key was down last tick, so holding it (and key repeat) toggles only once. */
    private static boolean releaseKeyWasDown;
    /** The same for the advanced art key, whose arts one press asks for once. */
    private static boolean advancedArtKeyWasDown;

    public BleachClient(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.CLIENT, BleachClientConfig.SPEC);
        modEventBus.addListener(BleachClient::registerGuiLayers);
        modEventBus.addListener(BleachClient::registerKeyMappings);
        modEventBus.addListener(BleachClient::addLayers);
        modEventBus.addListener(BleachClient::registerScreens);
        modEventBus.addListener(BleachClient::registerRenderers);
        modEventBus.addListener(BambooFountainRenderer::onModels);
        OwnBowArt.register(modEventBus);
        PictureItemRenderer.register(modEventBus);
        SquadFlagItemRenderer.register(modEventBus);
        OwnFullbringArt.register(modEventBus);
        modEventBus.addListener(BleachModelLayers::register);
        modEventBus.addListener(HuecoMundoEffects::register);
        modEventBus.addListener(HellEffects::register);
        modEventBus.addListener(SchattenEffects::register);
        modEventBus.addListener(ReiokyuEffects::register);
        modEventBus.addListener(WahrweltEffects::register);
        modEventBus.addListener(DigitalEffects::register);
        modEventBus.addListener(BleachClient::registerClientExtensions);
        modEventBus.addListener(BleachClient::registerItemColours);
        modEventBus.addListener(BleachClient::onClientSetup);
        modEventBus.addListener(ClothesTextures::onItemColours);
        modEventBus.addListener(ClothesTextures::onReloadListeners);
        PowerParticles.register(modEventBus);
        PowerTrails.register();
        PowerShake.register();
        QuincyClient.register(modEventBus);
        HollowPlayerClient.register(NeoForge.EVENT_BUS);
        HollowGlide.register(NeoForge.EVENT_BUS);
        // Friends of one world are none of the next.
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> MatesHud.set(List.of()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> RaceHud.set(null));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> HideHud.set(null));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> TournamentHud.set(null));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> HuntHud.set(null));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            StoryHud.set(null);
            StoryTalkScreen.forget();
            StoryEndScreen.comes(null);
        });
        NeoForge.EVENT_BUS.addListener(StoryTalkScreen::onClientTick);
        NeoForge.EVENT_BUS.addListener(StoryEndScreen::onClientTick);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> SwordScreen.forget());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> DesignScreen.forget());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            SnowCover.forget();
            SnowSplats.forget();
        });
        NeoForge.EVENT_BUS.addListener(SnowCover::onTick);
        NeoForge.EVENT_BUS.addListener(SnowCover::onSection);
        NeoForge.EVENT_BUS.addListener(SnowSky::onFog);
        NeoForge.EVENT_BUS.addListener(ClientEmotes::onLeave);
        NeoForge.EVENT_BUS.addListener(CameraView::onLeave);
        NeoForge.EVENT_BUS.addListener(CameraView::onFov);
        // First of all: what others draw over the world must not be in a picture, and is not drawn at all then.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, CameraView::onGui);
        NeoForge.EVENT_BUS.addListener(CameraView::onSaid);
        NeoForge.EVENT_BUS.addListener(ClientEmotes::onNewBody);
        NeoForge.EVENT_BUS.addListener(ClientEmotes::onTick);
        NeoForge.EVENT_BUS.addListener(DanceParty::onRenderStage);
        NeoForge.EVENT_BUS.addListener(DanceMusic::onPlay);
        NeoForge.EVENT_BUS.addListener(DanceCamera::onAngles);
        NeoForge.EVENT_BUS.addListener(DanceCamera::onDistance);
        NeoForge.EVENT_BUS.addListener(RaceHud::onFov);
        NeoForge.EVENT_BUS.addListener(HideHud::onFov);
        NeoForge.EVENT_BUS.addListener(HideHud::onNameTag);
        NeoForge.EVENT_BUS.addListener(RaceRings::onRenderStage);
        NeoForge.EVENT_BUS.addListener(RaceRings::onRenderPlayer);
        NeoForge.EVENT_BUS.addListener(MenosPlayerRenderer::onRenderPlayer);
        NeoForge.EVENT_BUS.addListener(BleachClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(FireworkSky::onClientTick);
        NeoForge.EVENT_BUS.addListener(ClothesTextures::onTooltip);
        NeoForge.EVENT_BUS.addListener(UtsusemiImageRenderer::onTick);
        NeoForge.EVENT_BUS.addListener(ShunkoLayer::onRenderArm);
        NeoForge.EVENT_BUS.addListener(LiquidLook::onRenderPlayer);
        NeoForge.EVENT_BUS.addListener(LiquidLook::onRenderHand);
        // The sky under Las Noches' dome, ticked before the smoke test so its beat reads this tick's tint.
        HuecoMundoEffects.registerTint(NeoForge.EVENT_BUS);
        SenselessView.register(NeoForge.EVENT_BUS);
        SakasamaView.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(ReishiFootingClient::onClientTickPre);
        NeoForge.EVENT_BUS.addListener(ReishiFootingClient::onPlayerTickPre);
        NeoForge.EVENT_BUS.addListener(BleachClient::onRenderLiving);
        NeoForge.EVENT_BUS.addListener(BleachClient::onCameraDistance);
        NeoForge.EVENT_BUS.addListener(BleachClient::onInteractionKey);
        if (ClientSmokeTest.isEnabled()) {
            NeoForge.EVENT_BUS.addListener(ClientSmokeTest::onClientTick);
            NeoForge.EVENT_BUS.addListener(ClientSmokeTest::onSystemChat);
            NeoForge.EVENT_BUS.addListener(ClientSmokeTest::onRenderFrame);
        }
    }

    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, ReiryokuHud.ID, ReiryokuHud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, MatesHud.ID, MatesHud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, RaceHud.ID, RaceHud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, HideHud.ID, HideHud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, TournamentHud.ID, TournamentHud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, HuntHud.ID, HuntHud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, StoryHud.ID, StoryHud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, DanceParty.ID, DanceParty::render);
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, HideHud.EYES, HideHud::renderEyes);
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, JinzenOverlay.ID, JinzenOverlay::render);
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, QuincyClient.POISON_LAYER_ID, QuincyClient::renderPoison);
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, YearsOverlay.ID, YearsOverlay::render);
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, FearOverlay.ID, FearOverlay::render);
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, SnowSplats.ID, SnowSplats::render);
        // Registered last, so it goes straight above vanilla's camera overlays, beneath Jinzen, the poison and the years.
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, HollowPlayerClient.MASK_EDGE_LAYER_ID,
                HollowPlayerClient::renderMaskEdge);
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(SOUL_SCREEN_KEY);
        event.register(REIATSU_RELEASE_KEY);
        event.register(FLASH_STEP_KEY);
        event.register(ADVANCED_ART_KEY);
        event.register(ReishiFootingClient.REISHI_FOOTING_KEY);
        event.register(ZanpakutoKeys.RELEASE);
        event.register(ZanpakutoKeys.SEAL);
        event.register(ZanpakutoKeys.TECHNIQUE);
        event.register(ZanpakutoKeys.MASK);
        event.register(QuincyClient.BLUT_KEY);
        event.register(QuincyClient.FORM_KEY);
        event.register(HollowKeys.DEVOUR);
        event.register(HollowKeys.CERO);
        event.register(KidoKeys.CAST);
        event.register(GateKeys.OPEN);
        event.register(SenseKeys.SENSE);
        event.register(EMOTE_KEY);
        event.register(RideKeys.WHISTLE);
    }

    /** A sled is painted, a firework bears the two colours it bursts into, and a sword of a player's own making those it was given. */
    private static void registerItemColours(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 0 ? -1 : 0xFF000000 | SledItem.paint(stack).getTextureDiffuseColor(), ModItems.SLED.get());
        event.register((stack, layer) -> layer == 0 ? -1 : 0xFF000000 | (layer == 1 ? FireworkShellItem.kind(stack).colour() : FireworkShellItem.kind(stack).second()),
                ModItems.FIREWORK_SHELL.get());
        event.register((stack, layer) -> {
            SwordColours own = stack.get(ModComponents.SWORD_COLOURS.get());
            return own == null ? -1 : own.layer(layer);
        }, ModItems.ASAUCHI.get());
    }

    /**
     * The Bakudō effects have no icon, on the HUD or in the inventory: the bind is drawn on the creature, and its
     * refusals say it. The HUD would skip them anyway, as they are made with no icon, but the inventory draws every
     * effect its client extension lets it.
     */
    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerMobEffect(new IClientMobEffectExtensions() {
            @Override
            public boolean isVisibleInInventory(MobEffectInstance instance) {
                return false;
            }

            @Override
            public boolean isVisibleInGui(MobEffectInstance instance) {
                return false;
            }
        }, ModEffects.BAKUDO_BOUND, ModEffects.BAKUDO_HELD, ModEffects.AMOR_LEG, ModEffects.AMOR_ARM, ModEffects.HUSH,
                ModEffects.SENSELESS, ModEffects.INVERTED);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.TAILORING.get(), TailoringScreen::new);
    }

    /**
     * Gives the division banner's item its division's place in order over 16, by which the item model's overrides draw
     * that division's banner in the hand and the tab. Run on the main thread, as the property map is not safe to fill
     * from the parallel setup.
     */
    private static void onClientSetup(FMLClientSetupEvent event) {
        ClampedItemPropertyFunction division = (stack, level, entity, seed) ->
                DivisionBannerBlock.divisionOf(stack).ordinal() / 16.0F;
        event.enqueueWork(() -> ItemProperties.register(ModItems.DIVISION_BANNER.get(), BleachMod.id("division"), division));
        // Hōzukimaru come apart: the hand that swings the staves holds the first of them.
        ClampedItemPropertyFunction split = (stack, level, holder, seed) ->
                holder != null && PairedBlades.isSplit(holder, stack) ? 1.0F : 0.0F;
        event.enqueueWork(() -> ItemProperties.register(ModItems.ASAUCHI.get(), BleachMod.id("split"), split));
        // Sakanade as it spins: the hand holds only its ring.
        ClampedItemPropertyFunction spun = (stack, level, holder, seed) ->
                holder != null && PairedBlades.isSpun(holder, stack) ? 1.0F : 0.0F;
        event.enqueueWork(() -> ItemProperties.register(ModItems.ASAUCHI.get(), BleachMod.id("spun"), spun));
        // A spirit rod whose line is out, as vanilla's; in the hand of one of the town it always is.
        ClampedItemPropertyFunction cast = (stack, level, holder, seed) -> holder instanceof TownFolk || holder instanceof Player fisher && fisher.fishing != null
                && (fisher.getMainHandItem() == stack || fisher.getOffhandItem() == stack && !(fisher.getMainHandItem().getItem() instanceof FishingRodItem)) ? 1.0F : 0.0F;
        event.enqueueWork(() -> ItemProperties.register(ModItems.SPIRIT_ROD.get(), BleachMod.id("cast"), cast));
        event.enqueueWork(ClothesTextures::addProperties);
    }

    /**
     * The Academy's instructor, the wounded Shinigami, the Quincy Elder and the Quincy Hunter wear four of the game's
     * default player skins until the mod has its own, no two alike, and a Shinigami on duty, Kisuke Urahara and the
     * divisions' officers, one of four by division or one by name, the mod's own placeholder skins. An Arrancar wears
     * another under its uniform, and a Visored's inner Hollow another of the mod's, holding the copy of its
     * host's blade out as an Arrancar holds its own. Hollows use the vanilla spider and wolf models or simple ones of the
     * mod's, and a Plus looks like a villager.
     * Zanpakutō techniques and Gintō spells are drawn from plain shapes and the mod's placeholder
     * textures, the Heilig Pfeil, the fired Seele Schneider and the Letzt Pfeil as vanilla arrows
     * in the mod's own textures, and a Cero as the vanilla beacon beam in its own colour (Negación's light and the
     * Caja Negación's cage too, in pale gold).
     * The type arguments are spelled out rather than left for the compiler to infer through the lambdas.
     */
    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.DISPLAY.get(), DisplayRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.STOVE.get(), StoveRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.GOLDFISH_BOWL.get(), GoldfishBowlRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.BAMBOO_FOUNTAIN.get(), BambooFountainRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SQUAD_FLAG.get(), SquadFlagRenderer::new);
        ResourceLocation instructor = ResourceLocation.withDefaultNamespace("textures/entity/player/wide/kai.png");
        ResourceLocation wounded = ResourceLocation.withDefaultNamespace("textures/entity/player/wide/noor.png");
        event.registerEntityRenderer(ModEntities.ACADEMY_INSTRUCTOR.get(),
                context -> new ShinigamiNpcRenderer<AcademyInstructor>(context, npc -> instructor));
        event.registerEntityRenderer(ModEntities.WOUNDED_SHINIGAMI.get(),
                context -> new ShinigamiNpcRenderer<WoundedShinigami>(context, npc -> wounded));
        ResourceLocation duty = BleachMod.id("textures/entity/duty_shinigami.png");
        event.registerEntityRenderer(ModEntities.DUTY_SHINIGAMI.get(),
                context -> new ShinigamiNpcRenderer<DutyShinigami>(context, npc -> duty));
        List<ResourceLocation> officers = IntStream.rangeClosed(1, 4)
                .mapToObj(face -> BleachMod.id("textures/entity/division_officer_" + face + ".png")).toList();
        // In the order of DivisionOfficer.Person, after its nobody.
        List<ResourceLocation> captains = Stream.of("yamamoto", "kyoraku", "ukitake")
                .map(name -> BleachMod.id("textures/entity/" + name + ".png")).toList();
        event.registerEntityRenderer(ModEntities.DIVISION_OFFICER.get(), context -> {
            var renderer = new ShinigamiNpcRenderer<DivisionOfficer>(context, officer ->
                    officer.person() == DivisionOfficer.Person.NOBODY
                            ? officers.get(officer.division().ordinal() % officers.size())
                            : captains.get(officer.person().ordinal() - 1));
            renderer.addLayer(new GoteiLayer<>(renderer, context.getModelSet(), DivisionOfficer::goteiLook));
            renderer.addLayer(new BeardLayer(renderer, context.getModelSet()));
            return renderer;
        });
        event.registerEntityRenderer(ModEntities.CAPTAIN.get(), CaptainRenderer::new);
        event.registerEntityRenderer(ModEntities.ROYAL_GUARD.get(), RoyalGuardRenderer::new);
        event.registerEntityRenderer(ModEntities.XCUTION.get(), XcutionRenderer::new);
        event.registerEntityRenderer(ModEntities.VISORED.get(), VisoredRenderer::new);
        event.registerEntityRenderer(ModEntities.INVADER.get(), InvaderRenderer::new);
        event.registerEntityRenderer(ModEntities.SEAT.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.TRAINING_DUMMY.get(), TrainingDummyRenderer::new);
        // Kisuke Urahara in his gigai: a player's model in the placeholder skin, his striped hat on its hat layer.
        ResourceLocation urahara = BleachMod.id("textures/entity/kisuke_urahara.png");
        event.registerEntityRenderer(ModEntities.KISUKE_URAHARA.get(),
                context -> new HumanoidMobRenderer<KisukeUrahara, PlayerModel<KisukeUrahara>>(context,
                        new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F) {
                    @Override
                    public ResourceLocation getTextureLocation(KisukeUrahara entity) {
                        return urahara;
                    }
                });
        ResourceLocation elder = ResourceLocation.withDefaultNamespace("textures/entity/player/wide/zuri.png");
        ResourceLocation hunter = ResourceLocation.withDefaultNamespace("textures/entity/player/wide/efe.png");
        event.registerEntityRenderer(ModEntities.QUINCY_ELDER.get(),
                context -> new QuincyNpcRenderer<QuincyElder>(context, elder));
        event.registerEntityRenderer(ModEntities.QUINCY_HUNTER.get(),
                context -> new QuincyNpcRenderer<QuincyHunter>(context, hunter));
        event.registerEntityRenderer(ModEntities.SOLDAT.get(), SoldatRenderer::new);
        event.registerEntityRenderer(ModEntities.JAMES.get(), context -> new QuincyNpcRenderer<>(context,
                BleachMod.id("textures/entity/james.png")));
        event.registerEntityRenderer(ModEntities.BAZZ_B.get(), context -> new SternritterRenderer<>(context, BleachModelLayers.BAZZ_B,
                BleachMod.id("textures/entity/bazz_b.png"), 0xFFF0DC));
        event.registerEntityRenderer(ModEntities.BAMBIETTA.get(), context -> new SternritterRenderer<>(context, BleachModelLayers.BAMBIETTA,
                BleachMod.id("textures/entity/bambietta.png"), 0xFFC8D4));
        event.registerEntityRenderer(ModEntities.AS_NODT.get(), context -> new SternritterRenderer<>(context, BleachModelLayers.AS_NODT,
                BleachMod.id("textures/entity/as_nodt.png"), 0xB48CFF));
        event.registerEntityRenderer(ModEntities.MASK_DE_MASCULINE.get(), context -> new SternritterRenderer<>(context, BleachModelLayers.MASK_DE_MASCULINE,
                BleachMod.id("textures/entity/mask_de_masculine.png"), 0xFFD23C));
        event.registerEntityRenderer(ModEntities.CANDICE.get(), context -> new SternritterRenderer<>(context, BleachModelLayers.CANDICE,
                BleachMod.id("textures/entity/candice.png"), 0xFFF27A));
        event.registerEntityRenderer(ModEntities.ASKIN.get(), context -> new SternritterRenderer<>(context, BleachModelLayers.ASKIN,
                BleachMod.id("textures/entity/askin.png"), 0xE9A6F0));
        event.registerEntityRenderer(ModEntities.GREMMY.get(), context -> new SternritterRenderer<>(context, BleachModelLayers.GREMMY,
                BleachMod.id("textures/entity/gremmy.png"), SternritterRenderer.NO_WINGS));
        event.registerEntityRenderer(ModEntities.LILLE_BARRO.get(), LilleBarroRenderer::new);
        event.registerEntityRenderer(ModEntities.PERNIDA.get(), PernidaRenderer::new);
        event.registerEntityRenderer(ModEntities.GERARD.get(), context -> new SternritterRenderer<>(context, BleachModelLayers.GERARD,
                BleachMod.id("textures/entity/gerard.png"), 0xFF8C5A));
        event.registerEntityRenderer(ModEntities.HASCHWALTH.get(), context -> new SternritterRenderer<>(context, BleachModelLayers.HASCHWALTH,
                BleachMod.id("textures/entity/haschwalth.png"), SternritterRenderer.NO_WINGS));
        event.registerEntityRenderer(ModEntities.YHWACH.get(), YhwachRenderer::new);
        event.registerEntityRenderer(ModEntities.PERNIDA_FINGER.get(), PernidaThrallRenderer::new);
        event.registerEntityRenderer(ModEntities.NERVE_KNOT.get(), PernidaThrallRenderer::new);
        event.registerEntityRenderer(ModEntities.STONE_HAND.get(), PernidaThrallRenderer::new);
        event.registerEntityRenderer(ModEntities.GREMMY_DOUBLE.get(), GremmyDoubleRenderer::new);
        event.registerEntityRenderer(ModEntities.BLUE_PILLAR.get(), BluePillarRenderer::new);
        event.registerEntityRenderer(ModEntities.SPHERE.get(), SphereRenderer::new);
        event.registerEntityRenderer(ModEntities.SHADOW_POOL.get(), ShadowPoolRenderer::new);
        event.registerEntityRenderer(ModEntities.TENCHUREN.get(), TenchurenRenderer::new);
        event.registerEntityRenderer(ModEntities.SOUL_KING.get(), SoulKingRenderer::new);
        event.registerEntityRenderer(ModEntities.ARRANCAR.get(), ArrancarNpcRenderer::new);
        // Grimmjow in his own look: an NPC's in a skin with his blue hair, his class's hole, 6 and uniform, his jaw of bone.
        event.registerEntityRenderer(ModEntities.GRIMMJOW.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.GRIMMJOW.get(), new GrimmjowModel(context.bakeLayer(BleachModelLayers.GRIMMJOW))));
        event.registerEntityRenderer(ModEntities.AARONIERO.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.AARONIERO.get(), new AaronieroModel(context.bakeLayer(BleachModelLayers.AARONIERO))));
        event.registerEntityRenderer(ModEntities.SZAYELAPORRO.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.SZAYELAPORRO.get(),
                new SzayelaporroModel(context.bakeLayer(BleachModelLayers.SZAYELAPORRO))));
        event.registerEntityRenderer(ModEntities.SEAL_ENGINE.get(), SealEngineRenderer::new);
        event.registerEntityRenderer(ModEntities.ESPADA_SERVANT.get(), EspadaServantRenderer::new);
        event.registerEntityRenderer(ModEntities.SOUL_COPY.get(), SoulCopyRenderer::new);
        event.registerEntityRenderer(ModEntities.TITERE_DOLL.get(), TitereDollRenderer::new);
        event.registerEntityRenderer(ModEntities.ZOMMARI.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.ZOMMARI.get(), new ZommariModel(context.bakeLayer(BleachModelLayers.ZOMMARI))));
        event.registerEntityRenderer(ModEntities.NNOITRA.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.NNOITRA.get(), new NnoitraModel(context.bakeLayer(BleachModelLayers.NNOITRA))));
        event.registerEntityRenderer(ModEntities.TESLA.get(), TeslaRenderer::new);
        event.registerEntityRenderer(ModEntities.ULQUIORRA.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.ULQUIORRA.get(), new UlquiorraModel(context.bakeLayer(BleachModelLayers.ULQUIORRA))));
        event.registerEntityRenderer(ModEntities.YAMMY.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.YAMMY.get(), new YammyModel(context.bakeLayer(BleachModelLayers.YAMMY))));
        event.registerEntityRenderer(ModEntities.HARRIBEL.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.HARRIBEL.get(), new HarribelModel(context.bakeLayer(BleachModelLayers.HARRIBEL))));
        fraccion(event, ModEntities.APACCI.get(), BleachModelLayers.APACCI, ApacciModel::new);
        fraccion(event, ModEntities.AYON.get(), BleachModelLayers.AYON, AyonModel::new);
        fraccion(event, ModEntities.MILA_ROSE.get(), BleachModelLayers.MILA_ROSE, MilaRoseModel::new);
        fraccion(event, ModEntities.SUNG_SUN.get(), BleachModelLayers.SUNG_SUN, SungSunModel::new);
        fraccion(event, ModEntities.CHARLOTTE.get(), BleachModelLayers.CHARLOTTE, CharlotteModel::new);
        fraccion(event, ModEntities.ABIRAMA.get(), BleachModelLayers.ABIRAMA, AbiramaModel::new);
        fraccion(event, ModEntities.FINDORR.get(), BleachModelLayers.FINDORR, FindorrModel::new);
        fraccion(event, ModEntities.POWW.get(), BleachModelLayers.POWW, PowwModel::new);
        fraccion(event, ModEntities.GGIO.get(), BleachModelLayers.GGIO, GgioModel::new);
        fraccion(event, ModEntities.NIRGGE.get(), BleachModelLayers.NIRGGE, NirggeModel::new);
        fraccion(event, ModEntities.DI_ROY.get(), BleachModelLayers.DI_ROY, DiRoyModel::new);
        fraccion(event, ModEntities.NAKEEM.get(), BleachModelLayers.NAKEEM, NakeemModel::new);
        fraccion(event, ModEntities.EDRAD.get(), BleachModelLayers.EDRAD, EdradModel::new);
        fraccion(event, ModEntities.YYLFORDT.get(), BleachModelLayers.YYLFORDT, YylfordtModel::new);
        fraccion(event, ModEntities.SHAWLONG.get(), BleachModelLayers.SHAWLONG, ShawlongModel::new);
        fraccion(event, ModEntities.LOLY.get(), BleachModelLayers.LOLY, LolyModel::new);
        fraccion(event, ModEntities.MENOLY.get(), BleachModelLayers.MENOLY, MenolyModel::new);
        fraccion(event, ModEntities.WONDERWEISS.get(), BleachModelLayers.WONDERWEISS, WonderweissModel::new);
        fraccion(event, ModEntities.RUDBORNN.get(), BleachModelLayers.RUDBORNN, RudbornnModel::new);
        event.registerEntityRenderer(ModEntities.BARAGGAN.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.BARAGGAN.get(), new BaragganModel(context.bakeLayer(BleachModelLayers.BARAGGAN))));
        event.registerEntityRenderer(ModEntities.STARRK.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.STARRK.get(), new StarrkModel(context.bakeLayer(BleachModelLayers.STARRK))));
        event.registerEntityRenderer(ModEntities.DORDONI.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.DORDONI.get(), new DordoniModel(context.bakeLayer(BleachModelLayers.DORDONI))));
        event.registerEntityRenderer(ModEntities.CIRUCCI.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.CIRUCCI.get(), new CirucciModel(context.bakeLayer(BleachModelLayers.CIRUCCI))));
        event.registerEntityRenderer(ModEntities.GANTENBAINNE.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.GANTENBAINNE.get(), new GantenbainneModel(context.bakeLayer(BleachModelLayers.GANTENBAINNE))));
        event.registerEntityRenderer(ModEntities.LUPPI.get(), context -> new NamedEspadaRenderer(context,
                ModEntities.LUPPI.get(), new LuppiModel(context.bakeLayer(BleachModelLayers.LUPPI))));
        event.registerEntityRenderer(ModEntities.NELLIEL.get(), NellielRenderer::new);
        event.registerEntityRenderer(ModEntities.BAWABAWA.get(), BawabawaRenderer::new);
        event.registerEntityRenderer(Rides.type(RideKind.BOAR), context -> new RideRenderer(context, RideKind.BOAR, new BoarModel(context.bakeLayer(BleachModelLayers.BOAR)), 0.9F));
        event.registerEntityRenderer(Rides.type(RideKind.EEL), EelRenderer::new);
        event.registerEntityRenderer(Rides.type(RideKind.RAY), context -> new RideRenderer(context, RideKind.RAY, new RayModel(context.bakeLayer(BleachModelLayers.RAY)), 1.0F));
        event.registerEntityRenderer(ModEntities.ORIHIME.get(), OrihimeRenderer::new);
        event.registerEntityRenderer(ModEntities.ROKA.get(), RokaRenderer::new);
        event.registerEntityRenderer(ModEntities.TESSAI.get(), TessaiRenderer::new);
        event.registerEntityRenderer(ModEntities.KARAKURA_FOLK.get(), TownRenderer::new);
        event.registerEntityRenderer(ModEntities.KARAKURA_SPIRIT.get(), TownRenderer::new);
        event.registerEntityRenderer(ModEntities.KARAKURA_CITIZEN.get(), TownRenderer::new);
        event.registerEntityRenderer(ModEntities.STALL_KEEPER.get(), TownRenderer::new);
        event.registerEntityRenderer(ModEntities.CUP_FIGHTER.get(), CupFighterRenderer::new);
        event.registerEntityRenderer(ModEntities.HIDE_PAL.get(), HidePalRenderer::new);
        event.registerEntityRenderer(ModEntities.FESTIVAL_PROP.get(), FestivalPropRenderer::new);
        event.registerEntityRenderer(ModEntities.SNOWMAN.get(), SnowmanRenderer::new);
        event.registerEntityRenderer(ModEntities.SNOW_HILL.get(), SnowHillRenderer::new);
        event.registerEntityRenderer(ModEntities.SLED.get(), SledRenderer::new);
        event.registerEntityRenderer(ModEntities.SNOW_FORT.get(), SnowFortRenderer::new);
        event.registerEntityRenderer(ModEntities.SNOW_KID.get(), SnowKidRenderer::new);
        event.registerEntityRenderer(ModEntities.HUNT_MARK.get(), HuntMarkRenderer::new);
        event.registerEntityRenderer(ModEntities.STORY_FOLK.get(), TownRenderer::new);
        event.registerEntityRenderer(ModEntities.MUGI.get(), MugiRenderer::new);
        event.registerEntityRenderer(ModEntities.STORY_THING.get(), StoryThingRenderer::new);
        event.registerEntityRenderer(ModEntities.BAD_DREAM.get(), BadDreamRenderer::new);
        event.registerEntityRenderer(ModEntities.NEMURAZU.get(), NemurazuRenderer::new);
        event.registerEntityRenderer(ModEntities.WALL_PICTURE.get(), WallPictureRenderer::new);
        event.registerEntityRenderer(ModEntities.CALAVERA.get(), CalaveraRenderer::new);
        event.registerEntityRenderer(ModEntities.NEL.get(), context ->
                new NelFriendRenderer(context, NelFriend.Who.NEL, BleachModelLayers.NEL, 0.25F));
        event.registerEntityRenderer(ModEntities.PESCHE.get(), context ->
                new NelFriendRenderer(context, NelFriend.Who.PESCHE, BleachModelLayers.PESCHE, 0.35F));
        event.registerEntityRenderer(ModEntities.DONDOCHAKKA.get(), context ->
                new NelFriendRenderer(context, NelFriend.Who.DONDOCHAKKA, BleachModelLayers.DONDOCHAKKA, 0.6F));
        event.registerEntityRenderer(ModEntities.LILYNETTE.get(), LilynetteRenderer::new);
        event.registerEntityRenderer(ModEntities.PACK_WOLF.get(), PackWolfRenderer::new);
        event.registerEntityRenderer(ModEntities.SONIDO_IMAGE.get(), SonidoImageRenderer::new);
        event.registerEntityRenderer(ModEntities.SANTA_TERESA_CRESCENT.get(), ThrownCrescentRenderer::new);
        event.registerEntityRenderer(ModEntities.TIBURON_WATER.get(), TiburonWaterRenderer::new);
        event.registerEntityRenderer(ModEntities.GATE_KEEPER.get(), GateKeeperRenderer::new);
        event.registerEntityRenderer(ModEntities.INNER_HOLLOW.get(),
                context -> new HumanoidMobRenderer<InnerHollow, PlayerModel<InnerHollow>>(context,
                        new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F) {
                    {
                        addLayer(new FullHollowLayer<>(this, context.getModelSet(), false, FullHollowLayer.Look::of));
                    }

                    // A mob's model is never told how its arms are posed: the blade is held out in the main hand.
                    @Override
                    public void render(InnerHollow entity, float entityYaw, float partialTick, PoseStack poseStack,
                                       MultiBufferSource buffer, int packedLight) {
                        HumanoidModel.ArmPose main = entity.getMainHandItem().isEmpty()
                                ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
                        boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
                        getModel().rightArmPose = right ? main : HumanoidModel.ArmPose.EMPTY;
                        getModel().leftArmPose = right ? HumanoidModel.ArmPose.EMPTY : main;
                        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
                    }

                    @Override
                    public ResourceLocation getTextureLocation(InnerHollow entity) {
                        return INNER_HOLLOW_TEXTURE;
                    }
                });
        event.registerEntityRenderer(ModEntities.ZANGETSU_SPIRIT.get(), ZangetsuSpiritRenderer::new);
        event.registerEntityRenderer(ModEntities.ZABIMARU_SPIRIT.get(), ZabimaruSpiritRenderer::new);
        event.registerEntityRenderer(ModEntities.HYORINMARU_SPIRIT.get(), DragonSpiritRenderer::new);
        event.registerEntityRenderer(ModEntities.PERSON_SPIRIT.get(), PersonSpiritRenderer::new);
        event.registerEntityRenderer(ModEntities.TRIAL_BLADE.get(), TrialBladeRenderer::new);
        event.registerEntityRenderer(ModEntities.TENSHINTAI.get(), TenshintaiRenderer::new);
        event.registerEntityRenderer(ModEntities.LEFT_BODY.get(), LeftBodyRenderer::new);
        event.registerEntityRenderer(ModEntities.UTSUSEMI.get(), UtsusemiImageRenderer::new);
        // Spiders end on their backs when they die; the rest fall on their sides, all but the Gillian.
        event.registerEntityRenderer(ModEntities.SPIDER_HOLLOW.get(),
                context -> new HollowRenderer<SpiderHollow, SpiderModel<SpiderHollow>>(context,
                        new SpiderModel<>(context.bakeLayer(ModelLayers.SPIDER)),
                        HollowKind.SPIDER, 180.0F));
        event.registerEntityRenderer(ModEntities.HEXAPODUS.get(),
                context -> new HollowRenderer<Hexapodus, HexapodusModel>(context,
                        new HexapodusModel(context.bakeLayer(ModelLayers.SPIDER)),
                        HollowKind.HEXAPODUS, 180.0F));
        event.registerEntityRenderer(ModEntities.HOUND_HOLLOW.get(),
                context -> new HollowRenderer<HoundHollow, HoundHollowModel>(context,
                        new HoundHollowModel(context.bakeLayer(BleachModelLayers.HOUND_HOLLOW)),
                        HollowKind.HOUND, 90.0F));
        event.registerEntityRenderer(ModEntities.SERPENT_HOLLOW.get(),
                context -> new HollowRenderer<SerpentHollow, SerpentHollowModel>(context,
                        new SerpentHollowModel(context.bakeLayer(BleachModelLayers.SERPENT_HOLLOW)),
                        HollowKind.SERPENT, 90.0F));
        event.registerEntityRenderer(ModEntities.BAT_HOLLOW.get(),
                context -> new HollowRenderer<BatHollow, BatHollowModel>(context,
                        new BatHollowModel(context.bakeLayer(BleachModelLayers.BAT_HOLLOW)),
                        HollowKind.BAT, 90.0F));
        event.registerEntityRenderer(ModEntities.BRUTE_HOLLOW.get(),
                context -> new HollowRenderer<BruteHollow, BruteHollowModel>(context,
                        new BruteHollowModel(context.bakeLayer(BleachModelLayers.BRUTE_HOLLOW)),
                        HollowKind.BRUTE, 90.0F));
        event.registerEntityRenderer(ModEntities.SCORPION_HOLLOW.get(),
                context -> new HollowRenderer<ScorpionHollow, ScorpionHollowModel>(context,
                        new ScorpionHollowModel(context.bakeLayer(BleachModelLayers.SCORPION_HOLLOW)),
                        HollowKind.SCORPION, 180.0F));
        event.registerEntityRenderer(ModEntities.SAND_LIZARD.get(),
                context -> new HollowRenderer<SandLizard, SandLizardModel>(context,
                        new SandLizardModel(context.bakeLayer(BleachModelLayers.SAND_LIZARD)),
                        HollowKind.LIZARD, 180.0F));
        event.registerEntityRenderer(ModEntities.FISHBONE_D.get(),
                context -> new HollowRenderer<FishboneD, FishboneDModel>(context,
                        new FishboneDModel(context.bakeLayer(BleachModelLayers.FISHBONE_D)),
                        HollowKind.FISHBONE_D, 90.0F));
        // A dying Gillian does not fall over: a body fifteen blocks tall swinging flat would sweep through the camera.
        event.registerEntityRenderer(ModEntities.GILLIAN.get(),
                context -> new HollowRenderer<Gillian, GillianModel<Gillian>>(context,
                        new GillianModel<>(context.bakeLayer(BleachModelLayers.GILLIAN)),
                        HollowKind.GILLIAN, 0.0F));
        event.registerEntityRenderer(ModEntities.ADJUCHAS.get(),
                context -> new HollowRenderer<Adjuchas, AdjuchasModel<Adjuchas>>(context,
                        new AdjuchasModel<>(context.bakeLayer(BleachModelLayers.ADJUCHAS)),
                        HollowKind.ADJUCHAS, 90.0F));
        event.registerEntityRenderer(ModEntities.SHRIEKER.get(),
                context -> new HollowRenderer<Shrieker, ShriekerModel>(context,
                        new ShriekerModel(context.bakeLayer(BleachModelLayers.SHRIEKER)),
                        HollowKind.SHRIEKER, 90.0F));
        event.registerEntityRenderer(ModEntities.SHRIEKER_LEECH.get(), ShriekerLeechRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAND_FISHER.get(),
                context -> new HollowRenderer<GrandFisher, GrandFisherModel>(context,
                        new GrandFisherModel(context.bakeLayer(BleachModelLayers.GRAND_FISHER)),
                        HollowKind.GRAND_FISHER, 90.0F));
        event.registerEntityRenderer(ModEntities.GRAND_FISHER_LURE.get(), GrandFisherLureRenderer::new);
        event.registerEntityRenderer(ModEntities.VASTO_LORDE.get(),
                context -> new HollowRenderer<VastoLorde, VastoLordeModel>(context,
                        new VastoLordeModel(context.bakeLayer(BleachModelLayers.VASTO_LORDE)),
                        HollowKind.VASTO_LORDE, 90.0F));
        // A dying giant of sand does not fall over, as a Gillian does not.
        event.registerEntityRenderer(ModEntities.RUNUGANGA.get(),
                context -> new HollowRenderer<Runuganga, RunugangaModel>(context,
                        new RunugangaModel(context.bakeLayer(BleachModelLayers.RUNUGANGA)),
                        HollowKind.RUNUGANGA, 0.0F));
        event.registerEntityRenderer(ModEntities.HELL_GATE.get(), HellGateRenderer::new);
        event.registerEntityRenderer(ModEntities.CERO_BEAM.get(), CeroBeamRenderer::new);
        event.registerEntityRenderer(ModEntities.NEGACION.get(), NegacionLightRenderer::new);
        event.registerEntityRenderer(ModEntities.CAJA_NEGACION.get(), CajaNegacionRenderer::new);
        event.registerEntityRenderer(ModEntities.DANKU_WALL.get(), DankuWallRenderer::new);
        event.registerEntityRenderer(ModEntities.GREAT_KIDO.get(), GreatKidoRenderer::new);
        event.registerEntityRenderer(ModEntities.TOGABITO.get(), TogabitoRenderer::new);
        event.registerEntityRenderer(ModEntities.KUSHANADA.get(), KushanadaRenderer::new);
        event.registerEntityRenderer(ModEntities.HELL_HOOK.get(), HellHookRenderer::new);
        event.registerEntityRenderer(ModEntities.HELL_BUTTERFLY.get(), HellButterflyRenderer::new);
        event.registerEntityRenderer(ModEntities.SPIRIT_PET.get(), SpiritPetRenderer::new);
        event.registerEntityRenderer(ModEntities.KOI.get(), KoiRenderer::new);
        event.registerEntityRenderer(ModEntities.SENKAIMON.get(), SenkaimonRenderer::new);
        event.registerEntityRenderer(ModEntities.KOTOTSU.get(), KototsuRenderer::new);
        event.registerEntityRenderer(ModEntities.PLUS.get(), PlusRenderer::new);
        event.registerEntityRenderer(ModEntities.GARGANTA.get(), GargantaRenderer::new);
        event.registerEntityRenderer(ModEntities.GETSUGA_TENSHO.get(), GetsugaTenshoRenderer::new);
        event.registerEntityRenderer(ModEntities.DART.get(), DartRenderer::new);
        event.registerEntityRenderer(ModEntities.ZABIMARU_LASH.get(), ZabimaruLashRenderer::new);
        event.registerEntityRenderer(ModEntities.LONG_BLADE.get(), LongBladeRenderer::new);
        event.registerEntityRenderer(ModEntities.CHAINED_SICKLE.get(), ChainedSickleRenderer::new);
        event.registerEntityRenderer(ModEntities.BOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(ModEntities.MAW.get(), MawRenderer::new);
        event.registerEntityRenderer(ModEntities.RISEN_DEAD.get(), RisenDeadRenderer::new);
        event.registerEntityRenderer(ModEntities.SPLIT_STAFF.get(), SplitStaffRenderer::new);
        event.registerEntityRenderer(ModEntities.RYUMON_AXE.get(), RyumonAxeRenderer::new);
        event.registerEntityRenderer(ModEntities.MYOO.get(), MyooRenderer::new);
        event.registerEntityRenderer(ModEntities.BENIHIKO.get(), BenihikoRenderer::new);
        event.registerEntityRenderer(ModEntities.KOROGI_DOME.get(), KorogiDomeRenderer::new);
        event.registerEntityRenderer(ModEntities.SPUN_BLADE.get(), SpunBladeRenderer::new);
        event.registerEntityRenderer(ModEntities.TREASURE_FLOWER.get(), TreasureFlowerRenderer::new);
        event.registerEntityRenderer(ModEntities.SPIRIT_FLOAT.get(), SpiritFloatRenderer::new);
        event.registerEntityRenderer(ModEntities.GOLDEN_WHIP.get(), GoldenWhipRenderer::new);
        event.registerEntityRenderer(ModEntities.DEATH_TROUPE.get(), DeathTroupeRenderer::new);
        event.registerEntityRenderer(ModEntities.KONJIKI.get(), KonjikiRenderer::new);
        event.registerEntityRenderer(ModEntities.BURNT_DEAD.get(), BurntDeadRenderer::new);
        event.registerEntityRenderer(ModEntities.BLACK_SUN.get(), BlackSunRenderer::new);
        event.registerEntityRenderer(ModEntities.HEILIG_PFEIL.get(), HeiligPfeilRenderer::new);
        // A Seele Schneider is the same size however it was drawn; a Letzt Pfeil is always huge.
        event.registerEntityRenderer(ModEntities.SEELE_SCHNEIDER.get(),
                context -> new HeiligPfeilRenderer<SeeleSchneiderPfeil>(context, HeiligPfeilRenderer.SEELE_TEXTURE,
                        1.0F, 0.0F));
        event.registerEntityRenderer(ModEntities.LETZT_PFEIL.get(),
                context -> new HeiligPfeilRenderer<LetztPfeil>(context, HeiligPfeilRenderer.LETZT_TEXTURE,
                        2.5F, 0.0F));
        event.registerEntityRenderer(ModEntities.GINTO_CAST.get(), GintoCastRenderer::new);
    }

    /** Draws one of an Espada's own Fracción in this look. */
    private static <T extends Fraccion> void fraccion(EntityRenderersEvent.RegisterRenderers event, EntityType<T> type,
                                                      ModelLayerLocation layer, Function<ModelPart, NamedEspadaRenderer.LookModel> look) {
        event.registerEntityRenderer(type, context -> new NamedEspadaRenderer(context, type, look.apply(context.bakeLayer(layer))));
    }

    /**
     * Adds a Hollow's body (the hole, dark forearms and claws, and a Vasto Lorde's bone), the chain and mask layer, an
     * Arrancar's number tattoo, a Substitute's Shihakushō out of its body, the sheathed blade, a Bankai's coat, a Gotei
     * post's token, Blut Vene's veins and the Quincy arts (the Sanrei Glove, Letzt Stil's burning lines, and
     * Vollständig's wings and halo) to both player models (wide and slim arms). The body goes under the mask, and the
     * tattoo over a released Arrancar's body. The sheath takes the look of the blade the player carries, the coat the
     * look of the blade in its hand, and the arts the look of the Quincy, as their appearance tells. The bodies a Gillian
     * or Adjuchas player is drawn in instead are built afresh here too, since this comes again with every resource
     * reload.
     */
    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        MenosPlayerRenderer.build(event.getContext());
        OwnHollowArt.bake(event.getEntityModels());
        for (PlayerSkin.Model skin : event.getSkins()) {
            EntityRenderer<? extends Player> renderer = event.getSkin(skin);
            if (renderer instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new ShihakushoLayer(playerRenderer, event.getEntityModels(),
                        skin == PlayerSkin.Model.SLIM));
                playerRenderer.addLayer(new HollowBodyLayer(playerRenderer));
                playerRenderer.addLayer(new HollowPartsLayer<>(playerRenderer, event.getEntityModels(),
                        HollowPartsLayer.Frame::of));
                playerRenderer.addLayer(new OwnHollowLayer<>(playerRenderer, HollowPartsLayer.Frame::of));
                playerRenderer.addLayer(new CrownLayer(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new SoulLayer(playerRenderer, event.getEntityModels()));
                // The model cannot say whether its arms are slim, so the layer is told which renderer it is on.
                playerRenderer.addLayer(new TattooLayer(playerRenderer, skin == PlayerSkin.Model.SLIM));
                playerRenderer.addLayer(new SayaLayer<>(playerRenderer,
                        player -> SheathLook.forModel(ClientSouls.appearance(player).sheathModel())));
                playerRenderer.addLayer(new CompleteFullbringLayer(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new OwnBootsLayer(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new BankaiCoatLayer(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new IceWingsLayer(playerRenderer));
                playerRenderer.addLayer(new OwnBankaiLayer(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new GoteiLayer<>(playerRenderer, event.getEntityModels(),
                        player -> ClientSouls.appearance(player).goteiLook()));
                playerRenderer.addLayer(new ExtrasLayer<>(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new BadgeLayer(playerRenderer, skin == PlayerSkin.Model.SLIM));
                playerRenderer.addLayer(new SnowScarfLayer<>(playerRenderer, SnowSides::of));
                playerRenderer.addLayer(new BlutLayer(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new ShunkoLayer(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new SanreiGloveLayer(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new LetztStilLayer(playerRenderer));
                playerRenderer.addLayer(new VollstandigLayer(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new SegundaLayer(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new FullHollowLayer<>(playerRenderer, event.getEntityModels(),
                        skin == PlayerSkin.Model.SLIM, FullHollowLayer.Look::of));
            }
        }
        // Clothes on show are shown with all that goes with them.
        if (event.getRenderer(EntityType.ARMOR_STAND) instanceof ArmorStandRenderer stand) {
            stand.addLayer(new ExtrasLayer<>(stand, event.getEntityModels()));
        }
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (SOUL_SCREEN_KEY.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                minecraft.setScreen(new SoulStatsScreen());
            }
        }
        boolean pressed = false;
        while (REIATSU_RELEASE_KEY.consumeClick()) {
            pressed = true;
        }
        if (pressed && !releaseKeyWasDown && minecraft.player != null && minecraft.getConnection() != null) {
            BleachNetwork.requestReiatsuToggle();
        }
        releaseKeyWasDown = REIATSU_RELEASE_KEY.isDown();

        // One flash step per press: the server keeps the cooldown, so extra presses just do nothing.
        boolean flashStep = false;
        while (FLASH_STEP_KEY.consumeClick()) {
            flashStep = true;
        }
        if (flashStep && minecraft.player != null && minecraft.screen == null && minecraft.getConnection() != null) {
            BleachNetwork.requestFlashStep(minecraft.player.input.forwardImpulse, minecraft.player.input.leftImpulse);
        }

        boolean advancedArt = false;
        while (ADVANCED_ART_KEY.consumeClick()) {
            advancedArt = true;
        }
        if (advancedArt && !advancedArtKeyWasDown && minecraft.player != null && minecraft.screen == null
                && minecraft.getConnection() != null) {
            BleachNetwork.requestAdvancedArt();
        }
        advancedArtKeyWasDown = ADVANCED_ART_KEY.isDown();

        EmoteScreen.tick(minecraft);
        CameraView.tick(minecraft);
        PictureBook.tick(minecraft);
        SquadBook.tick(minecraft);
        RaceHud.tick(minecraft);

        ZanpakutoKeys.tick(minecraft);
        QuincyClient.tick(minecraft);
        HollowKeys.tick(minecraft);
        KidoKeys.tick(minecraft);
        GateKeys.tick(minecraft);
        SenseKeys.tick(minecraft);
        RideKeys.tick(minecraft);

        if (minecraft.level != null) {
            SpiritShimmer.tick(minecraft);
        }
    }

    /** Seen from behind, Bawabawa's rider is seen past those who sit behind it. */
    private static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        if (event.getCamera().getEntity().getVehicle() instanceof Bawabawa) {
            event.setDistance(event.getDistance() + 7.0F);
        } else if (event.getCamera().getEntity().getVehicle() instanceof RideBeast beast) {
            event.setDistance(event.getDistance() + (beast.kind() == RideKind.BOAR ? 1.5F : 3.0F));
        }
    }

    /**
     * The spiritually unaware cannot see spirits. The mixins under {@code mixin.client} skip hidden
     * spirits entirely (body, name tag, shadow, fire, hitbox) and let the crosshair pass through
     * them; this is a fallback for renderers that draw entities without asking first.
     */
    private static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (ClientSouls.isHiddenFromViewer(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /**
     * Arms a Bakudō binds swing at nothing: a bound player's attack click is dropped before it strikes, digs or swings
     * the arm, as the server refuses the blow and the break anyway. Only the attack: a use click is left to the bind's
     * own refusals, which let a bound player step into a Negación light offered to it, and pick-block is no act of the
     * hands. A blade hand that an eye of Zommari's has taken strikes at nothing either, and is told so here, as the
     * server never hears of the click. The client knows its own player's effects. And a click of somebody who plays at the
     * festival goes past those who stand before the stall.
     */
    private static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        Player player = Minecraft.getInstance().player;
        if (event.isAttack() && player != null
                && (BakudoEffect.bound(player) || AmorEffect.refused(player, event.getHand()))) {
            event.setSwingHand(false);
            event.setCanceled(true);
        } else if (player != null && (event.isAttack() || event.isUseItem()) && Minecraft.getInstance().hitResult instanceof EntityHitResult met
                && !(met.getEntity() instanceof Enemy) && !(met.getEntity() instanceof FestivalProp)) {
            playThrough(event, player);
        }
    }

    /**
     * Who plays at a stall of the festival's plays on, whoever steps in between: the click goes to the game, and hurts no friend.
     */
    private static void playThrough(InputEvent.InteractionKeyMappingTriggered event, Player player) {
        FestivalProp stall = FestivalProp.behindOthers(player, true);
        MultiPlayerGameMode hands = Minecraft.getInstance().gameMode;
        if (stall == null || hands == null) {
            return;
        }
        if (event.isAttack()) {
            hands.attack(player, stall);
        } else {
            hands.interact(player, stall, InteractionHand.MAIN_HAND);
        }
        event.setCanceled(true);
    }
}
