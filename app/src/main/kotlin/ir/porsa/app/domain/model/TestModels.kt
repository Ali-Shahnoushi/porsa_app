package ir.porsa.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class TestCategory {
    PERSONALITY,
    INTELLIGENCE,
    CAREER,
    CLINICAL,
    MARRIAGE,
}

@Serializable
data class TestManifestItem(
    val id: String,
    val title: String,
    val shortCode: String,
    val category: TestCategory,
    val categoryTitle: String,
    val questionCount: Int,
    val estimatedMinutes: Int,
    val assetFile: String,
    val coverRes: String,
    val subtitle: String,
    val scientificNote: String,
    val isClinical: Boolean = false,
)

@Serializable
data class MbtiOption(
    val text: String,
    val pole: String,
)

@Serializable
data class MbtiQuestion(
    val id: Int,
    val dimension: String,
    val optionA: MbtiOption,
    val optionB: MbtiOption,
)

@Serializable
data class MbtiProfile(
    val type: String,
    val title: String,
    val traits: String,
    val careers: String,
    val growthStrategy: String,
)

@Serializable
data class MbtiTestBundle(
    val id: String,
    val title: String,
    val questions: List<MbtiQuestion>,
    val profiles: List<MbtiProfile>,
)

@Serializable
data class LikertQuestion(
    val id: Int,
    val subscale: String,
    val text: String,
    val isReversed: Boolean = false,
    val isOfficialClinical: Boolean = true,
)

@Serializable
data class HollandProfile(
    val code: String,
    val identity: String,
    val careers: String,
    val optimization: String,
)

@Serializable
data class HollandTestBundle(
    val id: String,
    val title: String,
    val questions: List<LikertQuestion>,
    val profiles: List<HollandProfile>,
)

@Serializable
data class GardnerProfile(
    val domain: String,
    val learningStyle: String,
    val careers: String,
)

@Serializable
data class GardnerTestBundle(
    val id: String,
    val title: String,
    val questions: List<LikertQuestion>,
    val profiles: List<GardnerProfile>,
)

@Serializable
data class NeoLevel(
    val tRange: String,
    val category: String,
    val strategy: String,
)

@Serializable
data class NeoTestBundle(
    val id: String,
    val title: String,
    val questions: List<LikertQuestion>,
    val levels: List<NeoLevel>,
)

@Serializable
data class BarOnLevel(
    val eqRange: String,
    val level: String,
    val interpretation: String,
)

@Serializable
data class BarOnTestBundle(
    val id: String,
    val title: String,
    val mean: Double,
    val stdDev: Double,
    val questions: List<LikertQuestion>,
    val levels: List<BarOnLevel>,
)

@Serializable
data class BdiOption(
    val score: Int,
    val text: String,
)

@Serializable
data class BdiQuestion(
    val id: Int,
    val subscale: String,
    val isOfficialClinical: Boolean,
    val stem: String? = null,
    val options: List<BdiOption>,
)

@Serializable
data class BdiLevel(
    val scoreRange: String,
    val severity: String,
    val functioning: String,
    val intervention: String,
)

@Serializable
data class BdiTestBundle(
    val id: String,
    val title: String,
    val questions: List<BdiQuestion>,
    val levels: List<BdiLevel>,
)

@Serializable
data class RavenQuestion(
    val id: Int,
    val set: String,
    val imageAsset: String,
    val correctOption: String,
    val logicExplanation: String,
)

@Serializable
data class RavenApmNorm(
    val rawRange: String,
    val iqRange: String,
    val percentile: String,
    val level: String,
    val strategy: String,
)

@Serializable
data class RavenApmBundle(
    val id: String,
    val title: String,
    val timeLimitSeconds: Int,
    val mean: Double,
    val stdDev: Double,
    val questions: List<RavenQuestion>,
    val norms: List<RavenApmNorm>,
)

@Serializable
data class RavenSpmNorm(
    val raw60Range: String,
    val percentile: String,
    val grade: String,
    val iqRange: String,
    val interpretation: String,
)

@Serializable
data class RavenSpmBundle(
    val id: String,
    val title: String,
    val timeLimitSeconds: Int,
    val questions: List<RavenQuestion>,
    val norms: List<RavenSpmNorm>,
)

@Serializable
data class SainLevel(
    val scoreRange: String,
    val severity: String,
    val strategy: String,
)

@Serializable
data class SainTestBundle(
    val id: String,
    val title: String,
    val questions: List<LikertQuestion>,
    val levels: List<SainLevel>,
)

@Serializable
data class PfsLevel(
    val scoreRange: String,
    val percentRange: String,
    val level: String,
    val approach: String,
)

@Serializable
data class PfsTestBundle(
    val id: String,
    val title: String,
    val questions: List<LikertQuestion>,
    val levels: List<PfsLevel>,
)
