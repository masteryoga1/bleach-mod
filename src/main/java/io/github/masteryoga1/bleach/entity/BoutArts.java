package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.PowerLooks;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * One of the Royal Guard, or of Xcution, at its arts ({@link BoutArt}) in a bout: it stands still, the art's ground is drawn,
 * and from as long before it lands as a soul needs to run off that ({@link BoutArt.Ground#toLeave}) it aims no more. Between
 * two it fights with plain blows, and oftener than not it does not do the same one twice. A Bakudō on it breaks one off.
 */
final class BoutArts<F extends SparringShinigami> extends Goal {
    private static final ResourceKey<DamageType> ART = type("royal_art"), CUT = type("sayafushi");
    /** The ticks between two drawings of an art's ground, and those it stands there after the art has landed. */
    private static final int DRAWN_EVERY = 4, AFTER = 8;
    /** The ticks from one art to the next, and with half its health gone. */
    private static final int REST = 50, HURRIED = 32;

    private final F guard;
    /** The arts it has now. */
    private final Supplier<? extends List<? extends BoutArt<F>>> known;
    @Nullable
    private BoutArt<F> art, last, asked;
    private int age;
    private long next;
    /** The way it aims, level and of length 1, and the spot it has marked. */
    private Vec3 way = new Vec3(0.0, 0.0, 1.0), mark = Vec3.ZERO;

    BoutArts(F guard, Supplier<? extends List<? extends BoutArt<F>>> known) {
        this.guard = guard;
        this.known = known;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private static ResourceKey<DamageType> type(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id(name));
    }

    /** The harm of an art of this one's. */
    static DamageSource source(SparringShinigami fighter) {
        return source(fighter, ART);
    }

    private static DamageSource source(SparringShinigami fighter, ResourceKey<DamageType> type) {
        return new DamageSource(fighter.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), fighter);
    }

    @Override
    public boolean canUse() {
        Player foe = guard.foe();
        long now = guard.level().getGameTime();
        // The first comes a while after the count, so that a soul may see first whom it fights.
        next = guard.fights(foe) ? next == 0L ? now + REST : next : 0L;
        if (next == 0L || now < next && asked == null || guard.beaten() || guard.getTarget() != foe || BakudoEffect.bound(guard) || !guard.hasLineOfSight(foe)) {
            return false;
        }
        if (asked != null) {
            art = asked;
            asked = null;
            return true;
        }
        float health = guard.getHealth() / guard.getMaxHealth();
        List<BoutArt<F>> arts = known.get().stream().<BoutArt<F>>map(each -> each)
                .filter(each -> each.suits(guard, guard.distanceTo(foe), health)).toList();
        if (arts.isEmpty()) {
            return false;
        }
        BoutArt<F> drawn = arts.get(guard.getRandom().nextInt(arts.size()));
        art = drawn == last ? arts.get(guard.getRandom().nextInt(arts.size())) : drawn;
        return true;
    }

    /** Whatever it is at ends, and it does this one next. */
    void begin(BoutArt<F> asked) {
        art = null;
        this.asked = asked;
    }

    @Override
    public void start() {
        age = 0;
        last = art;
        guard.getNavigation().stop();
        aim();
        mark();
        guard.setTelling(true);
        guard.playSound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.2F, 1.2F);
    }

    @Override
    public boolean canContinueToUse() {
        return art != null && guard.fights(guard.foe()) && !guard.beaten() && !BakudoEffect.bound(guard)
                && guard.foe().level() == guard.level() && age <= art.tell() + (art.ground().times() - 1) * art.ground().every() + AFTER;
    }

    @Override
    public void stop() {
        art = null;
        guard.setTelling(false);
        next = guard.level().getGameTime() + (guard.getHealth() <= guard.getMaxHealth() * 0.5F ? HURRIED : REST);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        // Asked anew only every other tick, so the bout may be over by this one.
        if (!canContinueToUse() || !(guard.level() instanceof ServerLevel level)) {
            return;
        }
        age++;
        int tell = art.tell(), every = art.ground().every(), still = tell - art.ground().toLeave();
        int until = age <= tell ? tell - age : (art.ground().times() - 1) * every + tell - age;
        if (until >= 0) {
            // More than one blow marks each spot anew, once the last has landed there.
            int left = until % every;
            if (age < still) {
                aim();
                mark();
            } else if (age > tell && left == every - 1) {
                mark();
            }
            art.told(level, guard, mark, age <= tell ? until : left);
            // At once, and just as it stays where it is.
            if (age == 1 || (age <= tell ? age - still : every - 1 - left) % DRAWN_EVERY == 0) {
                art.ground().draw(level, guard.position(), way, mark);
            }
            if (age == tell || age > tell && left == 0) {
                land(level);
                if (!guard.fights(guard.foe())) {
                    // That was the last blow of the bout, and it stands where it stood before.
                    return;
                }
            }
        }
        guard.getLookControl().setLookAt(guard.getEyePosition().add(way));
        guard.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        guard.yBodyRot = guard.getYRot();
    }

    private void aim() {
        Vec3 to = guard.foe().position().subtract(guard.position()).multiply(1.0, 0.0, 1.0);
        way = to.lengthSqr() < 1.0E-4 ? way : to.normalize();
    }

    private void mark() {
        mark = guard.foe().position();
    }

    private void land(ServerLevel level) {
        Player foe = guard.foe();
        Vec3 from = guard.position();
        guard.swing(InteractionHand.MAIN_HAND);
        art.ground().burst(level, from, way, mark);
        Vec3 heard = art.shape() == BoutArt.Shape.SPOT ? mark : from;
        level.playSound(null, heard.x, heard.y, heard.z, art.ground().sound(), SoundSource.PLAYERS, 1.2F, 0.9F);
        boolean struck = art.strikes(from, way, mark, foe) && (art.shape() == BoutArt.Shape.SPOT || guard.hasLineOfSight(foe))
                && foe.hurt(source(guard, art == RoyalArt.SAYAFUSHI ? CUT : ART), (float) (guard.getAttributeValue(Attributes.ATTACK_DAMAGE) * art.harm(guard)));
        if (struck) {
            PowerLooks.cut(foe, guard, art.ground().tint(), 1.3F);
        }
        if (guard.fights(foe)) {
            art.landed(level, guard, way, struck ? foe : null);
            guard.artLanded();
        }
    }
}
