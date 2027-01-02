package io.github.masteryoga1.bleach.registry;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.block.BambooFountainBlockEntity;
import io.github.masteryoga1.bleach.block.DisplayBlockEntity;
import io.github.masteryoga1.bleach.block.FridgeBlockEntity;
import io.github.masteryoga1.bleach.block.GoldfishBowlBlockEntity;
import io.github.masteryoga1.bleach.block.HotPotBlockEntity;
import io.github.masteryoga1.bleach.block.SquadFlagBlockEntity;
import io.github.masteryoga1.bleach.block.StoveBlockEntity;
import io.github.masteryoga1.bleach.block.TrophyBlock;
import io.github.masteryoga1.bleach.block.TrophyBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, BleachMod.MODID);

    /** Every trophy that stands somewhere. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrophyBlockEntity>> TROPHY = BLOCK_ENTITIES.register("trophy",
            () -> BlockEntityType.Builder.of(TrophyBlockEntity::new,
                    ModBlocks.TROPHIES.values().stream().map(DeferredBlock::get).toArray(TrophyBlock[]::new)).build(null));

    /** What stands on a sword rack, a trophy shelf, a low table or a counter. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DisplayBlockEntity>> DISPLAY = BLOCK_ENTITIES.register("display",
            () -> BlockEntityType.Builder.of(DisplayBlockEntity::new, ModBlocks.SWORD_RACK.get(), ModBlocks.TROPHY_SHELF.get(), ModBlocks.LOW_TABLE.get(), ModBlocks.COUNTER.get(), ModBlocks.FISH_TANK.get()).build(null));

    /** What cooks on a stove. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StoveBlockEntity>> STOVE = BLOCK_ENTITIES.register("stove",
            () -> BlockEntityType.Builder.of(StoveBlockEntity::new, ModBlocks.STOVE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FridgeBlockEntity>> FRIDGE = BLOCK_ENTITIES.register("fridge",
            () -> BlockEntityType.Builder.of(FridgeBlockEntity::new, ModBlocks.FRIDGE.get()).build(null));

    /** Who ate of a hot pot. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HotPotBlockEntity>> HOT_POT = BLOCK_ENTITIES.register("hot_pot",
            () -> BlockEntityType.Builder.of(HotPotBlockEntity::new, ModBlocks.HOT_POT.get()).build(null));

    /** The fish of a goldfish bowl. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GoldfishBowlBlockEntity>> GOLDFISH_BOWL = BLOCK_ENTITIES.register("goldfish_bowl",
            () -> BlockEntityType.Builder.of(GoldfishBowlBlockEntity::new, ModBlocks.GOLDFISH_BOWL.get()).build(null));

    /** The tube of a bamboo fountain. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BambooFountainBlockEntity>> BAMBOO_FOUNTAIN = BLOCK_ENTITIES.register("bamboo_fountain",
            () -> BlockEntityType.Builder.of(BambooFountainBlockEntity::new, ModBlocks.BAMBOO_FOUNTAIN.get()).build(null));

    /** Every squad's flag that was put up. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SquadFlagBlockEntity>> SQUAD_FLAG = BLOCK_ENTITIES.register("squad_flag",
            () -> BlockEntityType.Builder.of(SquadFlagBlockEntity::new, ModBlocks.SQUAD_FLAG.get(), ModBlocks.SQUAD_WALL_FLAG.get(), ModBlocks.GIANT_SQUAD_FLAG.get(), ModBlocks.GIANT_SQUAD_WALL_FLAG.get()).build(null));

    private ModBlockEntities() {
    }
}
