package ir.porsa.app

import ir.porsa.app.domain.model.*
import ir.porsa.app.domain.scoring.TestScoringEngine
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AssetJsonIntegrationTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun readAsset(relativePath: String): String {
        val candidates = listOf(
            File("src/main/assets/$relativePath"),
            File("app/src/main/assets/$relativePath"),
        )
        val file = candidates.first { it.exists() }
        return file.readText(Charsets.UTF_8)
    }

    @Test
    fun allTenAssetsAndManifestParseAndScoreCleanly() {
        val manifest = json.decodeFromString<List<TestManifestItem>>(readAsset("tests/tests_manifest.json"))
        assertEquals(10, manifest.size)
        assertEquals(720, manifest.sumOf { it.questionCount })

        val mbti = json.decodeFromString<MbtiTestBundle>(readAsset("tests/mbti.json"))
        assertEquals(80, mbti.questions.size)
        assertEquals(16, mbti.profiles.size)
        assertEquals(4, TestScoringEngine.scoreMbti(mbti, mbti.questions.associate { it.id to 0 }).bipolarAxes.size)

        val apm = json.decodeFromString<RavenApmBundle>(readAsset("tests/raven_apm.json"))
        assertEquals(36, apm.questions.size)
        assertTrue(TestScoringEngine.scoreRavenApm(apm, emptyMap()).primaryScoreDisplay.startsWith("IQ"))

        val bdi = json.decodeFromString<BdiTestBundle>(readAsset("tests/bdi_ii.json"))
        assertEquals(80, bdi.questions.size)
        assertEquals(21, bdi.questions.count { it.isOfficialClinical })
        assertTrue(TestScoringEngine.scoreBdi(bdi, mapOf(9 to 3)).hasClinicalCrisisAlert)

        val holland = json.decodeFromString<HollandTestBundle>(readAsset("tests/holland.json"))
        assertEquals(72, holland.questions.size)
        assertEquals(6, holland.profiles.size)
        assertEquals(3, TestScoringEngine.scoreHolland(holland, emptyMap()).primaryScoreDisplay.length)

        val gardner = json.decodeFromString<GardnerTestBundle>(readAsset("tests/gardner_mii.json"))
        assertEquals(90, gardner.questions.size)
        assertEquals(9, gardner.profiles.size)
        assertEquals(9, TestScoringEngine.scoreGardner(gardner, emptyMap()).subscales.size)

        val neo = json.decodeFromString<NeoTestBundle>(readAsset("tests/neo_pir.json"))
        assertEquals(90, neo.questions.size)
        assertEquals(30, neo.questions.count { it.isReversed })
        assertEquals(5, TestScoringEngine.scoreNeo(neo, emptyMap()).subscales.size)

        val baron = json.decodeFromString<BarOnTestBundle>(readAsset("tests/baron_eq.json"))
        assertEquals(90, baron.questions.size)
        assertEquals(30, baron.questions.count { it.isReversed })
        assertEquals(20, TestScoringEngine.scoreBarOn(baron, emptyMap()).subscales.size)

        val spm = json.decodeFromString<RavenSpmBundle>(readAsset("tests/raven_spm.json"))
        assertEquals(30, spm.questions.size)
        assertEquals(5, TestScoringEngine.scoreRavenSpm(spm, emptyMap()).subscales.size)

        val sain = json.decodeFromString<SainTestBundle>(readAsset("tests/sain_spin.json"))
        assertEquals(72, sain.questions.size)
        assertEquals(17, sain.questions.count { it.isOfficialClinical })
        assertTrue(TestScoringEngine.scoreSain(sain, emptyMap()).isClinicalTest)

        val pfs = json.decodeFromString<PfsTestBundle>(readAsset("tests/pfs.json"))
        assertEquals(80, pfs.questions.size)
        assertEquals(10, TestScoringEngine.scorePfs(pfs, emptyMap()).subscales.size)
    }
}
