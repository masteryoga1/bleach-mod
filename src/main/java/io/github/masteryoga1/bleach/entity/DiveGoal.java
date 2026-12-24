package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ulquiorra's dive, in Murciélago alone: he rises, hangs with his wings wide over a ring laid once under his foe, comes down
 * on it and kneels, spent. The ways out are to leave the ring, to have stone between, and to harm him while he hangs
 * ({@link Ulquiorra#hurt}). Public for the tests.
 */
public final class DiveGoal extends WindUpGoal {
    /** Tagged for no knockback of vanilla's, which would lift a soul over a rail: the push is its own. */
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("murcielago"));
    /** The ticks he rises, hangs, falls at most and is spent on his knee; and that it lasts from the hang on, at most. */
    public static final int RISE_TICKS = 15, HANG_TICKS = 20, FALL_TICKS = 8, SPENT_TICKS = 30, LONGEST = 100;
    /** How near and far a foe may be, how high he rises, the clear air he needs over his head, and a floor under a foe. */
    private static final double NEAREST = 4.0, FARTHEST = 14.0, UP = 4.0, CLEAR = 6.0, DOWN = 6.0;
    /** At home, how far from the axis he comes down at most: his box's corner, 0.43 further, is still short of the rail. */
    private static final double WITHIN = 27.5;
    /** His pace as he falls, in blocks a tick; how high the harm is dealt from; and the push, as a share of his shove. */
    private static final double PACE = 2.0, CHEST = 1.1, PUSH = 0.88;

    private final Ulquiorra his;
    /** Where he will come down, locked as his hang begins. */
    @Nullable
    private Vec3 place;
    /** The ticks of his fall still to come, and those he has been spent, on the ground. */
    private int falls, spent;

    DiveGoal(Ulquiorra his) {
        super(his, BleachConfig.ULQUIORRA_DIVE_SECONDS, () -> RISE_TICKS);
        this.his = his;
    }

    /** Asks for a place too, from where he would hang, or a foe he cannot come down on would have him rise for nothing. */
    @Override
    protected boolean mayBegin(LivingEntity target) {
        double off = target.position().subtract(his.position()).horizontalDistance();
        return BleachConfig.get(BleachConfig.ULQUIORRA_DIVE_SECONDS) > 0 && his.form() == NamedEspada.RELEASED
                && his.level() instanceof ServerLevel server && his.onGround() && !BakudoEffect.held(his)
                && off >= NEAREST && off <= FARTHEST && his.mayLand(server, his.position()) && his.onHisGround(target)
                && server.noCollision(his, his.getBoundingBox().expandTowards(0.0, CLEAR, 0.0))
                && under(server, target, his.position().add(0.0, UP, 0.0)) != null;
    }

    /** Where he would come down from here, by a clear way: the floor under this foe, at home his own; or null. */
    @Nullable
    private Vec3 under(ServerLevel server, LivingEntity foe, Vec3 from) {
        Vec3 spot = foe.position(), flat = spot.multiply(1.0, 0.0, 1.0);
        if (server.dimension() == BleachWorlds.HUECO_MUNDO && flat.length() > WITHIN) {
            spot = flat.normalize().scale(WITHIN).add(0.0, Ulquiorra.ROW.ground().post().y, 0.0);
        }
        double drop = Entity.collideBoundingBox(his, new Vec3(0.0, -DOWN, 0.0), his.getBoundingBox()
                .move(spot.subtract(his.position())), server, List.of()).y;
        Vec3 end = spot.add(0.0, drop + 0.001, 0.0); // A hair over it, or rounding could sink his way's end into it.
        return drop > -DOWN && his.mayLand(server, end) && end.distanceTo(from) <= FALL_TICKS * PACE
                && flies(server, from, end).distanceToSqr(end) < 1.0E-6 ? end : null;
    }

    /** How far his body comes straight from here to there, stopped by what stops a flash step through the air. */
    private Vec3 flies(ServerLevel server, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        int steps = Math.max(1, Mth.ceil(way.length() * 4.0)); // Whole ones, so that a clear way ends just there.
        AABB body = his.getBoundingBox().move(from.subtract(his.position()));
        return FlashStep.sweep(server, his, body, way.scale(4.0 / steps), steps / 4.0, false).end();
    }

    @Override
    protected void begins() {
        falls = spent = 0;
        his.setWinds(Ulquiorra.RISE);
        SpiritSenses.play(his, ModSounds.ULQUIORRA_WINGS.get(), his.getSoundSource(), 2.0F, 1.0F, false);
    }

    @Override
    protected void loose(Vec3 way) {
        his.setWinds(Ulquiorra.HANG);
    }

    /** A Bakudō's hold ends it as a bind does, unless he is down, or dropping, spent. */
    @Override
    public boolean canContinueToUse() {
        return super.canContinueToUse() && (!BakudoEffect.held(his)
                || his.winds() == Ulquiorra.SPENT && falls == 0);
    }

    @Override
    protected boolean goesOn(int ticks) {
        return ticks < LONGEST && spent < SPENT_TICKS;
    }

    /** From its first tick to its last, his motion set anew on each: so no blow or push carries him over an edge. */
    @Override
    protected void winds(int ticks) {
        ServerLevel server = (ServerLevel) his.level();
        byte shown = his.winds();
        his.setDeltaMovement(0.0, shown == Ulquiorra.RISE ? UP / RISE_TICKS : shown == Ulquiorra.HANG || falls > 0 ? 0.0
                : Math.min(0.0, his.getDeltaMovement().y), 0.0);
        if (shown == Ulquiorra.HANG) {
            hangs(server, ticks - RISE_TICKS);
        } else if (falls > 0) {
            his.setPos(flies(server, his.position(), his.position().lerp(place, 1.0 / falls)));
            his.hasImpulse = true; // So a client is told of each tick of it, not of each third.
            if (--falls == 0 && his.position().distanceToSqr(place) < 1.0E-6) {
                strikes(server);
            }
        } else if (shown == Ulquiorra.SPENT && his.onGround()) {
            spent++;
        }
    }

    /** Low motes on this ring, 24 of them, a fourth on each tick. */
    static void ring(ServerLevel server, Vec3 middle, double radius, int tick) {
        for (float turn = tick % 4 * 15.0F; turn < 360.0F; turn += 60.0F) {
            Vec3 at = middle.add(Vec3.directionFromRotation(0.0F, turn).scale(radius));
            SpiritSenses.particles(server, ResurreccionEvents.dust(Ulquiorra.BLADE_GREEN), at.x, at.y + 0.1, at.z, 1,
                    0.0, 0.0, 0.0, 0.0);
        }
    }

    /** On its first tick the place is locked, or with none he drops, spent. The ring shows on each. */
    private void hangs(ServerLevel server, int hung) {
        if (hung == 0) {
            LivingEntity foe = his.getTarget();
            place = foe != null && foe.isAlive() && foe.level() == server ? under(server, foe, his.position()) : null;
            if (place == null) {
                his.setWinds(Ulquiorra.SPENT);
                return;
            }
            relock(place.subtract(his.position()));
        }
        ring(server, place, BleachConfig.get(BleachConfig.ULQUIORRA_DIVE_RADIUS), hung);
        if (hung == HANG_TICKS - 1) {
            falls = Math.max(1, Mth.ceil(place.distanceTo(his.position()) / PACE));
            his.setWinds(Ulquiorra.SPENT);
        }
    }

    /** Harms each whom his Cero would in the ring and in the open from its middle, and pushes it out along the ground. */
    private void strikes(ServerLevel server) {
        double radius = BleachConfig.get(BleachConfig.ULQUIORRA_DIVE_RADIUS);
        Marker art = new Marker(EntityType.MARKER, server); // What a shield meets, not his hand: never added.
        art.setPos(place.add(0.0, CHEST, 0.0));
        DamageSource source = CeroBeam.sourceOf(server, his, art, new CeroBeam.Kind(DAMAGE, true, Integer.MAX_VALUE));
        for (LivingEntity creature : CeroBeam.inCone(server, null, art.position(), new Vec3(0, 1, 0), radius, 360.0F)) {
            Vec3 out = creature.position().subtract(place);
            if (CeroBeam.mayStrike(his, creature) && out.horizontalDistance() <= radius
                    && creature.hurt(source, (float) BleachConfig.get(BleachConfig.ULQUIORRA_DIVE_DAMAGE))) {
                creature.setDeltaMovement(Ulquiorra.shove(creature.position(), out, creature.onGround(),
                        server.dimension() == BleachWorlds.HUECO_MUNDO).multiply(PUSH, 1.0, PUSH));
                creature.hurtMarked = true;
            }
        }
    }
}
