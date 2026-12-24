package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Szayelaporro Granz, the Octava Espada: pink hair to his shoulders, a spectacle frame with no lenses, a high collar with
 * three stripes over a long coat of the Arrancar's white, white gloves, and his sealed blade, Fornicarás, in his hand. He
 * is kept at his post in his laboratory under the halls' floor ({@code EspadaKeeper.SZAYELAPORRO}), and an operator's
 * summons may make another. He fights with what every Arrancar NPC has, and mends himself ({@link MendGoal}).
 */
public class Szayelaporro extends NamedEspada {
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("szayelaporro_uniform"));
    /**
     * The eighth seat, an Adjuchas's origin, and 1,700 maximum reiryoku, between Aaroniero's and Grimmjow's, as his health
     * is ({@code [bosses.espada] szayelaporro_health}). His bar is pink, and his ground is his laboratory. His number's
     * place was never shown, so no mark is drawn on him. Fornicarás's name is in the pink of his hair, drawn in the
     * Arrancar blade's model 4, for 3 is Aaroniero's Nejibana. He names no release, so he is one phase, whole to his fall.
     * His numbers are a Privaron Espada's, and he never fires the Gran Rey Cero.
     */
    public static final Row ROW = new Row(8, HollowTier.ADJUCHAS, 1_700.0F, BleachConfig.SZAYELAPORRO_HEALTH,
            BossEvent.BossBarColor.PINK, BossEvent.BossBarColor.PURPLE, EspadaGround.SZAYELAPORRO,
            new Look(-1, null, UNIFORM, UNIFORM, "fornicaras", 0xE58FB4, 4, 8), List.of(), 1.0F,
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
    }

    /** While a light is on its way to him, and no Bakudō holds him. On the server alone: he strikes no pose for it. */
    @Override
    public boolean windingUp() {
        return light != null && light.isAlive() && light.isLight() && !BakudoEffect.held(this);
    }

    @Override
    protected void endWindUp() {
        if (light != null) {
            light.letGo();
        }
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
     * Lumina and then Verona are set at these places, if any, by the same rule but for that key.
     */
    @Nullable
    public SealEngine furnish(ServerLevel level, Vec3 at, double reach, Vec3... places) {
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
