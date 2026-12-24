package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Szayelaporro Granz, the Octava Espada: pink hair to his shoulders, a spectacle frame with no lenses, a high collar with
 * three stripes over a long coat of the Arrancar's white, white gloves, and his sealed blade, Fornicarás, in his hand. He
 * is kept at his post in his laboratory under the halls' floor ({@code EspadaKeeper.SZAYELAPORRO}), and an operator's
 * summons may make another. He fights with what every Arrancar NPC has and no art of his own.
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

    public Szayelaporro(EntityType<? extends Szayelaporro> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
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
}
