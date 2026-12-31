package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.closet.Extra;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What a post in the Gotei 13 shows on its holder: which soul shows one, the one number that tells every client of it
 * ({@link SoulAppearance#goteiLook}), and when its token is on view. The token is drawn by the post and is no item, so it
 * comes and goes with it.
 */
public final class GoteiLook {
    private GoteiLook() {
    }

    /** The number of this post: its division's, times ten, and its seat's. */
    public static int number(DivisionPosts.Post post) {
        return post.division().number() * 10 + post.seat();
    }

    /** The post of this number, or null for 0, which is none, and for any that is no post's. */
    @Nullable
    public static DivisionPosts.Post post(int number) {
        Division division = Division.of(number / 10);
        int seat = number % 10;
        return division != null && Gotei.isPost(seat) ? new DivisionPosts.Post(division, seat) : null;
    }

    /**
     * The number of the post this soul shows now, or 0 for none: a post and never a lesser seat, while the ranks are on and
     * the soul may serve ({@link Gotei#mayServe}). For the server alone, as a client does not know its Hollow's hold.
     */
    public static int of(SoulData data, long now) {
        int seat = Gotei.record(data).seat();
        return Gotei.isPost(seat) && Gotei.enabled() && Gotei.mayServe(data, now)
                ? number(new DivisionPosts.Post(Gotei.division(data), seat)) : 0;
    }

    /**
     * The post whose token is on view on a body of this number, with this on its chest and this look of a Bankai's, or null
     * for none. It goes over the Shihakushō's own top: any other chestplate, or none, puts it away, and a coat covers it.
     */
    @Nullable
    public static DivisionPosts.Post token(int number, ItemStack chest, BankaiLook bankai) {
        return chest.is(ModItems.SHIHAKUSHO_KOSODE.get()) && !bankai.coat() ? post(number) : null;
    }

    /** The same for this wearer, by what is seen on its chest and, a player, by the blade in its hand. */
    @Nullable
    public static DivisionPosts.Post token(int number, LivingEntity wearer) {
        ItemStack chest = Closet.seen(wearer, EquipmentSlot.CHEST);
        DivisionPosts.Post post = token(number, chest, wearer instanceof Player player ? BankaiLook.worn(player) : BankaiLook.NONE);
        // A coat from a closet takes the place of a captain's.
        return post != null && post.seat() == ShinigamiProgress.Gotei.CAPTAIN && Closet.look(chest).extras().containsKey(Extra.COAT) ? null : post;
    }

    /** The texture of the haori of this division's captain, its number on the back. Here so that a test can ask for each. */
    public static ResourceLocation haori(Division division) {
        return BleachMod.id("textures/entity/haori_" + division.getSerializedName() + ".png");
    }
}
