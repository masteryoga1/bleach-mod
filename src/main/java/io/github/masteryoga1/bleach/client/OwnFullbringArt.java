package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Contender;
import io.github.masteryoga1.bleach.entity.CupFighter;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.OwnFullbrings;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * What the objects that Fullbringers cherish turn into when those made up a Fullbring of their own: each laid together out of the
 * three little models that {@code tools/art/own_fullbring.py} writes of it, in its own colours ({@link PartsModel}). Any item may be
 * cherished, so none has a model for this: the game is given another as it looks for the one of a stack that is drawn out. Everybody
 * sees it, as a Fullbring is drawn out of matter.
 */
public final class OwnFullbringArt {
    private static final String FOLDER = "item/own_fullbring/";
    /** As many are kept ready as this, out of all that were seen. */
    private static final int KEPT = 64;

    private static final Map<FullbringDesign.Look, BakedModel> READY = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<FullbringDesign.Look, BakedModel> eldest) {
            return size() > KEPT;
        }
    });
    /** The one last drawn for somebody that holds it, for the smoke test. */
    private static FullbringDesign.Look drawn;

    private OwnFullbringArt() {
    }

    static void register(IEventBus bus) {
        bus.addListener((ModelEvent.RegisterAdditional event) -> Stream.of(FullbringDesign.Form.values())
                .flatMap(form -> Stream.of("main", "trim", "light").map(part -> at(form, part))).forEach(event::register));
        bus.addListener((ModelEvent.BakingCompleted event) -> READY.clear());
        NeoForge.EVENT_BUS.addListener(OwnFullbringArt::onTooltip);
    }

    /** What somebody cherishes tells it what it turns into: the item itself does not know. */
    private static void onTooltip(ItemTooltipEvent event) {
        if (event.getEntity() instanceof LocalPlayer self) {
            SoulData soul = self.getData(SoulAttachments.SOUL);
            FullbringLogic.bond(event.getItemStack()).filter(bond -> bond.ownedBy(self.getUUID()) && FullbringLogic.isCherished(soul, bond)).flatMap(bond -> soul.fullbring().design())
                    .ifPresent(own -> event.getToolTip().add(1, Component.translatable("tooltip.bleach.fullbring.own", Component.literal(own.name()).withColor(own.look().light()))
                            .withStyle(ChatFormatting.GRAY)));
        }
    }

    private static ModelResourceLocation at(FullbringDesign.Form form, String part) {
        return ModelResourceLocation.standalone(BleachMod.id(FOLDER + form.getSerializedName() + "_" + part));
    }

    private static BakedModel baked(FullbringDesign.Form form, String part) {
        return Minecraft.getInstance().getModelManager().getModel(at(form, part));
    }

    private static BakedModel model(FullbringDesign.Look look) {
        return READY.computeIfAbsent(look, own -> new PartsModel(baked(own.form(), "main"), List.of(new PartsModel.Part(baked(own.form(), "main"), own.main(), false),
                new PartsModel.Part(baked(own.form(), "trim"), own.trim(), false), new PartsModel.Part(baked(own.form(), "light"), own.light(), true)), 1.0F));
    }

    /** How the Fullbring of its own making looks that a player has, if it made one. */
    static Optional<FullbringDesign.Look> look(Player player) {
        return player instanceof LocalPlayer self ? OwnFullbrings.look(self.getData(SoulAttachments.SOUL)) : ClientSouls.appearance(player).ownFullbring();
    }

    /** What this stack is drawn as instead, for the one that holds it: null for all but a cherished object whose soul is out. */
    @Nullable
    public static BakedModel of(ItemStack stack, @Nullable LivingEntity bearer) {
        if (bearer instanceof CupFighter fighter) {
            return fighter.contender().gear() instanceof Contender.Gear.Thing thing && stack == fighter.getMainHandItem() ? model(thing.look()) : null;
        }
        if (!(bearer instanceof Player player) || !OwnFullbrings.isOut(player, stack) || FullbringKind.of(stack).filter(kind -> kind != FullbringKind.FOOTWEAR).isEmpty()) {
            return null;
        }
        FullbringDesign.Look look = look(player).orElse(null);
        if (look == null) {
            return null;
        }
        drawn = look;
        return model(look);
    }

    /** What to draw with such a model in place of the stack itself, as the game draws a trident and a compass in ways of their own. */
    public static ItemStack plain(ItemStack stack, BakedModel model) {
        return model instanceof PartsModel && !stack.isEmpty() && stack.getItem() != STAND_IN.getItem() && FullbringKind.of(stack).isPresent() ? STAND_IN : stack;
    }

    private static final ItemStack STAND_IN = new ItemStack(Items.STICK);

    /** Whether this one was drawn for its bearer since this was last asked (the smoke test does). */
    static boolean drew(FullbringDesign.Look look) {
        boolean did = look.equals(drawn);
        drawn = null;
        return did;
    }

    /** Draws it with its middle here, turned this far about itself. */
    static void show(GuiGraphics graphics, FullbringDesign.Look look, float x, float y, float size, float turned) {
        graphics.flush();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 150.0F);
        pose.scale(size, -size, size);
        pose.mulPose(Axis.YP.rotationDegrees(turned));
        Lighting.setupForFlatItems();
        Minecraft.getInstance().getItemRenderer().render(STAND_IN, ItemDisplayContext.NONE, false, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, model(look));
        graphics.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
    }
}
