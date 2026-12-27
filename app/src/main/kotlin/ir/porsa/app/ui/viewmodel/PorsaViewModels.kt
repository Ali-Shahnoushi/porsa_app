package ir.porsa.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ir.porsa.app.data.assets.TestAssetsRepository
import ir.porsa.app.data.local.PorsaDatabaseRepository
import ir.porsa.app.data.local.UserPreferencesRepository
import ir.porsa.app.domain.model.*
import ir.porsa.app.domain.scoring.CrossInsightPackage
import ir.porsa.app.domain.scoring.CrossTestInsightsEngine
import ir.porsa.app.domain.scoring.TestScoringEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AppRootViewModel(
    private val assetsRepo: TestAssetsRepository,
    private val dbRepo: PorsaDatabaseRepository,
    private val prefsRepo: UserPreferencesRepository,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    private val _manifest = MutableStateFlow<List<TestManifestItem>>(emptyList())
    val manifest: StateFlow<List<TestManifestItem>> = _manifest.asStateFlow()

    val sessions: StateFlow<List<InProgressSession>> = dbRepo.sessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val results: StateFlow<List<TestResult>> = dbRepo.resultsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val careerInsight: StateFlow<CrossInsightPackage> = results
        .map { list ->
            val latestByTest = list.groupBy { it.testId }.mapValues { it.value.first() }
            CrossTestInsightsEngine.buildCareerPackage(latestByTest)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            CrossTestInsightsEngine.buildCareerPackage(emptyMap()),
        )

    val marriageInsight: StateFlow<CrossInsightPackage> = results
        .map { list ->
            val latestByTest = list.groupBy { it.testId }.mapValues { it.value.first() }
            CrossTestInsightsEngine.buildMarriagePackage(latestByTest)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            CrossTestInsightsEngine.buildMarriagePackage(emptyMap()),
        )

    init {
        viewModelScope.launch {
            _manifest.value = assetsRepo.getManifest()
        }
    }

    fun setOnboardingCompleted(theme: ThemePreference) {
        viewModelScope.launch {
            prefsRepo.setThemePreference(theme)
            prefsRepo.setOnboardingCompleted(true)
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { prefsRepo.setThemePreference(theme) }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBiometricLock(enabled) }
    }

    fun setAutoAdvance(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoAdvance(enabled) }
    }

    fun deleteSession(testId: String) {
        viewModelScope.launch { dbRepo.deleteSession(testId) }
    }

    fun clearAllUserData() {
        viewModelScope.launch { dbRepo.clearAllUserData() }
    }

    suspend fun getResultById(id: Long): TestResult? = dbRepo.getResultById(id)

    companion object {
        fun factory(
            assetsRepo: TestAssetsRepository,
            dbRepo: PorsaDatabaseRepository,
            prefsRepo: UserPreferencesRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AppRootViewModel(assetsRepo, dbRepo, prefsRepo) as T
            }
        }
    }
}

sealed interface RunnerQuestion {
    val id: Int
    val subscaleLabel: String

    data class Mbti(val q: MbtiQuestion) : RunnerQuestion {
        override val id: Int get() = q.id
        override val subscaleLabel: String get() = "بُعد ${q.dimension}"
    }

    data class Likert(
        val q: LikertQuestion,
        val options: List<Pair<Int, String>>,
    ) : RunnerQuestion {
        override val id: Int get() = q.id
        override val subscaleLabel: String get() = q.subscale
    }

    data class Bdi(val q: BdiQuestion) : RunnerQuestion {
        override val id: Int get() = q.id
        override val subscaleLabel: String get() = q.subscale
    }

    data class Raven(val q: RavenQuestion) : RunnerQuestion {
        override val id: Int get() = q.id
        override val subscaleLabel: String get() = "ماتریس ${q.set}"
    }
}

