package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.Boss;
import io.github.masteryoga1.bleach.soul.BossLedger;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * A named Espada kept at his post, as the ledger lists him ({@link Boss}). Once a second, in Hueco Mundo, once every
 * chunk of his ground is loaded with its creatures in and ticking and his palace stands in each (laid there, or for a
 * bare one the halls or, outside the dome, the shell; so that stood first, and a body of his there is found first), his
 * wait over and none of him about, his body is made at his post, facing as the post faces, with the one id the ledger
 * keeps for him, so the level itself refuses a second. Peaceful brings none and takes the one there; mob spawning is not
 * asked, as no gatekeeper asks it. Every body comes whole, and none is saved with its chunk. His fall marks him away and
 * credits its souls ({@link NamedEspada}); a death past his floor (a command's kill, the void) is the ledger's to mark,
 * credited to no one.
 */
public final class EspadaKeeper implements Boss {
    /**
     * Grimmjow, the Sexta, on the Sexta's ground once his palace stands in its four chunks. Named here, not read from
     * his class, so that listing him in the ledger's table sets up no entity class.
     */
    public static final EspadaKeeper GRIMMJOW = new EspadaKeeper("grimmjow", ModEntities.GRIMMJOW, EspadaGround.SEXTA,
            BleachConfig.GRIMMJOW_RETURN_DAYS);
    /** Aaroniero, the Noveno, in his hall once it stands in its six chunks. */
    public static final EspadaKeeper AARONIERO = new EspadaKeeper("aaroniero", ModEntities.AARONIERO,
            EspadaGround.AARONIERO, BleachConfig.AARONIERO_RETURN_DAYS);
    /** Szayelaporro, the Octava, in his laboratory once it stands in its six chunks. */
    public static final EspadaKeeper SZAYELAPORRO = new EspadaKeeper("szayelaporro", ModEntities.SZAYELAPORRO,
            EspadaGround.SZAYELAPORRO, BleachConfig.SZAYELAPORRO_RETURN_DAYS);
    /** Zommari, the Séptima, in his hall once it stands in its six chunks. */
    public static final EspadaKeeper ZOMMARI = new EspadaKeeper("zommari", ModEntities.ZOMMARI, EspadaGround.ZOMMARI,
            BleachConfig.ZOMMARI_RETURN_DAYS);
    /** Nnoitra, the Quinto, on his bare floor once the halls stand in its four chunks. */
    public static final EspadaKeeper NNOITRA = new EspadaKeeper("nnoitra", ModEntities.NNOITRA, EspadaGround.NNOITRA,
            BleachConfig.NNOITRA_RETURN_DAYS);
    /** Ulquiorra, the Cuarta, on the terrace once it stands in its sixteen chunks, those over the court among them. */
    public static final EspadaKeeper ULQUIORRA = new EspadaKeeper("ulquiorra", ModEntities.ULQUIORRA,
            EspadaGround.ULQUIORRA, BleachConfig.ULQUIORRA_RETURN_DAYS);
    /** Yammy, the Diez, on his bare floor once the halls stand in its four chunks. */
    public static final EspadaKeeper YAMMY = new EspadaKeeper("yammy", ModEntities.YAMMY, EspadaGround.YAMMY,
            BleachConfig.YAMMY_RETURN_DAYS);
    /** Harribel, the Tercera, outside the dome on her court once it stands in its four chunks. */
    public static final EspadaKeeper HARRIBEL = new EspadaKeeper("harribel", ModEntities.HARRIBEL,
            EspadaGround.HARRIBEL, BleachConfig.HARRIBEL_RETURN_DAYS);
    /** Baraggan, the Segunda, outside the dome in his open hall once it stands in its four chunks. */
    public static final EspadaKeeper BARAGGAN = new EspadaKeeper("baraggan", ModEntities.BARAGGAN,
            EspadaGround.BARAGGAN, BleachConfig.BARAGGAN_RETURN_DAYS);
    /** Starrk, the Primera, outside the dome on his bed once it and its ribs stand in its four chunks. */
    public static final EspadaKeeper STARRK = new EspadaKeeper("starrk", ModEntities.STARRK, EspadaGround.STARRK,
            BleachConfig.STARRK_RETURN_DAYS);
    /** Dordoni, Privaron Espada 103, in Tres Cifras. */
    public static final EspadaKeeper DORDONI = new EspadaKeeper("dordoni", ModEntities.DORDONI, EspadaGround.DORDONI,
            BleachConfig.DORDONI_RETURN_DAYS);
    /** Cirucci, Privaron Espada 105, in Tres Cifras. */
    public static final EspadaKeeper CIRUCCI = new EspadaKeeper("cirucci", ModEntities.CIRUCCI, EspadaGround.CIRUCCI,
            BleachConfig.CIRUCCI_RETURN_DAYS);
    /** Gantenbainne, Privaron Espada 107, in Tres Cifras. */
    public static final EspadaKeeper GANTENBAINNE = new EspadaKeeper("gantenbainne", ModEntities.GANTENBAINNE,
            EspadaGround.GANTENBAINNE, BleachConfig.GANTENBAINNE_RETURN_DAYS);
    /** Luppi, on the Sexta's ground a day after Grimmjow's fall, while no soul holds the seat won from him. */
    public static final EspadaKeeper LUPPI = new EspadaKeeper("luppi", ModEntities.LUPPI, EspadaGround.SEXTA,
            BleachConfig.LUPPI_RETURN_DAYS, GRIMMJOW);
    /** Loly and Menoly, who never held a seat, at the foot of the stair to Orihime's cell. */
    public static final EspadaKeeper LOLY = new EspadaKeeper("loly", ModEntities.LOLY, EspadaGround.LOLY, BleachConfig.CELL_WARDENS_RETURN_DAYS),
            MENOLY = new EspadaKeeper("menoly", ModEntities.MENOLY, EspadaGround.MENOLY, BleachConfig.CELL_WARDENS_RETURN_DAYS);
    /** Wonderweiss, who never held a seat either, waiting for Tōsen in his control room. */
    public static final EspadaKeeper WONDERWEISS = new EspadaKeeper("wonderweiss", ModEntities.WONDERWEISS,
            EspadaGround.WONDERWEISS, BleachConfig.WONDERWEISS_RETURN_DAYS);
    /** The ten who hold the seats, each one's part adding his own. Declare each keeper's constant above this list. */
    private static final List<EspadaKeeper> ALL = List.of(GRIMMJOW, AARONIERO, SZAYELAPORRO, ZOMMARI, NNOITRA, ULQUIORRA,
            YAMMY, HARRIBEL, BARAGGAN, STARRK);
    /** Those who held a seat once ({@code FormerEspada}): kept the same way, with no seat to win. */
    private static final List<EspadaKeeper> FORMER = List.of(DORDONI, CIRUCCI, GANTENBAINNE, LUPPI, LOLY, MENOLY, WONDERWEISS);
    /** Both: the one list the ledger and the grounds read. */
    private static final List<EspadaKeeper> KEPT = Stream.concat(ALL.stream(), FORMER.stream()).toList();

    private final String id;
    private final Supplier<? extends EntityType<? extends NamedEspada>> type;
    private final EspadaGround ground;
    private final ModConfigSpec.IntValue returnDays;
    /** Whose post he has while that one is away, or null for one with a post of his own. */
    @Nullable
    private final EspadaKeeper standsFor;

    private EspadaKeeper(String id, Supplier<? extends EntityType<? extends NamedEspada>> type, EspadaGround ground,
                         ModConfigSpec.IntValue returnDays) {
        this(id, type, ground, returnDays, null);
    }

    private EspadaKeeper(String id, Supplier<? extends EntityType<? extends NamedEspada>> type, EspadaGround ground,
                         ModConfigSpec.IntValue returnDays, @Nullable EspadaKeeper standsFor) {
        this.id = id;
        this.type = type;
        this.ground = ground;
        this.returnDays = returnDays;
        this.standsFor = standsFor;
    }

    /** The ten Espada of the seats, in the order listed. */
    public static List<EspadaKeeper> all() {
        return ALL;
    }

    /** All who are kept at a post, the ten and then the former: the ledger's table lists them so, after the other bosses. */
    public static List<EspadaKeeper> kept() {
        return KEPT;
    }

    /** Whose post he has while that one is away, or null for one with a post of his own. */
    @Nullable
    public EspadaKeeper standsFor() {
        return standsFor;
    }

    /** One who stands for another comes only while that one's post is {@link #vacant}. */
    @Override
    public boolean mayCome(MinecraftServer server, long now) {
        return (standsFor == null || standsFor.vacant(server, now)) && Boss.super.mayCome(server, now);
    }

    /** Whether he fell a day or more ago and is not back yet, and no soul holds his seat. */
    public boolean vacant(MinecraftServer server, long now) {
        long left = BossLedger.get(server).waitLeft(id, now);
        return left > 0L && left <= (returnDays() - 1L) * BossLedger.TICKS_PER_DAY && present(server) == 0
                && ArrancarRoster.get(server).holder(seat(), now) == null;
    }

    /** The keeper whose kept body this is, or null for any other body, one made by {@code /summon} among them. */
    @Nullable
    public static EspadaKeeper keeping(LivingEntity body) {
        return KEPT.stream().filter(keeper -> keeper.isBody(body)).findFirst().orElse(null);
    }

    /** The keeper of the Espada whose row holds this seat ({@link #seat}), or null for a seat no kept Espada holds. */
    @Nullable
    public static EspadaKeeper ofSeat(int seat) {
        return seat <= 0 ? null : ALL.stream().filter(keeper -> keeper.seat() == seat).findFirst().orElse(null);
    }

    /**
     * Whether the Espada kept at a post whose seat this is is away now, his wait not over in the ledger: the one thing
     * that keeps a seat won from him won ({@code ArrancarRoster}). False for a seat no kept Espada holds.
     */
    public static boolean away(MinecraftServer server, int seat, long now) {
        EspadaKeeper keeper = ofSeat(seat);
        return keeper != null && !BossLedger.get(server).mayCome(keeper.id, now);
    }

    /** Once a second, never on the game-test server, whose tests keep him by hand: the keeping ({@link #keepAll}). */
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 == 0 && !(server instanceof GameTestServer)) {
            keepAll(server);
        }
    }

    /** Makes each Espada's body at his post where it should stand there and does not. */
    public static void keepAll(MinecraftServer server) {
        ServerLevel hueco = server.getLevel(BleachWorlds.HUECO_MUNDO);
        if (hueco != null) {
            KEPT.forEach(keeper -> keeper.keep(hueco));
        }
    }

    /** Makes his body at his post if it should stand there and does not (see the class): the body made, or null. */
    @Nullable
    public NamedEspada keep(ServerLevel level) {
        MinecraftServer server = level.getServer();
        return ready(level) && mayCome(server, BossLedger.now(server)) ? make(level) : null;
    }

    /**
     * Whether his post may hold him now: this is Hueco Mundo and not on Peaceful, and every chunk of his ground is loaded
     * with its creatures in, ticking, and his palace standing in it ({@link #stands}). Loads no chunk.
     */
    public boolean ready(ServerLevel level) {
        if (level.dimension() != BleachWorlds.HUECO_MUNDO || level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        for (ChunkPos pos : chunks()) {
            ChunkAccess chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk == null || !level.areEntitiesLoaded(pos.toLong()) || !level.isNaturalSpawningAllowed(pos)
                    || !stands(level, chunk)) {
                return false;
            }
        }
        return true;
    }

    /** Whether his palace stands in this chunk of his ground: by its reference, or a bare one's to the halls or the shell. */
    public boolean stands(ServerLevel level, ChunkAccess chunk) {
        return LasNoches.stands(ground.palace(), level, chunk);
    }

    /** His ground and his post on it. */
    public EspadaGround ground() {
        return ground;
    }

    /**
     * His seat: that of the row whose ground he keeps ({@link NamedEspada#rows}), or 0 if no row's is. Read from the
     * rows when asked, never as the keepers are listed, so listing him sets up no entity class. One who only stands for
     * another has none.
     */
    public int seat() {
        return standsFor != null ? 0 : NamedEspada.rows().stream().filter(row -> row.ground().equals(ground)).mapToInt(NamedEspada.Row::seat)
                .findFirst().orElse(0);
    }

    /** His type, whose class holds his row ({@link NamedEspada.Row}). */
    public EntityType<? extends NamedEspada> type() {
        return type.get();
    }

    /** The chunks his ground covers. */
    public List<ChunkPos> chunks() {
        BoundingBox box = ground.box();
        return ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4),
                new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4)).toList();
    }

    /** His body, set up at his post with his kept id and added to the level; null if the level refused it. */
    @Nullable
    private NamedEspada make(ServerLevel level) {
        NamedEspada body = type.get().create(level);
        if (body == null) {
            return null;
        }
        body.setUp(ArrancarRank.NONE, level.getRandom(), ArrancarNpc.NEVER);
        Vec3 post = ground.post();
        body.moveTo(post.x, post.y, post.z, ground.yaw(), 0.0F);
        body.setYHeadRot(ground.yaw());
        body.setYBodyRot(ground.yaw());
        body.setUUID(BossLedger.get(level.getServer()).keptId(id));
        return level.addFreshEntity(body) ? body : null;
    }

    // ---- The boss ----

    @Override
    public String id() {
        return id;
    }

    /** His body is the one with his kept id: one made by {@code /summon}, with an id of its own, is never his. */
    @Override
    public boolean isBody(LivingEntity entity) {
        return entity.getType() == type.get() && entity.level() instanceof ServerLevel level
                && entity.getUUID().equals(BossLedger.get(level.getServer()).kept(id));
    }

    @Override
    public int returnDays() {
        return BleachConfig.get(returnDays);
    }

    /** One while his body is loaded and alive in any world, found by his kept id; none before any was made. */
    @Override
    public int present(MinecraftServer server) {
        UUID kept = BossLedger.get(server).kept(id);
        if (kept != null) {
            for (ServerLevel level : server.getAllLevels()) {
                Entity body = level.getEntity(kept);
                if (body != null && body.isAlive()) {
                    return 1;
                }
            }
        }
        return 0;
    }

    /** Makes him at his post now, whatever his wait and wherever the player; refused while his post is not ready. */
    @Override
    @Nullable
    public Component summon(MinecraftServer server, @Nullable ServerPlayer near) {
        ServerLevel hueco = server.getLevel(BleachWorlds.HUECO_MUNDO);
        if (standsFor != null && standsFor.present(server) > 0) {
            return Component.translatable("commands.bleach.boss.summon.taken", name(), standsFor.name());
        }
        return hueco != null && ready(hueco) && make(hueco) != null ? null
                : Component.translatable("commands.bleach.boss.summon.unloaded", name());
    }

    /** Who holds his seat: the soul that won it from him, while he is away, or he; none while no row gives him one. */
    @Override
    public List<Component> status(MinecraftServer server) {
        int seat = seat();
        if (seat == 0) {
            return List.of();
        }
        String holder = ArrancarRoster.get(server).holder(seat, BossLedger.now(server));
        return List.of(holder == null ? Component.translatable("commands.bleach.boss.status.seat.his",
                ArrancarRank.seatName(seat)) : Component.translatable("commands.bleach.boss.status.seat", holder,
                ArrancarRank.seatName(seat)));
    }

    /** He comes for no one: he stands at his post. */
    @Override
    public Component summoned(@Nullable ServerPlayer near) {
        return Component.translatable("commands.bleach.boss.summon.at_post", name());
    }
}
