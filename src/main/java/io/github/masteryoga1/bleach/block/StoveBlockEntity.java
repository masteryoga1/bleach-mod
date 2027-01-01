package io.github.masteryoga1.bleach.block;

import io.github.masteryoga1.bleach.block.StoveBlock.Phase;
import io.github.masteryoga1.bleach.food.Kitchen;
import io.github.masteryoga1.bleach.item.Cooked;
import io.github.masteryoga1.bleach.registry.ModBlockEntities;
import io.github.masteryoga1.bleach.registry.ModComponents;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What is in a stove's pot, and how far it is. Three times it bubbles up and sparkles: a stir in time each time makes it extra yummy.
 * What is done stays over the pot until somebody takes it.
 */
public final class StoveBlockEntity extends BlockEntity implements Clearable {
    /** How long a dish cooks; the first time it is to be stirred, how long there is for that, and how long from one time to the next. */
    public static final int COOKS = 180, FIRST_STIR = 40, TO_STIR = 30, BETWEEN = 45;
    public static final int STIRS = 3;
    private static final int HELD = 8;
    /** How long what is done waits for its cook alone, in ticks, and how far off the cook may be meanwhile. */
    public static final int FOR_COOK = 200;
    private static final double ABOUT = 16.0;
    private ItemStack dish = ItemStack.EMPTY;
    private int cooked, stirs;
    private boolean stirred;
    /** When each player's hand was last on it: one that is held down comes back every few ticks, and is no stir. */
    private final Map<UUID, Long> touched = new HashMap<>();
    @Nullable
    private UUID cook;
    /** The world's time at which it was done. */
    private long done;

