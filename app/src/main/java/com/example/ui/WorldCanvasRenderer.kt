package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.game.BiomeType
import com.example.game.CreatureEntity
import com.example.game.CreatureOrder
import com.example.game.PreyKind
import com.example.game.PropKind
import com.example.game.WORLD_HALF
import com.example.game.WORLD_SIZE
import com.example.game.WaterPool
import com.example.game.WorldProp
import com.example.game.WorldSimulation
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun WorldCanvasRenderer(
    simulation: WorldSimulation,
    frameTick: Long,
    modifier: Modifier = Modifier,
) {
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = android.graphics.Color.WHITE
        }
    }
    val shadowPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = android.graphics.Color.argb(200, 0, 0, 0)
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Reading frameTick forces clean 60fps redraw synced to simulation loop
        val _tick = frameTick
        val t = simulation.worldTime

        val shakeX = if (simulation.screenShake > 0.1f) {
            sin(t * 62f) * simulation.screenShake
        } else 0f
        val shakeY = if (simulation.screenShake > 0.1f) {
            cos(t * 53f) * simulation.screenShake
        } else 0f

        val camX = simulation.cameraX + shakeX
        val camY = simulation.cameraY + shakeY
        val viewLeft = camX - size.width / 2f - 140f
        val viewRight = camX + size.width / 2f + 140f
        val viewTop = camY - size.height / 2f - 140f
        val viewBottom = camY + size.height / 2f + 140f

        withTransform({
            translate(left = size.width / 2f - camX, top = size.height / 2f - camY)
        }) {
            // 1. Rich Multi-Biome Base Terrain
            drawBiomeTerrain(t, viewLeft, viewRight, viewTop, viewBottom)

            // 2. Water & Lava Pools
            for (pool in simulation.world.pools) {
                if (pool.x + pool.rx < viewLeft || pool.x - pool.rx > viewRight ||
                    pool.y + pool.ry < viewTop || pool.y - pool.ry > viewBottom
                ) continue
                drawPool(pool, t)
            }

            // 3. Ground Decals (scorch marks, footprints)
            for (d in simulation.decals) {
                val alpha = (1f - d.age / d.maxAge).coerceIn(0f, 1f)
                drawCircle(d.color.copy(alpha = d.color.alpha * alpha), d.radius, Offset(d.x, d.y))
            }

            // 4. Low Ground Props (bones, ferns, logs, vents, reeds, stepping stones)
            for (prop in simulation.world.props) {
                if (prop.solid) continue
                if (prop.x + prop.radius * 2 < viewLeft || prop.x - prop.radius * 2 > viewRight ||
                    prop.y + prop.radius * 2 < viewTop || prop.y - prop.radius * 2 > viewBottom
                ) continue
                drawProp(prop, t)
            }

            // 5. Food Drops
            for (drop in simulation.foodDrops) {
                if (drop.x < viewLeft || drop.x > viewRight || drop.y < viewTop || drop.y > viewBottom) continue
                val pulse = 1f + sin(t * 5f + drop.id) * 0.12f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(drop.color.copy(alpha = 0.45f), Color.Transparent),
                        Offset(drop.x, drop.y),
                        drop.radius * 2.2f * pulse,
                    ),
                    radius = drop.radius * 2.2f * pulse,
                    center = Offset(drop.x, drop.y),
                )
                drawCircle(Color(0xFF3E1810), drop.radius * 1.05f, Offset(drop.x, drop.y))
                drawCircle(drop.color, drop.radius * 0.85f * pulse, Offset(drop.x, drop.y))
                drawCircle(Color(0xFFFFF3E0), drop.radius * 0.34f, Offset(drop.x - drop.radius * 0.25f, drop.y - drop.radius * 0.25f))
            }

            // 6. Shockwave Rings
            for (sw in simulation.shockwaves) {
                val alpha = (1f - sw.age / sw.maxAge).coerceIn(0f, 1f)
                drawCircle(
                    color = sw.color.copy(alpha = alpha * 0.85f),
                    radius = sw.radius,
                    center = Offset(sw.x, sw.y),
                    style = Stroke(width = sw.strokeWidth * alpha + 1.5f),
                )
            }

            // 7. Ground Entities (sorted so airborne dragons draw on top)
            val visibleEntities = simulation.entities
                .filter {
                    it.alive &&
                        it.x > viewLeft - 120f && it.x < viewRight + 120f &&
                        it.y > viewTop - 120f && it.y < viewBottom + 120f
                }
                .sortedWith(compareBy<CreatureEntity> { it.airborneTimer > 0f }.thenBy { it.isBoss }.thenBy { it.isPlayer })

            for (e in visibleEntities) {
                drawCreature(e, t)
            }

            // 8. Solid Tall Props (rocks, mesas, jungle canopy trees, mangrove roots)
            for (prop in simulation.world.props) {
                if (!prop.solid) continue
                if (prop.x + prop.radius * 2.4f < viewLeft || prop.x - prop.radius * 2.4f > viewRight ||
                    prop.y + prop.radius * 2.4f < viewTop || prop.y - prop.radius * 2.4f > viewBottom
                ) continue
                drawProp(prop, t)
            }

            // 9. World Boundary Rim
            drawRect(
                color = Color(0xFF0A1410),
                topLeft = Offset(-200f, -200f),
                size = Size(WORLD_SIZE + 400f, 200f),
            )
            drawRect(
                color = Color(0xFF0A1410),
                topLeft = Offset(-200f, WORLD_SIZE),
                size = Size(WORLD_SIZE + 400f, 200f),
            )
            drawRect(
                color = Color(0xFF0A1410),
                topLeft = Offset(-200f, 0f),
                size = Size(200f, WORLD_SIZE),
            )
            drawRect(
                color = Color(0xFF0A1410),
                topLeft = Offset(WORLD_SIZE, 0f),
                size = Size(200f, WORLD_SIZE),
            )
            drawRect(
                color = Color(0x99F5B041),
                topLeft = Offset(20f, 20f),
                size = Size(WORLD_SIZE - 40f, WORLD_SIZE - 40f),
                style = Stroke(width = 6f),
            )

            // 10. Particles (flame, venom, dust, sparks)
            for (pt in simulation.particles) {
                if (pt.x < viewLeft || pt.x > viewRight || pt.y < viewTop || pt.y > viewBottom) continue
                val a = (1f - pt.age / pt.maxAge).coerceIn(0f, 1f)
                val r = pt.size * (0.4f + 0.6f * a)
                if (pt.glow) {
                    drawCircle(pt.color.copy(alpha = a * 0.35f), r * 2.1f, Offset(pt.x, pt.y))
                }
                drawCircle(pt.color.copy(alpha = a), r, Offset(pt.x, pt.y))
            }

            // 11. Ambient Biome Motes (embers, fireflies, dust)
            for (m in simulation.world.ambientMotes) {
                if (m.x < viewLeft || m.x > viewRight || m.y < viewTop || m.y > viewBottom) continue
                val twinkle = 0.35f + 0.45f * sin(t * 2.5f + m.phase)
                val col = when (m.biome) {
                    BiomeType.CALDERA -> Color(0xFFFF8F3F)
                    BiomeType.BADLANDS -> Color(0xFFFFD180)
                    BiomeType.CANOPY -> Color(0xFF8CFF82)
                    BiomeType.LAGOON -> Color(0xFF7CF4EB)
                    BiomeType.BASIN -> Color(0xFFFFF199)
                }
                drawCircle(col.copy(alpha = twinkle * 0.4f), m.size * 2.2f, Offset(m.x, m.y))
                drawCircle(col.copy(alpha = twinkle), m.size, Offset(m.x, m.y))
            }

            // 12. Creature Nameplates / Boss Crowns / Health Bars
            for (e in visibleEntities) {
                if (e.isPrey || (e.isPlayer && e.hp >= e.maxHp * 0.99f)) continue
                drawCreatureBar(e, textPaint, shadowPaint)
            }

            // 13. Floating Damage & XP Text
            for (ft in simulation.floatingTexts) {
                val a = (1f - ft.age / ft.maxAge).coerceIn(0f, 1f)
                val px = if (ft.isBig) 32f else 23f
                textPaint.textSize = px
                shadowPaint.textSize = px
                textPaint.color = ft.color.copy(alpha = a).toArgb()
                shadowPaint.color = android.graphics.Color.argb((a * 210).toInt(), 8, 12, 10)
                drawContext.canvas.nativeCanvas.drawText(ft.text, ft.x, ft.y, shadowPaint)
                drawContext.canvas.nativeCanvas.drawText(ft.text, ft.x, ft.y, textPaint)
            }
        }

        // Subtle Atmospheric Sun Vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color(0x52040907)),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = maxOf(size.width, size.height) * 0.72f,
            ),
            size = size,
        )
    }
}

