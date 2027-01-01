package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.festival.Firework;
import io.github.masteryoga1.bleach.item.SparklerItem;
import io.github.masteryoga1.bleach.network.FireworkPayload;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

/**
 * The festival's fireworks as they are seen: a rocket climbs with its tail behind it and bursts into stars, each a ball of light
 * that may draw a tail of its own. They are seen from as far as the server tells of them, and the player's particle setting says
 * how many stars there are. A picture turns to whoever looks at it. Sparklers throw their sparks here too.
 */
public final class FireworkSky {
    private static final int WHITE = 0xFFFFFF;
    /** How loud a burst is, which is how far it is heard, in lots of sixteen blocks. */
    private static final float LOUD = 11.0F;
    /** How much wider the stars are than is written for each kind, and from how far off one is drawn no smaller than it is there. */
    private static final float WIDE = 1.5F, SMALLEST = 45.0F;
    /** How near a sparkler is for its sparks to be drawn. */
    private static final double SPARKLES = 40.0;

    private FireworkSky() {
    }

    /** Sends this one up. */
    static void launch(FireworkPayload told) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            Minecraft.getInstance().particleEngine.add(new Rocket(level, told));
            sound(level, new Vec3(told.from()), ModSounds.FIREWORK_RISE.get(), 2.5F, 0.9F + level.random.nextFloat() * 0.25F);
        }
    }

    private static void sound(ClientLevel level, Vec3 at, SoundEvent sound, float loud, float pitch) {
        level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.AMBIENT, loud, pitch, true);
    }

    /** What part of a burst's stars this player's settings ask for. */
    private static double share() {
        return switch (Minecraft.getInstance().options.particles().get()) {
            case ALL -> 1.0;
            case DECREASED -> 0.6;
            case MINIMAL -> 0.3;
        };
    }

    // ---- Sparklers ----

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        for (Player player : minecraft.level.players()) {
            if (player.isUsingItem() && player.getUseItem().getItem() instanceof SparklerItem && player.getTicksUsingItem() >= SparklerItem.LIT
                    && player.distanceToSqr(minecraft.gameRenderer.getMainCamera().getPosition()) < SPARKLES * SPARKLES) {
                sparkle(minecraft, player);
            }
        }
    }

    /** One tick of this player's sparkler: small stars thrown about from its tip, which fall and go out. */
    private static void sparkle(Minecraft minecraft, Player player) {
        ClientLevel level = minecraft.level;
        Vec3 tip = tip(minecraft, player);
        RandomSource random = level.random;
        int many = Mth.ceil(5.0 * share());
        for (int i = 0; i < many; i++) {
            Vec3 way = anyWay(random).scale(0.05 + random.nextDouble() * 0.11);
            Star star = new Star(level, tip, way, random.nextInt(3) == 0 ? 0xFFF6D8 : 0xFFC85A, 0xFF6A2A, 0.035F + random.nextFloat() * 0.03F, 7 + random.nextInt(9));
            star.drag = 0.9F;
            star.falls = 0.006F;
            star.tail = 4;
            minecraft.particleEngine.add(star);
        }
        if (player.tickCount % 2 == 0) {
            Star heart = new Star(level, tip, Vec3.ZERO, 0xFFF0C0, 0xFFB040, 0.16F, 3);
            minecraft.particleEngine.add(heart);
        }
    }

    /** Where the tip of the sparkler in this player's hand is. */
    private static Vec3 tip(Minecraft minecraft, Player player) {
        double side = (player.getMainArm() == HumanoidArm.RIGHT) == (player.getUsedItemHand() == InteractionHand.MAIN_HAND) ? 1.0 : -1.0;
        if (player == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson()) {
            Vec3 ahead = player.getLookAngle(), right = Vec3.directionFromRotation(0.0F, player.getYRot() + 90.0F);
            return player.getEyePosition().add(ahead.scale(1.25)).add(right.scale(0.42 * side)).add(0.0, 0.02, 0.0);
        }
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.yBodyRot), right = Vec3.directionFromRotation(0.0F, player.yBodyRot + 90.0F);
        return player.position().add(ahead.scale(1.0)).add(right.scale(0.36 * side)).add(0.0, player.getBbHeight() * 0.86, 0.0);
    }

    // ---- What they burst into ----

    private static Vec3 anyWay(RandomSource random) {
        double y = random.nextDouble() * 2.0 - 1.0, turn = random.nextDouble() * Math.PI * 2.0, flat = Math.sqrt(1.0 - y * y);
        return new Vec3(Math.cos(turn) * flat, y, Math.sin(turn) * flat);
    }

    /** This way of so many, which together go evenly to all sides. */
    private static Vec3 evenly(int which, int many, double turned) {
        double y = 1.0 - 2.0 * (which + 0.5) / many, turn = which * 2.399963 + turned, flat = Math.sqrt(1.0 - y * y);
        return new Vec3(Math.cos(turn) * flat, y, Math.sin(turn) * flat);
    }

    /** One burst being thrown: its stars, and what they have in common. */
    private record Burst(ClientLevel level, Vec3 at, Firework kind, float size, RandomSource random) {
        private void add(Particle particle) {
            Minecraft.getInstance().particleEngine.add(particle);
        }

        /** A star that gets so far out this way before the air has stopped it. */
        private Star star(Vec3 way, double far, float drag, int colour, int last, float wide, int life) {
            Star star = new Star(level, at, way.scale(far * size * (1.0 - drag)), colour, last, WIDE * wide * (0.6F + 0.4F * size), life);
            star.drag = drag;
            return star;
        }

        private void ball(int many, double far, float drag, float falls, int colour, int last, float wide, int life, int tail) {
            int stars = Math.max(6, (int) (many * share()));
            double turned = random.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < stars; i++) {
                Star star = star(evenly(i, stars, turned), far * (0.94 + random.nextDouble() * 0.1), drag, colour, last, wide, life + random.nextInt(Math.max(1, life / 5)));
                star.falls = falls;
                star.tail = tail;
                add(star);
            }
        }

        private void all() {
            int colour = kind.colour(), second = kind.second();
            Star flash = new Star(level, at, Vec3.ZERO, WHITE, colour, 7.0F * size, 7);
            add(flash);
            switch (kind) {
                case CHRYSANTHEMUM -> ball(190, 20.0, 0.93F, 0.011F, colour, second, 0.34F, 50, 9);
                case PEONY -> {
                    ball(150, 19.0, 0.92F, 0.008F, colour, colour, 0.48F, 40, 0);
                    ball(64, 9.5, 0.92F, 0.008F, second, second, 0.48F, 40, 0);
                }
                case WILLOW -> ball(130, 16.0, 0.9F, 0.019F, colour, second, 0.28F, 92, 15);
                case SATURN -> {
                    ball(120, 10.5, 0.92F, 0.008F, colour, colour, 0.44F, 44, 0);
                    ring(second);
                }
                case PALM -> palm(colour, second);
                case MEADOW -> meadow(colour, second);
                case CRACKLE -> crackle(colour, second);
                default -> picture(kind.picture(), colour, second);
            }
            sound(level, at, ModSounds.FIREWORK_BOOM.get(), LOUD * (0.7F + 0.3F * size), (1.08F - 0.12F * size) * (0.94F + random.nextFloat() * 0.12F));
        }

        /** A ring about the ball, leaning. */
        private void ring(int colour) {
            int many = Math.max(16, (int) (70 * share()));
            double lean = 0.25 + random.nextDouble() * 0.5, turned = random.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < many; i++) {
                double turn = Math.PI * 2.0 * i / many;
                Vec3 flat = new Vec3(Math.cos(turn), Math.sin(turn) * Math.sin(lean), Math.sin(turn) * Math.cos(lean)).yRot((float) turned);
                Star star = star(flat, 20.0, 0.92F, colour, colour, 0.44F, 46);
                star.falls = 0.008F;
                add(star);
            }
        }

        private void palm(int colour, int second) {
            int arms = 14;
            double turned = random.nextDouble() * Math.PI * 2.0;
            for (int arm = 0; arm < arms; arm++) {
                double turn = turned + Math.PI * 2.0 * arm / arms, up = 0.25 + 0.75 * random.nextDouble();
                Vec3 way = new Vec3(Math.cos(turn), up, Math.sin(turn)).normalize();
                int many = Math.max(2, (int) (6 * share()));
                for (int i = 0; i < many; i++) {
                    Star star = star(way.add(anyWay(random).scale(0.05)), 21.0 - i * 1.7, 0.93F, colour, second, 0.55F - i * 0.04F, 62);
                    star.falls = 0.017F;
                    star.tail = 13;
                    add(star);
                }
            }
        }

        /** Seeds fly out, and each is a small flower after a while. */
        private void meadow(int colour, int second) {
            int many = Math.max(6, (int) (20 * share()));
            double turned = random.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < many; i++) {
                int blooms = i % 3 == 0 ? second : i % 3 == 1 ? colour : 0x8CE0FF;
                Star seed = star(evenly(i, many, turned), 8.0 + random.nextDouble() * 7.0, 0.92F, 0xFFD890, 0xFFD890, 0.2F, 16 + random.nextInt(26));
                seed.falls = 0.008F;
                seed.tail = 5;
                seed.end = there -> {
                    new Burst(level, there, kind, size * 0.45F, random).ball(26, 9.0, 0.9F, 0.008F, blooms, blooms, 0.5F, 20, 0);
                    sound(level, there, ModSounds.FIREWORK_BOOM.get(), LOUD * 0.4F, 1.5F + random.nextFloat() * 0.3F);
                };
                add(seed);
            }
        }

        private void crackle(int colour, int second) {
            int many = Math.max(12, (int) (140 * share()));
            for (int i = 0; i < many; i++) {
                Star star = star(evenly(i, many, 0.0), 17.0 + random.nextDouble() * 2.0, 0.92F, i % 2 == 0 ? colour : second, WHITE, 0.4F, 46 + random.nextInt(14));
                star.falls = 0.01F;
                star.flickers = 20 + random.nextInt(8);
                add(star);
            }
            Star voice = new Star(level, at, Vec3.ZERO, 0, 0, 0.0F, 22);
            voice.end = there -> sound(level, there, ModSounds.FIREWORK_CRACKLE.get(), LOUD * 0.6F, 1.0F);
            add(voice);
        }

        /** A picture of stars, that faces whoever looks at it and hangs there a while. It has few, and all of them whatever the settings are, or it would be no picture. */
        private void picture(List<String> rows, int colour, int second) {
            Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            Vec3 back = camera.getPosition().subtract(at).normalize(), right = new Vec3(0.0, 1.0, 0.0).cross(back);
            right = right.lengthSqr() < 0.02 ? new Vec3(camera.getLeftVector()).scale(-1.0) : right.normalize();
            Vec3 up = back.cross(right);
            int wide = rows.stream().mapToInt(String::length).max().orElse(1);
            double step = 25.0 * size / Math.max(wide, rows.size());
            for (int y = 0; y < rows.size(); y++) {
                for (int x = 0; x < rows.get(y).length(); x++) {
                    char letter = rows.get(y).charAt(x);
                    if (letter == '.') {
                        continue;
                    }
                    Vec3 out = right.scale((x - (wide - 1) / 2.0) * step).add(up.scale(((rows.size() - 1) / 2.0 - y) * step));
                    int shade = letter == 'o' ? second : colour;
                    Star star = star(out.scale(1.0 / size), 1.0, 0.86F, shade, shade, 0.62F, 62);
                    star.falls = 0.0015F;
                    star.twinkles = true;
                    add(star);
                }
            }
        }
    }

    // ---- What is drawn ----

    /** What a star does when it has gone out, where it was. */
    private interface End {
        void at(Vec3 there);
    }

    /** A ball of light on its way, and the tail it draws. */
    private static class Star extends Particle {
        private static final int LONG = 9;
        private final int colour, last;
        private final float wide;
        float drag = 1.0F, falls;
        /** How many pieces its tail has, and where it was a tick ago and so on, the latest first; of a long one, every other tick. */
        int tail;
        private final Vec3[] been = new Vec3[16];
        /** From which tick of its life it flickers, until it is out; and whether it shines now more and now less all along. */
        int flickers = Integer.MAX_VALUE;
        boolean twinkles;
        @Nullable
        End end;

        Star(ClientLevel level, Vec3 at, Vec3 way, int colour, int last, float wide, int life) {
            super(level, at.x, at.y, at.z);
            this.colour = colour;
            this.last = last;
            this.wide = wide;
            lifetime = life;
            xd = way.x;
            yd = way.y;
            zd = way.z;
            hasPhysics = false;
        }

        @Override
        public void tick() {
            if (tail > 0 && (tail < LONG || age % 2 == 0)) {
                System.arraycopy(been, 0, been, 1, been.length - 1);
                been[0] = new Vec3(x, y, z);
            }
            xo = x;
            yo = y;
            zo = z;
            if (age++ >= lifetime) {
                remove();
                if (end != null) {
                    end.at(new Vec3(x, y, z));
                }
                return;
            }
            go();
        }

        /** Where it is a tick later. */
        void go() {
            setPos(x + xd, y + yd, z + zd);
            xd *= drag;
            yd = yd * drag - falls;
            zd *= drag;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return PowerParticles.FAR_LIGHT;
        }

        @Override
        public AABB getRenderBoundingBox(float partialTick) {
            return getBoundingBox().inflate(1.0 + wide + tail * 0.3);
        }

        /** How bright it is now, from 0 to 1. */
        float bright(float past) {
            float bright = past < 0.6F ? 1.0F : 1.0F - (past - 0.6F) / 0.4F;
            if (age >= flickers) {
                bright = (Mth.murmurHash3Mixer(age * 31 + System.identityHashCode(this)) & 3) == 0 ? 1.0F : 0.08F;
            } else if (twinkles) {
                bright *= 0.78F + 0.22F * Mth.sin(age * 0.9F + (System.identityHashCode(this) & 63));
            }
            return bright;
        }

        @Override
        public void render(VertexConsumer out, Camera camera, float partialTick) {
            if (wide <= 0.0F || PowerParticles.light == null) {
                return;
            }
            float past = Mth.clamp((age + partialTick) / lifetime, 0.0F, 1.0F), bright = bright(past);
            Vec3 eye = camera.getPosition();
            Vector3f at = new Vector3f((float) (Mth.lerp(partialTick, xo, x) - eye.x), (float) (Mth.lerp(partialTick, yo, y) - eye.y),
                    (float) (Mth.lerp(partialTick, zo, z) - eye.z));
            int shade = FastColor.ARGB32.lerp(Mth.clamp((past - 0.35F) / 0.4F, 0.0F, 1.0F), colour, last);
            TextureAtlasSprite halo = PowerParticles.light.get(0, 1), core = PowerParticles.light.get(1, 1);
            float wide = this.wide * Math.max(1.0F, at.length() / SMALLEST);
            Vector3f right = new Vector3f(camera.getLeftVector()).mul(-wide), up = new Vector3f(camera.getUpVector()).mul(wide);
            square(out, at, right, up, halo, shade, bright);
            square(out, at, right.mul(0.6F), up.mul(0.6F), core, FastColor.ARGB32.lerp(0.55F, shade, WHITE), bright);
            Vector3f from = at;
            for (int i = 0; i < tail && been[i] != null; i++) {
                Vector3f to = new Vector3f((float) (been[i].x - eye.x), (float) (been[i].y - eye.y), (float) (been[i].z - eye.z));
                float near = 1.0F - i / (float) tail, far = 1.0F - (i + 1) / (float) tail;
                stretch(out, from, to, wide * 0.38F * near, wide * 0.38F * far, core, shade, bright * 0.8F * near, bright * 0.8F * far);
                from = to;
            }
        }

        private static void square(VertexConsumer out, Vector3f at, Vector3f right, Vector3f up, TextureAtlasSprite sprite, int colour, float alpha) {
            int shade = Mth.clamp((int) (alpha * 255.0F), 0, 255) << 24 | colour & WHITE;
            corner(out, at.x + right.x - up.x, at.y + right.y - up.y, at.z + right.z - up.z, sprite.getU1(), sprite.getV1(), shade);
            corner(out, at.x + right.x + up.x, at.y + right.y + up.y, at.z + right.z + up.z, sprite.getU1(), sprite.getV0(), shade);
            corner(out, at.x - right.x + up.x, at.y - right.y + up.y, at.z - right.z + up.z, sprite.getU0(), sprite.getV0(), shade);
            corner(out, at.x - right.x - up.x, at.y - right.y - up.y, at.z - right.z - up.z, sprite.getU0(), sprite.getV1(), shade);
        }

        /** A piece of a tail from here to there, as wide as is said at each end. It is seen from wherever one looks. */
        private static void stretch(VertexConsumer out, Vector3f from, Vector3f to, float wide, float ends, TextureAtlasSprite sprite, int colour, float alpha, float fades) {
            Vector3f across = new Vector3f(to).sub(from).cross(from);
            if (across.lengthSquared() < 1.0E-8F) {
                return;
            }
            across.normalize();
            int shade = Mth.clamp((int) (alpha * 255.0F), 0, 255) << 24 | colour & WHITE, last = Mth.clamp((int) (fades * 255.0F), 0, 255) << 24 | colour & WHITE;
            // The middle row of the ball's picture, so that it is light in the middle and soft at its edges.
            float v = (sprite.getV0() + sprite.getV1()) * 0.5F;
            corner(out, from.x - across.x * wide, from.y - across.y * wide, from.z - across.z * wide, sprite.getU0(), v, shade);
            corner(out, from.x + across.x * wide, from.y + across.y * wide, from.z + across.z * wide, sprite.getU1(), v, shade);
            corner(out, to.x + across.x * ends, to.y + across.y * ends, to.z + across.z * ends, sprite.getU1(), v, last);
            corner(out, to.x - across.x * ends, to.y - across.y * ends, to.z - across.z * ends, sprite.getU0(), v, last);
        }

        private static void corner(VertexConsumer out, float x, float y, float z, float u, float v, int colour) {
            out.addVertex(x, y, z).setUv(u, v).setColor(colour).setLight(LightTexture.FULL_BRIGHT);
        }
    }

    /** One on its way up, slower and slower, till it bursts. */
    private static final class Rocket extends Star {
        private final FireworkPayload told;
        private final Vec3 from, to;

        Rocket(ClientLevel level, FireworkPayload told) {
            super(level, new Vec3(told.from()), Vec3.ZERO, 0xFFE0A0, 0xFFC070, 0.3F, Math.max(1, told.ticks()));
            this.told = told;
            from = new Vec3(told.from());
            to = new Vec3(told.to());
            tail = 10;
            end = there -> new Burst(level, to, told.kind(), told.size(), RandomSource.create(told.chance())).all();
        }

        @Override
        void go() {
            double left = 1.0 - Math.min(1.0, age / (double) lifetime), up = 1.0 - left * left;
            // It wavers a little, as they do.
            double waver = 0.25 * Math.sin(age * 0.7 + told.chance()) * left;
            setPos(Mth.lerp(up, from.x, to.x) + waver, Mth.lerp(up, from.y, to.y), Mth.lerp(up, from.z, to.z) + waver);
            if (age % 2 == 0) {
                Star ember = new Star(level, new Vec3(x, y, z), anyWay(random).scale(0.03), 0xFFD080, 0xFF7030, 0.1F, 10 + random.nextInt(8));
                ember.falls = 0.004F;
                ember.drag = 0.95F;
                Minecraft.getInstance().particleEngine.add(ember);
            }
        }

        @Override
        float bright(float past) {
            return 1.0F;
        }
    }
}
