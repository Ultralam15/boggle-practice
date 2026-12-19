package com.local.bogglepractice

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.local.bogglepractice.data.HistoryStore
import com.local.bogglepractice.data.PracticePrefs
import com.local.bogglepractice.feedback.FeedbackPlayer
import com.local.bogglepractice.game.CompletedRound
import com.local.bogglepractice.game.GameEngine
import com.local.bogglepractice.game.RoundPhase
import com.local.bogglepractice.game.SubmitOutcome
import com.local.bogglepractice.solver.BoggleSolver
import com.local.bogglepractice.solver.SolvedWord
import com.local.bogglepractice.solver.TrieDictionary
import com.local.bogglepractice.ui.GameScreen
import com.local.bogglepractice.ui.HomeScreen
import com.local.bogglepractice.ui.ReviewScreen
import com.local.bogglepractice.ui.SessionSummaryScreen
import com.local.bogglepractice.ui.StatsScreen
import com.local.bogglepractice.ui.theme.NetflixBoggleTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppScreen { HOME, GAME, REVIEW, SESSION_SUMMARY, STATS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = PracticePrefs(this)
        val historyStore = HistoryStore(this)
        val engine = GameEngine()
        val feedback = FeedbackPlayer()

        setContent {
            val scope = rememberCoroutineScope()
            val view = LocalView.current
            val lifecycleOwner = LocalLifecycleOwner.current

            var screen by remember { mutableStateOf(AppScreen.HOME) }
            var config by remember { mutableStateOf(prefs.loadConfig()) }
            var solver by remember { mutableStateOf<BoggleSolver?>(null) }
            var wordCount by remember { mutableStateOf(0) }
            var history by remember { mutableStateOf(historyStore.loadHistory()) }

            var reviewRound by remember { mutableStateOf<CompletedRound?>(null) }
            var reviewAllWords by remember { mutableStateOf<List<SolvedWord>>(emptyList()) }
            var reviewIsNewPb by remember { mutableStateOf(false) }
            var gestureActive by remember { mutableStateOf(false) }
            var pendingFinishedRound by remember { mutableStateOf<CompletedRound?>(null) }

            val roundState by engine.round.collectAsState()
            val sessionRounds by engine.sessionRounds.collectAsState()

            // Load ENABLE1 dictionary once off the main thread
            LaunchedEffect(Unit) {
                val (loadedSolver, count) = withContext(Dispatchers.IO) {
                    val dict = assets.open("dictionaries/enable1.txt").use { stream ->
                        TrieDictionary.fromStream(stream, minStoredLength = 3)
                    }
                    BoggleSolver(dict) to dict.wordCount
                }
                solver = loadedSolver
                wordCount = count
            }

            // Dispose ToneGenerator cleanly
            DisposableEffect(Unit) {
                onDispose { feedback.release() }
            }

            // Keep screen awake ONLY during active countdown/playing/grace rounds
            val keepAwake = screen == AppScreen.GAME &&
                (roundState.phase == RoundPhase.PLAYING ||
                    roundState.phase == RoundPhase.COUNTDOWN ||
                    roundState.phase == RoundPhase.GRACE)
            LaunchedEffect(keepAwake) {
                if (keepAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            // Auto-pause active rounds when app goes to background or phone locks
            DisposableEffect(lifecycleOwner) {
                val obs = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP && screen == AppScreen.GAME) {
                        engine.pause()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }

            fun openCompletedReview(completed: CompletedRound, solvedWords: List<SolvedWord>, isNewPb: Boolean) {
                reviewRound = completed
                reviewAllWords = solvedWords
                reviewIsNewPb = isNewPb
                screen = AppScreen.REVIEW
            }

            fun handleRoundFinished(completed: CompletedRound) {
                pendingFinishedRound = null
                val isNewPb = historyStore.saveRound(completed)
                history = historyStore.loadHistory()
                val words = engine.round.value.allValidWords
                openCompletedReview(completed, words, isNewPb)
            }

            // Dedicated transition effect NOT keyed on roundState.phase, so changing phase to ENDED
            // never cancels the time-up flash or skips navigating to ReviewScreen.
            LaunchedEffect(pendingFinishedRound?.id) {
                val finished = pendingFinishedRound ?: return@LaunchedEffect
                if (engine.round.value.endedByTimer) {
                    feedback.timeUp(view, config.hapticsEnabled, config.soundEnabled)
                    delay(700L) // show the striped 0:00 time-up flash clearly
                }
                handleRoundFinished(finished)
            }

            // Monotonic timer loop (~50ms cadence) — keyed per round, NOT per phase, so it stays rock solid
            LaunchedEffect(screen, roundState.seed, roundState.roundNumber) {
                if (screen != AppScreen.GAME) return@LaunchedEffect

                var prevCountdown = roundState.countdownSecondsLeft
                while (screen == AppScreen.GAME) {
                    val finished = engine.tick(isGestureActive = gestureActive)
                    val cur = engine.round.value
                    if (cur.phase == RoundPhase.COUNTDOWN && cur.countdownSecondsLeft != prevCountdown) {
                        prevCountdown = cur.countdownSecondsLeft
                        feedback.countdownTick(config.soundEnabled, isFinalGo = false)
                    } else if (cur.phase == RoundPhase.PLAYING && prevCountdown > 0) {
                        prevCountdown = 0
                        feedback.countdownTick(config.soundEnabled, isFinalGo = true)
                    }
                    if (finished != null) {
                        pendingFinishedRound = finished
                        break
                    }
                    delay(50L)
                }
            }

            NetflixBoggleTheme {
                when (screen) {
                    AppScreen.HOME -> HomeScreen(
                        config = config,
                        dictionaryReady = solver != null,
                        dictionaryWordCount = wordCount,
                        onConfigChange = { updated ->
                            config = updated
                            prefs.saveConfig(updated)
                        },
                        onPlayClick = {
                            val s = solver ?: return@HomeScreen
                            prefs.saveConfig(config)
                            scope.launch {
                                withContext(Dispatchers.Default) { engine.startNewSession(config, s) }
                                screen = AppScreen.GAME
                            }
                        },
                        onStatsClick = {
                            history = historyStore.loadHistory()
                            screen = AppScreen.STATS
                        },
                    )

                    AppScreen.GAME -> GameScreen(
                        state = roundState,
                        soundEnabled = config.soundEnabled,
                        feedbackPlayer = feedback,
                        onSubmitWord = { word ->
                            val fb = engine.submitWord(word)
                            when (fb.outcome) {
                                SubmitOutcome.VALID -> feedback.validWord(view, fb.isBonus, config.hapticsEnabled, config.soundEnabled)
                                SubmitOutcome.DUPLICATE -> feedback.duplicateWord(view, config.hapticsEnabled, config.soundEnabled)
                                SubmitOutcome.TOO_SHORT, SubmitOutcome.INVALID ->
                                    feedback.invalidWord(view, config.hapticsEnabled, config.soundEnabled)
                            }
                        },
                        onRotate = { engine.rotate(it) },
                        onHintClick = { engine.requestHint() },
                        onPauseClick = { engine.pause() },
                        onResumeClick = { engine.resume() },
                        onEndEarlyClick = {
                            if (pendingFinishedRound == null) {
                                val completed = engine.endRoundEarly()
                                handleRoundFinished(completed)
                            }
                        },
                        onQuitToHome = {
                            pendingFinishedRound = null
                            screen = AppScreen.HOME
                        },
                        onToggleSound = {
                            val next = config.copy(soundEnabled = !config.soundEnabled)
                            config = next
                            prefs.saveConfig(next)
                        },
                        onGestureActiveChanged = { gestureActive = it },
                    )

                    AppScreen.REVIEW -> {
                        val round = reviewRound
                        if (round == null) {
                            screen = AppScreen.HOME
                        } else {
                            val hasNext = roundState.roundNumber < roundState.totalRounds &&
                                sessionRounds.size == roundState.roundNumber
                            val showSummaryOnBack = sessionRounds.size > 1 && roundState.roundNumber >= roundState.totalRounds
                            ReviewScreen(
                                round = round,
                                allValidWords = reviewAllWords,
                                isNewPersonalBest = reviewIsNewPb,
                                hasNextRoundInSession = hasNext,
                                homeLabel = if (showSummaryOnBack) "Summary" else "Home",
                                onRetrySameBoard = {
                                    val s = solver ?: return@ReviewScreen
                                    scope.launch {
                                        withContext(Dispatchers.Default) {
                                            engine.replayCompletedRound(round, config, s)
                                        }
                                        screen = AppScreen.GAME
                                    }
                                },
                                onNextRound = {
                                    val s = solver ?: return@ReviewScreen
                                    scope.launch {
                                        withContext(Dispatchers.Default) { engine.startNextRound(s) }
                                        screen = AppScreen.GAME
                                    }
                                },
                                onNewBoard = {
                                    val s = solver ?: return@ReviewScreen
                                    scope.launch {
                                        withContext(Dispatchers.Default) {
                                            engine.startNewSession(config.copy(customSeed = ""), s)
                                        }
                                        screen = AppScreen.GAME
                                    }
                                },
                                onHomeClick = {
                                    if (showSummaryOnBack) {
                                        screen = AppScreen.SESSION_SUMMARY
                                    } else {
                                        screen = AppScreen.HOME
                                    }
                                },
                            )
                        }
                    }

                    AppScreen.SESSION_SUMMARY -> SessionSummaryScreen(
                        rounds = sessionRounds,
                        onInspectRound = { r ->
                            val s = solver ?: return@SessionSummaryScreen
                            scope.launch {
                                val solved = withContext(Dispatchers.Default) {
                                    s.solve(r.board, r.gridSize, r.minLength)
                                }
                                openCompletedReview(r, solved, isNewPb = false)
                            }
                        },
                        onPlayAgain = {
                            val s = solver ?: return@SessionSummaryScreen
                            scope.launch {
                                withContext(Dispatchers.Default) {
                                    engine.startNewSession(config.copy(customSeed = ""), s)
                                }
                                screen = AppScreen.GAME
                            }
                        },
                        onHomeClick = { screen = AppScreen.HOME },
                    )

                    AppScreen.STATS -> StatsScreen(
                        history = history,
                        personalBests = remember(history) { historyStore.personalBests(history) },
                        longestWords = remember(history) { historyStore.loadLongestWordsEver(history) },
                        wpmStats = remember(history) { historyStore.computeWpmStats(history) },
                        onOpenRound = { r ->
                            val s = solver ?: return@StatsScreen
                            scope.launch {
                                val solved = withContext(Dispatchers.Default) {
                                    s.solve(r.board, r.gridSize, r.minLength)
                                }
                                openCompletedReview(r, solved, isNewPb = false)
                            }
                        },
                        onClearHistory = {
                            historyStore.clearAll()
                            history = emptyList()
                        },
                        onBackClick = { screen = AppScreen.HOME },
                    )
                }
            }
        }
    }
}
