package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.HeiligPfeil;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a spirit bow of its Quincy's own making does ({@link BowDesign.Arts}): how it is drawn, what an arrow does that was drawn all
 * the way, what its element leaves, and a move on the Technique key while the Cross is in hand. What flies from it without a draw,
 * as a stream, a Licht Regen or a Letzt Pfeil, is no other than any Quincy's. All it does is measured by a full draw of its bearer's.
 */
public final class BowArts {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("own_bow"));
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    private static final String MESSAGE = "message.bleach.own_bow.", KEY = "key.bleach.zanpakuto_technique";

    /** What an arrow gives up of its strength for the element it bears, and the ticks between two that leave one. */
    private static final float ELEMENT_SHARE = 0.93F;
    private static final int BRANDS_EVERY = 20;
    /** The arrows beside the one in the middle: how far to each side, in degrees, and what each does beside a plain one. */
    private static final float FAN_DEGREES = 9.0F, FAN_SIDES = 0.4F;
    private static final float BURST = 2.5F, BURST_SHARE = 0.5F;
    /** How far from its way an arrow finds a creature, how near to its way that must lie, and the share it turns in a tick. */
    private static final double FINDS = 12.0, AHEAD = 0.7, TURNS = 0.25;
    /** It flies slower than others, or it would be past before it has turned. */
    private static final float SEEKS_SPEED = 0.75F;
    /** How many walls an arrow glances off. */
    public static final int GLANCES = 3;
    /** What an arrow that grows does when it has flown this far, beside a plain one. */
    private static final float GROWN = 1.2F;
    private static final double GROWS = 24.0;

    private static final float SPEED = 3.0F;
    private static final int LASTS = 30, VOLLEY = 7, VOLLEY_EVERY = 2, RAIN = 14, RAIN_EVERY = 2;
    private static final float VOLLEY_SPREAD = 1.5F;
    private static final double RAIN_REACH = 28.0, RAIN_ROUND = 3.5, RAIN_HIGH = 9.0;
    private static final double CAGE_REACH = 20.0, CAGE_SECONDS = 3.0;
    private static final float CAGE_WIDE = 0.6F;
    private static final double LEAP_UP = 0.85, LEAP_BACK = 0.9;
    private static final int LEAP_FIRST = 5, LEAP_EVERY = 4, LEAP_ARROWS = 3;
    /** How long the bow is seen in the hand that does a move, in ticks. */
    private static final int SEEN = 24;
    private static final int WALL_TICKS = 80, GIANT_TICKS = 14, GIANT_PIERCES = 12;

    private BowArts() {
    }

    // ---- The draw ----

    /** What its own bow does, if it made one and can draw it. */
    @Nullable
    private static BowDesign own(SoulData data) {
        return data.quincy().bow().filter(design -> OwnBows.has(data)).orElse(null);
    }

    /** How its bow is drawn. */
    static BowDesign.Draw draw(SoulData data) {
        BowDesign own = own(data);
        return own == null ? BowDesign.Draw.EVEN : own.arts().draw();
    }

    /** What an arrow off its bow does and costs for how that is drawn, beside one of a plain bow's. */
    public static float drawn(SoulData data) {
        return draw(data).share(QuincyArtsLogic.plainDrawTicks(data));
    }

    /** What a full draw of a plain bow of its bearer's does: what its moves and its element are measured by. */
    private static float full(SoulData data) {
        return (float) (QuincyArtsLogic.boostedFullDamage(data) * BleachConfig.get(BleachConfig.OWN_BOW_STRENGTH));
    }

    /**
     * Looses an arrow off its own bow, drawn this far and paid for; what is asked for is that of a plain bow's. One that was not
     * drawn all the way, or nearly, is a plain one but for its strength.
     *
     * @return what the arrow in the middle does, or -1 when it has no bow of its own and nothing was loosed
     */
    static float loose(Player player, SoulData data, float power, Vec3 from, Vec3 way, float damage, int pierce, float speed, float inaccuracy) {
        BowDesign own = own(data);
        if (own == null) {
            return -1.0F;
        }
        float drawn = damage * drawn(data), fast = speed * own.arts().draw().speed, astray = inaccuracy / own.arts().draw().speed;
        if (power < QuincyLogic.PIERCE_POWER) {
            HeiligPfeil.launch(player.level(), player, from, way, power, drawn, pierce, fast, astray);
            return drawn;
        }
        BowDesign.Shot shot = own.arts().shot();
        if (shot == BowDesign.Shot.SEEK) {
            fast *= SEEKS_SPEED;
        }
        float middle = drawn * ELEMENT_SHARE * shot.share;
        int through = switch (shot) {
            case PIERCE -> pierce + 1;
            case FAN, BURST -> 0;
            default -> pierce;
        };
        HeiligPfeil.launch(player.level(), player, from, way, power, middle, through, fast, astray, arrow -> arrow.bears(new Load(own, shot, full(data), drawn, from)));
        if (shot == BowDesign.Shot.FAN) {
            for (float side : new float[]{-FAN_DEGREES, FAN_DEGREES}) {
                HeiligPfeil.launch(player.level(), player, from, way.yRot((float) Math.toRadians(side)), power, drawn * ELEMENT_SHARE * FAN_SIDES, 0, fast, astray);
            }
        }
        return middle;
    }

    /**
     * What an arrow off such a bow has with it. Server side.
     *
     * @param shot  what it does on its way and where it strikes, or null for an arrow of a move
     * @param full  what its element is measured by
     * @param drawn what a plain arrow off the same draw would do
     * @param from  where it was loosed
     */
    public record Load(BowDesign own, @Nullable BowDesign.Shot shot, float full, float drawn, Vec3 from) {
        /** Whether it glances off walls. */
        public boolean glances() {
            return shot == BowDesign.Shot.BOUNCE;
        }

        /** What it does here, if it would else do so much. */
        public float harm(float harm, Vec3 at) {
            return shot != BowDesign.Shot.GROW ? harm
                    : harm * (1.0F + (GROWN / BowDesign.Shot.GROW.share - 1.0F) * (float) Math.min(1.0, at.distanceTo(from) / GROWS));
        }

        /** Before it flies on for a tick: one that seeks turns a little to whoever is near its path. */
        public void steer(HeiligPfeil arrow) {
            if (shot == BowDesign.Shot.SEEK && arrow.getOwner() instanceof Player bearer) {
                TheWind.wind(arrow, bearer, FINDS, AHEAD, TURNS);
            }
        }

        /** It hurt this one here. */
        public void struck(HeiligPfeil arrow, LivingEntity on, Vec3 at) {
            if (arrow.level() instanceof ServerLevel level && arrow.getOwner() instanceof Player bearer) {
                brand(level, bearer, own, full, on);
                burst(level, bearer, arrow, at, List.of(on));
            }
        }

        /** It met a wall here. */
        public void met(HeiligPfeil arrow, Vec3 at) {
            if (arrow.level() instanceof ServerLevel level && arrow.getOwner() instanceof Player bearer) {
                burst(level, bearer, arrow, at, List.of());
            }
        }

        private void burst(ServerLevel level, Player bearer, HeiligPfeil arrow, Vec3 at, List<LivingEntity> but) {
            if (shot != BowDesign.Shot.BURST) {
                return;
            }
            // From a little back on its way, or a wall it met would shelter all that stands before it.
            Vec3 heart = at.subtract(arrow.getDeltaMovement().normalize().scale(0.15));
            CeroBeam.blastAt(level, bearer, arrow, heart, BURST, drawn * ELEMENT_SHARE * BURST_SHARE, KIND, but);
            PowerLooks.blast(level, heart, PowerTint.of(own.look().light()), BURST);
            OwnArt.motes(level, own.arts().element(), heart, 14, 0.7);
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8F, 1.2F, false);
        }
    }

    /** What its light is made of is left on whom it struck, but no oftener than the slowest of these bows is drawn. */
    private static void brand(ServerLevel level, Player bearer, BowDesign own, float full, LivingEntity on) {
        SoulData data = SoulLogic.get(bearer);
        long now = level.getGameTime();
        OwnArt.motes(level, own.arts().element(), on.getBoundingBox().getCenter(), 5, 0.3);
        OwnArt.Out out = OwnArt.out(data);
        if (now >= out.brandsAt) {
            out.brandsAt = now + BRANDS_EVERY;
            OwnArt.touch(level, bearer, data, new OwnArt.Brand(own.arts().element(), own.look().light(), full, KIND), List.of(on), now, false);
        }
    }

    // ---- The key ----

    /** Whether this hand holds its Cross, and so its bow: in the main hand, or in the other with no zanpakutō in that one. */
    private static boolean atHand(Player player) {
        return QuincyLogic.holdsCross(player) && !(player.getMainHandItem().getItem() instanceof ZanpakutoItem);
    }

    /** The Technique key goes down. Returns whether it was for its bow: for one that made its own and holds its Cross. */
    static boolean onKey(Player player, SoulData data) {
        if (own(data) == null || !atHand(player)) {
            return false;
        }
        press(player, data, player.level().getGameTime());
        return true;
    }

    /** The key with no Cross in hand, and no zanpakutō to answer either: it is told to take its Cross. Returns whether it was. */
    static boolean isAway(Player player, SoulData data) {
        return own(data) != null && !atHand(player) && !press(player, data, player.level().getGameTime());
    }

    /**
     * Calls on the move of its bow, if its power, its reishi and the last call allow it. The first check that fails is told, and
     * nothing is paid.
     *
     * @return whether it did something
     */
    public static boolean press(Player player, SoulData data, long now) {
        BowDesign own = own(data);
        if (own == null || !(player.level() instanceof ServerLevel level) || Negacion.refused(player)) {
            return false;
        }
        BowDesign.Move move = own.arts().move();
        String shut = QuincyLogic.drawRefusal(data);
        long rests = data.quincy().craft().readyAt() - now;
        float cost = move.cost * QuincyLogic.shotCost(1.0F);
        Component refusal = shut != null ? Component.translatable(shut)
                : !QuincyLogic.canUsePowers(data) || !atHand(player) ? Component.translatable(MESSAGE + "cross")
                : AspectEvents.armsShut(player) ? Component.translatable(ShikaiEvents.Result.BOUND.messageKey())
                : data.going != null ? Component.translatable(MESSAGE + "going")
                : rests > 0L ? Component.translatable(MESSAGE + "waits", (rests + 19L) / 20L)
                : !QuincyLogic.trySpendReishi(data, cost) ? Component.translatable(MESSAGE + "reishi") : null;
        if (refusal != null) {
            AspectEvents.tell(player, refusal, ChatFormatting.GRAY);
            return false;
        }
        data.setQuincy(data.quincy().withCraft(data.quincy().craft().called(now, move.seconds * 20)));
        PowerLooks.release(player, PowerTint.of(own.look().light()), PowerLooks.ART);
        player.displayClientMessage(Component.translatable(MESSAGE + "calls", own.name(), Component.translatable(move.key())).withColor(own.look().light()), true);
        if (player instanceof ServerPlayer there) {
            BleachNetwork.broadcastBowOut(there, SEEN);
        }
        begin(level, player, data, own, now);
        AspectEvents.sync(player, data);
        return true;
    }

    /** What it can do now that it is made, and by which key: told to its maker. */
    static void tellMade(Player player, BowDesign own) {
        player.sendSystemMessage(Component.translatable(MESSAGE + "made", Component.translatable(own.arts().move().key()).withColor(own.look().light()),
                Component.keybind(KEY)).withStyle(ChatFormatting.AQUA));
    }

    // ---- What it does ----

    private static void begin(ServerLevel level, Player bearer, SoulData data, BowDesign own, long now) {
        BowDesign.Move move = own.arts().move();
        float harm = full(data) * move.share;
        PowerTint tint = PowerTint.of(own.look().light());
        OwnArt.sound(bearer, own.arts().element(), 0.7F);
        long next = now + 1L; // The key comes between two ticks, and the first one a move is asked in is the next.
        data.going = switch (move) {
            case VOLLEY -> new Volley(own, next, harm / VOLLEY);
            case RAIN -> new Rain(own, rainsOn(bearer), next, harm / RAIN);
            case CAGE -> {
                cage(level, bearer, data, own, harm, now);
                yield null;
            }
            case LEAP -> {
                OwnArt.leaps(bearer, data, Vec3.directionFromRotation(0.0F, bearer.getYRot()).scale(-LEAP_BACK).add(0.0, LEAP_UP, 0.0), now);
                PowerLooks.blast(level, bearer.position(), tint, 1.2F);
                yield new Leap(own, now, harm / LEAP_ARROWS);
            }
            case WALL -> {
                OwnArt.out(data).wallUntil = now + WALL_TICKS;
                SpiritSenses.play(bearer, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.8F, false);
                yield new Wall(own, now);
            }
            case GIANT -> {
                PowerLooks.gather(bearer, tint, 1.0F, GIANT_TICKS);
                SpiritSenses.play(bearer, ModSounds.QUINCY_CROSS_CHARGED.get(), SoundSource.PLAYERS, 1.0F, 0.8F, false);
                yield new Giant(own, now, harm);
            }
        };
    }

    /** One arrow of a move, which bears its element. */
    private static void arrow(ServerLevel level, Player bearer, SoulData data, BowDesign own, Vec3 from, Vec3 way, float harm, float astray) {
        HeiligPfeil.launchVolley(level, bearer, from, way, harm, SPEED, astray, LASTS, arrow -> arrow.bears(new Load(own, null, full(data), harm, from)));
    }

    private static void heard(Player bearer, float pitch) {
        SpiritSenses.play(bearer, ModSounds.HEILIG_PFEIL_FIRE.get(), SoundSource.PLAYERS, 0.8F, pitch, false);
    }

    private static Vec3 bowOf(Player bearer) {
        return bearer.getEyePosition().subtract(0.0, 0.1, 0.0);
    }

    /** Where it is to rain: at whom or what he looks at, or as far off as he can call it, on the ground there if there is any. */
    private static Vec3 rainsOn(Player bearer) {
        HitResult met = GintoSpells.look(bearer, RAIN_REACH);
        Vec3 at = met == null ? bearer.getEyePosition().add(bearer.getLookAngle().scale(RAIN_REACH)) : met.getLocation();
        return clip(bearer, at.add(0.0, 0.2, 0.0), at.subtract(0.0, RAIN_HIGH, 0.0));
    }

    private static Vec3 clip(Player bearer, Vec3 from, Vec3 to) {
        return SpiritClip.clip(bearer.level(), new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bearer)).block().getLocation();
    }

    private static void cage(ServerLevel level, Player bearer, SoulData data, BowDesign own, float harm, long now) {
        Vec3 from = CeroBeam.muzzleOf(bearer, 1.0F);
        int light = own.look().light();
        CeroBeam.Shot shot = CeroBeam.fire(level, bearer, OwnArt.from(level, from), from, bearer.getLookAngle(), OwnArt.line(harm, CAGE_REACH, CAGE_WIDE, light), KIND);
        CeroBeam.trace(level, bearer, shot, 0.1F, light, 8);
        heard(bearer, 0.8F);
        PowerLooks.blast(level, shot.to(), PowerTint.of(light), 1.2F);
        for (LivingEntity each : shot.struck()) {
            if (each.isAlive() && SpiritArts.hold(bearer, each, MESSAGE + "cage", CAGE_SECONDS, light)) {
                PowerTint tint = PowerTint.of(light);
                for (int i = 0; i <= 3; i++) {
                    PowerLooks.one(level, tint.ring(each.getBbWidth() * 0.5F + 0.5F, 14), each.position().add(0.0, each.getBbHeight() * i / 3.0, 0.0), Vec3.ZERO);
                }
                SpiritSenses.play(each, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 1.3F, false);
            }
            brand(level, bearer, own, full(data), each);
        }
    }

    /** A move of this bow: it ends as the Cross is put away, or the power that draws it is gone. */
    private interface OfABow extends OwnMove {
        @Override
        default boolean holds(Player bearer, SoulData data) {
            return QuincyLogic.canUsePowers(data) && atHand(bearer);
        }
    }

    private record Volley(BowDesign own, long from, float harm) implements OfABow {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            long age = now - from;
            if (age % VOLLEY_EVERY == 0L) {
                arrow(level, bearer, data, own, bowOf(bearer), bearer.getLookAngle(), harm, VOLLEY_SPREAD);
                heard(bearer, 1.1F + 0.03F * age);
            }
            return age < (VOLLEY - 1) * VOLLEY_EVERY;
        }
    }

    private record Rain(BowDesign own, Vec3 at, long from, float harm) implements OfABow {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            long age = now - from;
            if (age % 8L == 0L) {
                PowerLooks.one(level, PowerTint.of(own.look().light()).ring((float) RAIN_ROUND, 9), at.add(0.0, 0.15, 0.0), Vec3.ZERO);
            }
            if (age % RAIN_EVERY == 0L) {
                // One after the other of those that stand in it, or anywhere if nobody does.
                List<LivingEntity> under = BankaiArts.within(level, bearer, at.add(0.0, 1.0, 0.0), RAIN_ROUND);
                double turn = bearer.getRandom().nextDouble() * 2.0 * Math.PI, out = Math.sqrt(bearer.getRandom().nextDouble()) * RAIN_ROUND;
                Vec3 on = under.isEmpty() ? at.add(Math.cos(turn) * out, 0.0, Math.sin(turn) * out)
                        : under.get((int) (age / RAIN_EVERY) % under.size()).position();
                Vec3 foot = on.add(0.0, 0.5, 0.0), sky = clip(bearer, foot, foot.add(0.0, RAIN_HIGH, 0.0)).subtract(0.0, 0.3, 0.0);
                arrow(level, bearer, data, own, sky, new Vec3(0.0, -1.0, 0.0), harm, 0.0F);
                PowerLooks.one(level, PowerTint.of(own.look().light()).glow(0.6F, 6), sky, Vec3.ZERO);
                if (age % (2 * RAIN_EVERY) == 0L) {
                    SpiritSenses.play(level, on.x, on.y + 2.0, on.z, ModSounds.HEILIG_PFEIL_FIRE.get(), SoundSource.PLAYERS, 0.6F, 1.4F, false);
                }
            }
            return age < (RAIN - 1) * RAIN_EVERY;
        }
    }

    private record Leap(BowDesign own, long from, float harm) implements OfABow {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            long since = now - from - LEAP_FIRST;
            if (since >= 0L && since % LEAP_EVERY == 0L) {
                arrow(level, bearer, data, own, bowOf(bearer), bearer.getLookAngle(), harm, 0.5F);
                heard(bearer, 1.1F);
            }
            OwnArt.motes(level, own.arts().element(), bearer.position(), 2, 0.2);
            return since < (LEAP_ARROWS - 1) * LEAP_EVERY;
        }
    }

    /** It stands as the wall of an own sword does ({@link OwnArt#onIncomingDamage}), so the two together take no more than one. */
    private record Wall(BowDesign own, long from) implements OfABow {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            if (now % 4 == 0) {
                Vec3 middle = bearer.getBoundingBox().getCenter();
                PowerTint tint = PowerTint.of(own.look().light());
                for (float turn = -OwnArt.WALL_ARC / 2.0F; turn <= OwnArt.WALL_ARC / 2.0F; turn += 20.0F) {
                    Vec3 at = middle.add(Vec3.directionFromRotation(0.0F, bearer.getYRot() + turn).scale(1.4));
                    PowerLooks.one(level, tint.glow(0.45F, 5), at.add(0.0, 0.7 * Math.sin(now * 0.3 + turn), 0.0), Vec3.ZERO);
                }
            }
            return now - from < WALL_TICKS;
        }

        @Override
        public void ended(Player bearer) {
            OwnArt.out(SoulLogic.get(bearer)).wallUntil = SoulData.NEVER;
        }

        @Override
        public boolean needsArms() {
            return false;
        }
    }

    private record Giant(BowDesign own, long from, float harm) implements OfABow {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            if (now - from < GIANT_TICKS) {
                return true;
            }
            Vec3 at = bowOf(bearer), way = bearer.getLookAngle();
            HeiligPfeil.launch(level, bearer, at, way, 1.0F, harm, GIANT_PIERCES, SPEED, 0.0F, arrow -> {
                arrow.bears(new Load(own, null, full(data), harm, at));
                arrow.grow();
            });
            PowerLooks.blast(level, at.add(way.scale(1.5)), PowerTint.of(own.look().light()), 1.6F);
            heard(bearer, 0.6F);
            SpiritSenses.play(bearer, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.0F, 0.8F, false);
            return false;
        }
    }
}
