package io.github.masteryoga1.bleach.hunt;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.command.TreasureCommand;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HuntMark;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.HuntPay;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.squad.SquadStars;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * The treasure hunts that go on in this world, kept in the Overworld's saved data: three notes with clues, each found where the one
 * before says, and a treasure to dig up at the last. Nothing of it is ever built or buried: what is to be found is a {@link HuntMark}
 * that stands there while one of those who hunt is near, and is seen by them alone. So the land, however old, stays as it is.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class Hunts extends SavedData {
    public static final String NAME = "bleach_hunts";
    private static final String WORDS = "message.bleach.hunt.";
    private static final int TICKS = 5, SECOND_TICKS = 20;
    /** How near one has to be for what is hidden to stand there, and how far off all are before it is gone again. */
    private static final double NEAR = 48.0, GONE = 72.0;
    /** From how near it is heard. */
    private static final double HEARD = 20.0;
    /** How long an opened chest waits for the others; then they have what is theirs wherever they are. */
    private static final int WAITS_TICKS = 5 * 60 * SECOND_TICKS;
    /** How far a clue leads: in the town, in Seireitei, and over land; and how near by it may be where there is no land further off. */
    private static final int[] TOWN_LEG = {25, 120}, SOCIETY_LEG = {60, 420}, LAND_LEG = {50, 110};
    private static final int SHORTEST = 24, TRIES = 160;
    /** How much higher or lower a clue over land may lead, and how uneven it may be about what is hidden, a step off and four. */
    private static final int STEEP = 24, STEP = 1, SLOPE = 5;
    /** How far under it what somebody built may be hollow for it to be the roof of something. */
    private static final int STOREY = 7;
    /** How far what is hidden at a place may stand from where it should, where that is built over. */
    private static final int ASIDE = 8, UP_AND_DOWN = 4;
    /** How soon one may dig again, and how long the chest is only looked at: a button held down would open it before anybody has seen it. */
    private static final int DIG_TICKS = 4, LOOK_TICKS = 25, POINTS = 30;
    /** From how near the map in hand finds what is hidden. */
    private static final double REACH = 3.5;
    /** How long friends are left alone once they have been asked along. */
    private static final int ASK_AGAIN_TICKS = 15 * SECOND_TICKS;
    /** From how far off the way one should go is told; nearer by it is another with each step. */
    private static final double WAY_FROM = 8.0;

    private final List<Hunt> hunts = new ArrayList<>();
    /** When each last asked its friends along. */
    private final Map<UUID, Long> asked = new HashMap<>();

    public static Hunts get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Hunts::new, Hunts::load, null), NAME);
    }

    // ---- Who is in one ----

    /** The hunt this player is in, or null: one whose treasure it has had is over for it. */
    @Nullable
    public static Hunt of(ServerPlayer player) {
        return get(player.server).hunt(player.getUUID());
    }

    @Nullable
    private Hunt hunt(UUID soul) {
        return hunts.stream().filter(hunt -> hunt.has(soul) && !hunt.paid.contains(soul)).findFirst().orElse(null);
    }

    /** The hunts others may still come to. */
    public static List<Hunt> open(MinecraftServer server) {
        return get(server).hunts.stream().filter(Hunt::open).toList();
    }

    public static HuntRecord record(Player player) {
        return player.getData(SoulAttachments.HUNTS);
    }

    // ---- Beginning one ----

    /** Why this player can begin no hunt right where it is, in words, or null when it can. */
    @Nullable
    public static Component refusal(ServerPlayer player) {
        HuntLand land = HuntLand.at(player);
        String not = !BleachConfig.get(BleachConfig.HUNTS) ? "off" : of(player) != null ? "already" : busy(player) ? "busy" : land == null ? "nowhere" : land.hindrance(player);
        return not == null ? null : words("not." + not);
    }

    /** Whether it is in the middle of what it can't hunt in: a duel and the like, whose end takes its map away again, or only looking on. */
    private static boolean busy(ServerPlayer player) {
        return player.isSpectator() || !player.isAlive() || Duel.isGuest(player);
    }

    /** Begins a hunt for this player in the land it is in, and calls its friends to it or not; why it can't, or null. */
    @Nullable
    public static Component begin(ServerPlayer player, boolean friends) {
        Hunts all = get(player.server);
        HuntLand land = HuntLand.at(player);
        Component not = refusal(player);
        if (not != null || land == null) {
            return not;
        }
        HuntStop first = next(player.serverLevel(), land, player.blockPosition(), List.of(), land.riddles(player.blockPosition()), player.getRandom());
        if (first == null) {
            return words("not.land");
        }
        Hunt hunt = begin(player, land, first);
        giveMap(player);
        player.sendSystemMessage(words("begun", land.title()).withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(words("how").withStyle(ChatFormatting.GRAY));
        if (!big(player)) {
            player.sendSystemMessage(words("small.soon", BleachConfig.get(BleachConfig.HUNTS_A_DAY)).withStyle(ChatFormatting.GRAY));
        }
        all.readOut(hunt, player);
        sound(player, SoundEvents.BOOK_PAGE_TURN, 1.0F);
        Component alone = friends ? call(player) : null;
        if (alone != null) {
            player.sendSystemMessage(alone.copy().withStyle(ChatFormatting.GRAY));
        }
        return null;
    }

    /** Begins one that leads here first. Public for tests. */
    public static Hunt begin(ServerPlayer player, HuntLand land, HuntStop first) {
        Hunts all = get(player.server);
        Hunt hunt = new Hunt(land, first);
        hunt.members.put(player.getUUID(), player.getGameProfile().getName());
        all.hunts.add(hunt);
        all.setDirty();
        return hunt;
    }

    /** Tells this one's friends of its hunt, or everybody where it has none, and lets them come to it; why not, or null. */
    @Nullable
    public static Component call(ServerPlayer player) {
        Hunts all = get(player.server);
        Hunt hunt = all.hunt(player.getUUID());
        if (hunt == null || hunt.opened()) {
            return words("not.none");
        }
        List<ServerPlayer> friends = Friends.mates(player);
        List<ServerPlayer> asked = (friends.isEmpty() ? player.server.getPlayerList().getPlayers() : friends).stream().filter(each -> !hunt.has(each.getUUID())).toList();
        hunt.called = true;
        all.setDirty();
        long now = player.server.getTickCount();
        Long before = all.asked.put(player.getUUID(), now);
        if (before != null && now - before < ASK_AGAIN_TICKS) {
            all.asked.put(player.getUUID(), before);
            return words("not.asked");
        }
        for (ServerPlayer each : asked) {
            each.sendSystemMessage(words("calls", player.getDisplayName(), hunt.land.title()).withStyle(ChatFormatting.GOLD).append(" ").append(click("click.join", "join " + player.getGameProfile().getName())));
            sound(each, SoundEvents.NOTE_BLOCK_BELL.value(), 1.2F);
        }
        player.sendSystemMessage(words(asked.isEmpty() ? "nobody" : "called").withStyle(ChatFormatting.GRAY));
        return null;
    }

    /** Takes this player into the hunt that this other one is in; why not, or null. */
    @Nullable
    public static Component join(ServerPlayer player, ServerPlayer friend) {
        Hunts all = get(player.server);
        Hunt hunt = all.hunt(friend.getUUID());
        String not = !BleachConfig.get(BleachConfig.HUNTS) ? "off" : all.hunt(player.getUUID()) != null ? "already" : busy(player) ? "busy" : hunt == null || hunt.opened() ? "friend_none"
                : !hunt.called ? "friend_alone" : !hunt.open() ? "full" : null;
        if (not != null) {
            return words("not." + not, friend.getDisplayName());
        }
        each(player.server, hunt, each -> each.sendSystemMessage(words("joined", player.getDisplayName()).withStyle(ChatFormatting.AQUA)));
        hunt.members.put(player.getUUID(), player.getGameProfile().getName());
        all.changed(hunt);
        giveMap(player);
        player.sendSystemMessage(words("you_joined", friend.getDisplayName(), hunt.land.title()).withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(words("how").withStyle(ChatFormatting.GRAY));
        all.readOut(hunt, player);
        return null;
    }

    /** Takes this player out of the hunt it is in; whether it was in one. */
    public static boolean leave(ServerPlayer player) {
        Hunts all = get(player.server);
        Hunt hunt = all.hunt(player.getUUID());
        if (hunt == null) {
            return false;
        }
        all.drop(hunt, player.getUUID());
        BleachNetwork.sendHunt(player, null, null);
        each(player.server, hunt, each -> each.sendSystemMessage(words("left", player.getDisplayName()).withStyle(ChatFormatting.GRAY)));
        return true;
    }

    /** Ends the hunt for this player; why not, or null. */
    @Nullable
    public static Component stop(ServerPlayer player) {
        if (!leave(player)) {
            return words("not.none");
        }
        player.sendSystemMessage(words("stopped").withStyle(ChatFormatting.GRAY));
        return null;
    }

    /** Hands this player a map, unless it has one, and has it hold the one in its hotbar: only in hand does a map read the clue. */
    public static void giveMap(ServerPlayer player) {
        if (!player.getInventory().contains(stack -> stack.is(ModItems.TREASURE_MAP))) {
            ItemHandlerHelper.giveItemToPlayer(player, ModItems.TREASURE_MAP.toStack(), player.getInventory().selected);
        }
        for (int slot = 0; slot < Inventory.getSelectionSize() && !holds(player); slot++) {
            if (player.getInventory().getItem(slot).is(ModItems.TREASURE_MAP)) {
                player.getInventory().selected = slot;
                player.connection.send(new ClientboundSetCarriedItemPacket(slot));
            }
        }
    }

    // ---- Help ----

    /** Helps with the clue there is now: says what place it is, and asked again, where that is; why not, or null. */
    @Nullable
    public static Component help(ServerPlayer player) {
        Hunts all = get(player.server);
        Hunt hunt = all.hunt(player.getUUID());
        if (hunt == null || hunt.opened()) {
            return words("not.none");
        }
        if (hunt.help >= 2) {
            return words("not.helped");
        }
        hunt.help = hunt.stop().riddle() ? hunt.help + 1 : 2;
        hunt.helped = true;
        all.setDirty();
        if (hunt.help == 2 && hunt.mark != null) {
            hunt.mark.setGlowingTag(true);
        }
        each(player.server, hunt, each -> {
            if (each != player) {
                each.sendSystemMessage(words("asked", player.getDisplayName()).withStyle(ChatFormatting.GRAY));
            }
            each.sendSystemMessage((hunt.help == 2 ? words("arrow") : hunt.stop().answer()).withStyle(ChatFormatting.YELLOW));
            sound(each, SoundEvents.NOTE_BLOCK_BIT.value(), 1.4F);
        });
        return null;
    }

    /** What is to be read of it now: the clue, or that the chest waits. */
    static Component reads(Hunt hunt) {
        return hunt.opened() ? words("waits") : hunt.stop().clue(hunt.land);
    }

    static Optional<Component> hint(Hunt hunt) {
        return hunt.help == 0 ? Optional.empty() : Optional.of(hunt.stop().riddle() ? hunt.stop().answer() : words("arrow"));
    }

    /** Tells this player the clue there is now once more, in chat; whether it is in a hunt. */
    public static boolean read(ServerPlayer player) {
        Hunts all = get(player.server);
        Hunt hunt = all.hunt(player.getUUID());
        if (hunt != null) {
            all.readOut(hunt, player);
        }
        return hunt != null;
    }

    private void readOut(Hunt hunt, ServerPlayer player) {
        player.sendSystemMessage(hunt.opened() ? words("waits").withStyle(ChatFormatting.GOLD)
                : words("clue", hunt.clue(), Hunt.STOPS, hunt.stop().clue(hunt.land).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.YELLOW));
        if (hunt.last() && !hunt.opened()) {
            player.sendSystemMessage(words("last").withStyle(ChatFormatting.RED));
        }
    }

    // ---- Where the next one lies ----

    /** Where the next thing to find lies from here: at a place with a riddle that it has not led to yet, or so many steps some way; null where there is no land to lead over. Public for tests. */
    @Nullable
    public static HuntStop next(ServerLevel level, HuntLand land, BlockPos from, List<HuntStop> before, boolean riddles, RandomSource random) {
        return riddles ? place(level, land, from, before, random) : steps(level, land, from, before.isEmpty() ? -1 : before.getLast().way(), random);
    }

    @Nullable
    private static HuntStop place(ServerLevel level, HuntLand land, BlockPos from, List<HuntStop> before, RandomSource random) {
        Set<String> been = before.stream().map(HuntStop::place).collect(Collectors.toSet());
        int[] leg = land == HuntLand.TOWN ? TOWN_LEG : SOCIETY_LEG;
        List<HuntStop> all = HuntPlace.of(land).stream().filter(place -> !been.contains(place.key()) && place.at(level) != null).map(place -> new HuntStop(place.key(), place.at(level), 0, 0)).toList();
        List<HuntStop> good = all.stream().filter(stop -> Mth.square(leg[0]) <= flat(stop.at(), from) && flat(stop.at(), from) <= Mth.square(leg[1])).toList();
        return !good.isEmpty() ? good.get(random.nextInt(good.size())) : all.stream().min(Comparator.comparingDouble(stop -> flat(stop.at(), from))).orElse(null);
    }

    /** So many steps some way, over land that is there and can be walked; not straight back where it came from. */
    @Nullable
    private static HuntStop steps(ServerLevel level, HuntLand land, BlockPos from, int came, RandomSource random) {
        for (int i = 0; i < TRIES; i++) {
            int way = random.nextInt(8);
            // The longer it finds nothing, the nearer by it looks.
            int least = Math.max(SHORTEST, LAND_LEG[0] - i / 4), most = Math.max(least + 10, LAND_LEG[1] - i / 2);
            int far = Mth.nextInt(random, least, most) / 5 * 5;
            double turn = way * Math.PI / 4.0;
            int x = from.getX() + (int) Math.round(Math.sin(turn) * far), z = from.getZ() - (int) Math.round(Math.cos(turn) * far);
            if (came >= 0 && way == (came + 4) % 8 || !land.open(x, z)) {
                continue;
            }
            BlockPos at = ground(level, x, z, from.getY(), i < TRIES / 2);
            // The town has hunts of its own, and fences and roofs in the way of these.
            if (at != null && !(land == HuntLand.WILD && KarakuraTown.contains(level, at))) {
                return new HuntStop("", at, far, way);
            }
        }
        return null;
    }

    /** The open ground of this column, if it is held, firm, dry and even, and about as high as that, and if asked for with no grass or flowers that hide what lies there; or null. */
    @Nullable
    private static BlockPos ground(ServerLevel level, int x, int z, int about, boolean bare) {
        BlockPos at = top(level, x, z);
        if (at == null || Math.abs(at.getY() - about) > STEEP || !level.getWorldBorder().isWithinBounds(at) || !stands(level, at) || level.getBlockState(at.below()).is(BlockTags.LOGS) || roof(level, at)) {
            return null;
        }
        for (Direction way : Direction.Plane.HORIZONTAL) {
            BlockPos beside = top(level, x + way.getStepX(), z + way.getStepZ()), off = top(level, x + 4 * way.getStepX(), z + 4 * way.getStepZ());
            if (beside == null || off == null || Math.abs(beside.getY() - at.getY()) > STEP || Math.abs(off.getY() - at.getY()) > SLOPE) {
                return null;
            }
        }
        for (int i = 0; bare && i < 9; i++) {
            BlockPos beside = top(level, x - 1 + i % 3, z - 1 + i / 3);
            if (beside == null || !level.getBlockState(beside).isAir() && !level.getBlockState(beside).is(Blocks.SNOW)) {
                return null;
            }
        }
        return at;
    }

    /** Whether this is on top of a house, of a village or of a player's own, where nobody without wings comes up: it is no soil (nor the ice of a lake), and hollow under it. */
    private static boolean roof(ServerLevel level, BlockPos at) {
        BlockState under = level.getBlockState(at.below());
        if (under.is(BlockTags.DIRT) || under.is(BlockTags.SAND) || under.is(BlockTags.TERRACOTTA) || under.is(BlockTags.BASE_STONE_OVERWORLD) || under.is(Tags.Blocks.GRAVELS) || under.is(ModBlocks.WHITE_SAND) || under.is(BlockTags.ICE)) {
            return false;
        }
        for (int down = 2; down <= STOREY; down++) {
            if (level.getBlockState(at.below(down)).getCollisionShape(level, at.below(down)).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** What is over the highest block here that stops one, leaves left out; null where the land is not held. */
    @Nullable
    private static BlockPos top(ServerLevel level, int x, int z) {
        return level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null ? null : new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    /** Whether something can lie here, and somebody stand by it: firm ground, and dry room over it. */
    private static boolean stands(ServerLevel level, BlockPos at) {
        BlockState under = level.getBlockState(at.below());
        return under.isFaceSturdy(level, at.below(), Direction.UP) && !under.is(Blocks.MAGMA_BLOCK) && !under.is(Blocks.CACTUS) && free(level, at) && free(level, at.above());
    }

    private static boolean free(ServerLevel level, BlockPos at) {
        BlockState there = level.getBlockState(at);
        return there.getFluidState().isEmpty() && there.getCollisionShape(level, at).isEmpty() && !there.is(BlockTags.FIRE) && !there.is(BlockTags.PORTALS);
    }

    /** Where something hidden here can stand: here, or as near by as there is room, or else over the highest block. Public for tests. */
    public static BlockPos settle(ServerLevel level, BlockPos planned) {
        for (int out = 0; out <= ASIDE; out++) {
            BlockPos best = null;
            for (int dx = -out; dx <= out; dx++) {
                for (int dz = -out; dz <= out; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != out || level.getChunkSource().getChunkNow(planned.getX() + dx >> 4, planned.getZ() + dz >> 4) == null) {
                        continue;
                    }
                    for (int dy = -UP_AND_DOWN; dy <= UP_AND_DOWN; dy++) {
                        BlockPos at = planned.offset(dx, dy, dz);
                        if (stands(level, at) && (best == null || at.distSqr(planned) < best.distSqr(planned))) {
                            best = at;
                        }
                    }
                }
            }
            if (best != null) {
                return best;
            }
        }
        BlockPos top = top(level, planned.getX(), planned.getZ());
        return top == null ? planned : top;
    }

    // ---- As it goes on ----

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % TICKS == 0) {
            get(server).tick(server);
        }
    }

    private void tick(MinecraftServer server) {
        for (Hunt hunt : List.copyOf(hunts)) {
            ServerLevel level = BleachWorlds.level(server, hunt.land.world());
            if (level == null) {
                continue;
            }
            BlockPos at = hunt.stop().at();
            // Whoever has had its treasure still stands by the open chest, and looks at it.
            double nearest = hunt.members.keySet().stream().map(server.getPlayerList()::getPlayer).filter(each -> each != null && each.level() == level && each.isAlive() && !each.isSpectator())
                    .mapToDouble(each -> flat(each.blockPosition(), at)).min().orElse(Double.MAX_VALUE);
            if (hunt.opened() && Math.abs(level.getServer().overworld().getGameTime() - hunt.openedAt) > WAITS_TICKS) {
                end(server, hunt);
                continue;
            }
            stand(level, hunt, nearest);
            boolean second = server.getTickCount() % SECOND_TICKS == 0;
            players(server, hunt).filter(each -> holds(each)).forEach(each -> show(each, level, hunt, second));
        }
    }

    /** Whoever comes back has an empty screen: the map says all of it anew. */
    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            get(player.server).hunts.forEach(hunt -> hunt.told.remove(player.getUUID()));
        }
    }

    /** Has what is hidden stand there while one of them is near, and be gone when none is. */
    private void stand(ServerLevel level, Hunt hunt, double nearest) {
        boolean stood = hunt.mark != null && !hunt.mark.isRemoved();
        if (stood && (nearest > GONE * GONE || !free(level, hunt.mark.blockPosition()))) {
            hunt.mark.discard();
            stood = false;
        }
        BlockPos planned = hunt.stop().at();
        if (stood || nearest > NEAR * NEAR || !level.isPositionEntityTicking(planned)) {
            return;
        }
        BlockPos at = settle(level, planned);
        if (!at.equals(planned)) {
            HuntStop stop = hunt.stop();
            hunt.stops.set(hunt.stops.size() - 1, new HuntStop(stop.place(), at, stop.steps(), stop.way()));
            setDirty();
        }
        hunt.mark = HuntMark.of(level, hunt, at, floor(level, at));
        hunt.mark.setGlowingTag(hunt.help >= 2);
        level.addFreshEntity(hunt.mark);
    }

    /** How high the snow or the like lies here that something lies on. */
    private static double floor(ServerLevel level, BlockPos at) {
        double over = level.getBlockState(at).is(Blocks.SNOW) ? level.getBlockState(at).getShape(level, at).max(Direction.Axis.Y) : 0.0;
        return at.getY() + Math.max(0.0, over);
    }

    /** Lets the map of this one say how near it is, and lets it hear what is hidden, once a second. */
    private static void show(ServerPlayer player, ServerLevel level, Hunt hunt, boolean second) {
        UUID soul = player.getUUID();
        HuntView view;
        if (player.level() != level) {
            view = new HuntView(hunt.land, hunt.opened() ? Hunt.STOPS + 1 : hunt.clue(), words("elsewhere", hunt.land.title()), Optional.empty(), -1, -1, 0, Optional.empty());
        } else if (hunt.opened()) {
            view = new HuntView(hunt.land, Hunt.STOPS + 1, words("waits"), Optional.empty(), -1, HuntView.heat(Math.sqrt(flat(player.blockPosition(), hunt.stop().at()))), 0, Optional.of(hunt.stop().at()));
        } else {
            double far = Math.sqrt(flat(player.blockPosition(), hunt.stop().at()));
            if (second || !hunt.far.containsKey(soul)) {
                double before = hunt.far.getOrDefault(soul, far);
                hunt.trend.put(soul, far < before - 1.0 ? 1 : far > before + 1.0 ? -1 : 0);
                hunt.far.put(soul, far);
            }
            view = new HuntView(hunt.land, hunt.clue(), hunt.stop().clue(hunt.land), hint(hunt), hunt.stop().riddle() || far < WAY_FROM ? -1 : HuntStop.towards(player.blockPosition(), hunt.stop().at()), HuntView.heat(far), hunt.trend.getOrDefault(soul, 0),
                    hunt.help >= 2 ? Optional.of(hunt.stop().at()) : Optional.empty());
            if (second && far < HEARD && player.server.getTickCount() % (2 * SECOND_TICKS) == 0) {
                Vec3 at = Vec3.atCenterOf(hunt.stop().at());
                player.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_CHIME, SoundSource.PLAYERS, at.x, at.y, at.z, 1.0F, 1.9F - (float) (far / HEARD), player.getRandom().nextLong()));
            }
        }
        if (!view.equals(hunt.told.put(soul, view))) {
            BleachNetwork.sendHunt(player, view, null);
        }
    }

    private static boolean holds(ServerPlayer player) {
        return player.getMainHandItem().is(ModItems.TREASURE_MAP) || player.getOffhandItem().is(ModItems.TREASURE_MAP);
    }

    // ---- Finding it ----

    /** The map used right by what is hidden does as the hand does, so that nobody has to hit it just so; whether it was so near. */
    public static boolean reach(ServerPlayer player) {
        Hunt hunt = of(player);
        HuntMark mark = hunt == null ? null : hunt.mark();
        boolean near = mark != null && mark.level() == player.level() && mark.distanceToSqr(player) < REACH * REACH;
        if (near) {
            touch(player, mark);
        }
        return near;
    }

    /** A hand on what was hidden, or a blow: takes the note, digs, or opens the chest. */
    public static void touch(ServerPlayer player, HuntMark mark) {
        Hunts all = get(player.server);
        Hunt hunt = all.hunts.stream().filter(each -> each.mark == mark && each.has(player.getUUID())).findFirst().orElse(null);
        if (hunt == null || !player.isAlive() || player.isSpectator() || Duel.isGuest(player)) {
            return;
        }
        switch (hunt.kind()) {
            case NOTE -> all.note(player, hunt, mark);
            case CROSS -> all.dig(player, hunt, mark);
            case CHEST -> all.open(player, hunt, mark);
        }
    }

    private void note(ServerPlayer player, Hunt hunt, HuntMark mark) {
        ServerLevel level = player.serverLevel();
        HuntStop found = hunt.stop();
        HuntStop next = next(level, hunt.land, found.at(), hunt.stops, found.riddle(), level.random);
        // Where no land leads on, what is next lies close by, so that no hunt ever ends for want of it.
        hunt.stops.add(next != null ? next : new HuntStop("", settle(level, found.at().offset(Mth.nextInt(level.random, -6, 6), 0, 7)), 0, 0));
        hunt.help = 0;
        mark.discard();
        level.playSound(null, mark.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        sparks(hunt, level, mark.position().add(0.0, 0.8, 0.0), ParticleTypes.HAPPY_VILLAGER, 12, 0.3);
        each(player.server, hunt, each -> {
            each.sendSystemMessage((each == player ? words("found") : words("friend_found", player.getDisplayName())).withStyle(ChatFormatting.GREEN));
            readOut(hunt, each);
            sound(each, SoundEvents.PLAYER_LEVELUP, 1.6F);
        });
        changed(hunt);
    }

    private void dig(ServerPlayer player, Hunt hunt, HuntMark mark) {
        ServerLevel level = player.serverLevel();
        if (level.getGameTime() - hunt.dugAt < DIG_TICKS) {
            return;
        }
        hunt.dugAt = level.getGameTime();
        hunt.digs += player.getMainHandItem().is(ItemTags.SHOVELS) ? 2 : 1;
        setDirty();
        BlockState ground = level.getBlockState(mark.blockPosition().below());
        level.playSound(null, mark.blockPosition(), ground.getSoundType(level, mark.blockPosition().below(), player).getHitSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        sparks(hunt, level, mark.position().add(0.0, 0.2, 0.0), new BlockParticleOption(ParticleTypes.BLOCK, ground), 14, 0.35);
        mark.show(hunt);
        if (hunt.digs >= Hunt.DIGS) {
            // It comes up with its front to whoever dug it out.
            mark.setYRot(Direction.getNearest(player.getX() - mark.getX(), 0.0, player.getZ() - mark.getZ()).toYRot());
            level.playSound(null, mark.blockPosition(), SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1.0F, 1.2F);
            sparks(hunt, level, mark.position().add(0.0, 0.8, 0.0), ParticleTypes.HAPPY_VILLAGER, 16, 0.5);
            each(player.server, hunt, each -> each.displayClientMessage(words("dug").withStyle(ChatFormatting.GOLD), true));
        }
    }

    private void open(ServerPlayer player, Hunt hunt, HuntMark mark) {
        if (hunt.paid.contains(player.getUUID())) {
            player.displayClientMessage(words("emptied").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        if (level.getGameTime() - hunt.dugAt < LOOK_TICKS) {
            return;
        }
        boolean first = !hunt.opened();
        if (first) {
            hunt.openedAt = Math.max(1L, player.server.overworld().getGameTime());
            mark.show(hunt);
            level.playSound(null, mark.blockPosition(), SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        sparks(hunt, level, mark.position().add(0.0, 1.0, 0.0), ParticleTypes.END_ROD, 20, 0.3);
        treasure(player, hunt);
        if (first) {
            each(player.server, hunt, each -> each.sendSystemMessage(words("friend_opened", player.getDisplayName()).withStyle(ChatFormatting.GOLD)));
        }
        overIfAllPaid(hunt);
    }

    private static long today(ServerPlayer player) {
        return KidoLogic.lessonDay(player.level().getGameTime(), player.server.overworld().getDayTime());
    }

    /** Whether the next treasure this one digs up today has goods and pay in it, and not only a little treasure. */
    private static boolean big(ServerPlayer player) {
        int most = BleachConfig.get(BleachConfig.HUNTS_A_DAY);
        return most <= 0 || record(player).todayOn(today(player)) < most;
    }

    /** Gives this one what the treasure holds for it: what lies in the chest, a little treasure to keep, and its pay. */
    private void treasure(ServerPlayer player, Hunt hunt) {
        hunt.paid.add(player.getUUID());
        setDirty();
        HuntRecord record = record(player);
        List<Curio> here = hunt.land.curios(), fresh = here.stream().filter(curio -> !record.has(curio)).toList();
        Curio curio = (fresh.isEmpty() ? here : fresh).get(player.getRandom().nextInt(fresh.isEmpty() ? here.size() : fresh.size()));
        boolean big = big(player);
        player.setData(SoulAttachments.HUNTS, record.found(curio, !hunt.helped, today(player)));
        List<Component> gifts = new ArrayList<>();
        ItemStack kept = ModItems.CURIOS.get(curio).toStack();
        gifts.add(kept.getHoverName().copy().withStyle(ChatFormatting.LIGHT_PURPLE));
        ItemHandlerHelper.giveItemToPlayer(player, kept.copy());
        LootTable table = player.server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, BleachMod.id("hunt/" + hunt.land.getSerializedName())));
        LootParams about = new LootParams.Builder(player.serverLevel()).withParameter(LootContextParams.ORIGIN, player.position()).withOptionalParameter(LootContextParams.THIS_ENTITY, player).create(LootContextParamSets.CHEST);
        List<ItemStack> goods = new ArrayList<>();
        for (ItemStack each : big ? table.getRandomItems(about) : List.<ItemStack>of()) {
            goods.stream().filter(like -> ItemStack.isSameItemSameComponents(like, each)).findFirst().ifPresentOrElse(like -> like.grow(each.getCount()), () -> goods.add(each));
        }
        for (ItemStack each : goods) {
            gifts.add(Component.translatable("message.bleach.hunt.some", each.getCount(), each.getHoverName()));
            ItemHandlerHelper.giveItemToPlayer(player, each);
        }
        if (big) {
            gifts.addAll(HuntPay.pay(player, BleachConfig.get(BleachConfig.HUNT_PAY) + (hunt.helped ? 0 : BleachConfig.get(BleachConfig.HUNT_CLEVER_PAY)), POINTS, !hunt.helped));
        } else {
            player.giveExperiencePoints(POINTS / 3);
        }
        player.sendSystemMessage(words("treasure", ComponentUtils.formatList(gifts, Component.literal(", "))).withStyle(ChatFormatting.GOLD));
        if (!hunt.helped) {
            player.sendSystemMessage(words("clever").withStyle(ChatFormatting.AQUA));
        }
        if (!big) {
            player.sendSystemMessage(words("small", BleachConfig.get(BleachConfig.HUNTS_A_DAY)).withStyle(ChatFormatting.GRAY));
        }
        HuntRecord now = record(player);
        Milestones.grant(player, Milestones.HUNT);
        SquadStars.earn(player, 1);
        if (hunt.members.size() > 1) {
            Milestones.grant(player, Milestones.HUNT_FRIENDS);
        }
        if (!hunt.helped) {
            Milestones.grant(player, Milestones.HUNT_CLEVER);
        }
        if (now.had() >= Curio.values().length) {
            Milestones.grant(player, Milestones.HUNT_ALL);
        }
        player.sendSystemMessage(words(fresh.isEmpty() ? "again" : "fresh", now.had(), Curio.values().length).withStyle(ChatFormatting.GRAY));
        sound(player, SoundEvents.PLAYER_LEVELUP, 1.0F);
        BleachNetwork.sendHunt(player, null, curio);
        hunt.told.remove(player.getUUID());
    }

    // ---- The end of one ----

    /** The chest has waited long enough: who has not come has what is its own now, and who is not in the world has it as soon as it is back. */
    private void end(MinecraftServer server, Hunt hunt) {
        players(server, hunt).filter(each -> each.isAlive() && !each.isSpectator() && !Duel.isGuest(each)).forEach(each -> {
            each.sendSystemMessage(words("kept").withStyle(ChatFormatting.GREEN));
            treasure(each, hunt);
        });
        if (hunt.mark != null && !hunt.mark.isRemoved()) {
            hunt.mark.leave();
        }
        overIfAllPaid(hunt);
    }

    /** With everybody paid it is over. The chest stays for a moment, open, for all to see. */
    private void overIfAllPaid(Hunt hunt) {
        if (hunt.paid.containsAll(hunt.members.keySet())) {
            if (hunt.mark != null) {
                hunt.mark.leave();
            }
            hunts.remove(hunt);
            setDirty();
        }
    }

    private void drop(Hunt hunt, UUID soul) {
        hunt.members.remove(soul);
        hunt.told.remove(soul);
        changed(hunt);
        overIfAllPaid(hunt);
    }

    /** Who is in it or what is to be found is no longer the same: what stood there is gone, and stands there anew for those it is for. */
    private void changed(Hunt hunt) {
        if (hunt.mark != null) {
            hunt.mark.discard();
            hunt.mark = null;
        }
        hunt.far.clear();
        hunt.trend.clear();
        setDirty();
    }

    // ---- Helpers ----

    /** Those in it who have not had their treasure yet, as far as they are in the game. */
    private static Stream<ServerPlayer> players(MinecraftServer server, Hunt hunt) {
        return hunt.members.keySet().stream().filter(each -> !hunt.paid.contains(each)).map(server.getPlayerList()::getPlayer).filter(Objects::nonNull).toList().stream();
    }

    private static void each(MinecraftServer server, Hunt hunt, Consumer<ServerPlayer> does) {
        players(server, hunt).forEach(does);
    }

    private static void sparks(Hunt hunt, ServerLevel level, Vec3 at, ParticleOptions spark, int count, double wide) {
        players(level.getServer(), hunt).filter(each -> each.level() == level).forEach(each -> level.sendParticles(each, spark, false, at.x, at.y, at.z, count, wide, wide / 2.0, wide, 0.05));
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.playNotifySound(sound, SoundSource.PLAYERS, 0.7F, pitch);
    }

    /** How far apart two places are over the ground, squared. */
    private static double flat(BlockPos one, BlockPos other) {
        return Mth.square((double) one.getX() - other.getX()) + Mth.square((double) one.getZ() - other.getZ());
    }

    private static MutableComponent click(String words, String typed) {
        String command = "/" + TreasureCommand.NAME + " " + typed;
        return ComponentUtils.wrapInSquareBrackets(words(words)).withStyle(style -> style.withColor(ChatFormatting.GREEN).withBold(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.bleach.friends.click", command))));
    }

    private static MutableComponent words(String last, Object... about) {
        return Component.translatable(WORDS + last, about);
    }

    // ---- Kept with the world ----

    /** Never throws: what can't be read is left out. */
    public static Hunts load(CompoundTag tag, HolderLookup.Provider registries) {
        Hunts loaded = new Hunts();
        for (Tag each : tag.getList("hunts", Tag.TAG_COMPOUND)) {
            try {
                Hunt.CODEC.parse(NbtOps.INSTANCE, each).resultOrPartial(why -> BleachMod.LOGGER.warn("Left out a treasure hunt: {}", why)).filter(hunt -> !hunt.members.isEmpty()).ifPresent(loaded.hunts::add);
            } catch (IllegalArgumentException why) {
                BleachMod.LOGGER.warn("Left out a treasure hunt, of nobody: {}", why.getMessage());
            }
        }
        return loaded;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag all = new ListTag();
        hunts.forEach(hunt -> all.add(Hunt.CODEC.encodeStart(NbtOps.INSTANCE, hunt).getOrThrow()));
        tag.put("hunts", all);
        return tag;
    }
}
