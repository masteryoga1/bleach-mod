package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.snow.SnowBattle;
import io.github.masteryoga1.bleach.snow.SnowPitch;
import io.github.masteryoga1.bleach.snow.SnowSide;
import io.github.masteryoga1.bleach.snow.SnowSides;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The two forts of snow and the walls between them on the pitch by the river of Karakura Town, while it snows there ({@link SnowPitch}). Whoever clicks one joins its side in a snowball fight. */
public final class SnowFort extends SnowBuild {
    private static final UUID ID = UUID.nameUUIDFromBytes("bleach:snow_fort".getBytes(StandardCharsets.UTF_8));

    public SnowFort(EntityType<? extends SnowFort> type, Level level) {
        super(type, level, SnowPitch.WALLS, SnowPitch.ALL);
    }

    /** One look at whether they are to stand. Public for tests. */
    public static void look(ServerLevel overworld, BlockPos corner, int age) {
        look(overworld, corner, age, ID, new Vec3(SnowPitch.X, SnowPitch.GRASS, SnowPitch.Z), SnowPitch.WALLS, SnowPitch.ALL, "message.bleach.snow_battle.no_forts", () -> new SnowFort(ModEntities.SNOW_FORT.get(), overworld));
    }

    @Override
    protected double high(double x, double z) {
        return SnowPitch.WALLS.stream().anyMatch(wall -> x >= wall.minX && x <= wall.maxX && z >= wall.minZ && z <= wall.maxZ) ? SnowPitch.HIGH : 0.0;
    }

    @Override
    protected InteractionResult touched(Player player, InteractionHand hand, int part) {
        boolean plays = level().isClientSide ? SnowSides.begun() && SnowSides.of(player) != null : SnowBattle.begun() && SnowBattle.side(player) != null;
        if (hand != InteractionHand.MAIN_HAND || plays) {
            return super.touched(player, hand, part);
        }
        if (player instanceof ServerPlayer one) {
            Component not = SnowBattle.join(one, SnowPitch.WALLS.get(part).getCenter().z < SnowPitch.Z ? SnowSide.BLUE : SnowSide.RED);
            if (not != null) {
                one.displayClientMessage(not.copy().withStyle(ChatFormatting.AQUA), true);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(getX() - 7.0, getY() - 1.0, getZ() - 12.0, getX() + 7.0, getY() + 5.0, getZ() + 12.0);
    }
}
