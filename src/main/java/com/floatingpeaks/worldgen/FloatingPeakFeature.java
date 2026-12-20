package com.floatingpeaks.worldgen;

import com.floatingpeaks.ModBlocks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

/**
 * Generates one floating mountain cluster: a big central pillar plus a few smaller satellite spires.
 * Each pillar has near-vertical striated cliffs that taper to a point underneath, a flat meadow on top
 * with a pond, trees, flowers, hanging vines, glowing moss on the cliffs, and a stream that spills off the
 * rim as a waterfall falling into the clouds below.
 *
 * The feature origin is the top surface of the central pillar.
 */
public class FloatingPeakFeature extends Feature<NoneFeatureConfiguration> {
	/** Features may only safely write about this far (horizontally) from their origin. */
	private static final int REACH = 14;

	public FloatingPeakFeature() {
		super(NoneFeatureConfiguration.CODEC);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		return new Builder(context.level(), context.origin(), context.random()).build();
	}

	private record Pillar(int cx, int cz, int topY, int height, float radius, float phase, long seed) {}

	private record VineSeed(BlockPos cell, Direction toRock) {}

	private static final class Builder {
		private final WorldGenLevel level;
		private final BlockPos origin;
		private final RandomSource rnd;

		private final List<Pillar> pillars = new ArrayList<>();
		private final List<BlockPos> turfCells = new ArrayList<>();
		private final List<VineSeed> vineSeeds = new ArrayList<>();
		private final List<BlockPos> treeBases = new ArrayList<>();

		private Builder(WorldGenLevel level, BlockPos origin, RandomSource rnd) {
			this.level = level;
			this.origin = origin;
			this.rnd = rnd;
		}

		boolean build() {
			long seed = rnd.nextLong();

			// Satellite spires first, central pillar last so it always wins where they overlap.
			int satellites = 1 + rnd.nextInt(3);
			for (int i = 0; i < satellites; i++) {
				double angle = rnd.nextDouble() * Math.PI * 2.0;
				double dist = 5.0 + rnd.nextDouble() * 1.5;
				pillars.add(new Pillar(
						origin.getX() + (int) Math.round(Math.cos(angle) * dist),
						origin.getZ() + (int) Math.round(Math.sin(angle) * dist),
						origin.getY() + rnd.nextInt(19) - 14,
						20 + rnd.nextInt(26),
						3.0f + rnd.nextFloat() * 1.5f,
						rnd.nextFloat() * 6.28f,
						seed + 31L * (i + 1)));
			}
			Pillar main = new Pillar(
					origin.getX(), origin.getZ(), origin.getY(),
					32 + rnd.nextInt(22),
					7.0f + rnd.nextFloat() * 3.0f,
					rnd.nextFloat() * 6.28f,
					seed);
			pillars.add(main);

			for (Pillar p : pillars) {
				buildPillar(p);
			}

			makePondAndStreams(main);
			placeTrees();
			placeGroundCover();
			placeVines();
			return true;
		}

		// ---------------------------------------------------------------- shape

		/** Pure function: is this column cell (dy blocks below the pillar's top) part of the pillar? */
		private boolean inside(Pillar p, int x, int z, int dy) {
			if (dy < 0 || dy > p.height()) {
				return false;
			}
			float t = dy / (float) p.height();
			// Near-vertical cliffs for most of the height, then a steep taper to a point.
			float profile = (float) Math.pow(1.0 - Math.pow(t, 2.4), 0.55);
			float r = p.radius() * profile * (1.0f - 0.35f * t);
			float drift = 0.3f + t;
			float cx = p.cx() + (float) Math.sin(dy * 0.12 + p.phase()) * 1.5f * drift;
			float cz = p.cz() + (float) Math.cos(dy * 0.10 + p.phase() * 1.7) * 1.5f * drift;
			float dx = x - cx;
			float dz = z - cz;
			float d = (float) Math.sqrt(dx * dx + dz * dz);
			// "groove" is the same for every dy, which carves vertical striations like the real thing.
			float groove = (noise(p.seed(), x, 0, z) - 0.5f) * 1.8f;
			float rough = (noise(p.seed(), x, dy, z) - 0.5f) * 0.8f;
			return d <= r + groove * (0.4f + 0.6f * (1.0f - t)) + rough;
		}