    public StoveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STOVE.get(), pos, state);
    }

    public Phase phase() {
        return getBlockState().getValue(StoveBlock.PHASE);
    }

    public ItemStack dish() {
        return dish;
    }

    /** Puts this dish on the fire. */
    public void cook(ServerPlayer player, ItemStack made) {
        dish = made;
        cooked = 0;
        stirs = 0;
        stirred = false;
        touched.clear();
        cook = player.getUUID();
        become(Phase.COOKS);
        sound(SoundEvents.FIRECHARGE_USE, 0.4F, 1.4F);
        say(player, Component.translatable("message.bleach.kitchen.cooks", dish.getHoverName()), ChatFormatting.YELLOW);
    }

    /** Whether the pot bubbles up this long after it was put on. */
    private static boolean bubbles(int cooked) {
        int since = cooked - FIRST_STIR;
        return since >= 0 && since < STIRS * BETWEEN && since % BETWEEN < TO_STIR;
    }

    void tick() {
        if (!(level instanceof ServerLevel world)) {
            return;
        }
        if (++cooked >= COOKS) {
            finish(world);
            return;
        }
        setChanged();
        boolean bubbles = bubbles(cooked) && !stirred;
        if (bubbles != (phase() == Phase.BUBBLES)) {
            become(bubbles ? Phase.BUBBLES : Phase.COOKS);
            if (bubbles) {
                sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F, 1.6F);
                // Who has had a spoon in this pot hears of it as well as the cook.
                Component now = Component.translatable("message.bleach.kitchen.now");
                tell(world, now, ChatFormatting.AQUA);
                touched.keySet().stream().filter(id -> !id.equals(cook)).map(id -> about(world, id)).filter(Objects::nonNull).forEach(friend -> say(friend, now, ChatFormatting.AQUA));
            }
        }
        if (!bubbles(cooked)) {
            stirred = false;
        } else if (bubbles && cooked % 3 == 0) {
            sparkle(ParticleTypes.WAX_ON, 3);
        }
    }

    /** A spoon in the pot: counts if the pot bubbled up. */
    void stir(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long last = touched.put(player.getUUID(), now);
        boolean held = last != null && Math.abs(now - last) < HELD, good = phase() == Phase.BUBBLES && !stirred && !held;
        if (good) {
            stirred = true;
            stirs++;
            become(Phase.COOKS);
            sparkle(ParticleTypes.HAPPY_VILLAGER, 6);
        }
        if (good || !held) {
            sound(good ? SoundEvents.PLAYER_SWIM : SoundEvents.WOOD_HIT, 0.5F, good ? 1.5F : 0.7F);
        }
        say(player, good ? Component.translatable("message.bleach.kitchen.stirred", stars(stirs)) : Component.translatable("message.bleach.kitchen." + (held ? "held" : "wait")), good ? ChatFormatting.GREEN : ChatFormatting.GRAY);
    }

    private static Component stars(int many) {
        return Component.literal("★".repeat(many)).withStyle(ChatFormatting.GOLD).append(Component.literal("★".repeat(STIRS - many)).withStyle(ChatFormatting.DARK_GRAY));
    }

    private void finish(ServerLevel world) {
        boolean yummy = stirs >= STIRS && dish.getItem() instanceof Cooked;
        if (yummy) {
            dish.set(ModComponents.YUMMY, true);
        }
        done = world.getGameTime();
        become(Phase.READY);
        sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.0F, 1.2F);
        sparkle(yummy ? ParticleTypes.HEART : ParticleTypes.WAX_OFF, 8);
        ServerPlayer player = tell(world, Component.translatable("message.bleach.kitchen." + (yummy ? "yummy" : "done"), dish.getHoverName()), ChatFormatting.GOLD);
        if (player != null) {
            Kitchen.done(player, dish.getItem(), yummy);
        }
    }

    /** Says this to the cook, wherever that is; null for one who has left. */
    @Nullable
    private ServerPlayer tell(ServerLevel world, Component line, ChatFormatting colour) {
        ServerPlayer player = cook == null ? null : world.getServer().getPlayerList().getPlayer(cook);
        if (player != null) {
            say(player, line, colour);
        }
        return player;
    }

    /** This player while it is near the stove, or null. */
    @Nullable
    private ServerPlayer about(ServerLevel world, @Nullable UUID id) {
        return id != null && world.getPlayerByUUID(id) instanceof ServerPlayer player && player.isAlive() && player.distanceToSqr(worldPosition.getCenter()) <= ABOUT * ABOUT ? player : null;
    }

    /** Tells this player that it cannot cook here, since another does: who, and what. Nothing for the cook itself. */
    public void tellBusy(ServerPlayer player) {
        if (!dish.isEmpty() && !player.getUUID().equals(cook)) {
            say(player, Component.translatable("message.bleach.kitchen.busy" + (phase() == Phase.READY ? ".done" : ""), cookName(player.serverLevel()), dish.getHoverName()), ChatFormatting.YELLOW);
        }
    }

    private Component cookName(ServerLevel world) {
        ServerPlayer player = cook == null ? null : world.getServer().getPlayerList().getPlayer(cook);
        return player == null ? Component.translatable("message.bleach.kitchen.somebody") : player.getDisplayName();
    }

    /**
     * Hands over what is done, into an empty hand if there is one. For its first seconds it is for its cook alone, if that one is about:
     * a friend who stirs along, and clicks once too often, would have it else.
     */
    void serve(ServerPlayer player) {
        ServerPlayer owner = player.getUUID().equals(cook) ? null : about(player.serverLevel(), cook);
        if (owner != null && player.level().getGameTime() - done < FOR_COOK) {
            tellBusy(player);
            return;
        }
        if (owner != null) {
            say(owner, Component.translatable("message.bleach.kitchen.taken", player.getDisplayName(), dish.getHoverName()), ChatFormatting.YELLOW);
        }
        ItemStack made = dish;
        clearContent();
        become(Phase.IDLE);
        sound(SoundEvents.ITEM_PICKUP, 0.6F, 1.2F);
        if (player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, made);
        } else {
            player.getInventory().placeItemBackInInventory(made);
        }
    }

    private void become(Phase phase) {
        setChanged();
        if (level != null) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(StoveBlock.PHASE, phase));
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), StoveBlock.UPDATE_ALL);
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        if (level != null) {
            level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
        }
    }

    private void sparkle(ParticleOptions sort, int many) {
        if (level instanceof ServerLevel world) {
            world.sendParticles(sort, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, many, 0.3, 0.2, 0.3, 0.5);
        }
    }

    private static void say(ServerPlayer player, Component line, ChatFormatting colour) {
        player.displayClientMessage(line.copy().withStyle(colour), true);
    }

    /** Commands empty it before they take it away, or a clone that moves it would leave its dish behind as well. */
    @Override
    public void clearContent() {
        dish = ItemStack.EMPTY;
        cook = null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!dish.isEmpty()) {
            tag.put("dish", dish.save(registries));
        }
        tag.putInt("cooked", cooked);
        tag.putInt("stirs", stirs);
        tag.putBoolean("stirred", stirred);
        tag.putLong("done", done);
        if (cook != null) {
            tag.putUUID("cook", cook);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        dish = ItemStack.parseOptional(registries, tag.getCompound("dish"));
        cooked = tag.getInt("cooked");
        stirs = tag.getInt("stirs");
        stirred = tag.getBoolean("stirred");
        done = tag.getLong("done");
        cook = tag.hasUUID("cook") ? tag.getUUID("cook") : null;
    }

    /** Only what is seen of it: the dish over the pot. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (!dish.isEmpty()) {
            tag.put("dish", dish.save(registries));
        }
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