private fun DrawScope.drawBiomeTerrain(
    t: Float,
    viewLeft: Float,
    viewRight: Float,
    viewTop: Float,
    viewBottom: Float,
) {
    // 4 Base Biome Quadrants
    drawRect(BiomeType.CALDERA.groundColor, Offset(0f, 0f), Size(WORLD_HALF, WORLD_HALF))
    drawRect(BiomeType.BADLANDS.groundColor, Offset(WORLD_HALF, 0f), Size(WORLD_HALF, WORLD_HALF))
    drawRect(BiomeType.CANOPY.groundColor, Offset(0f, WORLD_HALF), Size(WORLD_HALF, WORLD_HALF))
    drawRect(BiomeType.LAGOON.groundColor, Offset(WORLD_HALF, WORLD_HALF), Size(WORLD_HALF, WORLD_HALF))

    // Soft blended radial transitions into each quadrant
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF3E221A), Color.Transparent), Offset(720f, 720f), 900f),
        radius = 900f,
        center = Offset(720f, 720f),
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF8C5A30), Color.Transparent), Offset(2480f, 720f), 950f),
        radius = 950f,
        center = Offset(2480f, 720f),
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF234B30), Color.Transparent), Offset(720f, 2480f), 950f),
        radius = 950f,
        center = Offset(720f, 2480f),
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF246669), Color.Transparent), Offset(2480f, 2480f), 950f),
        radius = 950f,
        center = Offset(2480f, 2480f),
    )

    // Central Crossroads Basin sunlit meadow
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFF556E3E), Color(0xFF3E532F), Color.Transparent),
            Offset(WORLD_HALF, WORLD_HALF),
            560f,
        ),
        radius = 560f,
        center = Offset(WORLD_HALF, WORLD_HALF),
    )

    // Subtle procedural ground texture tiles visible in viewport
    val cell = 200f
    val startX = ((viewLeft / cell).toInt() * cell).coerceAtLeast(0f)
    val endX = (viewRight + cell).coerceAtMost(WORLD_SIZE)
    val startY = ((viewTop / cell).toInt() * cell).coerceAtLeast(0f)
    val endY = (viewBottom + cell).coerceAtMost(WORLD_SIZE)

    var gy = startY
    while (gy <= endY) {
        var gx = startX
        while (gx <= endX) {
            val h = ((gx * 37 + gy * 17).toInt() and 0xFF) / 255f
            val ox = gx + (h - 0.5f) * 80f + cell * 0.5f
            val oy = gy + (((h * 7f) % 1f) - 0.5f) * 80f + cell * 0.5f
            val isCaldera = ox < WORLD_HALF - 180f && oy < WORLD_HALF - 180f
            val isBadlands = ox > WORLD_HALF + 180f && oy < WORLD_HALF - 180f
            val isCanopy = ox < WORLD_HALF - 180f && oy > WORLD_HALF + 180f
            val isLagoon = ox > WORLD_HALF + 180f && oy > WORLD_HALF + 180f

            when {
                isCaldera -> {
                    // Glowing basalt crack lines
                    drawCircle(Color(0x220E0806), 34f + h * 26f, Offset(ox, oy))
                    if (h > 0.62f) {
                        val pulse = 0.25f + 0.2f * sin(t * 2.2f + gx * 0.01f)
                        drawLine(
                            color = Color(0xFFFF6D00).copy(alpha = pulse),
                            start = Offset(ox - 24f, oy - 8f),
                            end = Offset(ox + 26f, oy + 12f),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
                isBadlands -> {
                    drawCircle(Color(0x22A86E3B), 38f + h * 28f, Offset(ox, oy))
                    drawCircle(Color(0x1E3D2212), 10f + h * 10f, Offset(ox + 22f, oy - 14f))
                }
                isCanopy -> {
                    drawCircle(Color(0x243E7D44), 40f + h * 28f, Offset(ox, oy))
                    drawCircle(Color(0x220D2215), 24f + h * 14f, Offset(ox - 18f, oy + 20f))
                }
                isLagoon -> {
                    drawCircle(Color(0x2246B0AC), 42f + h * 30f, Offset(ox, oy))
                    drawCircle(Color(0x1FC7B289), 26f + h * 14f, Offset(ox + 16f, oy + 18f))
                }
                else -> {
                    drawCircle(Color(0x1E87A857), 34f + h * 22f, Offset(ox, oy))
                }
            }
            gx += cell
        }
        gy += cell
    }

    // Subtle carved arena rings at each of the 4 Boss domains
    listOf(
        BiomeType.CALDERA to Offset(680f, 680f),
        BiomeType.BADLANDS to Offset(2500f, 680f),
        BiomeType.CANOPY to Offset(680f, 2500f),
        BiomeType.LAGOON to Offset(2500f, 2500f),
    ).forEach { (b, center) ->
        drawCircle(
            color = b.borderColor.copy(alpha = 0.20f + 0.08f * sin(t * 1.8f)),
            radius = 155f,
            center = center,
            style = Stroke(width = 4f),
        )
        drawCircle(
            color = b.borderColor.copy(alpha = 0.08f),
            radius = 115f,
            center = center,
        )
    }
}

private fun DrawScope.drawPool(pool: WaterPool, t: Float) {
    rotate(degrees = Math.toDegrees(pool.rotation.toDouble()).toFloat(), pivot = Offset(pool.x, pool.y)) {
        val topLeft = Offset(pool.x - pool.rx, pool.y - pool.ry)
        val poolSize = Size(pool.rx * 2f, pool.ry * 2f)
        if (pool.isLava) {
            drawOval(Color(0xFF4A180D), Offset(topLeft.x - 10f, topLeft.y - 10f), Size(poolSize.width + 20f, poolSize.height + 20f))
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFCA28), Color(0xFFFF6D00), Color(0xFFBF360C)),
                    Offset(pool.x, pool.y),
                    pool.rx,
                ),
                topLeft = topLeft,
                size = poolSize,
            )
            val pulse = 0.85f + 0.12f * sin(t * 3.1f + pool.x)
            drawOval(
                color = Color(0x55FFF176),
                topLeft = Offset(pool.x - pool.rx * 0.45f * pulse, pool.y - pool.ry * 0.45f * pulse),
                size = Size(pool.rx * 0.9f * pulse, pool.ry * 0.9f * pulse),
            )
        } else {
            // Shallow sand shelf + turquoise deep water + animated ripple ring
            drawOval(Color(0x55D4C08A), Offset(topLeft.x - 12f, topLeft.y - 12f), Size(poolSize.width + 24f, poolSize.height + 24f))
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF1A6D75), Color(0xFF28969C), Color(0xFF53C7C2)),
                    Offset(pool.x, pool.y),
                    pool.rx,
                ),
                topLeft = topLeft,
                size = poolSize,
            )
            val ripple = ((t * 0.45f + pool.x * 0.002f) % 1f)
            drawOval(
                color = Color(0x66E0F7FA).copy(alpha = (1f - ripple) * 0.45f),
                topLeft = Offset(pool.x - pool.rx * ripple * 0.9f, pool.y - pool.ry * ripple * 0.9f),
                size = Size(pool.rx * ripple * 1.8f, pool.ry * ripple * 1.8f),
                style = Stroke(width = 3f),
            )
        }
    }
}

