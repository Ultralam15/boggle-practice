package com.local.bogglepractice.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.bogglepractice.game.CompletedRound
import com.local.bogglepractice.game.ScoringRules
import com.local.bogglepractice.solver.SolvedWord
import com.local.bogglepractice.ui.components.BoggleBoard
import com.local.bogglepractice.ui.components.GoldStarBadge
import com.local.bogglepractice.ui.components.NetflixBackground
import com.local.bogglepractice.ui.components.NetflixChoiceChip
import com.local.bogglepractice.ui.components.NetflixPillCard
import com.local.bogglepractice.ui.components.SmallIconPill
import com.local.bogglepractice.ui.components.WordResultChip
import com.local.bogglepractice.ui.theme.NetflixColors

private enum class ReviewFilter(val label: String) {
    MISSED("Missed"),
    FOUND("Found"),
    LONG("6+"),
    ALL("All"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewScreen(
    round: CompletedRound,
    allValidWords: List<SolvedWord>,
    isNewPersonalBest: Boolean,
    hasNextRoundInSession: Boolean,
    homeLabel: String = "Home",
    onRetrySameBoard: () -> Unit,
    onNextRound: () -> Unit,
    onNewBoard: () -> Unit,
    onHomeClick: () -> Unit,
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf(ReviewFilter.MISSED) }
    var selectedWord by remember(round.id) { mutableStateOf<SolvedWord?>(null) }

    val foundSet = remember(round.foundWords) { round.foundWords.toHashSet() }
    val hintedSet = remember(round.hintedWords) { round.hintedWords.toHashSet() }

    val scoredAll = remember(allValidWords, round.scoringMode) {
        allValidWords.map { it.copy(score = ScoringRules.score(it.length, round.scoringMode)) }
    }
    val filteredWords = remember(scoredAll, foundSet, filter) {
        when (filter) {
            ReviewFilter.MISSED -> scoredAll.filter { it.word !in foundSet }
            ReviewFilter.FOUND -> scoredAll.filter { it.word in foundSet }
            ReviewFilter.LONG -> scoredAll.filter { it.length >= 6 }
            ReviewFilter.ALL -> scoredAll
        }
    }

    NetflixBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("ROUND REVIEW", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                SmallIconPill(
                    label = "Seed: ${round.seed}",
                    onClick = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm.setPrimaryClip(ClipData.newPlainText("Boggle seed", round.seed))
                        Toast.makeText(context, "Copied seed ${round.seed}", Toast.LENGTH_SHORT).show()
                    },
                    accentColor = NetflixColors.CyanAccent,
                )
            }

            // Summary Card with Netflix green fill bar + gold PB badge
            NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "${round.score} / ${round.maxScore} pts",
                                color = NetflixColors.BonusGold,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp,
                            )
                            Text(
                                text = "${round.foundWords.size} / ${round.totalPossibleWords} words  ·  ${"%.1f".format(round.wpm)} WPM  ·  ${round.gridSize}×${round.gridSize}  ·  ${if (round.untimed) "Untimed" else "${round.durationSeconds}s"}",
                                color = NetflixColors.SubtleText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (isNewPersonalBest) {
                            GoldStarBadge("NEW PB!")
                        }
                    }

                    // Bright green score-percent bar
                    val pct = round.scorePercent
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(Color.White.copy(alpha = 0.16f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(50.dp))
                                .background(NetflixColors.ProgressGreen),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Found $pct% of max score",
                            color = NetflixColors.ValidMintGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Longest: ${round.longestFound.ifEmpty { "—" }} (max ${round.longestPossible.ifEmpty { "—" }})",
                            color = Color.White,
                            fontSize = 11.5.sp,
                        )
                    }

                    // Length breakdown chips
                    val groupedAll = scoredAll.groupingBy { if (it.length >= 8) 8 else it.length }.eachCount()
                    val groupedFound = scoredAll
                        .filter { it.word in foundSet }
                        .groupingBy { if (it.length >= 8) 8 else it.length }
                        .eachCount()
                    val lens = groupedAll.keys.sortedDescending()
                    if (lens.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            lens.forEach { len ->
                                val lbl = if (len == 8) "8+" else "$len"
                                val f = groupedFound[len] ?: 0
                                val t = groupedAll[len] ?: 0
                                Text(
                                    text = "$lbl: $f/$t",
                                    color = if (f == t) NetflixColors.ValidMintGreen else NetflixColors.SubtleText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { if (hasNextRoundInSession) onNextRound() else onNewBoard() },
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NetflixColors.ValidMintGreen,
                        contentColor = NetflixColors.ValidDarkText,
                    ),
                    border = BorderStroke(2.dp, Color.White),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = if (hasNextRoundInSession) "Next Round" else "New Board",
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                SmallIconPill(label = "Retry Board", onClick = onRetrySameBoard, accentColor = NetflixColors.CyanAccent)
                SmallIconPill(label = homeLabel, onClick = onHomeClick)
            }

            // Frozen interactive board — tap any word below to see its numbered path!
            Text(
                text = selectedWord?.let {
                    "Path: ${it.word} (+${it.score})  —  tap another word or tap again to clear"
                } ?: "Tap any word below to highlight its swipe path",
                color = NetflixColors.PillDark,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.5.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            BoggleBoard(
                board = round.board,
                size = round.gridSize,
                activePathCanonical = selectedWord?.path ?: emptyList(),
                numberedReviewPath = true,
                interactive = false,
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .align(Alignment.CenterHorizontally),
            )

            // Filter chips — horizontally scrollable so large counts like "All (277)" never wrap vertically
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                ReviewFilter.entries.forEach { f ->
                    val count = when (f) {
                        ReviewFilter.MISSED -> scoredAll.count { it.word !in foundSet }
                        ReviewFilter.FOUND -> scoredAll.count { it.word in foundSet }
                        ReviewFilter.LONG -> scoredAll.count { it.length >= 6 }
                        ReviewFilter.ALL -> scoredAll.size
                    }
                    NetflixChoiceChip(
                        label = "${f.label} ($count)",
                        selected = filter == f,
                        onClick = { filter = f },
                    )
                }
            }

            // Word chips
            if (filteredWords.isEmpty()) {
                NetflixPillCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (filter == ReviewFilter.MISSED) "Incredible — you found every single word!" else "No words in this filter.",
                        color = NetflixColors.ValidMintGreen,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    filteredWords.take(200).forEach { w ->
                        WordResultChip(
                            word = w.word,
                            points = w.score,
                            selected = selectedWord?.word == w.word,
                            isFound = w.word in foundSet,
                            isHinted = w.word in hintedSet,
                            onClick = {
                                selectedWord = if (selectedWord?.word == w.word) null else w
                            },
                        )
                    }
                }
                if (filteredWords.size > 200) {
                    Text(
                        text = "Showing top 200 longest words (${filteredWords.size} total).",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.5.sp,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
