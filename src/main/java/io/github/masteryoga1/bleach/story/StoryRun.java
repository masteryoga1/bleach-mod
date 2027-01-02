package io.github.masteryoga1.bleach.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.hunt.Hunts;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.TravelEvents;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One story adventure that goes on, and those who are in it: the chapter and the scene they are at, and how far they are in that.
 * {@link Stories} leads it and keeps it with the world. Whoever and whatever belongs to it is seen by them alone and never saved; it is
 * made anew where they are.
 */
public final class StoryRun {
    /** How many may be in one. */
    public static final int MOST = 8;
    /** How long the others may still read once one has read it all, and how long all may at most, in ticks. */
    private static final int STILL_TICKS = 15 * 20, READS_TICKS = 150 * 20;
    /** From how near one hears what is said to another. */
    private static final double HEARS = 32.0;
    /** How long it is told to whoever is in another world where it goes on, in looks of a quarter of a second. */
    private static final int AWAY_LOOKS = 120;
    /** From how far one is not meant to walk, how many steps before one a door opens, how far from it one has left it behind, and how near to the goal one arrives. */
    private static final double WALKS = 280.0, DOOR_STEPS = 4.0, LEFT = 24.0;
    /** About how high the sand of Hueco Mundo lies, and how far down one is under it. */
    private static final int SANDS_Y = HuecoMundoPlan.LEVEL_Y, UNDER = 24;
    private static final int ARRIVES = 6;
    /** For how long at most nothing harms whoever reads, in ticks; and for how long at one scene nothing comes at them, in looks. */
    private static final int SHELTER_TICKS = 45 * 20, CALM_LOOKS = 10 * 60 * 4;
    /** How far about a place they fight at no wild Hollow takes part. */
    private static final double SHOOS = 28.0;

