package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Mayuri's own Konjiki Ashisogi Jizō in a fight in the training hall: to a client the same as any wielder's, but on the server
 * it crawls at his side and breathes when he bids it. Whom that strikes is his art's ({@link CaptainArt#BREATH}).
 */
final class HallKonjiki extends Konjiki {
    /** Where it keeps: so far behind him, and so far to his left; how fast it crawls, and turns; and from how far off it comes up anew. */
    private static final double BEHIND = 2.2, BESIDE = 2.6, PACE = 0.32, LEFT_BEHIND = 14.0;
    private static final float TURNS = 14.0F;
    private final Captain captain;

    private HallKonjiki(ServerLevel level, Captain captain) {
        super(ModEntities.KONJIKI.get(), level);
        this.captain = captain;
    }

    /** One come up at his side, added to the level. */
    static HallKonjiki of(ServerLevel level, Captain captain) {
        HallKonjiki konjiki = new HallKonjiki(level, captain);
        konjiki.comeUp(level);
        level.addFreshEntity(konjiki);
        level.playSound(null, konjiki.blockPosition(), SoundEvents.GHAST_WARN, SoundSource.PLAYERS, 1.5F, 1.7F);
        return konjiki;
    }

    private void comeUp(ServerLevel level) {
        Vec3 at = place();
        moveTo(at.x, captain.getY(), at.z, captain.getYRot(), 0.0F);
        dust(level, 40, 1.2);
    }

    private Vec3 place() {
        Vec3 way = Vec3.directionFromRotation(0.0F, captain.getYRot());
        return captain.position().subtract(way.scale(BEHIND)).add(new Vec3(way.z, 0.0, -way.x).scale(BESIDE));
    }

    @Override
    protected void mind(ServerLevel level) {
        if (captain.isRemoved() || captain.level() != level || !captain.fights(captain.foe()) || captain.beaten()) {
            dust(level, 40, 1.2);
            discard();
            return;
        }
        Vec3 to = place().subtract(position());
        if (to.length() > LEFT_BEHIND) {
            comeUp(level);
            return;
        }
        double left = to.horizontalDistance();
        turn(captain.getYRot(), TURNS);
        crawl(left < 0.3 ? Vec3.ZERO : new Vec3(to.x, 0.0, to.z).normalize().scale(Math.min(PACE, left)));
    }

    /** It breathes out towards this spot; with its blades bared as it begins. */
    void breathes(ServerLevel level, Vec3 mark, boolean first) {
        if (first) {
            bare(level);
        }
        Vec3 way = mark.add(0.0, 1.0, 0.0).subtract(mouth()).normalize();
        for (int i = 0; i < 4; i++) {
            level.sendParticles(ParticleTypes.DRAGON_BREATH, mouth().x, mouth().y, mouth().z, 0, way.x, way.y, way.z, 0.25 + 0.12 * i);
        }
    }
}
