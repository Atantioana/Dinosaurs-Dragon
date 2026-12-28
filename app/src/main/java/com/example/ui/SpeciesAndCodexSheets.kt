package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.CreatureCatalog
import com.example.game.CreatureOrder
import com.example.game.SpeciesVariant
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BoneParchment
import com.example.ui.theme.BossGold
import com.example.ui.theme.MistSage
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeciesPickerSheet(
    selectedOrder: CreatureOrder,
    selectedVariant: SpeciesVariant,
    onSelectOrder: (CreatureOrder) -> Unit,
    onSelectVariant: (SpeciesVariant) -> Unit,
    onStartHunt: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = BoneParchment,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.label_choose_lineage), style = MaterialTheme.typography.headlineMedium, color = AmberGold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close), tint = MistSage)
                }
            }

            // Order Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CreatureOrder.entries.forEach { order ->
                    val active = order == selectedOrder
                    Surface(
                        onClick = { onSelectOrder(order) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) order.accentColor.copy(alpha = 0.24f) else ObsidianSurfaceHigh,
                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) order.accentColor else Color(0x33FFFFFF)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sheet_order_${order.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = order.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) BoneParchment else MistSage,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Hero Preview Card with stats
            val previewPainter = if (LocalInspectionMode.current) painterResource(selectedOrder.portraitRes) else null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurfaceHigh, RoundedCornerShape(20.dp))
                    .border(1.dp, selectedOrder.accentColor.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = selectedOrder.portraitRes,
                    contentDescription = stringResource(R.string.cd_player_species, selectedVariant.name),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(104.dp)
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(selectedVariant.name, style = MaterialTheme.typography.titleLarge, color = BoneParchment)
                    Text(selectedVariant.tagline, style = MaterialTheme.typography.bodyMedium, color = MistSage)
                    Spacer(modifier = Modifier.height(2.dp))
                    StatRow(stringResource(R.string.label_stat_might), selectedVariant.mightRating, Color(0xFFE75A3C))
                    StatRow(stringResource(R.string.label_stat_speed), selectedVariant.speedRating, Color(0xFF4DD0E1))
                    StatRow(stringResource(R.string.label_stat_armor), selectedVariant.armorRating, AmberGold)
                }
            }

            // 3 Selectable Morph Variants
            Text(stringResource(R.string.label_choose_variant), style = MaterialTheme.typography.titleMedium, color = AmberGold)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CreatureCatalog.byOrder(selectedOrder).forEach { v ->
                    val chosen = v.id == selectedVariant.id
                    Surface(
                        onClick = { onSelectVariant(v) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (chosen) v.glowColor.copy(alpha = 0.16f) else ObsidianSurfaceHigh,
                        border = BorderStroke(if (chosen) 1.5.dp else 1.dp, if (chosen) v.glowColor else Color(0x28FFFFFF)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("variant_row_${v.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Brush.radialGradient(listOf(v.glowColor, v.primaryColor)))
                                    .border(1.5.dp, BoneParchment.copy(alpha = 0.6f), CircleShape),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.name, style = MaterialTheme.typography.titleMedium, color = BoneParchment)
                                Text(v.tagline, style = MaterialTheme.typography.bodyMedium, color = MistSage)
                            }
                            if (chosen) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = v.glowColor)
                            }
                        }
                    }
                }
            }

            // Signature Abilities Info
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AbilityInfoCard(
                    title = selectedOrder.primaryAbilityName,
                    desc = selectedOrder.primaryAbilityDesc,
                    accent = AmberGold,
                    modifier = Modifier.weight(1f),
                )
                AbilityInfoCard(
                    title = selectedOrder.specialAbilityName,
                    desc = selectedOrder.specialAbilityDesc,
                    accent = selectedOrder.accentColor,
                    modifier = Modifier.weight(1f),
                )
            }

            Button(
                onClick = onStartHunt,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("sheet_start_hunt_button"),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Hunt as ${selectedVariant.name}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MistSage, modifier = Modifier.width(42.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x33FFFFFF)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color),
            )
        }
    }
}

@Composable
private fun AbilityInfoCard(
    title: String,
    desc: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(ObsidianSurfaceHigh, RoundedCornerShape(14.dp))
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = accent)
        Text(desc, style = MaterialTheme.typography.labelSmall, color = MistSage)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FieldCodexSheet(
    defeatedBossIds: Set<String>,
    onSelectOrderToPlay: (CreatureOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = BoneParchment,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.label_codex_title), style = MaterialTheme.typography.headlineMedium, color = AmberGold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close), tint = MistSage)
                }
            }

            Text(
                text = stringResource(R.string.label_tip_controls),
                style = MaterialTheme.typography.bodyMedium,
                color = MistSage,
            )

            Text(
                text = stringResource(R.string.label_codex_biomes),
                style = MaterialTheme.typography.titleMedium,
                color = AmberGold,
            )

            CreatureOrder.entries.forEach { order ->
                val biome = order.homeBiome
                val bossClaimed = defeatedBossIds.contains(biome.bossId)
                val previewPainter = if (LocalInspectionMode.current) painterResource(order.portraitRes) else null

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianSurfaceHigh)
                        .border(1.dp, if (bossClaimed) BossGold.copy(alpha = 0.7f) else order.accentColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .clickable { onSelectOrderToPlay(order) }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = order.portraitRes,
                        contentDescription = stringResource(R.string.cd_player_species, order.displayName),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(68.dp)
                            .aspectRatio(3f / 4f)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${order.displayName} — ${biome.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = BoneParchment,
                        )
                        Text(order.ecologyNote, style = MaterialTheme.typography.bodyMedium, color = MistSage)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(top = 2.dp),
                        ) {
                            Icon(
                                Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = if (bossClaimed) BossGold else MistSage.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${biome.bossName} • " + stringResource(
                                    if (bossClaimed) R.string.label_hint_boss_defeated else R.string.label_hint_boss_active,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bossClaimed) BossGold else order.accentColor,
                            )
                        }
                    }
                }
            }
        }
    }
}
