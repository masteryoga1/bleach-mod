package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import java.util.EnumSet;
import java.util.function.IntSupplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * An art a named Espada winds up to. Its wait over, at a foe he may begin it at, he turns to it and stands rooted, the way
 * he then faces locked, and on the last tick looses it that way, whoever has stepped aside. His bound arms, a Negación,
 * his fall or his class ({@link NamedEspada#endWindUp}) end it unloosed; no other goal does. Public for the tests.
 */
public abstract class WindUpGoal extends Goal {
    private final NamedEspada espada;
    /** The seconds from its start to its next, the config's, and the ticks its wind-up holds: each read as it starts. */
    private final ModConfigSpec.IntValue seconds;
    private final IntSupplier windUpTicks;
    /** The game time its wait is over: 0 until its first, so it is ready. */
    private long readyAt;
    /** The ticks since it began, how many its wind-up holds as the config said then, and the way it then locked. */
    private int ticks, windUp;
    private Vec3 way = Vec3.ZERO;

    protected WindUpGoal(NamedEspada espada, ModConfigSpec.IntValue seconds, IntSupplier windUpTicks) {
        this.espada = espada;
        this.seconds = seconds;
        this.windUpTicks = windUpTicks;
        setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    /** Whether this art would begin at this foe, whom an art of his may meet: its reach, and his form if kept to one. */
    protected abstract boolean mayBegin(LivingEntity target);

    /** Shows the pose that says he winds up ({@link NamedEspada#windingUp}): the wind-up holds only while it shows. */
    protected abstract void begins();

    /** What is seen on each tick of the wind-up, this many after its first: nothing, unless the art says. */
    protected void winds(int ticks) {
    }

    /** Turns him this way and locks it in place of the last: for an art that moves him as it begins. */
    protected void relock(Vec3 toward) {
        way = new Vec3(toward.x, 0.0, toward.z);
        espada.turnTo(way);
    }

    /** How many ticks its wait, then its wind-up, lasts where the config gives it this many: as many, unless the art says. */
    protected int holds(int ticks) {
        return ticks;
    }

    /** Looses the art this way, which is level: his wind-up is over. */
    protected abstract void loose(Vec3 way);

    /** Whether the art, loosed, goes on this many ticks later, held and ended as its wind-up is: by default never. */
    protected boolean goesOn(int ticks) {
        return false;
    }

    /** What an art that goes on does on each tick, this many after the one that loosed it: nothing, unless it says. */
    protected void follows(int ticks, Vec3 way) {
    }

    /** Counts its wait, and the pause before any other art of his, from now: as it starts, and later if the art asks. */
    protected final void rests() {
        long now = espada.level().getGameTime();
        readyAt = now + holds(BleachConfig.get(seconds) * 20);
        espada.artsFreeAt = now + NamedEspada.ARTS_GAP_TICKS;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = espada.getTarget();
        return espada.level().getGameTime() >= readyAt && espada.mayArt(target) && mayBegin(target);
    }

    /** While his wind-up lasts and holds: alive, neither held nor beaten, his arms free and his pose still shown. */
    @Override
    public boolean canContinueToUse() {
        return (ticks < windUp || goesOn(ticks - windUp)) && espada.isAlive() && !espada.isImmobile() && !espada.isBeaten()
                && !BakudoEffect.bound(espada) && espada.windingUp();
    }

    @Override
    public void start() {
        LivingEntity target = espada.getTarget();
        rests();
        windUp = holds(windUpTicks.getAsInt());
        ticks = 0;
        Vec3 toward = target != null ? target.position().subtract(espada.position()) : espada.getViewVector(1.0F);
        way = new Vec3(toward.x, 0.0, toward.z);
        // A foe straight over or under him: the way his body faces.
        if (way.lengthSqr() < 1.0E-6) {
            way = Vec3.directionFromRotation(0.0F, espada.yBodyRot);
        }
        espada.getNavigation().stop();
        espada.turnTo(way);
        begins();
    }

    /** Counts its wind-up, loosing the art on its last tick if it still holds, else ending it with nothing loosed. */
    @Override
    public void tick() {
        if (!canContinueToUse()) {
            espada.endWindUp();
            return;
        }
        espada.getNavigation().stop();
        espada.turnTo(way);
        winds(ticks);
        if (++ticks == windUp) {
            espada.endWindUp();
            loose(way);
        } else if (ticks > windUp) {
            follows(ticks - windUp, way);
        }
    }

    @Override
    public void stop() {
        espada.endWindUp();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean isInterruptable() {
        return false;
    }
}
