package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Di Roy Rinker, Arrancar 16, of Grimmjow's Fracción: small, bent and greedy, a helm of bone on his head as broad as a hammer
 * shark's, and a grin full of teeth. The least of the five, he never releases: he claws twice over, and leaps on his foe.
 */
public class DiRoy extends Raider {
    public static final Art GARRAS = new Art("garras", true, false, 11, 18, 3, 0.0, 3.4, 4.5F),
            SALTO = new Art("salto", true, false, 15, 24, 6, 2.0, 11.0, 7.0F);
    private static final List<Art> ARTS = List.of(SALTO, GARRAS);
    public static final Row ROW = row("di_roy", 16, 750.0F, BossEvent.BossBarColor.WHITE);
    /** How large he is, and from one of his claws to the other, in ticks. */
    public static final double SIZE = 0.9;
    public static final int OTHER = 11;

    public DiRoy(EntityType<? extends DiRoy> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected double size() {
        return SIZE;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, SoundEvents.FOX_AGGRO, getSoundSource(), 1.5F, 0.7F, false);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == GARRAS) {
            LivingEntity foe = getTarget();
            if (ticks == OTHER - 4 && foe != null) {
                reaim(foe.getBoundingBox().getCenter().subtract(chest()));
            } else if (ticks == OTHER) {
                harmed().clear();
            }
            cuts(server, art, ticks % OTHER, way, 3.9, 90.0F, 0.3F, 1.5F);
        } else if (art == SALTO && leaps(art, ticks, 18, 0.5, 0.5)) {
            SpiritSenses.play(this, SoundEvents.FOX_BITE, getSoundSource(), 1.5F, 0.6F, false);
            breaks(server, art, position(), 2.2, 0.4F, 0.0, 1.5F);
        }
    }
}
