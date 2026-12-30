package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.PackMaster;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;

import java.util.List;
import javax.annotation.Nullable;

/** An Arrancar calls on the aspect of death that an Espada's seat gave it, or takes up another's. Server side. */
public final class AspectEvents {
    public static final String KEY = "key.bleach.advanced_art";
    private static final String MESSAGE = "message.bleach.aspect.";
    /** What a call that did something adds to the mastery of the aspect. */
    private static final int LEARNS = 2;
    /** How wide an art looks that takes more than one, in degrees, and how far under a bearer in the air the floor may be. */
    private static final float LOOKS = 100.0F;
    private static final double FLOOR = 16.0;

    private AspectEvents() {
    }

    static void register(IEventBus bus) {
        // Before its own blow is weighed against its victim's reiatsu, and one at it against its Hierro.
        bus.addListener(EventPriority.HIGH, Rage::onIncomingDamage);
        bus.addListener(EventPriority.HIGH, Despair::onIncomingDamage);
    }

    /** Whether the advanced art key is an aspect's for this soul: an Arrancar's, but for one that knows Shinigami arts and is sealed. */
    static boolean claimsKey(Player player, SoulData data) {
        return ArrancarLogic.isArrancar(data) && (ArrancarLogic.released(data) || switches(player)
                || !ShinigamiLogic.spirituallyTrained(data));
    }

    /** Sneaking, but not on its way down through the air. */
    static boolean switches(Player player) {
        return player.isShiftKeyDown() && !player.getAbilities().flying;
    }

