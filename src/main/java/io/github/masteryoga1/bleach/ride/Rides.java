package io.github.masteryoga1.bleach.ride;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.RideBeast;
import io.github.masteryoga1.bleach.entity.RideRay;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.MenosBody;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SpawnSpots;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The beasts players are friends with and ride. What one is lives in its friend's {@link RideRecord}, and where it was left;
 * its body ({@link RideBeast}) is never saved, and stands there again as its friend comes back, or runs up wherever that one
 * whistles. So none is ever lost: one that is hurt too much runs home and rests a while.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class Rides {
    /** How often a player's is looked at. */
    public static final int LOOK_TICKS = 10;
    /** For how long one that came back into the game is still put in its saddle, should there have been no room at first. */
    private static final int WAITS = 100;
    /** How near one must be to be climbed on at a whistle, and from how far it comes running; from farther off it turns up near its friend. */
    private static final double CLIMBS_FROM = 5.0, HEARS = 48.0;
    /** How near where it was left its friend must be for it to stand there again, and how far off it is let go of. */
    private static final double SEEN = 64.0, LEFT = 112.0;
    private static final int TICKS_PER_SECOND = 20;
    /** The body of each player's that is out. Only the server's own thread asks. */
    private static final Map<UUID, RideBeast> BODIES = new HashMap<>();
    /** When each player's key was last heeded, by the server's ticks, and how long the next press is not. */
    private static final Map<UUID, Integer> WHISTLED = new HashMap<>();
    private static final int DEAF_TICKS = 5;

    private Rides() {
    }

    public static boolean enabled() {
        return BleachConfig.get(BleachConfig.RIDES);
    }

    public static RideRecord record(ServerPlayer player) {
        return player.getData(SoulAttachments.RIDES);
    }

    private static void set(ServerPlayer player, RideRecord record) {
        player.setData(SoulAttachments.RIDES, record);
    }

    private static void change(ServerPlayer player, RideKind kind, UnaryOperator<Ride> change) {
        RideRecord record = record(player);
        Ride ride = record.ride(kind);
        if (ride != null) {
            set(player, record.with(kind, change.apply(ride)));
        }
    }

    public static EntityType<RideBeast> type(RideKind kind) {
        return ModEntities.RIDES.get(kind).get();
    }

    /** The body of this player's that is out, or null. */
    @Nullable
    public static RideBeast bodyOf(ServerPlayer player) {
        RideBeast body = BODIES.get(player.getUUID());
        return body == null || body.isRemoved() ? null : body;
    }

    /** Whether this player sits on its own beast. */
    public static boolean rides(ServerPlayer player) {
        return player.getVehicle() instanceof RideBeast beast && beast == bodyOf(player);
    }

    /** Whether a beast can be with this player now: not on a stage of Yukio's, in a duel or in the Dangai, and not with a giant, which none can bear. */
    public static boolean mayBeWith(ServerPlayer player) {
        return enabled() && player.isAlive() && !player.isSpectator() && !Duel.isGuest(player) && !MenosBody.isGiant(player)
                && player.level().dimension() != BleachWorlds.DANGAI && player.level().dimension() != BleachWorlds.DIGITAL_SPACE;
    }

    /** The ticks one that is hurt too much rests. */
    private static long rest() {
        return BleachConfig.get(BleachConfig.RIDE_REST) * (long) TICKS_PER_SECOND;
    }

    /** For how many seconds yet this one of a player's rests at home. */
    static int restsFor(ServerPlayer player, Ride ride) {
        return (int) ((ride.rests(player.level().getGameTime(), rest()) + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND);
    }

    // ---- Making friends ----

    /** Makes this player a friend of this kind, in this body if there is one; what was out goes home. Returns false if it has one of the kind already. */
    public static boolean befriend(ServerPlayer player, RideKind kind, @Nullable RideBeast body) {
        RideRecord record = record(player);
        if (record.has(kind)) {
            return false;
        }
        Ride ride = Ride.fresh(kind.names().get(player.getRandom().nextInt(kind.names().size())));
        dismiss(player);
        set(player, record.with(kind, ride).withOut(body == null ? null : kind, body == null ? null : spot(body)));
        if (body != null) {
            body.befriend(player);
            body.show(ride);
            BODIES.put(player.getUUID(), body);
        }
        player.sendSystemMessage(words("friends", kind.title().copy().withStyle(ChatFormatting.WHITE), called(ride)).withStyle(ChatFormatting.GREEN));
        player.sendSystemMessage(kind.help().copy().withStyle(ChatFormatting.GRAY));
        player.sendSystemMessage(words("first", Component.keybind("key.bleach.ride").withStyle(ChatFormatting.YELLOW), called(ride)).withStyle(ChatFormatting.GRAY));
        honour(player);
        return true;
    }

    /** Gives a player the advancements that its friends are worth; also those it made before there were any. */
    private static void honour(ServerPlayer player) {
        List<RideKind> kinds = record(player).kinds();
        if (!kinds.isEmpty()) {
            Milestones.grant(player, Milestones.RIDE);
        }
        if (kinds.size() == RideKind.values().length) {
            Milestones.grant(player, Milestones.RIDE_ALL);
        }
        if (kinds.stream().anyMatch(kind -> record(player).ride(kind).hearts() == Ride.MOST_HEARTS)) {
            Milestones.grant(player, Milestones.RIDE_BEST);
        }
    }

    /** Ends a friendship: only for operators, and the tests. */
    public static boolean forget(ServerPlayer player, RideKind kind) {
        RideRecord record = record(player);
        if (!record.has(kind)) {
            return false;
        }
        if (record.company() == kind) {
            dismiss(player);
            record = record.withOut(null, null);
        }
        set(player, record.without(kind));
        return true;
    }

    /** Makes this one so fond of its friend, and rested, without a word about it; for operators, and the tests. */
    public static boolean setHearts(ServerPlayer player, RideKind kind, int hearts) {
        boolean has = record(player).has(kind);
        change(player, kind, ride -> ride.withBond(Ride.bondOf(hearts)).withRest(0L).withWounds(0L, 0));
        refresh(player);
        return has;
    }

    // ---- Whistling for it ----

    /** This player's game says that it pressed the key. */
    public static void pressed(ServerPlayer player) {
        int now = player.server.getTickCount();
        Integer last = WHISTLED.get(player.getUUID());
        if (last == null || now - last >= DEAF_TICKS) {
            WHISTLED.put(player.getUUID(), now);
            whistle(player);
        }
    }

    /** This player whistles: the one that is out, or the first it has, comes; one that stands beside it lets it climb on. */
    public static void whistle(ServerPlayer player) {
        RideRecord record = record(player);
        RideKind kind = record.company() != null ? record.company() : record.kinds().stream().findFirst().orElse(null);
        if (rides(player)) {
            say(player, words("sneak", Component.keybind("key.sneak")));
            return;
        }
        Component not = !enabled() ? words("off") : kind == null ? words("none") : call(player, kind);
        if (not != null) {
            say(player, not);
        }
    }

    /** Whistles for this one. Returns why it does not come, or null. */
    @Nullable
    public static Component call(ServerPlayer player, RideKind kind) {
        if (!enabled()) {
            return words("off");
        }
        RideRecord record = record(player);
        Ride ride = record.ride(kind);
        if (ride == null) {
            return words("none.kind", kind.title(), kind.home());
        }
        int rests = restsFor(player, ride);
        if (rests > 0) {
            return words("rests", called(ride), rests);
        }
        if (!mayBeWith(player) || !kind.goesTo(player.level())) {
            return words(MenosBody.isGiant(player) ? "too_big" : "not_here", called(ride));
        }
        RideBeast body = bodyOf(player);
        if (rides(player) && body.kind() == kind) {
            return null;
        }
        boolean out = body != null && body.kind() == kind && body.level() == player.level();
        if (out && body.distanceToSqr(player) < CLIMBS_FROM * CLIMBS_FROM && !player.isPassenger() && player.startRiding(body)) {
            return null;
        }
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), ModSounds.RIDE_WHISTLE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        if (!out || body.distanceToSqr(player) > HEARS * HEARS) {
            Vec3 place = SpawnSpots.floorNear(player.serverLevel(), player, type(kind), 8.0, 14.0, 24, 6);
            place = place != null ? place : SpawnSpots.floorNear(player.serverLevel(), player, type(kind), 2.0, 8.0, 32, 4);
            if (place == null) {
                return words("no_room", called(ride));
            }
            body = setDown(player, kind, place, player.getYRot());
            if (body == null) {
                return words("no_room", called(ride));
            }
        }
        body.comes();
        say(player, words("comes", called(ride)));
        return null;
    }

    /** Sends home whichever is out. Returns why not, or null. */
    @Nullable
    public static Component sendHome(ServerPlayer player) {
        RideRecord record = record(player);
        RideKind kind = record.company();
        if (kind == null) {
            return words("none_out");
        }
        dismiss(player);
        set(player, record(player).withOut(null, null));
        say(player, words("goes", called(record.ride(kind))));
        return null;
    }

    /** This one has had enough, or fell out of the world: it is gone, and comes again at a whistle; once it has rested, if it is hurt. */
    public static void goesHome(RideBeast body, boolean hurt) {
        ServerPlayer friend = body.level() instanceof ServerLevel level && body.getOwnerUUID() != null ? level.getServer().getPlayerList().getPlayer(body.getOwnerUUID()) : null;
        if (friend == null || bodyOf(friend) != body) {
            body.leave();
            return;
        }
        dismiss(friend);
        set(friend, record(friend).withOut(null, null));
        Ride ride = record(friend).ride(body.kind());
        if (hurt && ride != null) {
            long until = friend.level().getGameTime() + rest();
            change(friend, body.kind(), tired -> tired.withRest(until).withWounds(0L, 0));
            friend.sendSystemMessage(words("hurt", called(ride), rest() / TICKS_PER_SECOND).withStyle(ChatFormatting.GOLD));
        }
    }

    /** Gives this one a name of the player's choosing. Returns why not, or null. */
    @Nullable
    public static Component rename(ServerPlayer player, RideKind kind, String name) {
        String clean = StringUtil.filterText(name).strip();
        if (!record(player).has(kind)) {
            return words("none.kind", kind.title(), kind.home());
        }
        if (clean.isEmpty()) {
            return words("no_name");
        }
        change(player, kind, ride -> ride.withName(clean));
        refresh(player);
        say(player, words("named", called(record(player).ride(kind))));
        return null;
    }

    /** Sets its body down here, in place of any that is out. */
    @Nullable
    private static RideBeast setDown(ServerPlayer player, RideKind kind, Vec3 place, float yaw) {
        dismiss(player);
        RideBeast body = RideBeast.of(player, kind, place, yaw);
        if (body == null) {
            return null;
        }
        BODIES.put(player.getUUID(), body);
        Ride ride = record(player).ride(kind);
        body.show(ride);
        body.setHealth(Math.max(1.0F, body.getMaxHealth() - ride.wounds(player.level().getGameTime())));
        set(player, record(player).withOut(kind, spot(body)));
        return body;
    }

    private static GlobalPos spot(RideBeast body) {
        return GlobalPos.of(body.level().dimension(), body.blockPosition());
    }

    private static void dismiss(ServerPlayer player) {
        RideBeast body = BODIES.remove(player.getUUID());
        if (body != null && !body.isRemoved()) {
            ridden(player, body);
            // What it was hurt heals at home too, and no faster.
            int wounds = Mth.ceil(body.getMaxHealth() - body.getHealth());
            change(player, body.kind(), ride -> ride.withWounds(player.level().getGameTime(), wounds));
            body.leave();
        }
    }

    /** Lets this player down and sends its beast away for now; it is where it was left again later. For before all that one has is noted down. */
    public static void putAway(ServerPlayer player) {
        dismiss(player);
        if (record(player).riding()) {
            set(player, record(player).withRiding(false));
        }
    }

    private static void refresh(ServerPlayer player) {
        RideBeast body = bodyOf(player);
        Ride ride = body == null ? null : record(player).ride(body.kind());
        if (ride != null) {
            body.show(ride);
        }
    }

    // ---- At hand ----

    /** This player clicks on a beast that is somebody's: its own, or a friend's, behind whom it may sit. */
    public static void touched(ServerPlayer player, RideBeast body) {
        ItemStack held = player.getMainHandItem();
        if (!enabled()) {
            return;
        }
        if (body != bodyOf(player)) {
            if (body.getControllingPassenger() == null || !player.startRiding(body)) {
                say(player, words(body.getControllingPassenger() == null ? "not_yours" : "full", body.getName()));
            }
            return;
        }
        RideKind kind = body.kind();
        if (kind.eats(held) && body.getHealth() < body.getMaxHealth()) {
            body.eat(held);
            held.consume(1, player);
        } else if (held.getItem() instanceof DyeItem dye) {
            change(player, kind, ride -> ride.withCloth(dye.getDyeColor().getTextureDiffuseColor() & 0xFFFFFF));
            refresh(player);
            held.consume(1, player);
            body.beGlad();
        } else if (held.is(Items.NAME_TAG) && held.has(DataComponents.CUSTOM_NAME)) {
            if (rename(player, kind, held.getHoverName().getString()) == null) {
                held.consume(1, player);
            }
        } else if (player.isShiftKeyDown()) {
            body.beGlad();
        } else {
            player.startRiding(body);
        }
    }

    // ---- As time goes by ----

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer) && player.tickCount % LOOK_TICKS == 0
                && player.hasData(SoulAttachments.RIDES)) {
            look(player);
        }
    }

    /** Sees to it that the one that is out stands where it was left while its friend is near, and notes down where that is. */
    public static void look(ServerPlayer player) {
        RideRecord record = record(player);
        RideKind kind = record.company();
        RideBeast body = bodyOf(player);
        if (kind == null || !mayBeWith(player) || !kind.goesTo(player.level())) {
            putAway(player);
            return;
        }
        if (body != null && (body.kind() != kind || body.level() != player.level() || body.distanceToSqr(player) > LEFT * LEFT)) {
            // Its friend was taken elsewhere, and is not to find itself in the saddle there.
            putAway(player);
            record = record(player);
            body = null;
        }
        if (body == null) {
            comesBack(player, record, kind);
            return;
        }
        ridden(player, body);
        boolean sits = player.getVehicle() == body;
        GlobalPos spot = spot(body);
        if (!record.spot().equals(Optional.of(spot)) || record.riding() != sits) {
            set(player, record(player).withOut(kind, spot).withRiding(sits));
        }
    }

    /** It is where it was left again, if its friend is near enough to see it; or under that one, if it sat on it as it left the game. */
    private static void comesBack(ServerPlayer player, RideRecord record, RideKind kind) {
        ServerLevel level = player.serverLevel();
        if (record.riding()) {
            set(player, record.withRiding(false));
            if (player.isPassenger()) {
                return;
            }
            Vec3 under = player.position().add(0.0, player.getAttachments().get(EntityAttachment.VEHICLE, 0, 0.0F).y - kind.seatHigh() + 0.01, 0.0);
            Vec3 place = level.noCollision(type(kind).getSpawnAABB(under.x, under.y, under.z)) ? under : SpawnSpots.floorNear(level, player, type(kind), 0.0, 3.0, 16, 3);
            RideBeast body = place == null ? null : setDown(player, kind, place, player.getYRot());
            if (body != null) {
                player.startRiding(body, true);
            } else if (player.tickCount < WAITS) {
                // The land about one that has just come is not all there yet.
                set(player, record);
            }
            return;
        }
        GlobalPos spot = record.spot().orElse(null);
        if (spot == null || spot.dimension() != level.dimension() || !spot.pos().closerToCenterThan(player.position(), SEEN) || !level.isPositionEntityTicking(spot.pos())) {
            return;
        }
        Vec3 place = Vec3.atBottomCenterOf(spot.pos());
        for (int up = 0; up <= 3; up++) {
            if (level.noCollision(type(kind).getSpawnAABB(place.x, place.y + up, place.z))) {
                setDown(player, kind, place.add(0.0, up, 0.0), level.getRandom().nextFloat() * 360.0F);
                return;
            }
        }
        // Somebody has built there: it stands nearer its friend.
        Vec3 near = SpawnSpots.floorNear(level, player, type(kind), 3.0, 12.0, 16, 4);
        if (near != null) {
            setDown(player, kind, near, player.getYRot());
        }
    }

    /** It grows as fond of its friend as they have gone together since this was last looked at. */
    private static void ridden(ServerPlayer player, RideBeast body) {
        int blocks = body.takeRidden();
        if (blocks > 0) {
            grow(player, body.kind(), blocks);
        }
    }

    /** It grows fonder of its friend by this much; the friend is told of each new heart. */
    public static void grow(ServerPlayer player, RideKind kind, int by) {
        Ride before = record(player).ride(kind);
        if (before == null) {
            return;
        }
        int bond = (int) Math.min(Ride.bondOf(Ride.MOST_HEARTS), (long) before.bond() + by);
        if (bond <= before.bond()) {
            return;
        }
        change(player, kind, ride -> ride.withBond(bond));
        int hearts = record(player).ride(kind).hearts();
        if (hearts == before.hearts()) {
            return;
        }
        refresh(player);
        player.sendSystemMessage(words(hearts == Ride.MOST_HEARTS ? "hearts.most" : "hearts", called(before), hearts(hearts)).withStyle(ChatFormatting.GREEN));
        honour(player);
        RideBeast body = bodyOf(player);
        if (body != null && body.kind() == kind) {
            body.beGlad();
        }
    }

    /** A fight frightens one that flies, whoever strikes. */
    @SubscribeEvent
    static void onHurt(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() != null && event.getSource().getEntity() != event.getEntity()) {
            for (Entity one : new Entity[] {event.getEntity(), event.getSource().getEntity()}) {
                if (one.getVehicle() instanceof RideRay ray) {
                    ray.frighten();
                }
            }
        }
    }

    /** Under a low roof the head of one that rides is in the blocks for a moment: that hurts nobody. */
    @SubscribeEvent
    static void onIncomingHurt(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypes.IN_WALL) && event.getEntity().getVehicle() instanceof RideBeast) {
            event.setCanceled(true);
        }
    }

    /** Whoever left the game in the saddle sits there again at once: one left in the air would fall before it is next looked at. After all that puts somebody elsewhere as it comes. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(SoulAttachments.RIDES)) {
            honour(player);
            if (record(player).riding()) {
                look(player);
            }
        }
    }

    @SubscribeEvent
    static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            leaves(player);
        }
    }

    /** Whoever got off, or was taken out of the saddle, is not put back in it, also if its beast is gone before it is next looked at. */
    public static void gotOff(ServerPlayer player, RideBeast body) {
        if (bodyOf(player) == body && record(player).riding()) {
            set(player, record(player).withRiding(false));
        }
    }

    /** One that leaves the game on its beast sits on it again when it comes back. */
    public static void leaves(ServerPlayer player) {
        RideBeast body = bodyOf(player);
        if (body != null) {
            boolean sits = player.isAlive() && player.getVehicle() == body;
            Vec3 saddle = player.position();
            player.stopRiding();
            set(player, record(player).withOut(body.kind(), spot(body)).withRiding(sits));
            if (sits) {
                // Saved where it sat, not where it gets off, its beast stands under it again on the very spot.
                player.setPos(saddle);
            }
        }
        dismiss(player);
        WHISTLED.remove(player.getUUID());
    }

    /** A stopping server saves the players without a word of their leaving. */
    @SubscribeEvent
    static void onServerStopping(ServerStoppingEvent event) {
        event.getServer().getPlayerList().getPlayers().forEach(Rides::leaves);
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        BODIES.clear();
        WHISTLED.clear();
    }

    // ---- Words ----

    public static MutableComponent words(String key, Object... with) {
        return Component.translatable("message.bleach.ride." + key, with);
    }

    public static Component called(Ride ride) {
        return Component.literal(ride.name()).withStyle(ChatFormatting.AQUA);
    }

    /** So many full hearts, and the rest empty. */
    public static Component hearts(int many) {
        return Component.literal("❤".repeat(many)).withStyle(ChatFormatting.RED)
                .append(Component.literal("❤".repeat(Math.max(0, Ride.MOST_HEARTS - many))).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** A line over the hotbar. */
    public static void say(ServerPlayer player, Component line) {
        player.displayClientMessage(line, true);
    }
}
