package ir.porsa.app.domain.scoring

import ir.porsa.app.domain.model.*
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object TestScoringEngine {

    fun score(
        testData: LoadedTestData,
        answers: Map<Int, Int>,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): TestResult = when (testData) {
        is LoadedTestData.Mbti -> scoreMbti(testData.bundle, answers, completedAtMillis)
        is LoadedTestData.RavenApm -> scoreRavenApm(testData.bundle, answers, completedAtMillis)
        is LoadedTestData.Bdi -> scoreBdi(testData.bundle, answers, completedAtMillis)
        is LoadedTestData.Holland -> scoreHolland(testData.bundle, answers, completedAtMillis)
        is LoadedTestData.Gardner -> scoreGardner(testData.bundle, answers, completedAtMillis)
        is LoadedTestData.Neo -> scoreNeo(testData.bundle, answers, completedAtMillis)
        is LoadedTestData.BarOn -> scoreBarOn(testData.bundle, answers, completedAtMillis)
        is LoadedTestData.RavenSpm -> scoreRavenSpm(testData.bundle, answers, completedAtMillis)
        is LoadedTestData.Sain -> scoreSain(testData.bundle, answers, completedAtMillis)
        is LoadedTestData.Pfs -> scorePfs(testData.bundle, answers, completedAtMillis)
    }

    fun scoreMbti(
        bundle: MbtiTestBundle,
        answers: Map<Int, Int>,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): TestResult {
        val counts = mutableMapOf(
            "E" to 0, "I" to 0,
            "S" to 0, "N" to 0,
            "T" to 0, "F" to 0,
            "J" to 0, "P" to 0,
        )
        for (q in bundle.questions) {
            val choice = answers[q.id] ?: continue
            val pole = if (choice == 0) q.optionA.pole else q.optionB.pole
            counts[pole] = (counts[pole] ?: 0) + 1
        }

        val axesSpec = listOf(
            Triple("E/I", "E" to "برون‌گرایی", "I" to "درون‌گرایی"),
            Triple("S/N", "S" to "حسی", "N" to "شهودی"),
            Triple("T/F", "T" to "منطقی", "F" to "احساسی"),
            Triple("J/P", "J" to "قضاوتی", "P" to "ادراکی"),
        )

        val codeBuilder = StringBuilder()
        val bipolarAxes = mutableListOf<BipolarAxisScore>()
        val subscales = mutableListOf<SubscaleScore>()

        for ((dim, left, right) in axesSpec) {
            val leftCount = counts[left.first] ?: 0
            val rightCount = counts[right.first] ?: 0
            val winner = if (leftCount >= rightCount) left.first else right.first
            codeBuilder.append(winner)
            val totalDim = (leftCount + rightCount).coerceAtLeast(1)
            val pci = ((abs(leftCount - rightCount).toDouble() / 20.0) * 100.0).roundToInt()
            val clarity = when {
                pci <= 25 -> "وضوح خفیف (امکان جابه‌جایی رفتاری)"
                pci <= 50 -> "وضوح معتدل"
                pci <= 75 -> "ترجیح پایدار و واضح"
                else -> "ترجیح بسیار متمرکز و صلب"
            }
            bipolarAxes.add(
                BipolarAxisScore(
                    dimension = dim,
                    leftCode = left.first,
                    leftLabel = left.second,
                    leftCount = leftCount,
                    rightCode = right.first,
                    rightLabel = right.second,
                    rightCount = rightCount,
                    pciPercent = pci,
                    clarityLabel = clarity,
                ),
            )
            val winCount = maxOf(leftCount, rightCount)
            val winLabel = if (winner == left.first) "${left.second} (${left.first})" else "${right.second} (${right.first})"
            subscales.add(
                SubscaleScore(
                    key = winner,
                    label = winLabel,
                    rawValue = pci.toDouble(),
                    maxValue = 100.0,
                    normalizedPercent = (winCount.toDouble() / totalDim) * 100.0,
                    secondaryText = "PCI: $pci٪ — $clarity",
                ),
            )
        }

        val typeCode = codeBuilder.toString()
        val profile = bundle.profiles.find { it.type.equals(typeCode, ignoreCase = true) }

        return TestResult(
            testId = "mbti",
            testTitle = bundle.title,
            shortCode = "MBTI",
            completedAtMillis = completedAtMillis,
            primaryScoreDisplay = typeCode,
            primaryLabel = profile?.title ?: "تیپ شخصیتی",
            numericSummaryScore = bipolarAxes.map { it.pciPercent }.average(),
            classificationTitle = "$typeCode — ${profile?.title ?: ""}".trim(),
            scientificSummary = profile?.traits
                ?: "ترجیحات روانی شما در چهار بعد انرژی، دریافت اطلاعات، تصمیم‌گیری و سبک زندگی سنجیده شد.",
            recommendations = listOfNotNull(
                profile?.careers?.let { "مسیرهای شغلی سازگار: $it" },
                profile?.growthStrategy?.let { "راهکار استراتژیک رشد: $it" },
            ),
            chartKind = ChartKind.BIPOLAR_BARS,
            subscales = subscales,
            bipolarAxes = bipolarAxes,
            secondaryMetrics = bipolarAxes.map {
                "${it.leftCode}/${it.rightCode}" to "PCI ${it.pciPercent}٪"
            },
        )
    }

    fun scoreRavenApm(
        bundle: RavenApmBundle,
        answers: Map<Int, Int>,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): TestResult {
        val optionLetters = listOf("A", "B", "C", "D", "E", "F")
        var rawCorrect = 0
        val ruleStats = mutableMapOf<String, Pair<Int, Int>>() // rule -> correct/total

        for (q in bundle.questions) {
            val selectedIdx = answers[q.id]
            val selectedLetter = selectedIdx?.let { optionLetters.getOrNull(it) }
            val isCorrect = selectedLetter == q.correctOption.uppercase()
            if (isCorrect) rawCorrect++

            val ruleName = classifyRavenRule(q.logicExplanation)
            val prev = ruleStats[ruleName] ?: (0 to 0)
            ruleStats[ruleName] = (prev.first + if (isCorrect) 1 else 0) to (prev.second + 1)
        }

        val z = (rawCorrect - bundle.mean) / bundle.stdDev
        val iq = (100.0 + 15.0 * z).roundToInt().coerceIn(55, 160)
        val percentile = normalCdf(z) * 100.0

        val norm = when {
            rawCorrect >= 34 -> bundle.norms.getOrNull(0)
            rawCorrect >= 28 -> bundle.norms.getOrNull(1)
            rawCorrect >= 17 -> bundle.norms.getOrNull(2)
            rawCorrect >= 12 -> bundle.norms.getOrNull(3)
            else -> bundle.norms.getOrNull(4)
        }

        val subscales = ruleStats.entries.map { (rule, pair) ->
            val pct = if (pair.second > 0) (pair.first.toDouble() / pair.second) * 100.0 else 0.0
            SubscaleScore(
                key = rule,
                label = rule,
                rawValue = pair.first.toDouble(),
                maxValue = pair.second.toDouble(),
                normalizedPercent = pct,
                secondaryText = "${pair.first} از ${pair.second} پاسخ صحیح",
            )
        }

        return TestResult(
            testId = "raven_apm",
            testTitle = bundle.title,
            shortCode = "Raven APM",
            completedAtMillis = completedAtMillis,
            primaryScoreDisplay = "IQ $iq",
            primaryLabel = norm?.level ?: "عملکرد استدلالی",
            numericSummaryScore = iq.toDouble(),
            classificationTitle = "${norm?.level ?: ""} (${norm?.percentile ?: "صدک ${percentile.roundToInt()}"})",
            scientificSummary = "نمره خام شما $rawCorrect از ۳۶ (نمره استاندارد Z = ${"%.2f".format(z)}) است. ضریب هوشی انحرافی محاسبه‌شده بر اساس هنجار بزرگسالان برابر با $iq می‌باشد.",
            recommendations = listOfNotNull(
                norm?.strategy?.let { "راهبرد توسعه شناختی: $it" },
                "برای تقویت هوش سیال، تمرین‌های استدلال انتزاعی چندمتغیره و حل مسائل الگویی توصیه می‌شود.",
            ),
            chartKind = ChartKind.NORMAL_CURVE,
            subscales = subscales,
            secondaryMetrics = listOf(
                "نمره خام" to "$rawCorrect / ۳۶",
                "نمره استاندارد Z" to "%.2f".format(z),
                "صدک تقریبی" to "${percentile.roundToInt()}٪",
            ),
        )
    }

    fun scoreBdi(
        bundle: BdiTestBundle,
        answers: Map<Int, Int>,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): TestResult {
        val officialIds = 1..21
        val cognitiveAffectiveIds = setOf(1, 2, 3, 5, 6, 7, 8, 9, 13, 14)
        val somaticMotivationalIds = setOf(4, 10, 11, 12, 15, 16, 17, 18, 19, 20, 21)

        val officialScore = officialIds.sumOf { answers[it] ?: 0 }
        val extendedScore = (22..80).sumOf { answers[it] ?: 0 }
        val cogScore = cognitiveAffectiveIds.sumOf { answers[it] ?: 0 }
        val somScore = somaticMotivationalIds.sumOf { answers[it] ?: 0 }
        val item9Score = answers[9] ?: 0

        val level = when {
            officialScore <= 13 -> bundle.levels.getOrNull(0)
            officialScore <= 19 -> bundle.levels.getOrNull(1)
            officialScore <= 28 -> bundle.levels.getOrNull(2)
            else -> bundle.levels.getOrNull(3)
        }

        val extendedLabel = when {
            extendedScore <= 44 -> "خفیف (۰ تا ۴۴)"
            extendedScore <= 88 -> "متوسط (۴۵ تا ۸۸)"
            extendedScore <= 132 -> "بالا (۸۹ تا ۱۳۲)"
            else -> "بسیار شدید (۱۳۳ تا ۱۷۷)"
        }

        val crisisAlert = item9Score >= 2
        val crisisMessage = if (crisisAlert) {
            "هشدار حمایتی فوری: پاسخ شما به گویه ۹ (افکار آسیب به خود) نیازمند توجه و گفت‌وگوی فوری با متخصص است. شما تنها نیستید و همین الان می‌توانید با اورژانس اجتماعی (۱۲۳) یا خط مشاوره تلفنی (۴۰۳۰) تماس بگیرید."
        } else if (item9Score == 1) {
            "توجه حمایتی: در گویه ۹ گاهی به افکار ناامیدی یا آسیب اشاره کرده‌اید؛ پیشنهاد می‌شود این احساسات را با یک روان‌شناس بالینی در میان بگذارید."
        } else {
            null
        }

        val subscales = listOf(
            SubscaleScore(
                key = "official",
                label = "نمره رسمی بالینی (گویه‌های ۱ تا ۲۱)",
                rawValue = officialScore.toDouble(),
                maxValue = 63.0,
                normalizedPercent = (officialScore / 63.0) * 100.0,
                secondaryText = "$officialScore از ۶۳ — ${level?.severity ?: ""}",
                isAlert = officialScore >= 20,
            ),
            SubscaleScore(
                key = "cognitive",
                label = "بُعد شناختی–عاطفی",
                rawValue = cogScore.toDouble(),
                maxValue = 30.0,
                normalizedPercent = (cogScore / 30.0) * 100.0,
                secondaryText = "$cogScore از ۳۰",
            ),
            SubscaleScore(
                key = "somatic",
                label = "بُعد جسمانی–انگیزشی",
                rawValue = somScore.toDouble(),
                maxValue = 33.0,
                normalizedPercent = (somScore / 33.0) * 100.0,
                secondaryText = "$somScore از ۳۳",
            ),
            SubscaleScore(
                key = "extended",
                label = "شاخص تکمیلی شناختی–رفتاری (۲۲ تا ۸۰)",
                rawValue = extendedScore.toDouble(),
                maxValue = 177.0,
                normalizedPercent = (extendedScore / 177.0) * 100.0,
                secondaryText = "$extendedScore از ۱۷۷ — $extendedLabel",
                isAlert = extendedScore >= 89,
            ),
        )

        return TestResult(
            testId = "bdi_ii",
            testTitle = bundle.title,
            shortCode = "BDI-II+",
            completedAtMillis = completedAtMillis,
            primaryScoreDisplay = "$officialScore / ۶۳",
            primaryLabel = level?.severity ?: "ارزیابی خلق",
            numericSummaryScore = officialScore.toDouble(),
            classificationTitle = level?.severity ?: "",
            scientificSummary = "${level?.functioning ?: ""} شاخص عمقی شناختی–رفتاری شما (سوالات ۲۲ تا ۸۰) برابر با $extendedScore از ۱۷۷ ($extendedLabel) است. توجه: این آزمون نقش غربالگری دارد و جایگزین تشخیص بالینی نیست.",
            recommendations = listOfNotNull(
                level?.intervention?.let { "برنامه مداخله‌ای پیشنهادی: $it" },
                if (officialScore >= 20) "به دلیل نمره بالاتر از ۲۰ در مقیاس رسمی BDI-II، مراجعه به روان‌شناس بالینی یا روان‌پزشک جهت ارزیابی تخصصی توصیه می‌شود." else null,
            ),
            chartKind = ChartKind.HORIZONTAL_BARS,
            subscales = subscales,
            secondaryMetrics = listOf(
                "نمره رسمی BDI-II" to "$officialScore / ۶۳",
                "شناختی–عاطفی" to "$cogScore / ۳۰",
                "جسمانی–انگیزشی" to "$somScore / ۳۳",
                "شاخص تکمیلی" to "$extendedScore / ۱۷۷",
            ),
            hasClinicalCrisisAlert = crisisAlert || item9Score == 1,
            clinicalCrisisMessage = crisisMessage,
            isClinicalTest = true,
        )
    }

    fun scoreHolland(
        bundle: HollandTestBundle,
        answers: Map<Int, Int>,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): TestResult {
        val typeOrder = listOf("R", "I", "A", "S", "E", "C")
        val typeNames = mapOf(
            "R" to "واقع‌گرا (R)",
            "I" to "جستجوگر (I)",
            "A" to "هنری (A)",
            "S" to "اجتماعی (S)",
            "E" to "متهور (E)",
            "C" to "قراردادی (C)",
        )
        val sums = typeOrder.associateWith { 0 }.toMutableMap()
        for (q in bundle.questions) {
            val score = answers[q.id] ?: 1
            val key = q.subscale.trim().uppercase()
            if (key in sums) {
                sums[key] = (sums[key] ?: 0) + score
            }
        }

        val sorted = sums.entries.sortedByDescending { it.value }
        val riasecCode = sorted.take(3).joinToString("") { it.key }
        val maxScore = sorted.first().value
        val minScore = sorted.last().value
        val differentiation = maxScore - minScore
        val diffInterpretation = when {
            differentiation >= 20 -> "تمایزیافتگی قوی (ترجیحات جهت‌دار و روشن)"
            differentiation <= 10 -> "تمایزیافتگی پایین (پراکندگی علایق و نیاز به کاوش شغلی)"
            else -> "تمایزیافتگی متوسط"
        }

        // Hexagonal consistency between top 2 types
        val idx1 = typeOrder.indexOf(sorted[0].key)
        val idx2 = typeOrder.indexOf(sorted[1].key)
        val rawDist = abs(idx1 - idx2)
        val hexDist = minOf(rawDist, 6 - rawDist)
        val consistencyText = when (hexDist) {
            1 -> "همسانی بالا (دو تیپ برتر روی شش‌ضلعی مجاورند)"
            2 -> "همسانی میانه"
            else -> "همسانی پایین (دو تیپ برتر در اقطار متقابل قرار دارند)"
        }

        val subscales = typeOrder.map { code ->
            val raw = sums[code] ?: 12
            val pct = ((raw - 12.0) / 48.0) * 100.0
            SubscaleScore(
                key = code,
                label = typeNames[code] ?: code,
                rawValue = raw.toDouble(),
                maxValue = 60.0,
                normalizedPercent = pct.coerceIn(0.0, 100.0),
                secondaryText = "نمره $raw از ۶۰ (${pct.roundToInt()}٪)",
            )
        }

        val topProfiles = sorted.take(3).mapNotNull { entry ->
            bundle.profiles.find { it.code.startsWith(entry.key) }
        }

        return TestResult(
            testId = "holland",
            testTitle = bundle.title,
            shortCode = "HII",
            completedAtMillis = completedAtMillis,
            primaryScoreDisplay = riasecCode,
            primaryLabel = "کد سه‌حرفی هالند",
            numericSummaryScore = differentiation.toDouble(),
            classificationTitle = "کد شغلی $riasecCode — $diffInterpretation",
            scientificSummary = "شاخص تمایزیافتگی علایق شما D = $differentiation ($diffInterpretation) و وضعیت همسانی شش‌ضلعی: $consistencyText.",
            recommendations = topProfiles.map { p ->
                "${p.code} (${p.identity}): مسیرهای پیشنهادی شامل ${p.careers}. رویکرد بهینه: ${p.optimization}."
            },
            chartKind = ChartKind.RADAR,
            subscales = subscales,
            secondaryMetrics = listOf(
                "کد سه‌حرفی" to riasecCode,
                "شاخص تمایز (D)" to "$differentiation",
                "همسانی" to consistencyText.substringBefore(" ("),
            ),
        )
    }

    fun scoreGardner(
        bundle: GardnerTestBundle,
        answers: Map<Int, Int>,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): TestResult {
        val grouped = linkedMapOf<String, Int>()
        for (q in bundle.questions) {
            val score = answers[q.id] ?: 1
            grouped[q.subscale] = (grouped[q.subscale] ?: 0) + score
        }

        val subscales = grouped.entries.map { (domain, raw) ->
            val pct = (((raw - 10.0) / 40.0) * 100.0).coerceIn(0.0, 100.0)
            val tier = when {
                pct >= 80.0 -> "هوش کانونی و مسلط"
                pct >= 55.0 -> "هوش فعال و کارآمد"
                pct >= 30.0 -> "در وضعیت پایه"
                else -> "غیرفعال (نیازمند تقویت)"
            }
            SubscaleScore(
                key = domain,
                label = domain,
                rawValue = raw.toDouble(),
                maxValue = 50.0,
                normalizedPercent = pct,
                secondaryText = "${pct.roundToInt()}٪ — $tier",
            )
        }

        val top3 = subscales.sortedByDescending { it.normalizedPercent }.take(3)
        val recommendations = top3.mapNotNull { sub ->
            val prof = bundle.profiles.find {
                it.domain.contains(sub.key.take(4)) || sub.key.contains(it.domain.take(4))
            }
            prof?.let {
                "${sub.label} (${sub.normalizedPercent.roundToInt()}٪): سبک یادگیری بهینه «${it.learningStyle}»؛ مشاغل سازگار: ${it.careers}."
            }
        }

        val topLabel = top3.firstOrNull()?.label ?: ""
        val topPct = top3.firstOrNull()?.normalizedPercent?.roundToInt() ?: 0

        return TestResult(
            testId = "gardner_mii",
            testTitle = bundle.title,
            shortCode = "MII",
            completedAtMillis = completedAtMillis,
            primaryScoreDisplay = "$topPct٪",
            primaryLabel = "هوش غالب: $topLabel",
            numericSummaryScore = topPct.toDouble(),
            classificationTitle = "۳ هوش برتر: ${top3.joinToString("، ") { it.label }}",
            scientificSummary = "نیمرخ ۹گانه هوش‌های چندگانه شما نشان می‌دهد بیشترین تسلط در حوزه‌های ${top3.joinToString(" و ") { it.label }} قرار دارد.",
            recommendations = recommendations,
            chartKind = ChartKind.RADAR,
            subscales = subscales,
            secondaryMetrics = top3.map { it.label to "${it.normalizedPercent.roundToInt()}٪" },
        )
    }

    fun scoreNeo(
        bundle: NeoTestBundle,
        answers: Map<Int, Int>,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): TestResult {
        val factorMeta = listOf(
            Triple("N", "روان‌رنجورخویی (N)", 30.0 to 11.2),
            Triple("E", "برون‌گرایی (E)", 42.0 to 10.2),
            Triple("O", "گشودگی به تجربه (O)", 43.5 to 9.8),
            Triple("A", "توافق‌پذیری (A)", 48.0 to 9.3),
            Triple("C", "وجدانی‌بودن (C)", 49.5 to 9.9),
        )

        val factorRaw = mutableMapOf("N" to 0, "E" to 0, "O" to 0, "A" to 0, "C" to 0)
        val facetScores = linkedMapOf<String, Int>()

        for (q in bundle.questions) {
            val rawAns = answers[q.id] ?: 2
            val scored = if (q.isReversed) 4 - rawAns else rawAns
            val factorKey = q.subscale.firstOrNull()?.uppercaseChar()?.toString() ?: "N"
            factorRaw[factorKey] = (factorRaw[factorKey] ?: 0) + scored
            facetScores[q.subscale] = (facetScores[q.subscale] ?: 0) + scored
        }

        val factorTScores = mutableMapOf<String, Double>()
        val subscales = mutableListOf<SubscaleScore>()

        for ((code, title, norm) in factorMeta) {
            val raw = factorRaw[code] ?: 0
            val tScore = (50.0 + 10.0 * ((raw - norm.first) / norm.second)).coerceIn(20.0, 80.0)
            factorTScores[code] = tScore
            val level = when {
                tScore < 35 -> "فوق‌العاده پایین"
                tScore < 45 -> "پایین"
                tScore <= 55 -> "میانگین بهنجار"
                tScore <= 65 -> "بالا"
                else -> "فوق‌العاده بالا"
            }
            subscales.add(
                SubscaleScore(
                    key = code,
                    label = title,
                    rawValue = tScore,
                    maxValue = 80.0,
                    normalizedPercent = ((tScore - 20.0) / 60.0) * 100.0,
                    secondaryText = "نمره T = ${tScore.roundToInt()} (خام $raw/۷۲) — $level",
                ),
            )
        }

        // Append top/bottom facets in secondary metrics and recommendations
        val topFacets = facetScores.entries.sortedByDescending { it.value }.take(3)
        val lowFacets = facetScores.entries.sortedBy { it.value }.take(2)
        val dominantFactor = subscales.maxByOrNull { it.rawValue }
        val avgT = factorTScores.values.average()

        val recommendations = buildList {
            add("برجسته‌ترین ویژگی‌های شما: ${topFacets.joinToString("، ") { "${it.key} (${it.value}/۱۲)" }}.")
            add("ابعاد دارای کمترین امتیاز: ${lowFacets.joinToString("، ") { "${it.key} (${it.value}/۱۲)" }}.")
            bundle.levels.forEach { lvl ->
                if ((dominantFactor?.rawValue ?: 50.0) > 65 && lvl.tRange.contains("۶۵")) {
                    add("توصیه برای نمره T بالا: ${lvl.strategy}")
                }
            }
            if ((factorTScores["C"] ?: 50.0) >= 56) {
                add("وجدانی‌بودن بالای شما تکیه‌گاه مهمی در پروژه‌های بلندمدت و تعهد حرفه‌ای است.")
            }
            if ((factorTScores["N"] ?: 50.0) >= 56) {
                add("با توجه به حساسیت هیجانی بالاتر از میانگین در عامل N، تمرین‌های تنظیم استرس و ذهن‌آگاهی توصیه می‌شود.")
            }
        }

        return TestResult(
            testId = "neo_pir",
            testTitle = bundle.title,
            shortCode = "NEO PI-R",
            completedAtMillis = completedAtMillis,
            primaryScoreDisplay = "T ${dominantFactor?.rawValue?.roundToInt() ?: 50}",
            primaryLabel = "عامل غالب: ${dominantFactor?.label ?: ""}",
            numericSummaryScore = avgT,
            classificationTitle = "نیمرخ پنج‌عاملی استاندارد (۳۰ زیرمقیاس)",
            scientificSummary = "تمامی ۹۰ گویه (شامل ۳۰ گویه معکوس) بر اساس هنجار استاندارد با میانگین ۵۰ و انحراف معیار ۱۰ به نمره T تبدیل شدند.",
            recommendations = recommendations,
            chartKind = ChartKind.RADAR,
            subscales = subscales,
            secondaryMetrics = subscales.map { it.key to "T=${it.rawValue.roundToInt()}" },
        )
    }

    fun scoreBarOn(
        bundle: BarOnTestBundle,
        answers: Map<Int, Int>,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): TestResult {
        val subscaleRaw = linkedMapOf<String, Int>()
        var totalRaw = 0

        for (q in bundle.questions) {
            val ans = answers[q.id] ?: 3
            val scored = if (q.isReversed) 6 - ans else ans
            totalRaw += scored
            subscaleRaw[q.subscale] = (subscaleRaw[q.subscale] ?: 0) + scored
        }

        val eq = (100.0 + 15.0 * ((totalRaw - bundle.mean) / bundle.stdDev)).roundToInt().coerceIn(50, 160)
        val level = when {
            eq >= 130 -> bundle.levels.getOrNull(0)
            eq >= 115 -> bundle.levels.getOrNull(1)
            eq >= 85 -> bundle.levels.getOrNull(2)
            eq >= 70 -> bundle.levels.getOrNull(3)
            else -> bundle.levels.getOrNull(4)
        }

        // Group 15 subscales into 5 Bar-On composite scales
        val composites = linkedMapOf(
            "درون‌فردی" to listOf("خودآگاهی هیجانی", "ابراز وجود (قاطعیت)", "احترام به خود", "خودشکوفایی", "استقلال رأی"),
            "بین‌فردی" to listOf("همدلی", "مسئولیت‌پذیری", "روابط بین‌فردی"),
            "مدیریت فشار روانی" to listOf("تحمل فشار روانی", "کنترل تکانه"),
            "انطباق‌پذیری" to listOf("واقع‌گرایی", "انعطاف‌پذیری", "حل مسئله"),
            "خلق عمومی" to listOf("خوش‌بینی", "شادکامی"),
        )

        val compositeSubscales = composites.map { (compName, keys) ->
            val sum = keys.sumOf { subscaleRaw[it] ?: 6 }
            val min = keys.size * 6.0
            val max = keys.size * 30.0
            val pct = (((sum - min) / (max - min)) * 100.0).coerceIn(0.0, 100.0)
            SubscaleScore(
                key = compName,
                label = compName,
                rawValue = sum.toDouble(),
                maxValue = max,
                normalizedPercent = pct,
                secondaryText = "${pct.roundToInt()}٪ ($sum از ${max.toInt()})",
            )
        }

        val detailedSubscales = subscaleRaw.entries.map { (name, raw) ->
            val pct = (((raw - 6.0) / 24.0) * 100.0).coerceIn(0.0, 100.0)
            SubscaleScore(
                key = name,
                label = name,
                rawValue = raw.toDouble(),
                maxValue = 30.0,
                normalizedPercent = pct,
                secondaryText = "$raw از ۳۰ (${pct.roundToInt()}٪)",
            )
        }

        val weakest = detailedSubscales.sortedBy { it.rawValue }.take(3)
        val strongest = detailedSubscales.sortedByDescending { it.rawValue }.take(3)

        return TestResult(
            testId = "baron_eq",
            testTitle = bundle.title,
            shortCode = "Bar-On EQ-i",
            completedAtMillis = completedAtMillis,
            primaryScoreDisplay = "EQ $eq",
            primaryLabel = level?.level ?: "هوش هیجانی",
            numericSummaryScore = eq.toDouble(),
            classificationTitle = "بهره هوش هیجانی $eq — ${level?.level ?: ""}",
            scientificSummary = "نمره خام کل شما (با اعمال ۳۰ گویه معکوس) برابر با $totalRaw از ۴۵۰ است. ${level?.interpretation ?: ""}",
            recommendations = listOf(
                "نقاط قوت هیجانی: ${strongest.joinToString("، ") { it.label }}.",
                "مؤلفه‌های نیازمند تقویت: ${weakest.joinToString("، ") { "${it.label} (${it.rawValue.toInt()}/۳۰)" }}.",
            ),
            chartKind = ChartKind.RADAR,
            subscales = compositeSubscales + detailedSubscales,
            secondaryMetrics = compositeSubscales.map { it.key to "${it.normalizedPercent.roundToInt()}٪" },
        )
    }

    fun scoreRavenSpm(
        bundle: RavenSpmBundle,
        answers: Map<Int, Int>,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): TestResult {
        val optionLetters = listOf("A", "B", "C", "D", "E", "F")
        val setCorrect = mutableMapOf("A" to 0, "B" to 0, "C" to 0, "D" to 0, "E" to 0)
        var raw30 = 0

        for (q in bundle.questions) {
            val selectedIdx = answers[q.id]
            val selectedLetter = selectedIdx?.let { optionLetters.getOrNull(it) }
            if (selectedLetter == q.correctOption.uppercase()) {
                raw30++
                setCorrect[q.set] = (setCorrect[q.set] ?: 0) + 1
            }
        }

        val raw60 = raw30 * 2
        val iq = (100.0 + 15.0 * ((raw60 - 44.0) / 8.5)).roundToInt().coerceIn(55, 150)

        // Discrepancy check across sets A..E (expected progressive profile weights)
        val weights = listOf("A" to 1.25, "B" to 1.15, "C" to 1.00, "D" to 0.90, "E" to 0.70)
        val weightSum = weights.sumOf { it.second }
        var discrepancyCount = 0
        val subscales = weights.map { (set, w) ->
            val obs = setCorrect[set] ?: 0
            val obs12 = obs * 2
            val expected12 = ((raw60 * (w / weightSum))).coerceIn(0.0, 12.0)
            val diff = abs(obs12 - expected12)
            val flagged = diff > 2.0
            if (flagged) discrepancyCount++
            SubscaleScore(
                key = set,
                label = "سری $set",
                rawValue = obs.toDouble(),
                maxValue = 6.0,
                normalizedPercent = (obs / 6.0) * 100.0,
                secondaryText = "$obs از ۶ صحیح (معادل $obs12 از ۱۲${if (flagged) " — ناهماهنگی الگویی" else ""})",
                isAlert = flagged,
            )
        }
        val discrepancyWarning = discrepancyCount > 2

        val norm = when {
            raw60 >= 56 -> bundle.norms.getOrNull(0)
            raw60 >= 50 -> bundle.norms.getOrNull(1)
            raw60 >= 39 -> bundle.norms.getOrNull(2)
            raw60 >= 31 -> bundle.norms.getOrNull(3)
            else -> bundle.norms.getOrNull(4)
        }

        return TestResult(
            testId = "raven_spm",
            testTitle = bundle.title,
            shortCode = "Raven SPM",
            completedAtMillis = completedAtMillis,
            primaryScoreDisplay = norm?.grade?.substringBefore(" (") ?: "IQ $iq",
            primaryLabel = "برآورد IQ: $iq — ${norm?.grade ?: ""}",
            numericSummaryScore = iq.toDouble(),
            classificationTitle = "${norm?.grade ?: ""} (${norm?.percentile ?: ""})",
            scientificSummary = "نمره خام ۳۰تایی شما $raw30 از ۳۰ (معادل $raw60 از ۶۰ در مقیاس هنجار بزرگسالان) و برآورد IQ برابر با $iq است. ${norm?.interpretation ?: ""}",
            recommendations = buildList {
                norm?.interpretation?.let { add(it) }
                if (discrepancyWarning) {
                    add("هشدار اعتبارسنجی (Discrepancy Check): در بیش از ۲ سری بین امتیاز مشاهده‌شده و الگوی مورد انتظار تفاوت معنادار (>۲) دیده شد؛ احتمال خستگی، بی‌دقتی یا پاسخ‌دهی تصادفی وجود دارد.")
                } else {
                    add("بررسی اعتبار نیمرخ (Discrepancy Check): توزیع پاسخ‌ها در سری‌های A تا E منسجم و دارای اعتبار استاندارد است.")
                }
            },
            chartKind = ChartKind.NORMAL_CURVE,
            subscales = subscales,
            secondaryMetrics = listOf(
                "نمره معادل ۶۰تایی" to "$raw60 / ۶۰",
                "برآورد IQ" to "$iq",
                "اعتبار نیمرخ" to if (discrepancyWarning) "نیازمند بازبینی" else "معتبر",
            ),
        )
    }

    fun scoreSain(
        bundle: SainTestBundle,
        answers: Map<Int, Int>,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): TestResult {
        val fearIds = setOf(1, 3, 5, 10, 14, 15)
        val avoidIds = setOf(4, 6, 8, 9, 11, 12, 16)
        val physIds = setOf(2, 7, 13, 17)

        val officialScore = (1..17).sumOf { answers[it] ?: 0 }
        val extendedScore = (18..72).sumOf { answers[it] ?: 0 }
        val fearScore = fearIds.sumOf { answers[it] ?: 0 }
        val avoidScore = avoidIds.sumOf { answers[it] ?: 0 }
        val physScore = physIds.sumOf { answers[it] ?: 0 }

        val level = when {
            officialScore <= 20 -> bundle.levels.getOrNull(0)
            officialScore <= 30 -> bundle.levels.getOrNull(1)
            officialScore <= 40 -> bundle.levels.getOrNull(2)
            officialScore <= 50 -> bundle.levels.getOrNull(3)
            else -> bundle.levels.getOrNull(4)
        }

        val aboveCutoff = officialScore >= 19
        val extLabel = when {
            extendedScore <= 55 -> "طبیعی (۰ تا ۵۵)"
            extendedScore <= 110 -> "خفیف تا متوسط (۵۶ تا ۱۱۰)"
            extendedScore <= 165 -> "شدید (۱۱۱ تا ۱۶۵)"
            else -> "بسیار شدید (۱۶۶ تا ۲۲۰)"
        }

        val extendedGroups = bundle.questions.filter { !it.isOfficialClinical }.groupBy { it.subscale }
        val extendedSubscales = extendedGroups.map { (name, qs) ->
            val sum = qs.sumOf { answers[it.id] ?: 0 }
            val max = qs.size * 4.0
            SubscaleScore(
                key = name,
                label = name.removePrefix("تکمیلی: "),
                rawValue = sum.toDouble(),
                maxValue = max,
                normalizedPercent = (sum / max) * 100.0,
                secondaryText = "$sum از ${max.toInt()}",
            )
        }

        val coreSubscales = listOf(
            SubscaleScore("official", "نمره رسمی SPIN (سوالات ۱ تا ۱۷)", officialScore.toDouble(), 68.0, (officialScore / 68.0) * 100.0, "$officialScore از ۶۸ (نقطه برش بالینی: ۱۹)", isAlert = aboveCutoff),
            SubscaleScore("fear", "بُعد ترس", fearScore.toDouble(), 24.0, (fearScore / 24.0) * 100.0, "$fearScore از ۲۴"),
            SubscaleScore("avoid", "بُعد اجتناب رفتاری", avoidScore.toDouble(), 28.0, (avoidScore / 28.0) * 100.0, "$avoidScore از ۲۸"),
            SubscaleScore("phys", "علائم بدنی–فیزیولوژیک", physScore.toDouble(), 16.0, (physScore / 16.0) * 100.0, "$physScore از ۱۶"),
        )

        return TestResult(
            testId = "sain_spin",
            testTitle = bundle.title,
            shortCode = "SAIN / SPIN+",
            completedAtMillis = completedAtMillis,
            primaryScoreDisplay = "$officialScore / ۶۸",
            primaryLabel = level?.severity ?: "اضطراب اجتماعی",
            numericSummaryScore = officialScore.toDouble(),
            classificationTitle = "${level?.severity ?: ""} ${if (aboveCutoff) "(بالاتر از نقطه برش ۱۹)" else "(زیر نقطه برش بالینی)"}",
            scientificSummary = "نمره رسمی SPIN شما $officialScore از ۶۸ و شاخص تکمیلی موقعیتی–شناختی (سوالات ۱۸ تا ۷۲) برابر با $extendedScore از ۲۲۰ ($extLabel) است. توجه: این ابزار نقش غربالگری دارد.",
            recommendations = listOfNotNull(
                level?.strategy?.let { "راهکار متناسب: $it" },
                if (officialScore >= 30) "با توجه به نمره بالای ۳۰، مشاوره با روان‌شناس شناختی-رفتاری (CBT) برای ارزیابی دقیق‌تر توصیه می‌شود." else null,
            ),
            chartKind = ChartKind.HORIZONTAL_BARS,
            subscales = coreSubscales + extendedSubscales,
            secondaryMetrics = listOf(
                "نمره رسمی SPIN" to "$officialScore / ۶۸",
                "ترس / اجتناب / بدنی" to "$fearScore / $avoidScore / $physScore",
                "شاخص تکمیلی" to "$extendedScore / ۲۲۰",
            ),
            isClinicalTest = true,
        )
    }

    fun scorePfs(
        bundle: PfsTestBundle,
        answers: Map<Int, Int>,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): TestResult {
        val factorSums = linkedMapOf<String, Int>()
        var total = 0
        for (q in bundle.questions) {
            val score = answers[q.id] ?: 1
            total += score
            factorSums[q.subscale] = (factorSums[q.subscale] ?: 0) + score
        }

        val indexPercent = (((total - 80.0) / 320.0) * 100.0).coerceIn(0.0, 100.0)
        val level = when {
            total <= 159 -> bundle.levels.getOrNull(0)
            total <= 239 -> bundle.levels.getOrNull(1)
            total <= 319 -> bundle.levels.getOrNull(2)
            else -> bundle.levels.getOrNull(3)
        }

        val subscales = factorSums.entries.map { (factor, raw) ->
            val pct = (((raw - 8.0) / 32.0) * 100.0).coerceIn(0.0, 100.0)
            val isRedFlag = raw >= 29
            val note = when {
                raw <= 16 -> "$raw از ۴۰ — ترس اندک و سازگار"
                raw <= 28 -> "$raw از ۴۰ — سطح میانه (نیازمند گفت‌وگو)"
                else -> "$raw از ۴۰ — نقطه قرمز (مانع اصلی)"
            }
            SubscaleScore(
                key = factor,
                label = factor,
                rawValue = raw.toDouble(),
                maxValue = 40.0,
                normalizedPercent = pct,
                secondaryText = note,
                isAlert = isRedFlag,
            )
        }

        val redFlags = subscales.filter { it.isAlert }

        return TestResult(
            testId = "pfs",
            testTitle = bundle.title,
            shortCode = "PFS",
            completedAtMillis = completedAtMillis,
            primaryScoreDisplay = "${indexPercent.roundToInt()}٪",
            primaryLabel = level?.level ?: "شاخص آمادگی ازدواج",
            numericSummaryScore = total.toDouble(),
            classificationTitle = "${level?.level ?: ""} (نمره کل $total از ۴۰۰)",
            scientificSummary = if (redFlags.isEmpty()) {
                "شاخص ترس پیش از ازدواج شما ${indexPercent.roundToInt()}٪ است و هیچ نقطه قرمز بحرانی (نمره ۲۹ به بالا) در میان ۱۰ عامل مشاهده نشد."
            } else {
                "شاخص ترس پیش از ازدواج ${indexPercent.roundToInt()}٪ است و ${redFlags.size} نقطه قرمز (نمره ۲۹ به بالا) در عوامل زیر شناسایی شد: ${redFlags.joinToString("، ") { it.label }}."
            },
            recommendations = buildList {
                level?.approach?.let { add("رویکرد مشاوره‌ای پیشنهادی: $it") }
                redFlags.forEach { rf ->
                    add("نقطه قرمز «${rf.label}» (${rf.rawValue.toInt()}/۴۰): پیش از تصمیم نهایی، این موضوع را به‌صورت شفاف در جلسات مشاوره پیش از ازدواج مطرح و واکاوی کنید.")
                }
            },
            chartKind = ChartKind.HORIZONTAL_BARS,
            subscales = subscales,
            secondaryMetrics = listOf(
                "نمره کل" to "$total / ۴۰۰",
                "شاخص درصد ترس" to "${indexPercent.roundToInt()}٪",
                "نقاط قرمز" to "${redFlags.size} عامل",
            ),
        )
    }

    private fun classifyRavenRule(logic: String): String = when {
        logic.contains("نقاط") || logic.contains("نقطه") || logic.contains("کمی") -> "پیشروی کمی نقاط"
        logic.contains("دوران") || logic.contains("زاویه") || logic.contains("چرخش") -> "دوران زاویه‌ای"
        logic.contains("لاتین") || logic.contains("توزیع") || logic.contains("جایگشت") -> "مربع لاتین و توزیع"
        logic.contains("برهم‌نهی") || logic.contains("ترکیب") || logic.contains("تداوم") -> "برهم‌نهی و تداوم الگویی"
        logic.contains("XOR") || logic.contains("تفریق") -> "تفریق منطقی (XOR)"
        logic.contains("تودرتو") || logic.contains("اندازه") || logic.contains("مقیاس") || logic.contains("قیاس") -> "قیاس و مقیاس اشکال"
        else -> "استدلال شبکه‌ای و خطوط"
    }

    private fun normalCdf(z: Double): Double {
        // Abramowitz & Stegun approximation
        val sign = if (z < 0) -1.0 else 1.0
        val x = abs(z) / sqrt(2.0)
        val t = 1.0 / (1.0 + 0.3275911 * x)
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-x.pow(2))
        return 0.5 * (1.0 + sign * y)
    }
}