private fun DrawScope.drawProp(prop: WorldProp, t: Float) {
    val sway = sin(t * 1.4f + prop.id) * 0.04f
    withTransform({
        translate(prop.x, prop.y)
        rotate(Math.toDegrees((prop.rotation + if (prop.kind == PropKind.JUNGLE_TREE || prop.kind == PropKind.FERN_CLUSTER) sway else 0f).toDouble()).toFloat(), Offset.Zero)
    }) {
        val r = prop.radius
        when (prop.kind) {
            PropKind.VOLCANIC_ROCK -> {
                drawCircle(Color(0x55000000), r * 1.05f, Offset(6f, 8f))
                val path = Path().apply {
                    moveTo(-r * 0.8f, -r * 0.4f)
                    lineTo(-r * 0.1f, -r * 0.98f)
                    lineTo(r * 0.85f, -r * 0.45f)
                    lineTo(r * 0.7f, r * 0.65f)
                    lineTo(-r * 0.25f, r * 0.9f)
                    lineTo(-r * 0.9f, r * 0.35f)
                    close()
                }
                drawPath(path, Color(0xFF332826))
                drawPath(path, Color(0xFF4F3B36), style = Stroke(width = 3.5f))
                drawCircle(Color(0xFF1E1716), r * 0.42f, Offset(r * 0.12f, r * 0.1f))
            }
            PropKind.LAVA_VENT -> {
                drawCircle(Color(0xFF2D1E1B), r, Offset.Zero)
                val pulse = 0.7f + 0.3f * sin(t * 4f + prop.id)
                drawCircle(Color(0xFFFF6D00).copy(alpha = 0.35f * pulse), r * 1.4f, Offset.Zero)
                drawCircle(Color(0xFFFF9100), r * 0.55f * pulse, Offset.Zero)
                drawCircle(Color(0xFFFFEA00), r * 0.28f * pulse, Offset.Zero)
            }
            PropKind.SANDSTONE_MESA -> {
                drawCircle(Color(0x44000000), r * 1.08f, Offset(8f, 10f))
                drawRoundRect(Color(0xFF7D4927), Offset(-r, -r * 0.82f), Size(r * 2f, r * 1.64f), CornerRadius(r * 0.45f, r * 0.45f))
                drawRoundRect(Color(0xFFA66639), Offset(-r * 0.76f, -r * 0.6f), Size(r * 1.52f, r * 1.2f), CornerRadius(r * 0.35f, r * 0.35f))
                drawRoundRect(Color(0xFFC78852), Offset(-r * 0.48f, -r * 0.36f), Size(r * 0.96f, r * 0.72f), CornerRadius(r * 0.25f, r * 0.25f))
            }
            PropKind.FOSSIL_RIBS -> {
                for (i in -2..2) {
                    val ox = i * r * 0.28f
                    drawLine(
                        color = Color(0xFFDCCEB2),
                        start = Offset(ox, -r * 0.45f),
                        end = Offset(ox + 3f, r * 0.45f),
                        strokeWidth = 5.5f,
                        cap = StrokeCap.Round,
                    )
                }
                drawLine(
                    color = Color(0xFFEAE0CA),
                    start = Offset(-r * 0.75f, 0f),
                    end = Offset(r * 0.75f, 0f),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round,
                )
            }
            PropKind.JUNGLE_TREE -> {
                drawCircle(Color(0x55000000), r * 1.28f, Offset(9f, 11f))
                for (i in 0 until 6) {
                    val a = i * 1.047f
                    drawCircle(Color(0xFF1A4F2C), r * 0.72f, Offset(cos(a) * r * 0.5f, sin(a) * r * 0.5f))
                }
                drawCircle(Color(0xFF28733D), r * 0.85f, Offset.Zero)
                drawCircle(Color(0xFF47A353), r * 0.48f, Offset(-r * 0.16f, -r * 0.18f))
            }
            PropKind.FERN_CLUSTER, PropKind.BUSH -> {
                val leafCol = if (prop.biome == BiomeType.BADLANDS) Color(0xFF6B7334) else Color(0xFF2D7A43)
                val hiCol = if (prop.biome == BiomeType.BADLANDS) Color(0xFF939B4D) else Color(0xFF4FB065)
                for (i in 0 until 5) {
                    val a = i * 1.256f
                    drawLine(leafCol, Offset.Zero, Offset(cos(a) * r, sin(a) * r), strokeWidth = 10f, cap = StrokeCap.Round)
                    drawLine(hiCol, Offset.Zero, Offset(cos(a) * r * 0.7f, sin(a) * r * 0.7f), strokeWidth = 5f, cap = StrokeCap.Round)
                }
            }
            PropKind.MOSSY_LOG -> {
                drawRoundRect(Color(0xFF3E2B1E), Offset(-r, -r * 0.34f), Size(r * 2f, r * 0.68f), CornerRadius(10f, 10f))
                drawCircle(Color(0xFF429651), r * 0.32f, Offset(-r * 0.3f, -r * 0.15f))
                drawCircle(Color(0xFF429651), r * 0.25f, Offset(r * 0.4f, r * 0.1f))
            }
            PropKind.MANGROVE_ROOT -> {
                drawCircle(Color(0x44000000), r * 1.05f, Offset(6f, 8f))
                for (i in 0 until 5) {
                    val a = i * 1.256f
                    drawLine(Color(0xFF5A4332), Offset.Zero, Offset(cos(a) * r, sin(a) * r), strokeWidth = 9f, cap = StrokeCap.Round)
                }
                drawCircle(Color(0xFF2D6E48), r * 0.66f, Offset.Zero)
                drawCircle(Color(0xFF4BA86B), r * 0.34f, Offset(-r * 0.15f, -r * 0.15f))
            }
            PropKind.REED_PATCH -> {
                for (i in 0 until 6) {
                    val a = i * 1.05f
                    val bx = cos(a) * r * 0.55f
                    val by = sin(a) * r * 0.55f
                    drawCircle(Color(0xFF5CA36E), 5f, Offset(bx, by))
                    drawLine(Color(0xFF81C784), Offset(bx, by), Offset(bx * 1.4f, by * 1.4f), strokeWidth = 3f, cap = StrokeCap.Round)
                }
            }
            PropKind.STEPPING_STONE -> {
                drawCircle(Color(0xFF6B7069), r * 0.85f, Offset.Zero)
                drawCircle(Color(0xFF8D948A), r * 0.58f, Offset(-r * 0.12f, -r * 0.12f))
            }
        }
    }
}

