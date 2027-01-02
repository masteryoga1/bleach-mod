package io.github.masteryoga1.bleach.snow;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import io.github.masteryoga1.bleach.soul.Duel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What this world remembers of its snow days: since when it snows, the day it last began to, and whose things a snowman wore that is no
 * more, until each is back with its owner. A world of an older build has had none.
 */
public final class SnowMark extends SavedData {
    private static final String NAME = "bleach_snow", BEGAN = "Began", LAST = "Last", OWED = "Owed", OWNER = "Owner", THINGS = "Things", RIDES = "Rides", NAME_OF = "Name", TOOK = "Took", WINS = "Wins", MANY = "Many", DAY = "Day";
    private static final SavedData.Factory<SnowMark> FACTORY = new SavedData.Factory<>(SnowMark::new, SnowMark::load, null);
    /** Never, for a time and for a day. */
    static final long NEVER = Long.MIN_VALUE;

    private long began = NEVER, last = NEVER;
    private final Map<UUID, List<ItemStack>> owed = new HashMap<>();
    private final Map<UUID, Ride> rides = new HashMap<>();

    private final Map<UUID, Won> won = new HashMap<>();

    /** How many snowball fights somebody has won, and the snow day on which the last of them was. */
    private record Won(String name, int many, long day) {
    }

    /** The fastest way down the hill of somebody of this name, in ticks. */
    public record Ride(String name, int took) {
    }

    public static SnowMark get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /** As saved. Public for tests. */
    public static SnowMark load(CompoundTag tag, HolderLookup.Provider registries) {
        SnowMark mark = new SnowMark();
        mark.began = tag.contains(BEGAN) ? tag.getLong(BEGAN) : NEVER;
        mark.last = tag.contains(LAST) ? tag.getLong(LAST) : NEVER;
        for (Tag each : tag.getList(RIDES, Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) each;
            mark.rides.put(one.getUUID(OWNER), new Ride(one.getString(NAME_OF), one.getInt(TOOK)));
        }
        for (Tag each : tag.getList(WINS, Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) each;
            mark.won.put(one.getUUID(OWNER), new Won(one.getString(NAME_OF), one.getInt(MANY), one.getLong(DAY)));
        }
        for (Tag each : tag.getList(OWED, Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) each;
            for (Tag thing : one.getList(THINGS, Tag.TAG_COMPOUND)) {
                ItemStack.parse(registries, thing).ifPresent(stack -> mark.owed.computeIfAbsent(one.getUUID(OWNER), owner -> new ArrayList<>()).add(stack));
            }
        }
        return mark;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (began != NEVER) {
            tag.putLong(BEGAN, began);
        }
        if (last != NEVER) {
            tag.putLong(LAST, last);
        }
        if (!rides.isEmpty()) {
            ListTag all = new ListTag();
            rides.forEach((rider, ride) -> {
                CompoundTag one = new CompoundTag();
                one.putUUID(OWNER, rider);
                one.putString(NAME_OF, ride.name());
                one.putInt(TOOK, ride.took());
                all.add(one);
            });
            tag.put(RIDES, all);
        }
        if (!won.isEmpty()) {
            ListTag all = new ListTag();
            won.forEach((winner, wins) -> {
                CompoundTag one = new CompoundTag();
                one.putUUID(OWNER, winner);
                one.putString(NAME_OF, wins.name());
                one.putInt(MANY, wins.many());
                one.putLong(DAY, wins.day());
                all.add(one);
            });
            tag.put(WINS, all);
        }
        if (!owed.isEmpty()) {
            ListTag all = new ListTag();
            owed.forEach((owner, stacks) -> {
                ListTag things = new ListTag();
                stacks.forEach(stack -> things.add(stack.save(registries)));
                CompoundTag one = new CompoundTag();
                one.putUUID(OWNER, owner);
                one.put(THINGS, things);
                all.add(one);
            });
            tag.put(OWED, all);
        }
        return tag;
    }

    public boolean on() {
        return began != NEVER;
    }

    /** The world's time at which it began to snow. */
    public long began() {
        return began;
    }

    /** The day on which it last began to. */
    public long last() {
        return last;
    }

    public void begin(long at, long day) {
        began = at;
        last = day;
        setDirty();
    }

    public void end() {
        began = NEVER;
        setDirty();
    }

    // ---- Down the hill ----

    /** This player has come down the hill in so many ticks: what its best was before that, or -1. */
    public int rode(ServerPlayer rider, int took) {
        Ride before = rides.get(rider.getUUID());
        if (before == null || took < before.took()) {
            rides.put(rider.getUUID(), new Ride(rider.getScoreboardName(), took));
            setDirty();
        }
        return before == null ? -1 : before.took();
    }

    /** The best of everybody, the fastest first. */
    public List<Ride> rides() {
        return rides.values().stream().sorted(Comparator.comparingInt(Ride::took)).toList();
    }

    /** This player's best time down the hill, or 0. */
    public int best(ServerPlayer rider) {
        Ride ride = rides.get(rider.getUUID());
        return ride == null ? 0 : ride.took();
    }

    /** So many of the best times down the hill, for the page of whoever this is. */
    List<SnowPage.Line> fastest(int many, UUID own) {
        return rides.entrySet().stream().sorted(Comparator.comparingInt(ride -> ride.getValue().took())).limit(many).map(ride -> new SnowPage.Line(ride.getValue().name(), ride.getValue().took(), ride.getKey().equals(own))).toList();
    }

    // ---- Snowball fights ----

    /** So many of those who have won most, for the page of whoever this is. */
    List<SnowPage.Line> winners(int many, UUID own) {
        return won.entrySet().stream().sorted(Comparator.comparingInt(wins -> -wins.getValue().many())).limit(many).map(wins -> new SnowPage.Line(wins.getValue().name(), wins.getValue().many(), wins.getKey().equals(own))).toList();
    }

    /** This player has won one: whether it is the first on this snow day. */
    public boolean wins(ServerPlayer winner) {
        Won before = won.get(winner.getUUID());
        won.put(winner.getUUID(), new Won(winner.getScoreboardName(), before == null ? 1 : before.many() + 1, last));
        setDirty();
        return before == null || before.day() != last;
    }

    /** How many this player has won. */
    public int won(ServerPlayer player) {
        Won wins = won.get(player.getUUID());
        return wins == null ? 0 : wins.many();
    }

    // ---- What snowmen wore ----

    /** This is to go back to that player, as soon as there is a way. */
    public void owe(UUID owner, ItemStack stack) {
        owed.computeIfAbsent(owner, one -> new ArrayList<>()).add(stack.copy());
        setDirty();
    }

    /** How many things this player still gets. For tests. */
    public int owes(UUID owner) {
        return owed.getOrDefault(owner, List.of()).size();
    }

    /** Gives all who are here what is theirs: nobody who is dead, or whose bag is not its own just now. Public for tests. */
    public void deliver(MinecraftServer server) {
        if (owed.isEmpty()) {
            return;
        }
        for (UUID owner : List.copyOf(owed.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(owner);
            if (player != null && player.isAlive() && !player.isSpectator() && !Duel.isGuest(player)) {
                List<ItemStack> stacks = owed.remove(owner);
                setDirty();
                stacks.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                player.sendSystemMessage(Component.translatable("message.bleach.snowman.back").withStyle(ChatFormatting.AQUA));
            }
        }
    }

    /** It never snowed. For tests. */
    public void forget() {
        began = last = NEVER;
        rides.clear();
        won.clear();
        setDirty();
    }
}
