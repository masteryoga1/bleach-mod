package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.AaronieroArts;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Wabisuke's blade. Whatever it touches grows heavier ({@link WeightEffect}), through a raised shield too; and the Technique
 * key puts its square hook under a head that such weight has bowed, for as much harm as there is weight.
 */
public final class Weights implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("wabisuke"));
    static final SpiritArt ART = new Weights();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    /** How many weights bring a shield down, for how many ticks; and those the hook is raised before it lands. */
    private static final int TOO_HEAVY = 2, SHIELD_DOWN = 60, RAISED = 10;
    /** The hook's reach from his eyes, in blocks, and arc about his look, in degrees; and its cost, of maximum reiryoku. */
    private static final float REACH = 3.0F, ARC = 120.0F, COST = 0.08F;

    private Weights() {
    }

    /** A blow of his that a raised shield took weighs on who holds it, and from the second weight the shield comes down. */
    static void blocked(Player wielder, LivingEntity on, float wear) {
        if (!CeroBeam.mayStrike(wielder, on) || !SpiritArts.touches(wielder, on)
                || WeightEffect.lay(on, wielder) < TOO_HEAVY) {
            return;
        }
        if (on instanceof Player bearer) { // As disableShield does it, whose time is always an axe's five seconds.
            bearer.getCooldowns().addCooldown(bearer.getUseItem().getItem(), SHIELD_DOWN);
            if (wear >= 3.0F) { // As it would be next, were it still in use then.
                bearer.getUseItem().hurtAndBreak(1 + (int) wear, on, LivingEntity.getSlotForHand(on.getUsedItemHand()));
            }
        }
        on.stopUsingItem();
        on.level().broadcastEntityEvent(on, (byte) 30);
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - COST * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    /** With nobody weighed before him there is no head to lift, and nothing is paid. */
    @Override
    public ShikaiEvents.GatherResult waits(Player wielder, SoulData data, long now) {
        ShikaiEvents.GatherResult wait = SpiritArt.super.waits(wielder, data, now);
        return wait == null && bowed(wielder).isEmpty() ? ShikaiEvents.GatherResult.UNWEIGHED : wait;
    }

    /**
     * Pays, and raises the blade: he gathers nothing, and may move meanwhile. As it lands it hooks whom it finds before him
     * then, if anybody. No blast undoes it, but what takes the blade or its hand from him does, paid for.
     */
    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - COST * data.maxReiryoku()));
        data.gatherStartedAt = SoulData.NEVER;
        data.cast = (level, his, soul, then) -> {
            if (then >= now + RAISED) {
                Cloud.end(soul, then, BleachConfig.get(BleachConfig.WABISUKE_WAIT_TICKS));
                his.swing(InteractionHand.MAIN_HAND, true);
                SpiritSenses.play(his, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.6F, false);
                bowed(his).ifPresent(on -> lift(level, his, soul, on));
            }
        };
        SpiritSenses.play(wielder, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.2F, 0.5F, false);
    }

    /** The nearest before him, in reach of the hook and in the open, that bears any weight, whoever laid it. */
    private static Optional<LivingEntity> bowed(Player wielder) {
        return CeroBeam.inCone((ServerLevel) wielder.level(), wielder, wielder.getEyePosition(), wielder.getLookAngle(),
                REACH, ARC).stream().filter(each -> WeightEffect.of(each) > 0).findFirst();
    }

    /** From under the chin, past any shield. If it does harm, the weight comes off with it. */
    private static void lift(ServerLevel level, Player wielder, SoulData data, LivingEntity on) {
        float harm = ZanpakutoLogic.artDamage(data, WeightEffect.of(on) * BleachConfig.get(BleachConfig.WABISUKE_HOOK_SHARE),
                BankaiForms.inBankai(wielder, data));
        on.invulnerableTime = 0; // The blow that weighed it last must not shield it.
        if (on.hurt(CeroBeam.sourceOf(level, wielder, AaronieroArts.standIn(level, on.position()), KIND), harm)) {
            on.removeEffect(ModEffects.WEIGHT);
        }
    }
}
