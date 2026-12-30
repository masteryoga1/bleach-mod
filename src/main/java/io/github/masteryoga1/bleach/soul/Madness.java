package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.TitereDoll;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Madness, Szayelaporro's Teatro de Títere: a doll of whom its bearer looks at hangs by its hand, and it breaks it piece by
 * piece; what it breaks, breaks within the foe, wherever that hides. In the second release it makes dolls of three at once.
 */
final class Madness implements AspectArt {
    static final AspectArt ART = new Madness();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(TitereDoll.DAMAGE, true, 1);
    private static final double REACH = 20.0, LEASH = 40.0;
    private static final int MOST = 1, FULL_MOST = 3;
    /** Ticks from one piece to the next, and how long what each leaves lasts. */
    private static final int EACH = 16, LASTS = 120;
    /** Where the dolls hang: ahead, to the right and over the feet, in shares of the bearer's own height. */
    private static final double[][] HANG = {{0.7, 0.45, 0.45}, {0.7, -0.45, 0.45}, {0.95, 0.0, 0.05}};
    private static final float THIN = 0.03F;
    private static final int SEEN = 6;

    private Madness() {
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        List<LivingEntity> seen = AspectEvents.looked(level, bearer, REACH, full ? FULL_MOST : MOST);
        if (seen.isEmpty()) {
            return Component.translatable("message.bleach.aspect.nobody");
        }
        Dolls dolls = new Dolls(full);
        for (LivingEntity each : seen) {
            int place = dolls.held.size();
            dolls.held.add(new Held(TitereDoll.inHandOf(bearer, hangs(bearer, place)), each, place));
        }
        data.going = dolls;
        bearer.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(bearer, ModSounds.TITERE_DOLL_FREED.get(), SoundSource.PLAYERS, 1.2F, 0.6F, false);
        return null;
    }

    private static Vec3 hangs(Player bearer, int place) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, bearer.getYRot()), right = new Vec3(-ahead.z, 0.0, ahead.x);
        double size = bearer.getBbHeight();
        return bearer.position().add(ahead.scale(HANG[place][0] * size)).add(right.scale(HANG[place][1] * size))
                .add(0.0, HANG[place][2] * size, 0.0);
    }

    /** One doll, whose it is, and which of the places it hangs at. */
    private record Held(TitereDoll doll, LivingEntity foe, int place) {
    }

    private static final class Dolls implements Going {
        private final boolean full;
        private final List<Held> held = new ArrayList<>();
        private int age;

        private Dolls(boolean full) {
            this.full = full;
        }

        /** Struck out of its hand, or its foe gone, a doll is no more. */
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            boolean breaks = ++age % EACH == 0;
            held.removeIf(each -> {
                LivingEntity foe = each.foe;
                if (!each.doll.isAlive() || !foe.isAlive() || foe.isRemoved() || foe.level() != level
                        || bearer.distanceTo(foe) > LEASH || !CeroBeam.mayStrike(bearer, foe)) {
                    each.doll.vanish();
                    return true;
                }
                each.doll.holdAt(hangs(bearer, each.place), bearer.getYRot() + 180.0F);
                if (breaks) {
                    breaks(level, bearer, data, each);
                }
                return false;
            });
            if (breaks && !held.isEmpty()) {
                bearer.swing(InteractionHand.MAIN_HAND, true);
            }
            return !held.isEmpty() && age < EACH * TitereDoll.GEMS.size();
        }

        /** What it breaks hampers its foe even if something turned the harm. */
        private void breaks(ServerLevel level, Player bearer, SoulData data, Held each) {
            Vec3 at = each.foe.getBoundingBox().getCenter();
            each.foe.addEffect(new MobEffectInstance(each.doll.breaks(), LASTS, full ? 1 : 0), bearer);
            BankaiArts.strikeBeside(level, bearer, each.foe, KIND, at, AspectLogic.harm(data, DeathAspect.MADNESS, full));
            CeroBeam.trace(level, null, new CeroBeam.Shot(each.doll.getBoundingBox().getCenter(), at, false, false, List.of(), 0),
                    THIN, DeathAspect.MADNESS.colour(), SEEN);
            SpiritSenses.particles(level, ParticleTypes.DAMAGE_INDICATOR, at.x, at.y, at.z, 6, 0.3, 0.3, 0.3, 0.1);
            SpiritSenses.particles(level, AspectEvents.dust(DeathAspect.MADNESS, 1.2F), at.x, at.y, at.z, 16, 0.3, 0.5, 0.3, 0.0);
        }

        @Override
        public void ended(Player bearer) {
            held.forEach(each -> each.doll.vanish());
        }
    }
}
