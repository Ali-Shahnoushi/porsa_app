package ir.porsa.app.domain.scoring

import ir.porsa.app.domain.model.TestResult
import kotlin.math.roundToInt

data class CrossInsightPackage(
    val id: String,
    val title: String,
    val subtitle: String,
    val requiredTestIds: List<String>,
    val completedTestIds: List<String>,
    val isReady: Boolean,
    val headline: String,
    val synthesis: String,
    val actionItems: List<String>,
)

object CrossTestInsightsEngine {

    fun buildCareerPackage(latestResultsByTestId: Map<String, TestResult>): CrossInsightPackage {
        val req = listOf("mbti", "neo_pir", "holland")
        val done = req.filter { it in latestResultsByTestId }
        val mbti = latestResultsByTestId["mbti"]
        val neo = latestResultsByTestId["neo_pir"]
        val holland = latestResultsByTestId["holland"]

        val isReady = mbti != null && neo != null && holland != null
        if (!isReady) {
            return CrossInsightPackage(
                id = "career_synergy",
                title = "پکیج جامع هدایت شغلی و تحصیلی",
                subtitle = "ترکیب علمی MBTI + NEO PI-R + رغبت‌سنج هالند",
                requiredTestIds = req,
                completedTestIds = done,
                isReady = false,
                headline = "${done.size} از ۳ آزمون تکمیل شده",
                synthesis = "با تکمیل هر سه آزمون تیپ‌شناسی مایرز-بریگز، پنج‌عاملی نئو و رغبت‌سنج هالند، پُرسا تطابق میان شخصیت، گرایش‌های درونی و محیط واقعی کار شما را تحلیل می‌کند.",
                actionItems = emptyList(),
            )
        }

        val mbtiType = mbti.primaryScoreDisplay
        val hollandCode = holland.primaryScoreDisplay
        val neoC = neo.subscales.find { it.key == "C" }?.rawValue?.roundToInt() ?: 50
        val neoO = neo.subscales.find { it.key == "O" }?.rawValue?.roundToInt() ?: 50
        val neoE = neo.subscales.find { it.key == "E" }?.rawValue?.roundToInt() ?: 50

        val actions = buildList {
            add("تیپ $mbtiType در کنار کد شغلی $hollandCode نشان‌دهنده هم‌راستایی طبیعی با نقش‌هایی است که نیازمند ترکیب شناخت فردی و مهارت‌های کد ${hollandCode.firstOrNull() ?: ""} هستند.")
            if (neoC >= 55) {
                add("نمره T=${neoC} در وجدانی‌بودن (C) نشان می‌دهد در مسیرهای ساختاریافته، مدیریت پروژه و نقش‌های نیازمند دقت و پیگیری مستمر عملکرد درخشانی خواهید داشت.")
            } else {
                add("با نمره T=${neoC} در وجدانی‌بودن، انتخاب محیط‌هایی با بازخورد کوتاه‌مدت و تنوع وظایف به حفظ انگیزه شغلی شما کمک می‌کند.")
            }
            if (neoO >= 55) {
                add("گشودگی بالا (T=$neoO) شما را برای حوزه‌های نوآوری، پژوهش، طراحی و حل مسائل غیرتکراری آماده می‌سازد.")
            }
            if (neoE >= 55 && (hollandCode.contains("E") || hollandCode.contains("S"))) {
                add("برون‌گرایی (T=$neoE) و گرایش‌های اجتماعی/متهور هالند، پتانسیل بالایی در رهبری تیم، مذاکره و شبکه‌سازی ایجاد می‌کند.")
            }
        }

        return CrossInsightPackage(
            id = "career_synergy",
            title = "پکیج جامع هدایت شغلی و تحصیلی",
            subtitle = "ترکیب علمی MBTI + NEO PI-R + رغبت‌سنج هالند",
            requiredTestIds = req,
            completedTestIds = done,
            isReady = true,
            headline = "تطابق تیپ $mbtiType با کد شغلی $hollandCode",
            synthesis = "تحلیل یکپارچه شخصیت و علایق شما نشان می‌دهد بهترین بازدهی شغلی در تقاطع تیپ $mbtiType، کد سه‌حرفی $hollandCode و پروفایل نئو (گشودگی T=$neoO، وجدان‌کاری T=$neoC) شکل می‌گیرد.",
            actionItems = actions,
        )
    }

