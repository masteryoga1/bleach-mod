package io.github.masteryoga1.bleach.entity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Yukio Hans Vorarlberna's Invaders Must Die, for himself: rows of {@link Invader}s come down the stage at a soul, side to
 * side and a step nearer, and while one of them is left next to nothing reaches him. Shot down to the last, they leave him
 * without a shield until the next wave.
 */
public final class InvadersMustDie extends XcutionStyle {
    public static final int COLUMNS = 4, ROWS = 2;
    private static final int FIRST = 50, NEXT = 260;
    private static final double APART = 2.6;
    /** What of a blow reaches him behind them. */
    private static final float SHIELDED = 0.2F;

    private final List<Invader> wave = new ArrayList<>();
    private long nextAt;
    private boolean up;

    InvadersMustDie(XcutionMember yukio) {
        super(yukio);
    }

    /** Those of the wave that are left. */
    public int left() {
        return wave.size();
    }

    @Override
    void tick(ServerLevel level, Player foe) {
        nextAt = nextAt == 0L ? now() + FIRST : nextAt;
        wave.removeIf(invader -> !invader.isAlive());
        if (up && wave.isEmpty()) {
            up = false;
            nextAt = now() + NEXT;
            open(NEXT / 2, false);
            show(word("down").copy().withStyle(ChatFormatting.GREEN), word("down.under"), 40);
            level.playSound(null, member.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.5F, 1.6F);
        } else if (!up && now() >= nextAt) {
            send(level, foe);
        }
        if (up && member.tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, member.getX(), member.getY() + 0.9, member.getZ(), 3, 0.5, 0.8, 0.5, 0.0);
        }
    }

    /** A wave sets out before him, towards his foe; public for the tests. */
    public void send(ServerLevel level, Player foe) {
        up = true;
        Vec3 way = foe.position().subtract(member.position()).multiply(1.0, 0.0, 1.0);
        way = way.lengthSqr() < 1.0 ? new Vec3(0.0, 0.0, 1.0) : way.normalize();
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                Vec3 at = member.position().add(way.scale(2.5 + row * 2.0)).add(side.scale((column - (COLUMNS - 1) / 2.0) * APART)).add(0.0, 0.7, 0.0);
                if (member.stage() != null) {
                    AABB room = member.stage().room().deflate(1.0);
                    at = new Vec3(Mth.clamp(at.x, room.minX, room.maxX), at.y, Mth.clamp(at.z, room.minZ, room.maxZ));
                }
                Invader invader = Invader.send(level, member, at, way, side, row);
                if (invader != null) {
                    wave.add(invader);
                }
            }
        }
        say("wave");
        level.playSound(null, member.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 1.6F);
    }

    @Override
    float taken(float harm) {
        return up ? harm * SHIELDED : super.taken(harm);
    }

    @Override
    MutableComponent named(Component name) {
        return up ? Component.translatable("bossbar.bleach.xcution.yukio", name, wave.size()) : super.named(name);
    }

    @Override
    void end() {
        wave.forEach(Invader::discard);
        wave.clear();
    }
}
