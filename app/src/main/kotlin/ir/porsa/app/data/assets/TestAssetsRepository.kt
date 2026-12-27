package ir.porsa.app.data.assets

import android.content.Context
import ir.porsa.app.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class TestAssetsRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private var cachedManifest: List<TestManifestItem>? = null

    suspend fun getManifest(): List<TestManifestItem> = withContext(Dispatchers.IO) {
        cachedManifest?.let { return@withContext it }
        val text = context.assets.open("tests/tests_manifest.json").bufferedReader().use { it.readText() }
        json.decodeFromString<List<TestManifestItem>>(text).also { cachedManifest = it }
    }

    suspend fun loadTest(testId: String): LoadedTestData = withContext(Dispatchers.IO) {
        when (testId) {
            "mbti" -> LoadedTestData.Mbti(decode("tests/mbti.json"))
            "raven_apm" -> LoadedTestData.RavenApm(decode("tests/raven_apm.json"))
            "bdi_ii" -> LoadedTestData.Bdi(decode("tests/bdi_ii.json"))
            "holland" -> LoadedTestData.Holland(decode("tests/holland.json"))
            "gardner_mii" -> LoadedTestData.Gardner(decode("tests/gardner_mii.json"))
            "neo_pir" -> LoadedTestData.Neo(decode("tests/neo_pir.json"))
            "baron_eq" -> LoadedTestData.BarOn(decode("tests/baron_eq.json"))
            "raven_spm" -> LoadedTestData.RavenSpm(decode("tests/raven_spm.json"))
            "sain_spin" -> LoadedTestData.Sain(decode("tests/sain_spin.json"))
            "pfs" -> LoadedTestData.Pfs(decode("tests/pfs.json"))
            else -> throw IllegalArgumentException("Unknown testId: $testId")
        }
    }

    private inline fun <reified T> decode(assetPath: String): T {
        val raw = context.assets.open(assetPath).bufferedReader().use { it.readText() }
        return json.decodeFromString(raw)
    }
}
