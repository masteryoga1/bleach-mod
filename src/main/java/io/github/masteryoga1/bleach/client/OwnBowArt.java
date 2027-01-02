package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CupFighter;
import io.github.masteryoga1.bleach.item.QuincyCrossItem;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.QuincyArtsLogic;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

/**
 * The spirit bows of players' own making, as they are drawn in a hand and on their page: each laid together out of the little
 * models that {@code tools/art/own_bow.py} writes, in its own colours ({@link PartsModel}). Who holds the Cross says which bow it
 * is ({@link ClientSouls#appearance}), so the item itself knows nothing of it.
 */
final class OwnBowArt {
    private static final String FOLDER = "item/own_bow/";
    /** How far a draw is, from 0 to 1, as the string goes back the second and the third time; the other bows do as much. */
    private static final float HALF = 0.65F, FULL = 0.9F;
    static final int PULLS = 3;
    /** How much bigger the bow of a Quincy's greater forms is. */
    private static final float GREAT = 1.25F;
    /** As many are kept ready as this, out of all that were seen. */
    private static final int KEPT = 64;

    private record Drawn(BowDesign.Look look, int pull, boolean nocked, float size) {
    }

    private static final Map<Drawn, BakedModel> READY = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Drawn, BakedModel> eldest) {
            return size() > KEPT;
        }
    });
    /** Until when whose bow is out for its own move, by its number, in game time. */
    private static final Map<Integer, Long> OUT = new HashMap<>();
    /** The bow last drawn in a hand, for the smoke test. */
    @Nullable
    private static BowDesign.Look drawn;

    private OwnBowArt() {
    }

    static void register(IEventBus bus) {
        bus.addListener((ModelEvent.RegisterAdditional event) -> names().forEach(name -> event.register(at(name))));
        bus.addListener((ModelEvent.ModifyBakingResult event) -> event.getModels()
                .computeIfPresent(ModelResourceLocation.inventory(ModItems.QUINCY_CROSS.getId()), (at, cross) -> new Cross(cross)));
        bus.addListener((ModelEvent.BakingCompleted event) -> READY.clear());
        bus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            @Override
            @Nullable
            public HumanoidModel.ArmPose getArmPose(LivingEntity bearer, InteractionHand hand, ItemStack stack) {
                return !bearer.isUsingItem() && held(stack, bearer).isPresent() ? HumanoidModel.ArmPose.BOW_AND_ARROW : null;
            }
        }, ModItems.QUINCY_CROSS.get()));
    }

    /** Shows the bow of this creature drawn for so many ticks, though it draws none: it does a move with it. */
    static void out(int who, int ticks) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            long now = level.getGameTime();
            OUT.values().removeIf(until -> until <= now || until > now + 200L);
            OUT.put(who, now + ticks);
        }
    }

    private static boolean isOut(LivingEntity who) {
        Long until = OUT.get(who.getId());
        long left = until == null ? 0L : until - who.level().getGameTime();
        return left > 0L && left <= 200L;
    }

    /** Every little model there is. */
    private static List<String> names() {
        List<String> names = new ArrayList<>();
        for (BowDesign.Shape shape : BowDesign.Shape.values()) {
            names.add(shape.getSerializedName());
            for (int pull = 0; pull < PULLS; pull++) {
                names.add(shape.getSerializedName() + "_light_" + pull);
            }
        }
        for (BowDesign.Charm charm : BowDesign.Charm.values()) {
            if (charm != BowDesign.Charm.NONE) {
                names.add("charm_" + charm.getSerializedName());
            }
        }
        for (BowDesign.Arrow arrow : BowDesign.Arrow.values()) {
            for (int pull = 0; pull < PULLS; pull++) {
                names.add("arrow_" + arrow.getSerializedName() + "_" + pull);
            }
        }
        return names;
    }

    private static ModelResourceLocation at(String name) {
        return ModelResourceLocation.standalone(BleachMod.id(FOLDER + name));
    }

    /** What an arrow of this kind looks like in flight. */
    static ResourceLocation flight(BowDesign.Arrow arrow) {
        return BleachMod.id("textures/entity/own_arrow/" + arrow.getSerializedName() + ".png");
    }

    /** The bow, its string drawn back so far (0, 1 or 2), with an arrow on it or none. */
    private static BakedModel model(Drawn bow) {
        return READY.computeIfAbsent(bow, OwnBowArt::laid);
    }

    private static BakedModel laid(Drawn bow) {
        BowDesign.Look look = bow.look;
        List<PartsModel.Part> parts = new ArrayList<>();
        parts.add(part(look.shape().getSerializedName(), look.bow(), false));
        parts.add(part(look.shape().getSerializedName() + "_light_" + bow.pull, look.light(), true));
        if (bow.nocked) {
            parts.add(part("arrow_" + look.arrow().getSerializedName() + "_" + bow.pull, look.light(), true));
        }
        if (look.hangs() != BowDesign.Charm.NONE) {
            parts.add(part("charm_" + look.hangs().getSerializedName(), look.charm(), false));
        }
        return new PartsModel(Minecraft.getInstance().getModelManager().getModel(HELD), parts, bow.size);
    }

    /** A plain bow's own model, which says how a bow is held at each draw. */
    private static final ModelResourceLocation HELD = at("long");

    private static PartsModel.Part part(String name, int colour, boolean shines) {
        return new PartsModel.Part(Minecraft.getInstance().getModelManager().getModel(at(name)), colour, shines);
    }

    /** Whether this bow was drawn in a hand since this was last asked (the smoke test does). */
    static boolean drew(BowDesign.Look look) {
        boolean did = look.equals(drawn);
        drawn = null;
        return did;
    }

    /**
     * Draws a bow with its middle here, turned this far about itself, its string drawn back so far.
     *
     * @param points which way its arrow points, in degrees up from the right
     */
    static void show(GuiGraphics graphics, BowDesign.Look look, int pull, boolean nocked, float x, float y, float size, float turned, float points) {
        graphics.flush();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 150.0F);
        pose.scale(size, -size, size);
        pose.mulPose(Axis.YP.rotationDegrees(turned));
        pose.mulPose(Axis.ZP.rotationDegrees(points - 45.0F)); // It lies slantwise in its picture.
        Lighting.setupForFlatItems();
        Minecraft.getInstance().getItemRenderer().render(new ItemStack(ModItems.QUINCY_CROSS.get()), ItemDisplayContext.NONE, false, pose, graphics.bufferSource(),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, model(new Drawn(look, pull, nocked, 1.0F)));
        graphics.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
    }

    /** The Cross, which in the hand of who drew a bow of its own out of it is that bow, and in any other what it always was. */
    private static final class Cross extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides forms = new ItemOverrides() {
            @Override
            @Nullable
            public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
                Optional<Drawn> own = held(stack, entity);
                own.ifPresent(bow -> drawn = bow.look);
                return own.map(OwnBowArt::model).orElseGet(() -> originalModel.getOverrides().resolve(originalModel, stack, level, entity, seed));
            }
        };

        private Cross(BakedModel plain) {
            super(plain);
        }

        @Override
        public ItemOverrides getOverrides() {
            return forms;
        }
    }

    /** The bow of its own making that this creature draws out of this Cross now, for eyes that see it. */
    private static Optional<Drawn> held(ItemStack stack, @Nullable LivingEntity entity) {
        // All that is of Yukio's game anybody sees.
        if (entity == null || !QuincyCrossItem.is(stack) || !(entity instanceof CupFighter) && !QuincyClient.viewerSeesSpirits()) {
            return Optional.empty();
        }
        boolean draws = entity.isUsingItem();
        if (draws ? entity.getUseItem() != stack : entity.getMainHandItem() != stack && entity.getOffhandItem() != stack || !(entity instanceof CupFighter) && !isOut(entity)) {
            return Optional.empty();
        }
        int form = QuincyClient.look(entity);
        if ((form & QuincyArtsLogic.LOOK_SEALED) != 0) {
            return Optional.empty(); // No bow at all.
        }
        boolean great = (form & (QuincyArtsLogic.LOOK_LETZT | QuincyArtsLogic.LOOK_GINREI)) != 0;
        float pull = !draws ? 1.0F : entity.getTicksUsingItem() / (float) QuincyClient.drawTicksFor(entity);
        return QuincyClient.ownBow(entity).map(look -> new Drawn(look, pull >= FULL ? 2 : pull >= HALF ? 1 : 0, true, great ? GREAT : 1.0F));
    }
}