		private static float noise(long seed, int x, int y, int z) {
			long h = seed ^ (x * 341873128712L) ^ (y * 132897987541L) ^ (z * 42317861L);
			h ^= (h >>> 29);
			h *= 0xBF58476D1CE4E5B9L;
			h ^= (h >>> 32);
			h *= 0x94D049BB133111EBL;
			h ^= (h >>> 29);
			return ((h >>> 40) & 0xFFFFFFL) / (float) 0x1000000;
		}

		private Direction exposedSide(Pillar p, int x, int z, int dy) {
			Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
			int start = rnd.nextInt(4);
			for (int i = 0; i < 4; i++) {
				Direction d = sides[(start + i) % 4];
				if (!inside(p, x + d.getStepX(), z + d.getStepZ(), dy)) {
					return d;
				}
			}
			return null;
		}

		private void buildPillar(Pillar p) {
			BlockState turf = ModBlocks.LUSH_TURF.defaultBlockState();
			BlockState dirt = Blocks.DIRT.defaultBlockState();
			BlockState peak = ModBlocks.PEAK_STONE.defaultBlockState();
			BlockState mossy = ModBlocks.MOSSY_PEAK_STONE.defaultBlockState();
			BlockState glow = ModBlocks.LUMINOUS_MOSS.defaultBlockState();

			int reach = (int) Math.ceil(p.radius()) + 4;
			for (int dy = 0; dy <= p.height(); dy++) {
				int y = p.topY() - dy;
				float t = dy / (float) p.height();
				for (int x = p.cx() - reach; x <= p.cx() + reach; x++) {
					for (int z = p.cz() - reach; z <= p.cz() + reach; z++) {
						if (!inside(p, x, z, dy)) {
							continue;
						}
						// How many solid cells are stacked directly above this one (max 4)?
						int up = 0;
						while (up < 4 && inside(p, x, z, dy - up - 1)) {
							up++;
						}
						Direction exposed = exposedSide(p, x, z, dy);
						BlockPos pos = new BlockPos(x, y, z);
						BlockState state;
						if (up == 0) {
							state = turf;
						} else if (up <= 3) {
							// Soil under the meadow; moss-covered stone where it shows on the cliff lip.
							state = exposed != null ? mossy : dirt;
						} else {
							float n = rnd.nextFloat();
							if (exposed != null && t > 0.3f && n < 0.06f) {
								state = glow;
							} else if (exposed != null && t < 0.5f && n < 0.45f) {
								state = mossy;
							} else if (t < 0.3f && n < 0.04f) {
								state = mossy;
							} else {
								state = peak;
							}
							if (exposed != null && dy >= 2 && t < 0.8f && rnd.nextFloat() < 0.012f) {
								vineSeeds.add(new VineSeed(pos.relative(exposed), exposed.getOpposite()));
							}
						}
						if (set(pos, state) && up == 0) {
							turfCells.add(pos);
						}
					}
				}
			}
		}

		// ---------------------------------------------------------------- water

