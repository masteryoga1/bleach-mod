package io.github.masteryoga1.bleach.soul;

import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What Konjiki Ashisogi Jizō does at a word: charge, the blades of its chest out, through all before it; or be born again
 * twice as great, out of itself, for a while. Either is over as it goes, and neither keeps its wielder from anything.
 */
record KonjikiArt(String id, double cost, int waitSeconds) implements BankaiArt {
    static final BankaiArt TOTSUGEKI = new KonjikiArt("totsugeki", 0.18, 20),
            MAKAI_FUKUIN_SHOTAI = new KonjikiArt("makai_fukuin_shotai", 0.4, 150);

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return !Ashisogi.by(wielder, data) || !data.konjiki.minds(wielder) ? ShikaiEvents.Result.NO_KONJIKI
                : data.konjiki.isBeingBorn() ? ShikaiEvents.Result.BUSY : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        if (this == MAKAI_FUKUIN_SHOTAI) {
            data.konjiki.bear();
        } else {
            Vec3 way = Ashisogi.seen(wielder).subtract(data.konjiki.position()).multiply(1.0, 0.0, 1.0);
            data.konjiki.charge(way.lengthSqr() < 1.0 ? Vec3.directionFromRotation(0.0F, wielder.getYRot()) : way.normalize());
        }
        SpiritSenses.play(data.konjiki, SoundEvents.GHAST_SCREAM, SoundSource.PLAYERS, 1.2F, 1.5F, false);
    }
}
