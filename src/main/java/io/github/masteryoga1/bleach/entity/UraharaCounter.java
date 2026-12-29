package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.item.DenreishinkiItem;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.BankaiRecord;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.Materialisation;
import io.github.masteryoga1.bleach.soul.Medallion;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

/**
 * Kisuke Urahara's counter for one soul, the trader behind the vanilla merchant screen: his wares for that soul at fixed
 * prices in emeralds. Each soul that asks gets its own, so many may trade at once; it is never added to the world, and
 * it is an unspawned marker because the screen takes its trader for an entity.
 */
public final class UraharaCounter extends Marker implements Merchant {
    /** The merchant screen's title, the shop's name. */
    private static final String TITLE = "container.bleach.urahara_shop";
    /** His word with a Tenshintai sold, with a Soul Candy, and with a gigai. */
    private static final String DOLL_WORD = "message.bleach.urahara.tenshintai",
            CANDY_WORD = "message.bleach.urahara.soul_candy", GIGAI_CANDY_WORD = "message.bleach.urahara.soul_candy.gigai",
            GIGAI_WORD = "message.bleach.urahara.gigai", SHINEIYAKU_WORD = "message.bleach.urahara.shineiyaku";
    /** Emeralds for a Soul Candy: a pill a time out of the body, so it is cheap. */
    public static final int CANDY_PRICE = 2;
    /** Emeralds for a Denreishinki: a librarian's compass costs 4, and the pager takes a little more iron and a shard. */
    public static final int DENREISHINKI_PRICE = 5;
    /** Emeralds for Hollow Bait, as rare as a mask fragment and a filled Gintō make it. */
    public static final int BAIT_PRICE = 16;
    /** How many Hollow Bait he sells a soul in a day. */
    public static final int BAIT_A_DAY = 1;
    /** The Denreishinki's stock, and the Soul Candy's: it never runs out. */
    public static final int UNLIMITED = Integer.MAX_VALUE;
    /** Emeralds for a gigai: a whole body, and his best work. */
    public static final int GIGAI_PRICE = 32;
    /** Emeralds for a Shin'eiyaku: dear, but a Bankai is worth more. */
    public static final int SHINEIYAKU_PRICE = 20;
    /** How many Tenshintai he sells a soul at a time, and how many gigai. */
    public static final int DOLLS_AT_ONCE = 1, GIGAI_AT_ONCE = 1;

    private final KisukeUrahara keeper;
    private final ServerPlayer customer;
    /** What he would sell the soul as the screen opened, and the one list of offers the screen sells from. */
    private final List<Item> wares;
    private final MerchantOffers offers;

    private UraharaCounter(KisukeUrahara keeper, ServerPlayer customer, List<Item> wares) {
        super(EntityType.MARKER, keeper.level());
        setPos(keeper.getX(), keeper.getY(), keeper.getZ());
        this.keeper = keeper;
        this.customer = customer;
        this.wares = wares;
        this.offers = offersFor(wares, soldOut(customer, keeper.level()));
    }

    /** Opens the merchant screen on his wares for this soul, if he sells it any. Server side, once the press is checked. */
    static void open(KisukeUrahara keeper, ServerPlayer customer) {
        List<Item> wares = waresFor(SoulLogic.get(customer), keeper.level().getGameTime(), keeper.level());
        if (!wares.isEmpty()) {
            new UraharaCounter(keeper, customer, wares).openTradingScreen(customer, Component.translatable(TITLE), 0);
        }
    }

    /**
     * What he sells this soul, cheaper first: while the server has soul form on, Soul Candy to one with a body to leave, who
     * knows of spirits, or that a gigai is made for, and to the latter a gigai too; a Denreishinki to a soul it answers to; while the server allows bait,
     * Hollow Bait to one that could crush it somewhere, some day (aware, and no Hollow or Arrancar: its first refusals);
     * while Sternritter may steal Bankai, Shin'eiyaku to one that has reached its own;
     * and a Tenshintai to one whose spirit could be drawn out to be fought for its Bankai ({@link Materialisation#mayCall}:
     * it knows the name and its power is its own), short of a Bankai that its spirit gives, with no doll on its record.
     */
    public static List<Item> waresFor(SoulData soul, long now, Level level) {
        List<Item> wares = new ArrayList<>(6);
        boolean soulForm = BleachConfig.get(BleachConfig.SOUL_FORM_ENABLED), wears = BodyRecord.wearsGigai(soul.state());
        if (soulForm && (wears || soul.state() == SoulState.HUMAN && SoulLogic.isAware(soul))) {
            wares.add(ModItems.SOUL_CANDY.get());
        }
        if (DenreishinkiItem.canRead(soul, now)) {
            wares.add(ModItems.DENREISHINKI.get());
        }
        if (BleachConfig.get(BleachConfig.BAIT_ENABLED) && SoulLogic.isAware(soul) && soul.state() != SoulState.HOLLOW
                && soul.state() != SoulState.ARRANCAR) {
            wares.add(ModItems.HOLLOW_BAIT.get());
        }
        if (Medallion.enabled() && Medallion.refusal(soul) == null) {
            wares.add(ModItems.SHINEIYAKU.get());
        }
        if (soulForm && wears) {
            wares.add(ModItems.GIGAI.get());
        }
        BankaiRecord bankai = soul.zanpakuto().bankai();
        if (Materialisation.mayCall(soul, now) && !bankai.achieved() && bankai.doll().isEmpty()
                && !ZanpakutoSpirits.givesNoBankai(level, soul.zanpakuto().spirit())) {
            wares.add(ModItems.TENSHINTAI.get());
        }
        return wares;
    }