    /** One who is in it, by id and by the name it had. */
    private record Member(UUID soul, String name) {
        private static final Codec<Member> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("soul").forGetter(Member::soul),
                Codec.STRING.optionalFieldOf("name", "?").forGetter(Member::name)).apply(instance, Member::new));
    }

    static final Codec<StoryRun> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("chapter").forGetter(run -> run.chapter.key()),
            Codec.INT.optionalFieldOf("scene", 0).forGetter(run -> run.at),
            Codec.INT.optionalFieldOf("bits", 0).forGetter(run -> run.bits),
            Codec.unboundedMap(Codec.STRING, BlockPos.CODEC).optionalFieldOf("spots", Map.of()).forGetter(run -> run.spots),
            Member.CODEC.listOf().fieldOf("members").forGetter(run -> run.members.entrySet().stream().map(each -> new Member(each.getKey(), each.getValue())).toList()),
            Codec.BOOL.optionalFieldOf("called", false).forGetter(run -> run.called)).apply(instance, StoryRun::new));

    private Chapter chapter;
    private int at, bits;
    /** Where things of this chapter have come to stand. */
    private final Map<String, BlockPos> spots = new HashMap<>();
    final Map<UUID, String> members = new LinkedHashMap<>();
    /** Whether others were called to it, and may come. */
    boolean called;

    // What the world need not remember.
    /** Whether only somebody stands there who would like to be asked: nothing has begun yet. */
    boolean quiet;
    boolean over;
    /** Whoever and whatever is there, but Mugi. */
    private final List<Entity> cast = new ArrayList<>();
    @Nullable
    private Mugi mugi;
    private final Set<StoryFace> met = EnumSet.noneOf(StoryFace.class);
    final Map<UUID, StoryView> told = new HashMap<>();
    /** Till when each is dizzy. */
    private final Map<UUID, Long> dizzy = new HashMap<>();
    /** For how long each has been in another world, in looks. */
    private final Map<UUID, Integer> away = new HashMap<>();
    /** The dream doors that stand open, and to whom one has come by itself since it was last there. */
    private final Map<UUID, StoryThing> doors = new HashMap<>();
    private final Set<UUID> offered = new HashSet<>();
    /** What the foes have taken from each since it was last dizzy. */
    private final Map<UUID, Float> taken = new HashMap<>();
    /** For how long it has gone on at this scene with somebody there, in looks. */
    private int lasts;
    /** How many fight. */
    int strong = 1;
    long nextFoe;
    private int talks;
    @Nullable
    private Talk talk;

    /** Something that is being read. */
    private static final class Talk {
        private final int id;
        private final Set<UUID> reads = new HashSet<>();
        private final long began;
        private long till;
        private boolean read;

        private Talk(int id, long now) {
            this.id = id;
            this.began = now;
            this.till = now + READS_TICKS;
        }
    }

    StoryRun(Chapter chapter) {
        this.chapter = chapter;
        knows();
    }

    private StoryRun(String chapter, int at, int bits, Map<String, BlockPos> spots, List<Member> members, boolean called) {
        Chapter known = Chapter.of(chapter);
        if (known == null) {
            throw new IllegalArgumentException("no chapter " + chapter);
        }
        this.chapter = known;
        this.at = Mth.clamp(at, 0, known.scenes().size() - 1);
        this.bits = bits;
        this.spots.putAll(spots);
        members.forEach(each -> this.members.put(each.soul, each.name));
        this.called = called;
        knows();
        known.scenes().subList(0, this.at).forEach(scene -> {
            if (scene instanceof TalkScene before) {
                met.add(before.who());
            }
        });
    }

    /** From the second chapter on Mugi is with them from the beginning. */
    private void knows() {
        if (chapter.ordinal() > 0) {
            met.add(StoryFace.MUGI);
        }
    }

    // ---- How far it is ----

    public Chapter chapter() {
        return chapter;
    }

    public Scene scene() {
        return chapter.scenes().get(at);
    }

    /** Which scene that is, from 0. */
    public int at() {
        return at;
    }

    /** What of the scene is done: which things are found, or how many foes are beaten. */
    public int bits() {
        return bits;
    }

    void bits(int now) {
        bits = now;
    }

    boolean met(StoryFace who) {
        return met.contains(who);
    }

    void meets(StoryFace who) {
        met.add(who);
    }

    /** The scene is done. */
    void next(ServerLevel level) {
        if (at + 1 < chapter.scenes().size()) {
            if (at == 0) {
                // Somebody has told what it is about: now comes its name, as in a film.
                here(level).forEach(each -> Stories.title(each, Stories.words("chapter", chapter.number()), chapter.title()));
            }
            ResourceKey<Level> before = scene().world();
            lead(at + 1);
            if (scene().world() != before || !scene().calm()) {
                // What comes now has no place of its own, or is far off.
                here(level).forEach(Stories.get(level.getServer())::rests);
            }
            Stories.changed(level.getServer());
        } else {
            Stories.finish(level.getServer(), this);
        }
    }

    /** Has it go on at this scene. Public for tests and commands. */
    public void lead(int scene) {
        at = Mth.clamp(scene, 0, chapter.scenes().size() - 1);
        bits = 0;
        lasts = 0;
        taken.clear();
        if (talk != null) {
            // An operator has it go on in the middle of what somebody says.
            Talk said = talk;
            talk = null;
            each(each -> BleachNetwork.sendStoryTalk(each, said.id, List.of()));
        }
        for (Entity each : List.copyOf(cast)) {
            // Whoever had something to say stays a while; what there was to find or to beat does not.
            if (each instanceof BadDream foe) {
                foe.fade();
            } else if (each instanceof StoryThing thing && !thing.kind().isDecor()) {
                thing.burst();
            }
        }
        for (Scene before : chapter.scenes().subList(0, at)) {
            if (before instanceof TalkScene talked) {
                met.add(talked.who());
            }
        }
    }

    /** The scene is over as if it had been played. Public for tests. */
    public void skip(ServerLevel level) {
        next(level);
    }

    /** Under what number somebody says something now, or 0. Public for tests. */
    public int saying() {
        return talk == null ? 0 : talk.id;
    }

    /** Gives this thing of the chapter its place. Public for tests. */
    public void place(String name, BlockPos at) {
        spots.put(chapter.key() + "." + name, at);
    }

    // ---- Who is in it ----

    public boolean has(UUID soul) {
        return members.containsKey(soul);
    }

    public int size() {
        return Math.max(1, members.size());
    }

    public List<String> names() {
        return List.copyOf(members.values());
    }

    /** Whether others may come to it. */
    public boolean open() {
        return !quiet && called && members.size() < MOST;
    }

    /** Whether this one may come to this member of it: a friend, or anybody where that one has no friends. */
    static boolean asks(ServerPlayer member, ServerPlayer one) {
        Friends friends = Friends.get(member.server);
        return friends.team(member.getUUID()).isEmpty() || friends.together(member.getUUID(), one.getUUID());
    }

    /** Those of it who are in this world now, alive, and not in the middle of something that lets them do nothing else. */
    List<ServerPlayer> here(ServerLevel level) {
        return members.keySet().stream().map(level.getServer().getPlayerList()::getPlayer).filter(each -> each != null && each.level() == level && free(each)).toList();
    }

    static boolean free(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !Duel.isGuest(player);
    }

    void each(MinecraftServer server, Consumer<ServerPlayer> act) {
        members.keySet().stream().map(server.getPlayerList()::getPlayer).filter(each -> each != null).forEach(act);
    }

    /** The same while somebody or something of it is there. */
    void each(Consumer<ServerPlayer> act) {
        Entity one = mugi != null ? mugi : cast.isEmpty() ? null : cast.getFirst();
        if (one != null && one.getServer() != null) {
            each(one.getServer(), act);
        }
    }

    // ---- Who and what is there ----

    /** Where this is, or is meant to be as long as nobody has come there ({@link #settle}). */
    @Nullable
    BlockPos spot(ServerLevel level, String name, Spot meant) {
        BlockPos settled = spots.get(chapter.key() + "." + name);
        return settled != null ? settled : meant.at(this, level);
    }

    /** Gives this its place for good: here, or as near by as there is room. */
    BlockPos settle(ServerLevel level, String name, BlockPos meant) {
        BlockPos settled = spots.get(chapter.key() + "." + name);
        if (settled == null) {
            settled = Hunts.settle(level, meant);
            spots.put(chapter.key() + "." + name, settled);
            Stories.changed(level.getServer());
        }
        return settled;
    }

    /**
     * A place on the sand of Hueco Mundo. Where its chapter begins there is chosen once: a little farther out than one of them who is
     * there already, or else anywhere outside Las Noches; and from there it goes on away from Las Noches.
     */
    BlockPos sand(ServerLevel level, int on, int left) {
        BlockPos begins = spots.get(chapter.key() + ".begins");
        if (begins == null) {
            ServerPlayer there = members.keySet().stream().map(level.getServer().getPlayerList()::getPlayer).filter(each -> each != null && each.level() == level && each.position().horizontalDistance() > HuecoMundoPlan.ARRIVAL_RADIUS && each.getY() > SANDS_Y - UNDER).findFirst().orElse(null);
            double angle = there == null ? level.random.nextDouble() * Mth.TWO_PI : Math.atan2(there.getZ(), there.getX());
            double far = there == null ? HuecoMundoPlan.ARRIVAL_RADIUS + 120.0 + level.random.nextInt(260) : there.position().horizontalDistance() + 40.0;
            begins = BlockPos.containing(Math.cos(angle) * far, SANDS_Y, Math.sin(angle) * far);
            spots.put(chapter.key() + ".begins", begins);
            Stories.changed(level.getServer());
        }
        Vec3 way = new Vec3(begins.getX(), 0.0, begins.getZ()).normalize();
        return Spot.ground(level, Mth.floor(begins.getX() + 0.5 + way.x * on + way.z * left), Mth.floor(begins.getZ() + 0.5 + way.z * on - way.x * left), begins.getY());
    }

    /** Whether somebody is so near to this that it has to be there, and it can. */
    boolean stands(ServerLevel level, BlockPos at, List<ServerPlayer> here) {
        return here.stream().anyMatch(each -> each.blockPosition().distSqr(at) < Scene.NEAR * Scene.NEAR) && level.isPositionEntityTicking(at);
    }

    /** Puts this there. */
    public void enter(ServerLevel level, Entity one) {
        cast.add(one);
        level.addFreshEntity(one);
    }

    @Nullable
    StoryFolk figure(StoryFace who) {
        return cast.stream().filter(each -> each instanceof StoryFolk folk && folk.face() == who && !each.isRemoved()).map(StoryFolk.class::cast).findFirst().orElse(null);
    }

    @Nullable
    StoryThing thing(StoryThing.Kind kind, int index) {
        return cast.stream().filter(each -> each instanceof StoryThing thing && thing.kind() == kind && thing.index() == index && !thing.isBurst() && !each.isRemoved()).map(StoryThing.class::cast).findFirst().orElse(null);
    }

    /** One that stands there, found or not. */
    @Nullable
    StoryThing stands(StoryThing.Kind kind, int index) {
        return cast.stream().filter(each -> each instanceof StoryThing thing && thing.kind() == kind && thing.index() == index && !each.isRemoved()).map(StoryThing.class::cast).findFirst().orElse(null);
    }

    @Nullable
    public Nemurazu owl() {
        return cast.stream().filter(each -> each instanceof Nemurazu && !each.isRemoved()).map(Nemurazu.class::cast).findFirst().orElse(null);
    }

    /** The foes that are still there to fight. */
    public List<BadDream> foes() {
        return cast.stream().filter(each -> each instanceof BadDream foe && !foe.isFading() && !each.isRemoved()).map(BadDream.class::cast).toList();
    }

    /** All that is there now, with Mugi. */
    public List<Entity> cast() {
        List<Entity> all = new ArrayList<>(cast);
        if (mugi != null) {
            all.add(mugi);
        }
        return all;
    }

    @Nullable
    public Mugi mugi() {
        return mugi != null && mugi.isRemoved() ? null : mugi;
    }

    /** Mugi waits for them here. */
    void waits(ServerLevel level, BlockPos at) {
        if (mugi() == null || mugi.level() != level) {
            mugi(level, at.getBottomCenter().add(0.0, 0.6, 0.0));
        }
        mugi.waits(at.getBottomCenter().add(0.0, 0.6, 0.0));
    }

    private void mugi(ServerLevel level, Vec3 at) {
        if (mugi != null) {
            mugi.discard();
        }
        mugi = Mugi.of(level, this, at);
        level.addFreshEntity(mugi);
    }

    // ---- The dream doors ----

    /** Where whoever comes from afar is taken: where it goes on now, or where it was before. */
    @Nullable
    BlockPos goal(ServerLevel level) {
        for (int scene = at; scene >= 0 && chapter.scenes().get(scene).world() == scene().world(); scene--) {
            BlockPos place = chapter.scenes().get(scene).where(this, level);
            if (place != null) {
                return place;
            }
        }
        return null;
    }

    /** Whether this one can walk from where it is to where it goes on. */
    private static boolean walks(ServerPlayer player, ServerLevel level, BlockPos goal) {
        BlockPos at = player.blockPosition();
        return player.level() == level && Mth.square(at.getX() - goal.getX()) + Mth.square(at.getZ() - goal.getZ()) < WALKS * WALKS
                // No gate of Seireitei opens for everybody.
                && (chapterless(level) || SeireiteiPlan.inWall(at.getX(), at.getZ()) || walled(at) == walled(goal));
    }

    private static boolean chapterless(ServerLevel level) {
        return level != BleachWorlds.level(level.getServer(), BleachWorlds.SOUL_SOCIETY);
    }

    private static boolean walled(BlockPos at) {
        return SeireiteiPlan.radius(at.getX(), at.getZ()) < SeireiteiPlan.SEIREITEI_RADIUS;
    }

    /** Opens a door for each who is far from where it goes on, once; it is gone when it is needed no more, or left behind. */
    private void doors(MinecraftServer server, @Nullable ServerLevel level) {
        doors.values().removeIf(Entity::isRemoved);
        BlockPos goal = level == null || quiet ? null : goal(level);
        for (UUID soul : members.keySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(soul);
            StoryThing door = doors.get(soul);
            boolean far = player != null && goal != null && !walks(player, level, goal);
            if (!far && player != null && goal != null) {
                offered.remove(soul);
            }
            if (door != null && (!far || door.level() != player.level() || door.distanceToSqr(player) > LEFT * LEFT)) {
                door.burst();
                doors.remove(soul);
            } else if (door == null && far && player.onGround() && !offered.contains(soul) && Stories.hindrance(player) == null) {
                offered.add(soul);
                door(player, level, goal);
            }
        }
    }

    /** No door stays open for this one, or for anybody where it is null. */
    void shuts(@Nullable UUID soul) {
        doors.forEach((whose, door) -> {
            if (soul == null || soul.equals(whose)) {
                door.burst();
            }
        });
    }

    private void door(ServerPlayer player, ServerLevel level, BlockPos goal) {
        StoryThing door = StoryThing.door(player.serverLevel(), this, before(player), player);
        doors.put(player.getUUID(), door);
        player.serverLevel().addFreshEntity(door);
        TravelEvents.makeAhead(level, goal.getCenter());
        Stories.sound(player, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.8F);
        Stories.sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7F);
    }

    /** Whether this one needs a door to come to where it goes on. */
    boolean isFar(ServerPlayer player) {
        ServerLevel level = level(player.server);
        BlockPos goal = level == null ? null : goal(level);
        return goal != null && !walks(player, level, goal);
    }

    /** Another door for this one, who let the first go and {@link #isFar}. */
    void calls(ServerPlayer player) {
        ServerLevel level = level(player.server);
        BlockPos goal = goal(level);
        StoryThing door = doors.remove(player.getUUID());
        if (door != null) {
            door.discard();
        }
        offered.add(player.getUUID());
        away.remove(player.getUUID());
        door(player, level, goal);
    }

    /** No door comes to this one by itself now. */
    void lets(ServerPlayer player) {
        offered.add(player.getUUID());
    }

    /** A place for a door a few steps before this one, where it can be seen and walked to. */
    static BlockPos before(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos best = null;
        for (int turn : new int[] {0, 35, -35, 70, -70, 110, -110, 180}) {
            BlockPos wanted = BlockPos.containing(player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot() + turn).scale(DOOR_STEPS)));
            BlockPos at = Hunts.settle(level, wanted);
            boolean close = at.closerThan(player.blockPosition(), DOOR_STEPS + 3.0) && !at.closerThan(player.blockPosition(), 2.0) && level.getBlockState(at.above(2)).getCollisionShape(level, at.above(2)).isEmpty();
            if (close && sees(level, player, at)) {
                return at;
            }
            best = best == null || close ? at : best;
        }
        return best;
    }

    private static boolean sees(ServerLevel level, ServerPlayer player, BlockPos at) {
        return level.getEntitiesOfClass(StoryFolk.class, new AABB(player.position(), at.getBottomCenter()).inflate(0.7, 1.0, 0.7), one -> one.broadcastToPlayer(player)).isEmpty()
                && SpiritClip.clip(level, new ClipContext(player.getEyePosition(), at.getBottomCenter().add(0.0, 1.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).block().getType() == HitResult.Type.MISS;
    }

    /** Takes this one to where it goes on; whether it came there. */
    boolean takes(ServerPlayer player) {
        ServerLevel level = level(player.server);
        BlockPos goal = level == null ? null : goal(level);
        if (goal == null) {
            return false;
        }
        // Only now is it known how high the land is there.
        level.getChunk(goal.getX() >> 4, goal.getZ() >> 4);
        goal = goal(level);
        Vec3 spot = null;
        // Friends come out each on a side of its own.
        int first = Math.max(0, List.copyOf(members.keySet()).indexOf(player.getUUID()));
        for (int side = 0; side < 5 && spot == null; side++) {
            // A few steps off, so that one sees who waits there; or else right there.
            BlockPos wanted = side == 4 ? goal : goal.relative(Direction.from2DDataValue(first + side), ARRIVES);
            level.getChunk(wanted.getX() >> 4, wanted.getZ() >> 4);
            BlockPos at = Hunts.settle(level, side == 4 ? goal : wanted.atY(ground(level, wanted)));
            if (side == 4 || clear(level, player, at, goal)) {
                spot = TravelEvents.landing(player, level, at.getBottomCenter());
            }
        }
        if (spot == null) {
            return false;
        }
        float yaw = (float) Math.toDegrees(Mth.atan2(spot.x - goal.getX() - 0.5, goal.getZ() + 0.5 - spot.z));
        return TravelEvents.carry(player, level, spot, yaw);
    }

    /** The floor in this column that is nearest to the height it was looked for at, for land is seldom even. */
    private static int ground(ServerLevel level, BlockPos wanted) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wanted.getX(), wanted.getZ());
        return Math.abs(top - wanted.getY()) < 12 ? top : wanted.getY();
    }

    private static boolean clear(ServerLevel level, ServerPlayer player, BlockPos from, BlockPos to) {
        return SpiritClip.clip(level, new ClipContext(from.getBottomCenter().add(0.0, 1.5, 0.0), to.getBottomCenter().add(0.0, 1.5, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).block().getType() == HitResult.Type.MISS;
    }

    /** What nobody of them is near to any more is gone. */
    private void leaves(MinecraftServer server) {
        List<Entity> all = cast();
        for (Entity each : all) {
            if (members.keySet().stream().map(server.getPlayerList()::getPlayer).noneMatch(one -> one != null && free(one) && one.level() == each.level() && one.distanceToSqr(each) < Scene.GONE * Scene.GONE)) {
                each.discard();
            }
        }
    }

    /** All of it gone, to be made anew. */
    void clear() {
        cast.forEach(Entity::discard);
        cast.clear();
        if (mugi != null) {
            mugi.discard();
            mugi = null;
        }
    }

    // ---- What is said ----

    /**
     * Has this said, to whoever asked and to all of them who are near.
     *
     * @param leads whether the scene goes on once it is read
     */
    void say(ServerPlayer by, List<StoryLine> lines, boolean leads) {
        long now = by.server.overworld().getGameTime();
        if (talk != null) {
            // Who comes late still gets to read it; who has it before it reads on.
            if (talk.reads.contains(by.getUUID()) || !leads) {
                return;
            }
            talk.reads.add(by.getUUID());
            BleachNetwork.sendStoryTalk(by, talk.id, lines);
            return;
        }
        if (!leads) {
            BleachNetwork.sendStoryTalk(by, 0, lines);
            return;
        }
        talk = new Talk(++talks, now);
        for (ServerPlayer each : here(by.serverLevel())) {
            if (each == by || each.distanceToSqr(by) < HEARS * HEARS) {
                talk.reads.add(each.getUUID());
                BleachNetwork.sendStoryTalk(each, talk.id, lines);
            }
        }
    }

    /** This player has read what it was sent, or shut it. */
    void read(ServerPlayer player, int id) {
        if (talk == null || talk.id != id || !talk.reads.remove(player.getUUID())) {
            return;
        }
        if (!talk.read) {
            talk.read = true;
            talk.till = Math.min(talk.till, player.server.overworld().getGameTime() + STILL_TICKS);
        }
    }

    /** Whether this one reads now what somebody says. */
    public boolean reads(UUID soul) {
        return talk != null && talk.reads.contains(soul);
    }

    /** Whether nothing harms this one meanwhile. That ends, or whoever never reads to the end would be safe for ever. */
    boolean sheltered(ServerPlayer player) {
        return reads(player.getUUID()) && player.server.overworld().getGameTime() - talk.began < SHELTER_TICKS;
    }

    // ---- Those who are dizzy ----

    /** One of the foes has taken so much health from it. */
    void takes(ServerPlayer player, float harm) {
        taken.merge(player.getUUID(), harm, Float::sum);
    }

    void heals(UUID soul, float health) {
        taken.computeIfPresent(soul, (one, harm) -> harm > health ? harm - health : null);
    }

    /** From now on it is dizzy, and has back what the foes have taken from it, and no more: they are nobody's cure. */
    void dizzy(ServerPlayer player, int ticks) {
        dizzy.put(player.getUUID(), player.server.overworld().getGameTime() + ticks);
        Float back = taken.remove(player.getUUID());
        if (back != null) {
            player.heal(back);
        }
    }

    boolean isDizzy(ServerPlayer player) {
        return dizzy.getOrDefault(player.getUUID(), 0L) > player.server.overworld().getGameTime();
    }

    /** Whether foes let it be: it reads, or is dizzy. */
    public boolean rests(ServerPlayer player) {
        return reads(player.getUUID()) || isDizzy(player);
    }

    // ---- As it goes on ----

    @Nullable
    static ServerLevel level(MinecraftServer server, Chapter chapter) {
        return BleachWorlds.level(server, chapter.world());
    }

    /** The world it goes on in now. */
    @Nullable
    private ServerLevel level(MinecraftServer server) {
        return BleachWorlds.level(server, scene().world());
    }

    void tick(MinecraftServer server) {
        ServerLevel level = level(server);
        List<ServerPlayer> here = level == null ? List.of() : here(level);
        cast.removeIf(Entity::isRemoved);
        doors(server, level);
        if (here.isEmpty()) {
            // It goes on in another world, or all are away: who is still near sees nobody vanish.
            leaves(server);
            talk = null;
            return;
        }
        BlockPos place = scene().where(this, level);
        if (place != null && here.stream().anyMatch(each -> each.blockPosition().distSqr(place) < Mth.square(chapter.calm()))) {
            lasts++;
            if (scene().fights() && calm() && lasts % 4 == 1) {
                shoos(level, place);
            }
        }
        for (Entity each : cast) {
            if (each.level() != level || here.stream().noneMatch(one -> one.distanceToSqr(each) < Scene.GONE * Scene.GONE)) {
                each.discard();
            } else if (each instanceof StoryFolk folk && !scene().needs(folk.face()) && scene().aim(this, here.getFirst()) != folk && here.stream().noneMatch(one -> one.distanceToSqr(each) < Scene.NEAR * Scene.NEAR / 4.0)) {
                // It has said what it had to say, and nobody looks.
                each.discard();
            }
        }
        if (mugi() != null && (mugi.level() != level || here.stream().noneMatch(one -> one.distanceToSqr(mugi) < Scene.GONE * Scene.GONE))) {
            mugi.discard();
        }
        if (talk != null) {
            talk.reads.removeIf(soul -> here.stream().noneMatch(each -> each.getUUID().equals(soul)));
            if (!talk.reads.isEmpty() && server.overworld().getGameTime() < talk.till) {
                return;
            }
            here.stream().filter(each -> talk.reads.contains(each.getUUID())).forEach(each -> BleachNetwork.sendStoryTalk(each, talk.id, List.of()));
            talk = null;
            scene().said(this, level);
            return;
        }
        if (scene().along(this)) {
            if (mugi() == null) {
                mugi(level, here.getFirst().position());
                mugi.moveTo(mugi.beside(here.getFirst()));
            }
            mugi.follows(scene().fights());
        }
        scene().tick(this, level, here);
    }

    /** A wild Hollow that a blow went wide at while they fight runs off, or it would fall on them in the middle of it. */
    private void shoos(ServerLevel level, BlockPos place) {
        for (Hollow each : level.getEntitiesOfClass(Hollow.class, new AABB(place).inflate(SHOOS), Hollow::isAlive)) {
            LivingEntity foe = each.getTarget() != null ? each.getTarget() : each.getLastHurtByMob();
            // Those that are somebody's, and the great ones that never go by themselves, stay.
            if (each.isStray() && !each.isPersistenceRequired() && !each.hasCustomName() && !each.isPurifying() && !each.isDeparting()
                    && foe instanceof Player soul && has(soul.getUUID())) {
                level.sendParticles(ParticleTypes.POOF, each.getX(), each.getY(0.5), each.getZ(), 16, 0.5, 0.5, 0.5, 0.03);
                each.discard();
            }
        }
    }

    /** What this player is to read on its screen now, or null for nothing. */
    @Nullable
    StoryView view(ServerPlayer player) {
        if (quiet || !free(player)) {
            return null;
        }
        ServerLevel level = level(player.server);
        StoryThing door = doors.get(player.getUUID());
        String world = scene().world().location().getPath();
        if (door != null && !door.isRemoved()) {
            away.remove(player.getUUID());
            return new StoryView(chapter.title(), Stories.words(player.level() == level ? "door.near" : "door." + world), 0, 0, door.getId(), door.blockPosition());
        }
        if (level == null || player.level() != level) {
            // It is told once where to go, and then left to what it does there.
            return away.merge(player.getUUID(), 1, Integer::sum) > AWAY_LOOKS ? null : new StoryView(chapter.title(), Stories.words("elsewhere." + world), 0, 0, -1, StoryView.NOWHERE);
        }
        away.remove(player.getUUID());
        Scene scene = scene();
        Entity aim = scene.aim(this, player);
        // Mugi moves about: where it is need not be told anew with each step.
        BlockPos at = aim instanceof Mugi ? null : scene.where(this, player);
        return new StoryView(chapter.title(), scene.tells(this), scene.done(this), scene.of(this), aim == null ? -1 : aim.getId(), at == null ? StoryView.NOWHERE : at);
    }

    /** Whether nothing else comes at those who play this scene. */
    boolean calm() {
        return lasts < CALM_LOOKS && scene().calm();
    }

    /** Whether this player is about where the scene is now. */
    boolean isThere(@Nullable ServerPlayer player) {
        BlockPos at = player == null ? null : place(player.serverLevel());
        return at != null && at.distSqr(player.blockPosition()) < Mth.square(chapter.calm());
    }

    /** Where the scene is now, or null. */
    @Nullable
    BlockPos place(ServerLevel level) {
        return level == level(level.getServer()) ? scene().where(this, level) : null;
    }
}
