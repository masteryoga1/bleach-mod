package io.github.masteryoga1.bleach.festival;

import io.github.masteryoga1.bleach.entity.FestivalCounter;
import io.github.masteryoga1.bleach.entity.FestivalProp;
import io.github.masteryoga1.bleach.entity.StallKeeper;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
    /** Who has been told how a game goes: once a night is enough. Not saved. */
    private static final Map<FestivalGame, Set<UUID>> TOLD = new EnumMap<>(FestivalGame.class);
    /** The most points anybody has made at each game tonight. Not saved. */
    private static final Map<FestivalGame, Integer> BEST = new EnumMap<>(FestivalGame.class);
    /** The stalls whose keeper calls to who comes: the drum and those that sell. The games tell how they go instead. */
    private static final Set<FestivalThing> CALLING = EnumSet.of(FestivalThing.DRUM, FestivalThing.FOOD,
            FestivalThing.FIREWORKS, FestivalThing.PRIZES);
    /** How many lines each of their keepers has: {@link #callKey}. */
    public static final int CALLS = 3;
    /** The name of the prize stall's keeper. */
    public static final String PRIZE_KEEPER = "entity.bleach.festival.prize_keeper";
    /** How far from its stall a keeper stands, at most. */
    private static final double KEEPER_REACH = 2.5;
    /** Who has been called to at each stall tonight: once a night is enough. Not saved. */
    private static final Map<FestivalThing, Set<UUID>> CALLED = new EnumMap<>(FestivalThing.class);

    private FestivalStalls() {
    }

    static void forget() {
        TREATED.clear();
        TOLD.clear();
        BEST.clear();
        CALLED.clear();
    }

    /** Whether the keeper of this thing calls to who comes. */
    public static boolean calls(FestivalThing thing) {
        return CALLING.contains(thing);
    }

    /** One of the lines the keeper of this stall calls out, counted from 1. */
    public static String callKey(FestivalThing stall, int line) {
        return "message.bleach.festival.keeper." + stall.name().toLowerCase(Locale.ROOT) + "." + line;
    }

    /** Whether this one has not played this game tonight; it has now. */
    static boolean isNew(ServerPlayer player, FestivalGame game) {
        return TOLD.computeIfAbsent(game, any -> new HashSet<>()).add(player.getUUID());
    }

    /** Tells everybody by the river of the best round of the night, if this was it. */
    static void best(ServerPlayer player, FestivalGame game, int points, ServerLevel level) {
        if (points > BEST.getOrDefault(game, 0)) {
            BEST.put(game, points);
            for (ServerPlayer other : level.players()) {
                if (other.distanceToSqr(player) < 64.0 * 64.0) {
                    other.sendSystemMessage(Component.translatable("message.bleach.festival.game.best", player.getDisplayName(), points, Component.translatable("container.bleach.festival." + game.key())).withStyle(ChatFormatting.AQUA));
                }
            }
        }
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
        call(visitor, prop);
        switch (prop.thing()) {
            case DRUM -> drum(visitor, prop);
            case FOOD -> {
                treat(visitor);
                FestivalCounter.open(visitor, prop);
            }
            case FIREWORKS, PRIZES -> FestivalCounter.open(visitor, prop);
            default -> {
                FestivalGame game = FestivalGame.at(prop.thing());
                if (game != null) {
                    prop.play(visitor, game);
                }
            }
        }
    }

    /** The keeper of this stall calls out to this one, if it has a keeper and this is its first time there tonight. */
    private static void call(ServerPlayer visitor, FestivalProp stall) {
        if (!calls(stall.thing())) {
            return;
        }
        StallKeeper keeper = stall.level()
                .getEntitiesOfClass(StallKeeper.class, stall.getBoundingBox().inflate(KEEPER_REACH)).stream()
                .min(Comparator.comparingDouble(stall::distanceToSqr)).orElse(null);
        if (keeper != null && CALLED.computeIfAbsent(stall.thing(), any -> new HashSet<>()).add(visitor.getUUID())) {
            visitor.sendSystemMessage(Component.translatable("chat.type.text", speaker(keeper, stall.thing()),
                    Component.translatable(callKey(stall.thing(), 1 + visitor.getRandom().nextInt(CALLS)))));
        }
    }

    /** The name a keeper calls out under: that of its coat, but the prize stall's keeper wears the snack seller's. */
    public static Component speaker(StallKeeper keeper, FestivalThing stall) {
        return stall == FestivalThing.PRIZES ? Component.translatable(PRIZE_KEEPER) : keeper.getDisplayName();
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
