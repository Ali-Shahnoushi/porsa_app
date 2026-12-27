package ir.porsa.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import ir.porsa.app.data.pdf.PersianPdfReportGenerator
import ir.porsa.app.domain.model.ChartKind
import ir.porsa.app.domain.model.TestResult
import ir.porsa.app.ui.common.formatPersianDateTime
import ir.porsa.app.ui.common.toPersianDigits
import ir.porsa.app.ui.components.BipolarMbtiBars
import ir.porsa.app.ui.components.NormalBellCurveChart
import ir.porsa.app.ui.components.RadarPolygonChart
import ir.porsa.app.ui.components.SubscaleBarsList
import ir.porsa.app.ui.theme.LocalPorsaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestResultScreen(
    result: TestResult,
    onBack: () -> Unit,
    onGoHome: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extra = LocalPorsaColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var isExportingPdf by remember { mutableStateOf(false) }

    val animatedSummaryScore by animateIntAsState(
        targetValue = result.numericSummaryScore.roundToInt(),
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "resultScoreReveal",
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("کارنامه تحلیل ${result.shortCode}", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (!isExportingPdf) {
                                isExportingPdf = true
                                scope.launch {
                                    val pdfResult = runCatching {
                                        withContext(Dispatchers.IO) {
                                            PersianPdfReportGenerator.generateReportPdf(context, result)
                                        }
                                    }
                                    isExportingPdf = false
                                    pdfResult.onSuccess { file ->
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file,
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_SUBJECT, "کارنامه پُرسا — ${result.testTitle}")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "اشتراک‌گذاری کارنامه PDF"))
                                    }.onFailure {
                                        Toast.makeText(context, "خطا در تولید فایل PDF", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                    ) {
                        if (isExportingPdf) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "خروجی PDF")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Clinical Crisis Safety Trigger (Item 9 in BDI-II+)
            if (result.hasClinicalCrisisAlert && !result.clinicalCrisisMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Emergency,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "حمایت و ارجاع فوری سلامت روان",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = result.clinicalCrisisMessage.toPersianDigits(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:123")))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("اورژانس اجتماعی ۱۲۳")
                            }
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:4030")))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مشاوره ۴۰۳۰")
                            }
                        }
                    }
                }
            }

            // Hero Summary Card (calm tone for clinical tests, rich accent for non-clinical)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (result.isClinicalTest) {
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    ),
                                )
                            } else {
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary,
                                    ),
                                )
                            },
                        )
                        .padding(20.dp),
                ) {
                    val textColor = if (result.isClinicalTest) MaterialTheme.colorScheme.onSurface else Color.White
                    val subTextColor = if (result.isClinicalTest) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.88f)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = result.testTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = subTextColor,
                        )
                        Text(
                            text = result.primaryScoreDisplay.toPersianDigits(),
                            style = MaterialTheme.typography.displaySmall,
                            color = textColor,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = result.primaryLabel.toPersianDigits(),
                            style = MaterialTheme.typography.titleMedium,
                            color = textColor,
                        )
                        if (result.secondaryMetrics.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                result.secondaryMetrics.take(3).forEach { (k, v) ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (result.isClinicalTest) MaterialTheme.colorScheme.surface.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.16f),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(k, style = MaterialTheme.typography.labelSmall, color = subTextColor, maxLines = 1)
                                            Text(v.toPersianDigits(), style = MaterialTheme.typography.labelLarge, color = textColor, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            text = "تاریخ ثبت: ${formatPersianDateTime(result.completedAtMillis)} • شاخص عددی: ${animatedSummaryScore.toPersianDigits()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = subTextColor,
                        )
                    }
                }
            }

            // 3 Tabs: Scientific Analysis, Chart & Subscales, Actionable Recommendations
            val tabs = listOf("تحلیل علمی", "نمودار و زیرمقیاس", "راهکارهای عملی")
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, extra.border, RoundedCornerShape(14.dp)),
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, style = MaterialTheme.typography.labelLarge) },
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extra.border),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = result.classificationTitle.toPersianDigits(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = result.scientificSummary.toPersianDigits(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    if (result.secondaryMetrics.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, extra.border),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("شاخص‌های کلیدی", style = MaterialTheme.typography.titleSmall)
                                result.secondaryMetrics.forEach { (k, v) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(k.toPersianDigits(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(v.toPersianDigits(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    HorizontalDivider(color = extra.border.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extra.border),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            when (result.chartKind) {
                                ChartKind.RADAR -> {
                                    Text("نمودار راداری ابعاد", style = MaterialTheme.typography.titleSmall)
                                    RadarPolygonChart(items = result.subscales)
                                }
                                ChartKind.BIPOLAR_BARS -> {
                                    Text("نیمرخ دوقطبی و شاخص وضوح ترجیح (PCI)", style = MaterialTheme.typography.titleSmall)
                                    BipolarMbtiBars(axes = result.bipolarAxes)
                                }
                                ChartKind.NORMAL_CURVE -> {
                                    Text("جایگاه شما روی منحنی توزیع نرمال هوش (IQ)", style = MaterialTheme.typography.titleSmall)
                                    NormalBellCurveChart(iqScore = result.numericSummaryScore)
                                }
                                ChartKind.HORIZONTAL_BARS -> {
                                    Text("توزیع شدت و زیرمقیاس‌ها", style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                    SubscaleBarsList(subscales = result.subscales)
                }

                2 -> {
                    if (result.recommendations.isEmpty()) {
                        Text(
                            text = "راهکار تخصصی برای این ارزیابی ثبت نشده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                        )
                    } else {
                        result.recommendations.forEachIndexed { idx, rec ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, extra.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = (idx + 1).toPersianDigits(),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = rec.toPersianDigits(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onGoHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("بازگشت به صفحه اصلی پُرسا", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}
