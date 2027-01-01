package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.registry.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.CherryParticle;
import net.minecraft.client.particle.SpriteSet;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** A leaf on its way down from one of the garden's trees: vanilla's cherry petal, a little bigger. */
final class FallingLeaf extends CherryParticle {
    private FallingLeaf(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, sprites);
        quadSize *= 1.35F;
    }

    static void register(RegisterParticleProvidersEvent event) {
        ModParticles.FALLING.values().forEach(falling -> event.registerSpriteSet(falling.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> new FallingLeaf(level, x, y, z, sprites)));
    }
}
