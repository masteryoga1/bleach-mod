package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.Sonido;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Nakeem Grindina, Arrancar 14, of Grimmjow's Fracción: a fat giant with a fringe, half of his face under bone, who never
 * says a word and is far quicker than he looks. He never releases: he shoves, falls on his foe from above, and steps behind
 * it by Sonído, to strike from there.
 */
public class Nakeem extends Raider {
    public static final Art EMPUJE = new Art("empuje", true, false, 16, 7, 4, 0.0, 4.0, 7.0F),
            ESPALDA = new Art("espalda", true, false, 12, 17, 7, 2.5, 14.0, 8.0F),
            CAIDA = new Art("caida", true, false, 20, 30, 9, 3.0, 13.0, 9.0F);
    private static final List<Art> ARTS = List.of(CAIDA, ESPALDA, EMPUJE);
    public static final Row ROW = row("nakeem", 14, 900.0F, BossEvent.BossBarColor.GREEN);
    /** How large he is. */
    public static final double SIZE = 1.45;
    /** How long after his step the blow from behind comes, and how long before it his aim is fixed, in ticks. */
    public static final int LATER = 11, FIXED = 4;

    public Nakeem(EntityType<? extends Nakeem> type, Level level) {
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
    protected boolean giant() {
        return true;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void say(List<? extends Player> souls, String line) {
        tellOf(souls, line);
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, SoundEvents.RAVAGER_STEP, getSoundSource(), 2.0F, art == ESPALDA ? 1.0F : 0.5F, false);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        LivingEntity foe = getTarget();
        if (art == EMPUJE && ticks == 0) {
            shoves(server, art, way);
        } else if (art == ESPALDA && ticks < LATER && foe != null) {
            if (ticks == 0) {
                stepsBehind(server, foe);
            }
            if (ticks <= LATER - FIXED) {
                reaim(foe.getBoundingBox().getCenter().subtract(chest()));
            }
        } else if (art == ESPALDA && ticks == LATER) {
            shoves(server, art, way);
        } else if (art == CAIDA && leaps(art, ticks, 26, 0.75, 0.5)) {
            breaks(server, art, position(), 4.0, 0.7F, 0.3, 0.6F);
        }
    }

    private void shoves(ServerLevel server, Art art, Vec3 way) {
        SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_KNOCKBACK, getSoundSource(), 1.5F, 0.7F, false);
        sweep(server, art, BLOW, flat(way), 4.6, 80.0F, 1.8F);
    }

    /** Behind that foe's back, if there is room for him and ground under him; else he stays. */
    private void stepsBehind(ServerLevel server, LivingEntity foe) {
        Vec3 there = foe.position().subtract(flat(Vec3.directionFromRotation(0.0F, foe.getYRot())).scale(2.2));
        if (server.noCollision(this, getDimensions(getPose()).makeBoundingBox(there))
                && !server.noCollision(this, getDimensions(getPose()).makeBoundingBox(there.subtract(0.0, 1.0, 0.0)))) {
            Sonido.effects(server, position());
            teleportTo(there.x, there.y, there.z);
            getNavigation().stop();
            Sonido.effects(server, there);
        }
    }
}
