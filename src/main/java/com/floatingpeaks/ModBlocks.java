package com.floatingpeaks;

import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {
	private ModBlocks() {}

	/** Tall grey striated rock. Placeable like a log (vertical columns). */
	public static final Block PEAK_STONE = register("peak_stone", RotatedPillarBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.STONE)
					.strength(2.0f, 6.0f)
					.sound(SoundType.STONE)
					.requiresCorrectToolForDrops());

	/** Peak stone draped in bright moss. */
	public static final Block MOSSY_PEAK_STONE = register("mossy_peak_stone", RotatedPillarBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_LIGHT_GREEN)
					.strength(2.0f, 6.0f)
					.sound(SoundType.STONE)
					.requiresCorrectToolForDrops());

	/** Smooth building variant. */
	public static final Block POLISHED_PEAK_STONE = register("polished_peak_stone", Block::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.STONE)
					.strength(2.0f, 6.0f)
					.sound(SoundType.STONE)
					.requiresCorrectToolForDrops());

	/** Vivid meadow turf for the mountain tops. Animals spawn on it and trees/plants grow on it. */
	public static final Block LUSH_TURF = register("lush_turf", Block::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.GRASS)
					.strength(0.6f)
					.sound(SoundType.GRASS));

	/** Glowing bioluminescent moss that clings to the cliffs. */
	public static final Block LUMINOUS_MOSS = register("luminous_moss", Block::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_LIGHT_BLUE)
					.strength(0.8f)
					.sound(SoundType.MOSS)
					.lightLevel(state -> 9));

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties) {
		Identifier id = FloatingPeaks.id(name);
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);

		Block block = factory.apply(properties.setId(blockKey));
		Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey));
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return block;
	}

	/** Forces this class (and so the static fields above) to load. */
	public static void initialize() {}
}
