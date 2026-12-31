package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.registry.PowerParticle;
import io.github.masteryoga1.bleach.registry.PowerTint;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The bursts of power: each is a particle that is not seen itself, and for its life throws those that are
 * ({@link PowerParticles}). The small ones are thrown only near the camera and as the player's particle setting allows, so a
 * battle far off costs little; the rings, the flash and the lightning are seen from as far as the burst is.
 */
final class PowerBursts {
    private PowerBursts() {
    }

    /** What the bursts share. */
    private abstract static class Burst extends NoRenderParticle {
        final PowerParticle look;
        final PowerTint tint;
        final float strength;
        /** The way it was sent; for one that is about a body, not a way but that body's id. */
        final Vec3 way;

        Burst(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, PowerParticle look) {
            super(level, x, y, z);
            this.look = look;
            tint = new PowerTint(look.colour(), look.core());
            strength = look.size();
            way = new Vec3(dx, dy, dz);
            lifetime = look.life();
            hasPhysics = false;
        }

        @Override
        public void tick() {
            if (age >= lifetime) {
                remove();
            } else {
                throwAt(age++);
            }
        }

        /** What it throws at this tick of its life, the first of them 0. */
        abstract void throwAt(int tick);

        /** Thrown near the camera only, and fewer or none if the player has set it so. */
        void small(ParticleOptions what, double x, double y, double z, double dx, double dy, double dz) {
            level.addParticle(what, x, y, z, dx, dy, dz);
        }

        /** Thrown however far off it is. */
        void large(ParticleOptions what, double x, double y, double z, double dx, double dy, double dz) {
            level.addParticle(what, true, x, y, z, dx, dy, dz);
        }

        /** A number from this to that. */
        double from(double least, double most) {
            return least + (most - least) * random.nextDouble();
        }

        /** Some way at random, as likely as any other. */
        static Vec3 anyWay(RandomSource random) {
            double y = random.nextDouble() * 2.0 - 1.0, turn = random.nextDouble() * Math.PI * 2.0, flat = Math.sqrt(1.0 - y * y);
            return new Vec3(Math.cos(turn) * flat, y, Math.sin(turn) * flat);
        }

