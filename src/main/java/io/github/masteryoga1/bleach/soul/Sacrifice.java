package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.HarribelArts;
import io.github.masteryoga1.bleach.entity.TiburonWater;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Sacrifice, Harribel's: its bearer gives some of its blood, water climbs over it and falls, and a great wave goes out before
 * it that carries its foes away. In the second release it goes out on every side.
 */
final class Sacrifice implements AspectArt {
    static final AspectArt ART = new Sacrifice();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("cascada")), true, 1);
    /** Ticks the water climbs, and how fast it carries one off in blocks a tick. */
    private static final int CLIMBS = 12;
    private static final double CARRIES = 1.0;
    /** How many walls go out on every side, each a little over the next, as one alone is {@link TiburonWater#ARC} wide. */
    private static final int WALLS = 4;

    private Sacrifice() {
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        float blood = (float) (bearer.getMaxHealth() * BleachConfig.get(BleachConfig.SACRIFICE_BLOOD));
        if (bearer.getHealth() <= blood + 1.0F) {
            return Component.translatable("message.bleach.aspect.sacrifice.hurt");
        }
        Vec3 floor = AspectEvents.floor(level, bearer);
        if (floor == null) {
            return Component.translatable("message.bleach.aspect.ground");
        }
        bearer.setHealth(bearer.getHealth() - blood);
        Wave wave = new Wave(level, full);
        for (int wall = 0; wall < (full ? WALLS : 1); wall++) {
            wave.waters.add(TiburonWater.pour(bearer, floor, TiburonWater.FALLS, bearer.getYRot() + wall * 360.0F / WALLS, CLIMBS));
        }
        data.going = wave;
        SpiritSenses.particles(level, ParticleTypes.DAMAGE_INDICATOR, bearer.getX(), bearer.getY(0.6), bearer.getZ(), 8, 0.3, 0.3, 0.3, 0.1);
        SpiritSenses.play(bearer, ModSounds.HARRIBEL_CASCADA.get(), SoundSource.PLAYERS, 1.3F, 0.9F, false);
        return null;
    }

    private static final class Wave implements Going {
        /** The world it was called in: it does not follow its bearer to another. */
        private final ServerLevel begun;
        private final boolean full;
        private final List<TiburonWater> waters = new ArrayList<>();
        /** Those that one of its walls has struck. */
        private final Set<LivingEntity> struck = new HashSet<>();
        private int age;

        private Wave(ServerLevel begun, boolean full) {
            this.begun = begun;
            this.full = full;
        }

        /** Until it has let it fall. */
        @Override
        public boolean needsArms() {
            return age < CLIMBS;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            if (level != begun) {
                return false;
            }
            int fallen = ++age - CLIMBS;
            if (fallen < 0) {
                return true;
            }
            if (fallen == 0) {
                bearer.swing(InteractionHand.MAIN_HAND, true);
                SpiritSenses.play(bearer, ModSounds.HARRIBEL_CASCADA_FALLS.get(), SoundSource.PLAYERS, 1.6F, 1.0F, false);
            }
            float harm = AspectLogic.harm(data, DeathAspect.SACRIFICE, full);
            for (TiburonWater water : waters) {
                for (LivingEntity each : water.passes(bearer, fallen)) {
                    if (struck.add(each) && BankaiArts.strikeBeside(level, bearer, each, KIND, water.position(), harm)) {
                        each.clearFire();
                        HarribelArts.safePush(level, each, each.position().subtract(water.position()), CARRIES);
                    }
                }
            }
            return fallen < TiburonWater.FALL_TICKS;
        }

        @Override
        public void ended(Player bearer) {
            waters.forEach(TiburonWater::discard);
        }
    }
}
