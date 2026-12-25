package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * Coats of rime on a creature, one a level: each takes 12% of its pace, on foot and in water. They fall off one by one, kept
 * under each other as {@link YearsEffect}'s years are, and are one count, whoever laid them. The third a soul lays closes on
 * the body and holds it. Vanilla's own freezing is left alone, as it slows by itself and harms in nobody's name: snow drifts
 * from the body instead, more with each coat.
 */
public final class RimeEffect extends MobEffect {
    public static final int MOST = 3;
    /** The key a body is wary of the hold by, whosever ice it was. */
    public static final String HOLD = "rime";
    private static final int MOTES_EVERY_TICKS = 5, HELD_COLOUR = 0xDDF1FA;

    public RimeEffect() {
        super(MobEffectCategory.HARMFUL, 0xA9D8EE);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, BleachMod.id("rime_speed"), -0.12,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(NeoForgeMod.SWIM_SPEED, BleachMod.id("rime_swim_speed"), -0.12,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /** No sickness: neither milk nor a totem lifts it. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % MOTES_EVERY_TICKS == 0;
    }

    /** The snow, for who can see spirits. The icon tells its bearer. */
    @Override
    public boolean applyEffectTick(LivingEntity creature, int amplifier) {
        if (creature.level() instanceof ServerLevel level) {
            double aside = creature.getBbWidth() * 0.4, high = creature.getBbHeight();
            SpiritSenses.particles(level, ParticleTypes.SNOWFLAKE, creature.getX(), creature.getY() + high * 0.5,
                    creature.getZ(), 2 * (amplifier + 1), aside, high * 0.25, aside, 0.01);
        }
        return true;
    }

    /** How many coats it wears. On a client, the ones the server last told it of. */
    public static int of(LivingEntity creature) {
        MobEffectInstance on = creature.getEffect(ModEffects.RIME);
        return on == null ? 0 : Math.min(on.getAmplifier() + 1, MOST);
    }

    /** Whether it stands in the Nether, by its biome: Hueco Mundo's sands are as hot and as dry, and rime holds there. */
    static boolean inTheHeat(LivingEntity body) {
        return body.level().getBiome(body.blockPosition()).is(BiomeTags.IS_NETHER);
    }

    /**
     * Lays so many coats more on a body, two at least if it is wet or on snow, each to last its time from now. No more than
     * it bears from this wielder ({@link SpiritArts#grip}), who takes none away that a stronger one laid. None in the Nether.
     * One that then wears three is held by this wielder, if he can ({@link SpiritArts#hold}), and they come off it; if he
     * cannot, they stay on, and the next touch tries again. So no one touch, of two at most, holds a body that wore none.
     *
     * @return how many it wears then
     */
    public static int lay(LivingEntity creature, int more, LivingEntity from) {
        if (inTheHeat(creature)) {
            return of(creature);
        }
        if (creature.isInWaterOrRain() || creature.getInBlockState().is(BlockTags.SNOW)
                || creature.getBlockStateOn().is(BlockTags.SNOW)) {
            more = Math.max(more, 2);
        }
        int worn = of(creature), ticks = BleachConfig.get(BleachConfig.HYORINMARU_COAT_SECONDS) * 20;
        int coats = Math.max(worn, Math.min(worn + more, SpiritArts.grip(from, creature, MOST)));
        MobEffectInstance on = null;
        for (int coat = 1; coat <= coats; coat++) {
            on = new MobEffectInstance(ModEffects.RIME, (coats - coat + 1) * ticks, coat - 1, false, false, true, on);
        }
        creature.forceAddEffect(on, from); // Whole, in the old one's place, as the years are.
        if (coats == MOST && from instanceof Player wielder && SpiritArts.hold(wielder, creature, HOLD,
                BleachConfig.get(BleachConfig.HYORINMARU_HOLD_SECONDS), HELD_COLOUR)) {
            creature.removeEffect(ModEffects.RIME);
            SpiritSenses.play(creature, SoundEvents.PLAYER_HURT_FREEZE, creature.getSoundSource(), 1.0F, 0.6F, false);
            if (creature instanceof Player held) {
                held.displayClientMessage(Component.translatable("message.bleach.rime.held")
                        .withStyle(ChatFormatting.GRAY), true);
            }
        }
        return of(creature);
    }
}