		private void makePondAndStreams(Pillar m) {
			int pr = m.radius() >= 8.5f ? 3 : 2;
			int px = m.cx() + rnd.nextInt(3) - 1;
			int pz = m.cz() + rnd.nextInt(3) - 1;

			// The whole pond (plus a 1-block bank) must sit on solid ground at least 3 deep.
			for (int dx = -pr - 1; dx <= pr + 1; dx++) {
				for (int dz = -pr - 1; dz <= pr + 1; dz++) {
					if (Math.sqrt(dx * dx + dz * dz) <= pr + 1.0 && !inside(m, px + dx, pz + dz, 2)) {
						return;
					}
				}
			}

			BlockState water = Blocks.WATER.defaultBlockState();
			for (int dx = -pr; dx <= pr; dx++) {
				for (int dz = -pr; dz <= pr; dz++) {
					if (Math.sqrt(dx * dx + dz * dz) > pr + 0.3) {
						continue;
					}
					set(new BlockPos(px + dx, m.topY(), pz + dz), water);
					set(new BlockPos(px + dx, m.topY() - 1, pz + dz), water);
					if (rnd.nextFloat() < 0.18f) {
						BlockPos pad = new BlockPos(px + dx, m.topY() + 1, pz + dz);
						if (level.isEmptyBlock(pad)) {
							set(pad, Blocks.LILY_PAD.defaultBlockState());
						}
					}
				}
			}

			List<Direction> dirs = new ArrayList<>(List.of(
					Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST));
			Collections.shuffle(dirs, new java.util.Random(rnd.nextLong()));
			int made = 0;
			for (Direction d : dirs) {
				if (made >= 2) {
					break;
				}
				if (tryStream(m, px, pz, pr, d)) {
					made++;
				}
			}
		}

