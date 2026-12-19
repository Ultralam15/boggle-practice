package com.local.bogglepractice.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.bogglepractice.game.CompletedRound
import com.local.bogglepractice.ui.components.GoldStarBadge
import com.local.bogglepractice.ui.components.NetflixBackground
import com.local.bogglepractice.ui.components.NetflixPillCard
import com.local.bogglepractice.ui.components.SmallIconPill
import com.local.bogglepractice.ui.theme.NetflixColors

@Composable
fun SessionSummaryScreen(
    rounds: List<CompletedRound>,
    onInspectRound: (CompletedRound) -> Unit,
    onPlayAgain: () -> Unit,
    onHomeClick: () -> Unit,
) {
    val totalScore = rounds.sumOf { it.score }
    val totalMax = rounds.sumOf { it.maxScore }
    val totalWords = rounds.sumOf { it.foundWords.size }
    val avgPct = if (totalMax > 0) (totalScore * 100) / totalMax else 0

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
                Text("SESSION COMPLETE", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                GoldStarBadge("${rounds.size} ROUNDS")
            }

            NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("$totalScore pts", color = NetflixColors.BonusGold, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp)
                    Text("$totalWords words found  ·  $avgPct% of max possible", color = NetflixColors.CyanAccent, fontWeight = FontWeight.Bold)
                }
            }

            rounds.forEachIndexed { idx, r ->
                NetflixPillCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onInspectRound(r) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Round ${idx + 1}  ·  ${r.gridSize}×${r.gridSize}  (${r.seed})",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "${r.foundWords.size}/${r.totalPossibleWords} words  ·  Longest: ${r.longestFound.ifEmpty { "—" }}",
                                color = NetflixColors.SubtleText,
                                fontSize = 12.sp,
                            )
                        }
                        Text(
                            text = "${r.score} pts (${r.scorePercent}%)",
                            color = NetflixColors.ValidMintGreen,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onPlayAgain,
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NetflixColors.ValidMintGreen,
                    contentColor = NetflixColors.ValidDarkText,
                ),
                border = BorderStroke(2.5.dp, Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text("Play Another Session", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
            SmallIconPill(label = "Back to Home", onClick = onHomeClick)
        }
    }
}
