package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * A limb one of Zommari's eyes has taken. A leg: half the pace on foot and in water, no sprint ({@code LivingEntityMixin}
 * too), no jump and no mount ({@link BakudoEffect#register}, where a held body is refused them) and no Shunpo, Sonído or
 * Hirenkyaku ({@link FlashStep#perform}). The blade hand, whatever it holds: no blow, no use, no digging ({@link
 * #register}) and no Getsuga Tenshō ({@code ShikaiEvents.gather}). All else stays the soul's own, the other hand and what
 * is in either among it. The eye that holds it gives ten ticks at a time ({@code Zommari.tick}) and nothing else gives
 * any, so whatever ends the hold, this runs out by itself.
 */
public final class AmorEffect extends MobEffect {
    private final boolean arm;

    public AmorEffect(boolean arm) {
        super(MobEffectCategory.HARMFUL, 0xE3B34F);
        this.arm = arm;
        if (arm) {
            return;
        }
        addAttributeModifier(Attributes.MOVEMENT_SPEED, BleachMod.id("amor_leg_speed"), -0.5,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(NeoForgeMod.SWIM_SPEED, BleachMod.id("amor_leg_swim_speed"), -0.5,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, BleachMod.id("amor_leg_jump"), -1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /** No sickness: neither milk nor a totem lifts it. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    /** Both sides, as a player's own client runs; and the server sets it down, but from what Negación holds it in. */
    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (arm) {
            // A bow or a shield it was using, it lets go of; what the other hand is using, that uses on.
            if (entity.isUsingItem() && entity.getUsedItemHand() == InteractionHand.MAIN_HAND) {
                entity.stopUsingItem();
            }
            return true;
        }
        entity.setSprinting(false);
        if (!entity.level().isClientSide() && entity.isPassenger() && !Negacion.held(entity)) {
            entity.stopRiding();
        }
        return true;
    }

    /**
     * What a taken hand would do, refused before any listener at the usual priority acts on it, as a bind's is. A use so
     * cancelled keeps the result it came with, PASS: at a FAIL a client sends no use of the other hand. Both sides, but the
     * break, which only the server hears; and there what a shot of the soul's would break is not its hand's to refuse.
     */
    static void register(IEventBus bus) {
        bus.addListener(EventPriority.HIGH, false, AttackEntityEvent.class,
                event -> event.setCanceled(refused(event.getEntity(), InteractionHand.MAIN_HAND)));
        bus.addListener(EventPriority.HIGH, false, PlayerInteractEvent.RightClickItem.class, AmorEffect::onUse);
        bus.addListener(EventPriority.HIGH, false, PlayerInteractEvent.RightClickBlock.class, AmorEffect::onUse);
        bus.addListener(EventPriority.HIGH, false, PlayerInteractEvent.EntityInteract.class, AmorEffect::onUse);
        bus.addListener(EventPriority.HIGH, false, PlayerInteractEvent.EntityInteractSpecific.class, AmorEffect::onUse);
        bus.addListener(EventPriority.HIGH, false, BlockEvent.BreakEvent.class, event -> event.setCanceled(
                !GetsugaTensho.asking() && refused(event.getPlayer(), InteractionHand.MAIN_HAND)));
    }

    private static void onUse(PlayerInteractEvent event) {
        ((ICancellableEvent) event).setCanceled(refused(event.getEntity(), event.getHand()));
    }

    /** Whether an eye has taken this hand of the player's, which is then told that it will not obey. Both sides. */
    public static boolean refused(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !player.hasEffect(ModEffects.AMOR_ARM)) {
            return false;
        }
        player.displayClientMessage(Component.translatable("message.bleach.amor.arm").withStyle(ChatFormatting.GRAY), true);
        return true;
    }
}
