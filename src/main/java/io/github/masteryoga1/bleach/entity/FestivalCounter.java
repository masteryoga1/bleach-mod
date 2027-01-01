package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.festival.Firework;
import io.github.masteryoga1.bleach.festival.FestivalMask;
import io.github.masteryoga1.bleach.festival.FestivalStalls;
import io.github.masteryoga1.bleach.festival.FestivalThing;
import io.github.masteryoga1.bleach.food.Dish;
import io.github.masteryoga1.bleach.item.FireworkShellItem;
import io.github.masteryoga1.bleach.registry.ModItems;
import java.util.Locale;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;

/**
 * The counter of a festival's stall for one visitor, the trader behind the vanilla merchant screen, as {@link UraharaCounter} is:
 * fixed prices, no end to the wares, as many at a counter as like. Never added to the world.
 */
public final class FestivalCounter extends Marker implements Merchant {
    private final FestivalProp stall;
    private final ServerPlayer visitor;
    private final MerchantOffers offers;

    private FestivalCounter(FestivalProp stall, ServerPlayer visitor) {
        super(EntityType.MARKER, stall.level());
        setPos(stall.getX(), stall.getY(), stall.getZ());
        this.stall = stall;
        this.visitor = visitor;
        this.offers = offers(stall.thing());
    }

    public static void open(ServerPlayer visitor, FestivalProp stall) {
        new FestivalCounter(stall, visitor).openTradingScreen(visitor, Component.translatable("container.bleach.festival." + stall.thing().name().toLowerCase(Locale.ROOT)), 0);
    }

    /** What this stall sells. Public for tests. */
    public static MerchantOffers offers(FestivalThing stall) {
        MerchantOffers offers = new MerchantOffers();
        if (stall == FestivalThing.FOOD) {
            sell(offers, Items.EMERALD, 1, ModItems.CANDY_APPLE.toStack(2));
            sell(offers, Items.EMERALD, 1, ModItems.COTTON_CANDY.toStack(2));
            sell(offers, Items.EMERALD, 1, ModItems.TAKOYAKI.toStack(2));
            for (Dish dish : new Dish[] {Dish.DANGO, Dish.TAIYAKI, Dish.SHAVED_ICE}) {
                sell(offers, Items.EMERALD, 1, ModItems.DISHES.get(dish).toStack(2));
            }
        } else if (stall == FestivalThing.FIREWORKS) {
            sell(offers, Items.EMERALD, 1, ModItems.SPARKLER.toStack(6));
            sell(offers, Items.EMERALD, 1, ModItems.FIREWORK_TUBE.toStack());
            for (Firework kind : Firework.values()) {
                sell(offers, Items.EMERALD, 1, FireworkShellItem.of(kind, 3));
            }
        } else if (stall == FestivalThing.PRIZES) {
            sell(offers, ModItems.FESTIVAL_TICKET, 2, ModItems.SPARKLER.toStack(6));
            sell(offers, ModItems.FESTIVAL_TICKET, 3, FireworkShellItem.of(Firework.CAT, 3));
            sell(offers, ModItems.FESTIVAL_TICKET, 4, ModItems.RED_FESTIVAL_LANTERN.toStack(2));
            sell(offers, ModItems.FESTIVAL_TICKET, 4, ModItems.WHITE_FESTIVAL_LANTERN.toStack(2));
            sell(offers, ModItems.FESTIVAL_TICKET, 12, ModItems.GOLDFISH_BOWL.toStack());
            for (FestivalMask mask : FestivalMask.values()) {
                sell(offers, ModItems.FESTIVAL_TICKET, 10, ModItems.FESTIVAL_MASKS.get(mask).toStack());
            }
        }
        return offers;
    }

    private static void sell(MerchantOffers offers, ItemLike coin, int price, ItemStack ware) {
        offers.add(new MerchantOffer(new ItemCost(coin, price), Optional.empty(), ware, 0, Integer.MAX_VALUE, 0, 0.0F));
    }

    /** The visitor while the festival is on and the stall is near, or null, and the screen closes. */
    @Nullable
    @Override
    public Player getTradingPlayer() {
        return FestivalStalls.serves(visitor, stall) ? visitor : null;
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
    }

    @Override
    public MerchantOffers getOffers() {
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
    }

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }
}