        /** The ground's own dust, driven outwards from here. */
        void dust(double x, double y, double z, double wide, int count, double speed) {
            BlockPos below = BlockPos.containing(x, y - 0.3, z);
            BlockState ground = level.getBlockState(below);
            if (ground.getRenderShape() == RenderShape.INVISIBLE) {
                return;
            }
            BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, ground);
            for (int i = 0; i < count; i++) {
                double turn = random.nextDouble() * Math.PI * 2.0, cos = Math.cos(turn), sin = Math.sin(turn);
                small(dust, x + cos * wide, y + 0.1, z + sin * wide, cos * speed, 0.15 + random.nextDouble() * 0.2, sin * speed);
            }
        }
    }

    /** A burst about a body, which goes where the body goes. Its way names the body: its id, in x. */
    private abstract static class BodyBurst extends Burst {
        @Nullable
        final LivingEntity body;

        BodyBurst(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, PowerParticle look) {
            super(level, x, y, z, dx, dy, dz, look);
            body = level.getEntity((int) Math.round(dx)) instanceof LivingEntity named && named.distanceToSqr(x, y, z) < 64.0 ? named : null;
        }

        @Override
        public void tick() {
            if (body != null) {
                if (body.isRemoved()) {
                    remove();
                    return;
                }
                setPos(body.getX(), body.getY(), body.getZ());
            }
            super.tick();
        }

        /** Half as wide as the body, and as tall. */
        double wide() {
            return body == null ? 0.3 : body.getBbWidth() * 0.5;
        }

        double tall() {
            return body == null ? 1.8 : body.getBbHeight();
        }

        /** Whether the one it comes from looks out of its own eyes, so that what stands about it would hide the fight from it. */
        boolean own() {
            Minecraft minecraft = Minecraft.getInstance();
            return body == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        }

        /** A flame that climbs about the body, turning as it goes, from so far out of its middle. */
        void flame(double out, double low, float size, double climb) {
            double turn = random.nextDouble() * Math.PI * 2.0, cos = Math.cos(turn), sin = Math.sin(turn), round = 0.045 * climb / 0.2;
            double carriedX = body == null ? 0.0 : (body.getX() - body.xo) * 0.6, carriedZ = body == null ? 0.0 : (body.getZ() - body.zo) * 0.6;
            small(tint.wisp(size, 9 + random.nextInt(7)), x + cos * out, y + low, z + sin * out,
                    carriedX - sin * round, climb * from(0.75, 1.25), carriedZ + cos * round);
        }
    }

    /** A power called out. At strength 1 it is a Shikai's, and near 2 a Bankai's, which has more rings, and lightning. */
    static final class Release extends BodyBurst {
        Release(PowerParticle look, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z, dx, dy, dz, look);
        }

        @Override
        void throwAt(int tick) {
            double root = Math.sqrt(strength), middle = y + tall() * 0.5;
            boolean great = strength >= 1.5F;
            if (tick == 0) {
                large(tint.glow(1.35F * strength, 7), x, middle, z, 0.0, 0.0, 0.0);
                large(tint.ring(2.4F * strength, 11 + Math.round(3.0F * strength)), x, y + 0.1, z, 0.0, 1.0, 0.0);
                int sparks = Math.min(40, Math.round(13 * strength)), flames = Math.min(36, Math.round(14 * strength));
                for (int i = 0; i < sparks; i++) {
                    Vec3 out = anyWay(random).scale(from(0.35, 0.75) * root);
                    small(tint.spark(0.55F, 7 + random.nextInt(6)), x, middle, z, out.x, Math.abs(out.y) * 0.8 + 0.05, out.z);
                }
                for (int i = 0; i < flames; i++) {
                    double turn = Math.PI * 2.0 * i / flames, cos = Math.cos(turn), sin = Math.sin(turn), speed = 0.2 * root * from(0.8, 1.2);
                    small(tint.wisp(0.42F * (float) root, 11 + random.nextInt(5)), x + cos * (wide() + 0.2), y + 0.25,
                            z + sin * (wide() + 0.2), cos * speed, 0.03, sin * speed);
                }
                dust(x, y, z, 0.6 * root, Math.min(30, Math.round(10 * strength)), 0.25 * root);
                PowerShake.from(x, y, z, strength);
            }
            if (great && (tick == 4 || tick == 9)) {
                large(tint.ring((tick == 4 ? 2.8F : 3.2F) * strength, 14), x, y + 0.1, z, 0.0, 1.0, 0.0);
                large(tint.glow(1.1F * strength, 6), x, middle, z, 0.0, 0.0, 0.0);
                dust(x, y, z, 1.6 * root, 12, 0.35 * root);
            }
            if (great && tick % 3 == 1 && tick < 20) {
                double turn = random.nextDouble() * Math.PI * 2.0, out = from(1.2, 2.1) * root;
                double fromX = Math.cos(turn) * out, fromZ = Math.sin(turn) * out, high = from(1.4, 2.6) * root;
                large(tint.bolt(0.11F * (float) root, 5), x + fromX, y + 0.05, z + fromZ, -fromX * 0.75, high, -fromZ * 0.75);
            }
            // The pillar is thickest at once and thins as the power settles.
            float left = 1.0F - (float) tick / lifetime;
            int climbing = Math.round((1.0F + 2.6F * strength) * (0.35F + 0.65F * left));
            // Out of its own eyes a soul sees it leap up, and then burn low.
            boolean low = tick > 4 && own();
            for (int i = 0; i < (low ? climbing / 2 : climbing); i++) {
                flame(wide() + from(0.05, 0.42) * root, low ? 0.05 : from(0.0, 0.5), (float) (from(0.34, 0.6) * (low ? 0.8 : root)), low ? 0.08 : 0.24 * root);
            }
            if (tick % 2 == 0) {
                double turn = random.nextDouble() * Math.PI * 2.0;
                small(tint.spark(0.4F, 10), x + Math.cos(turn) * wide() * 2.0, y + 0.2, z + Math.sin(turn) * wide() * 2.0, 0.0,
                        0.45 * root, 0.0);
            }
        }
    }

    /** Reiatsu that burns about a body as long as it is let out. At strength 1 a flame or so each tick. */
    static final class Aura extends BodyBurst {
        private float owed = random.nextFloat();

        Aura(PowerParticle look, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z, dx, dy, dz, look);
        }

        @Override
        void throwAt(int tick) {
            // Round the soul whose eyes these are it burns low, out of its sight of the fight.
            boolean own = own();
            owed += Math.min(4.0F, strength) * (own ? 0.5F : 1.0F);
            for (; owed >= 1.0F; owed--) {
                flame(wide() + from(0.02, 0.25), own ? 0.05 : from(0.0, tall() * 0.6), (float) from(0.24, 0.42) * (own ? 0.7F : 1.0F),
                        own ? 0.07 : 0.13);
            }
            if (!own && random.nextFloat() < 0.12F * strength) {
                Vec3 out = anyWay(random).scale(wide() + 0.35);
                small(tint.spark(0.3F, 8), x + out.x, y + tall() * 0.5 + out.y, z + out.z, 0.0, 0.18, 0.0);
            }
        }
    }

    /** Reiatsu drawn in to the hand that holds the blade, or to before the eyes of a body that holds nothing. */
    static final class Gather extends BodyBurst {
        Gather(PowerParticle look, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z, dx, dy, dz, look);
        }

        @Override
        void throwAt(int tick) {
            Vec3 hand = hand();
            int motes = 1 + Math.round(2.0F * strength);
            for (int i = 0; i < motes; i++) {
                Vec3 out = anyWay(random).scale(from(0.8, 1.3) * (0.7 + 0.5 * strength));
                int life = 6 + random.nextInt(4);
                // A spark slows as it goes, by the same share each tick: this much speed takes it just to the hand.
                double speed = (1.0 - 0.86) / (1.0 - Math.pow(0.86, life));
                small(tint.spark(0.34F, life), hand.x + out.x, hand.y + out.y, hand.z + out.z, -out.x * speed, -out.y * speed, -out.z * speed);
            }
            if (tick % 2 == 0) {
                small(tint.glow(0.22F + 0.3F * strength, 4), hand.x, hand.y, hand.z, 0.0, 0.0, 0.0);
            }
            if (random.nextFloat() < strength) {
                small(tint.wisp(0.2F + 0.16F * strength, 8), hand.x, hand.y, hand.z, from(-0.03, 0.03), 0.05, from(-0.03, 0.03));
            }
        }

        private Vec3 hand() {
            if (body == null) {
                return getPos();
            }
            Minecraft minecraft = Minecraft.getInstance();
            double side = body.getMainArm() == HumanoidArm.RIGHT ? 1.0 : -1.0;
            if (body == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson()) {
                Vec3 ahead = body.getLookAngle(), right = Vec3.directionFromRotation(0.0F, body.getYRot() + 90.0F);
                return body.getEyePosition().add(ahead.scale(1.5)).add(right.scale(0.85 * side)).add(0.0, -0.45, 0.0);
            }
            Vec3 ahead = Vec3.directionFromRotation(0.0F, body.yBodyRot), right = Vec3.directionFromRotation(0.0F, body.yBodyRot + 90.0F);
            return body.position().add(ahead.scale(wide() + 0.5)).add(right.scale(side * (wide() + 0.12))).add(0.0, tall() * 0.55, 0.0);
        }
    }

    /** What bursts where a power strikes: a flash, rings, sparks and flame every way. Its strength is about its radius. */
    static final class Blast extends Burst {
        Blast(PowerParticle look, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z, dx, dy, dz, look);
        }

        @Override
        void throwAt(int tick) {
            double root = Math.sqrt(strength);
            if (tick == 0) {
                large(tint.glow(1.35F * strength, 7), x, y, z, 0.0, 0.0, 0.0);
                Vec3 through = way.lengthSqr() < 1.0E-6 ? anyWay(random) : way.normalize();
                large(tint.ring(1.7F * strength, 9 + Math.round(2.0F * strength)), x, y, z, through.x, through.y, through.z);
                int sparks = Math.min(44, 6 + Math.round(9 * strength)), flames = Math.min(40, 4 + Math.round(9 * strength));
                // Round the eye itself its flames are few and small, so that whoever stands in it can see the next blow come.
                Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
                boolean within = eye.distanceToSqr(x, y, z) < Mth.square(1.5 + strength);
                flames = within ? flames / 3 : flames;
                double wide = within ? 0.6 * root : root;
                for (int i = 0; i < sparks; i++) {
                    Vec3 out = anyWay(random).scale(from(0.3, 0.75) * root);
                    small(tint.spark(0.5F, 6 + random.nextInt(7)), x, y, z, out.x, out.y, out.z);
                }
                for (int i = 0; i < flames; i++) {
                    Vec3 out = anyWay(random).scale(from(0.08, 0.26) * root);
                    small(tint.wisp((float) (from(0.35, 0.65) * wide), 9 + random.nextInt(8)), x + out.x * 2.0, y + out.y * 2.0,
                            z + out.z * 2.0, out.x, out.y, out.z);
                }
            }
            if (strength >= 1.5F && tick == 0) {
                PowerShake.from(x, y, z, 0.75F * strength);
            }
            if (strength >= 1.5F && tick == 3) {
                Vec3 through = anyWay(random);
                large(tint.ring(2.2F * strength, 12), x, y, z, through.x, through.y, through.z);
            }
            if (tick < 4) {
                Vec3 out = anyWay(random).scale(0.5 * strength);
                small(tint.wisp((float) (0.4 * root), 14), x + out.x, y + out.y, z + out.z, out.x * 0.05, 0.03, out.z * 0.05);
            }
        }
    }

    /** What a step too fast to see leaves: thin lines where the body stood, streaks the way it went, and dust. */
    static final class Step extends Burst {
        Step(PowerParticle look, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z, dx, dy, dz, look);
        }

        @Override
        void throwAt(int tick) {
            if (tick == 0) {
                small(tint.ring(0.95F * strength, 7), x, y + 0.08, z, 0.0, 1.0, 0.0);
                dust(x, y, z, 0.3, 5, 0.12);
                boolean sent = way.lengthSqr() > 1.0E-6;
                Vec3 on = sent ? way.normalize() : Vec3.ZERO;
                for (int i = 0; i < 9; i++) {
                    Vec3 out = sent ? on.scale(from(0.45, 1.1)) : anyWay(random).scale(0.3);
                    small(tint.spark(0.5F, 4 + random.nextInt(4)), x + from(-0.35, 0.35), y + from(0.15, 1.75), z + from(-0.35, 0.35),
                            out.x, out.y, out.z);
                }
            }
            for (int i = 0; i < 2; i++) {
                // No way at all, so they stand upright, as the lines a picture breaks into.
                small(tint.spark(1.0F + random.nextFloat(), 2 + random.nextInt(3)), x + from(-0.35, 0.35), y + from(0.5, 1.4),
                        z + from(-0.35, 0.35), 0.0, 0.0, 0.0);
            }
        }
    }
}
