package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BiomeType
import com.example.game.CreatureOrder
import com.example.game.GameHudSnapshot
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BoneParchment
import com.example.ui.theme.BossGold
import com.example.ui.theme.HealthRed
import com.example.ui.theme.MistSage
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.StaminaCyan
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun GameControlsOverlay(
    hud: GameHudSnapshot,
    soundEnabled: Boolean,
    onJoystickChange: (Float, Float) -> Unit,
    onPrimaryAttack: () -> Unit,
    onSpecialAttack: () -> Unit,
    onDashChange: (Boolean) -> Unit,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // TOP HUD BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Left: Vitality, Stamina, Stage & Biome
            Column(
                modifier = Modifier
                    .widthIn(max = 225.dp)
                    .background(Color(0xB8081410), RoundedCornerShape(18.dp))
                    .border(1.dp, hud.currentBiome.borderColor.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Stage XP ring badge
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(Color(0x33FFFFFF), style = Stroke(width = 5f))
                            drawArc(
                                color = AmberGold,
                                startAngle = -90f,
                                sweepAngle = hud.xpProgress * 360f,
                                useCenter = false,
                                style = Stroke(width = 5f, cap = StrokeCap.Round),
                            )
                        }
                        Text(
                            text = "S${hud.stage}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberGold,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = hud.creatureName,
                            style = MaterialTheme.typography.labelLarge,
                            color = BoneParchment,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = hud.currentBiome.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = hud.currentBiome.borderColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // HP Bar
                HudProgressBar(
                    fraction = (hud.hp / hud.maxHp).coerceIn(0f, 1f),
                    fillColor = HealthRed,
                    height = 8.dp,
                )
                // Stamina Bar
                HudProgressBar(
                    fraction = (hud.stamina / hud.maxStamina).coerceIn(0f, 1f),
                    fillColor = StaminaCyan,
                    height = 5.dp,
                )
            }

            // Right: Score + Crowns + Minimap + Pause/Sound
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = Color(0xB8081410),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x55F5B041)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = BossGold, modifier = Modifier.size(16.dp))
                                Text(
                                    text = stringResource(R.string.label_crowns, hud.crowns),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BossGold,
                                )
                            }
                            Text(
                                text = "${hud.score}",
                                style = MaterialTheme.typography.labelLarge,
                                color = BoneParchment,
                            )
                        }
                    }

                    Surface(
                        color = Color(0xB8081410),
                        shape = CircleShape,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x33FFFFFF)),
                    ) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("hud_sound_button"),
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = stringResource(if (soundEnabled) R.string.action_sound_on else R.string.action_sound_off),
                                tint = BoneParchment,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Surface(
                        color = Color(0xB8081410),
                        shape = CircleShape,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x33FFFFFF)),
                    ) {
                        IconButton(
                            onClick = onPause,
                            modifier = Modifier.testTag("hud_pause_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = stringResource(R.string.action_pause),
                                tint = BoneParchment,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Live Radar Minimap
                MinimapRadar(
                    hud = hud,
                    modifier = Modifier.size(92.dp),
                )
            }
        }

        // CENTER BANNERS (Nearby Boss Bar / Evolution / Event Toast)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 104.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(
                visible = hud.nearestBossName != null && hud.nearestBossHpRatio != null,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically(),
            ) {
                hud.nearestBossName?.let { bName ->
                    val ratio = hud.nearestBossHpRatio ?: 0f
                    Column(
                        modifier = Modifier
                            .widthIn(max = 260.dp)
                            .fillMaxWidth()
                            .background(Color(0xD61A110C), RoundedCornerShape(14.dp))
                            .border(1.dp, BossGold.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = BossGold, modifier = Modifier.size(14.dp))
                            Text(bName, style = MaterialTheme.typography.labelLarge, color = BossGold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        HudProgressBar(ratio, BossGold, 7.dp)
                    }
                }
            }

            AnimatedVisibility(
                visible = hud.evolutionBannerStage != null,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically(),
            ) {
                hud.evolutionBannerStage?.let { stage ->
                    Surface(
                        color = Color(0xE834240B),
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, AmberGold),
                    ) {
                        Text(
                            text = stringResource(R.string.label_evolution_up, stage),
                            style = MaterialTheme.typography.titleMedium,
                            color = AmberGold,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = hud.eventBannerText != null && hud.evolutionBannerStage == null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                hud.eventBannerText?.let { msg ->
                    Surface(
                        color = Color(0xC80B1A15),
                        shape = RoundedCornerShape(18.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, hud.currentBiome.borderColor.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelLarge,
                            color = BoneParchment,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // BOTTOM CONTROLS (Left Joystick + Right Action Cluster)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            VirtualJoystick(
                accent = hud.order.accentColor,
                onMove = onJoystickChange,
                modifier = Modifier
                    .size(134.dp)
                    .testTag("virtual_joystick"),
            )

            // Action Buttons Cluster
            Box(modifier = Modifier.size(width = 168.dp, height = 148.dp)) {
                // Dash / Sprint button (top-left of cluster)
                HoldActionButton(
                    icon = Icons.Filled.Speed,
                    label = stringResource(R.string.action_sprint),
                    color = StaminaCyan,
                    buttonSize = 56.dp,
                    onHoldChange = onDashChange,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 6.dp, start = 6.dp)
                        .testTag("dash_button"),
                )

                // Signature Special Ability button (top-right / left-low arc)
                AbilityCircleButton(
                    icon = specialIconFor(hud.order),
                    label = hud.order.specialAbilityName.split(" ").first(),
                    accent = hud.order.accentColor,
                    cooldownRatio = hud.specialCdRatio,
                    buttonSize = 68.dp,
                    onClick = onSpecialAttack,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 2.dp)
                        .testTag("special_attack_button"),
                )

                // Primary Attack button (prominent bottom-right)
                AbilityCircleButton(
                    icon = primaryIconFor(hud.order),
                    label = hud.order.primaryAbilityName.split(" ").first(),
                    accent = AmberGold,
                    cooldownRatio = hud.primaryCdRatio,
                    buttonSize = 82.dp,
                    isPrimary = true,
                    onClick = onPrimaryAttack,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .testTag("primary_attack_button"),
                )
            }
        }
    }
}

@Composable
private fun HudProgressBar(
    fraction: Float,
    fillColor: Color,
    height: Dp,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Color(0x40FFFFFF)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(listOf(fillColor.copy(alpha = 0.85f), fillColor)),
                ),
        )
    }
}