data class TestRunnerUiState(
    val isLoading: Boolean = true,
    val testId: String = "",
    val testTitle: String = "",
    val questions: List<RunnerQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val answers: Map<Int, Int> = emptyMap(),
    val remainingSeconds: Int? = null,
    val autoAdvanceEnabled: Boolean = true,
    val isSubmitting: Boolean = false,
)

class TestRunnerViewModel(
    private val testId: String,
    private val assetsRepo: TestAssetsRepository,
    private val dbRepo: PorsaDatabaseRepository,
    private val prefsRepo: UserPreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TestRunnerUiState(testId = testId))
    val uiState: StateFlow<TestRunnerUiState> = _uiState.asStateFlow()

    private var loadedTestData: LoadedTestData? = null
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            val bundle = assetsRepo.loadTest(testId)
            loadedTestData = bundle
            val existingSession = dbRepo.getSession(testId)

            val (title, questions, defaultTimer) = buildRunnerItems(bundle)
            val startIndex = (existingSession?.currentQuestionIndex ?: 0)
                .coerceIn(0, (questions.size - 1).coerceAtLeast(0))
            val timerSec = existingSession?.remainingSeconds ?: defaultTimer

            _uiState.value = TestRunnerUiState(
                isLoading = false,
                testId = testId,
                testTitle = title,
                questions = questions,
                currentIndex = startIndex,
                answers = existingSession?.answers ?: emptyMap(),
                remainingSeconds = timerSec,
                autoAdvanceEnabled = prefs.autoAdvanceEnabled,
            )

            if (timerSec != null && timerSec > 0) {
                startCountdown()
            }
        }
    }

    private fun startCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _uiState.value
                val rem = current.remainingSeconds ?: break
                if (rem <= 1) {
                    _uiState.update { it.copy(remainingSeconds = 0) }
                    break
                } else {
                    val nextSec = rem - 1
                    _uiState.update { it.copy(remainingSeconds = nextSec) }
                    if (nextSec % 10 == 0) {
                        persistProgressSync()
                    }
                }
            }
        }
    }

    fun selectAnswer(questionId: Int, value: Int, onAutoCompleteReady: ((Long) -> Unit)? = null) {
        val state = _uiState.value
        val updatedAnswers = state.answers.toMutableMap().apply { put(questionId, value) }
        _uiState.update { it.copy(answers = updatedAnswers) }
        persistProgressAsync()

        if (state.autoAdvanceEnabled) {
            viewModelScope.launch {
                delay(280L)
                val latest = _uiState.value
                if (latest.currentIndex < latest.questions.lastIndex) {
                    _uiState.update { it.copy(currentIndex = it.currentIndex + 1) }
                    persistProgressAsync()
                } else if (latest.answers.size == latest.questions.size && onAutoCompleteReady != null) {
                    val id = submitTest()
                    if (id > 0) onAutoCompleteReady(id)
                }
            }
        }
    }

    fun goToNext() {
        _uiState.update {
            if (it.currentIndex < it.questions.lastIndex) it.copy(currentIndex = it.currentIndex + 1) else it
        }
        persistProgressAsync()
    }

    fun goToPrevious() {
        _uiState.update {
            if (it.currentIndex > 0) it.copy(currentIndex = it.currentIndex - 1) else it
        }
        persistProgressAsync()
    }

    fun jumpToQuestion(index: Int) {
        _uiState.update {
            it.copy(currentIndex = index.coerceIn(0, (it.questions.size - 1).coerceAtLeast(0)))
        }
        persistProgressAsync()
    }

    suspend fun submitTest(): Long {
        val bundle = loadedTestData ?: return -1L
        val state = _uiState.value
        if (state.isSubmitting) return -1L
        _uiState.update { it.copy(isSubmitting = true) }
        timerJob?.cancel()

        val result = TestScoringEngine.score(bundle, state.answers)
        val resultId = dbRepo.insertResult(result)
        dbRepo.deleteSession(testId)
        _uiState.update { it.copy(isSubmitting = false) }
        return resultId
    }

    fun persistProgressOnExit() {
        persistProgressAsync()
    }

    private fun persistProgressAsync() {
        viewModelScope.launch { persistProgressSync() }
    }

    private suspend fun persistProgressSync() {
        val s = _uiState.value
        if (s.isLoading || s.isSubmitting || s.answers.isEmpty()) return
        dbRepo.saveSession(
            InProgressSession(
                testId = s.testId,
                currentQuestionIndex = s.currentIndex,
                answers = s.answers,
                remainingSeconds = s.remainingSeconds,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }

    private fun buildRunnerItems(bundle: LoadedTestData): Triple<String, List<RunnerQuestion>, Int?> {
        val likert1to5Agreement = listOf(
            1 to "کاملاً مخالفم",
            2 to "مخالفم",
            3 to "نظری ندارم / تاحدی",
            4 to "موافقم",
            5 to "کاملاً موافقم",
        )
        val likert1to5Interest = listOf(
            1 to "کاملاً بی‌علاقه",
            2 to "کم‌علاقه",
            3 to "متوسط",
            4 to "علاقه‌مند",
            5 to "بسیار علاقه‌مند",
        )
        val likert0to4Agreement = listOf(
            0 to "کاملاً مخالفم",
            1 to "مخالفم",
            2 to "بی‌تفاوت / نظری ندارم",
            3 to "موافقم",
            4 to "کاملاً موافقم",
        )
        val likert0to4Frequency = listOf(
            0 to "اصلاً",
            1 to "اندک",
            2 to "تاحدی",
            3 to "زیاد",
            4 to "فوق‌العاده شدید",
        )

        return when (bundle) {
            is LoadedTestData.Mbti -> Triple(
                bundle.bundle.title,
                bundle.bundle.questions.map { RunnerQuestion.Mbti(it) },
                null,
            )
            is LoadedTestData.RavenApm -> Triple(
                bundle.bundle.title,
                bundle.bundle.questions.map { RunnerQuestion.Raven(it) },
                bundle.bundle.timeLimitSeconds,
            )
            is LoadedTestData.Bdi -> Triple(
                bundle.bundle.title,
                bundle.bundle.questions.map { RunnerQuestion.Bdi(it) },
                null,
            )
            is LoadedTestData.Holland -> Triple(
                bundle.bundle.title,
                bundle.bundle.questions.map { RunnerQuestion.Likert(it, likert1to5Interest) },
                null,
            )
            is LoadedTestData.Gardner -> Triple(
                bundle.bundle.title,
                bundle.bundle.questions.map { RunnerQuestion.Likert(it, likert1to5Agreement) },
                null,
            )
            is LoadedTestData.Neo -> Triple(
                bundle.bundle.title,
                bundle.bundle.questions.map { RunnerQuestion.Likert(it, likert0to4Agreement) },
                null,
            )
            is LoadedTestData.BarOn -> Triple(
                bundle.bundle.title,
                bundle.bundle.questions.map { RunnerQuestion.Likert(it, likert1to5Agreement) },
                null,
            )
            is LoadedTestData.RavenSpm -> Triple(
                bundle.bundle.title,
                bundle.bundle.questions.map { RunnerQuestion.Raven(it) },
                bundle.bundle.timeLimitSeconds,
            )
            is LoadedTestData.Sain -> Triple(
                bundle.bundle.title,
                bundle.bundle.questions.map { RunnerQuestion.Likert(it, likert0to4Frequency) },
                null,
            )
            is LoadedTestData.Pfs -> Triple(
                bundle.bundle.title,
                bundle.bundle.questions.map { RunnerQuestion.Likert(it, likert1to5Agreement) },
                null,
            )
        }
    }

    companion object {
        fun factory(
            testId: String,
            assetsRepo: TestAssetsRepository,
            dbRepo: PorsaDatabaseRepository,
            prefsRepo: UserPreferencesRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TestRunnerViewModel(testId, assetsRepo, dbRepo, prefsRepo) as T
            }
        }
    }
}
