package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.SparringShinigami;
import io.github.masteryoga1.bleach.entity.XcutionMember;
import io.github.masteryoga1.bleach.entity.XcutionMember.Person;
import io.github.masteryoga1.bleach.item.PictureItem;
import io.github.masteryoga1.bleach.item.SledItem;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArmorStandItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Yukio's game, Invaders Must Die: he takes a soul that asks for it into his world, onto the stage of one of Xcution
 * ({@link GameStage}), to fight that one there in a {@link Bout}. It is a game, so to lose is to read GAME OVER and be sent
 * home, and nobody dies of it. The first win over each brings growth, and a Fullbringer nearer to its Complete Fullbring.
 *
 * <p>The way onto a stage and off it ({@link #enter}), and the rules of the world the stages lie in, are here for the Visored's
 * too ({@link VisoredGame}).
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class XcutionGame {
    private static final String WORDS = "message.bleach.game.";
    /** How long a soul stays on the stage once its game is over, for it to read how it went. */
    private static final int SENT_HOME_TICKS = 70;
    /** The health a soul came to its game with, kept with it until it is home. */
    private static final String CAME_WITH = "bleach:health_before_game";
    /** When each soul that plays no more is let go, by its UUID. Server thread only; one not in it has just come or logged in. */
    private static final Map<UUID, Long> LEAVING = new HashMap<>();
    /** Who was last on each stage. Server thread only. */
    private static final Map<GameStage, Playing> STAGES = new EnumMap<>(GameStage.class);

    /** A soul on a stage, and the one it was set against. */
    private record Playing(UUID soul, SparringShinigami foe) {
    }

    private XcutionGame() {
    }

    // ---- In ----

    /**
     * What this soul has yet to do before this one of Xcution will play, as the key of his words for it ends, or null: the two
     * who lead want the other five beaten first, and of a Fullbringer its Complete Fullbring; and Ginjō wants Tsukishima beaten.
     */
    @Nullable
    public static String lacks(Player soul, Person person) {
        if (!person.leads()) {
            return null;
        }
        SoulData data = SoulLogic.get(soul);
        XcutionRecord record = soul.getData(SoulAttachments.XCUTION);
        return !record.hasBeatenTheFive() ? "five" : person == Person.GINJO && !record.hasBeaten(Person.TSUKISHIMA) ? "tsukishima"
                : FullbringLogic.canBond(data) && !FullbringLogic.isComplete(data) ? "complete" : null;
    }

    /**
     * Takes this soul into a game against this one of Xcution, or says why not: the reasons are a {@link Bout}'s, and
     * NO_GROUND for one that has no stage, or whose stage has no room for this body.
     */
    public static Bout.Start play(ServerPlayer soul, Person person, long now) {
        GameStage stage = GameStage.of(person);
        ServerLevel level = BleachWorlds.level(soul.server, BleachWorlds.DIGITAL_SPACE);
        if (stage == null || level == null || soul.level() == level) {
            return Bout.Start.NO_GROUND;
        }
        XcutionMember foe = new XcutionMember(ModEntities.XCUTION.get(), level);
        foe.setPerson(person);
        foe.playOn(stage);
        return enter(soul, stage, level, foe, now);
    }

    /** Takes this soul onto this stage to fight this one, new to the world, or says why not. */
    static Bout.Start enter(ServerPlayer soul, GameStage stage, ServerLevel level, SparringShinigami foe, long now) {
        Bout.Start refusal = Negacion.held(soul) ? Bout.Start.UNFIT : Bout.refusal(soul, foe, now);
        if (refusal != null) {
            return refusal;
        }
        BlockPos middle = stage.middle();
        // As a portal does, for as long as it takes the soul to come.
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(middle), 4, middle);
        if (taken(soul.server, stage)) {
            return Bout.Start.TAKEN;
        }
        clear(stage);
        stage.load(level);
        Vec3 mark = SafeLanding.landingSpot(soul, level, stage.mark(true));
        GlobalPos from = GlobalPos.of(soul.level().dimension(), soul.blockPosition());
        if (mark == null || !TravelEvents.carry(soul, level, mark, 180.0F)) {
            return Bout.Start.NO_GROUND;
        }
        soul.setData(SoulAttachments.TRAVEL, soul.getData(SoulAttachments.TRAVEL).withGame(from));
        Vec3 at = stage.mark(false);
        foe.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        level.addFreshEntity(foe);
        STAGES.put(stage, new Playing(soul.getUUID(), foe));
        // Each begins with a full bar, and goes home as hurt as it came: a game heals nobody.
        soul.getPersistentData().putFloat(CAME_WITH, soul.getHealth());
        soul.setHealth(soul.getMaxHealth());
        return Bout.beginGame(soul, foe, now);
    }

    /** Whether a soul fights on this stage now, or has yet to be let go from it. */
    public static boolean taken(MinecraftServer server, GameStage stage) {
        ServerLevel level = stage.isPlayers() ? BleachWorlds.level(server, BleachWorlds.DIGITAL_SPACE) : null;
        if (level != null) {
            return GameStage.ARENAS.contains(stage) ? WaveArena.taken(level, stage) : Duel.taken(level, stage);
        }
        Playing last = STAGES.get(stage);
        ServerPlayer soul = last == null ? null : server.getPlayerList().getPlayer(last.soul);
        return soul != null && soul.level().dimension() == BleachWorlds.DIGITAL_SPACE && plays(soul) && stage.room().contains(soul.position());
    }

    /** Takes whoever stood against a soul here off the stage. */
    private static void clear(GameStage stage) {
        Playing last = STAGES.remove(stage);
        if (last != null) {
            last.foe.discard();
        }
    }

    // ---- Its end ----

    /** A game has ended so: what is read over the stage, and what the soul has of a first win. */
    public static void over(XcutionMember foe, Player soul, SoulData data, Bout.End how) {
        soul.removeEffect(ModEffects.DOLL);
        soul.removeEffect(ModEffects.OLD_FRIEND);
        if (soul instanceof ServerPlayer player) {
            sendHome(player);
            if (!how.brokenOff()) {
                boolean won = how == Bout.End.WON;
                title(player, Component.translatable(WORDS + (won ? "clear" : "over")).withStyle(won ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.translatable(WORDS + (won ? "clear.under" : "over.under"), foe.getDisplayName()));
                player.sendSystemMessage(Component.translatable("chat.type.text", foe.getDisplayName(),
                        Component.translatable("message.bleach.xcution." + foe.person().key() + (won ? ".won" : ".held"))));
            }
        }
        if (how == Bout.End.WON) {
            won(foe.person(), soul, data);
            if (foe.person() == Person.GINJO && soul instanceof ServerPlayer player) {
                FullbringEvents.winsBack(player, data);
            }
            Missions.deed(soul, Mission.Deed.GAME);
        }
    }

    /** The fight is over, and this soul is let go once it has read how it went. */
    static void sendHome(ServerPlayer soul) {
        LEAVING.put(soul.getUUID(), soul.level().getGameTime() + SENT_HOME_TICKS);
    }

    private static void won(Person person, Player soul, SoulData data) {
        XcutionRecord record = soul.getData(SoulAttachments.XCUTION);
        if (record.hasBeaten(person)) {
            return;
        }
        soul.setData(SoulAttachments.XCUTION, record.withBeaten(person, true));
        float before = data.maxReiryoku();
        SoulLogic.grow(data, before * BleachConfig.get(BleachConfig.XCUTION_VICTORY_SHARE));
        soul.sendSystemMessage(Component.translatable(WORDS + "grown", Math.max(1, Math.round(data.maxReiryoku() - before))).withStyle(ChatFormatting.GOLD));
        if (soul instanceof ServerPlayer player) {
            ShareEvents.heed(player, data);
            if (FullbringLogic.isAwakened(data) && !FullbringLogic.isComplete(data)) {
                int points = BleachConfig.get(BleachConfig.XCUTION_VICTORY_MASTERY);
                player.sendSystemMessage(Component.translatable(WORDS + "closer").withStyle(ChatFormatting.AQUA));
                FullbringEvents.train(player, data, points);
            }
            BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.XCUTION_GAME);
            if (soul.getData(SoulAttachments.XCUTION).hasBeatenTheFive()) {
                BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.XCUTION_FIVE);
            }
            if (person == Person.TSUKISHIMA) {
                BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.XCUTION_TSUKISHIMA);
            }
            if (person == Person.GINJO) {
                BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.XCUTION_GINJO);
            }
        }
    }

    /** Shows this across a soul's screen for a moment. */
    public static void title(ServerPlayer soul, Component title, Component under) {
        title(soul, title, under, SENT_HOME_TICKS - 20);
    }

    /** The same, for so many ticks. */
    static void title(ServerPlayer soul, Component title, Component under, int ticks) {
        soul.connection.send(new ClientboundSetTitlesAnimationPacket(4, ticks, 10));
        soul.connection.send(new ClientboundSetSubtitleTextPacket(under));
        soul.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    // ---- Out ----

    /** Whether this soul is one the world keeps only while it plays: not an operator who looks round. */
    static boolean plays(Player soul) {
        return soul.isAlive() && !soul.isSpectator() && !soul.isCreative();
    }

    /** Each tick of a soul in the world: one that plays no more is let go in a moment, wherever it comes from. */
    static void tick(ServerPlayer soul) {
        if (!plays(soul) || Bout.of(soul) != null || Duel.of(soul) != null || WaveArena.of(soul) != null || Race.of(soul) != null || HideGame.of(soul) != null || Tournament.of(soul) != null) {
            LEAVING.remove(soul.getUUID());
            return;
        }
        long now = soul.level().getGameTime(), at = LEAVING.computeIfAbsent(soul.getUUID(), id -> now + SENT_HOME_TICKS);
        // A time from another world of this session, or from before the clock was set back, is none.
        if (now >= at || at > now + SENT_HOME_TICKS) {
            LEAVING.remove(soul.getUUID());
            leave(soul);
        }
    }

    /** Lets this soul out of the world, back to where it was taken from; whether it was in it. */
    public static boolean leave(ServerPlayer soul) {
        if (soul.level().dimension() != BleachWorlds.DIGITAL_SPACE) {
            return false;
        }
        Bout.end(soul, Bout.End.LEFT);
        Duel.lost(soul, true);
        WaveArena.leaves(soul);
        Race.leaves(soul);
        HideGame.leaves(soul);
        Tournament.leaves(soul);
        LEAVING.remove(soul.getUUID());
        if (Duel.isGuest(soul)) {
            // It has all it had before again once it is out, so nothing that lies there is to come with it.
            Duel.strip(soul);
            return TravelEvents.letBack(soul, soul.getData(SoulAttachments.TRAVEL).game()) && Duel.putBack(soul);
        }
        List<ItemStack> left = new ArrayList<>();
        for (Map.Entry<GameStage, Playing> on : List.copyOf(STAGES.entrySet())) {
            if (on.getValue().soul.equals(soul.getUUID())) {
                clear(on.getKey());
                left.addAll(gather(soul, on.getKey()));
            }
        }
        // One that left the session under its game comes back to a stage that knows nobody any more: what lies there is its own.
        for (GameStage stage : GameStage.values()) {
            if (!STAGES.containsKey(stage) && !stage.isPlayers() && stage.room().contains(soul.position())) {
                left.addAll(gather(soul, stage));
            }
        }
        Optional<GlobalPos> from = soul.getData(SoulAttachments.TRAVEL).game();
        boolean home = TravelEvents.letBack(soul, from);
        if (soul.getPersistentData().contains(CAME_WITH)) {
            soul.setHealth(Math.max(1.0F, soul.getPersistentData().getFloat(CAME_WITH)));
            soul.getPersistentData().remove(CAME_WITH);
        }
        left.forEach(soul.getInventory()::placeItemBackInInventory);
        return home;
    }

    /** All that lies about on the stage a soul has played on, with what it has thrown itself and could pick up: it takes that home. */
    private static List<ItemStack> gather(ServerPlayer soul, GameStage stage) {
        List<ItemStack> left = new ArrayList<>();
        for (Entity entity : soul.serverLevel().getEntities(soul, stage.room())) {
            ItemStack stack = entity instanceof ItemEntity item ? item.getItem() : entity instanceof AbstractArrow thrown && thrown.getOwner() == soul
                    && thrown.pickup == AbstractArrow.Pickup.ALLOWED ? thrown.getPickupItemStackOrigin() : ItemStack.EMPTY;
            if (!stack.isEmpty()) {
                left.add(stack.copy());
                entity.discard();
            }
        }
        return left;
    }

    /** Nobody dies in this world, whatever of: hunger, a poison it came with. It loses the game by that, and goes home. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer soul && soul.level().dimension() == BleachWorlds.DIGITAL_SPACE && plays(soul)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && soul.getHealth() - Math.max(0.0F, event.getNewDamage() - soul.getAbsorptionAmount()) < 1.0F) {
            event.setNewDamage(0.0F);
            Bout.end(soul, Bout.End.LOST);
            Duel.lost(soul, false);
            WaveArena.fell(soul);
        }
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        LEAVING.clear();
        STAGES.clear();
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer soul && soul.level().dimension() == BleachWorlds.DIGITAL_SPACE) {
            tick(soul);
        }
    }

    /** No ender pearl takes anybody into this world or out of it: it falls after the one who threw it has gone. */
    @SubscribeEvent
    static void onPearl(EntityTeleportEvent.EnderPearl event) {
        if (event.getPlayer().level() != event.getPearlEntity().level() && (event.getPlayer().level().dimension() == BleachWorlds.DIGITAL_SPACE
                || event.getPearlEntity().level().dimension() == BleachWorlds.DIGITAL_SPACE)) {
            event.setCanceled(true);
        }
    }

    /** A soul strikes a block of the stage it plays on: that may mean something to the one it plays against. */
    @SubscribeEvent
    static void onStrikeBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START && event.getEntity() instanceof ServerPlayer soul
                && soul.level().dimension() == BleachWorlds.DIGITAL_SPACE) {
            strikes(soul, event.getPos());
        }
    }

    /** The same, for the tests. */
    public static void strikes(ServerPlayer soul, BlockPos at) {
        for (Playing on : STAGES.values()) {
            if (on.foe instanceof XcutionMember foe && foe.fights(soul) && foe.style() != null) {
                foe.style().touched(soul.serverLevel(), at);
                return;
            }
        }
    }

    // ---- The rules of the world ----

    /** Whether this block is of his world, where only one who builds in creative mode changes any. */
    private static boolean fixed(LevelAccessor level, @Nullable Player by) {
        return level instanceof Level here && here.dimension() == BleachWorlds.DIGITAL_SPACE && (by == null || !by.isCreative());
    }

    /** Nor does a Hollow's Cero, or whoever fell through the hole would be under the floor. */
    @SubscribeEvent
    static void onGrief(EntityMobGriefingEvent event) {
        if (fixed(event.getEntity().level(), event.getEntity() instanceof Player by ? by : null)) {
            event.setCanGrief(false);
        }
    }

    @SubscribeEvent
    static void onBreak(BlockEvent.BreakEvent event) {
        if (fixed(event.getLevel(), event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (fixed(event.getLevel(), event.getEntity() instanceof Player by ? by : null)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onUse(PlayerInteractEvent.RightClickItem event) {
        Item item = event.getItemStack().getItem();
        if ((item instanceof BucketItem || item instanceof BoatItem) && fixed(event.getLevel(), event.getEntity())) {
            event.setCanceled(true);
            if (item instanceof BoatItem) {
                notHere(event.getEntity());
            }
        }
    }

    private static void notHere(Player soul) {
        if (soul instanceof ServerPlayer) {
            soul.displayClientMessage(Component.translatable("message.bleach.picture.not_here"), true);
        }
    }

    /**
     * Nor does anybody put up there what would not come home with it. A block is refused before it is tried, and not only by
     * {@link #onPlace}: a client takes it off the stack as it puts it down and is not told when it is given back, so it looked lost.
     */
    @SubscribeEvent
    static void onHang(PlayerInteractEvent.RightClickBlock event) {
        Item item = event.getItemStack().getItem();
        boolean block = item instanceof BlockItem;
        if (!block && !(item instanceof PictureItem || item instanceof HangingEntityItem || item instanceof ArmorStandItem || item instanceof SledItem) || !fixed(event.getLevel(), event.getEntity())) {
            return;
        }
        if (block) {
            event.setUseItem(TriState.FALSE);
        } else {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
        // A carrot is a block as well, and is eaten there.
        if (!block || !event.getItemStack().has(DataComponents.FOOD)) {
            notHere(event.getEntity());
        }
    }

    @SubscribeEvent
    static void onBlast(ExplosionEvent.Detonate event) {
        if (fixed(event.getLevel(), null)) {
            event.getAffectedBlocks().clear();
        }
    }
}
