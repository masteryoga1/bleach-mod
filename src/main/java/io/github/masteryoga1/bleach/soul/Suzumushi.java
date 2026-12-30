package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Benihiko;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * Suzumushi, Kaname Tōsen's, the cricket. The Technique key has it sing: whoever is near enough to hear it drops where he
 * stands, and for a moment can do nothing. Sneaking, its wielder draws an arc in the air, and out of that blades come down
 * like rain where he looks, five times over, on whoever stays under them: Benihikō. In Bankai nobody would hear it sing: there
 * the key raises the dome instead ({@link Enma}).
 */
public final class Suzumushi implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("suzumushi"));
    static final SpiritArt ART = new Suzumushi();
    static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    /** The colour of its song, and of whom that has felled. */
    static final int COLOUR = 0x8C92E0;
    private static final float SONG_COST = 0.08F, RAIN_COST = 0.12F;
    /** How far it is heard. */
    private static final double HEARD = 10.0;
    /** How far off the rain can fall, how far to every side of there, and how far down it looks for the ground. */
    private static final double FAR = 20.0, WIDE = 3.5, DOWN = 16.0;
    private static final DustParticleOptions SONG = new DustParticleOptions(Vec3.fromRGB24(COLOUR).toVector3f(), 1.2F);

    private Suzumushi() {
    }

    private static float cost(Player wielder) {
        return wielder.isShiftKeyDown() ? RAIN_COST : SONG_COST;
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - cost(wielder) * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public long readyAt(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() ? data.sneakArtReadyAt : data.artReadyAt;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(wielder) * data.maxReiryoku()));
        data.gatherStartedAt = SoulData.NEVER; // It is said once, not held.
        wielder.swing(InteractionHand.MAIN_HAND, true);
        if (!(wielder.level() instanceof ServerLevel level)) {
            return;
        }
        if (wielder.isShiftKeyDown()) {
            data.sneakArtReadyAt = now + 20L * BleachConfig.get(BleachConfig.SUZUMUSHI_RAIN_WAIT_SECONDS);
            Vec3 at = under(level, wielder);
            data.cast = new Rain(Benihiko.over(level, wielder, at), at, now);
            ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.suzumushi.rain"));
        } else if (BankaiForms.domed(wielder, data)) {
            Enma.press(level, wielder, data, now);
        } else {
            data.artReadyAt = now + 20L * BleachConfig.get(BleachConfig.SUZUMUSHI_SONG_WAIT_SECONDS);
            sings(level, wielder);
        }
    }

    // ---- The song ----

    /** It sings, and whoever hears it faints. */
    private static void sings(ServerLevel level, Player wielder) {
        Vec3 from = wielder.getEyePosition();
        double seconds = BleachConfig.get(BleachConfig.SUZUMUSHI_FAINT_SECONDS);
        BankaiArts.within(level, wielder, from, HEARD).forEach(each -> faints(wielder, each, seconds));
        for (int ring = 2; ring <= HEARD; ring += 2) {
            for (int i = 0; i < 6 * ring; i++) {
                float turn = Mth.TWO_PI * i / (6 * ring);
                SpiritSenses.particles(level, SONG, from.x + ring * Mth.cos(turn), from.y - 0.5, from.z + ring * Mth.sin(turn),
                        1, 0.0, 0.0, 0.0, 0.0);
            }
        }
        SpiritSenses.play(wielder, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2.0F, 1.9F, false);
        SpiritSenses.play(wielder, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.0F, 1.8F, false);
    }

    /**
     * One body falls down senseless for these seconds, or the share of them that its reiatsu leaves: no step, no blow, no
     * art, and a player sees nothing either. It fails on whom {@link SpiritArts#hold} fails.
     */
    static boolean faints(Player wielder, LivingEntity each, double seconds) {
        MobEffectInstance held = SpiritArts.hold(wielder, each, "suzumushi", seconds, COLOUR)
                ? each.getEffect(ModEffects.BAKUDO_HELD) : null;
        if (held == null) {
            return false;
        }
        each.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, held.getDuration(), 0, false, false, false), wielder);
        BakudoEffect.markLook(each, false, new KidoSpell.Look(COLOUR, Optional.empty(), 1.0F, Optional.empty(),
                KidoSpell.BindStyle.GLOW));
        if (each instanceof Player) {
            each.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, held.getDuration(), 0, false, false, false), wielder);
        }
        return true;
    }

    // ---- The rain ----

    /** The ground under whom or what he looks at, or as far down as it is looked for. */
    private static Vec3 under(ServerLevel level, Player wielder) {
        Vec3 at = GintoSpells.look(wielder, FAR).getLocation().subtract(wielder.getLookAngle().scale(0.3));
        return SpiritClip.clip(level, new ClipContext(at, at.subtract(0.0, DOWN, 0.0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, wielder)).block().getLocation();
    }

    /** Whether these are the blades that come down for him now: any others are gone. */
    public static boolean rains(@Nullable Player wielder, Benihiko blades) {
        return wielder != null && SoulLogic.get(wielder).cast instanceof Rain rain && rain.blades == blades;
    }

    /** One rain, over this place since this game time. */
    private record Rain(Benihiko blades, Vec3 at, long from) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long since = now - from - Benihiko.FIRST;
            if (blades.isRemoved() || blades.level() != level) {
                Cloud.end(data, now, 0);
                return;
            }
            if (since < 0L || since % Benihiko.EACH != 0L) {
                return;
            }
            float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.SUZUMUSHI_RAIN_SHARE),
                    BankaiForms.inBankai(wielder, data));
            for (LivingEntity each : BankaiArts.within(level, wielder, at.add(0.0, 1.0, 0.0), WIDE)) {
                // From straight above, so that no shield is in the way.
                BankaiArts.strike(level, wielder, each, KIND, new Vec3(each.getX(), each.getEyeY() + 1.0, each.getZ()), harm);
            }
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 1.4F, 1.3F, false);
            if (since >= (long) Benihiko.EACH * (Benihiko.TIMES - 1)) {
                Cloud.end(data, now, 0);
            }
        }

        /** Its wait ran from the call. */
        @Override
        public boolean rests() {
            return false;
        }
    }
}
