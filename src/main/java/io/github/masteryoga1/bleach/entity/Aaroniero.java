package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Aaroniero Arruruerie, the Noveno Espada, the one of the ten risen from a Gillian. A tall white mask of eight holes
 * hides his head and a frilled collar his neck, over the Arrancar's white, and he holds his sealed blade, Glotonería. He
 * is kept at his post in the dark of his hall ({@code EspadaKeeper.AARONIERO}), and an operator's summons may make
 * another. He fights with what every Arrancar NPC has and no art of his own.
 *
 * <p>He shows one of three heads ({@link #head}), synced, never saved and turned only in {@link #customServerAiStep},
 * which asks every {@link #ASK_EVERY} ticks whether the day falls on him ({@link #dayFalls}). {@link #MASK}, as he is made
 * and whenever he is whole and sealed with no foe: in the day it stays on, and the day does nothing to him.
 * {@link #FACE}, a dead lieutenant's, which he can hold only in the dark: once he has had a foe for {@link #DARK_TICKS}
 * ticks with no day on him. {@link #CAPSULE}, his own two small heads in glass: once the day falls on that face, until he
 * has had as many ticks with none. Released with the mask on, he shows the face, or the capsule in the day, and never the
 * mask again. In the capsule every blow does {@code aaroniero_bare_multiplier} times its harm, sealed or released
 * ({@link #hurt}), and after {@link #BACK_AFTER} ticks of the day he steps back towards his post ({@link #stepBack}). The
 * day never burns him and never releases him.
 */
public class Aaroniero extends NamedEspada {
    /** His heads: the tall mask, the face under it, and the glass capsule the day leaves of that face. */
    public static final byte MASK = 0, FACE = 1, CAPSULE = 2;
    /** The ticks from one asking for the day to the next: each walks up every column he stands in. */
    private static final int ASK_EVERY = 10;
    /** The ticks with no day on him before he shows the face; of day before he steps back; and between his tries at that. */
    private static final int DARK_TICKS = 40, BACK_AFTER = 60, BACK_RETRY = 20;
    /** The head he shows, synced so a client may draw it; never saved, as he is not. */
    private static final EntityDataAccessor<Byte> DATA_HEAD =
            SynchedEntityData.defineId(Aaroniero.class, EntityDataSerializers.BYTE);
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("aaroniero_uniform"));
    /**
     * The ninth seat, a Gillian's origin, and 1,600 maximum reiryoku: over the Espada's line of 1,500 and under
     * Grimmjow's. His health is {@code [bosses.espada] aaroniero_health}, his bar is purple, and his ground is his hall in
     * Las Noches. His clothes and mask hide his hole and his 9, so neither is drawn on him, and Glotonería's name is in a
     * pale purple, drawn in the Arrancar blade's model 2. He names no release, so he is one phase, whole to his fall. His
     * numbers are a Privaron Espada's, and he never fires the Gran Rey Cero.
     */
    public static final Row ROW = new Row(9, HollowTier.GILLIAN, 1_600.0F, BleachConfig.AARONIERO_HEALTH,
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarColor.RED, EspadaGround.AARONIERO,
            new Look(-1, null, UNIFORM, UNIFORM, "glotoneria", 0xA57BC4, 2, 9), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** The ticks since he first asked and found what he finds now, the day or the dark ({@link #lit}). Server side. */
    private int since = -ASK_EVERY;
    private boolean lit;
    /** Which lines for his heads someone has heard in this fight. Server side. */
    private final Set<String> said = new HashSet<>();

    public Aaroniero(EntityType<? extends Aaroniero> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HEAD, MASK);
    }

    /** The head he shows now: {@link #MASK}, {@link #FACE} or {@link #CAPSULE}. Both sides. */
    public byte head() {
        return entityData.get(DATA_HEAD);
    }

    /** Shows this head. Server side; public for the tests and the smoke test. */
    public void setHead(byte head) {
        entityData.set(DATA_HEAD, head);
    }

    /**
     * In the capsule a blow comes {@code [bosses.espada] aaroniero_bare_multiplier} times as hard, asked once a blow and
     * before his floors, so it still stops at them; what passes them (/kill, the void) comes as it is.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean bare = head() == CAPSULE && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        return super.hurt(source,
                bare ? (float) (amount * BleachConfig.get(BleachConfig.AARONIERO_BARE_MULTIPLIER)) : amount);
    }

    /** Turns his head as the class says: never without AI, or while his release holds him, as neither steps here. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % ASK_EVERY == 0 && level() instanceof ServerLevel server && isAlive() && !isBeaten()) {
            turnHead(server);
        }
    }

    private void turnHead(ServerLevel server) {
        boolean foe = getTarget() != null && getTarget().isAlive();
        if (!foe && !isReleased() && getHealth() >= getMaxHealth()) {
            setHead(MASK);
            since = -ASK_EVERY;
            said.clear();
            return;
        }
        boolean day = dayFalls(server, getBoundingBox(), server.isDay());
        boolean masked = head() == MASK;
        // The mask waits for a foe and for the dark, so the 40 ticks count from when he first has both.
        boolean waits = masked && !isReleased() && (day || !foe);
        since = waits ? -ASK_EVERY : day != lit ? 0 : since + ASK_EVERY;
        lit = day;
        if (day && !waits && head() != CAPSULE) {
            show(server, CAPSULE, "bared");
        } else if (day && since >= BACK_AFTER) {
            since -= BACK_RETRY;
            stepBack(server);
        } else if (!day && head() != FACE && (since >= DARK_TICKS || masked && isReleased())) {
            show(server, FACE, "unmask");
        }
    }

    /** Shows this head and says its line, once in a fight however often the day comes and goes, if anyone is there. */
    private void show(ServerLevel server, byte head, String line) {
        setHead(head);
        List<ServerPlayer> heard = hearers(server);
        if (!heard.isEmpty() && said.add(line)) {
            say(heard, line);
        }
    }

    /** A Sonído towards his post, by that art's rules, if no day falls there: on his own ground, with no Cero gathering. */
    private void stepBack(ServerLevel server) {
        Vec3 way = row().ground().post().subtract(position());
        if (charging == null && standsOnGround(this)
                && !dayFalls(server, getBoundingBox().move(way), server.isDay())) {
            sonido(way, way.horizontalDistance(), SONIDO_MIN_STEP);
        }
    }

    /**
     * Whether the day falls on this box: up from its top, in any column it stands in, the first full opaque cube is Las
     * Noches' sky, or there is none and {@code isDay} ({@link Level#isDay}, never true under a fixed clock, as Hueco
     * Mundo's). Glass is no such cube. No light level is asked, so a torch is no day, nor is what a breach in a wall lets in.
     */
    public static boolean dayFalls(BlockGetter level, AABB box, boolean isDay) {
        // A hair in from its faces, so a box that only touches the next column does not stand in it.
        AABB in = box.deflate(1.0E-6);
        int top = Mth.floor(in.maxY), end = level.getMaxBuildHeight();
        for (BlockPos head : BlockPos.betweenClosed(Mth.floor(in.minX), top, Mth.floor(in.minZ), Mth.floor(in.maxX), top,
                Mth.floor(in.maxZ))) {
            BlockPos.MutableBlockPos at = head.mutable();
            while (at.getY() < end && !level.getBlockState(at).isSolidRender(level, at)) {
                at.move(Direction.UP);
            }
            if (at.getY() < end ? level.getBlockState(at).is(ModBlocks.LAS_NOCHES_SKY.get()) : isDay) {
                return true;
            }
        }
        return false;
    }
}
