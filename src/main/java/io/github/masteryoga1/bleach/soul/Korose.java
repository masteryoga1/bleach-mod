package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * "Korose", the last art of Kamishini no Yari. Each thrust of that blade leaves a sliver of itself in the first body it runs
 * through, and at the word the sliver undoes that body from inside, where no shield is and no wall. There is one at a time, in
 * the last so struck, and it is spent some seconds after the blow; a green mote about the body tells whoever sees spirits.
 */
public final class Korose implements BankaiArt {
    static final BankaiArt ART = new Korose();
    /** Ticks a sliver lasts, and from the word to its end; and how far off the word reaches it, in blocks. */
    public static final int LASTS = 200, DISSOLVES = 20;
    static final double REACH = 48.0;
    private static final int MOTES = 10;
    private static final DustParticleOptions GREEN = new DustParticleOptions(Vec3.fromRGB24(0x8FE0A8).toVector3f(), 1.0F);
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(Shinso.DAMAGE, true, 1);

    private Korose() {
    }

    /** What the blade has left in this body, until this game time. */
    record Sliver(LivingEntity in, long until) {
    }

    /** A thrust of the Bankai struck these, nearest first, and leaves its sliver in the first that still lives, if any. */
    static boolean leave(Player wielder, SoulData data, List<LivingEntity> struck, long now) {
        Optional<LivingEntity> first = struck.stream().filter(LivingEntity::isAlive).findFirst();
        first.ifPresent(body -> {
            if (body != in(wielder, data, now)) {
                ShikaiEvents.tell(wielder, Component.translatable("message.bleach.sliver.left", body.getDisplayName()));
                if (body instanceof Player pierced) {
                    ShikaiEvents.tell(pierced, Component.translatable("message.bleach.sliver.felt"));
                }
            }
            data.sliver = new Sliver(body, now + LASTS);
        });
        return first.isPresent();
    }

    /** Whom this soul's sliver is in, alive, here, still his to strike, and near enough to hear the word, or null. */
    @Nullable
    public static LivingEntity in(Player wielder, SoulData data, long now) {
        Sliver sliver = data.sliver;
        return sliver != null && now < sliver.until && sliver.in.isAlive() && sliver.in.level() == wielder.level()
                && sliver.in.distanceTo(wielder) <= REACH && CeroBeam.mayStrike(wielder, sliver.in) ? sliver.in : null;
    }

    /** One tick of a soul with a sliver out: it shows, now and then, and is forgotten once it is spent. */
    static void show(ServerLevel level, SoulData data, long now) {
        if (data.sliver == null) {
            return;
        }
        LivingEntity body = data.sliver.in;
        if (now >= data.sliver.until || !body.isAlive() || body.level() != level) {
            data.sliver = null;
        } else if (now % MOTES == 0) {
            glow(level, body, 2);
        }
    }

    private static void glow(ServerLevel level, LivingEntity body, int motes) {
        Vec3 at = body.getBoundingBox().getCenter();
        double wide = body.getBbWidth() * 0.4, high = body.getBbHeight() * 0.25;
        SpiritSenses.particles(level, GREEN, at.x, at.y, at.z, motes, wide, high, wide, 0.0);
    }

    @Override
    public String id() {
        return "korose";
    }

    @Override
    public double cost() {
        return 0.4;
    }

    @Override
    public int waitSeconds() {
        return 120;
    }

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return in(wielder, data, wielder.level().getGameTime()) == null ? ShikaiEvents.Result.NO_SLIVER : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        LivingEntity body = in(wielder, data, now);
        data.sliver = null;
        data.cast = new Undoing(body, now + DISSOLVES);
        SpiritSenses.play(level, body.getX(), body.getY(), body.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F,
                0.5F, false);
    }

    /** The sliver at work in this body, which is undone at this game time, wherever in this world it has gone. */
    private record Undoing(LivingEntity body, long at) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            boolean there = body.isAlive() && body.level() == level && CeroBeam.mayStrike(wielder, body);
            if (there && now < at) {
                glow(level, body, 8);
                return;
            }
            Cloud.end(data, now, 0);
            if (there) {
                body.invulnerableTime = 0;
                glow(level, body, 80);
                SpiritSenses.play(level, body.getX(), body.getY(), body.getZ(), SoundEvents.GENERIC_EXTINGUISH_FIRE,
                        SoundSource.PLAYERS, 1.2F, 0.6F, false);
                // From its own feet, so that no shield is in the way.
                BankaiArts.strike(level, wielder, body, KIND, body.position(),
                        ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.BANKAI_KOROSE_SHARE), true));
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
