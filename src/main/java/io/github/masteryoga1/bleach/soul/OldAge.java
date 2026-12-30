package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Baraggan;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.Respira;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Old age, Baraggan's: a breath creeps over the ground where its bearer looks and lies there for a while. Whoever stands in it
 * is worn away and ages: slower, and with less life to it. In the second release three go out at once.
 */
final class OldAge implements AspectArt {
    static final AspectArt ART = new OldAge();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(Baraggan.BREATH_DAMAGE, true, 1);
    /** Blocks a head goes in a tick, for how many ticks, and how many degrees are between two. */
    private static final double PACE = 0.4;
    private static final int GOES = 50, FULL_GOES = 70;
    private static final float FAN = 28.0F;
    /** Ticks between two places where a head leaves its breath, and between two looks at who stands in it. */
    private static final int LEAVES = 5, EACH = 10;
    /** How far over the floor it goes, as its Espada's does. */
    private static final double OVER = 1.1;
    /** The most of its bearer's full Cero that the tenth of a foe's life a year takes may be: greater ones do not age. */
    private static final float YEAR = 0.5F, TENTH = 0.1F;

    private OldAge() {
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        Vec3 floor = AspectEvents.floor(level, bearer);
        if (floor == null) {
            return Component.translatable("message.bleach.aspect.ground");
        }
        Breath breath = new Breath(level, full);
        for (int side = full ? -1 : 0; side <= (full ? 1 : 0); side++) {
            breath.heads.add(new Head(floor, Vec3.directionFromRotation(0.0F, bearer.getYRot() + side * FAN).scale(PACE)));
        }
        data.going = breath;
        SpiritSenses.play(bearer, ModSounds.BARAGGAN_BREATH.get(), SoundSource.PLAYERS, 1.5F, full ? 0.8F : 1.0F, false);
        return null;
    }

    private static final class Head {
        private final Vec3 way;
        private Vec3 at;

        private Head(Vec3 at, Vec3 way) {
            this.at = at;
            this.way = way;
        }
    }

    /** Breath that lies here until then. */
    private record Lies(Vec3 at, long clears) {
        private boolean holds(LivingEntity each) {
            Vec3 off = each.position().subtract(at);
            return off.horizontalDistanceSqr() <= Respira.REACH * Respira.REACH && Math.abs(off.y) <= Respira.REACH;
        }
    }

    private static final class Breath implements Going {
        /** The world it was breathed in: it does not follow its bearer to another. */
        private final ServerLevel begun;
        private final boolean full;
        private final List<Head> heads = new ArrayList<>();
        private final List<Lies> bed = new ArrayList<>();
        private int age;

        private Breath(ServerLevel begun, boolean full) {
            this.begun = begun;
            this.full = full;
        }

        /** Once out it goes on by itself. */
        @Override
        public boolean needsArms() {
            return false;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            if (level != begun) {
                return false;
            }
            boolean leaves = age % LEAVES == 0;
            for (Head head : heads) {
                SpiritSenses.particles(level, Respira.HEAD, head.at.x, head.at.y + 0.8, head.at.z, 4, 0.4, 0.4, 0.4, 0.0);
                SpiritSenses.particles(level, Respira.HEAD, head.at.x, head.at.y + 0.3, head.at.z, 4, 1.1, 0.1, 1.1, 0.0);
                if (leaves) {
                    bed.add(new Lies(head.at, now + Math.round(BleachConfig.get(BleachConfig.OLD_AGE_LIES_SECONDS) * 20.0)));
                }
            }
            heads.removeIf(head -> age >= (full ? FULL_GOES : GOES) || !creeps(level, bearer, head));
            bed.removeIf(each -> each.clears <= now);
            if (age % 4 == 0) {
                for (Lies each : bed) {
                    SpiritSenses.particles(level, Respira.BED, each.at.x, each.at.y + 0.4, each.at.z, 2, 1.1, 0.15, 1.1, 0.0);
                }
            }
            if (++age % EACH == 0) {
                ages(level, bearer, data);
            }
            return !heads.isEmpty() || !bed.isEmpty();
        }

        /** A step on over the floor. Stone, a pit or a Dankū ends it. */
        private static boolean creeps(ServerLevel level, Player bearer, Head head) {
            Vec3 to = Respira.along(level, bearer, head.at, head.way.x, head.way.z);
            if (to == null || DankuWall.meet(level, head.at.add(0.0, OVER, 0.0), to.add(0.0, OVER, 0.0), bearer,
                    DankuWall.Art.HADO) != null) {
                return false;
            }
            head.at = to;
            return true;
        }

        /** Whoever stands in it is worn, and carries a year more, unless its life is too great for that. */
        private void ages(ServerLevel level, Player bearer, SoulData data) {
            AABB about = bed.stream().map(each -> new AABB(each.at, each.at)).reduce(AABB::minmax).orElse(null);
            if (about == null) {
                return;
            }
            float harm = AspectLogic.harm(data, DeathAspect.OLD_AGE, full);
            for (LivingEntity each : SpiritProjectiles.creaturesIn(level, about.inflate(Respira.REACH), each -> CeroBeam.mayStrike(bearer, each)
                    && bed.stream().anyMatch(lies -> lies.holds(each)))) {
                Vec3 at = each.position();
                BankaiArts.strikeBeside(level, bearer, each, KIND, at, harm);
                if (each.isAlive() && each.getMaxHealth() * TENTH <= AspectLogic.harm(data, DeathAspect.OLD_AGE, YEAR)
                        && YearsEffect.of(each) < SpiritArts.grip(bearer, each, YearsEffect.MOST)) {
                    YearsEffect.give(each, 1, bearer);
                    SpiritSenses.play(level, at.x, at.y, at.z, ModSounds.BARAGGAN_RATTLE.get(), SoundSource.PLAYERS, 0.6F, 1.2F, false);
                }
            }
        }
    }
}
