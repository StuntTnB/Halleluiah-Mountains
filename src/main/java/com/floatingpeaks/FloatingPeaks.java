package com.floatingpeaks;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public class FloatingPeaks implements ModInitializer {
	public static final String MOD_ID = "floating_peaks";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModBlocks.initialize();
		ModFeatures.initialize();

		// How rare the mountains are is set in
		// data/floating_peaks/worldgen/placed_feature/floating_peak.json ("chance" in rarity_filter).
		// Higher number = rarer. They generate in jungle-type biomes (jungle, sparse jungle, bamboo jungle).
		ResourceKey<PlacedFeature> placed = ResourceKey.create(Registries.PLACED_FEATURE, id("floating_peak"));
		BiomeModifications.addFeature(
				BiomeSelectors.tag(BiomeTags.IS_JUNGLE),
				GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
				placed
		);

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(tab -> {
			tab.accept(ModBlocks.PEAK_STONE.asItem());
			tab.accept(ModBlocks.MOSSY_PEAK_STONE.asItem());
			tab.accept(ModBlocks.POLISHED_PEAK_STONE.asItem());
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(tab -> {
			tab.accept(ModBlocks.PEAK_STONE.asItem());
			tab.accept(ModBlocks.MOSSY_PEAK_STONE.asItem());
			tab.accept(ModBlocks.LUSH_TURF.asItem());
			tab.accept(ModBlocks.LUMINOUS_MOSS.asItem());
		});
	}
}
