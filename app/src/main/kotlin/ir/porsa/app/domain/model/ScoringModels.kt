package ir.porsa.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ChartKind {
    RADAR,
    BIPOLAR_BARS,
    NORMAL_CURVE,
    HORIZONTAL_BARS,
}

@Serializable
data class SubscaleScore(
    val key: String,
    val label: String,
    val rawValue: Double,
    val maxValue: Double,
    val normalizedPercent: Double, // 0..100
    val secondaryText: String = "",
    val isAlert: Boolean = false,
)

@Serializable
data class BipolarAxisScore(
    val dimension: String,
    val leftCode: String,
    val leftLabel: String,
    val leftCount: Int,
    val rightCode: String,
    val rightLabel: String,
    val rightCount: Int,
    val pciPercent: Int,
    val clarityLabel: String,
)

@Serializable
data class TestResult(
    val id: Long = 0L,
    val testId: String,
    val testTitle: String,
    val shortCode: String,
    val completedAtMillis: Long,
    val primaryScoreDisplay: String,
    val primaryLabel: String,
    val numericSummaryScore: Double,
    val classificationTitle: String,
    val scientificSummary: String,
    val recommendations: List<String>,
    val chartKind: ChartKind,
    val subscales: List<SubscaleScore>,
    val bipolarAxes: List<BipolarAxisScore> = emptyList(),
    val secondaryMetrics: List<Pair<String, String>> = emptyList(),
    val hasClinicalCrisisAlert: Boolean = false,
    val clinicalCrisisMessage: String? = null,
    val isClinicalTest: Boolean = false,
)

data class InProgressSession(
    val testId: String,
    val currentQuestionIndex: Int,
    val answers: Map<Int, Int>,
    val remainingSeconds: Int?,
    val updatedAtMillis: Long,
)

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val biometricLockEnabled: Boolean = false,
    val autoAdvanceEnabled: Boolean = true,
)

sealed interface LoadedTestData {
    data class Mbti(val bundle: MbtiTestBundle) : LoadedTestData
    data class RavenApm(val bundle: RavenApmBundle) : LoadedTestData
    data class Bdi(val bundle: BdiTestBundle) : LoadedTestData
    data class Holland(val bundle: HollandTestBundle) : LoadedTestData
    data class Gardner(val bundle: GardnerTestBundle) : LoadedTestData
    data class Neo(val bundle: NeoTestBundle) : LoadedTestData
    data class BarOn(val bundle: BarOnTestBundle) : LoadedTestData
    data class RavenSpm(val bundle: RavenSpmBundle) : LoadedTestData
    data class Sain(val bundle: SainTestBundle) : LoadedTestData
    data class Pfs(val bundle: PfsTestBundle) : LoadedTestData
}
