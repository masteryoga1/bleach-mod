package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Szayelaporro's Teatro de Títere, released: he calls it, a wing draws back, and as his wind-up ends it closes and opens on
 * the nearest soul then before him ({@link #before}). The wing harms nobody: beside him hangs a doll of that soul, and
 * what comes of it is the doll's ({@link TitereDoll}). While one hangs he begins no other. Public for the tests.
 */
public final class TeatroGoal extends WindUpGoal {
    /** How far before him the wing closes, in blocks, and over what arc, in degrees. */
    private static final float REACH = 5.0F, ARC = 120.0F;
    private final Szayelaporro his;

    TeatroGoal(Szayelaporro his) {
        super(his, BleachConfig.SZAYELAPORRO_TITERE_SECONDS, BleachConfig.SZAYELAPORRO_TITERE_WIND_UP_TICKS);
        this.his = his;
    }

    /** Whom the wing takes if it closes this way now: the nearest soul he hunts that is in the open from him, or null. */
    @Nullable
    public static ServerPlayer before(Szayelaporro his, Vec3 way) {
        return his.level() instanceof ServerLevel server ? CeroBeam.inCone(server, his, his.getBoundingBox().getCenter(),
                new Vec3(way.x, 0.0, way.z), REACH, ARC).stream().filter(his.souls(his)::contains)
                .map(ServerPlayer.class::cast).findFirst().orElse(null) : null;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return his.isReleased() && !BakudoEffect.held(his) && BleachConfig.get(BleachConfig.SZAYELAPORRO_TITERE_SECONDS) != 0
                && before(his, target.position().subtract(his.position())) != null && TitereDoll.hanging(his).isEmpty();
    }

    @Override
    protected void begins() {
        his.getEntityData().set(Szayelaporro.DATA_WINDS, Szayelaporro.TITERE);
        his.say(his.hearers((ServerLevel) his.level()), "titere");
        his.playSound(SoundEvents.PHANTOM_FLAP, 2.0F, 0.6F);
    }

    /** The doll hangs at his right, the wing's side, or at his left if a wall is nearer him there than that. */
    @Override
    protected void loose(Vec3 way) {
        ServerPlayer soul = before(his, way);
        if (soul != null) {
            Vec3 foot = his.position().add(0.0, 0.8, 0.0), side = way.normalize().yRot(-Mth.HALF_PI).scale(1.4);
            Vec3 right = his.shortOfWall(foot.add(side), 1.0F), left = his.shortOfWall(foot.subtract(side), 1.0F);
            // From his eyes, where both lines begin: the longer of the two has the more room.
            Vec3 eyes = his.getEyePosition();
            TitereDoll.of(his, soul, left.distanceToSqr(eyes) > right.distanceToSqr(eyes) + 0.01 ? left : right);
            soul.displayClientMessage(Component.translatable("message.bleach.titere_doll", his.getDisplayName())
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }
}
