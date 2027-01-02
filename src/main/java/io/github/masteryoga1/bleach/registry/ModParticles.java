package io.github.masteryoga1.bleach.registry;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.garden.GardenTree;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's own particles. The first six are drawn, and so are the leaves; the rest are bursts, which draw nothing of their own but throw the
 * others on each client, so that a whole release costs the server one packet.
 */
public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, BleachMod.MODID);

    /** A lick of flame, that leans the way it goes. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> WISP = kind("wisp");
    /** A ball of light. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> GLOW = kind("glow");
    /** A streak along the way it goes. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> SPARK = kind("spark");
    /** A ring that bursts outwards across the way it is sent, or flat, if it is sent no way. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> RING = kind("ring");
    /** The mark of a cut. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> SLASH = kind("slash");
    /** Lightning from where it is to where it is sent. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> BOLT = kind("bolt");

    /** A power called out: rings, a flash, sparks, and a pillar of flame about a body. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> RELEASE = kind("release");
    /** Reiatsu that burns about a body for a while. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> AURA = kind("aura");
    /** Reiatsu drawn in to a body's hand. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> GATHER = kind("gather");
    /** What bursts where a power strikes. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> BLAST = kind("blast");
    /** What is left in the air by a step too fast to see, along the way it is sent. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> STEP = kind("step");

    /** A bone that comes up out of the ground the way it is sent, and goes back. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> SPIKE = kind("spike");
    /** A closed hand, and a star: each flies the way it is thrown, upright. */
    public static final DeferredHolder<ParticleType<?>, PowerParticle.Kind> FIST = kind("fist"), STAR = kind("star");

    /** Leaves on their way down from the garden's trees. */
    public static final Map<GardenTree, DeferredHolder<ParticleType<?>, SimpleParticleType>> FALLING = new EnumMap<>(GardenTree.class);

    static {
        for (GardenTree tree : GardenTree.values()) {
            FALLING.put(tree, PARTICLES.register(tree.falling(), () -> new SimpleParticleType(false)));
        }
    }

    private ModParticles() {
    }

    private static DeferredHolder<ParticleType<?>, PowerParticle.Kind> kind(String name) {
        return PARTICLES.register(name, PowerParticle.Kind::new);
    }
}