private fun DrawScope.drawCreature(e: CreatureEntity, t: Float) {
    if (e.isPrey) {
        drawPrey(e, t)
        return
    }
    // Snakes draw their full IK segmented spine in world coordinates first!
    if (e.variant.order == CreatureOrder.SNAKE) {
        drawSnake(e, t)
        return
    }

    val isSoaring = e.airborneTimer > 0f
    val airLift = if (isSoaring) sin((e.airborneTimer / 0.62f) * Math.PI.toFloat()) * 1f else 0f
    val scale = 1f + airLift * 0.42f
    val shadowOffset = 8f + airLift * 28f

    // Player subtle locator halo under feet
    if (e.isPlayer) {
        drawCircle(
            color = e.variant.glowColor.copy(alpha = 0.24f + 0.08f * sin(t * 4f)),
            radius = e.radius * 1.45f,
            center = Offset(e.x, e.y),
            style = Stroke(width = 3.5f),
        )
    }
    // Boss menacing aura ring
    if (e.isBoss) {
        drawCircle(
            color = Color(0xFFFFC857).copy(alpha = 0.30f + 0.15f * sin(t * 5f)),
            radius = e.radius * 1.55f,
            center = Offset(e.x, e.y),
            style = Stroke(width = 5f),
        )
    }

    // Ground shadow
    drawCircle(
        color = Color(0x4D000000),
        radius = e.radius * (if (e.variant.order == CreatureOrder.DRAGON) 1.35f else 0.95f),
        center = Offset(e.x + shadowOffset, e.y + shadowOffset * 1.1f),
    )

    withTransform({
        translate(e.x, e.y - airLift * 24f)
        scale(scale, scale, Offset.Zero)
        rotate(Math.toDegrees(e.angle.toDouble()).toFloat(), Offset.Zero)
    }) {
        when (e.variant.order) {
            CreatureOrder.DRAGON -> drawDragonBody(e, t)
            CreatureOrder.DINOSAUR -> drawDinosaurBody(e, t)
            CreatureOrder.MONITOR -> drawMonitorBody(e, t)
            CreatureOrder.SNAKE -> Unit
        }
    }

    // Stun stars indicator
    if (e.stunTimer > 0f) {
        for (i in 0 until 3) {
            val a = t * 5f + i * 2.09f
            drawCircle(
                Color(0xFFFFEE58),
                5f,
                Offset(e.x + cos(a) * e.radius * 0.85f, e.y - e.radius + sin(a) * 8f),
            )
        }
    }
}

