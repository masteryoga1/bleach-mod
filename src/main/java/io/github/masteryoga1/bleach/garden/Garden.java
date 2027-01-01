package io.github.masteryoga1.bleach.garden;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The garden: what a player has had of it, and what water out of a can does to it. */
public final class Garden {
    /** How likely a splash of the can has a plant do what it else does by itself about once a minute. */
    private static final float HELPS = 0.05F;

    private Garden() {
    }

    /** All there is to have in a garden, by name. */
    public static List<String> all() {
        return Stream.of(Arrays.stream(GardenPlant.values()).map(GardenPlant::getSerializedName), Arrays.stream(GardenTree.values()).map(GardenTree::getSerializedName), Arrays.stream(KoiColour.values()).map(KoiColour::noted)).flatMap(names -> names).toList();
    }

    public static int had(ServerPlayer player) {
        GardenRecord record = player.getData(SoulAttachments.GARDEN);
        return (int) all().stream().filter(record::has).count();
    }

    /** This player has had this of its garden. */
    public static void note(ServerPlayer player, String name) {
        GardenRecord record = player.getData(SoulAttachments.GARDEN);
        if (!record.has(name)) {
            player.setData(SoulAttachments.GARDEN, record.with(name));
        }
        if (had(player) == all().size()) {
            Milestones.grant(player, Milestones.GARDEN_ALL);
        }
    }

    /** A splash of water over the nine blocks about this one: a field is wet, a fire goes out, and now and then a plant grows. Who may not build changes nothing. */
    public static void water(ServerLevel level, ServerPlayer player, BlockPos middle) {
        if (!player.mayBuild()) {
            return;
        }
        for (BlockPos at : BlockPos.betweenClosed(middle.offset(-1, -1, -1), middle.offset(1, 1, 1))) {
            if (!level.isLoaded(at) || !level.mayInteract(player, at)) {
                continue;
            }
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof FarmBlock) {
                if (state.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
                    level.setBlock(at, state.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), 2);
                }
            } else if (state.getBlock() instanceof BaseFireBlock) {
                level.removeBlock(at, false);
                level.playSound(null, at, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.0F);
            } else if (state.is(BleachTags.WATERING_HELPS) && state.isRandomlyTicking() && level.random.nextFloat() < HELPS) {
                BlockPos plant = at.immutable();
                state.randomTick(level, plant, level.random);
                if (level.getBlockState(plant) != state) {
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, plant.getX() + 0.5, plant.getY() + 0.5, plant.getZ() + 0.5, 5, 0.3, 0.25, 0.3, 0.0);
                }
            }
        }
    }
}
