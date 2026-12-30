package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.world.GameStage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Jackie Tristan's Dirty Boots: the dirtier they are, the harder she strikes. Every art of hers dirties them, and water
 * washes them clean, which leaves her weak for a while, so a soul does well to stand in the pool as she leaps at it. What
 * she leaves there clouds the pool: it is mud until it has settled.
 */
public final class DirtyBoots extends XcutionStyle {
    private static final ResourceLocation BLOW = BleachMod.id("dirty_boots");
    public static final int DIRTIEST = 5;
    /** Her blow with clean boots, against her own, and what each coat of mud adds. */
    private static final double CLEAN = -0.3, COAT = 0.15;
    /** How long she is weak once they are washed, and what a blow does to her then. */
    private static final int WEAK_TICKS = 120;
    private static final float WEAK = 1.5F;
    /** How long the pool stays mud. */
    private static final int CLOUDED_TICKS = 300;

    private int dirt = 1;
    private long weakUntil, clearAt;

    DirtyBoots(XcutionMember jackie) {
        super(jackie);
        dirty(1);
    }

    /** How many coats of mud are on them, up to five. */
    public int dirt() {
        return dirt;
    }

    public boolean weak() {
        return now() < weakUntil;
    }

    private void dirty(int coats) {
        dirt = Math.min(DIRTIEST, coats);
        member.getAttribute(Attributes.ATTACK_DAMAGE).addOrUpdateTransientModifier(
                new AttributeModifier(BLOW, CLEAN + COAT * dirt, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    @Override
    void landed() {
        if (!member.isInWater()) {
            dirty(dirt + 1);
        }
    }

    @Override
    void tick(ServerLevel level, Player foe) {
        if (member.isInWater() && dirt > 0) {
            dirty(0);
            weakUntil = now() + WEAK_TICKS;
            level.playSound(null, member.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1.0F, 0.8F);
            level.sendParticles(ParticleTypes.SPLASH, member.getX(), member.getY() + 0.5, member.getZ(), 60, 0.6, 0.4, 0.6, 0.2);
            say("washed");
            pool(level, Blocks.MUD.defaultBlockState());
            clearAt = now() + CLOUDED_TICKS;
        } else if (clearAt != 0L && now() >= clearAt) {
            clearAt = 0L;
            pool(level, Blocks.WATER.defaultBlockState());
        }
        if (dirt > 0 && member.tickCount % Math.max(2, 12 - 2 * dirt) == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()), member.getX(), member.getY() + 0.2,
                    member.getZ(), dirt, 0.2, 0.1, 0.2, 0.0);
        }
    }

    /** Fills the pool of her stage with this. Whoever stands in it is lifted out as it turns to mud. */
    private void pool(ServerLevel level, BlockState with) {
        GameStage stage = member.stage();
        if (stage == null) {
            return;
        }
        BlockPos middle = stage.middle();
        AABB in = new AABB(middle).inflate(GameStage.POOL, 0.0, GameStage.POOL);
        BlockPos.betweenClosed(middle.offset(-GameStage.POOL, 0, -GameStage.POOL), middle.offset(GameStage.POOL, 0, GameStage.POOL))
                .forEach(at -> level.setBlock(at, with, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        if (with.is(Blocks.MUD)) {
            level.getEntities(null, in).forEach(entity -> entity.teleportTo(entity.getX(), middle.getY() + 1.0, entity.getZ()));
        }
    }

    @Override
    float taken(float harm) {
        return weak() ? harm * WEAK : harm;
    }

    @Override
    MutableComponent named(Component name) {
        return Component.translatable("bossbar.bleach.xcution.jackie", name, marks(dirt));
    }
}
