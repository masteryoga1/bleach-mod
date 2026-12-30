package io.github.masteryoga1.bleach.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * One of the mod's own particles ({@link ModParticles}): a flame, a spark or a ring of power, or a burst that throws many of
 * them. Each has the colour of the power it is of and the colour of its core, lighter than that, or black for a dark power;
 * {@link PowerTint} makes both from one.
 *
 * @param size how big it is, in blocks: half of what it is wide, for one that is drawn, and how strong it is for a burst
 * @param life how many ticks it lasts
 */
public record PowerParticle(Kind kind, int colour, int core, float size, int life) implements ParticleOptions {
    private static final float MAX_SIZE = 32.0F;
    private static final int MAX_LIFE = 200;

    public PowerParticle {
        colour &= 0xFFFFFF;
        core &= 0xFFFFFF;
        size = Math.clamp(size, 0.01F, MAX_SIZE);
        life = Math.clamp(life, 1, MAX_LIFE);
    }

    @Override
    public ParticleType<?> getType() {
        return kind;
    }

    /** Whether it is of a dark power, whose core is darker than its rim. */
    public boolean dark() {
        return weight(core) < weight(colour);
    }

    private static int weight(int colour) {
        return (colour >> 16 & 0xFF) + (colour >> 8 & 0xFF) + (colour & 0xFF);
    }

    /** A kind of these, with how it is written in a command and sent. */
    public static final class Kind extends ParticleType<PowerParticle> {
        private final MapCodec<PowerParticle> codec = RecordCodecBuilder.mapCodec(fields -> fields.group(
                Codec.INT.fieldOf("colour").forGetter(PowerParticle::colour),
                Codec.INT.optionalFieldOf("core", 0xFFFFFF).forGetter(PowerParticle::core),
                Codec.floatRange(0.01F, MAX_SIZE).optionalFieldOf("size", 1.0F).forGetter(PowerParticle::size),
                Codec.intRange(1, MAX_LIFE).optionalFieldOf("life", 20).forGetter(PowerParticle::life))
                .apply(fields, (colour, core, size, life) -> new PowerParticle(this, colour, core, size, life)));
        private final StreamCodec<RegistryFriendlyByteBuf, PowerParticle> streamCodec = StreamCodec.composite(
                ByteBufCodecs.INT, PowerParticle::colour,
                ByteBufCodecs.INT, PowerParticle::core,
                ByteBufCodecs.FLOAT, PowerParticle::size,
                ByteBufCodecs.VAR_INT, PowerParticle::life,
                (colour, core, size, life) -> new PowerParticle(this, colour, core, size, life));

        Kind() {
            super(false);
        }

        @Override
        public MapCodec<PowerParticle> codec() {
            return codec;
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, PowerParticle> streamCodec() {
            return streamCodec;
        }
    }
}