    /**
     * His offers for these wares, one of each for emeralds alone, at prices no demand or reputation moves and with no xp:
     * the Soul Candy and the Denreishinki without end, the bait one a day, already sold out when the soul bought it today,
     * and the gigai and the doll one at a time, sold out while the soul carries one (so once bought it is sold out on the screen it was
     * bought on, which stays open, his wares for the soul being the same until the doll is set down).
     */
    public static MerchantOffers offersFor(List<Item> wares, Set<Item> soldOut) {
        MerchantOffers offers = new MerchantOffers();
        for (Item ware : wares) {
            Terms terms = termsOf(ware);
            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, terms.price()), Optional.empty(), new ItemStack(ware),
                    soldOut.contains(ware) ? terms.stock() : 0, terms.stock(), 0, 0.0F));
        }
        return offers;
    }

    /** What a ware costs in emeralds, and how many of it a screen sells. */
    private record Terms(int price, int stock) {
    }

    private static Terms termsOf(Item ware) {
        if (ware == ModItems.SOUL_CANDY.get()) {
            return new Terms(CANDY_PRICE, UNLIMITED);
        }
        if (ware == ModItems.DENREISHINKI.get()) {
            return new Terms(DENREISHINKI_PRICE, UNLIMITED);
        }
        if (ware == ModItems.HOLLOW_BAIT.get()) {
            return new Terms(BAIT_PRICE, BAIT_A_DAY);
        }
        if (ware == ModItems.SHINEIYAKU.get()) {
            return new Terms(SHINEIYAKU_PRICE, UNLIMITED);
        }
        if (ware == ModItems.GIGAI.get()) {
            return new Terms(GIGAI_PRICE, GIGAI_AT_ONCE);
        }
        if (ware == ModItems.TENSHINTAI.get()) {
            return new Terms(dollPrice(), DOLLS_AT_ONCE);
        }
        throw new IllegalArgumentException("Urahara has no price for " + ware);
    }

    /** Which of his wares this soul has had its share of. */
    private static Set<Item> soldOut(Player customer, Level level) {
        Set<Item> soldOut = new HashSet<>();
        if (baitSoldToday(customer, level)) {
            soldOut.add(ModItems.HOLLOW_BAIT.get());
        }
        if (carriesDoll(customer)) {
            soldOut.add(ModItems.TENSHINTAI.get());
        }
        if (customer.getInventory().contains(stack -> stack.is(ModItems.GIGAI.get()))) {
            soldOut.add(ModItems.GIGAI.get());
        }
        return soldOut;
    }

    /** Emeralds for a Tenshintai ({@code [bankai.tenshintai] price}). */
    public static int dollPrice() {
        return BleachConfig.get(BleachConfig.BANKAI_TENSHINTAI_PRICE);
    }

    /** Whether this soul carries a Tenshintai anywhere in its inventory. */
    public static boolean carriesDoll(Player customer) {
        return customer.getInventory().contains(stack -> stack.is(ModItems.TENSHINTAI.get()));
    }

    /** Whether this soul bought its Hollow Bait on this world's day, the mod's own ({@link KidoLogic#lessonDay}). */
    public static boolean baitSoldToday(Player customer, Level level) {
        return customer.getData(SoulAttachments.SHOP_BAIT_DAY) == day(level);
    }

    private static long day(Level level) {
        return KidoLogic.lessonDay(level.getGameTime(), level.getDayTime());
    }

    /**
     * The soul at the counter while the trade stands: he serves it still and would sell it the same wares. Null once
     * not, and the screen then closes on the soul's next tick as a villager's does.
     */
    @Nullable
    @Override
    public Player getTradingPlayer() {
        return keeper.serves(customer)
                && waresFor(SoulLogic.get(customer), level().getGameTime(), level()).equals(wares) ? customer : null;
    }

    /** Ignored: the soul at the counter is set once, as it is made, and nothing asks the counter once its screen shuts. */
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

    /**
     * A sale: its offer's stock goes down, and bait sold is noted on the soul, so it is sold out until another day; with
     * a Tenshintai sold he says how it is used, and where best: the cavern under Sōkyoku Hill, with its spring; and with
     * the first Soul Candy a screen sells, or a gigai, what that does.
     */
    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        if (offer.getResult().is(ModItems.HOLLOW_BAIT.get())) {
            customer.setData(SoulAttachments.SHOP_BAIT_DAY, day(keeper.level()));
        }
        if (offer.getResult().is(ModItems.SOUL_CANDY.get()) && offer.getUses() == 1) {
            customer.sendSystemMessage(Component.translatable(
                            BodyRecord.wearsGigai(SoulLogic.get(customer).state()) ? GIGAI_CANDY_WORD : CANDY_WORD)
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        if (offer.getResult().is(ModItems.SHINEIYAKU.get()) && offer.getUses() == 1) {
            customer.sendSystemMessage(Component.translatable(SHINEIYAKU_WORD)
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        if (offer.getResult().is(ModItems.GIGAI.get())) {
            customer.sendSystemMessage(Component.translatable(GIGAI_WORD)
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        if (offer.getResult().is(ModItems.TENSHINTAI.get())) {
            customer.sendSystemMessage(Component.translatable(DOLL_WORD, Tenshintai.windowDays())
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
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

    /** Never heard: the screen plays it on the server only, where a local sound does nothing. */
    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }
}
