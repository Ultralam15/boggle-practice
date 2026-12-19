package com.local.bogglepractice.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.bogglepractice.game.GameConfig
import com.local.bogglepractice.game.ScoringMode
import com.local.bogglepractice.game.formatClock
import com.local.bogglepractice.ui.components.MinLengthBadge
import com.local.bogglepractice.ui.components.NetflixBackground
import com.local.bogglepractice.ui.components.NetflixChoiceChip
import com.local.bogglepractice.ui.components.NetflixPillCard
import com.local.bogglepractice.ui.components.SmallIconPill
import com.local.bogglepractice.ui.theme.NetflixColors
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    config: GameConfig,
    dictionaryReady: Boolean,
    dictionaryWordCount: Int,
    onConfigChange: (GameConfig) -> Unit,
    onPlayClick: () -> Unit,
    onStatsClick: () -> Unit,
) {
    NetflixBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "BOGGLE",
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 3.sp,
                    )
                    Text(
                        text = "PRACTICE",
                        color = NetflixColors.PillDark,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp,
                    )
                }
                SmallIconPill(label = "Stats ★", onClick = onStatsClick, accentColor = NetflixColors.BonusGold)
            }

            // Primary PLAY button
            Button(
                onClick = onPlayClick,
                enabled = dictionaryReady,
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NetflixColors.ValidMintGreen,
                    contentColor = NetflixColors.ValidDarkText,
                    disabledContainerColor = NetflixColors.PillAlt.copy(alpha = 0.6f),
                ),
                border = BorderStroke(3.dp, Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .shadow(8.dp, RoundedCornerShape(50.dp)),
            ) {
                Text(
                    text = if (dictionaryReady) {
                        "PLAY  ${config.gridSize}×${config.gridSize}  ·  ${config.durationLabel}"
                    } else {
                        "Loading ENABLE1 dictionary…"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                )
            }

            // 1. Board Size (4×4, 5×5, 6×6)
            NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Board Size (Netflix Qu-only dice)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GameConfig.GRID_SIZE_OPTIONS.forEach { size ->
                            val selected = config.gridSize == size
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) NetflixColors.TileActiveFace else NetflixColors.TileFace)
                                    .border(
                                        width = if (selected) 3.dp else 2.dp,
                                        color = if (selected) Color.White else NetflixColors.TileBevel,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable { onConfigChange(config.copy(gridSize = size)) },
                            ) {
                                Text(
                                    text = "$size×$size",
                                    color = if (selected) NetflixColors.TileActiveText else Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Round Timer (60s, 90s, 120s, 180s chips + 30s-10m slider in 15s increments)
            NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Round Timer", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text(
                            text = if (config.untimed) {
                                "Untimed"
                            } else {
                                "${formatClock(config.durationSeconds * 1000L)}  (${config.durationSeconds}s)"
                            },
                            color = NetflixColors.CyanAccent,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GameConfig.QUICK_TIMER_CHIPS.forEach { secs ->
                            NetflixChoiceChip(
                                label = "${secs}s",
                                selected = !config.untimed && config.durationSeconds == secs,
                                onClick = { onConfigChange(config.copy(durationSeconds = secs, untimed = false)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // 30s to 600s (10m) in exact 15s increments = 38 intervals => 37 internal steps
                    Slider(
                        value = config.durationSeconds.toFloat(),
                        onValueChange = { raw ->
                            val snapped = GameConfig.clampDuration(raw.roundToInt())
                            if (snapped != config.durationSeconds || config.untimed) {
                                onConfigChange(config.copy(durationSeconds = snapped, untimed = false))
                            }
                        },
                        valueRange = GameConfig.MIN_DURATION_SEC.toFloat()..GameConfig.MAX_DURATION_SEC.toFloat(),
                        steps = 37,
                        enabled = !config.untimed,
                        colors = SliderDefaults.colors(
                            thumbColor = NetflixColors.BonusGold,
                            activeTrackColor = NetflixColors.TileActiveFace,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                        ),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("30s", color = NetflixColors.SubtleText, fontSize = 11.sp)
                        Text("15s steps", color = NetflixColors.SubtleText.copy(alpha = 0.75f), fontSize = 11.sp)
                        Text("10:00", color = NetflixColors.SubtleText, fontSize = 11.sp)
                    }

                    SettingToggleRow(
                        title = "Untimed practice round",
                        subtitle = "No countdown clock",
                        checked = config.untimed,
                        onCheckedChange = { onConfigChange(config.copy(untimed = it)) },
                    )
                }
            }

            // 3. Min Word Length (4 default; 3 & 5 selectable), Session Rounds & Scoring
            NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Minimum Word Length", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        MinLengthBadge(config.minLength)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameConfig.MIN_LENGTH_OPTIONS.forEach { len ->
                            NetflixChoiceChip(
                                label = if (len == 4) "4 (default)" else "$len letters",
                                selected = config.minLength == len,
                                onClick = { onConfigChange(config.copy(minLength = len)) },
                            )
                        }
                    }

                    Text("Rounds per Session", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameConfig.SESSION_ROUND_OPTIONS.forEach { r ->
                            NetflixChoiceChip(
                                label = if (r == 1) "1 round" else "$r rounds",
                                selected = config.roundsPerSession == r,
                                onClick = { onConfigChange(config.copy(roundsPerSession = r)) },
                            )
                        }
                    }

                    Text("Scoring", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScoringMode.entries.forEach { mode ->
                            NetflixChoiceChip(
                                label = mode.label,
                                selected = config.scoringMode == mode,
                                onClick = { onConfigChange(config.copy(scoringMode = mode)) },
                            )
                        }
                    }
                    Text(config.scoringMode.hint, color = NetflixColors.SubtleText, fontSize = 11.5.sp)
                }
            }

            // 4. Practice Aids (ALL OFF by default!)
            NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Practice Aids (OFF by default)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Text(
                        text = "Your words-found count always stays in the top corner regardless.",
                        color = NetflixColors.CyanAccent,
                        fontSize = 11.5.sp,
                    )
                    SettingToggleRow(
                        title = "Show total words possible",
                        subtitle = "Turns corner counter into found / total",
                        checked = config.showRemainingCount,
                        onCheckedChange = { onConfigChange(config.copy(showRemainingCount = it)) },
                    )
                    SettingToggleRow(
                        title = "Show length breakdown remaining",
                        subtitle = "Shows e.g. 7+: 2 · 6: 5 · 5: 11 left",
                        checked = config.showLengthBreakdown,
                        onCheckedChange = { onConfigChange(config.copy(showLengthBreakdown = it)) },
                    )
                    SettingToggleRow(
                        title = "Enable Hint button",
                        subtitle = "3-step reveal: start tile → prefix → path",
                        checked = config.hintsEnabled,
                        onCheckedChange = { onConfigChange(config.copy(hintsEnabled = it)) },
                    )
                }
            }

            // 5. Gameplay Feel & Seed
            NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Controls & Extras", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    SettingToggleRow(
                        title = "Tap-to-spell mode",
                        subtitle = "Tap tiles + Submit instead of dragging",
                        checked = config.tapToSpell,
                        onCheckedChange = { onConfigChange(config.copy(tapToSpell = it)) },
                    )
                    SettingToggleRow(
                        title = "3-2-1 start countdown",
                        subtitle = "Brief get-ready countdown each round",
                        checked = config.countdownEnabled,
                        onCheckedChange = { onConfigChange(config.copy(countdownEnabled = it)) },
                    )
                    SettingToggleRow(
                        title = "2s swipe grace at 0:00",
                        subtitle = "Finish a swipe already under your finger",
                        checked = config.graceFinishEnabled,
                        onCheckedChange = { onConfigChange(config.copy(graceFinishEnabled = it)) },
                    )
                    SettingToggleRow(
                        title = "Quality board filter",
                        subtitle = "Avoid dead boards with too few words",
                        checked = config.qualityFilter,
                        onCheckedChange = { onConfigChange(config.copy(qualityFilter = it)) },
                    )
                    SettingToggleRow(
                        title = "Sound effects",
                        subtitle = "Subtle chimes on word submits & countdown",
                        checked = config.soundEnabled,
                        onCheckedChange = { onConfigChange(config.copy(soundEnabled = it)) },
                    )
                    SettingToggleRow(
                        title = "Haptics",
                        subtitle = "Crisp tick per tile & confirmation pulse",
                        checked = config.hapticsEnabled,
                        onCheckedChange = { onConfigChange(config.copy(hapticsEnabled = it)) },
                    )

                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(
                        value = config.customSeed,
                        onValueChange = { onConfigChange(config.copy(customSeed = it.uppercase().take(10))) },
                        label = { Text("Optional Board Seed (blank = random)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NetflixColors.CyanAccent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.4f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = NetflixColors.CyanAccent,
                            unfocusedLabelColor = NetflixColors.SubtleText,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Text(
                text = if (dictionaryReady) {
                    "ENABLE1 US dictionary · $dictionaryWordCount words · 100% offline"
                } else {
                    "Preparing local dictionary…"
                },
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Text(subtitle, color = NetflixColors.SubtleText.copy(alpha = 0.85f), fontSize = 11.sp)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NetflixColors.PillDark,
                checkedTrackColor = NetflixColors.TileActiveFace,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = NetflixColors.PillAlt,
            ),
        )
    }
}