@Composable
private fun MinimapRadar(
    hud: GameHudSnapshot,
    modifier: Modifier = Modifier,
) {
    val cd = stringResource(R.string.cd_minimap)
    Canvas(
        modifier = modifier
            .semantics { contentDescription = cd }
            .clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, Color(0x66F5B041), RoundedCornerShape(16.dp)),
    ) {
        val halfW = size.width / 2f
        val halfH = size.height / 2f
        drawRect(BiomeType.CALDERA.groundColor, Offset.Zero, Size(halfW, halfH))
        drawRect(BiomeType.BADLANDS.groundColor, Offset(halfW, 0f), Size(halfW, halfH))
        drawRect(BiomeType.CANOPY.groundColor, Offset(0f, halfH), Size(halfW, halfH))
        drawRect(BiomeType.LAGOON.groundColor, Offset(halfW, halfH), Size(halfW, halfH))
        drawCircle(Color(0xFF4A6035), size.minDimension * 0.16f, Offset(halfW, halfH))

        // Blips
        hud.blips.forEach { blip ->
            val bx = blip.normX * size.width
            val by = blip.normY * size.height
            if (blip.isBoss) {
                drawCircle(Color(0x55FFC857), 7.5f, Offset(bx, by))
                drawCircle(BossGold, 4.5f, Offset(bx, by))
            } else {
                drawCircle(blip.color.copy(alpha = 0.85f), 2.8f, Offset(bx, by))
            }
        }

        // Player directional arrow
        val px = hud.playerNormX * size.width
        val py = hud.playerNormY * size.height
        rotate(Math.toDegrees(hud.playerAngle.toDouble()).toFloat(), Offset(px, py)) {
            val path = Path().apply {
                moveTo(px + 6.5f, py)
                lineTo(px - 4.5f, py - 4.2f)
                lineTo(px - 2.5f, py)
                lineTo(px - 4.5f, py + 4.2f)
                close()
            }
            drawPath(path, Color.White)
        }
    }
}