private fun DrawScope.drawDragonBody(e: CreatureEntity, t: Float) {
    val r = e.radius
    val v = e.variant
    val primary = if (e.hitFlashTimer > 0f) Color.White else v.primaryColor
    val secondary = if (e.hitFlashTimer > 0f) Color(0xFFFFE0B2) else v.secondaryColor
    val wingFlap = sin(e.animPhase * 1.65f + (if (e.airborneTimer > 0f) t * 14f else 0f)) * 0.28f
    val tailSway = sin(e.animPhase * 1.3f) * r * 0.45f

    // Whipping spade tail
    val tailPath = Path().apply {
        moveTo(-r * 0.55f, 0f)
        quadraticTo(-r * 1.35f, tailSway * 0.6f, -r * 2.1f, tailSway)
    }
    drawPath(tailPath, secondary, style = Stroke(width = r * 0.34f, cap = StrokeCap.Round))
    drawPath(tailPath, primary, style = Stroke(width = r * 0.20f, cap = StrokeCap.Round))
    drawCircle(v.glowColor, r * 0.22f, Offset(-r * 2.12f, tailSway))

    // Left & Right sweeping veined wings
    for (side in listOf(-1f, 1f)) {
        val wingTipX = -r * (0.25f + wingFlap * 0.6f)
        val wingTipY = side * r * (2.25f - wingFlap * 0.85f)
        val wingMidX = r * 0.42f
        val wingMidY = side * r * (1.28f - wingFlap * 0.35f)
        val wingPath = Path().apply {
            moveTo(r * 0.15f, side * r * 0.25f)
            lineTo(wingMidX, wingMidY)
            lineTo(wingTipX, wingTipY)
            quadraticTo(-r * 0.65f, side * r * 1.55f, -r * 0.48f, side * r * 0.65f)
            quadraticTo(-r * 0.52f, side * r * 0.35f, -r * 0.45f, side * r * 0.18f)
            close()
        }
        drawPath(wingPath, secondary.copy(alpha = 0.94f))
        drawPath(wingPath, primary, style = Stroke(width = r * 0.11f, join = StrokeJoin.Round))
        // Glowing wing veins
        drawLine(v.glowColor.copy(alpha = 0.65f), Offset(wingMidX, wingMidY), Offset(-r * 0.5f, side * r * 1.2f), strokeWidth = 2.5f)
        drawLine(v.glowColor.copy(alpha = 0.65f), Offset(wingMidX, wingMidY), Offset(-r * 0.46f, side * r * 0.58f), strokeWidth = 2.5f)
    }

    // Muscular armored torso
    drawOval(secondary, Offset(-r * 0.95f, -r * 0.56f), Size(r * 1.9f, r * 1.12f))
    drawOval(primary, Offset(-r * 0.82f, -r * 0.44f), Size(r * 1.64f, r * 0.88f))
    // Glowing dorsal crest ridge
    for (i in 0..3) {
        val sx = -r * 0.5f + i * r * 0.34f
        drawCircle(if (e.breathTimer > 0f) Color(0xFFFFEE58) else v.glowColor, r * 0.13f, Offset(sx, 0f))
    }

    // Head, Horns & Snout
    val headOffset = if (e.attackTimer > 0f) r * 0.25f else 0f
    // Swept-back horns
    for (side in listOf(-1f, 1f)) {
        drawLine(
            v.bellyColor,
            Offset(r * 0.72f + headOffset, side * r * 0.25f),
            Offset(r * 0.12f + headOffset, side * r * 0.62f),
            strokeWidth = r * 0.14f,
            cap = StrokeCap.Round,
        )
    }
    drawOval(primary, Offset(r * 0.52f + headOffset, -r * 0.34f), Size(r * 0.92f, r * 0.68f))
    drawOval(secondary, Offset(r * 0.96f + headOffset, -r * 0.22f), Size(r * 0.56f, r * 0.44f))
    // Glowing fierce eyes
    drawCircle(v.eyeColor, r * 0.11f, Offset(r * 0.98f + headOffset, -r * 0.18f))
    drawCircle(v.eyeColor, r * 0.11f, Offset(r * 0.98f + headOffset, r * 0.18f))
    if (e.breathTimer > 0f) {
        drawCircle(Color(0xFFFFEA00), r * 0.22f, Offset(r * 1.48f + headOffset, 0f))
    }
}

