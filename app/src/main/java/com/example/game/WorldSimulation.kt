package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class WorldSimulation(
    private val audio: ProceduralAudio,
    private val onStatsUpdate: (score: Int, defeatedBossIds: Set<String>, ended: Boolean) -> Unit,
    private val onHaptic: (strong: Boolean) -> Unit,
) {
    private val rng = Random(System.currentTimeMillis())

    var world = WorldGenerator.generate()
        private set

    val entities = mutableListOf<CreatureEntity>()
    val foodDrops = mutableListOf<FoodDrop>()
    val particles = mutableListOf<Particle>()
    val shockwaves = mutableListOf<ShockwaveRing>()
    val decals = mutableListOf<ScorchDecal>()
    val floatingTexts = mutableListOf<FloatingText>()

    var player: CreatureEntity? = null
        private set

    var phase: GamePhase = GamePhase.TITLE
        private set

    var selectedVariant: SpeciesVariant = CreatureCatalog.variants.first()
        private set

    var cameraX: Float = WORLD_HALF
    var cameraY: Float = WORLD_HALF
    var screenShake: Float = 0f
    var worldTime: Float = 0f

    var score: Int = 0
        private set
    var kills: Int = 0
        private set
    val defeatedBossIds = mutableSetOf<String>()
    var endlessMode: Boolean = false
        private set

    var evolutionBannerStage: Int? = null
    private var evolutionBannerTimer: Float = 0f
    var eventBannerText: String? = null
    private var eventBannerTimer: Float = 0f

    // Player live inputs
    var joystickX: Float = 0f
    var joystickY: Float = 0f
    var dashHeld: Boolean = false

    private var nextEntityId = 100
    private var nextFoodId = 1
    private var respawnTimer = 0f
    private var demoCameraAngle = 0f

    init {
        setupAttractWorld()
    }

    fun selectVariant(variant: SpeciesVariant) {
        selectedVariant = variant
    }

    fun setupAttractWorld() {
        phase = GamePhase.TITLE
        entities.clear()
        foodDrops.clear()
        particles.clear()
        shockwaves.clear()
        decals.clear()
        floatingTexts.clear()
        player = null
        joystickX = 0f
        joystickY = 0f
        dashHeld = false
        screenShake = 0f
        world = WorldGenerator.generate(seed = 4207L)

        // Populate lively central showcase creatures so the Title Screen feels vibrantly alive!
        populateEcosystem(includeBosses = true)
        spawnPreyBurst(28)
        cameraX = WORLD_HALF
        cameraY = WORLD_HALF
    }

    fun startNewHunt(variant: SpeciesVariant = selectedVariant) {
        selectedVariant = variant
        phase = GamePhase.PLAYING
        endlessMode = false
        score = 0
        kills = 0
        defeatedBossIds.clear()
        evolutionBannerStage = null
        evolutionBannerTimer = 0f
        eventBannerText = "Claim the 4 Apex Crowns"
        eventBannerTimer = 3.2f
        joystickX = 0f
        joystickY = 0f
        dashHeld = false
        screenShake = 0f

        entities.clear()
        foodDrops.clear()
        particles.clear()
        shockwaves.clear()
        decals.clear()
        floatingTexts.clear()

        world = WorldGenerator.generate(seed = rng.nextLong())

        val (sx, sy) = WorldGenerator.playerSpawnPoint(variant.order.homeBiome)
        val p = createCreature(
            isPlayer = true,
            variant = variant,
            x = sx,
            y = sy,
            stage = 1,
            displayName = variant.name,
        )
        player = p
        entities += p
        cameraX = p.x
        cameraY = p.y

        populateEcosystem(includeBosses = true)
        spawnPreyBurst(34)
        // Drop a couple starter meat chunks nearby for immediate gratifying eating
        repeat(4) {
            val a = rng.nextFloat() * 6.28f
            val d = 110f + rng.nextFloat() * 80f
            spawnFood(p.x + cos(a) * d, p.y + sin(a) * d, value = 24f, heal = 12f, isApex = false)
        }
    }

    fun togglePause() {
        phase = when (phase) {
            GamePhase.PLAYING -> GamePhase.PAUSED
            GamePhase.PAUSED -> GamePhase.PLAYING
            else -> phase
        }
        joystickX = 0f
        joystickY = 0f
        dashHeld = false
    }

    fun continueEndless() {
        if (phase == GamePhase.VICTORY) {
            endlessMode = true
            phase = GamePhase.PLAYING
            eventBannerText = "Endless Reign Begins!"
            eventBannerTimer = 2.6f
        }
    }

    fun triggerPrimary() {
        val p = player ?: return
        if (phase != GamePhase.PLAYING || !p.alive || p.primaryCooldown > 0f || p.stunTimer > 0f) return
        executePrimary(p)
    }

    fun triggerSpecial() {
        val p = player ?: return
        if (phase != GamePhase.PLAYING || !p.alive || p.specialCooldown > 0f || p.stunTimer > 0f) return
        executeSpecial(p)
    }

    private fun createCreature(
        isPlayer: Boolean,
        variant: SpeciesVariant,
        x: Float,
        y: Float,
        stage: Int,
        displayName: String,
        isBoss: Boolean = false,
        bossId: String = "",
    ): CreatureEntity {
        val stageMult = 1f + (stage - 1) * 0.24f
        val bossMult = if (isBoss) 2.6f else 1f
        val baseRadius = when (variant.order) {
            CreatureOrder.DRAGON -> 26f
            CreatureOrder.DINOSAUR -> if (variant.isRaptor) 20f else 28f
            CreatureOrder.SNAKE -> 17f
            CreatureOrder.MONITOR -> 23f
        }
        val radius = baseRadius * (1f + (stage - 1) * 0.16f) * (if (isBoss) 1.48f else 1f)
        val hp = variant.maxHpBase * stageMult * bossMult
        val dmg = variant.damageBase * stageMult * (if (isBoss) 1.35f else 1f)
        val spd = variant.speedBase * (if (isBoss) 0.90f else 1f) * (1f + (stage - 1) * 0.04f)

        val entity = CreatureEntity(
            id = nextEntityId++,
            isPlayer = isPlayer,
            isBoss = isBoss,
            bossId = bossId,
            displayName = displayName,
            variant = variant,
            x = x,
            y = y,
            angle = rng.nextFloat() * 6.28f,
            radius = radius,
            stage = stage,
            maxHp = hp,
            hp = hp,
            damage = dmg,
            speed = spd,
            defense = (variant.defenseBase + (stage - 1) * 0.04f).coerceAtMost(0.55f),
            primaryMaxCooldown = when (variant.order) {
                CreatureOrder.DRAGON -> 0.42f
                CreatureOrder.DINOSAUR -> 0.58f
                CreatureOrder.SNAKE -> 0.46f
                CreatureOrder.MONITOR -> 0.40f
            },
            specialMaxCooldown = when (variant.order) {
                CreatureOrder.DRAGON -> 4.6f
                CreatureOrder.DINOSAUR -> 5.0f
                CreatureOrder.SNAKE -> 4.2f
                CreatureOrder.MONITOR -> 3.8f
            },
        )
        if (variant.order == CreatureOrder.SNAKE) {
            val segCount = if (isBoss) 20 else 13 + stage * 2
            val spacing = radius * 0.92f
            repeat(segCount) { idx ->
                entity.segments += Vec2(
                    x - cos(entity.angle) * spacing * (idx + 1),
                    y - sin(entity.angle) * spacing * (idx + 1),
                )
            }
        }
        return entity
    }

    private fun createPrey(kind: PreyKind, x: Float, y: Float): CreatureEntity {
        val (name, color, sec) = when (kind) {
            PreyKind.BEETLE -> Triple("Lava Beetle", Color(0xFFFF7043), Color(0xFF4E2318))
            PreyKind.FROG -> Triple("Glow Frog", Color(0xFF69F0AE), Color(0xFF1A5E3B))
            PreyKind.CRAB -> Triple("Tide Crab", Color(0xFF4DD0E1), Color(0xFF1A4F5A))
            PreyKind.GECKO -> Triple("Sun Gecko", Color(0xFFFFD54F), Color(0xFF664818))
        }
        val dummyVariant = SpeciesVariant(
            id = "prey_${kind.name.lowercase()}",
            order = CreatureOrder.MONITOR,
            name = name,
            tagline = "",
            primaryColor = color,
            secondaryColor = sec,
            bellyColor = color.copy(alpha = 0.7f),
            glowColor = color,
            eyeColor = Color.Black,
            mightRating = 0.1f,
            speedRating = 0.5f,
            armorRating = 0.1f,
            maxHpBase = 26f,
            damageBase = 4f,
            speedBase = 128f,
            defenseBase = 0f,
        )
        return CreatureEntity(
            id = nextEntityId++,
            isPlayer = false,
            displayName = name,
            variant = dummyVariant,
            preyKind = kind,
            x = x,
            y = y,
            angle = rng.nextFloat() * 6.28f,
            radius = 12f + rng.nextFloat() * 3f,
            maxHp = 26f,
            hp = 26f,
            damage = 4f,
            speed = 115f + rng.nextFloat() * 30f,
            defense = 0f,
        )
    }

    private fun populateEcosystem(includeBosses: Boolean) {
        if (includeBosses) {
            CreatureCatalog.bossBiomes.forEach { biome ->
                val order = CreatureOrder.entries.first { it.homeBiome == biome }
                val variant = CreatureCatalog.byOrder(order).first()
                val (bx, by) = WorldGenerator.bossSpawnPoint(biome)
                entities += createCreature(
                    isPlayer = false,
                    variant = variant,
                    x = bx,
                    y = by,
                    stage = 3,
                    displayName = biome.bossName,
                    isBoss = true,
                    bossId = biome.bossId,
                )
            }
        }

        // Spawn roaming wild predators across all 4 orders
        CreatureCatalog.bossBiomes.forEach { biome ->
            val order = CreatureOrder.entries.first { it.homeBiome == biome }
            val variants = CreatureCatalog.byOrder(order)
            repeat(5) { idx ->
                val (bx, by) = WorldGenerator.bossSpawnPoint(biome)
                val rx = (bx + (rng.nextFloat() - 0.5f) * 950f).coerceIn(180f, WORLD_SIZE - 180f)
                val ry = (by + (rng.nextFloat() - 0.5f) * 950f).coerceIn(180f, WORLD_SIZE - 180f)
                val v = variants[idx % variants.size]
                val stage = if (rng.nextFloat() < 0.35f) 2 else 1
                entities += createCreature(
                    isPlayer = false,
                    variant = v,
                    x = rx,
                    y = ry,
                    stage = stage,
                    displayName = v.name,
                )
            }
        }

        // Add 4 dynamic showcase rivals near Crossroads Basin for instant visual excitement
        val centerAngles = listOf(0.4f, 2.0f, 3.6f, 5.1f)
        CreatureOrder.entries.forEachIndexed { i, order ->
            val v = CreatureCatalog.byOrder(order).first()
            val a = centerAngles[i]
            val dist = if (phase == GamePhase.TITLE) 210f else 420f
            entities += createCreature(
                isPlayer = false,
                variant = v,
                x = WORLD_HALF + cos(a) * dist,
                y = WORLD_HALF + sin(a) * dist,
                stage = 1,
                displayName = v.name,
            )
        }
    }

    private fun spawnPreyBurst(count: Int) {
        repeat(count) {
            val x = 160f + rng.nextFloat() * (WORLD_SIZE - 320f)
            val y = 160f + rng.nextFloat() * (WORLD_SIZE - 320f)
            val kind = when (WorldGenerator.biomeAt(x, y)) {
                BiomeType.CALDERA -> PreyKind.BEETLE
                BiomeType.BADLANDS -> PreyKind.GECKO
                BiomeType.CANOPY -> PreyKind.FROG
                BiomeType.LAGOON -> PreyKind.CRAB
                BiomeType.BASIN -> PreyKind.entries[rng.nextInt(PreyKind.entries.size)]
            }
            entities += createPrey(kind, x, y)
        }
    }

    fun step(rawDt: Float) {
        if (phase == GamePhase.PAUSED) return
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        worldTime += dt

        if (evolutionBannerTimer > 0f) {
            evolutionBannerTimer -= dt
            if (evolutionBannerTimer <= 0f) evolutionBannerStage = null
        }
        if (eventBannerTimer > 0f) {
            eventBannerTimer -= dt
            if (eventBannerTimer <= 0f) eventBannerText = null
        }
        if (screenShake > 0f) {
            screenShake = (screenShake - dt * 28f).coerceAtLeast(0f)
        }

        // Ambient ecosystem respawn
        respawnTimer += dt
        if (respawnTimer > 3.2f) {
            respawnTimer = 0f
            val preyCount = entities.count { it.alive && it.isPrey }
            if (preyCount < 28) spawnPreyBurst(4)
            val predCount = entities.count { it.alive && !it.isPrey && !it.isBoss && !it.isPlayer }
            if (predCount < 16) {
                val order = CreatureOrder.entries[rng.nextInt(CreatureOrder.entries.size)]
                val v = CreatureCatalog.byOrder(order).random(rng)
                val (bx, by) = WorldGenerator.bossSpawnPoint(order.homeBiome)
                val sx = (bx + (rng.nextFloat() - 0.5f) * 900f).coerceIn(180f, WORLD_SIZE - 180f)
                val sy = (by + (rng.nextFloat() - 0.5f) * 900f).coerceIn(180f, WORLD_SIZE - 180f)
                entities += createCreature(false, v, sx, sy, if (rng.nextFloat() < 0.3f) 2 else 1, v.name)
            }
        }

        // Update entities
        val snapshotList = entities.toList()
        for (e in snapshotList) {
            if (!e.alive) continue
            updateEntityTimers(e, dt)
            if (e.isPlayer && phase == GamePhase.PLAYING) {
                updatePlayerControl(e, dt)
            } else {
                updateAiControl(e, dt)
            }
            moveAndCollide(e, dt)
            if (e.variant.order == CreatureOrder.SNAKE && !e.isPrey) {
                updateSnakeSegments(e)
            }
            if (e.breathTimer > 0f) {
                emitFlameCone(e, dt)
            }
            if (e.coilTimer > 0f) {
                tickCoilCrush(e, dt)
            }
        }

        // Food pickups
        updateFoodDrops(dt)

        // FX updates
        updateEffects(dt)

        // Remove dead entities
        entities.removeAll { !it.alive }

        // Camera follow
        val p = player
        if (p != null && phase != GamePhase.TITLE) {
            val lerp = (dt * 7.5f).coerceAtMost(1f)
            cameraX += (p.x - cameraX) * lerp
            cameraY += (p.y - cameraY) * lerp
        } else {
            // Smooth scenic orbit over Crossroads Basin for live Title screen
            demoCameraAngle += dt * 0.14f
            cameraX = WORLD_HALF + cos(demoCameraAngle) * 165f
            cameraY = WORLD_HALF + sin(demoCameraAngle * 0.85f) * 135f
        }
    }

    private fun updateEntityTimers(e: CreatureEntity, dt: Float) {
        e.primaryCooldown = (e.primaryCooldown - dt).coerceAtLeast(0f)
        e.specialCooldown = (e.specialCooldown - dt).coerceAtLeast(0f)
        e.attackTimer = (e.attackTimer - dt).coerceAtLeast(0f)
        e.airborneTimer = (e.airborneTimer - dt).coerceAtLeast(0f)
        e.roarBuffTimer = (e.roarBuffTimer - dt).coerceAtLeast(0f)
        e.coilTimer = (e.coilTimer - dt).coerceAtLeast(0f)
        e.tailWhipTimer = (e.tailWhipTimer - dt).coerceAtLeast(0f)
        e.breathTimer = (e.breathTimer - dt).coerceAtLeast(0f)
        e.stunTimer = (e.stunTimer - dt).coerceAtLeast(0f)
        e.hitFlashTimer = (e.hitFlashTimer - dt).coerceAtLeast(0f)

        // Damage over time effects (Burn / Poison / Bleed)
        if (e.burnTimer > 0f) {
            e.burnTimer -= dt
            if (rng.nextFloat() < dt * 7f) {
                spawnParticle(e.x, e.y, 0f, -40f, 5f, Color(0xFFFF7043), 0.35f, glow = true)
            }
            applyDotDamage(e, dt * 11f, Color(0xFFFF8A50))
        }
        if (e.poisonTimer > 0f) {
            e.poisonTimer -= dt
            if (rng.nextFloat() < dt * 6f) {
                spawnParticle(e.x, e.y, (rng.nextFloat() - 0.5f) * 20f, -28f, 4.5f, Color(0xFF9BE15D), 0.45f, glow = true)
            }
            applyDotDamage(e, dt * 9.5f, Color(0xFF9BE15D))
        }
        if (e.bleedTimer > 0f) {
            e.bleedTimer -= dt
            if (rng.nextFloat() < dt * 5f) {
                spawnParticle(e.x, e.y, (rng.nextFloat() - 0.5f) * 18f, 0f, 4f, Color(0xFFEF5350), 0.4f)
            }
            applyDotDamage(e, dt * 7.5f, Color(0xFFEF5350))
        }

        // Lava hazard for non-dragon ground creatures
        if (!e.isPrey && e.variant.order != CreatureOrder.DRAGON && e.airborneTimer <= 0f) {
            val inLava = world.pools.any { it.isLava && isInsideEllipse(e.x, e.y, it) }
            if (inLava) {
                applyDotDamage(e, dt * 16f, Color(0xFFFF5722))
                if (rng.nextFloat() < dt * 8f) {
                    spawnParticle(e.x, e.y, 0f, -50f, 6f, Color(0xFFFFA726), 0.3f, glow = true)
                }
            }
        }

        // Dragon landing shockwave when Sky Dive finishes
        if (e.variant.order == CreatureOrder.DRAGON && e.airborneTimer == 0f && e.dashActive && e.attackTimer > 0.25f) {
            e.dashActive = false
            spawnShockwave(e.x, e.y, 130f, e.variant.glowColor, 14f)
            if (e.isPlayer) {
                screenShake = (screenShake + 10f).coerceAtMost(18f)
                audio.play(ProceduralAudio.Sfx.ROAR)
                onHaptic(true)
            }
            for (other in entities) {
                if (!other.alive || other.id == e.id) continue
                val d = hypot(other.x - e.x, other.y - e.y)
                if (d < 130f + other.radius) {
                    dealDamage(e, other, e.damage * 1.45f, burn = true, knockback = 240f)
                }
            }
        }

        // Passive slow regeneration when not hit recently
        if (e.hp > 0f && e.hp < e.maxHp && e.burnTimer <= 0f && e.poisonTimer <= 0f && e.bleedTimer <= 0f) {
            e.hp = (e.hp + dt * (if (e.isPlayer) 2.2f else 0.8f)).coerceAtMost(e.maxHp)
        }
    }

    private fun applyDotDamage(target: CreatureEntity, dmg: Float, color: Color) {
        if (!target.alive || dmg <= 0f) return
        target.hp -= dmg
        if (target.hp <= 0f) {
            handleDeath(target, killer = player.takeIf { !target.isPlayer })
        }
    }

    private fun updatePlayerControl(p: CreatureEntity, dt: Float) {
        if (p.stunTimer > 0f) {
            p.vx *= 0.85f
            p.vy *= 0.85f
            return
        }
        val mag = hypot(joystickX, joystickY).coerceAtMost(1f)
        val dashing = dashHeld && p.stamina > 8f && mag > 0.15f
        if (dashing) {
            p.stamina = (p.stamina - dt * 36f).coerceAtLeast(0f)
        } else {
            p.stamina = (p.stamina + dt * 22f).coerceAtMost(p.maxStamina)
        }

        val inWater = world.pools.any { !it.isLava && isInsideEllipse(p.x, p.y, it) }
        val waterFactor = when {
            p.variant.order == CreatureOrder.MONITOR && inWater -> 1.24f
            p.variant.order == CreatureOrder.DRAGON -> 1.0f
            inWater -> 0.82f
            else -> 1f
        }
        val buffFactor = if (p.roarBuffTimer > 0f) 1.25f else 1f
        val dashFactor = if (dashing) 1.58f else 1f
        val airFactor = if (p.airborneTimer > 0f) 1.72f else 1f

        val targetSpeed = p.speed * mag * waterFactor * buffFactor * dashFactor * airFactor
        if (mag > 0.08f) {
            p.targetAngle = atan2(joystickY, joystickX)
            p.angle = lerpAngle(p.angle, p.targetAngle, (dt * 11f).coerceAtMost(1f))
            val desiredVx = cos(p.angle) * targetSpeed
            val desiredVy = sin(p.angle) * targetSpeed
            p.vx += (desiredVx - p.vx) * (dt * 10f).coerceAtMost(1f)
            p.vy += (desiredVy - p.vy) * (dt * 10f).coerceAtMost(1f)
            if (dashing && rng.nextFloat() < dt * 16f) {
                spawnParticle(
                    p.x - cos(p.angle) * p.radius * 0.7f,
                    p.y - sin(p.angle) * p.radius * 0.7f,
                    (rng.nextFloat() - 0.5f) * 30f,
                    (rng.nextFloat() - 0.5f) * 30f,
                    6f,
                    if (inWater) Color(0x88E0F7FA) else Color(0x66D7CCC8),
                    0.32f,
                )
            }
        } else {
            p.vx *= (1f - dt * 8f).coerceAtLeast(0f)
            p.vy *= (1f - dt * 8f).coerceAtLeast(0f)
        }
    }

    private fun updateAiControl(e: CreatureEntity, dt: Float) {
        if (e.stunTimer > 0f) {
            e.vx *= 0.85f
            e.vy *= 0.85f
            return
        }
        e.aiDecisionTimer -= dt
        if (e.aiDecisionTimer <= 0f) {
            e.aiDecisionTimer = 0.35f + rng.nextFloat() * 0.45f
            val sightRange = if (e.isPrey) 240f else if (e.isBoss) 520f else 360f
            var closestThreat: CreatureEntity? = null
            var closestThreatD = sightRange
            var closestPrey: CreatureEntity? = null
            var closestPreyD = sightRange

            for (other in entities) {
                if (!other.alive || other.id == e.id || other.airborneTimer > 0f) continue
                val d = hypot(other.x - e.x, other.y - e.y)
                if (d > sightRange) continue
                if (e.isPrey) {
                    if (!other.isPrey && d < closestThreatD) {
                        closestThreat = other
                        closestThreatD = d
                    }
                } else {
                    if (other.variant.order == e.variant.order && !other.isPlayer && !e.isBoss) continue
                    val threatScore = other.stage * (if (other.isBoss) 2.5f else 1f)
                    val selfScore = e.stage * (if (e.isBoss) 2.5f else 1f)
                    if (threatScore > selfScore * 1.15f && !e.isBoss && d < closestThreatD) {
                        closestThreat = other
                        closestThreatD = d
                    } else if (d < closestPreyD && (other.isPrey || threatScore <= selfScore * 1.35f || e.isBoss)) {
                        closestPrey = other
                        closestPreyD = d
                    }
                }
            }

            when {
                closestThreat != null -> {
                    e.aiState = AiState.FLEE
                    e.targetEntityId = closestThreat.id
                }
                closestPrey != null -> {
                    e.aiState = AiState.CHASE
                    e.targetEntityId = closestPrey.id
                }
                else -> {
                    e.aiState = AiState.WANDER
                    e.targetEntityId = null
                    val distHome = hypot(e.homeX - e.x, e.homeY - e.y)
                    e.targetAngle = if (distHome > (if (e.isBoss) 380f else 680f)) {
                        atan2(e.homeY - e.y, e.homeX - e.x)
                    } else {
                        e.angle + (rng.nextFloat() - 0.5f) * 2.1f
                    }
                }
            }
        }

        val target = e.targetEntityId?.let { id -> entities.firstOrNull { it.id == id && it.alive } }
        var speedMult = 0.55f

        when (e.aiState) {
            AiState.FLEE -> {
                if (target != null) {
                    e.targetAngle = atan2(e.y - target.y, e.x - target.x)
                    speedMult = 1.05f
                }
            }
            AiState.CHASE -> {
                if (target != null) {
                    val d = hypot(target.x - e.x, target.y - e.y)
                    e.targetAngle = atan2(target.y - e.y, target.x - e.x)
                    speedMult = if (e.isBoss) 0.92f else 0.85f
                    val attackRange = e.radius + target.radius + (if (e.variant.order == CreatureOrder.DRAGON) 95f else 36f)
                    if (d < attackRange && e.primaryCooldown <= 0f) {
                        executePrimary(e)
                    } else if (e.isBoss && d < 180f && e.specialCooldown <= 0f && rng.nextFloat() < 0.08f) {
                        executeSpecial(e)
                    }
                }
            }
            AiState.WANDER -> speedMult = 0.45f
            else -> Unit
        }

        // Keep away from world walls smoothly
        val margin = 120f
        if (e.x < margin || e.x > WORLD_SIZE - margin || e.y < margin || e.y > WORLD_SIZE - margin) {
            e.targetAngle = atan2(WORLD_HALF - e.y, WORLD_HALF - e.x)
            speedMult = 0.7f
        }

        e.angle = lerpAngle(e.angle, e.targetAngle, (dt * 6f).coerceAtMost(1f))
        val desiredVx = cos(e.angle) * e.speed * speedMult
        val desiredVy = sin(e.angle) * e.speed * speedMult
        e.vx += (desiredVx - e.vx) * (dt * 6f).coerceAtMost(1f)
        e.vy += (desiredVy - e.vy) * (dt * 6f).coerceAtMost(1f)
    }

    private fun moveAndCollide(e: CreatureEntity, dt: Float) {
        e.x += e.vx * dt
        e.y += e.vy * dt
        val spd = hypot(e.vx, e.vy)
        e.animPhase += dt * (2.6f + spd * 0.042f)

        // Clamp within world bounds
        val pad = e.radius + 36f
        e.x = e.x.coerceIn(pad, WORLD_SIZE - pad)
        e.y = e.y.coerceIn(pad, WORLD_SIZE - pad)

        // Solid prop collisions (skipped while soaring)
        if (e.airborneTimer <= 0f) {
            for (prop in world.props) {
                if (!prop.solid) continue
                val dx = e.x - prop.x
                val dy = e.y - prop.y
                val minDist = e.radius + prop.radius * 0.85f
                val d = hypot(dx, dy)
                if (d < minDist && d > 0.01f) {
                    val push = minDist - d
                    e.x += (dx / d) * push
                    e.y += (dy / d) * push
                }
            }
        }

        // Soft separation between ground creatures so they never stack identically
        for (other in entities) {
            if (!other.alive || other.id <= e.id || other.airborneTimer > 0f || e.airborneTimer > 0f) continue
            val dx = other.x - e.x
            val dy = other.y - e.y
            val minDist = (e.radius + other.radius) * 0.78f
            val d = hypot(dx, dy)
            if (d < minDist && d > 0.01f) {
                val overlap = (minDist - d) * 0.45f
                val nx = dx / d
                val ny = dy / d
                val eShare = if (e.isBoss) 0.15f else 0.5f
                val oShare = if (other.isBoss) 0.15f else 0.5f
                e.x -= nx * overlap * eShare
                e.y -= ny * overlap * eShare
                other.x += nx * overlap * oShare
                other.y += ny * overlap * oShare
            }
        }
    }

    private fun updateSnakeSegments(e: CreatureEntity) {
        if (e.segments.isEmpty()) return
        val spacing = e.radius * 0.88f
        val coilSpin = e.coilTimer > 0f
        var leadX = e.x
        var leadY = e.y
        for (i in e.segments.indices) {
            val seg = e.segments[i]
            val dx = seg.x - leadX
            val dy = seg.y - leadY
            val d = hypot(dx, dy).coerceAtLeast(0.001f)
            var dirAngle = atan2(dy, dx)
            if (coilSpin) {
                dirAngle += 0.34f
            } else {
                val sway = sin(e.animPhase * 1.15f - i * 0.55f) * 0.045f
                dirAngle += sway
            }
            val targetX = leadX + cos(dirAngle) * spacing
            val targetY = leadY + sin(dirAngle) * spacing
            if (d > spacing * 0.65f || coilSpin) {
                seg.x = targetX
                seg.y = targetY
            }
            leadX = seg.x
            leadY = seg.y
        }
    }

    private fun executePrimary(e: CreatureEntity) {
        e.primaryCooldown = e.primaryMaxCooldown
        e.attackTimer = 0.28f

        when (e.variant.order) {
            CreatureOrder.DRAGON -> {
                e.breathTimer = 0.36f
                if (e.isPlayer) {
                    audio.play(ProceduralAudio.Sfx.FLAME)
                    onHaptic(false)
                }
            }
            CreatureOrder.DINOSAUR -> {
                lungeForward(e, 260f)
                if (e.isPlayer) {
                    audio.play(ProceduralAudio.Sfx.BITE)
                    screenShake = (screenShake + 4.5f).coerceAtMost(14f)
                    onHaptic(true)
                }
                meleeArcHit(e, range = e.radius + 54f, arcCos = 0.25f, dmgMult = 1.2f, bleed = true, knockback = 180f)
                spawnBiteBurst(e, Color(0xFFFFCA68))
            }
            CreatureOrder.SNAKE -> {
                lungeForward(e, 340f)
                if (e.isPlayer) {
                    audio.play(ProceduralAudio.Sfx.VENOM)
                    onHaptic(false)
                }
                meleeArcHit(e, range = e.radius + 62f, arcCos = 0.45f, dmgMult = 1.0f, poison = true, knockback = 95f)
                spawnBiteBurst(e, Color(0xFF9BE15D))
            }
            CreatureOrder.MONITOR -> {
                lungeForward(e, 280f)
                if (e.isPlayer) {
                    audio.play(ProceduralAudio.Sfx.BITE)
                    onHaptic(false)
                }
                meleeArcHit(e, range = e.radius + 52f, arcCos = 0.1f, dmgMult = 1.05f, poison = true, bleed = true, knockback = 135f)
                spawnBiteBurst(e, Color(0xFF4CE0D2))
            }
        }
    }

    private fun executeSpecial(e: CreatureEntity) {
        e.specialCooldown = e.specialMaxCooldown
        when (e.variant.order) {
            CreatureOrder.DRAGON -> {
                // Sky Dive leap over water & cliffs
                e.airborneTimer = 0.62f
                e.dashActive = true
                e.attackTimer = 0.62f
                lungeForward(e, 420f)
                spawnShockwave(e.x, e.y, 70f, e.variant.glowColor.copy(alpha = 0.7f), 8f)
                if (e.isPlayer) {
                    audio.play(ProceduralAudio.Sfx.FLAME)
                    onHaptic(true)
                }
            }
            CreatureOrder.DINOSAUR -> {
                // Primal Roar: seismic ring stun & speed buff
                e.roarBuffTimer = 4.0f
                spawnShockwave(e.x, e.y, 210f, Color(0xFFFFC15A), 16f)
                if (e.isPlayer) {
                    audio.play(ProceduralAudio.Sfx.ROAR)
                    screenShake = (screenShake + 11f).coerceAtMost(18f)
                    onHaptic(true)
                }
                for (other in entities) {
                    if (!other.alive || other.id == e.id) continue
                    val d = hypot(other.x - e.x, other.y - e.y)
                    if (d < 210f + other.radius) {
                        other.stunTimer = if (other.isBoss) 0.9f else 2.2f
                        dealDamage(e, other, e.damage * 0.85f, knockback = 260f)
                    }
                }
            }
            CreatureOrder.SNAKE -> {
                // Coil Crush: rapid 360 constriction storm
                e.coilTimer = 1.15f
                spawnShockwave(e.x, e.y, 120f, Color(0xFF8CFF4D), 12f)
                if (e.isPlayer) {
                    audio.play(ProceduralAudio.Sfx.VENOM)
                    onHaptic(true)
                }
            }
            CreatureOrder.MONITOR -> {
                // Tail Whip: sweeping 360 arc
                e.tailWhipTimer = 0.42f
                spawnShockwave(e.x, e.y, 145f, Color(0xFF4CE0D2), 14f)
                if (e.isPlayer) {
                    audio.play(ProceduralAudio.Sfx.TAIL_WHIP)
                    screenShake = (screenShake + 7f).coerceAtMost(14f)
                    onHaptic(true)
                }
                for (other in entities) {
                    if (!other.alive || other.id == e.id) continue
                    val d = hypot(other.x - e.x, other.y - e.y)
                    if (d < 145f + other.radius) {
                        dealDamage(e, other, e.damage * 1.45f, poison = true, knockback = 330f)
                        other.stunTimer = 0.7f
                    }
                }
            }
        }
    }

    private fun lungeForward(e: CreatureEntity, impulse: Float) {
        e.vx += cos(e.angle) * impulse
        e.vy += sin(e.angle) * impulse
    }

    private fun meleeArcHit(
        attacker: CreatureEntity,
        range: Float,
        arcCos: Float,
        dmgMult: Float,
        burn: Boolean = false,
        poison: Boolean = false,
        bleed: Boolean = false,
        knockback: Float = 120f,
    ) {
        val fx = cos(attacker.angle)
        val fy = sin(attacker.angle)
        for (other in entities) {
            if (!other.alive || other.id == attacker.id || other.airborneTimer > 0f) continue
            val dx = other.x - attacker.x
            val dy = other.y - attacker.y
            val d = hypot(dx, dy)
            if (d > range + other.radius || d < 0.01f) continue
            val dot = (dx / d) * fx + (dy / d) * fy
            if (dot >= arcCos) {
                dealDamage(attacker, other, attacker.damage * dmgMult, burn, poison, bleed, knockback)
            }
        }
    }

    private fun emitFlameCone(e: CreatureEntity, dt: Float) {
        val count = if (e.isPlayer) 4 else 2
        val mouthX = e.x + cos(e.angle) * e.radius * 1.05f
        val mouthY = e.y + sin(e.angle) * e.radius * 1.05f
        repeat(count) {
            val spread = (rng.nextFloat() - 0.5f) * 0.65f
            val a = e.angle + spread
            val spd = 290f + rng.nextFloat() * 130f
            val col = when {
                rng.nextFloat() < 0.35f -> Color(0xFFFFEE58)
                rng.nextFloat() < 0.72f -> e.variant.glowColor
                else -> Color(0xFFE74C3C)
            }
            spawnParticle(mouthX, mouthY, cos(a) * spd, sin(a) * spd, 8f + rng.nextFloat() * 8f, col, 0.34f, glow = true, drag = 0.90f)
        }
        if (rng.nextFloat() < dt * 7f) {
            val sx = e.x + cos(e.angle) * 115f
            val sy = e.y + sin(e.angle) * 115f
            decals += ScorchDecal(sx, sy, 24f + rng.nextFloat() * 12f, Color(0x55120A08))
            if (decals.size > 48) decals.removeAt(0)
        }
        // Flame damage sweep
        val range = e.radius + 135f
        val fx = cos(e.angle)
        val fy = sin(e.angle)
        for (other in entities) {
            if (!other.alive || other.id == e.id || other.airborneTimer > 0f) continue
            val dx = other.x - e.x
            val dy = other.y - e.y
            val d = hypot(dx, dy)
            if (d < range + other.radius && d > 0.01f) {
                val dot = (dx / d) * fx + (dy / d) * fy
                if (dot > 0.65f) {
                    dealDamage(e, other, e.damage * dt * 2.7f, burn = true, knockback = 45f, showText = rng.nextFloat() < dt * 6f)
                }
            }
        }
    }

    private fun tickCoilCrush(e: CreatureEntity, dt: Float) {
        if (rng.nextFloat() < dt * 15f) {
            val a = rng.nextFloat() * 6.28f
            val r = e.radius + 55f
            spawnParticle(e.x + cos(a) * r, e.y + sin(a) * r, -sin(a) * 110f, cos(a) * 110f, 5.5f, Color(0xFF9BE15D), 0.3f, glow = true)
        }
        val radius = e.radius + 95f
        for (other in entities) {
            if (!other.alive || other.id == e.id || other.airborneTimer > 0f) continue
            val d = hypot(other.x - e.x, other.y - e.y)
            if (d < radius + other.radius) {
                // Pull slightly inward & crush
                if (d > 24f) {
                    other.x += (e.x - other.x) * dt * 2.2f
                    other.y += (e.y - other.y) * dt * 2.2f
                }
                dealDamage(e, other, e.damage * dt * 2.9f, poison = true, knockback = 10f, showText = rng.nextFloat() < dt * 5f)
            }
        }
    }

    private fun dealDamage(
        attacker: CreatureEntity,
        target: CreatureEntity,
        rawDamage: Float,
        burn: Boolean = false,
        poison: Boolean = false,
        bleed: Boolean = false,
        knockback: Float = 90f,
        showText: Boolean = true,
    ) {
        if (!target.alive) return
        val dmg = (rawDamage * (1f - target.defense)).coerceAtLeast(1f)
        target.hp -= dmg
        target.hitFlashTimer = 0.14f
        if (burn) target.burnTimer = 2.6f
        if (poison) target.poisonTimer = 3.2f
        if (bleed) target.bleedTimer = 2.5f

        val dx = target.x - attacker.x
        val dy = target.y - attacker.y
        val d = hypot(dx, dy).coerceAtLeast(0.01f)
        val kbFactor = if (target.isBoss) 0.25f else 1f
        target.vx += (dx / d) * knockback * kbFactor
        target.vy += (dy / d) * knockback * kbFactor

        if (showText && (attacker.isPlayer || target.isPlayer)) {
            val txtCol = when {
                target.isPlayer -> Color(0xFFFF6E6E)
                burn -> Color(0xFFFFA726)
                poison -> Color(0xFFA7F063)
                else -> Color(0xFFFFE082)
            }
            floatingTexts += FloatingText(
                x = target.x + (rng.nextFloat() - 0.5f) * 18f,
                y = target.y - target.radius,
                text = "-${dmg.toInt()}",
                color = txtCol,
                isBig = dmg >= 30f,
            )
            if (target.isPlayer && dmg >= 8f) {
                audio.play(ProceduralAudio.Sfx.HURT)
                screenShake = (screenShake + 4f).coerceAtMost(14f)
            }
        }

        repeat(4) {
            val a = rng.nextFloat() * 6.28f
            val s = 60f + rng.nextFloat() * 110f
            spawnParticle(target.x, target.y, cos(a) * s, sin(a) * s, 4f + rng.nextFloat() * 3f, target.variant.glowColor, 0.28f, glow = true)
        }

        if (target.hp <= 0f) {
            handleDeath(target, attacker)
        }
    }

    private fun handleDeath(target: CreatureEntity, killer: CreatureEntity?) {
        if (!target.alive) return
        target.alive = false

        val dropCount = when {
            target.isBoss -> 6
            target.isPrey -> 1
            else -> 2 + target.stage
        }
        repeat(dropCount) {
            val a = rng.nextFloat() * 6.28f
            val r = if (target.isBoss) 38f + rng.nextFloat() * 32f else rng.nextFloat() * 24f
            spawnFood(
                x = target.x + cos(a) * r,
                y = target.y + sin(a) * r,
                value = when {
                    target.isBoss -> 70f
                    target.isPrey -> 22f
                    else -> 36f * target.stage
                },
                heal = if (target.isBoss) 34f else if (target.isPrey) 10f else 18f,
                isApex = target.isBoss || target.stage >= 2,
            )
        }

        repeat(if (target.isBoss) 28 else 10) {
            val a = rng.nextFloat() * 6.28f
            val spd = 70f + rng.nextFloat() * (if (target.isBoss) 240f else 120f)
            spawnParticle(
                target.x, target.y,
                cos(a) * spd, sin(a) * spd,
                if (target.isBoss) 10f else 6f,
                target.variant.glowColor,
                0.65f, glow = true,
            )
        }
        if (target.isBoss) {
            spawnShockwave(target.x, target.y, 260f, Color(0xFFFFD54F), 20f)
        }

        if (target.isPlayer) {
            phase = GamePhase.DEFEATED
            audio.play(ProceduralAudio.Sfx.ROAR)
            onStatsUpdate(score, defeatedBossIds.toSet(), true)
            return
        }

        if (killer?.isPlayer == true) {
            kills++
            val pts = when {
                target.isBoss -> 350
                target.isPrey -> 25
                else -> 90 * target.stage
            }
            score += pts
            if (target.isBoss && target.bossId.isNotEmpty()) {
                defeatedBossIds += target.bossId
                audio.play(ProceduralAudio.Sfx.BOSS_DOWN)
                screenShake = 18f
                onHaptic(true)
                eventBannerText = "${target.displayName} Slain! +$pts"
                eventBannerTimer = 3.2f
                onStatsUpdate(score, defeatedBossIds.toSet(), false)
                if (defeatedBossIds.size >= 4 && !endlessMode) {
                    phase = GamePhase.VICTORY
                    onStatsUpdate(score, defeatedBossIds.toSet(), true)
                }
            } else {
                floatingTexts += FloatingText(
                    x = target.x,
                    y = target.y - target.radius - 10f,
                    text = "+$pts",
                    color = Color(0xFFFFD54F),
                    isBig = !target.isPrey,
                )
            }
        }
    }

    private fun spawnFood(x: Float, y: Float, value: Float, heal: Float, isApex: Boolean) {
        foodDrops += FoodDrop(
            id = nextFoodId++,
            x = x.coerceIn(60f, WORLD_SIZE - 60f),
            y = y.coerceIn(60f, WORLD_SIZE - 60f),
            value = value,
            heal = heal,
            radius = if (isApex) 14f else 10f,
            color = if (isApex) Color(0xFFFFB74D) else Color(0xFFEF5350),
            isApexMeat = isApex,
        )
        if (foodDrops.size > 65) foodDrops.removeAt(0)
    }

    private fun updateFoodDrops(dt: Float) {
        val p = player
        foodDrops.removeAll { drop ->
            drop.age += dt
            if (drop.age >= drop.maxAge) return@removeAll true

            if (p != null && p.alive && phase == GamePhase.PLAYING) {
                val d = hypot(p.x - drop.x, p.y - drop.y)
                // Gentle magnetic pull when close
                if (d < p.radius + 78f && d > 1f) {
                    val pull = 280f * dt
                    drop.x += ((p.x - drop.x) / d) * pull
                    drop.y += ((p.y - drop.y) / d) * pull
                }
                if (d < p.radius + drop.radius + 8f) {
                    p.hp = (p.hp + drop.heal).coerceAtMost(p.maxHp)
                    p.xp += drop.value
                    score += (drop.value * 0.6f).toInt()
                    audio.play(ProceduralAudio.Sfx.EAT)
                    floatingTexts += FloatingText(
                        x = drop.x,
                        y = drop.y - 12f,
                        text = "+${drop.value.toInt()} XP",
                        color = if (drop.isApexMeat) Color(0xFFFFD54F) else Color(0xFF81C784),
                    )
                    checkEvolution(p)
                    return@removeAll true
                }
            }
            false
        }
    }

    private fun checkEvolution(p: CreatureEntity) {
        if (p.stage >= 4) return
        val threshold = xpThreshold(p.stage)
        if (p.xp >= threshold) {
            p.xp -= threshold
            p.stage++
            p.radius *= 1.15f
            p.maxHp *= 1.24f
            p.hp = p.maxHp
            p.damage *= 1.22f
            p.speed *= 1.05f
            p.defense = (p.defense + 0.05f).coerceAtMost(0.58f)
            if (p.variant.order == CreatureOrder.SNAKE) {
                repeat(2) {
                    val tail = p.segments.lastOrNull() ?: Vec2(p.x, p.y)
                    p.segments += Vec2(tail.x, tail.y)
                }
            }
            evolutionBannerStage = p.stage
            evolutionBannerTimer = 2.6f
            spawnShockwave(p.x, p.y, 175f, Color(0xFFFFD54F), 16f)
            audio.play(ProceduralAudio.Sfx.EVOLVE)
            onHaptic(true)
            onStatsUpdate(score, defeatedBossIds.toSet(), false)
        }
    }

    fun xpThreshold(stage: Int): Float = when (stage) {
        1 -> 130f
        2 -> 240f
        3 -> 380f
        else -> 999f
    }

    private fun spawnBiteBurst(e: CreatureEntity, color: Color) {
        val bx = e.x + cos(e.angle) * (e.radius + 16f)
        val by = e.y + sin(e.angle) * (e.radius + 16f)
        spawnShockwave(bx, by, 44f, color, 6f)
        repeat(6) {
            val a = e.angle + (rng.nextFloat() - 0.5f) * 1.4f
            val s = 90f + rng.nextFloat() * 140f
            spawnParticle(bx, by, cos(a) * s, sin(a) * s, 5f, color, 0.25f, glow = true)
        }
    }

    private fun spawnParticle(
        x: Float, y: Float, vx: Float, vy: Float,
        size: Float, color: Color, maxAge: Float,
        glow: Boolean = false, drag: Float = 0.94f,
    ) {
        if (particles.size > 220) particles.removeAt(0)
        particles += Particle(x, y, vx, vy, size, color, 0f, maxAge, glow, drag)
    }

    private fun spawnShockwave(x: Float, y: Float, maxRadius: Float, color: Color, stroke: Float) {
        shockwaves += ShockwaveRing(x, y, 12f, maxRadius, color, 0f, 0.44f, stroke)
    }

    private fun updateEffects(dt: Float) {
        particles.removeAll { pt ->
            pt.age += dt
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            pt.vx *= pt.drag
            pt.vy *= pt.drag
            pt.age >= pt.maxAge
        }
        shockwaves.removeAll { sw ->
            sw.age += dt
            val t = (sw.age / sw.maxAge).coerceIn(0f, 1f)
            sw.radius = 14f + (sw.maxRadius - 14f) * (1f - (1f - t) * (1f - t))
            sw.age >= sw.maxAge
        }
        decals.removeAll { d ->
            d.age += dt
            d.age >= d.maxAge
        }
        floatingTexts.removeAll { ft ->
            ft.age += dt
            ft.y -= 42f * dt
            ft.age >= ft.maxAge
        }
        for (m in world.ambientMotes) {
            m.x += m.vx * dt
            m.y += m.vy * dt
            if (m.x < 0f) m.x += WORLD_SIZE
            if (m.x > WORLD_SIZE) m.x -= WORLD_SIZE
            if (m.y < 0f) m.y += WORLD_SIZE
            if (m.y > WORLD_SIZE) m.y -= WORLD_SIZE
        }
    }

    fun buildHudSnapshot(): GameHudSnapshot {
        val p = player ?: return GameHudSnapshot(phase = phase, variantId = selectedVariant.id, order = selectedVariant.order)
        val biome = WorldGenerator.biomeAt(p.x, p.y)
        val blips = entities.mapNotNull { e ->
            if (!e.alive || e.isPlayer || e.isPrey) return@mapNotNull null
            if (!e.isBoss && hypot(e.x - p.x, e.y - p.y) > 900f) return@mapNotNull null
            MinimapBlip(
                normX = (e.x / WORLD_SIZE).coerceIn(0f, 1f),
                normY = (e.y / WORLD_SIZE).coerceIn(0f, 1f),
                isBoss = e.isBoss,
                isPredator = !e.isPrey,
                color = if (e.isBoss) Color(0xFFFFC857) else e.variant.order.accentColor,
            )
        }
        val nearBoss = entities
            .filter { it.alive && it.isBoss }
            .minByOrNull { hypot(it.x - p.x, it.y - p.y) }
            ?.takeIf { hypot(it.x - p.x, it.y - p.y) < 620f }

        return GameHudSnapshot(
            phase = phase,
            variantId = p.variant.id,
            order = p.variant.order,
            creatureName = p.displayName,
            hp = p.hp,
            maxHp = p.maxHp,
            stamina = p.stamina,
            maxStamina = p.maxStamina,
            stage = p.stage,
            xpProgress = if (p.stage >= 4) 1f else (p.xp / xpThreshold(p.stage)).coerceIn(0f, 1f),
            score = score,
            kills = kills,
            crowns = defeatedBossIds.size,
            defeatedBossIdsThisRun = defeatedBossIds.toSet(),
            currentBiome = biome,
            primaryCdRatio = (p.primaryCooldown / p.primaryMaxCooldown).coerceIn(0f, 1f),
            specialCdRatio = (p.specialCooldown / p.specialMaxCooldown).coerceIn(0f, 1f),
            playerNormX = (p.x / WORLD_SIZE).coerceIn(0f, 1f),
            playerNormY = (p.y / WORLD_SIZE).coerceIn(0f, 1f),
            playerAngle = p.angle,
            blips = blips,
            evolutionBannerStage = evolutionBannerStage,
            eventBannerText = eventBannerText,
            endlessMode = endlessMode,
            nearestBossName = nearBoss?.displayName,
            nearestBossHpRatio = nearBoss?.let { (it.hp / it.maxHp).coerceIn(0f, 1f) },
        )
    }

    private fun isInsideEllipse(px: Float, py: Float, pool: WaterPool): Boolean {
        val dx = px - pool.x
        val dy = py - pool.y
        val c = cos(-pool.rotation)
        val s = sin(-pool.rotation)
        val lx = dx * c - dy * s
        val ly = dx * s + dy * c
        return (lx * lx) / (pool.rx * pool.rx) + (ly * ly) / (pool.ry * pool.ry) <= 1f
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % (2f * PI.toFloat())
        if (diff > PI) diff -= (2f * PI).toFloat()
        if (diff < -PI) diff += (2f * PI).toFloat()
        return a + diff * t
    }
}
