package io.github.masteryoga1.bleach.festival;

import io.github.masteryoga1.bleach.entity.FestivalCounter;
import io.github.masteryoga1.bleach.entity.FestivalProp;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** What a hand on one of the festival's things does: the drum sounds, a stall sells. Everybody gets one snack for nothing at each festival. */
public final class FestivalStalls {
    private static final double REACH = 8.0;
    /** Who has had the snack there is for nothing at the festival that is on. Not saved. */
    private static final Set<UUID> TREATED = new HashSet<>();

    private FestivalStalls() {
    }

    static void forget() {
        TREATED.clear();
    }

    /** Whether this one is still at this thing of a festival that is on. */
    public static boolean serves(ServerPlayer visitor, FestivalProp prop) {
        return prop.isAlive() && visitor.isAlive() && !visitor.isSpectator() && visitor.level() == prop.level() && Festival.on(visitor.serverLevel())
                && prop.getBoundingBox().distanceToSqr(visitor.position()) <= REACH * REACH;
    }

    /** This one's hand on it. */
    public static void use(ServerPlayer visitor, FestivalProp prop) {
        if (!serves(visitor, prop)) {
            return;
        }
        switch (prop.thing()) {
            case DRUM -> drum(visitor, prop);
            case FOOD -> {
                treat(visitor);
                FestivalCounter.open(visitor, prop);
            }
            case FIREWORKS -> FestivalCounter.open(visitor, prop);
            default -> {
            }
        }
    }

    /** The skin sounds, or its rim for who crouches. */
    private static void drum(ServerPlayer visitor, FestivalProp drum) {
        boolean rim = visitor.isSecondaryUseActive();
        drum.level().playSound(null, drum.getX(), drum.getY() + 1.4, drum.getZ(), (rim ? ModSounds.FESTIVAL_KA : ModSounds.FESTIVAL_DON).get(), SoundSource.PLAYERS, 1.6F,
                0.96F + visitor.getRandom().nextFloat() * 0.08F);
        drum.beat();
        Vec3 over = drum.position().add(0.0, 2.3, 0.0);
        visitor.serverLevel().sendParticles(ParticleTypes.NOTE, over.x, over.y, over.z, 1, 0.3, 0.1, 0.3, 1.0);
    }

    private static void treat(ServerPlayer visitor) {
        if (TREATED.add(visitor.getUUID())) {
            List<ItemStack> snacks = List.of(ModItems.CANDY_APPLE.toStack(), ModItems.COTTON_CANDY.toStack(), ModItems.TAKOYAKI.toStack());
            ItemStack snack = snacks.get(visitor.getRandom().nextInt(snacks.size()));
            visitor.sendSystemMessage(Component.translatable("message.bleach.festival.treat", snack.getHoverName()).withStyle(ChatFormatting.YELLOW));
            ItemHandlerHelper.giveItemToPlayer(visitor, snack);
        }
    }
}
