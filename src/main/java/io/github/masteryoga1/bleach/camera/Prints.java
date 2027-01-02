package io.github.masteryoga1.bleach.camera;

import io.github.masteryoga1.bleach.entity.WallPicture;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Duel;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Pictures on paper, as the server has them: printed from an album, held or hung on a wall ({@link WallPicture}), framed, and kept by friends in albums of their own. */
public final class Prints {
    /** How much further than it reaches one may be from a picture whose page is open, in blocks. */
    private static final double SLACK = 4.0;

    private Prints() {
    }

    private static Component words(String key, Object... more) {
        return Component.translatable("message.bleach.picture." + key, more);
    }

    /** A picture on paper, in this frame. */
    public static ItemStack stack(Photo photo, PictureFrame frame) {
        ItemStack stack = new ItemStack(ModItems.PICTURE.get());
        stack.set(ModComponents.PRINT, new Print(photo, frame));
        return stack;
    }

    /** Prints one of this player's own album onto a piece of paper it has. Returns what to tell it. */
    static Component print(ServerPlayer player, UUID id) {
        PictureStore store = PictureStore.get(player.server);
        if (!store.has(player.getUUID(), id)) {
            return Component.translatable("message.bleach.camera.gone");
        }
        // It would be taken from it again, with all else it did not come with.
        if (Duel.isGuest(player)) {
            return words("at_home");
        }
        if (!player.hasInfiniteMaterials()) {
            int paper = player.getInventory().findSlotMatchingItem(new ItemStack(Items.PAPER));
            if (paper < 0) {
                return words("no_paper");
            }
            player.getInventory().getItem(paper).shrink(1);
        }
        player.getInventory().placeItemBackInInventory(stack(store.photo(id), PictureFrame.PAPER));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.8F, 1.2F);
        return words("printed");
    }

    // ---- One of them, on its page ----

    /** The hand that holds a printed picture, or null. */
    @Nullable
    private static InteractionHand hand(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (Print.of(player.getItemInHand(hand)) != null) {
                return hand;
            }
        }
        return null;
    }

    /** The printed picture that this player looks at on a wall, or else holds; or null. */
    @Nullable
    public static Print before(ServerPlayer player) {
        double far = player.entityInteractionRange() + SLACK;
        // No further than the next block: what hangs in the room behind is not meant.
        Vec3 eye = player.getEyePosition(), to = player.pick(far, 1.0F, false).getLocation().add(player.getLookAngle().scale(WallPicture.DEPTH));
        EntityHitResult seen = ProjectileUtil.getEntityHitResult(player, eye, to, player.getBoundingBox().inflate(far), entity -> entity instanceof WallPicture, far * far);
        InteractionHand hand = hand(player);
        return seen != null && seen.getEntity() instanceof WallPicture hung && hung.print() != null ? hung.print() : hand == null ? null : Print.of(player.getItemInHand(hand));
    }

    /** Shows this player the page of what it holds, or of this one on a wall. */
    public static void show(ServerPlayer player, int where) {
        show(player, where, null, true);
    }

    private static void show(ServerPlayer player, int where, @Nullable Component said, boolean opens) {
        InteractionHand hand = hand(player);
        Print print = where != PrintPage.IN_HAND ? player.level().getEntity(where) instanceof WallPicture hung ? hung.print() : null : hand == null ? null : Print.of(player.getItemInHand(hand));
        if (print != null) {
            BleachNetwork.sendPrint(player, new PrintPage.Board(where, print, PictureStore.get(player.server).has(player.getUUID(), print.photo().id()), Optional.ofNullable(said)), opens);
        }
    }

    /** Does what a picture's page asks for, and sends it back as it is then. */
    public static void act(ServerPlayer player, int where, PrintPage.Act act) {
        if (where == PrintPage.IN_HAND) {
            InteractionHand hand = hand(player);
            if (hand == null) {
                return;
            }
            ItemStack held = player.getItemInHand(hand);
            Print print = Print.of(held);
            switch (act) {
                case FRAME -> held.set(ModComponents.PRINT, print.in(print.frame().next(1)));
                case KEEP -> {
                    show(player, where, keep(player, print.photo().id()), false);
                    return;
                }
                default -> {
                    return;
                }
            }
            show(player, where, null, false);
        } else if (player.level().getEntity(where) instanceof WallPicture hung && hung.print() != null && player.canInteractWithEntity(hung, SLACK)) {
            Component said = null;
            if (act == PrintPage.Act.KEEP) {
                said = keep(player, hung.print().photo().id());
            } else if (!player.mayBuild() || !player.level().mayInteract(player, hung.getPos())) {
                said = words("not_yours");
            } else if (act == PrintPage.Act.FRAME) {
                hung.setFrame(hung.print().frame().next(1));
                hung.playSound(SoundEvents.ITEM_FRAME_ROTATE_ITEM, 1.0F, 1.0F);
            } else if (hung.resize(act == PrintPage.Act.BIGGER)) {
                hung.playSound(SoundEvents.ITEM_FRAME_ROTATE_ITEM, 1.0F, act == PrintPage.Act.BIGGER ? 0.8F : 1.2F);
            } else {
                said = words(act == PrintPage.Act.BIGGER ? "no_bigger" : "no_smaller");
            }
            show(player, where, said, false);
        }
    }

    /** Puts a picture that this player sees into its own album too: then it stays, whoever else throws it away. Returns what to tell it. */
    private static Component keep(ServerPlayer player, UUID id) {
        PictureStore store = PictureStore.get(player.server);
        if (store.photo(id) == null) {
            return words("lost");
        }
        if (!store.has(player.getUUID(), id) && store.count(player.getUUID()) >= Album.most()) {
            return Component.translatable("message.bleach.camera.full", Album.most());
        }
        store.keep(player.getUUID(), id);
        return words("kept");
    }
}
