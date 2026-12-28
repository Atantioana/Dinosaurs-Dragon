package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameHudSnapshot
import com.example.game.GamePhase
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BoneParchment
import com.example.ui.theme.BossGold
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.MistSage
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface

@Composable
fun GameStatusOverlay(
    hud: GameHudSnapshot,
    bestScore: Int,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onContinueEndless: () -> Unit,
    onMainMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = when (hud.phase) {
        GamePhase.VICTORY -> BossGold
        GamePhase.DEFEATED -> EmberCrimson
        else -> AmberGold
    }
    val headingRes = when (hud.phase) {
        GamePhase.VICTORY -> R.string.label_victory
        GamePhase.DEFEATED -> R.string.label_defeated
        else -> R.string.label_paused
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xB8040B08)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .background(ObsidianSurface, RoundedCornerShape(28.dp))
                .border(1.5.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (hud.phase == GamePhase.VICTORY) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = BossGold, modifier = Modifier.size(48.dp))
            }

            Text(
                text = stringResource(headingRes),
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                textAlign = TextAlign.Center,
            )

            // Run Summary Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SummaryStatChip(
                    label = stringResource(R.string.label_run_score, hud.score),
                    accent = BoneParchment,
                    modifier = Modifier.weight(1f),
                )
                SummaryStatChip(
                    label = stringResource(R.string.label_kills, hud.kills),
                    accent = MistSage,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SummaryStatChip(
                    label = "Crowns ${hud.crowns}/4",
                    accent = BossGold,
                    modifier = Modifier.weight(1f),
                )
                SummaryStatChip(
                    label = stringResource(R.string.label_best_score, maxOf(bestScore, hud.score)),
                    accent = AmberGold,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            when (hud.phase) {
                GamePhase.PAUSED -> {
                    Button(
                        onClick = onResume,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("resume_button"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.titleMedium)
                    }
                }
                GamePhase.VICTORY -> {
                    Button(
                        onClick = onContinueEndless,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BossGold, contentColor = ObsidianDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("continue_endless_button"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_continue_hunt), style = MaterialTheme.typography.titleMedium)
                    }
                }
                GamePhase.DEFEATED -> {
                    Button(
                        onClick = onRestart,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("restart_button"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_restart), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
                else -> Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (hud.phase != GamePhase.DEFEATED) {
                    OutlinedButton(
                        onClick = onRestart,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("status_restart_button"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_restart), maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("main_menu_button"),
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_main_menu), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SummaryStatChip(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color(0xFF142820),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            maxLines = 1,
        )
    }
}
