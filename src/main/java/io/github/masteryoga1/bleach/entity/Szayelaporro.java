package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Szayelaporro Granz, the Octava Espada: pink hair to his shoulders, a spectacle frame with no lenses, a high collar with
 * three stripes over a long coat of the Arrancar's white, white gloves, and his sealed blade, Fornicarás, in his hand. He
 * is kept at his post in his laboratory under the halls' floor ({@code EspadaKeeper.SZAYELAPORRO}), and an operator's
 * summons may make another. He mends himself sealed ({@link MendGoal}), and released copies souls ({@link BlackRainGoal}) and
 * hangs a doll of one beside him ({@link TeatroGoal}).
 *
 * <p>At half his health he puts out his own engine, to have his power back, and releases Fornicarás ({@link #release}): a
 * pale robe, a skirt of strands where his legs were and four bare wings, which wrap him while his release holds him. His
 * two servants go, and nothing sets the engine or either of them again for that body of his ({@link #furnish}).
 */
public class Szayelaporro extends NamedEspada {
    /** His width, height and eyes released, in blocks at his size of 1. */
    public static final float RELEASED_WIDTH = 0.8F, RELEASED_HEIGHT = 2.2F, RELEASED_EYES = 2.0F;
    private static final EntityDimensions RELEASED_SIZE =
            EntityDimensions.scalable(RELEASED_WIDTH, RELEASED_HEIGHT).withEyeHeight(RELEASED_EYES);
    /** Told to the clients that see him as his release takes hold of him; no id of vanilla's. */
    private static final byte WRAPPED = 100;
    /** The ticks his wings take to open, once that hold is over. */
    private static final int OPENING = 10;
    /** What a client sees him wind up to ({@link #winds}): nothing, or his Teatro de Títere. */
    public static final byte NOTHING = 0, TITERE = 1;
    static final EntityDataAccessor<Byte> DATA_WINDS =
            SynchedEntityData.defineId(Szayelaporro.class, EntityDataSerializers.BYTE);
    /** The cut of his uniform, and his robe, with nothing on the legs he then has not. Declared before his row. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("szayelaporro_uniform")),
            ROBE = new ArmorMaterial.Layer(BleachMod.id("szayelaporro_uniform"), "_released", false);
    /**
     * The eighth seat, an Adjuchas's origin, and 1,700 maximum reiryoku, between Aaroniero's and Grimmjow's, as his health
     * is ({@code [bosses.espada] szayelaporro_health}). His bar is pink, and his ground is his laboratory. His number's
     * place was never shown, so no mark is drawn on him. Fornicarás's name is in the pink of his hair, drawn in the
     * Arrancar blade's model 4, for 3 is Aaroniero's Nejibana. His one release comes at half his health and leaves him
     * less than he had, 0.85 of it, for his power is in his arts; his bar is purple from then on. His numbers are a
     * Privaron Espada's in both forms, and he never fires the Gran Rey Cero.
     */
    public static final Row ROW = new Row(8, HollowTier.ADJUCHAS, 1_700.0F, BleachConfig.SZAYELAPORRO_HEALTH,
            BossEvent.BossBarColor.PINK, BossEvent.BossBarColor.PURPLE, EspadaGround.SZAYELAPORRO,
            new Look(-1, null, UNIFORM, ROBE, "fornicaras", 0xE58FB4, 4, 8), List.of(RELEASE_SHARE), 0.85F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** His engine, once he has had one, still known when it is broken; null before. Server side only. */
    @Nullable
    private SealEngine engine;
    /** Lumina and Verona, likewise. */
    private final EspadaServant[] servants = new EspadaServant[2];
    /** Whether he has drawn each in yet, whatever came of it: once each for each body of his, though it be set again. */
    private final boolean[] drawn = new boolean[2];
    /** The last he drew in, on its way or not. Server side only. */
    @Nullable
    private EspadaServant light;
    /** Whether his black rain gathers now. Server side only. */
    boolean raining;
    /** The age at which his wings begin to open, on a client: from the first for one who was not there to see him release. */
    private int opensAt = -OPENING;
    /** The same for the one he draws back alone, from when it was drawn or let close. */
    private int drawnAt = -OPENING;

    public Szayelaporro(EntityType<? extends Szayelaporro> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new MendGoal(this));
        goalSelector.addGoal(1, new BlackRainGoal(this));
        goalSelector.addGoal(1, new TeatroGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WINDS, NOTHING);
    }

    /** His first wing draws back from now, or closes and opens again. */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_WINDS.equals(key)) {
            drawnAt = tickCount;
        }
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isReleased() ? RELEASED_SIZE : super.getDefaultDimensions(pose);
    }

    @Override
    protected void formChanged() {
        refreshDimensions();
    }

    /** With his wings, which reach well past his box, so that they never go from view before him. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return isReleased() ? getBoundingBox().inflate(1.6) : super.getBoundingBoxForCulling();
    }

    /**
     * As he calls it his blade goes in a flash of its pink, his engine goes dark if it stands, and Lumina and Verona go,
     * one that is a light too: all in the one step, so that a soul on his ground may release from the next moment.
     */
    @Override
    public void release(int untouchableTicks) {
        boolean sealed = !isReleased();
        super.release(untouchableTicks);
        if (!sealed || !isReleased() || !(level() instanceof ServerLevel server)) {
            return;
        }
        if (untouchableTicks > 0) {
            server.broadcastEntityEvent(this, WRAPPED);
        }
        Vec3 hand = hand(getMainArm(), 1.0F);
        SpiritSenses.particles(server, ResurreccionEvents.dust(ROW.look().bladeColour()), hand.x, hand.y, hand.z, 30, 0.15,
                0.5, 0.15, 0.0);
        for (EspadaServant servant : servants) {
            if (servant != null) {
                servant.vanish();
            }
        }
        if (engine != null && engine.isAlive()) {
            engine.goDark();
            say(hearers(server), "switch");
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == WRAPPED) {
            opensAt = tickCount + RELEASE_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How far this wing is open at this age, or drawn back, from 0, wrapped about him or open, to 1. Client side. */
    public float unfolded(float age, int wing) {
        return Mth.clamp((age - (wing == 0 ? Math.max(opensAt, drawnAt) : opensAt)) / OPENING, 0.0F, 1.0F);
    }

    /** {@link #NOTHING} or {@link #TITERE}. Both sides. */
    public byte winds() {
        return entityData.get(DATA_WINDS);
    }

    /** While his wing is drawn back or, as the server alone knows, a light comes to him or his rain gathers; never held. */
    @Override
    public boolean windingUp() {
        return (winds() != NOTHING || raining || light != null && light.isAlive() && light.isLight())
                && !BakudoEffect.held(this);
    }

    /** Neither: what he draws back is a wing. */
    @Override
    public boolean raisesArm(boolean main) {
        return false;
    }

    @Override
    protected void endWindUp() {
        entityData.set(DATA_WINDS, NOTHING);
        raining = false;
        if (light != null) {
            light.letGo();
        }
    }

    /** Whom he hunts that sees spirits, on his ground or, where he keeps none, within 16 blocks: this one's nearest first. */
    List<ServerPlayer> souls(Entity near) {
        return level() instanceof ServerLevel server ? server.players().stream().filter(soul -> hunts(soul)
                        && SoulLogic.seesSpirits(soul) && (standsOnGround(soul) || distanceToSqr(soul) <= 256.0))
                .sorted(Comparator.comparingDouble(soul -> soul.distanceToSqr(near))).toList() : List.of();
    }

    /** At his post, the kept body furnishes his laboratory: one a command makes has nothing of it, wherever it stands. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Vec3 place = HuecoMundoPlan.SZAYELAPORRO_ENGINE;
        if (tickCount % 20 == 0 && level() instanceof ServerLevel server && standsOnGround(this)
                && EspadaKeeper.keeping(this) != null && server.isPositionEntityTicking(BlockPos.containing(place))) {
            furnish(server, place, SealEngine.GROUND, HuecoMundoPlan.SZAYELAPORRO_LUMINA,
                    HuecoMundoPlan.SZAYELAPORRO_VERONA);
        }
    }

    /**
     * Sets his Sealing Engine here, with this reach in blocks or {@link SealEngine#GROUND}: once for each body of his, so
     * that one broken stays broken for the whole fight. Only one that went with its chunk, while he did not, is set again.
     * The engine set, or null for none: he has had his, or {@code szayelaporro_seal} is off.
     * Lumina and then Verona are set at these places, if any, by the same rule but for that key. Released, he sets nothing.
     */
    @Nullable
    public SealEngine furnish(ServerLevel level, Vec3 at, double reach, Vec3... places) {
        if (isReleased()) {
            return null;
        }
        for (int i = 0; i < places.length; i++) {
            if (due(servants[i])) {
                servants[i] = new EspadaServant(ModEntities.ESPADA_SERVANT.get(), level);
                servants[i].setUp(this, places[i], i == 1);
                level.addFreshEntity(servants[i]);
            }
        }
        if (!due(engine) || !BleachConfig.get(BleachConfig.SZAYELAPORRO_SEAL)) {
            return null;
        }
        engine = new SealEngine(ModEntities.SEAL_ENGINE.get(), level);
        engine.setUp(this, at, reach);
        return level.addFreshEntity(engine) ? engine : null;
    }

    /** Whether he has had none of this, or his last went with its chunk alone. */
    private static boolean due(@Nullable EspadaCreature last) {
        return last == null || last.getRemovalReason() == RemovalReason.UNLOADED_TO_CHUNK;
    }

    /**
     * How he mends himself, sealed and at {@link #SHARE} of his health or under: he calls Lumina, and after his wait Verona,
     * and stands while the one called crosses to his free hand as a light. As it reaches him it is gone, and he is healed.
     * A blow that frees it stops him, and so does a Bakudō or all else that stops an art of the frame's: the light is let
     * go then, and nothing mends him.
     */
    public static final class MendGoal extends WindUpGoal {
        /** The share of his health at or under which he does. */
        public static final float SHARE = 0.7F;
        private final Szayelaporro his;

        MendGoal(Szayelaporro his) {
            super(his, BleachConfig.SZAYELAPORRO_MEND_SECONDS, BleachConfig.SZAYELAPORRO_MEND_TICKS);
            this.his = his;
        }

        /** Which he would call now, Lumina first: one he has not drawn in, and that lives. -1 for none. */
        private int next() {
            for (int i = 0; i < his.servants.length; i++) {
                if (!his.drawn[i] && his.servants[i] != null && his.servants[i].isAlive()) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        protected boolean mayBegin(LivingEntity target) {
            return !his.isReleased() && his.getHealth() <= his.getMaxHealth() * SHARE && next() >= 0
                    && !BakudoEffect.held(his) && BleachConfig.get(BleachConfig.SZAYELAPORRO_MEND_HEALTH) > 0.0;
        }

        @Override
        protected void begins() {
            int next = next();
            if (next >= 0 && his.level() instanceof ServerLevel server) {
                his.drawn[next] = true;
                his.light = his.servants[next];
                his.light.drawIn(BleachConfig.get(BleachConfig.SZAYELAPORRO_MEND_TICKS));
                his.say(his.hearers(server), next == 0 ? "mend_lumina" : "mend_verona");
                his.light.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 1.0F);
            }
        }

        @Override
        protected void winds(int ticks) {
            his.light.cross(his.hand(his.getMainArm().getOpposite(), 1.0F));
        }

        /** Never to whole, which would forget the harm done him ({@link NamedEspada#everySecond}): a point short of it. */
        @Override
        protected void loose(Vec3 way) {
            his.light.discard();
            his.heal(Math.min((float) BleachConfig.get(BleachConfig.SZAYELAPORRO_MEND_HEALTH),
                    his.getMaxHealth() - 1.0F - his.getHealth()));
        }
    }
}
