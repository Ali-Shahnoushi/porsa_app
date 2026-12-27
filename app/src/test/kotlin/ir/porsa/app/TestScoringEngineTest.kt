package ir.porsa.app

import ir.porsa.app.domain.model.*
import ir.porsa.app.domain.scoring.TestScoringEngine
import org.junit.Assert.*
import org.junit.Test

class TestScoringEngineTest {

    @Test
    fun mbtiScoring_computesFourLetterCodeAndPci() {
        val questions = buildList {
            for (i in 1..20) add(MbtiQuestion(i, "E/I", MbtiOption("A", "E"), MbtiOption("B", "I")))
            for (i in 21..40) add(MbtiQuestion(i, "S/N", MbtiOption("A", "S"), MbtiOption("B", "N")))
            for (i in 41..60) add(MbtiQuestion(i, "T/F", MbtiOption("A", "T"), MbtiOption("B", "F")))
            for (i in 61..80) add(MbtiQuestion(i, "J/P", MbtiOption("A", "J"), MbtiOption("B", "P")))
        }
        val answers = buildMap {
            for (i in 1..20) put(i, if (i <= 16) 1 else 0) // 16 I, 4 E -> I, PCI=60
            for (i in 21..40) put(i, 1) // 20 N -> N, PCI=100
            for (i in 41..60) put(i, 0) // 20 T -> T, PCI=100
            for (i in 61..80) put(i, 0) // 20 J -> J, PCI=100
        }
        val bundle = MbtiTestBundle(
            id = "mbti",
            title = "MBTI",
            questions = questions,
            profiles = listOf(MbtiProfile("INTJ", "طراح راهبردی", "ساختارشکن", "معماری سامانه", "تعامل")),
        )
        val result = TestScoringEngine.scoreMbti(bundle, answers)
        assertEquals("INTJ", result.primaryScoreDisplay)
        assertEquals(60, result.bipolarAxes[0].pciPercent)
        assertEquals(100, result.bipolarAxes[1].pciPercent)
    }

    @Test
    fun bdiScoring_triggersClinicalCrisisOnItem9Score2Or3() {
        val questions = (1..80).map { id ->
            BdiQuestion(
                id = id,
                subscale = if (id == 9) "ایده‌پردازی خودکشی (!)" else "نشانه",
                isOfficialClinical = id <= 21,
                stem = null,
                options = (0..3).map { BdiOption(it, "گزینه $it") },
            )
        }
        val bundle = BdiTestBundle(
            id = "bdi_ii",
            title = "BDI-II+",
            questions = questions,
            levels = listOf(
                BdiLevel("0..13", "طبیعی", "عادی", "پایش"),
                BdiLevel("14..19", "خفیف", "افت خفیف", "فعال‌سازی"),
                BdiLevel("20..28", "متوسط", "اختلال", "CBT"),
                BdiLevel("29..63", "شدید", "افت شدید", "فوری"),
            ),
        )
        val answers = (1..80).associateWith { if (it == 9) 2 else 0 }
        val result = TestScoringEngine.scoreBdi(bundle, answers)
        assertTrue(result.hasClinicalCrisisAlert)
        assertNotNull(result.clinicalCrisisMessage)
        assertEquals(2.0, result.numericSummaryScore, 0.01)
    }

    @Test
    fun neoScoring_appliesReverseFormulaFourMinusX() {
        val questions = listOf(
            LikertQuestion(1, "N1: اضطراب", "q1", isReversed = false),
            LikertQuestion(2, "N1: اضطراب", "q2", isReversed = true),
            LikertQuestion(3, "C1: کفایت", "q3", isReversed = true),
        )
        val bundle = NeoTestBundle("neo_pir", "NEO", questions, emptyList())
        // q1=4 -> 4; q2=0 (reversed -> 4-0=4); so N raw=8; C: q3=4 (reversed -> 0)
        val result = TestScoringEngine.scoreNeo(bundle, mapOf(1 to 4, 2 to 0, 3 to 4))
        val nSub = result.subscales.first { it.key == "N" }
        assertTrue(nSub.secondaryText.contains("خام 8/۷۲"))
        val cSub = result.subscales.first { it.key == "C" }
        assertTrue(cSub.secondaryText.contains("خام 0/۷۲"))
    }

    @Test
    fun baronScoring_appliesReverseFormulaSixMinusX() {
        val questions = listOf(
            LikertQuestion(1, "خودآگاهی هیجانی", "q1", isReversed = false),
            LikertQuestion(2, "خودآگاهی هیجانی", "q2", isReversed = true),
        )
        val bundle = BarOnTestBundle("baron_eq", "Bar-On", 316.0, 44.0, questions, emptyList())
        // q1=5 -> 5; q2=1 (reversed -> 6-1=5). Total=10
        val result = TestScoringEngine.scoreBarOn(bundle, mapOf(1 to 5, 2 to 1))
        assertTrue(result.scientificSummary.contains("10 از ۴۵۰"))
    }

    @Test
    fun pfsScoring_flagsRedFactorsAt29OrAbove() {
        val questions = (1..16).map { id ->
            val factor = if (id <= 8) "تکانه‌های محیطی" else "فشار خانواده"
            LikertQuestion(id, factor, "q$id")
        }
        val bundle = PfsTestBundle("pfs", "PFS", questions, emptyList())
        val answers = (1..16).associateWith { if (it <= 8) 4 else 1 } // Factor 1 = 32 (>=29 red flag), Factor 2 = 8
        val result = TestScoringEngine.scorePfs(bundle, answers)
        val redFlags = result.subscales.filter { it.isAlert }
        assertEquals(1, redFlags.size)
        assertEquals("تکانه‌های محیطی", redFlags.first().key)
    }
}
