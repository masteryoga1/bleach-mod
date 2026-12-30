package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DeathTroupe;
import io.github.masteryoga1.bleach.entity.DeathTroupe.Program;
import io.github.masteryoga1.bleach.entity.InnerHollow;
import io.github.masteryoga1.bleach.entity.MaskDeMasculine;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Kinshara Butōdan, Kinshara's Bankai: two golden hands conduct a troupe of golden dancers, and what they dance is real for
 * whoever hears the music. No shield keeps music off; but one that has no hearing is quite safe, and Mask De Masculine, who
 * would rather have none than listen, tears out his own ears after the first program. The Technique key calls for Sea Drift, a
 * whirlpool; the arts are {@link ButodanArt}'s, and Arpeggio stays as it is.
 */
public final class Butodan {
    /** Ticks between two looks at who hears it, and between two notes. */
    private static final int EACH = 5, NOTE = 10;
    /** The notes it goes round in, as pitches. */
    private static final float[] TUNE = {0.63F, 0.94F, 0.84F, 1.26F, 1.12F, 0.94F, 1.41F, 0.84F};
    /** How long after the first blow of a program Mask De Masculine still hears, in ticks, and until the next look at who does. */
    private static final int DEAFENS = 55;
    /** How far the whirlpool goes to every side, and up; when it first strikes, how long after it again, and its last tick. */
    static final double POOL = 4.0;
    private static final double HIGH = 4.0;
    private static final int FIRST = 12, AGAIN = 10, ENDS = 82;
    /** How hard it pulls in, and round. */
    private static final double IN = 0.10, ROUND = 0.24;
    /** The breath it takes at each blow. */
    private static final int BREATH = 45;
    /** Seconds of a Bakudō of his that must hold a body at all for the music to mean something to it. */
    private static final double SHRUGS = 5.0;

    private Butodan() {
    }

    /** What one soul's Bankai has on: the troupe, who hears it, and who has had enough of it, from when. */
    static final class Stage {
        @Nullable
        private DeathTroupe troupe;
        private List<LivingEntity> hearers = List.of();
        private final Map<LivingEntity, Long> deaf = new HashMap<>();
    }

    /** Whether this troupe is the one that dances for him. */
    public static boolean dances(Player wielder, DeathTroupe troupe) {
        SoulData data = SoulLogic.get(wielder);
        return data.stage != null && data.stage.troupe == troupe && BankaiForms.conducts(wielder, data);
    }

