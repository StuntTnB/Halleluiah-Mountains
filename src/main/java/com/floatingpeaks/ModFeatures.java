package com.floatingpeaks;

import com.floatingpeaks.worldgen.FloatingPeakFeature;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class ModFeatures {
	private ModFeatures() {}

	public static final Feature<NoneFeatureConfiguration> FLOATING_PEAK = Registry.register(
			BuiltInRegistries.FEATURE,
			FloatingPeaks.id("floating_peak"),
			new FloatingPeakFeature());

	public static void initialize() {}
}
