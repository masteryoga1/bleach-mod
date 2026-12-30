package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Boulder;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.quincy.Schrift;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * "P", The Power: strength past any body's. Its bearer's own blows land harder at all times, and as he calls on it he tears
 * a {@link Boulder} out of the ground and throws it where he looks, which harms all about the place where it lands. In
 * Vollständig he tears out three, each larger. The ground itself is left whole.
 */
public final class ThePower implements SchriftArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_power"));
    static final SchriftArt ART = new ThePower();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    /** How wide a boulder is, and how far about its landing it harms, plain and in full. */
    private static final float SIZE = 1.5F, FULL_SIZE = 2.1F;
    private static final double REACH = 3.0, FULL_REACH = 4.0, THROWS = 0.9;
    /** How far apart in degrees the full form's three fly, and how far down the ground is looked for. */
    private static final float FAN = 11.0F;
    private static final int DEEP = 24;

    private ThePower() {
    }

    /** The bearer's own blow lands so much harder. */
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (BakudoEffect.ownBlow(event.getSource()) && event.getSource().getEntity() instanceof Player bearer
                && !bearer.level().isClientSide() && SoulLogic.hasSoul(bearer)) {
            SoulData data = SoulLogic.get(bearer);
            if (SchriftLogic.bears(data, Schrift.POWER) && QuincyLogic.canUsePowers(data)) {
                event.setAmount(event.getAmount() * (1.0F + (float) BleachConfig.get(BleachConfig.POWER_BLOWS) * SchriftLogic.strength(data)));
            }
        }
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        BlockPos under = under(level, bearer);
        BlockState ground = level.getBlockState(under);
        // Whatever is no plain block, or no ground at all, gives plain stone.
        if (ground.getRenderShape() != RenderShape.MODEL || !ground.isCollisionShapeFullBlock(level, under)) {
            ground = Blocks.STONE.defaultBlockState();
        }
        Vec3 before = Vec3.directionFromRotation(0.0F, bearer.getYRot()).scale(1.6);
        Vec3 torn = new Vec3(bearer.getX() + before.x, under.getY() + 0.6, bearer.getZ() + before.z);
        float size = full ? FULL_SIZE : SIZE, harm = SchriftLogic.harm(data, BleachConfig.get(BleachConfig.POWER_SHARE));
        double reach = full ? FULL_REACH : REACH;
        for (int i = full ? -1 : 0; i <= (full ? 1 : 0); i++) {
            Vec3 beside = Vec3.directionFromRotation(0.0F, bearer.getYRot() + 90.0F).scale(i * 2.0);
            Boulder.tear(level, bearer, torn.add(beside), ground, size, i * FAN, (in, where, met) -> lands(in, bearer, where, met, reach, harm));
        }
        SpiritSenses.play(bearer, ground.getSoundType(level, under, bearer).getBreakSound(), SoundSource.PLAYERS, 1.5F, 0.5F, false);
        SpiritSenses.play(bearer, SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.PLAYERS, 1.0F, 0.6F, false);
        return null;
    }

    /** The ground beneath him, or, high over it, his own feet's place. */
    private static BlockPos under(ServerLevel level, Player bearer) {
        BlockPos feet = bearer.blockPosition();
        for (int down = 0; down <= DEEP; down++) {
            BlockPos at = feet.below(down);
            if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                return at;
            }
        }
        return feet;
    }

    /** One lands: all about it are harmed, less towards the edge, and thrown away from it. So is a giant met by a part far from its body. */
    private static void lands(ServerLevel level, Player bearer, Vec3 at, @Nullable LivingEntity met, double reach, float harm) {
        List<LivingEntity> all = new ArrayList<>(BankaiArts.within(level, bearer, at, reach));
        if (met != null && !all.contains(met)) {
            all.add(met);
        }
        for (LivingEntity each : all) {
            Vec3 away = each.getBoundingBox().getCenter().subtract(at);
            double near = 1.0 - 0.5 * Math.min(1.0, Math.sqrt(each.getBoundingBox().distanceToSqr(at)) / reach);
            if (BankaiArts.strikeBeside(level, bearer, each, KIND, at, (float) (harm * near))) {
                each.knockback(THROWS, -away.x, -away.z);
                each.hurtMarked = true;
            }
        }
        SpiritSenses.particles(level, ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, reach * 0.3, 0.3, reach * 0.3, 0.0);
        SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.6F, 0.7F, false);
    }
}