private fun DrawScope.drawDinosaurBody(e: CreatureEntity, t: Float) {
    val r = e.radius
    val v = e.variant
    val primary = if (e.hitFlashTimer > 0f) Color.White else v.primaryColor
    val secondary = if (e.hitFlashTimer > 0f) Color(0xFFFFE0B2) else v.secondaryColor
    val stride = sin(e.animPhase * 1.4f) * r * 0.34f
    val tailSway = sin(e.animPhase * 1.15f) * r * 0.42f

    // Powerful counterbalancing striped tail
    val tailPath = Path().apply {
        moveTo(-r * 0.5f, 0f)
        quadraticTo(-r * 1.3f, tailSway * 0.5f, -r * 2.15f, tailSway)
    }
    drawPath(tailPath, secondary, style = Stroke(width = r * 0.54f, cap = StrokeCap.Round))
    drawPath(tailPath, primary, style = Stroke(width = r * 0.34f, cap = StrokeCap.Round))

    // Alternating stomping hind legs
    drawOval(secondary, Offset(-r * 0.35f + stride, -r * 0.85f), Size(r * 0.68f, r * 0.38f))
    drawOval(secondary, Offset(-r * 0.35f - stride, r * 0.47f), Size(r * 0.68f, r * 0.38f))

    // Muscular theropod torso
    drawOval(secondary, Offset(-r * 0.95f, -r * 0.64f), Size(r * 1.85f, r * 1.28f))
    drawOval(primary, Offset(-r * 0.82f, -r * 0.52f), Size(r * 1.58f, r * 1.04f))

    // Optional Spinosaur dorsal sail!
    if (v.hasSail) {
        drawRoundRect(
            color = v.glowColor,
            topLeft = Offset(-r * 0.62f, -r * 0.14f),
            size = Size(r * 1.25f, r * 0.28f),
            cornerRadius = CornerRadius(8f, 8f),
        )
        for (i in 0..4) {
            val sx = -r * 0.48f + i * r * 0.24f
            drawLine(secondary, Offset(sx, -r * 0.12f), Offset(sx, r * 0.12f), strokeWidth = 3f)
        }
    } else if (v.isRaptor) {
        // Feathered head/back crest
        for (i in 0..3) {
            val sx = -r * 0.45f + i * r * 0.28f
            drawLine(v.glowColor, Offset(sx, 0f), Offset(sx - r * 0.22f, 0f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
        }
    } else {
        // Rex dorsal tiger stripes
        for (i in -2..2) {
            drawLine(
                secondary.copy(alpha = 0.72f),
                Offset(i * r * 0.26f, -r * 0.46f),
                Offset(i * r * 0.26f, r * 0.46f),
                strokeWidth = r * 0.10f,
                cap = StrokeCap.Round,
            )
        }
    }

    // Huge lunging skull & jaws
    val lunge = if (e.attackTimer > 0f) r * 0.36f else 0f
    val jawOpen = if (e.attackTimer > 0f) r * 0.16f else 0f
    drawRoundRect(primary, Offset(r * 0.42f + lunge, -r * 0.40f), Size(r * 1.18f, r * 0.80f), CornerRadius(r * 0.28f, r * 0.28f))
    if (jawOpen > 0f) {
        // Serrated fangs flash during bite!
        drawOval(Color(0xFF6B1E1E), Offset(r * 1.15f + lunge, -r * 0.26f - jawOpen * 0.4f), Size(r * 0.48f, r * 0.52f + jawOpen * 0.8f))
        drawCircle(Color.White, r * 0.08f, Offset(r * 1.48f + lunge, -r * 0.20f))
        drawCircle(Color.White, r * 0.08f, Offset(r * 1.48f + lunge, r * 0.20f))
    }
    // Snout nostrils & fierce yellow eyes
    drawCircle(v.eyeColor, r * 0.12f, Offset(r * 0.90f + lunge, -r * 0.24f))
    drawCircle(v.eyeColor, r * 0.12f, Offset(r * 0.90f + lunge, r * 0.24f))
    drawCircle(Color.Black, r * 0.055f, Offset(r * 0.93f + lunge, -r * 0.24f))
    drawCircle(Color.Black, r * 0.055f, Offset(r * 0.93f + lunge, r * 0.24f))
    if (e.roarBuffTimer > 0f) {
        drawCircle(v.glowColor.copy(alpha = 0.28f), r * 1.25f, Offset.Zero, style = Stroke(width = 4f))
    }
}

private fun DrawScope.drawMonitorBody(e: CreatureEntity, t: Float) {
    val r = e.radius
    val v = e.variant
    val primary = if (e.hitFlashTimer > 0f) Color.White else v.primaryColor
    val secondary = if (e.hitFlashTimer > 0f) Color(0xFFD7F9F5) else v.secondaryColor
    val legSwing = sin(e.animPhase * 1.55f) * r * 0.36f
    val whipBoost = if (e.tailWhipTimer > 0f) sin(t * 36f) * r * 1.25f else 0f
    val tailSway = sin(e.animPhase * 1.25f) * r * 0.55f + whipBoost

    // Heavy banded muscular tail
    val tailPath = Path().apply {
        moveTo(-r * 0.65f, 0f)
        quadraticTo(-r * 1.45f, tailSway * 0.6f, -r * 2.25f, tailSway)
    }
    drawPath(tailPath, secondary, style = Stroke(width = r * 0.44f, cap = StrokeCap.Round))
    drawPath(tailPath, if (e.tailWhipTimer > 0f) v.glowColor else primary, style = Stroke(width = r * 0.28f, cap = StrokeCap.Round))

    // 4 alternating clawed sprawling legs
    val legs = listOf(
        Offset(r * 0.38f + legSwing, -r * 0.88f),
        Offset(r * 0.38f - legSwing, r * 0.88f),
        Offset(-r * 0.48f - legSwing, -r * 0.84f),
        Offset(-r * 0.48f + legSwing, r * 0.84f),
    )
    legs.forEach { foot ->
        val hip = Offset(if (foot.x > 0) r * 0.28f else -r * 0.36f, if (foot.y > 0) r * 0.38f else -r * 0.38f)
        drawLine(secondary, hip, foot, strokeWidth = r * 0.28f, cap = StrokeCap.Round)
        drawLine(primary, hip, foot, strokeWidth = r * 0.16f, cap = StrokeCap.Round)
        drawCircle(v.bellyColor, r * 0.11f, foot)
    }

    // Broad armored torso
    drawOval(secondary, Offset(-r * 0.92f, -r * 0.56f), Size(r * 1.84f, r * 1.12f))
    drawOval(primary, Offset(-r * 0.80f, -r * 0.45f), Size(r * 1.60f, r * 0.90f))
    // Dappled ochre/teal scale bands across back
    for (i in -2..2) {
        drawOval(
            v.bellyColor.copy(alpha = 0.42f),
            Offset(i * r * 0.28f - r * 0.1f, -r * 0.32f),
            Size(r * 0.20f, r * 0.64f),
        )
    }

    // Sleek armored lizard head + flicking forked tongue
    val lunge = if (e.attackTimer > 0f) r * 0.26f else 0f
    if (sin(t * 7f + e.id) > 0.35f || e.attackTimer > 0f) {
        val tx = r * 1.50f + lunge
        drawLine(Color(0xFFE91E63), Offset(tx - r * 0.1f, 0f), Offset(tx + r * 0.36f, 0f), strokeWidth = 3f)
        drawLine(Color(0xFFE91E63), Offset(tx + r * 0.36f, 0f), Offset(tx + r * 0.50f, -r * 0.11f), strokeWidth = 2.4f)
        drawLine(Color(0xFFE91E63), Offset(tx + r * 0.36f, 0f), Offset(tx + r * 0.50f, r * 0.11f), strokeWidth = 2.4f)
    }
    drawOval(secondary, Offset(r * 0.52f + lunge, -r * 0.34f), Size(r * 0.98f, r * 0.68f))
    drawOval(primary, Offset(r * 0.58f + lunge, -r * 0.27f), Size(r * 0.86f, r * 0.54f))
    drawCircle(v.eyeColor, r * 0.095f, Offset(r * 0.95f + lunge, -r * 0.19f))
    drawCircle(v.eyeColor, r * 0.095f, Offset(r * 0.95f + lunge, r * 0.19f))
}

private fun DrawScope.drawSnake(e: CreatureEntity, t: Float) {
    val v = e.variant
    val primary = if (e.hitFlashTimer > 0f) Color.White else v.primaryColor
    val secondary = if (e.hitFlashTimer > 0f) Color(0xFFD9FFD2) else v.secondaryColor
    val total = e.segments.size

    if (e.isPlayer) {
        drawCircle(v.glowColor.copy(alpha = 0.24f), e.radius * 1.4f, Offset(e.x, e.y), style = Stroke(width = 3f))
    }
    if (e.coilTimer > 0f) {
        drawCircle(v.glowColor.copy(alpha = 0.35f), e.radius * 3.8f, Offset(e.x, e.y), style = Stroke(width = 5f))
    }

    // Draw trailing IK body from tail tip up toward neck
    for (i in total - 1 downTo 0) {
        val seg = e.segments[i]
        val frac = i.toFloat() / total.coerceAtLeast(1)
        val segR = e.radius * (1.05f - frac * 0.72f)
        drawCircle(Color(0x40000000), segR * 1.05f, Offset(seg.x + 5f, seg.y + 6f))
        drawCircle(secondary, segR * 1.06f, Offset(seg.x, seg.y))
        drawCircle(primary, segR * 0.86f, Offset(seg.x, seg.y))
        // Characteristic diamond/saddle scale pattern on every other segment
        if (i % 2 == 0) {
            drawCircle(v.bellyColor.copy(alpha = 0.55f), segR * 0.42f, Offset(seg.x, seg.y))
        }
    }

    // Head (+ optional King Cobra hood!)
    withTransform({
        translate(e.x, e.y)
        rotate(Math.toDegrees(e.angle.toDouble()).toFloat(), Offset.Zero)
    }) {
        val r = e.radius
        val lunge = if (e.attackTimer > 0f) r * 0.35f else 0f
        if (v.hasHood || e.coilTimer > 0f) {
            val hoodSpread = if (e.coilTimer > 0f || e.attackTimer > 0f) 1.38f else 1.15f
            drawOval(
                secondary,
                Offset(-r * 0.95f, -r * 0.98f * hoodSpread),
                Size(r * 1.65f, r * 1.96f * hoodSpread),
            )
            drawOval(
                v.bellyColor.copy(alpha = 0.6f),
                Offset(-r * 0.72f, -r * 0.68f * hoodSpread),
                Size(r * 1.18f, r * 1.36f * hoodSpread),
            )
        }
        // Flicking forked crimson tongue
        if (sin(t * 8f + e.id) > 0.25f || e.attackTimer > 0f) {
            drawLine(Color(0xFFFF1744), Offset(r * 0.85f + lunge, 0f), Offset(r * 1.72f + lunge, 0f), strokeWidth = 3f)
            drawLine(Color(0xFFFF1744), Offset(r * 1.72f + lunge, 0f), Offset(r * 1.92f + lunge, -r * 0.18f), strokeWidth = 2.4f)
            drawLine(Color(0xFFFF1744), Offset(r * 1.72f + lunge, 0f), Offset(r * 1.92f + lunge, r * 0.18f), strokeWidth = 2.4f)
        }
        // Spade viper skull
        val headPath = Path().apply {
            moveTo(r * 1.25f + lunge, 0f)
            lineTo(r * 0.2f + lunge, -r * 0.88f)
            lineTo(-r * 0.68f + lunge, -r * 0.56f)
            lineTo(-r * 0.68f + lunge, r * 0.56f)
            lineTo(r * 0.2f + lunge, r * 0.88f)
            close()
        }
        drawPath(headPath, secondary)
        drawPath(headPath, primary, style = Stroke(width = 3f, join = StrokeJoin.Round))
        drawOval(primary, Offset(-r * 0.45f + lunge, -r * 0.58f), Size(r * 1.38f, r * 1.16f))
        // Glowing slit viper eyes
        drawCircle(v.eyeColor, r * 0.19f, Offset(r * 0.45f + lunge, -r * 0.36f))
        drawCircle(v.eyeColor, r * 0.19f, Offset(r * 0.45f + lunge, r * 0.36f))
        drawLine(Color.Black, Offset(r * 0.45f + lunge, -r * 0.48f), Offset(r * 0.45f + lunge, -r * 0.24f), strokeWidth = 2.6f)
        drawLine(Color.Black, Offset(r * 0.45f + lunge, r * 0.24f), Offset(r * 0.45f + lunge, r * 0.48f), strokeWidth = 2.6f)
    }
}

private fun DrawScope.drawPrey(e: CreatureEntity, t: Float) {
    val r = e.radius
    val bob = sin(t * 7f + e.id) * 1.5f
    drawCircle(Color(0x38000000), r * 0.9f, Offset(e.x + 3f, e.y + 4f))
    withTransform({
        translate(e.x, e.y + bob)
        rotate(Math.toDegrees(e.angle.toDouble()).toFloat(), Offset.Zero)
    }) {
        when (e.preyKind) {
            PreyKind.BEETLE -> {
                drawOval(e.variant.secondaryColor, Offset(-r, -r * 0.72f), Size(r * 2f, r * 1.44f))
                drawOval(e.variant.primaryColor, Offset(-r * 0.8f, -r * 0.56f), Size(r * 1.5f, r * 1.12f))
                drawCircle(Color(0xFFFFEA00), r * 0.2f, Offset(r * 0.6f, -r * 0.25f))
                drawCircle(Color(0xFFFFEA00), r * 0.2f, Offset(r * 0.6f, r * 0.25f))
            }
            PreyKind.FROG -> {
                drawCircle(e.variant.secondaryColor, r * 0.82f, Offset.Zero)
                drawCircle(e.variant.primaryColor, r * 0.68f, Offset.Zero)
                drawCircle(Color.White, r * 0.22f, Offset(r * 0.45f, -r * 0.35f))
                drawCircle(Color.White, r * 0.22f, Offset(r * 0.45f, r * 0.35f))
            }
            PreyKind.CRAB -> {
                drawOval(e.variant.primaryColor, Offset(-r * 0.7f, -r * 0.9f), Size(r * 1.4f, r * 1.8f))
                drawCircle(Color(0xFF80DEEA), r * 0.32f, Offset(r * 0.85f, -r * 0.55f))
                drawCircle(Color(0xFF80DEEA), r * 0.32f, Offset(r * 0.85f, r * 0.55f))
            }
            PreyKind.GECKO, null -> {
                drawLine(e.variant.primaryColor, Offset(-r * 0.5f, 0f), Offset(-r * 1.6f, sin(t * 9f) * 5f), strokeWidth = r * 0.32f, cap = StrokeCap.Round)
                drawOval(e.variant.primaryColor, Offset(-r * 0.8f, -r * 0.46f), Size(r * 1.8f, r * 0.92f))
                drawCircle(Color.Black, r * 0.14f, Offset(r * 0.65f, -r * 0.22f))
                drawCircle(Color.Black, r * 0.14f, Offset(r * 0.65f, r * 0.22f))
            }
        }
    }
}

private fun DrawScope.drawCreatureBar(e: CreatureEntity, textPaint: Paint, shadowPaint: Paint) {
    val barW = if (e.isBoss) 96f else 54f
    val barH = if (e.isBoss) 10f else 6f
    val bx = e.x - barW / 2f
    val by = e.y - e.radius - (if (e.isBoss) 34f else 22f)
    val ratio = (e.hp / e.maxHp).coerceIn(0f, 1f)

    drawRoundRect(Color(0xCC0A120E), Offset(bx - 2f, by - 2f), Size(barW + 4f, barH + 4f), CornerRadius(6f, 6f))
    val fillCol = when {
        e.isPlayer -> Color(0xFF66BB6A)
        e.isBoss -> Color(0xFFFFC857)
        else -> Color(0xFFEF5350)
    }
    drawRoundRect(fillCol, Offset(bx, by), Size(barW * ratio, barH), CornerRadius(5f, 5f))

    if (e.isBoss) {
        val label = "★ ${e.displayName}"
        textPaint.textSize = 22f
        shadowPaint.textSize = 22f
        textPaint.color = android.graphics.Color.rgb(255, 213, 79)
        shadowPaint.color = android.graphics.Color.argb(230, 12, 10, 8)
        drawContext.canvas.nativeCanvas.drawText(label, e.x, by - 10f, shadowPaint)
        drawContext.canvas.nativeCanvas.drawText(label, e.x, by - 10f, textPaint)
    }
}
