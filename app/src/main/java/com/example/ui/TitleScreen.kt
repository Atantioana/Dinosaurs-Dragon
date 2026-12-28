package com.example.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PlayerPrefs
import com.example.game.CreatureOrder
import com.example.game.SpeciesVariant
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BoneParchment
import com.example.ui.theme.BossGold
import com.example.ui.theme.MistSage
import com.example.ui.theme.ObsidianDeep

@Composable
fun TitleScreen(
    prefs: PlayerPrefs,
    selectedOrder: CreatureOrder,
    selectedVariant: SpeciesVariant,
    soundEnabled: Boolean,
    onSelectOrder: (CreatureOrder) -> Unit,
    onOpenSpeciesSheet: () -> Unit,
    onOpenCodex: () -> Unit,
    onToggleSound: () -> Unit,
    onEnterWorld: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Rich translucent vignette scrim over the live animated ecosystem Canvas
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xB8060E0B),
                        Color(0x52060E0B),
                        Color(0xCC060E0B),
                        Color(0xF2060E0B),
                    ),
                ),
            ),
    ) {
        // Top Utility Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = Color(0xBA0A1813),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = BossGold, modifier = Modifier.size(16.dp))
                        Text(
                            text = stringResource(R.string.label_crowns, prefs.defeatedBossIds.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = BossGold,
                        )
                    }
                    Text("•", color = MistSage.copy(alpha = 0.5f))
                    Text(
                        text = stringResource(R.string.label_best_score, prefs.bestScore),
                        style = MaterialTheme.typography.labelLarge,
                        color = BoneParchment,
                    )
                }
            }

            Surface(
                color = Color(0xBA0A1813),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
            ) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.testTag("title_sound_button"),
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = stringResource(if (soundEnabled) R.string.action_sound_on else R.string.action_sound_off),
                        tint = BoneParchment,
                    )
                }
            }
        }

        // Center-bottom Title, Painted Creature Order Carousel & Play CTA
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Emblem Title
            Text(
                text = "APEX REALM",
                style = MaterialTheme.typography.displayLarge,
                color = AmberGlow,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.title_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MistSage,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp),
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 4-Order Painted Portrait Carousel
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(CreatureOrder.entries) { order ->
                    val isSelected = order == selectedOrder
                    OrderPortraitCard(
                        order = order,
                        isSelected = isSelected,
                        onClick = { onSelectOrder(order) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Selected Morph Variant Pill (opens full 12-species drawer)
            Surface(
                onClick = onOpenSpeciesSheet,
                shape = RoundedCornerShape(18.dp),
                color = Color(0xCC11231C),
                border = BorderStroke(1.dp, selectedOrder.accentColor.copy(alpha = 0.65f)),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .testTag("customize_variant_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(selectedVariant.primaryColor)
                                .border(1.5.dp, selectedVariant.glowColor, CircleShape),
                        )
                        Column {
                            Text(
                                text = "${selectedVariant.name}  •  ${selectedOrder.homeBiome.displayName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = BoneParchment,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${selectedOrder.primaryAbilityName} & ${selectedOrder.specialAbilityName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistSage,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = stringResource(R.string.action_species),
                        tint = AmberGold,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Action Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onOpenCodex,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, Color(0x66F3EFE2)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0x990D1D17),
                        contentColor = BoneParchment,
                    ),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("open_codex_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_codex), style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = onEnterWorld,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberGold,
                        contentColor = ObsidianDeep,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("enter_world_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_enter_world),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderPortraitCard(
    order: CreatureOrder,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val cardWidth by animateDpAsState(
        targetValue = if (isSelected) 128.dp else 112.dp,
        animationSpec = spring(dampingRatio = 0.72f),
        label = "card_width",
    )
    val previewPainter = if (LocalInspectionMode.current) painterResource(order.portraitRes) else null
    val cd = stringResource(R.string.cd_player_species, order.displayName)

    Box(
        modifier = Modifier
            .width(cardWidth)
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) order.accentColor else Color(0x44FFFFFF),
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick)
            .testTag("order_card_${order.name.lowercase()}"),
    ) {
        AsyncImage(
            model = order.portraitRes,
            contentDescription = cd,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color(0xD8050C09),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
        ) {
            Text(
                text = order.displayName.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) AmberGlow else BoneParchment,
                maxLines = 1,
            )
            Text(
                text = order.homeBiome.displayName.split(" ").last(),
                style = MaterialTheme.typography.labelSmall,
                color = order.accentColor,
                maxLines = 1,
            )
        }
    }
}
