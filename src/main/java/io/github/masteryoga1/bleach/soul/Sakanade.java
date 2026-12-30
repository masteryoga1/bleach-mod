package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.SpunBlade;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Sakanade, Shinji Hirako's. The Technique key has it spin by the ring at its hilt, and a sweet scent goes out from the holes in
 * its blade: whoever smells it is in the inverted world ({@link Sakasama}). Sneaking, its wielder cuts all who are, from the
 * side on which they do not look for him.
 */
public final class Sakanade implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("sakanade"));
    /** The colour of its scent. */
    public static final int COLOUR = 0xE79AC6;
    /** The ticks for which it spins. */
    public static final int SPINS = 30;
    static final SpiritArt ART = new Sakanade();
    static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    private static final float SCENT_COST = 0.08F, CUT_COST = 0.07F;
    /** How far the scent goes, in how many ticks, and how many there are from one look at who smells it to the next. */
    private static final double SMELT = 8.0;
    private static final int GOES = 15, EACH = 5;
    /** How far off he cuts whoever is in the inverted world. */
    private static final double FAR = 16.0;
    static final DustParticleOptions SCENT = new DustParticleOptions(Vec3.fromRGB24(COLOUR).toVector3f(), 1.7F);

    private Sakanade() {
    }

    private static float cost(Player wielder) {
        return wielder.isShiftKeyDown() ? CUT_COST : SCENT_COST;
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - cost(wielder) * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public long readyAt(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() ? data.sneakArtReadyAt : data.artReadyAt;
    }

    /** He can cut while it spins, but not with nobody to cut. */
    @Override
    @Nullable
    public ShikaiEvents.GatherResult waits(Player wielder, SoulData data, long now) {
        if (!wielder.isShiftKeyDown()) {
            return SpiritArt.super.waits(wielder, data, now);
        }
        return now < data.sneakArtReadyAt ? ShikaiEvents.GatherResult.COOLDOWN
                : wielder.level() instanceof ServerLevel level && turned(level, wielder).isEmpty()
                ? ShikaiEvents.GatherResult.UNTURNED : null;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(wielder) * data.maxReiryoku()));
        data.gatherStartedAt = SoulData.NEVER; // It is said once, not held.
        if (!(wielder.level() instanceof ServerLevel level)) {
            return;
        }
        if (wielder.isShiftKeyDown()) {
            data.sneakArtReadyAt = now + BleachConfig.get(BleachConfig.SAKANADE_CUT_WAIT_TICKS);
            wielder.swing(InteractionHand.MAIN_HAND, true);
            cuts(level, wielder, data);
        } else if (BankaiForms.flowered(wielder, data)) {
            Fusagari.press(level, wielder, data, now);
        } else {
            data.artReadyAt = now + 20L * BleachConfig.get(BleachConfig.SAKANADE_WAIT_SECONDS);
            data.cast = new Scent(SpunBlade.by(level, wielder), now);
            ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.sakanade.world"));
        }
    }

    // ---- The scent ----

    /** Whether this is the blade that spins in his hand now: any other is gone. */
    public static boolean spins(@Nullable Player wielder, SpunBlade blade) {
        return wielder != null && SoulLogic.get(wielder).cast instanceof Scent scent && scent.blade == blade;
    }

    /** It spins, since this game time, and the scent goes out with him, further and further. */
    private record Scent(SpunBlade blade, long from) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long since = now - from;
            if (blade.isRemoved() || blade.level() != level || since > SPINS) {
                Cloud.end(data, now, 0);
                return;
            }
            double gone = SMELT * Math.min(1.0, (double) since / GOES);
            Vec3 middle = wielder.getBoundingBox().getCenter();
            SpiritSenses.particles(level, SCENT, middle.x, middle.y, middle.z, 12, gone * 0.4, 0.5, gone * 0.4, 0.0);
            if (since % EACH == 0L) {
                BankaiArts.within(level, wielder, middle, gone).stream()
                        .filter(each -> Sakasama.turn(wielder, each, BleachConfig.get(BleachConfig.SAKANADE_INVERTED_SECONDS), now))
                        .forEach(each -> SpiritSenses.play(each, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.6F, false));
                SpiritSenses.play(wielder, SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 0.7F, 1.6F, false);
            }
        }

        /** Its wait ran from the call. */
        @Override
        public boolean rests() {
            return false;
        }
    }

    // ---- The cut ----

    /** Those in the inverted world, or in his Bankai's mist, whom he can cut from here. */
    private static List<LivingEntity> turned(ServerLevel level, Player wielder) {
        return BankaiArts.within(level, wielder, wielder.getEyePosition(), FAR).stream()
                .filter(each -> Sakasama.inverted(each) || Fusagari.misted(each)).toList();
    }

    /** One cut for each of them, which comes from before them: that is where, in there, no shield is. */
    private static void cuts(ServerLevel level, Player wielder, SoulData data) {
        float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.SAKANADE_CUT_SHARE),
                BankaiForms.inBankai(wielder, data));
        for (LivingEntity each : turned(level, wielder)) {
            Vec3 at = each.getBoundingBox().getCenter(), before = Vec3.directionFromRotation(0.0F, each.getYHeadRot());
            BankaiArts.strikeBeside(level, wielder, each, KIND, at.add(before), harm);
            SpiritSenses.particles(level, ParticleTypes.SWEEP_ATTACK, at.x - before.x * 0.6, at.y, at.z - before.z * 0.6,
                    1, 0.0, 0.0, 0.0, 0.0);
            SpiritSenses.play(each, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F,
                    Mth.nextFloat(level.getRandom(), 0.7F, 0.9F), false);
        }
    }
}
