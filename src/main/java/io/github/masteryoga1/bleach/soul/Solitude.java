package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BurntDead;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.PackMaster;
import io.github.masteryoga1.bleach.entity.PackWolf;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Solitude, Starrk's: wolves of light leap out of their bearer, run at its foes and burst upon them, each at another once its
 * own has fallen. In the second release there are twice as many.
 */
final class Solitude implements AspectArt {
    static final AspectArt ART = new Solitude();
    private static final double REACH = 24.0, NEXT = 16.0;
    private static final float ARC = 140.0F;
    private static final int WOLVES = 3, FULL_WOLVES = 6;
    /** Ticks from one crouch at a foe to the next, so that each burst counts; and degrees between two that go for one foe. */
    private static final int APART = 10;
    private static final float SIDES = 50.0F;

    private Solitude() {
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        // All round, about a line straight up: about another it may lose what is right behind.
        List<LivingEntity> foes = CeroBeam.inCone(level, bearer, bearer.getEyePosition(), full ? new Vec3(0.0, 1.0, 0.0)
                : bearer.getLookAngle(), REACH, full ? 360.0F : ARC);
        if (foes.isEmpty()) {
            return Component.translatable("message.bleach.aspect.nobody");
        }
        Pack pack = new Pack(bearer, AspectLogic.harm(data, DeathAspect.SOLITUDE, full),
                now + Math.round(BleachConfig.get(BleachConfig.SOLITUDE_SECONDS) * 20.0));
        data.going = pack;
        int wolves = full ? FULL_WOLVES : WOLVES;
        for (int i = 0; i < wolves; i++) {
            LivingEntity foe = foes.get(i % foes.size());
            Vec3 back = bearer.position().subtract(foe.position());
            float toBearer = (float) (Mth.atan2(back.z, back.x) * Mth.RAD_TO_DEG) - 90.0F;
            pack.wolves.add(PackWolf.send(pack, foe.getId(), Vec3.directionFromRotation(0.0F, bearer.getYRot() + i * 360.0F / wolves).scale(1.2))
                    .from(toBearer + (i / foes.size() % 2 == 0 ? 1 : -1) * SIDES * ((i / foes.size() + 1) / 2)));
        }
        bearer.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(bearer, SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 1.5F, 0.9F, false);
        return null;
    }

    private static final class Pack implements Going, PackMaster {
        private final Player bearer;
        private final float harm;
        private final long until;
        private final List<PackWolf> wolves = new ArrayList<>();
        /** When a wolf may next crouch at each. */
        private final Map<LivingEntity, Long> crouches = new WeakHashMap<>();

        private Pack(Player bearer, float harm, long until) {
            this.bearer = bearer;
            this.harm = harm;
            this.until = until;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            return hasPack() && wolves.stream().anyMatch(PackWolf::isAlive);
        }

        @Override
        public boolean needsArms() {
            return false;
        }

        @Override
        public void ended(Player bearer) {
            for (PackWolf wolf : wolves) {
                if (wolf.isAlive() && wolf.level() instanceof ServerLevel level) {
                    motes(level, wolf.getBoundingBox().getCenter(), 30, 0.3);
                    wolf.discard();
                }
            }
        }

        @Override
        public LivingEntity body() {
            return bearer;
        }

        @Override
        public boolean hasPack() {
            return bearer.level().getGameTime() < until;
        }

        @Override
        public boolean canAttack(LivingEntity soul) {
            return soul.isAlive() && CeroBeam.mayStrike(bearer, soul);
        }

        /** The nearest foe, of those that no fewer than another are after. */
        @Override
        @Nullable
        public LivingEntity another(PackWolf wolf) {
            return SpiritProjectiles.creaturesIn(wolf.level(), wolf.getBoundingBox().inflate(NEXT),
                            each -> canAttack(each) && BurntDead.isFoe(bearer, each)).stream()
                    .min(Comparator.<LivingEntity>comparingLong(each -> wolves.stream().filter(other -> other != wolf && other.isAlive()
                            && other.soul() == each.getId()).count()).thenComparingDouble(wolf::distanceToSqr)).orElse(null);
        }

        @Override
        public boolean mayLand(ServerLevel server, Vec3 at) {
            return server.isLoaded(BlockPos.containing(at));
        }

        @Override
        public boolean crouchAt(LivingEntity soul) {
            long now = bearer.level().getGameTime();
            if (now < crouches.getOrDefault(soul, now)) {
                return false;
            }
            crouches.put(soul, now + APART);
            return true;
        }

        @Override
        public void motes(ServerLevel server, Vec3 at, int count, double out) {
            SpiritSenses.particles(server, AspectEvents.dust(DeathAspect.SOLITUDE, 1.0F), at.x, at.y, at.z, count, out, out, out, 0.0);
        }

        @Override
        public float wolfHarm() {
            return harm;
        }
    }
}
