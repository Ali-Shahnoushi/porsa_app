package ir.porsa.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object SplashRoute : NavKey
@Serializable data object OnboardingRoute : NavKey
@Serializable data object MainHomeRoute : NavKey
@Serializable data class TestIntroRoute(val testId: String) : NavKey
@Serializable data class TestRunnerRoute(val testId: String) : NavKey
@Serializable data class TestResultRoute(val resultId: Long) : NavKey