    /** One tick of a soul that may hold the Bankai. */
    static void mind(ServerLevel level, Player wielder, SoulData data, long now) {
        if (!BankaiForms.conducts(wielder, data)) {
            data.stage = data.isBankaiActive() ? data.stage : null; // The troupe goes by itself.
            return;
        }
        if (data.stage == null) {
            data.stage = new Stage();
        }
        Stage stage = data.stage;
        if (stage.troupe == null || stage.troupe.isRemoved() || stage.troupe.level() != level) {
            stage.troupe = DeathTroupe.about(level, wielder);
            SpiritSenses.play(wielder, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 2.0F, 0.5F, false);
        }
        DeathTroupe troupe = stage.troupe;
        troupe.setPos(wielder.position());
        if (data.cast instanceof Sea sea) {
            troupe.plays(Program.SEA, sea.at);
        } else if (data.cast instanceof BankaiArts.Closing fire && fire.art() == ButodanArt.FIRE) {
            troupe.plays(Program.FIRE, fire.at());
        } else {
            troupe.plays(data.cast instanceof ButodanArt.Life ? Program.LIFE : Program.REST, wielder.position());
        }
        if (now % EACH == 0L) {
            double far = BleachConfig.get(BleachConfig.KINSHARA_HEARD);
            stage.hearers = SpiritProjectiles.creaturesIn(level, wielder.getBoundingBox().inflate(far),
                    each -> each.distanceTo(wielder) <= far && hears(wielder, stage, each, now));
        }
        if (now % NOTE == 0L) {
            float pitch = TUNE[(int) (now / NOTE % TUNE.length)];
            SpiritSenses.play(wielder, SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), SoundSource.PLAYERS, 0.5F, pitch, false);
        }
    }

    /** Whether the music means anything to this body: not if it has no ears for it, is too strong, or he may not harm it. */
    private static boolean hears(Player wielder, Stage stage, LivingEntity each, long now) {
        return !(each instanceof InnerHollow) && KidoLogic.mayBind(wielder, each) && !each.hasEffect(ModEffects.SENSELESS)
                && SpiritArts.lasts(wielder, each, SHRUGS) > 0 && now < stage.deaf.getOrDefault(each, Long.MAX_VALUE);
    }

    /** Those who hear it now. */
    static List<LivingEntity> hearers(SoulData data) {
        return data.stage == null ? List.of() : data.stage.hearers.stream().filter(LivingEntity::isAlive).toList();
    }

    /** What a program does to one who hears it, as a share of a Getsuga Tenshō: from above, as no shield is up there. */
    static void plays(ServerLevel level, Player wielder, SoulData data, LivingEntity each, double share, long now) {
        BankaiArts.strikeBeside(level, wielder, each, Kinshara.KIND, new Vec3(each.getX(), each.getEyeY() + 1.0, each.getZ()),
                ZanpakutoLogic.artDamage(data, share, true));
        if (each instanceof MaskDeMasculine && each.isAlive() && data.stage != null
                && data.stage.deaf.putIfAbsent(each, now + DEAFENS) == null) {
            ShikaiEvents.tell(wielder, "message.bleach.butodan.deaf");
        }
    }

    // ---- Sea Drift ----

    /** The Technique key in Bankai: the dancers go round where he looks, and there is a sea there. */
    static void press(ServerLevel level, Player wielder, SoulData data, long now) {
        data.artReadyAt = now + 20L * BleachConfig.get(BleachConfig.KINSHARA_SEA_WAIT_SECONDS);
        wielder.swing(InteractionHand.MAIN_HAND, true);
        data.cast = new Sea(Suzumushi.under(level, wielder), now);
        ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.kinshara.sea"));
        SpiritSenses.play(wielder, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 2.0F, 0.6F, false);
    }

    /** One whirlpool, about this place on the ground, since this game time. */
    private record Sea(Vec3 at, long from) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long into = now - from;
            if (into > ENDS || !BankaiForms.conducts(wielder, data)) {
                Cloud.end(data, now, 0);
                return;
            }
            if (into < FIRST) {
                return;
            }
            boolean strikes = (into - FIRST) % AGAIN == 0L;
            for (LivingEntity each : hearers(data)) {
                Vec3 off = at.subtract(each.position());
                double flat = off.horizontalDistance();
                if (flat > POOL + each.getBbWidth() / 2.0 || Math.abs(off.y) > HIGH) {
                    continue;
                }
                if (into % 2L == 0L && flat > 0.4) {
                    Vec3 in = off.multiply(1.0, 0.0, 1.0).scale(1.0 / flat);
                    Kazeshini.pull(each, new Vec3(in.x * IN - in.z * ROUND, 0.02, in.z * IN + in.x * ROUND));
                }
                if (strikes) {
                    plays(level, wielder, data, each, BleachConfig.get(BleachConfig.KINSHARA_SEA_SHARE), now);
                    each.setAirSupply(Math.max(0, each.getAirSupply() - BREATH));
                    SpiritSenses.particles(level, ParticleTypes.SPLASH, each.getX(), each.getEyeY(), each.getZ(), 12, 0.3, 0.3, 0.3, 0.1);
                    SpiritSenses.play(each, SoundEvents.PLAYER_HURT_DROWN, SoundSource.PLAYERS, 0.7F, 0.9F, false);
                }
            }
            SpiritSenses.particles(level, ParticleTypes.SPLASH, at.x, at.y + 0.4, at.z, 20, POOL * 0.5, 0.3, POOL * 0.5, 0.1);
            if (into % 20L == 0L) {
                SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.WATER_AMBIENT, SoundSource.PLAYERS, 2.0F, 0.8F, false);
            }
        }

        /** Its wait ran from the press. */
        @Override
        public boolean rests() {
            return false;
        }
    }
}
