package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.LeftBody;
import io.github.masteryoga1.bleach.item.SoulCandyItem;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Soul form: a living soul out of its body, as Ichigo is once the badge has knocked him out of his. The soul is a spirit
 * then ({@link SoulData#isSpirit}), which the unaware neither see nor touch, and keeps all it carries and wears; its body
 * lies where it left it ({@link LeftBody}), with the soul's own share of health, until the soul goes back in. What a soul
 * is ({@link SoulState}) does not change by it.
 */
public final class SoulForm {
    /** What kills a soul whose body has died and whose power or blood would have it alive: see {@link #bodyDied}. */
    public static final ResourceKey<DamageType> BODY_LOST =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("body_lost"));
    private static final String LINE = "message.bleach.body.";
    /** How long after telling a soul that its body is being hurt it is told again, in ticks. */
    private static final int ALARM_TICKS = 40;
    /** How far up the soul springs out of its body, in blocks a tick. */
    private static final double SPRING = 0.3;

    private SoulForm() {
    }

    /**
     * Why this soul cannot leave its body now, as the end of a {@code message.bleach.body.} key, or null when it can: soul
     * form is off, it is out already, it has no body of its own (only the living do), it does not know of spirits yet, it
     * is held or busy, or it does not stand on firm ground.
     */
    @Nullable
    public static String refusal(Player player, SoulData data) {
        if (!BleachConfig.get(BleachConfig.SOUL_FORM_ENABLED)) {
            return "disabled";
        }
        if (data.body().kind() == BodyRecord.Kind.LEFT) {
            return "already";
        }
        if (data.state() != SoulState.HUMAN) {
            return "none";
        }
        if (!SoulLogic.isAware(data)) {
            return "unaware";
        }
        if (isHeld(player)) {
            return "held";
        }
        if (VisoredEvents.isDuelling(player) || VisoredLogic.takenOver(data) || BankaiTrial.trial(player.getUUID()) != null
                || Bout.of(player) != null || FieldTrialEvents.running(player) || data.jinzen != null) {
            return "busy";
        }
        if (player.isPassenger() || player.isSleeping() || !player.onGround() || player.isInWater() || player.isInLava()
                || player.isOnFire()) {
            return "unsteady";
        }
        return null;
    }

    /** Dead or only watching, or held fast by a Negación, a Caja or a bind. */
    private static boolean isHeld(Player player) {
        return !player.isAlive() || player.isSpectator() || Negacion.held(player) || BakudoEffect.held(player)
                || BakudoEffect.bound(player);
    }

    /**
     * The soul leaves its body, which drops where it stands, or stays on its feet with a Gikon in it, and is told how to
     * get back in. The body has the share of health the soul has now.
     *
     * @param driven whether a Soul Candy's Gikon has the body from now on
     * @return null once it is out, else why not (see {@link #refusal})
     */
    @Nullable
    public static String leave(Player player, boolean driven) {
        SoulData data = SoulLogic.get(player);
        String refusal = refusal(player, data);
        if (refusal != null || !(player.level() instanceof ServerLevel level)) {
            return refusal;
        }
        data.setBody(BodyRecord.left(BodyRecord.Place.of(player), player.getYRot(),
                player.getHealth() / player.getMaxHealth(), driven));
        LeftBody.stand(level, player, data.body());
        SpiritSenses.particles(level, ParticleTypes.SOUL, player.getX(), player.getY(0.5), player.getZ(), 12, 0.3, 0.5, 0.3,
                0.02);
        SpiritSenses.play(player, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 1.2F, false);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_SMALL_FALL,
                SoundSource.PLAYERS, 1.0F, 0.7F);
        player.setDeltaMovement(player.getDeltaMovement().add(0.0, SPRING, 0.0));
        player.hurtMarked = true;
        settle(player, data);
        tell(player, line(driven ? "left.driven" : "left").withStyle(ChatFormatting.AQUA));
        if (player instanceof ServerPlayer server) {
            Milestones.grant(server, Milestones.OUT_OF_BODY);
        }
        return null;
    }

    /**
     * This player uses this body with this in hand: its own soul feeds an empty one a Soul Candy, or goes back in, or hears
     * why not; anyone else hears whose it is, or what the Gikon in it has to say.
     */
    public static void used(Player player, LeftBody body, ItemStack held) {
        if (body.isOf(player) && !body.isSettled()) {
            return;
        }
        if (body.isOf(player) && !body.isDriven() && held.getItem() instanceof SoulCandyItem) {
            SoulData data = SoulLogic.get(player);
            held.consume(1, player);
            data.setBody(data.body().withDriven(true));
            LeftBody.stand((ServerLevel) body.level(), player, data.body().withHealth(body.healthShare()));
            body.level().playSound(null, body.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0F, 1.2F);
            tell(player, line("fed").withStyle(ChatFormatting.AQUA));
            return;
        }
        String refusal = goBack(player, body);
        if ("not_yours".equals(refusal) && body.isDriven()) {
            tell(player, body.chatter());
        } else if (refusal != null) {
            tell(player, line(refusal, body.getName()).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Tells the soul why it stays in its body (see {@link #refusal}). */
    public static void refuse(Player player, String refusal) {
        tell(player, line(refusal).withStyle(ChatFormatting.GRAY));
    }

    /**
     * The soul goes back into its body, and gets up where that lay, or where the soul stands if there is no room to stand
     * up there. Each keeps the other's wounds: it has the smaller share of health of the two.
     *
     * @return null once it is in, else why not
     */
    @Nullable
    public static String goBack(Player player, LeftBody body) {
        if (!body.isOf(player)) {
            return "not_yours";
        }
        if (isHeld(player)) {
            return "held";
        }
        Vec3 at = body.position();
        float share = body.healthShare();
        body.discard();
        player.stopRiding();
        AABB room = player.getDimensions(Pose.STANDING).makeBoundingBox(at);
        if (player.level().noCollision(player, room)) {
            player.teleportTo(at.x, at.y, at.z);
            player.fallDistance = 0.0F;
        }
        join(player, SoulLogic.get(player), share);
        SpiritSenses.play(player, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.7F, false);
        tell(player, line("back").withStyle(ChatFormatting.AQUA));
        return null;
    }

    /**
     * An operator's way back: the soul is in its body again where the soul stands, wherever the body lay, with the smaller
     * share of health of the two.
     *
     * @return false, changing nothing, for a soul with no body left anywhere
     */
    public static boolean recall(Player player) {
        SoulData data = SoulLogic.get(player);
        if (data.body().kind() != BodyRecord.Kind.LEFT) {
            return false;
        }
        LeftBody body = LeftBody.standing(player.getUUID());
        join(player, data, body == null ? data.body().health() : body.healthShare());
        return true;
    }

    /** The soul is in its body, which has this share of its health left. */
    private static void join(Player player, SoulData data, float share) {
        data.setBody(BodyRecord.NONE);
        player.setHealth(Math.min(player.getHealth(), share * player.getMaxHealth()));
        settle(player, data);
    }

    /**
     * The body this soul left has been hurt: the soul feels it, however far off it is, at most every {@link #ALARM_TICKS}.
     *
     * @param last when it was last told, by the game time, or 0
     * @return when it was last told, now if it was now
     */
    public static long bodyHurt(Player player, float share, long last) {
        long now = player.level().getGameTime();
        if (last != 0L && now - last < ALARM_TICKS) {
            return last;
        }
        player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 1.2F);
        tell(player, line("hurt", percent(share)).withStyle(ChatFormatting.RED));
        return now;
    }

    private static int percent(float share) {
        return Math.max(1, Math.round(share * 100.0F));
    }

    /** The soul screen's row about the body a soul in this world has left, or null for one that has left none. */
    @Nullable
    public static Component screenLine(SoulData data, ResourceKey<Level> here) {
        BodyRecord body = data.body();
        if (body.kind() != BodyRecord.Kind.LEFT) {
            return null;
        }
        BodyRecord.Place place = body.at().orElseThrow();
        BlockPos at = BlockPos.containing(place.pos());
        return Component.translatable("screen.bleach.soul.body", place.world().equals(here)
                ? Component.translatable("screen.bleach.soul.body.at", at.getX(), at.getY(), at.getZ())
                : Component.translatable("screen.bleach.soul.body.away"), percent(body.health()));
    }

    /**
     * The body this living soul left has died: there is nothing to go back to. What death makes of the soul ({@link
     * SoulLogic#diesInto}) it is at once, where it stands, with all it carries: a Substitute a Shinigami, any other a Plus
     * with a fresh Chain of Fate. A soul death would leave a living Human, as an awakened Quincy, dies an ordinary death.
     */
    public static void bodyDied(Player player) {
        SoulData data = SoulLogic.get(player);
        SoulState next = SoulLogic.diesInto(data);
        data.setBody(BodyRecord.NONE);
        if (next == null) {
            settle(player, data);
            player.hurt(new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(BODY_LOST)), Float.MAX_VALUE);
            return;
        }
        SoulLogic.passOn(data, next);
        SoulLogic.applyStatModifiers(player, data);
        settle(player, data);
        player.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.5F);
        player.sendSystemMessage(line("died").withStyle(ChatFormatting.DARK_RED));
        player.sendSystemMessage(line("died." + next.getSerializedName()).withStyle(ChatFormatting.GRAY,
                ChatFormatting.ITALIC));
    }

    /** Sends the soul to its own client; those about it hear of its new look with its next tick. */
    private static void settle(Player player, SoulData data) {
        if (player instanceof ServerPlayer server) {
            BleachNetwork.syncSoul(server, data);
        }
    }

    /** This line of soul form's. */
    public static MutableComponent line(String key, Object... arguments) {
        return Component.translatable(LINE + key, arguments);
    }

    private static void tell(Player player, Component line) {
        player.displayClientMessage(line, true);
    }
}