    /** The key goes down: sneaking, the next aspect is taken up, else the one borne is called on. */
    static void onKey(ServerPlayer player, SoulData data) {
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            return;
        }
        if (switches(player)) {
            next(player, data);
        } else {
            press(player, data, player.level().getGameTime());
        }
    }

    /**
     * Calls on the aspect this Arrancar bears, if its release, its reiryoku and the last call allow it. The first check that
     * fails is told, and nothing is paid.
     *
     * @return whether it did something
     */
    public static boolean press(Player player, SoulData data, long now) {
        if (!(player.level() instanceof ServerLevel level) || Negacion.refused(player)) {
            return false;
        }
        DeathAspect aspect = AspectLogic.borne(data).orElse(null);
        long rests = AspectLogic.record(data).readyAt() - now;
        Component refusal = aspect == null ? Component.translatable(MESSAGE + "none")
                : !ArrancarLogic.released(data) ? Component.translatable(MESSAGE + "sealed",
                        Component.keybind("key.bleach.zanpakuto_release"))
                : armsShut(player) ? Component.translatable(ShikaiEvents.Result.BOUND.messageKey())
                : data.going != null ? Component.translatable(MESSAGE + "going")
                : rests > 0L ? Component.translatable(MESSAGE + "rests", (rests + 19L) / 20L)
                : !AspectLogic.affords(data, aspect) ? Component.translatable(MESSAGE + "reiryoku")
                : AspectArt.of(aspect).press(level, player, data, SegundaEtapa.in(data), now);
        if (refusal != null) {
            tell(player, refusal, ChatFormatting.GRAY);
            return false;
        }
        SoulLogic.trySpend(player, data, AspectLogic.cost(data, aspect));
        AspectLogic.set(data, AspectLogic.record(data).resting(now, AspectLogic.rest(data, aspect)));
        SpiritSenses.particles(level, dust(aspect, 1.2F), player.getX(), player.getY(0.6), player.getZ(), 24, 0.45, 0.6, 0.45,
                0.0);
        if (player instanceof ServerPlayer soul) {
            Milestones.grant(soul, Milestones.ASPECT);
        }
        learn(player, data, aspect, LEARNS);
        sync(player, data);
        return true;
    }

    /** This aspect is mastered so much more, up to all there is, which is told once. */
    static void learn(Player player, SoulData data, DeathAspect aspect, int points) {
        AspectRecord record = AspectLogic.record(data);
        int before = record.mastered(aspect.seat());
        if (before >= AspectRecord.FULL) {
            return;
        }
        AspectLogic.set(data, record.withMastered(aspect.seat(), before + points));
        if (before + points >= AspectRecord.FULL) {
            player.sendSystemMessage(Component.translatable(MESSAGE + "mastered", aspect.displayName())
                    .withStyle(ChatFormatting.GREEN));
            if (player instanceof ServerPlayer soul) {
                Milestones.grant(soul, Milestones.ASPECT_MASTERED);
            }
        }
    }

    // ---- Which one ----

    /** The aspect of the next seat it has won is taken up, or it is told of the only one. */
    static void next(Player player, SoulData data) {
        List<DeathAspect> won = AspectLogic.won(data);
        if (won.isEmpty()) {
            tell(player, Component.translatable(MESSAGE + "none"), ChatFormatting.GRAY);
            return;
        }
        take(player, data, won.get((won.indexOf(AspectLogic.borne(data).orElseThrow()) + 1) % won.size()));
        sync(player, data);
    }

    /** This aspect is taken up, and its bearer told what it does. */
    public static void take(Player player, SoulData data, DeathAspect aspect) {
        AspectLogic.set(data, AspectLogic.record(data).withSeat(aspect.seat()));
        player.sendSystemMessage(Component.translatable(MESSAGE + "taken", aspect.seat(), aspect.displayName()
                .copy().withStyle(style -> style.withColor(aspect.colour())), aspect.does()));
    }

    /** These seats are won: their aspects are told, the last of them taken up already ({@link EspadaRecord#withSeat}). */
    static void won(Player player, List<Integer> seats) {
        for (int seat : seats) {
            DeathAspect.of(seat).ifPresent(aspect -> player.sendSystemMessage(Component.translatable(MESSAGE + "won", seat,
                    aspect.displayName(), Component.keybind(KEY)).withStyle(ChatFormatting.GREEN)));
        }
    }

    // ---- What goes on ----

    /** One tick of an Arrancar's art that takes a while. */
    static void tick(Player player, SoulData data, long now) {
        AspectArt.Going going = data.going;
        if (going != null && (!(player.level() instanceof ServerLevel level) || !ArrancarLogic.released(data)
                || !player.isAlive() || going.needsArms() && armsShut(player) || !going.tick(level, player, data, now))) {
            stop(player, data);
        }
    }

    /** Whatever art goes on ends: with the release too. */
    static void stop(Player player, SoulData data) {
        AspectArt.Going going = data.going;
        data.going = null;
        if (going != null) {
            going.ended(player);
        }
    }

    // ---- Helpers ----

    /** The wolves of light this one has out now, or null. */
    @Nullable
    public static PackMaster pack(Player player) {
        return SoulLogic.hasSoul(player) && SoulLogic.get(player).going instanceof PackMaster pack ? pack : null;
    }

    /**
     * Whom an art takes by a look: the one the look itself meets first; or, where it may take more than one, the nearest of
     * those within 50 degrees of the look. None behind stone or a Dankū.
     */
    static List<LivingEntity> looked(ServerLevel level, Player bearer, double reach, int most) {
        Vec3 eyes = bearer.getEyePosition(), to = eyes.add(bearer.getLookAngle().scale(reach));
        List<LivingEntity> met = most > 1 ? CeroBeam.inCone(level, bearer, eyes, bearer.getLookAngle(), reach, LOOKS)
                : SpiritProjectiles.metBetween(level, eyes, to, 0.4, each -> CeroBeam.mayStrike(bearer, each)
                        && CeroBeam.inTheOpen(level, eyes, each.getBoundingBox())
                        && !DankuWall.shelters(level, eyes, each.getBoundingBox().getCenter(), bearer, DankuWall.Art.HADO));
        return List.copyOf(met.subList(0, Math.min(met.size(), most)));
    }

    /** The floor under its feet, however it flies, or null with none near. */
    @Nullable
    static Vec3 floor(ServerLevel level, Player bearer) {
        Vec3 from = bearer.position().add(0.0, 0.5, 0.0);
        BlockHitResult under = SpiritClip.clip(level, new ClipContext(from, from.subtract(0.0, FLOOR, 0.0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bearer)).block();
        return under.getType() == HitResult.Type.MISS || under.isInside() ? null : under.getLocation();
    }

    static boolean armsShut(Player player) {
        return BakudoEffect.bound(player) || player.hasEffect(ModEffects.AMOR_ARM);
    }

    static DustParticleOptions dust(DeathAspect aspect, float size) {
        return dust(aspect.colour(), size);
    }

    static DustParticleOptions dust(int colour, float size) {
        return new DustParticleOptions(Vec3.fromRGB24(colour).toVector3f(), size);
    }

    /** A line over the hand. */
    static void tell(Player player, Component line, ChatFormatting colour) {
        player.displayClientMessage(((MutableComponent) line).withStyle(colour), true);
    }

    static void sync(Player player, SoulData data) {
        if (player instanceof ServerPlayer soul) {
            BleachNetwork.syncSoul(soul, data);
        }
    }
}
