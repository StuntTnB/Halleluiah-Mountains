# Floating Peaks (Fabric, Minecraft Java 26.2)

Rare floating pillar-mountains inspired by the floating mountains from the movie Avatar. Each cluster is a big
central spire plus 1-3 smaller satellite spires, with near-vertical striated cliffs that taper to a point
underneath.

## What you get

**Mountains**
- Spawn in jungle-type biomes (jungle, sparse jungle, bamboo jungle), high in the sky (y 150-210).
- A flat, habitable meadow on top: Lush Turf, jungle trees, ferns, grass, flowers.
- A pond (lily pads included) with 1-2 streams that run to the rim and **spill off as a waterfall** that falls
  straight down past the tapering rock, a long way to the ground below.
- Moss-covered cliff lips, hanging vines on the cliff faces, and glowing Luminous Moss clinging to the rock.

**Blocks** (all in the Building Blocks and/or Natural Blocks creative tabs)
| Block | Notes |
|---|---|
| Peak Stone | Striated grey pillar block (places like a log) |
| Mossy Peak Stone | Pillar block draped in bright moss |
| Polished Peak Stone | Smooth building block |
| Lush Turf | Vivid meadow turf; animals spawn on it, trees and plants grow on it |
| Luminous Moss | Glows (light level 9) |

Recipes: 4 Peak Stone -> 4 Polished; Peak Stone + Vine -> Mossy; Grass Block + Moss Block -> 2 Lush Turf;
Moss Block + Glow Berries -> Luminous Moss.

## Rarity

Open `src/main/resources/data/floating_peaks/worldgen/placed_feature/floating_peak.json` and change
`"chance": 36`. It is "1 in N chunks" inside jungle biomes; bigger number = rarer (try 100+ for very rare).
The y range (`150` to `210`) is in the same file.

## Building

1. Install **JDK 25**.
2. In this folder run `./gradlew build` (Windows: `gradlew build`).
3. Put `build/libs/floating-peaks-1.0.0.jar` in your `mods` folder with **Fabric Loader** and **Fabric API** for 26.2.
4. For a quick look, make a new world and use `/locate biome minecraft:jungle`, fly up and look around, or use
   `/place feature floating_peaks:floating_peak ~ ~ ~` to drop one right where you stand (run it up in the air).

The version numbers in `gradle.properties` come from what was published for 26.2 when this was written.
If Gradle complains, grab the current values from https://fabricmc.net/develop and paste them in.

## Heads up

This was written without being able to compile or launch the game, so expect to fix a small error or two on the
first build. The most likely spots are import paths for `CreativeModeTabEvents` and the `Properties` methods in
`ModBlocks`, since 26.x renamed a lot of things.
