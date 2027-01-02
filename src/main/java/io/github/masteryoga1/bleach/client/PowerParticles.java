package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.masteryoga1.bleach.registry.ModParticles;
import io.github.masteryoga1.bleach.registry.PowerParticle;
import javax.annotation.Nullable;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

/**
 * How the mod's own particles are drawn: each twice, its outer picture in the power's colour and its core over that, always
 * at full light. They fade as they come near the eye, so a soul can see out of its own power.
 * What throws them is in {@link PowerBursts}.
 */
public final class PowerParticles {
    /** Blended as glass is, so a power keeps its colour against a bright sky; the clouds, drawn later, stay behind it. */
    private static final ParticleRenderType POWER = sheet("BLEACH_POWER", GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, true);
    /** Added to what is behind it, as light is, and hiding nothing. */
    static final ParticleRenderType LIGHT = sheet("BLEACH_LIGHT", GlStateManager.DestFactor.ONE, false);
    /** The same for what is seen from far off in the sky: drawn last of all, when the clouds are there, which would else be laid over it, and no mist dims it any more. */
    static final ParticleRenderType FAR_LIGHT = new ParticleRenderType() {
        @Nullable
        @Override
        public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
            return last ? LIGHT.begin(tesselator, textures) : null;
        }

        @Override
        public String toString() {
            return "bleach:far_light";
        }
    };
    /** Whether the world is drawn, and the turn of those has come. */
    private static boolean last;
    /** What comes nearer to the eye than this, and its own size, is on its way out of sight. */
    private static final float NEAR = 0.45F;

    /** The pictures of a ball of light, its halo and its core, for who draws it without a particle of ours ({@link FireworkSky}). */
    @Nullable
    static SpriteSet light;

    private PowerParticles() {
    }

    static void register(IEventBus modEventBus) {
        modEventBus.addListener(PowerParticles::onRegister);
        NeoForge.EVENT_BUS.addListener(PowerParticles::onRenderStage);
    }

    private static void onRegister(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.WISP.get(), set -> (look, level, x, y, z, dx, dy, dz) ->
                new Wisp(level, x, y, z, dx, dy, dz, look, set));
        event.registerSpriteSet(ModParticles.GLOW.get(), set -> {
            light = set;
            return (look, level, x, y, z, dx, dy, dz) -> new Glow(level, x, y, z, dx, dy, dz, look, set);
        });
        event.registerSpriteSet(ModParticles.SPARK.get(), set -> (look, level, x, y, z, dx, dy, dz) ->
                new Spark(level, x, y, z, dx, dy, dz, look, set));
        event.registerSpriteSet(ModParticles.RING.get(), set -> (look, level, x, y, z, dx, dy, dz) ->
                new Ring(level, x, y, z, dx, dy, dz, look, set));
        event.registerSpriteSet(ModParticles.SLASH.get(), set -> (look, level, x, y, z, dx, dy, dz) ->
                new Slash(level, x, y, z, dx, dy, dz, look, set));
        event.registerSpriteSet(ModParticles.BOLT.get(), set -> (look, level, x, y, z, dx, dy, dz) ->
                new Bolt(level, x, y, z, dx, dy, dz, look, set));
        event.registerSpriteSet(ModParticles.SPIKE.get(), set -> (look, level, x, y, z, dx, dy, dz) ->
                new Spike(level, x, y, z, dx, dy, dz, look, set));
        event.registerSpriteSet(ModParticles.FIST.get(), set -> (look, level, x, y, z, dx, dy, dz) ->
                new Thrown(level, x, y, z, dx, dy, dz, look, set, 0.0F));
        event.registerSpriteSet(ModParticles.STAR.get(), set -> (look, level, x, y, z, dx, dy, dz) ->
                new Thrown(level, x, y, z, dx, dy, dz, look, set, 0.35F));
        FallingLeaf.register(event);
        event.registerSpecial(ModParticles.RELEASE.get(), PowerBursts.Release::new);
        event.registerSpecial(ModParticles.AURA.get(), PowerBursts.Aura::new);
        event.registerSpecial(ModParticles.GATHER.get(), PowerBursts.Gather::new);
        event.registerSpecial(ModParticles.BLAST.get(), PowerBursts.Blast::new);
        event.registerSpecial(ModParticles.STEP.get(), PowerBursts.Step::new);
    }

    /** The game leaves the way of blending as the last particles set it, and the rain after them does not set its own. */
    private static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            RenderSystem.defaultBlendFunc();
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            Minecraft minecraft = Minecraft.getInstance();
            Matrix4fStack view = RenderSystem.getModelViewStack();
            view.pushMatrix();
            view.mul(event.getModelViewMatrix());
            RenderSystem.applyModelViewMatrix();
            last = true;
            try {
                minecraft.particleEngine.render(minecraft.gameRenderer.lightTexture(), event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(false), event.getFrustum(), type -> type == FAR_LIGHT);
            } finally {
                last = false;
                view.popMatrix();
                RenderSystem.applyModelViewMatrix();
                RenderSystem.defaultBlendFunc();
            }
        }
    }

    private static ParticleRenderType sheet(String name, GlStateManager.DestFactor over, boolean hides) {
        return new ParticleRenderType() {
            @Override
            public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
                RenderSystem.depthMask(hides);
                RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
                RenderSystem.enableBlend();
                RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, over);
                return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
            }

            @Override
            public String toString() {
                return name;
            }
        };
    }

    /** What all of them share: a power's look, its pictures, and the drawing of one flat piece in both of its layers. */
    private abstract static class Lit extends Particle {
        final PowerParticle look;
        final int frames;
        private final TextureAtlasSprite[] sprites;

        /** Its pictures are listed in its file, all the outer ones first and then all the cores. */
        Lit(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, PowerParticle look, SpriteSet set,
            int frames) {
            super(level, x, y, z);
            this.look = look;
            this.frames = frames;
            sprites = new TextureAtlasSprite[frames * 2];
            for (int i = 0; i < sprites.length; i++) {
                sprites[i] = set.get(i, sprites.length - 1);
            }
            xd = dx;
            yd = dy;
            zd = dz;
            lifetime = look.life();
            hasPhysics = false;
            friction = 0.9F;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return POWER;
        }

        /** How far through its life it is, from 0 to 1. */
        float past(float partialTick) {
            return Math.min(1.0F, (age + partialTick) / lifetime);
        }

        int frame(float past) {
            return Math.min(frames - 1, (int) (past * frames));
        }

        /** Where it is, seen from the camera. */
        Vector3f seen(Camera camera, float partialTick) {
            Vec3 eye = camera.getPosition();
            return new Vector3f((float) (Mth.lerp(partialTick, xo, x) - eye.x), (float) (Mth.lerp(partialTick, yo, y) - eye.y),
                    (float) (Mth.lerp(partialTick, zo, z) - eye.z));
        }

        /** How much of it is left to see from so near. */
        float clear(Vector3f at, float size) {
            return Mth.clamp((at.length() - NEAR) / (0.5F + size), 0.0F, 1.0F);
        }

        /** The way it goes, or up if it hardly goes. */
        Vector3f way(float upward) {
            Vector3f way = new Vector3f((float) xd, (float) yd + upward, (float) zd);
            return way.lengthSquared() < 1.0E-6F ? new Vector3f(0.0F, 1.0F, 0.0F) : way.normalize();
        }

        /** Across this way, as wide as can be seen from the camera: a flat piece with this to its right and the way up faces it. */
        static Vector3f across(Vector3f way, Vector3f at) {
            Vector3f across = new Vector3f(way).cross(-at.x, -at.y, -at.z);
            return across.lengthSquared() < 1.0E-6F ? new Vector3f(way).cross(way.y, way.z, way.x).normalize() : across.normalize();
        }

        /** Both layers of one flat piece: its middle, half its width and half its height. */
        void piece(VertexConsumer buffer, Vector3f at, Vector3f right, Vector3f up, int frame, float alpha, boolean mirrored,
                   boolean bothSides) {
            layer(buffer, at, right, up, sprites[frame], look.colour(), alpha, mirrored, bothSides);
            layer(buffer, at, right, up, sprites[frames + frame], core(), alpha, mirrored, bothSides);
        }

        int core() {
            return look.core();
        }

        private static void layer(VertexConsumer buffer, Vector3f at, Vector3f right, Vector3f up, TextureAtlasSprite sprite,
                                  int colour, float alpha, boolean mirrored, boolean bothSides) {
            int shade = Mth.clamp((int) (alpha * 255.0F), 0, 255) << 24 | colour;
            float left = mirrored ? sprite.getU1() : sprite.getU0(), end = mirrored ? sprite.getU0() : sprite.getU1();
            corner(buffer, at, right, up, 1.0F, -1.0F, end, sprite.getV1(), shade);
            corner(buffer, at, right, up, 1.0F, 1.0F, end, sprite.getV0(), shade);
            corner(buffer, at, right, up, -1.0F, 1.0F, left, sprite.getV0(), shade);
            corner(buffer, at, right, up, -1.0F, -1.0F, left, sprite.getV1(), shade);
            if (bothSides) {
                corner(buffer, at, right, up, -1.0F, -1.0F, left, sprite.getV1(), shade);
                corner(buffer, at, right, up, -1.0F, 1.0F, left, sprite.getV0(), shade);
                corner(buffer, at, right, up, 1.0F, 1.0F, end, sprite.getV0(), shade);
                corner(buffer, at, right, up, 1.0F, -1.0F, end, sprite.getV1(), shade);
            }
        }

        private static void corner(VertexConsumer buffer, Vector3f at, Vector3f right, Vector3f up, float along, float over,
                                   float u, float v, int shade) {
            buffer.addVertex(at.x + right.x * along + up.x * over, at.y + right.y * along + up.y * over,
                            at.z + right.z * along + up.z * over)
                    .setUv(u, v).setColor(shade).setLight(LightTexture.FULL_BRIGHT);
        }

        @Override
        public AABB getRenderBoundingBox(float partialTick) {
            return AABB.ofSize(getPos(), 2.0 * look.size(), 2.0 * look.size(), 2.0 * look.size()).inflate(0.5);
        }
    }

    /** A lick of flame: it rises, leans the way it goes, and tears apart. */
    private static final class Wisp extends Lit {
        private final boolean mirrored = random.nextBoolean();
        private final double swing = random.nextDouble() * Math.PI * 2.0;

        Wisp(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, PowerParticle look, SpriteSet set) {
            super(level, x, y, z, dx, dy, dz, look, set, 6);
        }

        @Override
        public void tick() {
            yd += 0.006;
            double sway = 0.006 * Math.sin(swing + age * 0.6);
            xd += sway;
            zd += sway * Math.cos(swing);
            super.tick();
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            float past = past(partialTick);
            Vector3f at = seen(camera, partialTick);
            float size = look.size() * (0.6F + 0.4F * Mth.sin(past * Mth.PI));
            Vector3f way = way(0.05F);
            Vector3f across = across(way, at).mul(size);
            piece(buffer, at, across, way.mul(size * 1.25F), frame(past), 0.92F * clear(at, look.size()), mirrored, false);
        }
    }

    /** A ball of light: there at once, then going out. */
    private static final class Glow extends Lit {
        Glow(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, PowerParticle look, SpriteSet set) {
            super(level, x, y, z, dx, dy, dz, look, set, 1);
            friction = 0.98F;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return LIGHT;
        }

        /** There is no black light: a dark power's shines in the colour of its rim. */
        @Override
        int core() {
            return look.dark() ? look.colour() : look.core();
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            float past = past(partialTick);
            Vector3f at = seen(camera, partialTick);
            float size = look.size() * (1.0F - past * past) * Math.min(1.0F, 0.45F + 4.0F * past);
            Vector3f right = new Vector3f(camera.getLeftVector()).mul(-size), up = new Vector3f(camera.getUpVector()).mul(size);
            piece(buffer, at, right, up, 0, 0.85F * clear(at, look.size()), false, false);
        }
    }

    /** A streak of light, as long as it is fast. */
    private static final class Spark extends Lit {
        Spark(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, PowerParticle look, SpriteSet set) {
            super(level, x, y, z, dx, dy, dz, look, set, 1);
            friction = 0.86F;
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            float past = past(partialTick), left = 1.0F - past * past;
            Vector3f at = seen(camera, partialTick);
            float speed = (float) Math.sqrt(xd * xd + yd * yd + zd * zd);
            Vector3f way = way(0.0F);
            Vector3f across = across(way, at).mul(-look.size() * 0.16F * left);
            piece(buffer, at, way.mul((look.size() * 0.45F + speed * 1.1F) * left), across, 0, clear(at, look.size()), false, false);
        }
    }

    /** A ring that bursts outwards, fast and then slower, and is torn apart at its widest. */
    private static final class Ring extends Lit {
        private final Vector3f right;
        private final Vector3f up;

        Ring(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, PowerParticle look, SpriteSet set) {
            super(level, x, y, z, 0.0, 0.0, 0.0, look, set, 4);
            Vector3f through = new Vector3f((float) dx, (float) dy, (float) dz);
            through = through.lengthSquared() < 1.0E-6F ? new Vector3f(0.0F, 1.0F, 0.0F) : through.normalize();
            Vector3f any = Math.abs(through.y) > 0.9F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);
            right = any.cross(through).normalize().rotateAxis(random.nextFloat() * Mth.TWO_PI, through.x, through.y, through.z);
            up = new Vector3f(through).cross(right);
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            float past = past(partialTick), left = 1.0F - past;
            Vector3f at = seen(camera, partialTick);
            float size = look.size() * (1.0F - 0.88F * left * left * left);
            // A wide one is thin from the start, or it would hide the ground a fight stands on.
            int frame = Math.min(frames - 1, frame(past) + (look.size() > 4.0F ? 1 : 0));
            piece(buffer, at, new Vector3f(right).mul(size), new Vector3f(up).mul(size), frame, Math.min(0.9F, left * 2.0F), false, true);
        }
    }

    /** The mark of a cut, across whoever sees it, at a slant of its own. */
    private static final class Slash extends Lit {
        private final float slant = (random.nextFloat() - 0.5F) * 1.9F + (random.nextBoolean() ? Mth.PI : 0.0F);
        private final boolean mirrored = random.nextBoolean();

        Slash(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, PowerParticle look, SpriteSet set) {
            super(level, x, y, z, dx, dy, dz, look, set, 5);
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            float past = past(partialTick);
            Vector3f at = seen(camera, partialTick);
            float size = look.size() * (0.85F + 0.25F * past), cos = Mth.cos(slant) * size, sin = Mth.sin(slant) * size;
            Vector3f right = new Vector3f(camera.getLeftVector()).negate(), up = new Vector3f(camera.getUpVector());
            piece(buffer, at, new Vector3f(right).mul(cos).add(new Vector3f(up).mul(sin)),
                    new Vector3f(up).mul(cos).sub(new Vector3f(right).mul(sin)), frame(past), clear(at, look.size() * 0.5F), mirrored,
                    false);
        }
    }

    /** A bone that shoots up out of the ground the way it is sent, stands there, and goes back down. */
    private static final class Spike extends Lit {
        private static final float COMES = 2.5F, GOES = 5.0F;
        private final Vector3f way;
        private final boolean mirrored = random.nextBoolean();

        Spike(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, PowerParticle look, SpriteSet set) {
            super(level, x, y, z, dx, dy, dz, look, set, 1);
            way = way(0.0F);
            xd = yd = zd = 0.0;
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            float now = age + partialTick, out = Mth.clamp(Math.min(now / COMES, (lifetime - now) / GOES), 0.0F, 1.0F);
            Vector3f up = new Vector3f(way).mul(look.size() * out), at = seen(camera, partialTick).add(up);
            piece(buffer, at, across(way, at).mul(look.size() * 0.5F), up, 0, clear(at, look.size() * 0.5F), mirrored, false);
        }
    }

    /** A picture that flies as it was thrown, its face to the eye: it turns so far in a tick, comes up at once, and goes out at the end. */
    private static final class Thrown extends Lit {
        private final float turns;

        Thrown(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, PowerParticle look, SpriteSet set, float turns) {
            super(level, x, y, z, dx, dy, dz, look, set, 1);
            this.turns = turns;
            friction = 1.0F;
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            float now = age + partialTick, size = look.size() * Mth.clamp(0.5F + now * 0.25F, 0.0F, 1.0F);
            Vector3f at = seen(camera, partialTick), right = new Vector3f(camera.getLeftVector()).mul(-1.0F), up = new Vector3f(camera.getUpVector());
            float across = Mth.cos(now * turns) * size, over = Mth.sin(now * turns) * size;
            piece(buffer, at, new Vector3f(right).mul(across).add(new Vector3f(up).mul(over)), up.mul(across).sub(right.mul(over)), 0,
                    clear(at, look.size()) * Mth.clamp((lifetime - now) / 2.0F, 0.0F, 1.0F), false, false);
        }
    }

    /** Lightning, which jumps to another way every other tick, and forks once. */
    private static final class Bolt extends Lit {
        private static final int MOST = 14;
        private final Vector3f reach;
        private final long seed = random.nextLong();

        Bolt(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, PowerParticle look, SpriteSet set) {
            super(level, x, y, z, 0.0, 0.0, 0.0, look, set, 1);
            reach = new Vector3f((float) dx, (float) dy, (float) dz);
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            float length = reach.length();
            if (length < 0.05F) {
                return;
            }
            Vector3f at = seen(camera, partialTick);
            int joints = Mth.clamp(Math.round(length * 2.2F), 3, MOST);
            float left = 1.0F - 0.7F * past(partialTick), width = look.size() * left;
            random.setSeed(seed + age / 2);
            Vector3f from = at;
            int fork = 1 + random.nextInt(joints - 1);
            for (int i = 1; i <= joints; i++) {
                Vector3f to = new Vector3f(reach).mul((float) i / joints).add(at);
                if (i < joints) {
                    to.add(jump(length), jump(length), jump(length));
                }
                stretch(buffer, from, to, width);
                if (i == fork) {
                    Vector3f tip = new Vector3f(reach).mul(0.28F).add(jump(length) * 4.0F, jump(length) * 4.0F, jump(length) * 4.0F).add(to);
                    stretch(buffer, to, tip, width * 0.55F);
                }
                from = to;
            }
        }

        private float jump(float length) {
            return (random.nextFloat() - 0.5F) * Math.min(1.1F, 0.12F + length * 0.13F);
        }

        private void stretch(VertexConsumer buffer, Vector3f from, Vector3f to, float width) {
            Vector3f half = new Vector3f(to).sub(from).mul(0.5F), middle = new Vector3f(from).add(half);
            if (half.lengthSquared() > 1.0E-6F) {
                Vector3f across = across(new Vector3f(half).normalize(), middle).mul(-width);
                piece(buffer, middle, half, across, 0, clear(middle, 0.4F), false, false);
            }
        }

        @Override
        public AABB getRenderBoundingBox(float partialTick) {
            return new AABB(getPos(), getPos().add(reach.x, reach.y, reach.z)).inflate(1.0);
        }
    }
}
