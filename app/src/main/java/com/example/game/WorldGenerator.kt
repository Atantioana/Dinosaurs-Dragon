package com.example.game

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

object WorldGenerator {

    data class GeneratedWorld(
        val props: List<WorldProp>,
        val pools: List<WaterPool>,
        val ambientMotes: MutableList<AmbientMote>,
    )

    fun biomeAt(x: Float, y: Float): BiomeType {
        val dx = x - WORLD_HALF
        val dy = y - WORLD_HALF
        val dist = hypot(dx, dy)
        val basinNoise = (sin(x * 0.0045f) + cos(y * 0.0052f)) * 55f
        if (dist < 430f + basinNoise) return BiomeType.BASIN

        val warpX = dx + sin(y * 0.0038f) * 90f
        val warpY = dy + cos(x * 0.0036f) * 90f

        return when {
            warpX < 0f && warpY < 0f -> BiomeType.CALDERA
            warpX >= 0f && warpY < 0f -> BiomeType.BADLANDS
            warpX < 0f && warpY >= 0f -> BiomeType.CANOPY
            else -> BiomeType.LAGOON
        }
    }

    fun generate(seed: Long = 4207L): GeneratedWorld {
        val rng = Random(seed)
        val props = mutableListOf<WorldProp>()
        val pools = mutableListOf<WaterPool>()
        var nextId = 1

        // Central oasis water pool in Crossroads Basin
        pools += WaterPool(WORLD_HALF - 40f, WORLD_HALF + 30f, 130f, 92f, 0.2f, isLava = false)
        pools += WaterPool(WORLD_HALF + 165f, WORLD_HALF - 110f, 65f, 48f, -0.5f, isLava = false)

        // Volcanic magma pools in Caldera (NW)
        val lavaSpots = listOf(
            Triple(560f, 520f, 135f),
            Triple(980f, 440f, 90f),
            Triple(430f, 980f, 110f),
            Triple(860f, 890f, 75f),
        )
        lavaSpots.forEach { (lx, ly, r) ->
            pools += WaterPool(lx, ly, r, r * 0.68f, rng.nextFloat() * 3.14f, isLava = true)
        }

        // Turquoise tidal pools in Sunken Lagoon (SE)
        val lagoonSpots = listOf(
            Triple(2220f, 2260f, 185f),
            Triple(2680f, 2120f, 150f),
            Triple(2060f, 2720f, 140f),
            Triple(2620f, 2680f, 175f),
            Triple(2400f, 1980f, 110f),
        )
        lagoonSpots.forEach { (lx, ly, r) ->
            pools += WaterPool(lx, ly, r, r * 0.72f, rng.nextFloat() * 3.14f, isLava = false)
        }

        // Small canopy jungle pond (SW)
        pools += WaterPool(760f, 2360f, 125f, 86f, 0.4f, isLava = false)
        pools += WaterPool(1120f, 2700f, 82f, 60f, -0.3f, isLava = false)

        // Scatter organic terrain props while keeping center & boss arenas navigable
        val totalAttempts = 210
        val arenaCenters = listOf(
            WORLD_HALF to WORLD_HALF,
            680f to 680f,
            2500f to 680f,
            680f to 2500f,
            2500f to 2500f,
        )

        repeat(totalAttempts) {
            val x = rng.nextFloat() * (WORLD_SIZE - 260f) + 130f
            val y = rng.nextFloat() * (WORLD_SIZE - 260f) + 130f
            if (arenaCenters.any { hypot(x - it.first, y - it.second) < 160f }) return@repeat

            val biome = biomeAt(x, y)
            val roll = rng.nextFloat()
            val prop = when (biome) {
                BiomeType.CALDERA -> when {
                    roll < 0.55f -> WorldProp(
                        id = nextId++,
                        kind = PropKind.VOLCANIC_ROCK,
                        x = x, y = y,
                        radius = 30f + rng.nextFloat() * 34f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = true,
                        biome = biome,
                    )
                    roll < 0.85f -> WorldProp(
                        id = nextId++,
                        kind = PropKind.LAVA_VENT,
                        x = x, y = y,
                        radius = 22f + rng.nextFloat() * 14f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = false,
                        biome = biome,
                    )
                    else -> WorldProp(
                        id = nextId++,
                        kind = PropKind.FOSSIL_RIBS,
                        x = x, y = y,
                        radius = 40f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = false,
                        biome = biome,
                    )
                }

                BiomeType.BADLANDS -> when {
                    roll < 0.45f -> WorldProp(
                        id = nextId++,
                        kind = PropKind.SANDSTONE_MESA,
                        x = x, y = y,
                        radius = 36f + rng.nextFloat() * 40f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = true,
                        biome = biome,
                    )
                    roll < 0.72f -> WorldProp(
                        id = nextId++,
                        kind = PropKind.FOSSIL_RIBS,
                        x = x, y = y,
                        radius = 38f + rng.nextFloat() * 16f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = false,
                        biome = biome,
                    )
                    else -> WorldProp(
                        id = nextId++,
                        kind = PropKind.BUSH,
                        x = x, y = y,
                        radius = 24f + rng.nextFloat() * 14f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = false,
                        biome = biome,
                    )
                }

                BiomeType.CANOPY -> when {
                    roll < 0.42f -> WorldProp(
                        id = nextId++,
                        kind = PropKind.JUNGLE_TREE,
                        x = x, y = y,
                        radius = 32f + rng.nextFloat() * 20f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = true,
                        biome = biome,
                        scale = 0.9f + rng.nextFloat() * 0.6f,
                    )
                    roll < 0.78f -> WorldProp(
                        id = nextId++,
                        kind = PropKind.FERN_CLUSTER,
                        x = x, y = y,
                        radius = 26f + rng.nextFloat() * 20f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = false,
                        biome = biome,
                    )
                    else -> WorldProp(
                        id = nextId++,
                        kind = PropKind.MOSSY_LOG,
                        x = x, y = y,
                        radius = 30f + rng.nextFloat() * 16f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = false,
                        biome = biome,
                    )
                }

                BiomeType.LAGOON -> when {
                    roll < 0.34f -> WorldProp(
                        id = nextId++,
                        kind = PropKind.MANGROVE_ROOT,
                        x = x, y = y,
                        radius = 30f + rng.nextFloat() * 22f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = true,
                        biome = biome,
                    )
                    roll < 0.68f -> WorldProp(
                        id = nextId++,
                        kind = PropKind.REED_PATCH,
                        x = x, y = y,
                        radius = 28f + rng.nextFloat() * 20f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = false,
                        biome = biome,
                    )
                    else -> WorldProp(
                        id = nextId++,
                        kind = PropKind.STEPPING_STONE,
                        x = x, y = y,
                        radius = 20f + rng.nextFloat() * 16f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = false,
                        biome = biome,
                    )
                }

                BiomeType.BASIN -> when {
                    roll < 0.45f -> WorldProp(
                        id = nextId++,
                        kind = PropKind.BUSH,
                        x = x, y = y,
                        radius = 26f + rng.nextFloat() * 12f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = false,
                        biome = biome,
                    )
                    roll < 0.72f -> WorldProp(
                        id = nextId++,
                        kind = PropKind.FERN_CLUSTER,
                        x = x, y = y,
                        radius = 24f + rng.nextFloat() * 14f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = false,
                        biome = biome,
                    )
                    else -> WorldProp(
                        id = nextId++,
                        kind = PropKind.STEPPING_STONE,
                        x = x, y = y,
                        radius = 22f + rng.nextFloat() * 12f,
                        rotation = rng.nextFloat() * 6.28f,
                        solid = false,
                        biome = biome,
                    )
                }
            }

            // Avoid overlapping solid props tightly
            if (prop.solid && props.any { it.solid && hypot(x - it.x, y - it.y) < prop.radius + it.radius + 54f }) {
                return@repeat
            }
            props += prop
        }

        // Ambient drifting particles across the entire world
        val motes = MutableList(95) {
            val x = rng.nextFloat() * WORLD_SIZE
            val y = rng.nextFloat() * WORLD_SIZE
            val b = biomeAt(x, y)
            AmbientMote(
                x = x,
                y = y,
                vx = (rng.nextFloat() - 0.5f) * 24f,
                vy = if (b == BiomeType.CALDERA) -22f - rng.nextFloat() * 24f else (rng.nextFloat() - 0.5f) * 18f,
                size = 2.4f + rng.nextFloat() * 3.8f,
                phase = rng.nextFloat() * 6.28f,
                biome = b,
            )
        }

        return GeneratedWorld(props, pools, motes)
    }

    fun bossSpawnPoint(biome: BiomeType): Pair<Float, Float> = when (biome) {
        BiomeType.CALDERA -> 680f to 680f
        BiomeType.BADLANDS -> 2500f to 680f
        BiomeType.CANOPY -> 680f to 2500f
        BiomeType.LAGOON -> 2500f to 2500f
        BiomeType.BASIN -> WORLD_HALF to WORLD_HALF
    }

    fun playerSpawnPoint(biome: BiomeType): Pair<Float, Float> = when (biome) {
        BiomeType.CALDERA -> WORLD_HALF - 260f to WORLD_HALF - 260f
        BiomeType.BADLANDS -> WORLD_HALF + 260f to WORLD_HALF - 260f
        BiomeType.CANOPY -> WORLD_HALF - 260f to WORLD_HALF + 260f
        BiomeType.LAGOON -> WORLD_HALF + 260f to WORLD_HALF + 260f
        BiomeType.BASIN -> WORLD_HALF to WORLD_HALF
    }
}