@Composable
private fun VirtualJoystick(
    accent: Color,
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                val maxDist = size.width * 0.36f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    val center = Offset(size.width / 2f, size.height / 2f)
                    fun updateFrom(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxDist && dist > 0f) {
                            Offset(delta.x / dist * maxDist, delta.y / dist * maxDist)
                        } else delta
                        knobOffset = clamped
                        onMove(clamped.x / maxDist, clamped.y / maxDist)
                    }
                    updateFrom(down.position)
                    drag(down.id) { change ->
                        change.consume()
                        updateFrom(change.position)
                    }
                    knobOffset = Offset.Zero
                    active = false
                    onMove(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 4f
            drawCircle(Color(0x6606100C), r)
            drawCircle(
                color = if (active) accent.copy(alpha = 0.85f) else Color(0x55F3EFE2),
                radius = r,
                style = Stroke(width = if (active) 4f else 2.5f),
            )
            // Cardinal ticks
            for (i in 0 until 4) {
                val a = i * (Math.PI / 2.0)
                drawLine(
                    color = Color(0x44FFFFFF),
                    start = Offset(center.x + cos(a).toFloat() * (r - 14f), center.y + sin(a).toFloat() * (r - 14f)),
                    end = Offset(center.x + cos(a).toFloat() * (r - 6f), center.y + sin(a).toFloat() * (r - 6f)),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round,
                )
            }
            val kc = center + knobOffset
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = if (active) 0.95f else 0.72f), ObsidianDeep),
                    kc,
                    r * 0.44f,
                ),
                radius = r * 0.36f,
                center = kc,
            )
            drawCircle(
                color = BoneParchment.copy(alpha = 0.85f),
                radius = r * 0.36f,
                center = kc,
                style = Stroke(width = 3f),
            )
        }
    }
}

@Composable
private fun AbilityCircleButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    cooldownRatio: Float,
    buttonSize: Dp,
    isPrimary: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ready = cooldownRatio <= 0.01f
    Box(
        modifier = modifier
            .size(buttonSize)
            .clip(CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onClick()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        if (ready) accent.copy(alpha = if (isPrimary) 0.85f else 0.65f) else Color(0x88101C17),
                        Color(0xD80A1511),
                    ),
                ),
            )
            drawCircle(
                color = if (ready) accent else Color(0x55FFFFFF),
                style = Stroke(width = if (isPrimary) 4.5f else 3.5f),
            )
            if (cooldownRatio > 0.01f) {
                drawArc(
                    color = Color(0xBB000000),
                    startAngle = -90f,
                    sweepAngle = cooldownRatio * 360f,
                    useCenter = true,
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (ready) BoneParchment else MistSage.copy(alpha = 0.55f),
                modifier = Modifier.size(if (isPrimary) 30.dp else 24.dp),
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = if (ready) BoneParchment else MistSage.copy(alpha = 0.5f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HoldActionButton(
    icon: ImageVector,
    label: String,
    color: Color,
    buttonSize: Dp,
    onHoldChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var held by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(buttonSize)
            .clip(CircleShape)
            .background(if (held) color.copy(alpha = 0.72f) else Color(0xB80A1511))
            .border(2.dp, if (held) BoneParchment else color.copy(alpha = 0.7f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    held = true
                    onHoldChange(true)
                    do {
                        val event = awaitPointerEvent()
                    } while (event.changes.any { it.id == down.id && it.pressed })
                    held = false
                    onHoldChange(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = BoneParchment, modifier = Modifier.size(20.dp))
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = BoneParchment,
            )
        }
    }
}

private fun primaryIconFor(order: CreatureOrder): ImageVector = when (order) {
    CreatureOrder.DRAGON -> Icons.Filled.LocalFireDepartment
    CreatureOrder.DINOSAUR -> Icons.Filled.Pets
    CreatureOrder.SNAKE -> Icons.Filled.Bolt
    CreatureOrder.MONITOR -> Icons.Filled.Pets
}

private fun specialIconFor(order: CreatureOrder): ImageVector = when (order) {
    CreatureOrder.DRAGON -> Icons.Filled.Waves
    CreatureOrder.DINOSAUR -> Icons.Filled.Bolt
    CreatureOrder.SNAKE -> Icons.Filled.Waves
    CreatureOrder.MONITOR -> Icons.Filled.Waves
}
