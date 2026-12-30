package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.UtsusemiImage;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;

/**
 * Utsusemi, the cicada's shell: a flash step so quick that it leaves the soul's image standing where it was. It is asked
 * for by sneaking as the flash step key goes down, costs more than a plain step, and has a wait of its own, during which
 * the key is a plain step again. Whatever was after the soul loses it and goes for the image instead, until that is struck
 * or its time is up ({@link UtsusemiImage}). One whose reiatsu is far stronger than the soul's is not taken in.
 */
public final class Utsusemi {
    /** How far off a creature after the soul is still taken in, in blocks. */
    private static final double SEEN_FROM = 32.0;

    private Utsusemi() {
    }

    /** Whether a flash step begun now would leave an image: sneaking, the art known, its wait over, and enough to pay. */
    static boolean answers(ServerPlayer player, SoulData data, float plainCost, long now) {
        return player.isShiftKeyDown() && AdvancedArt.UTSUSEMI.knownTo(data) && now >= data.utsusemiReadyAt
                && data.reiryoku() - cost(plainCost) >= 0.5F;
    }

    /** What the step costs with an image left, from what it costs without. */
    static float cost(float plainCost) {
        return (float) (plainCost * BleachConfig.get(BleachConfig.UTSUSEMI_COST_MULTIPLIER));
    }

    /** Leaves the soul's image where it stands, just before the step takes it away, and sets those after it on the image. */
    static void shed(ServerPlayer player, SoulData data, long now) {
        data.utsusemiReadyAt = now + BleachConfig.get(BleachConfig.UTSUSEMI_COOLDOWN_SECONDS) * 20L;
        leave(player, BleachConfig.get(BleachConfig.UTSUSEMI_IMAGE_SECONDS) * 20, now);
        Milestones.grant(player, Milestones.UTSUSEMI);
    }

    /** Its image stands there for so many ticks, and those after it go for that; a lizard's skin is left so too ({@link HollowGiftArts}). */
    static void leave(ServerPlayer player, int ticks, long now) {
        UtsusemiImage image = UtsusemiImage.leave(player, ticks);
        List<Mob> fooled = new ArrayList<>();
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(SEEN_FROM))) {
            if (isAfter(mob, player)
                    && Pesquisa.strength(player, SoulLogic.reiatsu(mob)) != Pesquisa.Strength.FAR_STRONGER
                    && KidoSmoke.loseSight(mob, player, now + ticks)) {
                fooled.add(mob);
                if (mob.canAttack(image)) {
                    aimAt(mob, image);
                }
            }
        }
        image.fool(fooled, now + ticks);
    }

    private static boolean isAfter(Mob mob, ServerPlayer player) {
        return mob.getTarget() == player || mob.getBrain().isMemoryValue(MemoryModuleType.ATTACK_TARGET, player);
    }

    /** A creature moved by a brain keeps its target there; the others where every mob does. */
    private static void aimAt(Mob mob, UtsusemiImage image) {
        if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, image);
        } else {
            mob.setTarget(image);
        }
    }
}