		/** Runs a straight stream from the pond to the rim and lets it fall off the edge. */
		private boolean tryStream(Pillar m, int px, int pz, int pr, Direction d) {
			int sx = d.getStepX();
			int sz = d.getStepZ();
			List<BlockPos> channel = new ArrayList<>();
			BlockPos outside = null;
			for (int k = pr + 1; k <= pr + 16; k++) {
				int x = px + sx * k;
				int z = pz + sz * k;
				if (inside(m, x, z, 0)) {
					channel.add(new BlockPos(x, m.topY(), z));
				} else {
					outside = new BlockPos(x, m.topY(), z);
					break;
				}
			}
			if (outside == null) {
				return false;
			}
			if (Math.abs(outside.getX() - origin.getX()) > REACH || Math.abs(outside.getZ() - origin.getZ()) > REACH) {
				return false;
			}
			// The column below the rim must be free so the water can fall freely.
			int lowest = Integer.MAX_VALUE;
			for (Pillar p : pillars) {
				lowest = Math.min(lowest, p.topY() - p.height());
			}
			for (int y = m.topY(); y >= lowest; y--) {
				if (!level.isEmptyBlock(new BlockPos(outside.getX(), y, outside.getZ()))) {
					return false;
				}
			}

			BlockState source = Blocks.WATER.defaultBlockState();
			for (BlockPos c : channel) {
				set(c, source);
			}

			BlockState flowing = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1);
			BlockState falling = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8);
			set(outside, flowing);
			BlockPos last = outside;
			for (int y = outside.getY() - 1; y >= level.getMinY(); y--) {
				BlockPos pos = new BlockPos(outside.getX(), y, outside.getZ());
				// Only fall through air; never convert an existing ocean or lake below.
				if (!level.getBlockState(pos).isAir()) {
					break;
				}
				set(pos, falling);
				last = pos;
			}
			level.scheduleTick(outside, Fluids.WATER, 0);
			level.scheduleTick(last, Fluids.WATER, 0);
			return true;
		}

		// ---------------------------------------------------------------- life

		private void placeTrees() {
			int wanted = Math.max(3, Math.min(14, turfCells.size() / 45));
			for (int attempt = 0; attempt < wanted * 6 && treeBases.size() < wanted; attempt++) {
				BlockPos base = turfCells.get(rnd.nextInt(turfCells.size()));
				if (!level.getBlockState(base).is(ModBlocks.LUSH_TURF)) {
					continue;
				}
				boolean spaced = true;
				for (BlockPos other : treeBases) {
					if (other.distSqr(base) < 20) {
						spaced = false;
						break;
					}
				}
				if (!spaced || nearWater(base)) {
					continue;
				}
				int height = 4 + rnd.nextInt(4);
				boolean clear = true;
				for (int i = 1; i <= height + 2; i++) {
					if (!level.isEmptyBlock(base.above(i))) {
						clear = false;
						break;
					}
				}
				if (!clear) {
					continue;
				}
				treeBases.add(base);
				growTree(base, height);
			}
		}

		private boolean nearWater(BlockPos pos) {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					if (!level.getBlockState(pos.offset(dx, 0, dz)).getFluidState().isEmpty()) {
						return true;
					}
				}
			}
			return false;
		}

		private void growTree(BlockPos base, int height) {
			BlockState log = Blocks.JUNGLE_LOG.defaultBlockState();
			BlockState leaves = Blocks.JUNGLE_LEAVES.defaultBlockState()
					.setValue(BlockStateProperties.PERSISTENT, true);
			BlockPos top = base.above(height);
			for (int dx = -3; dx <= 3; dx++) {
				for (int dy = -2; dy <= 2; dy++) {
					for (int dz = -3; dz <= 3; dz++) {
						double d = dx * dx + dz * dz + dy * dy * 2.2;
						if (d <= 7.5 + rnd.nextFloat() * 2.0) {
							BlockPos p = top.offset(dx, dy, dz);
							if (level.isEmptyBlock(p)) {
								set(p, leaves);
							}
						}
					}
				}
			}
			for (int i = 1; i <= height; i++) {
				set(base.above(i), log);
			}
		}

		private void placeGroundCover() {
			BlockState[] flowers = {
					Blocks.BLUE_ORCHID.defaultBlockState(),
					Blocks.ALLIUM.defaultBlockState(),
					Blocks.CORNFLOWER.defaultBlockState(),
					Blocks.PINK_TULIP.defaultBlockState(),
					Blocks.AZURE_BLUET.defaultBlockState()
			};
			for (BlockPos pos : turfCells) {
				if (!level.getBlockState(pos).is(ModBlocks.LUSH_TURF)) {
					continue;
				}
				BlockPos above = pos.above();
				if (!level.isEmptyBlock(above)) {
					continue;
				}
				float r = rnd.nextFloat();
				if (r < 0.14f) {
					set(above, Blocks.SHORT_GRASS.defaultBlockState());
				} else if (r < 0.19f) {
					set(above, Blocks.FERN.defaultBlockState());
				} else if (r < 0.225f) {
					set(above, flowers[rnd.nextInt(flowers.length)]);
				} else if (r < 0.25f && level.isEmptyBlock(above.above())) {
					DoublePlantBlock.placeAt(level, Blocks.TALL_GRASS.defaultBlockState(), above, Block.UPDATE_CLIENTS);
				}
			}
		}

		private void placeVines() {
			for (VineSeed seed : vineSeeds) {
				int length = 3 + rnd.nextInt(7);
				BlockPos cell = seed.cell();
				BlockState vine = vineFacing(seed.toRock());
				for (int i = 0; i < length; i++) {
					if (!level.isEmptyBlock(cell)) {
						break;
					}
					// Stop where the cliff behind the vine ends.
					if (level.isEmptyBlock(cell.relative(seed.toRock()))) {
						break;
					}
					set(cell, vine);
					cell = cell.below();
				}
			}
		}

		private static BlockState vineFacing(Direction toRock) {
			BlockState vine = Blocks.VINE.defaultBlockState();
			return switch (toRock) {
				case NORTH -> vine.setValue(BlockStateProperties.NORTH, true);
				case EAST -> vine.setValue(BlockStateProperties.EAST, true);
				case SOUTH -> vine.setValue(BlockStateProperties.SOUTH, true);
				case WEST -> vine.setValue(BlockStateProperties.WEST, true);
				default -> vine;
			};
		}

		// ---------------------------------------------------------------- util

		private boolean set(BlockPos pos, BlockState state) {
			if (Math.abs(pos.getX() - origin.getX()) > REACH || Math.abs(pos.getZ() - origin.getZ()) > REACH) {
				return false;
			}
			if (level.isOutsideBuildHeight(pos)) {
				return false;
			}
			return level.setBlock(pos, state, Block.UPDATE_CLIENTS);
		}
	}
}
