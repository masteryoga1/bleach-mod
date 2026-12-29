package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Emilou Apacci, Arrancar 54, the hot-headed one of Harribel's Tres Bestias. Sealed, Cierva is a ring of steel over each
 * wrist, and she throws one out and has it back. Released she is half a deer: she puts her antlers down and runs who stands
 * far off up into the air, and kicks who stands near.
 */
public class Apacci extends Fraccion {
    public static final Art ARO = new Art("aro", true, false, 14, 20, 4, 2.5, 10.0, 5.0F),
            CORNADA = new Art("cornada", false, true, 18, 14, 6, 2.5, 12.0, 8.0F),
            COZ = new Art("coz", false, true, 11, 6, 3, 0.0, 3.5, 6.0F);
    private static final List<Art> ARTS = List.of(ARO, COZ, CORNADA);
    public static final Row ROW = row("apacci", 54, 900.0F, BleachConfig.HARRIBEL_BESTIAS_HEALTH, BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarColor.RED, EspadaGround.HARRIBEL, "cierva", 0x6F9BE8);
    /** When her ring turns back: once a foe it struck on its way out can be harmed again. */
    public static final int RETURN = 11;

    public Apacci(EntityType<? extends Apacci> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected Vec3 place() {
        return new Vec3(-4.0, 0.0, -3.0);
    }

    @Override
    protected String milestone() {
        return Milestones.TRES_BESTIAS;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art == ARO ? SoundEvents.CHAIN_PLACE : SoundEvents.GOAT_PREPARE_RAM, getSoundSource(), 1.0F,
                    art == CORNADA ? 0.8F : 1.3F, false);
        }
        if (art == CORNADA && ticks % 6 == 0) { // She paws the ground.
            SpiritSenses.particles(server, ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 3, 0.2, 0.0, 0.2, 0.02);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == ARO && (ticks == 0 || ticks == RETURN)) {
            harmed().clear();
            SpiritSenses.play(this, ticks == 0 ? SoundEvents.TRIDENT_RIPTIDE_1.value() : SoundEvents.TRIDENT_RETURN, getSoundSource(),
                    0.7F, 1.6F, false);
            Vec3 from = chest(), to = line(server, art, BLOW, from, way, ticks == 0 ? 10.5 : span(), 0.6, 0.3F, foe -> false);
            setSpan(Math.max(1.0, to.distanceTo(from)));
        } else if (art == CORNADA && harmed().isEmpty()) {
            // Straight on until she has caught someone, and up it goes.
            dash(way, 0.95, 0.0);
            toss(sweep(server, art, BLOW, flat(way), 3.2, 80.0F, 0.4F), 0.75);
        } else if (art == COZ && ticks < 3) {
            if (ticks == 0) {
                SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_KNOCKBACK, getSoundSource(), 1.2F, 0.8F, false);
            }
            toss(sweep(server, art, BLOW, flat(way), 4.0, 70.0F, 1.6F), 0.25);
        }
    }

    /** Throws these up, this fast. */
    private static void toss(List<LivingEntity> struck, double up) {
        for (LivingEntity foe : struck) {
            foe.setDeltaMovement(foe.getDeltaMovement().add(0.0, up, 0.0));
            foe.hurtMarked = true;
        }
    }
}
