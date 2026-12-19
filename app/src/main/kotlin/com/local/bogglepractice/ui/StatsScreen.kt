package com.local.bogglepractice.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.bogglepractice.data.LongestWordRecord
import com.local.bogglepractice.data.PersonalBest
import com.local.bogglepractice.data.WpmStats
import com.local.bogglepractice.game.CompletedRound
import com.local.bogglepractice.ui.components.GoldStarBadge
import com.local.bogglepractice.ui.components.NetflixBackground
import com.local.bogglepractice.ui.components.NetflixPillCard
import com.local.bogglepractice.ui.components.SmallIconPill
import com.local.bogglepractice.ui.theme.NetflixColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    history: List<CompletedRound>,
    personalBests: List<PersonalBest>,
    longestWords: List<LongestWordRecord>,
    wpmStats: WpmStats,
    onOpenRound: (CompletedRound) -> Unit,
    onClearHistory: () -> Unit,
    onBackClick: () -> Unit,
) {
    var confirmClear by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    val totalWords = history.sumOf { it.foundWords.size }
    val avgPct = if (history.isNotEmpty()) history.map { it.scorePercent }.average().toInt() else 0
    val longWordsCount = history.sumOf { r -> r.foundWords.count { it.length >= 7 } }

    NetflixBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmallIconPill(label = "← Back", onClick = onBackClick)
                Text("STATS & HISTORY", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                SmallIconPill(
                    label = "Clear",
                    onClick = { confirmClear = true },
                    accentColor = NetflixColors.InvalidCoral,
                    enabled = history.isNotEmpty() || longestWords.isNotEmpty(),
                )
            }

            // Lifetime overview
            NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    StatColumn("${history.size}", "Rounds")
                    StatColumn("$totalWords", "Words")
                    StatColumn("$avgPct%", "Avg Max")
                    StatColumn("$longWordsCount", "7+ Words")
                }
            }

            // WPM Card (Overall + per board size)
            NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Words Per Minute (WPM)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text(
                            text = wpmStats.overallWpm?.let { "${"%.1f".format(it)} overall" } ?: "— overall",
                            color = NetflixColors.CyanAccent,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        listOf(4, 5, 6).forEach { sz ->
                            val value = wpmStats.wpmBySize[sz]?.let { "%.1f".format(it) } ?: "—"
                            StatColumn(value, "${sz}×${sz} WPM", valueColor = NetflixColors.ValidMintGreen)
                        }
                    }
                }
            }

            // All-time Longest Words Ever Found
            if (longestWords.isNotEmpty()) {
                NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Longest Words Ever Found", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            GoldStarBadge("${longestWords.first().word.length} LETTERS")
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            longestWords.take(12).forEachIndexed { idx, rec ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(if (idx == 0) NetflixColors.BonusGold else NetflixColors.PillAlt)
                                        .border(
                                            1.5.dp,
                                            if (idx == 0) Color.White else NetflixColors.CyanAccent.copy(alpha = 0.55f),
                                            RoundedCornerShape(50.dp),
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = rec.word,
                                        color = if (idx == 0) NetflixColors.PillDark else Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp,
                                    )
                                    Text(
                                        text = "${rec.word.length}·${rec.gridSize}×${rec.gridSize}",
                                        color = if (idx == 0) NetflixColors.PillDark.copy(alpha = 0.78f) else NetflixColors.CyanAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (personalBests.isNotEmpty()) {
                Text("Personal Bests", color = NetflixColors.PillDark, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                personalBests.forEach { pb ->
                    NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GoldStarBadge("${pb.gridSize}×${pb.gridSize}")
                                Text(pb.durationKey, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(
                                text = "${pb.bestScore} pts · ${pb.bestWords} wds (${pb.bestPercent}%)",
                                color = NetflixColors.ValidMintGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                            )
                        }
                    }
                }
            }

            Text("Recent Rounds (tap to review)", color = NetflixColors.PillDark, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            if (history.isEmpty()) {
                NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No completed rounds yet — finish a round to track PBs, WPM, and longest words!",
                        color = NetflixColors.SubtleText,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                history.take(30).forEach { r ->
                    NetflixPillCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenRound(r) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "${r.gridSize}×${r.gridSize} · ${if (r.untimed) "Untimed" else "${r.durationSeconds}s"} · Min ${r.minLength}",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                )
                                Text(
                                    text = "${dateFmt.format(Date(r.timestampMs))} · ${"%.1f".format(r.wpm)} WPM · Seed ${r.seed}",
                                    color = NetflixColors.SubtleText,
                                    fontSize = 11.sp,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${r.score} pts",
                                    color = NetflixColors.BonusGold,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = "${r.foundWords.size}/${r.totalPossibleWords} (${r.scorePercent}%)",
                                    color = NetflixColors.CyanAccent,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (confirmClear) {
            AlertDialog(
                onDismissRequest = { confirmClear = false },
                containerColor = NetflixColors.PillDark,
                titleContentColor = Color.White,
                textContentColor = NetflixColors.SubtleText,
                title = { Text("Clear all stats & history?", fontWeight = FontWeight.ExtraBold) },
                text = { Text("Personal bests, WPM, longest words, and past boards stored on this phone will be removed.") },
                confirmButton = {
                    TextButton(onClick = { confirmClear = false; onClearHistory() }) {
                        Text("Clear All", color = NetflixColors.InvalidCoral, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClear = false }) {
                        Text("Cancel", color = Color.White)
                    }
                },
            )
        }
    }
}

@Composable
private fun StatColumn(
    value: String,
    label: String,
    valueColor: Color = NetflixColors.BonusGold,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = valueColor, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        Text(label, color = NetflixColors.SubtleText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
