package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Katen Kyōkotsu makes children's games real, and whoever is near has to play. Always on is Takaoni, the higher one wins: a
 * blow between its wielder and anybody else is harder if it comes from above, and softer from below. The Technique key is
 * the same game's leap down upon whom he looks at, if that one is well below him; else Bushōgoma, a spinning top of wind
 * that runs along the ground and shuts in whom it meets. Sneaking it is Kageoni, shadow tag: he sinks into his shadow, and
 * is out of another's, with a stab from behind. In Bankai the bare key is the second act's ({@link Karamatsu}).
 */
public final class Katen implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            BleachMod.id("katen_kyokotsu"));
    static final SpiritArt ART = new Katen();
    static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    private static final int COLOUR = 0xE58FB0;
    private static final float COST = 0.06F, SHADOW_COST = 0.08F;
    /** How far off he may look at whom he leaps on, or whose shadow he comes out of. */
    static final double REACH = 16.0;
    /** How far below him one must be for the leap; and how much over another one must stand to be the higher. */
    private static final double BELOW = 2.0, HIGHER = 1.0;
    /** The least light that throws a shadow, as a full moon in the open does; and how far under a body its shadow falls. */
    private static final int LIGHT = 4;
    private static final double SHADOW_FALLS = 3.0;

    private Katen() {
    }

    static void register(IEventBus bus) {
        bus.addListener(Katen::onIncomingDamage);
    }

    /** What the key would play, as he stands and holds himself. */
    private enum Game { TOP, LEAP, SHADOW, SPOTS }

    private static Game game(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() ? Game.SHADOW : BankaiForms.play(wielder, data) ? Game.SPOTS : under(wielder) == null ? Game.TOP : Game.LEAP;
    }

    /** Whom he looks at, if that one stands well below him. */
    @Nullable
    private static LivingEntity under(Player wielder) {
        LivingEntity seen = BankaiArts.lookedAt(wielder, REACH);
        return seen != null && wielder.getY() - seen.getY() >= BELOW ? seen : null;
    }

    private static float cost(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() ? SHADOW_COST : BankaiForms.play(wielder, data) ? Karamatsu.COST : COST;
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - cost(wielder, data) * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public long readyAt(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() ? data.sneakArtReadyAt : data.artReadyAt;
    }

    /** Whether something has his body fast where it is, so that he can neither leap nor sink away, as he could not flash step. */
    private static boolean fast(Player wielder) {
        return wielder.hasEffect(ModEffects.BAKUDO_HELD) || wielder.hasEffect(ModEffects.AMOR_LEG)
                || wielder.hasEffect(ModEffects.HUSH);
    }

    /** Shadow tag can be played while the top spins: it is over at once. */
    @Override
    @Nullable
    public ShikaiEvents.GatherResult waits(Player wielder, SoulData data, long now) {
        LivingEntity seen = BankaiArts.lookedAt(wielder, REACH);
        if (!wielder.isShiftKeyDown()) {
            ShikaiEvents.GatherResult wait = SpiritArt.super.waits(wielder, data, now);
            return wait != null ? wait : seen == null && BankaiForms.play(wielder, data) ? ShikaiEvents.GatherResult.NOBODY
                    : game(wielder, data) == Game.LEAP && fast(wielder) ? ShikaiEvents.GatherResult.HELD : null;
        }
        return now < readyAt(wielder, data) ? ShikaiEvents.GatherResult.COOLDOWN
                : fast(wielder) ? ShikaiEvents.GatherResult.HELD
                : seen == null ? ShikaiEvents.GatherResult.NOBODY
                : !casts(wielder) || !casts(seen) || behind(wielder, seen) == null ? ShikaiEvents.GatherResult.NO_SHADOW : null;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(data.reiryoku() - cost(wielder, data) * data.maxReiryoku());
        data.gatherStartedAt = SoulData.NEVER; // A game is called, not held.
        if (!(wielder.level() instanceof ServerLevel level)) {
            return;
        }
        switch (game(wielder, data)) {
            case TOP -> {
                Vec3 along = Vec3.directionFromRotation(0.0F, wielder.getYRot());
                data.cast = new Top(wielder.position().add(along), along.scale(Top.RUNS));
                wielder.swing(InteractionHand.MAIN_HAND, true);
                ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.bushogoma"));
                SpiritSenses.play(wielder, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0F, 0.9F, false);
            }
            case LEAP -> {
                LivingEntity foe = under(wielder);
                data.cast = new Leap(foe, wielder.getY() - foe.getY(), now);
                ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.takaoni"));
                SpiritSenses.play(wielder, ModSounds.FLASH_STEP.get(), SoundSource.PLAYERS, 1.0F, 0.8F, false);
            }
            case SPOTS -> {
                data.artReadyAt = now + BleachConfig.get(BleachConfig.KARAMATSU_SPOTS_WAIT_TICKS);
                Karamatsu.spots(wielder, data, BankaiArts.lookedAt(wielder, REACH), now);
            }
            case SHADOW -> {
                data.sneakArtReadyAt = now + BleachConfig.get(BleachConfig.KATEN_SHADOW_WAIT_TICKS);
                if (data.cast instanceof Leap) {
                    Cloud.end(data, now, BleachConfig.get(BleachConfig.KATEN_WAIT_TICKS)); // He is somewhere else now.
                    wielder.setDeltaMovement(Vec3.ZERO);
                    wielder.hurtMarked = true;
                }
                ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.kageoni"));
                tag(level, wielder, data, BankaiArts.lookedAt(wielder, REACH));
            }
        }
    }

    // ---- Takaoni ----

    /** Whether the one stands higher (1) than the other, lower (-1), or neither. */
    private static int higher(LivingEntity one, LivingEntity other) {
        double over = one.getY() - other.getY();
        return over >= HIGHER ? 1 : over <= -HIGHER ? -1 : 0;
    }

    /** Whoever stands higher wins: any blow from a hand between a wielder of the released blades and another. */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity struck = event.getEntity();
        DamageSource source = event.getSource();
        if (struck.level().isClientSide() || !BakudoEffect.ownBlow(source)
                || !(source.getEntity() instanceof LivingEntity striker) || striker == struck
                || !plays(striker) && !plays(struck)) {
            return;
        }
        int higher = higher(striker, struck);
        if (higher != 0) {
            event.setAmount(event.getAmount() * (float) BleachConfig.get(higher > 0 ? BleachConfig.KATEN_HIGH_FACTOR
                    : BleachConfig.KATEN_LOW_FACTOR));
        }
    }

    private static boolean plays(LivingEntity body) {
        return body instanceof Player player && ShikaiEvents.wields(player, ZanpakutoSpirit.Ability.GAMES);
    }

    /** The leap from on high: he comes down on this one, wherever it goes, and the harder the higher he was. */
    private record Leap(LivingEntity foe, double height, long from) implements SpiritArt.Cast {
        private static final double SPEED = 1.7, NEAR = 1.7, OVER = 2.2, WIDE = 2.5;
        private static final int LONGEST = 25, OFF_THE_GROUND = 3;

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            wielder.resetFallDistance();
            Vec3 way = foe.position().subtract(wielder.position());
            boolean there = way.horizontalDistance() <= NEAR + foe.getBbWidth() / 2.0 && way.y >= -OVER;
            if (there || !foe.isAlive() || foe.level() != level || now - from >= LONGEST
                    || wielder.onGround() && now - from > OFF_THE_GROUND) {
                Cloud.end(data, now, BleachConfig.get(BleachConfig.KATEN_WAIT_TICKS));
                lands(level, wielder, data);
                return;
            }
            wielder.setDeltaMovement(way.normalize().scale(Math.min(SPEED, way.length())));
            wielder.hurtMarked = true;
            SpiritSenses.particles(level, ParticleTypes.CHERRY_LEAVES, wielder.getX(), wielder.getY() + 1.0, wielder.getZ(),
                    4, 0.3, 0.5, 0.3, 0.0);
        }

        private void lands(ServerLevel level, Player wielder, SoulData data) {
            float harm = ZanpakutoLogic.artDamage(data, Math.min(BleachConfig.get(BleachConfig.KATEN_LEAP_MOST),
                    BleachConfig.get(BleachConfig.KATEN_LEAP_SHARE) + height * BleachConfig.get(BleachConfig.KATEN_LEAP_PER_BLOCK)),
                    false);
            wielder.setDeltaMovement(Vec3.ZERO);
            wielder.hurtMarked = true;
            wielder.swing(InteractionHand.MAIN_HAND, true);
            Vec3 from = wielder.getEyePosition();
            for (LivingEntity each : BankaiArts.within(level, wielder, from, WIDE + from.y - wielder.getY())) {
                BankaiArts.strike(level, wielder, each, KIND, from, each == foe ? harm : harm / 2.0F);
            }
            SpiritSenses.particles(level, ParticleTypes.GUST, wielder.getX(), wielder.getY() + 0.3, wielder.getZ(), 1, 0.0, 0.0,
                    0.0, 0.0);
            SpiritSenses.play(wielder, SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 1.0F, 0.9F, false);
        }
    }

    // ---- Bushōgoma ----

    /**
     * The top: it runs along the ground, up a step and down three, till it meets somebody, a wall or its end. There it
     * stands and spins on, holds whoever is in it, cuts them, and throws off whatever is shot at it.
     */
    private static final class Top implements SpiritArt.Cast {
        private static final double RUNS = 0.8, WIDE = 1.7, HIGH = 1.0;
        private static final int FURTHEST = 20, SPINS = 34, BETWEEN = 11;
        private Vec3 at;
        private final Vec3 along;
        private int ran, spun = -1;

        private Top(Vec3 at, Vec3 along) {
            this.at = at;
            this.along = along;
        }

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (spun < 0) {
                List<LivingEntity> met = in(level, wielder);
                if (!met.isEmpty()) {
                    at = met.getFirst().position();
                    spun = 0;
                } else if (++ran > FURTHEST || !run(level, wielder)) {
                    spun = 0;
                }
            }
            if (spun >= 0) {
                if (spun % BETWEEN == 0) {
                    for (LivingEntity each : in(level, wielder)) {
                        if (spun == 0) {
                            SpiritArts.hold(wielder, each, "bushogoma", SPINS / 20.0, COLOUR);
                        }
                        BankaiArts.strike(level, wielder, each, KIND, at.add(0.0, HIGH, 0.0),
                                ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.KATEN_TOP_SHARE), false));
                    }
                }
                if (++spun > SPINS) {
                    Cloud.end(data, now, BleachConfig.get(BleachConfig.KATEN_WAIT_TICKS));
                    return;
                }
            }
            throwOff(level, wielder, at, WIDE);
            draw(level, now);
        }

        private List<LivingEntity> in(ServerLevel level, Player wielder) {
            return BankaiArts.within(level, wielder, at.add(0.0, HIGH, 0.0), WIDE);
        }

        /** One tick's way over the ground. False if there is none. */
        private boolean run(ServerLevel level, Player wielder) {
            for (double step : new double[] {0.5, 1.5}) {
                Vec3 from = at.add(0.0, step, 0.0), to = from.add(along);
                if (clear(level, wielder, from, to).getType() == HitResult.Type.MISS) {
                    HitResult floor = clear(level, wielder, to, to.add(0.0, -3.0 - step, 0.0));
                    at = floor.getType() == HitResult.Type.MISS ? to.subtract(0.0, step, 0.0) : floor.getLocation();
                    return true;
                }
            }
            return false;
        }

        private void draw(ServerLevel level, long now) {
            for (int i = 0; i < 9; i++) {
                double up = 0.3 * i, turn = now * 0.9 + i * 0.8, wide = 0.4 + 0.45 * up;
                SpiritSenses.particles(level, i % 3 == 0 ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.CLOUD,
                        at.x + Math.cos(turn) * wide, at.y + 0.1 + up, at.z + Math.sin(turn) * wide, 1, 0.0, 0.0, 0.0, 0.0);
            }
            if (now % 4L == 0L) {
                SpiritSenses.particles(level, ParticleTypes.SWEEP_ATTACK, at.x, at.y + 1.0, at.z, 1, 0.6, 0.5, 0.6, 0.0);
            }
        }
    }

    /** Throws off all that is shot at what whirls here, on this floor and so wide, but not what its wielder or a friend shoots. */
    static void throwOff(ServerLevel level, Player wielder, Vec3 at, double wide) {
        for (Projectile shot : level.getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(wide, 0.0, wide)
                .expandTowards(0.0, 3.0, 0.0), shot -> shot.getOwner() != wielder && !Friends.spares(wielder, shot.getOwner()))) {
            Vec3 out = shot.position().subtract(at).multiply(1.0, 0.0, 1.0).normalize();
            shot.setDeltaMovement(out.scale(0.6).add(0.0, 0.3, 0.0));
            shot.hurtMarked = true;
        }
    }

    private static HitResult clear(ServerLevel level, Player wielder, Vec3 from, Vec3 to) {
        return SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wielder))
                .block();
    }

    // ---- Kageoni ----

    /** Whether this body throws a shadow to step into or out of: there is some light, and ground not far under it. */
    private static boolean casts(LivingEntity body) {
        Level level = body.level();
        return level.getMaxLocalRawBrightness(BlockPos.containing(body.getEyePosition())) >= LIGHT
                && !level.noCollision(body, body.getBoundingBox().expandTowards(0.0, -SHADOW_FALLS, 0.0));
    }

    /** Where he would come up: on the ground at this one's back, or else at a side of it, or null if there is no room, or only fire. */
    @Nullable
    private static Vec3 behind(Player wielder, LivingEntity foe) {
        if (!(foe.level() instanceof ServerLevel level)) {
            return null;
        }
        double off = (foe.getBbWidth() + wielder.getBbWidth()) / 2.0 + 0.4;
        for (float turn : new float[] {180.0F, 90.0F, -90.0F}) {
            Vec3 beside = foe.position().add(Vec3.directionFromRotation(0.0F, foe.yBodyRot + turn).scale(off));
            HitResult floor = clear(level, wielder, beside.add(0.0, 0.6, 0.0), beside.add(0.0, -SHADOW_FALLS, 0.0));
            // From the foe, whom he sees, to there the way is open: through no pane, fence or door.
            AABB room = wielder.getDimensions(Pose.STANDING).makeBoundingBox(floor.getLocation().add(0.0, 1.0E-3, 0.0));
            if (floor.getType() != HitResult.Type.MISS && clear(level, wielder, foe.getBoundingBox().getCenter(),
                    floor.getLocation().add(0.0, 1.0, 0.0)).getType() == HitResult.Type.MISS && level.noCollision(wielder, room)
                    && !SafeLanding.isHarmful(level, wielder, room) && !SafeLanding.touchesLava(level, room)) {
                return floor.getLocation();
            }
        }
        return null;
    }

    private static void tag(ServerLevel level, Player wielder, SoulData data, LivingEntity foe) {
        Vec3 out = behind(wielder, foe);
        sink(level, wielder.position());
        wielder.stopRiding();
        wielder.teleportTo(out.x, out.y, out.z);
        wielder.resetFallDistance();
        if (wielder instanceof ServerPlayer player) {
            player.lookAt(EntityAnchorArgument.Anchor.EYES,
                    new Vec3(foe.getX(), Math.min(player.getEyeY(), foe.getEyeY()), foe.getZ()));
        }
        sink(level, out);
        wielder.swing(InteractionHand.MAIN_HAND, true);
        BankaiArts.strike(level, wielder, foe, KIND, wielder.getEyePosition(),
                ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.KATEN_SHADOW_SHARE), false));
    }

    /** A pool of black on the ground, which somebody goes into or comes out of. */
    private static void sink(ServerLevel level, Vec3 at) {
        for (int i = 0; i < 24; i++) {
            float turn = i * Mth.TWO_PI / 24.0F, wide = i % 2 == 0 ? 0.9F : 0.5F;
            SpiritSenses.particles(level, ParticleTypes.SQUID_INK, at.x + Mth.cos(turn) * wide, at.y + 0.05,
                    at.z + Mth.sin(turn) * wide, 1, 0.0, 0.0, 0.0, 0.0);
        }
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.PLAYERS, 1.0F, 0.6F);
    }
}
