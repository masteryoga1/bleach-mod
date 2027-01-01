package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Shunpo, the flash step: a burst of speed too fast to follow, a few blocks in an instant. On the
 * ground it runs along the ground the way the player is steering, climbing or dropping a block at a
 * time, and carries on level across a gap rather than following a cliff down. In the air or on
 * reishi footing it follows the player's gaze (at most 45° up or down) when they steer straight
 * ahead. It stops short of walls, lava, anything harmful and the world border. Distance, cost and
 * cooldown come from Hohō (see {@link ShinigamiLogic#flashStepDistance}). A Quincy's Hirenkyaku shares
 * the key, and the way the path is found and the landing (see {@link Hirenkyaku}). An awakened
 * Fullbringer in its own body who cannot flash step takes Bringer Light instead (see
 * {@link BringerLight}). In a race its key does what it does for all of them ({@link Race#step}). Asked for while sneaking, it can leave the soul's image behind (see {@link Utsusemi}).
 */
public final class FlashStep {
    /** How finely the path is checked. */
    private static final double STEP = 0.25;
    /** How high a grounded step may climb to get past something, tried in order. */
    private static final double[] LIFTS = {0.5, 1.0};
    /** How far down a grounded step looks for ground before treating the way ahead as a drop. */
    private static final double SETTLE = 1.05;
    private static final float MAX_AIR_PITCH = 45.0F;
    static final double MIN_DISTANCE = 1.0;

    /**
     * Where a flash step ends.
     *
     * @param end       the feet at the end, centred
     * @param supported whether something solid is under the feet there
     */
    public record DashPath(Vec3 end, boolean supported) {
    }

    private FlashStep() {
    }

    /**
     * The player pressed the flash step key while steering this way (each from -1 to 1, as the
     * movement keys give them). An Arrancar uses Sonído instead (see {@link Sonido}), as a Visored's whole Hollow does
     * ({@link FullHollowArts#step}), a Hollow that is an Adjuchas or more pounces ({@link Pounce}), and a Quincy may
     * Hirenkyaku (see {@link QuincyLogic#movementFor}). An awakened Fullbringer in its own body who
     * cannot flash step takes Bringer Light (see {@link BringerLight#answers}); one who can keeps
     * Shunpo. A soul held by a Bakudō cannot flash step at all.
     */
    public static void perform(ServerPlayer player, float forward, float left) {
        // In a race all step alike.
        if (Race.step(player, forward, left)) {
            return;
        }
        // Before Sonído and Hirenkyaku, so all three meet the hold.
        if (!isFree(player)) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (ArrancarLogic.isArrancar(data)) {
            Sonido.perform(player, data, forward, left, now);
            return;
        }
        if (Pounce.knows(data)) {
            Pounce.perform(player, data, forward, left, now);
            return;
        }
        // A Visored's Hollow, out whole, has a Sonído of its own.
        if (FullHollow.in(data)) {
            if (mayUseArts(player, data, now)) {
                FullHollowArts.step(player, data, forward, left, now);
            }
            return;
        }
        // A Quincy Fullbringer with no Hirenkyaku yet, or none left, takes Bringer Light (or Shunpo, if it can flash
        // step) rather than a refusal.
        if (QuincyLogic.movementFor(data, QuincyLogic.holdsCross(player), now) == QuincyLogic.Movement.HIRENKYAKU
                && (QuincyLogic.knowsHirenkyaku(data) || !BringerLight.answers(data))) {
            Hirenkyaku.perform(player, data, forward, left);
            return;
        }
        // An awakened Fullbringer in its own body who cannot flash step pushes off the soul of the ground instead.
        if (BringerLight.answers(data) && !ShinigamiLogic.canFlashStep(data, now)) {
            BringerLight.perform(player, data, forward, left);
            return;
        }
        if (!mayShunpo(player, data, now) || now - data.lastFlashStepAt < ShinigamiLogic.flashStepCooldownTicks(data)) {
            return;
        }
        float cost = costFor(player, data);
        boolean leavesImage = Utsusemi.answers(player, data, cost, now);
        if (leavesImage) {
            cost = Utsusemi.cost(cost);
        }
        if (data.reiryoku() - cost < 0.5F) {
            refuse(player, "message.bleach.flash_step.too_weak");
            return;
        }
        double distance = distanceFor(player, data);
        if (distance < MIN_DISTANCE) {
            refuse(player, "message.bleach.flash_step.weighed_down");
            return;
        }

        boolean onFooting = ReishiFooting.isActive(player);
        boolean grounded = player.onGround() && !onFooting;
        Vec3 start = player.position();
        Vec3 direction = direction(player.getYRot(), player.getXRot(), forward, left, !grounded);
        DashPath path = sweepFor(player, direction, distance, grounded, onFooting);
        Vec3 end = path.end();
        if (!reachable(start, end)) {
            refuse(player, "message.bleach.flash_step.blocked");
            return;
        }

        SoulLogic.trySpend(player, data, cost);
        data.lastFlashStepAt = now;
        SoulLogic.addStatXp(player, data, Stat.HOHO, BleachConfig.get(BleachConfig.SHUNPO_HOHO_XP));
        Milestones.grant(player, Milestones.SHUNPO);
        // The streaks of a step where the soul stood would give the image away.
        if (leavesImage) {
            Utsusemi.shed(player, data, now);
        } else {
            effects(level, player, start, direction);
        }
        effects(level, player, end, direction);
        Vec3 heard = leavesImage ? end : start;
        heard(level, player, player, heard);
        land(player, data, path, onFooting, grounded);
        // At the soul's own ears, which are no longer where the others hear it.
        player.playNotifySound(ModSounds.FLASH_STEP.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
    }

    /**
     * Whether this player has a soul and a body that could dash now, by whichever art. Held by a Bakudō, by one of Zommari's
     * eyes or in Baraggan's ring, or in a gigai, it is told so; arms that are only bound still step.
     */
    static boolean isFree(ServerPlayer player) {
        if (!SoulLogic.hasSoul(player) || !player.isAlive() || player.isSpectator() || player.isPassenger()
                || player.isSleeping() || player.isFallFlying()) {
            return false;
        }
        if (player.hasEffect(ModEffects.BAKUDO_HELD)) {
            refuse(player, "message.bleach.bakudo.held");
            return false;
        }
        if (player.hasEffect(ModEffects.LIQUID)) {
            refuse(player, "message.bleach.getsuga.liquid");
            return false;
        }
        if (player.hasEffect(ModEffects.AMOR_LEG)) {
            refuse(player, "message.bleach.amor.leg");
            return false;
        }
        // Only a step begun in Baraggan's ring: one begun outside may end in it.
        if (player.hasEffect(ModEffects.HUSH)) {
            refuse(player, "message.bleach.baraggan.hurry");
            return false;
        }
        return !SoulForm.gigaiShuts(player);
    }

    /**
     * Whether nothing keeps this soul from its Shinigami arts now: the body it is in, Gritz, the Hollow within, or a power
     * lent away. If something does, it is told what.
     */
    static boolean mayUseArts(ServerPlayer player, SoulData data, long now) {
        if (SoulForm.shuts(player) || !hasItself(player, data)) {
            return false;
        }
        if (ShinigamiLogic.hasShinigamiPower(data) && ShinigamiLogic.isPowerLent(data, now)) {
            refuse(player, "message.bleach.power_lent");
            return false;
        }
        return true;
    }

    /** Whether this soul's body is its own to use, whatever art of whichever path it is for: if Gritz or the Hollow within has it, it is told so. */
    static boolean hasItself(ServerPlayer player, SoulData data) {
        if (player.hasEffect(ModEffects.GRITZ)) {
            refuse(player, "message.bleach.gritz.bound");
            return false;
        }
        // The Hollow holding the body uses none of them for its host.
        if (VisoredLogic.takenOver(data)) {
            refuse(player, "message.bleach.visored.takeover.sealed");
            return false;
        }
        return true;
    }

    /** Whether this soul may flash step now, but for its reiryoku and its wait: if not, it is told why. */
    static boolean mayShunpo(ServerPlayer player, SoulData data, long now) {
        if (!mayUseArts(player, data, now)) {
            return false;
        }
        if (!ShinigamiLogic.canFlashStep(data, now)) {
            // A Hollow is told that Sonído is an Arrancar's, not that it never learned Shunpo.
            refuse(player, HollowPlayerLogic.isHollow(data) ? "message.bleach.sonido.hollow" : "message.bleach.flash_step.untrained");
            return false;
        }
        return true;
    }

    /**
     * How far this soul's flash step goes now, in blocks: as far as its Hohō takes it, a quarter shorter for each level
     * of Slowness, and further in a Bankai of speed, after Hohō's longest ({@link BankaiForms#shunpoDistanceFactor}).
     */
    public static double distanceFor(Player player, SoulData data) {
        MobEffectInstance slowness = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        return ShinigamiLogic.flashStepDistance(data, slowness != null ? slowness.getAmplifier() : -1)
                * BankaiForms.shunpoDistanceFactor(player, data);
    }

    /** What this soul's flash step costs now: what its Hohō makes it, less in a Bankai of speed, and at least 1. */
    public static float costFor(Player player, SoulData data) {
        return (float) Math.max(1.0, ShinigamiLogic.flashStepCost(data) * BankaiForms.shunpoCostFactor(player, data));
    }

    /**
     * The path a dash from where the player stands would take. The dasher's own footing is left out
     * while it is found, so they can dash down off their plates.
     *
     * @param onFooting whether the player is standing on reishi footing now
     */
    static DashPath sweepFor(ServerPlayer player, Vec3 direction, double distance, boolean grounded, boolean onFooting) {
        return sweepFrom(player, player.getBoundingBox(), direction, distance, grounded, onFooting);
    }

    /** The same from where the player's body would be in this box. */
    static DashPath sweepFrom(ServerPlayer player, AABB box, Vec3 direction, double distance, boolean grounded,
                              boolean onFooting) {
        FootingState footing = player.getData(SoulAttachments.FOOTING);
        try {
            footing.active = false;
            return sweep(player.serverLevel(), player, box, direction, distance, grounded);
        } finally {
            footing.active = onFooting;
        }
    }

    /** Whether a dash from {@code start} that ends at {@code end} goes anywhere: somewhere real, far enough away. */
    static boolean reachable(Vec3 start, Vec3 end) {
        return Double.isFinite(end.x) && Double.isFinite(end.y) && Double.isFinite(end.z)
                && end.distanceTo(start) >= MIN_DISTANCE;
    }

    /**
     * Moves the player to the end of a dash. From footing they stay on footing at the new height;
     * from the ground to the ground they land as if they had run there; otherwise they stand on
     * footing where it ends if they may, or carry on through the air as they were.
     */
    static void land(ServerPlayer player, SoulData data, DashPath path, boolean onFooting, boolean grounded) {
        Vec3 end = path.end();
        if (onFooting) {
            player.teleportTo(end.x, end.y, end.z);
            ReishiFooting.reanchorAfterDash(player);
        } else if (grounded && path.supported()) {
            // From the ground to the ground lands as if they had run there.
            player.teleportTo(end.x, end.y, end.z);
            player.resetFallDistance();
        } else if (!ReishiFooting.startAfterDash(player, data, end)) {
            // From the air, or into it with no footing: keep the way they were moving, and how far
            // they have fallen. The move itself is absolute, so the client's lag is not added to it.
            Vec3 motion = player.getKnownMovement();
            player.teleportTo(end.x, end.y, end.z);
            player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), motion));
        }
    }

    static void refuse(ServerPlayer player, String key, Object... arguments) {
        player.displayClientMessage(Component.translatable(key, arguments).withStyle(ChatFormatting.GRAY), true);
    }

    /** What this body's flash step this way leaves in the air, at either end of it: seen by all who see the body. */
    public static void effects(ServerLevel level, LivingEntity body, Vec3 feet, Vec3 way) {
        if (SoulLogic.isSpirit(body)) {
            PowerLooks.one(level, PowerLooks.step(PowerTint.STEP), feet, way);
        } else {
            level.sendParticles(PowerLooks.step(PowerTint.STEP), feet.x, feet.y, feet.z, 0, way.x, way.y, way.z, 1.0);
        }
    }

    /** It is heard here, by all but this one, and a spirit's only by those who see spirits. */
    public static void heard(ServerLevel level, LivingEntity body, @Nullable ServerPlayer but, Vec3 at) {
        if (SoulLogic.isSpirit(body)) {
            SpiritSenses.play(level, at.x, at.y, at.z, ModSounds.FLASH_STEP.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false, but);
        } else {
            level.playSound(but, at.x, at.y, at.z, ModSounds.FLASH_STEP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    /**
     * The way a flash step goes. Steering is taken relative to where the player faces (yaw 0 faces
     * +Z, and steering left then goes +X). In the air, steering straight ahead (or not at all)
     * follows the gaze instead, tilted at most 45°.
     *
     * @return a unit vector
     */
    public static Vec3 direction(float yaw, float pitch, float forward, float left, boolean air) {
        if (air && left == 0.0F && forward >= 0.0F) {
            return Vec3.directionFromRotation(Mth.clamp(pitch, -MAX_AIR_PITCH, MAX_AIR_PITCH), yaw);
        }
        Vec3 input = new Vec3(left, 0.0, forward);
        input = input.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : input.normalize();
        double radians = yaw * Mth.DEG_TO_RAD;
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        return new Vec3(input.x * cos - input.z * sin, 0.0, input.z * cos + input.x * sin);
    }

    /**
     * Follows the path a flash step would take from {@code start}, in steps of {@link #STEP}, and
     * stops at the last place the body fits safely, short of the Shakonmaku.
     *
     * @param grounded whether the step runs along the ground, climbing and dropping a block at a
     *                 time; otherwise it flies straight
     */
    public static DashPath sweep(Level level, Entity entity, AABB start, Vec3 direction, double max, boolean grounded) {
        Vec3 step = direction.scale(STEP);
        AABB box = start;
        boolean settling = grounded;
        int steps = (int) Math.floor(max / STEP + 1.0E-6);
        for (int i = 0; i < steps; i++) {
            AABB next = box.move(step);
            // A body already past the world border may move along it or back in, but no further out.
            double border = outsideBorder(level, box) + 1.0E-7;
            if (!isFree(level, entity, next, border)) {
                if (!grounded) {
                    break;
                }
                AABB lifted = null;
                for (double lift : LIFTS) {
                    AABB candidate = next.move(0.0, lift, 0.0);
                    if (isFree(level, entity, candidate, border)) {
                        lifted = candidate;
                        break;
                    }
                }
                if (lifted == null) {
                    break;
                }
                next = lifted;
            } else if (!grounded && SafeLanding.touchesLava(level, next.expandTowards(0.0, -1.0, 0.0))) {
                // Reishi cannot harden in lava, so a step through the air never ends right above it.
                break;
            }
            if (settling) {
                // Never run out over lava, even where the ground is only a step down.
                if (lavaUnderfoot(level, entity, next)) {
                    break;
                }
                Vec3 settle = Entity.collideBoundingBox(entity, new Vec3(0.0, -SETTLE, 0.0), next, level, List.of());
                if (settle.y <= -SETTLE + 1.0E-7) {
                    // Nothing within a block below: a drop, so carry on level from here.
                    settling = false;
                } else {
                    AABB settled = next.move(settle);
                    if (isFree(level, entity, settled, border)) {
                        next = settled;
                    }
                }
            }
            // The Shakonmaku turns a body back as walking would, so the step ends short of it.
            if (ShakonmakuEvents.stops(level, entity, feet(box), feet(next))) {
                break;
            }
            box = next;
        }
        Vec3 end = feet(box);
        return new DashPath(end, !level.noCollision(entity, box.move(0.0, -0.01, 0.0)));
    }

    /** Where a body in this box stands: the middle of its bottom. */
    private static Vec3 feet(AABB box) {
        return new Vec3(box.getCenter().x, box.minY, box.getCenter().z);
    }

    /** How far the box sticks out past the world border, or 0 if it is inside. */
    private static double outsideBorder(Level level, AABB box) {
        WorldBorder border = level.getWorldBorder();
        return Math.max(0.0, Math.max(Math.max(border.getMinX() - box.minX, box.maxX - border.getMaxX()),
                Math.max(border.getMinZ() - box.minZ, box.maxZ - border.getMaxZ())));
    }

    /**
     * Whether lava lies within a step down under any part of the body with nothing solid over it, so
     * a foot could go in. Lava under the ground itself, as under a bridge, does not count.
     */
    private static boolean lavaUnderfoot(Level level, Entity entity, AABB box) {
        CollisionContext context = CollisionContext.of(entity);
        int top = Mth.floor(box.minY - 1.0E-7);
        int bottom = Mth.floor(box.minY - SETTLE);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(box.minX + 1.0E-7); x <= Mth.floor(box.maxX - 1.0E-7); x++) {
            for (int z = Mth.floor(box.minZ + 1.0E-7); z <= Mth.floor(box.maxZ - 1.0E-7); z++) {
                for (int y = top; y >= bottom; y--) {
                    pos.set(x, y, z);
                    if (level.getFluidState(pos).is(FluidTags.LAVA)) {
                        return true;
                    }
                    if (!level.getBlockState(pos).getCollisionShape(level, pos, context).isEmpty()) {
                        break;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Whether the body fits here: loaded, no further past the world border than {@code border}
     * blocks, nothing in the way, nothing harmful and no lava.
     */
    private static boolean isFree(Level level, Entity entity, AABB box, double border) {
        return level.hasChunksAt(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ),
                        Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ))
                && outsideBorder(level, box) <= border
                && level.noCollision(entity, box) && !SafeLanding.isHarmful(level, entity, box)
                && !SafeLanding.touchesLava(level, box);
    }
}
