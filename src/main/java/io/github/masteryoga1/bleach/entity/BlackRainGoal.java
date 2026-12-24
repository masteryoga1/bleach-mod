package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Szayelaporro's black rain, released: a dark ring where each soul about him stands as his wind-up begins, the nearest
 * first and no more than his copies leave room for. The rings stay there, and as they close whoever still stands in its own
 * is copied ({@link SoulCopy}). What ends any art he winds up to ends it with no copy made. Public for the tests.
 */
public final class BlackRainGoal extends WindUpGoal {
    /** How far across the ground from a ring's middle its soul still stands in it. */
    private static final double RING = 1.5;
    /** The rain's colour, near black: its rings', and the drops' its copies leave. */
    static final int COLOUR = 0x120A16;
    private final Szayelaporro his;
    /** Each ring's middle, by its soul: none until his first rain, the one he says his line for. */
    private final Map<UUID, Vec3> rings = new HashMap<>();

    BlackRainGoal(Szayelaporro his) {
        super(his, BleachConfig.SZAYELAPORRO_RAIN_SECONDS, BleachConfig.SZAYELAPORRO_RAIN_WIND_UP_TICKS);
        this.his = his;
    }

    /** The souls he would ring now: none that has a copy standing. */
    private List<ServerPlayer> due() {
        List<UUID> copied = SoulCopy.copied(his);
        return his.souls(his).stream().filter(soul -> !copied.contains(soul.getUUID()))
                .limit(Math.max(0, BleachConfig.get(BleachConfig.SZAYELAPORRO_COPIES) - copied.size())).toList();
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return his.isReleased() && !BakudoEffect.held(his) && !due().isEmpty();
    }

    @Override
    protected void begins() {
        if (rings.isEmpty()) {
            his.say(his.hearers((ServerLevel) his.level()), "rain");
        }
        rings.clear();
        due().forEach(soul -> rings.put(soul.getUUID(), soul.position()));
        his.raining = true;
        his.playSound(SoundEvents.WEATHER_RAIN, 2.0F, 0.5F);
    }

    /** Four points run round each ring, as wide as it holds a soul. */
    @Override
    protected void winds(int ticks) {
        rings.values().forEach(ring -> {
            for (int i = 0; i < 4; i++) {
                Vec3 at = ring.add(Vec3.directionFromRotation(0.0F, ticks * 17.0F + i * 90.0F).scale(RING));
                SpiritSenses.particles((ServerLevel) his.level(), ResurreccionEvents.dust(COLOUR), at.x, at.y + 0.1, at.z,
                        1, 0.0, 0.0, 0.0, 0.0);
            }
        });
    }

    /** A jump out of a ring as it closes is no way out: only 2 blocks up or down is. */
    @Override
    protected void loose(Vec3 way) {
        for (ServerPlayer soul : his.souls(his)) {
            Vec3 ring = rings.get(soul.getUUID());
            if (ring != null && Math.abs(soul.getY() - ring.y) < 2.0
                    && soul.position().subtract(ring).horizontalDistanceSqr() <= RING * RING) {
                SoulCopy.of(his, soul, ring);
            }
        }
    }
}
