package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Starrk's Cero Metralleta, released: he levels both pistols to one side, by chance, a row of lights is lit from there along
 * an arc before him, and then a thin Cero a tick crosses that arc and comes back; and he stands a while more, his arms down.
 * The arc is fixed as he begins, its middle and its slope on his foe, and follows nobody. Two places are safe: behind stone,
 * or a Dankū that would hold a Bala of his, and right by him, inside the row, whence a third landed blow stops it all
 * ({@link Starrk#hurt}). What ends every wind-up does so too, and nothing else: with that foe dead, gone or behind stone he
 * fires on. However it ends, its wait counts from its beginning. No block breaks. Public for the tests.
 *
 * <p>Under {@code starrk_both_share} of his bar it is of one pistol: it crosses once, and with its first line half a pack
 * comes from his other hand ({@link PackGoal#sends}), which three blows do not send home. The pack's own wait is as it was.
 */
public final class MetralletaGoal extends WindUpGoal {
    /** In no tag, as a Cero's is in none. */
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("cero_metralleta"));
    private static final CeroBeam.Kind LINE = new CeroBeam.Kind(DAMAGE, true, Integer.MAX_VALUE);
    /** In ticks: from one end of the arc to the other, a line on each and one as it begins; how long his arms are down then;
     * how long a line is seen, of every second one; and how soon a light is lit anew, before any goes out. */
    private static final int CROSSES = 40, RESTS = 30, SEEN = 6, RELIT = 8;
    /** From him, in blocks: how far off a foe may be as he begins, and his lines go; within how much across the ground they
     * pass a soul by; and where the row hangs, at his middle's height, and they begin. */
    private static final double REACH = 24.0, UNDER = 3.0, ROW = 2.5;
    /** Half a line's width: at the config's 120 degrees a line and a man are as wide as two lines are apart at that reach, so
     * nobody stands between them. */
    private static final float HALF = 0.35F;

    private final Starrk his;
    /** Whom this crossing has struck, or a shield has kept from it: a set and not the half second a blow leaves, or one who
     * runs with the light would be struck again and again. */
    private final Set<LivingEntity> met = new HashSet<>();
    /** The way to the arc's middle, with its slope; and how far it turns a tick, in radians, to the one side or the other. */
    private Vec3 middle = Vec3.ZERO;
    private float turn;
    /** The ticks its lights are told in, and how many of them are lit; and whether it is of one pistol. */
    private int told, lit;
    private boolean one;

    MetralletaGoal(Starrk his) {
        super(his, BleachConfig.STARRK_VOLLEY_SECONDS, BleachConfig.STARRK_VOLLEY_WIND_UP_TICKS);
        this.his = his;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return BleachConfig.get(BleachConfig.STARRK_VOLLEY_SECONDS) > 0 && his.isReleased() && his.distanceTo(target) < REACH;
    }

    /** He has been turned to his foe. One nearer than {@link #UNDER} slopes the arc as if it were as far. */
    @Override
    protected void begins() {
        LivingEntity foe = his.getTarget();
        double slope = foe == null ? 0.0 : (foe.getY(0.5) - his.getY(0.5))
                / Math.max(UNDER, foe.position().subtract(his.position()).horizontalDistance());
        middle = Vec3.directionFromRotation(0.0F, his.getYRot()).add(0.0, slope, 0.0).normalize();
        turn = BleachConfig.get(BleachConfig.STARRK_VOLLEY_DEGREES) * Mth.DEG_TO_RAD / CROSSES
                * (his.getRandom().nextBoolean() ? 1.0F : -1.0F);
        told = BleachConfig.get(BleachConfig.STARRK_VOLLEY_WIND_UP_TICKS);
        lit = 0;
        one = BleachConfig.get(BleachConfig.STARRK_PACK_SECONDS) > 0
                && his.gauge() < BleachConfig.get(BleachConfig.STARRK_BOTH_SHARE);
        met.clear();
        relock(way(0));
        his.getLookControl().setLookAt(light(0)); // Or his head would go back for two ticks to whom he was looking at.
        his.sweeps(one);
    }

    /** The way to this step of the arc, 0 to {@link #CROSSES}, from the end it starts from. */
    private Vec3 way(int step) {
        return middle.yRot(turn * (step - CROSSES * 0.5F));
    }

    /** Where the light of this step hangs and its line begins, short of any stone there. */
    private Vec3 light(int step) {
        return his.shortOfWall(his.getBoundingBox().getCenter().add(way(step).scale(ROW)), 1.0F);
    }

    /** Lights the row, one for each step, an eighth of a block apart, with a click every third tick, and keeps it lit till
     * the last line: some 5 motes a tick. Called on every tick, his arms down too. */
    @Override
    protected void winds(int ticks) {
        int before = lit;
        lit = his.sweeping() ? Math.min(CROSSES + 1, (CROSSES + 1) * (ticks + 1) / told) : 0;
        for (int step = 0; step < lit; step++) {
            if (step >= before || (step + ticks) % RELIT == 0) {
                his.motes((ServerLevel) his.level(), light(step), 1, 0.0);
            }
        }
        if (ticks < told && ticks % 3 == 0) {
            sounds(ModSounds.STARRK_LIGHT.get(), light(lit), 0.8F + 0.8F * ticks / told);
        }
        if (one) {
            PackGoal.light(his, (double) ticks / told);
        }
    }

    private void sounds(SoundEvent sound, Vec3 at, float pitch) {
        SpiritSenses.play((ServerLevel) his.level(), at.x, at.y, at.z, sound, his.getSoundSource(), 2.0F, pitch, false);
    }

    @Override
    protected void loose(Vec3 way) {
        his.setAct(one ? Starrk.ONE_GUN : Starrk.SWEEPS);
        if (one) {
            his.packTill = his.level().getGameTime() + PackGoal.LASTS;
            PackGoal.sends(his, (BleachConfig.get(BleachConfig.STARRK_WOLVES) + 1) / 2);
        }
        fires(0);
    }

    /** The tick of its last line. */
    private int last() {
        return one ? CROSSES : 2 * CROSSES;
    }

    @Override
    protected boolean goesOn(int ticks) {
        return ticks < last() + RESTS;
    }

    /** Over, and with two pistols back; and whom it struck on its way over it may strike once more. */
    @Override
    protected void follows(int ticks, Vec3 way) {
        if (ticks > last()) {
            his.setAct(Starrk.LOWERS);
        } else {
            fires(CROSSES - Math.abs(ticks - CROSSES));
        }
        if (ticks == CROSSES) {
            met.clear();
        }
    }

    /** One line. A blow's own knock is left: some 2 blocks straight away from him and never over a line, it takes nobody out
     * of the way back but one who was all but out of reach. */
    private void fires(int step) {
        ServerLevel server = (ServerLevel) his.level();
        Vec3 way = way(step), from = light(step);
        CeroBeam.Spec spec = new CeroBeam.Spec((float) (BleachConfig.get(BleachConfig.STARRK_VOLLEY_DAMAGE)
                * BleachConfig.get(BleachConfig.ARRANCAR_NPC_DAMAGE_MULTIPLIER)), REACH - ROW, HALF, 0.0F, 0.0F, 0, 0.0F,
                his.look().bladeColour(), 1, 0, false);
        relock(way);
        CeroBeam.Shot shot = CeroBeam.fire(server, his, AaronieroArts.standIn(server, from), from, way, spec, LINE, soul ->
                met.contains(soul) || soul.position().subtract(his.position()).horizontalDistance() <= UNDER);
        met.addAll(shot.struck());
        met.add(shot.shielded()); // Or null, whom no line meets.
        if (step % 2 == 0) {
            CeroBeam.trace(server, his, shot, HALF, spec.colour(), SEEN);
            sounds(ModSounds.STARRK_METRALLETA.get(), from, 1.0F);
        }
    }
}