    fun buildMarriagePackage(latestResultsByTestId: Map<String, TestResult>): CrossInsightPackage {
        val req = listOf("neo_pir", "baron_eq", "pfs")
        val done = req.filter { it in latestResultsByTestId }
        val neo = latestResultsByTestId["neo_pir"]
        val eq = latestResultsByTestId["baron_eq"]
        val pfs = latestResultsByTestId["pfs"]

        val isReady = neo != null && eq != null && pfs != null
        if (!isReady) {
            return CrossInsightPackage(
                id = "marriage_readiness",
                title = "پکیج آمادگی عاطفی و ازدواج",
                subtitle = "ترکیب علمی NEO PI-R + هوش هیجانی بارآن + مقیاس PFS",
                requiredTestIds = req,
                completedTestIds = done,
                isReady = false,
                headline = "${done.size} از ۳ آزمون تکمیل شده",
                synthesis = "ترکیب ثبات هیجانی و توافق‌پذیری نئو، بهره هوش هیجانی بارآن و نقاط قرمز مقیاس ترس‌های پیش از ازدواج، تصویر دقیقی از آمادگی و بلوغ عاطفی ارائه می‌دهد.",
                actionItems = emptyList(),
            )
        }

        val neoN = neo.subscales.find { it.key == "N" }?.rawValue?.roundToInt() ?: 50
        val neoA = neo.subscales.find { it.key == "A" }?.rawValue?.roundToInt() ?: 50
        val eqScore = eq.numericSummaryScore.roundToInt()
        val pfsRedFlags = pfs.subscales.filter { it.isAlert }

        val actions = buildList {
            add("بهره هوش هیجانی شما (EQ = $eqScore) در کنار توافق‌پذیری (T=$neoA) و ثبات هیجانی (N: T=$neoN) پایه ارتباطی و مدیریت تعارض شما را شکل می‌دهد.")
            if (neoN >= 58) {
                add("با توجه به حساسیت هیجانی در عامل N (T=$neoN)، توافق بر سر شیوه‌های گفت‌وگوی آرام در زمان اختلاف پیش از ازدواج بسیار کلیدی است.")
            }
            if (eqScore >= 110) {
                add("سطح مطلوب هوش هیجانی ($eqScore) ظرفیت همدلی، تنظیم هیجان و تاب‌آوری بالایی در مواجهه با چالش‌های زندگی مشترک فراهم می‌کند.")
            }
            if (pfsRedFlags.isNotEmpty()) {
                add("نقاط قرمز فعال در مقیاس PFS (${pfsRedFlags.joinToString("، ") { it.label }}) باید محور اصلی جلسات مشاوره پیش از ازدواج قرار گیرند.")
            } else {
                add("در مقیاس PFS هیچ عامل بحرانی (نقطه قرمز) ثبت نشده است که نشان‌دهنده آمادگی ذهنی متعادل برای گفت‌وگوی شفاف است.")
            }
        }

        return CrossInsightPackage(
            id = "marriage_readiness",
            title = "پکیج آمادگی عاطفی و ازدواج",
            subtitle = "ترکیب علمی NEO PI-R + هوش هیجانی بارآن + مقیاس PFS",
            requiredTestIds = req,
            completedTestIds = done,
            isReady = true,
            headline = "EQ $eqScore | توافق‌پذیری T=$neoA | ${pfsRedFlags.size} نقطه قرمز",
            synthesis = "برآیند هوش هیجانی ($eqScore)، شاخص‌های شخصیتی نئو و ارزیابی گاموفوبیا (${pfs.primaryScoreDisplay}) تصویر جامعی از نقاط اتکا و موانع نیازمند گفت‌وگو در مسیر ازدواج شما ارائه می‌دهد.",
            actionItems = actions,
        )
    }
}
