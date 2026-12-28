package com.example.game

import androidx.compose.ui.graphics.Color

const val WORLD_SIZE = 3200f
const val WORLD_HALF = WORLD_SIZE / 2f

enum class GamePhase {
    TITLE,
    PLAYING,
    PAUSED,
    DEFEATED,
    VICTORY,
}

enum class AiState {
    WANDER,
    CHASE,
    FLEE,
    ATTACK,
    STUNNED,
}

enum class PreyKind {
    BEETLE,
    FROG,
    CRAB,
    GECKO,
}

enum class PropKind {
    VOLCANIC_ROCK,
    LAVA_VENT,
    SANDSTONE_MESA,
    FOSSIL_RIBS,
    JUNGLE_TREE,
    FERN_CLUSTER,
    MOSSY_LOG,
    MANGROVE_ROOT,
    STEPPING_STONE,
    BUSH,
    REED_PATCH,
}

data class Vec2(var x: Float = 0f, var y: Float = 0f)

data class WorldProp(
    val id: Int,
    val kind: PropKind,
    val x: Float,
    val y: Float,
    val radius: Float,
    val rotation: Float,
    val solid: Boolean,
    val biome: BiomeType,
    val scale: Float = 1f,
)

data class WaterPool(
    val x: Float,
    val y: Float,
    val rx: Float,
    val ry: Float,
    val rotation: Float,
    val isLava: Boolean = false,
)

data class CreatureEntity(
    val id: Int,
    val isPlayer: Boolean,
    val isBoss: Boolean = false,
    val bossId: String = "",
    val displayName: String,
    val variant: SpeciesVariant,
    val preyKind: PreyKind? = null,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angle: Float = 0f,
    var targetAngle: Float = 0f,
    var radius: Float = 24f,
    var stage: Int = 1,
    var xp: Float = 0f,
    var maxHp: Float = 100f,
    var hp: Float = 100f,
    var stamina: Float = 100f,
    var maxStamina: Float = 100f,
    var damage: Float = 20f,
    var speed: Float = 210f,
    var defense: Float = 0.2f,
    var animPhase: Float = 0f,
    var attackTimer: Float = 0f,
    var primaryCooldown: Float = 0f,
    var primaryMaxCooldown: Float = 0.55f,
    var specialCooldown: Float = 0f,
    var specialMaxCooldown: Float = 4.2f,
    var airborneTimer: Float = 0f,
    var roarBuffTimer: Float = 0f,
    var coilTimer: Float = 0f,
    var tailWhipTimer: Float = 0f,
    var breathTimer: Float = 0f,
    var stunTimer: Float = 0f,
    var burnTimer: Float = 0f,
    var poisonTimer: Float = 0f,
    var bleedTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var dashActive: Boolean = false,
    var aiState: AiState = AiState.WANDER,
    var aiDecisionTimer: Float = 0f,
    var targetEntityId: Int? = null,
    var homeX: Float = x,
    var homeY: Float = y,
    val segments: MutableList<Vec2> = mutableListOf(),
    var alive: Boolean = true,
) {
    val isPrey: Boolean get() = preyKind != null
}

data class FoodDrop(
    val id: Int,
    var x: Float,
    var y: Float,
    val value: Float,
    val heal: Float,
    val radius: Float,
    val color: Color,
    var age: Float = 0f,
    val maxAge: Float = 24f,
    val isApexMeat: Boolean = false,
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    val color: Color,
    var age: Float = 0f,
    val maxAge: Float = 0.5f,
    val glow: Boolean = false,
    val drag: Float = 0.94f,
)

data class ShockwaveRing(
    val x: Float,
    val y: Float,
    var radius: Float,
    val maxRadius: Float,
    val color: Color,
    var age: Float = 0f,
    val maxAge: Float = 0.45f,
    val strokeWidth: Float = 10f,
)

data class ScorchDecal(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    var age: Float = 0f,
    val maxAge: Float = 8f,
)

data class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var age: Float = 0f,
    val maxAge: Float = 0.85f,
    val isBig: Boolean = false,
)

data class AmbientMote(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val phase: Float,
    val biome: BiomeType,
)

data class MinimapBlip(
    val normX: Float,
    val normY: Float,
    val isBoss: Boolean,
    val isPredator: Boolean,
    val color: Color,
)

data class GameHudSnapshot(
    val phase: GamePhase = GamePhase.TITLE,
    val variantId: String = "dragon_cinder",
    val order: CreatureOrder = CreatureOrder.DRAGON,
    val creatureName: String = "Cinder Wyrm",
    val hp: Float = 145f,
    val maxHp: Float = 145f,
    val stamina: Float = 100f,
    val maxStamina: Float = 100f,
    val stage: Int = 1,
    val xpProgress: Float = 0f,
    val score: Int = 0,
    val kills: Int = 0,
    val crowns: Int = 0,
    val defeatedBossIdsThisRun: Set<String> = emptySet(),
    val currentBiome: BiomeType = BiomeType.BASIN,
    val primaryCdRatio: Float = 0f,
    val specialCdRatio: Float = 0f,
    val playerNormX: Float = 0.5f,
    val playerNormY: Float = 0.5f,
    val playerAngle: Float = 0f,
    val blips: List<MinimapBlip> = emptyList(),
    val evolutionBannerStage: Int? = null,
    val eventBannerText: String? = null,
    val endlessMode: Boolean = false,
    val nearestBossName: String? = null,
    val nearestBossHpRatio: Float? = null,
)
