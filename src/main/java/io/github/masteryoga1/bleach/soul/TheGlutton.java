package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Maw;
import io.github.masteryoga1.bleach.quincy.Schrift;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * "G", The Glutton: its bearer's mouth stretches out of his face as a great {@link Maw} and bites whoever it meets. What it
 * bites off feeds and mends him; whoever it eats whole gives him strength for a while, and the letter rests only half as
 * long. In Vollständig the maw is larger, runs further, and bites all in its way.
 */
public final class TheGlutton implements SchriftArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_glutton"));
    static final SchriftArt ART = new TheGlutton();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    private static final double REACH = 11.0, FULL_REACH = 17.0;
    private static final float SIZE = 1.1F, FULL_SIZE = 2.0F;
    /** What a bite fills his stomach by, and a whole creature. */
    private static final int BITE = 3, MEAL = 8;

    private TheGlutton() {
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        Maw.open(level, bearer, full ? FULL_REACH : REACH, full ? FULL_SIZE : SIZE, full, (in, bitten) -> bite(in, bearer, bitten));
        SpiritSenses.play(bearer, SoundEvents.HOGLIN_ANGRY, SoundSource.PLAYERS, 1.0F, 0.6F, false);
        return null;
    }

    /** It closes on this one. */
    private static void bite(ServerLevel level, Player bearer, LivingEntity bitten) {
        SoulData data = SoulLogic.get(bearer);
        float had = bitten.getHealth();
        boolean hurt = BankaiArts.strikeBeside(level, bearer, bitten, KIND, bearer.getEyePosition(),
                SchriftLogic.harm(data, BleachConfig.get(BleachConfig.GLUTTON_SHARE)));
        Vec3 at = bitten.getBoundingBox().getCenter();
        SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 1.2F, 0.6F, false);
        if (!hurt) {
            return;
        }
        SpiritSenses.particles(level, ParticleTypes.DAMAGE_INDICATOR, at.x, at.y, at.z, 8, 0.3, 0.3, 0.3, 0.1);
        float off = Math.max(0.0F, had - Math.max(0.0F, bitten.getHealth()));
        bearer.heal((float) (off * BleachConfig.get(BleachConfig.GLUTTON_MENDS)));
        boolean eaten = bitten.isDeadOrDying();
        bearer.getFoodData().eat(eaten ? MEAL : BITE, 0.6F);
        if (eaten) {
            int ticks = (int) (BleachConfig.get(BleachConfig.GLUTTON_POWER_SECONDS) * 20.0);
            if (ticks > 0) {
                bearer.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, 1, false, true, true));
                bearer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 0, false, true, true));
                bearer.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ticks, 1, false, true, true));
            }
            SpiritSenses.play(bearer, SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 1.0F, 0.7F, false);
            hastens(bearer, data, level.getGameTime());
        }
    }

    /** One eaten whole: what is left of the letter's rest is halved, once a call. */
    private static void hastens(Player bearer, SoulData data, long now) {
        SchriftRecord record = SchriftLogic.record(data);
        long half = now + SchriftLogic.rest(data, Schrift.GLUTTON) / 2;
        if (SchriftLogic.bears(data, Schrift.GLUTTON) && record.readyAt() > half) {
            SchriftLogic.set(data, record.withReadyAt(half));
            SchriftEvents.sync(bearer, data);
        }
    }
}
