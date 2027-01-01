package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * What a soul steps with in a {@link Race}: the quick step of its own kind, by its name, its look and its sound. How far it goes and
 * how soon the next one is ready is the same for all of them, so none is ahead by what it is. One whose kind has none is lent one.
 */
public enum RaceStep {
    SHUNPO(PowerTint.STEP, ModSounds.FLASH_STEP),
    SONIDO(PowerTint.SONIDO, ModSounds.SONIDO),
    HIRENKYAKU(PowerTint.REISHI, ModSounds.HIRENKYAKU),
    BRINGER_LIGHT(PowerTint.of(0x5FE07A), ModSounds.FLASH_STEP),
    POUNCE(PowerTint.of(0xA864FF), ModSounds.HOLLOW_POUNCE),
    LENT(PowerTint.of(0xFFC83A), ModSounds.FLASH_STEP);

    /** How far it goes, in blocks, and how many ticks there are from one to the next. */
    public static final double FAR = 10.0;
    public static final int WAIT = 20;
    private static final int STREAKS = 5;

    private static final IntFunction<RaceStep> BY_ID = ByIdMap.continuous(RaceStep::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, RaceStep> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, RaceStep::ordinal);

    private final PowerTint tint;
    private final Supplier<SoundEvent> sound;

    RaceStep(PowerTint tint, Supplier<SoundEvent> sound) {
        this.tint = tint;
        this.sound = sound;
    }

    /** That of this soul's kind, whether or not it has learnt it. */
    static RaceStep of(SoulData data) {
        return switch (SoulKind.of(data)) {
            case ARRANCAR -> SONIDO;
            case HOLLOW -> POUNCE;
            case SHINIGAMI -> SHUNPO;
            case QUINCY -> HIRENKYAKU;
            case FULLBRINGER -> BRINGER_LIGHT;
            default -> LENT;
        };
    }

    public MutableComponent title() {
        return Component.translatable("race_step.bleach." + name().toLowerCase(Locale.ROOT)).withColor(tint.colour());
    }

    /** The colour of it, as red, green and blue. */
    public int colour() {
        return tint.colour();
    }

    /** What it leaves in the air from here to there, for all to see and hear; its own soul hears it at once, where it is now. */
    void leaves(ServerLevel level, ServerPlayer soul, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from), along = way.normalize().scale(0.1);
        for (Vec3 end : new Vec3[] {from, to}) {
            level.sendParticles(PowerLooks.step(tint), end.x, end.y, end.z, 0, way.x, way.y, way.z, 1.0);
        }
        for (int i = 0; i < STREAKS; i++) {
            Vec3 at = from.add(way.scale((i + 0.5) / STREAKS)).add(0.0, 0.9, 0.0);
            level.sendParticles(tint.spark(0.5F, 7 + i), at.x, at.y, at.z, 0, along.x, along.y, along.z, 1.0);
        }
        level.playSound(soul, from.x, from.y, from.z, sound.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        soul.playNotifySound(sound.get(), SoundSource.PLAYERS, 0.6F, 1.0F);
    }
}
