package ir.porsa.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import ir.porsa.app.domain.model.TestResult
import ir.porsa.app.ui.components.PorsaAnimatedBottomBar
import ir.porsa.app.ui.screens.*
import ir.porsa.app.ui.viewmodel.AppRootViewModel
import ir.porsa.app.ui.viewmodel.TestRunnerViewModel
import kotlinx.coroutines.launch

@Composable
fun PorsaAppNavigation(
    rootViewModel: AppRootViewModel,
    biometricFailedMessage: String?,
    onRequestBiometric: (onSuccess: () -> Unit) -> Unit,
) {
    val app = LocalContext.current.applicationContext as PorsaApplication
    val prefs by rootViewModel.preferences.collectAsState()
    val manifest by rootViewModel.manifest.collectAsState()
    val sessions by rootViewModel.sessions.collectAsState()
    val results by rootViewModel.results.collectAsState()
    val careerInsight by rootViewModel.careerInsight.collectAsState()
    val marriageInsight by rootViewModel.marriageInsight.collectAsState()

    val backStack = rememberNavBackStack(SplashRoute)
    val scope = rememberCoroutineScope()
    var mainTabIndex by remember { mutableIntStateOf(0) }
    var unlocked by remember { mutableStateOf(false) }

    fun navigatePostSplash() {
        val next = if (prefs.onboardingCompleted) MainHomeRoute else OnboardingRoute
        backStack.clear()
        backStack.add(next)
    }

    NavDisplay(
        backStack = backStack,
        onBack = {
            if (backStack.size > 1) {
                backStack.removeLastOrNull()
            }
        },
        transitionSpec = {
            (slideInHorizontally(tween(300)) { -it / 4 } + fadeIn(tween(260))) togetherWith
                (slideOutHorizontally(tween(260)) { it / 5 } + fadeOut(tween(200)))
        },
        popTransitionSpec = {
            (slideInHorizontally(tween(280)) { it / 4 } + fadeIn(tween(240))) togetherWith
                (slideOutHorizontally(tween(240)) { -it / 4 } + fadeOut(tween(180)))
        },
        entryProvider = entryProvider {
            entry<SplashRoute> {
                val needBiometric = prefs.biometricLockEnabled && !unlocked
                SplashScreen(
                    biometricRequired = needBiometric,
                    biometricFailedMessage = biometricFailedMessage,
                    onRequestBiometric = {
                        onRequestBiometric {
                            unlocked = true
                            navigatePostSplash()
                        }
                    },
                    onContinueAfterSplash = {
                        navigatePostSplash()
                    },
                )
            }

            entry<OnboardingRoute> {
                OnboardingScreen(
                    currentTheme = prefs.themePreference,
                    onSelectTheme = { rootViewModel.setThemePreference(it) },
                    onFinishOnboarding = { selectedTheme ->
                        rootViewModel.setOnboardingCompleted(selectedTheme)
                        backStack.clear()
                        backStack.add(MainHomeRoute)
                    },
                )
            }

            entry<MainHomeRoute> {
                Scaffold(
                    bottomBar = {
                        PorsaAnimatedBottomBar(
                            selectedIndex = mainTabIndex,
                            onSelectTab = { mainTabIndex = it },
                        )
                    },
                ) { padding ->
                    AnimatedContent(
                        targetState = mainTabIndex,
                        transitionSpec = {
                            val movingForwardInRtl = targetState > initialState
                            (slideInHorizontally(tween(280)) { width ->
                                if (movingForwardInRtl) -width / 4 else width / 4
                            } + fadeIn(tween(240))) togetherWith
                                (slideOutHorizontally(tween(220)) { width ->
                                    if (movingForwardInRtl) width / 5 else -width / 5
                                } + fadeOut(tween(180)))
                        },
                        label = "mainTabTransition",
                        modifier = Modifier.padding(padding),
                    ) { tab ->
                        when (tab) {
                            0 -> HomeDashboardScreen(
                                manifest = manifest,
                                sessions = sessions,
                                onOpenTestIntro = { testId -> backStack.add(TestIntroRoute(testId)) },
                                onResumeTest = { testId -> backStack.add(TestRunnerRoute(testId)) },
                                onDiscardSession = { testId -> rootViewModel.deleteSession(testId) },
                            )
                            1 -> InsightsScreen(
                                careerPackage = careerInsight,
                                marriagePackage = marriageInsight,
                                manifest = manifest,
                                onOpenTestIntro = { testId -> backStack.add(TestIntroRoute(testId)) },
                            )
                            2 -> HistoryScreen(
                                results = results,
                                onOpenResult = { id -> backStack.add(TestResultRoute(id)) },
                            )
                            3 -> SettingsScreen(
                                preferences = prefs,
                                onSelectTheme = { rootViewModel.setThemePreference(it) },
                                onToggleAutoAdvance = { rootViewModel.setAutoAdvance(it) },
                                onToggleBiometric = { rootViewModel.setBiometricLock(it) },
                                onClearAllData = { rootViewModel.clearAllUserData() },
                            )
                        }
                    }
                }
            }

            entry<TestIntroRoute> { key ->
                val item = manifest.find { it.id == key.testId }
                val session = sessions.find { it.testId == key.testId }
                if (item != null) {
                    TestIntroScreen(
                        item = item,
                        existingSession = session,
                        onBack = { backStack.removeLastOrNull() },
                        onStartOrResume = {
                            backStack.add(TestRunnerRoute(key.testId))
                        },
                        onRestartFresh = {
                            scope.launch {
                                rootViewModel.deleteSession(key.testId)
                                backStack.add(TestRunnerRoute(key.testId))
                            }
                        },
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            entry<TestRunnerRoute> { key ->
                val runnerVm: TestRunnerViewModel = viewModel(
                    key = "runner_${key.testId}",
                    factory = TestRunnerViewModel.factory(
                        testId = key.testId,
                        assetsRepo = app.assetsRepository,
                        dbRepo = app.databaseRepository,
                        prefsRepo = app.preferencesRepository,
                    ),
                )
                TestRunnerScreen(
                    viewModel = runnerVm,
                    onExitToHome = {
                        backStack.clear()
                        backStack.add(MainHomeRoute)
                    },
                    onCompletedResult = { resultId ->
                        backStack.clear()
                        backStack.add(MainHomeRoute)
                        backStack.add(TestResultRoute(resultId))
                    },
                )
            }

            entry<TestResultRoute> { key ->
                var loadedResult by remember(key.resultId) { mutableStateOf<TestResult?>(null) }
                LaunchedEffect(key.resultId) {
                    loadedResult = rootViewModel.getResultById(key.resultId)
                }
                val r = loadedResult
                if (r == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    TestResultScreen(
                        result = r,
                        onBack = { backStack.removeLastOrNull() },
                        onGoHome = {
                            backStack.clear()
                            backStack.add(MainHomeRoute)
                        },
                    )
                }
            }
        },
    )
}
