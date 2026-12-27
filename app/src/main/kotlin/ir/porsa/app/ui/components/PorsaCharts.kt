package ir.porsa.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.porsa.app.domain.model.BipolarAxisScore
import ir.porsa.app.domain.model.SubscaleScore
import ir.porsa.app.ui.common.toPersianDigits
import ir.porsa.app.ui.theme.LocalPorsaColors
import ir.porsa.app.ui.theme.VazirmatnFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RadarPolygonChart(
    items: List<SubscaleScore>,
    modifier: Modifier = Modifier,
) {
    if (items.size < 3) return
    val chartItems = items.take(9)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val borderColor = LocalPorsaColors.current.border
    val textColor = MaterialTheme.colorScheme.onSurface
    val textMeasurer = rememberTextMeasurer()

    var started by remember { mutableStateOf(false) }
    LaunchedEffect(chartItems) { started = true }
    val animProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "radarAnim",
    )

    val labelStyle = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        color = textColor,
    )

    val summaryDesc = chartItems.joinToString("، ") { "${it.label}: ${it.normalizedPercent.roundToInt()} درصد" }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp)
            .semantics { contentDescription = "نمودار راداری: $summaryDesc" },
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (minOf(size.width, size.height) / 2f) * 0.64f
        val n = chartItems.size

        // Draw 4 concentric rings
        for (ring in 1..4) {
            val r = radius * (ring / 4f)
            val ringPath = Path()
            for (i in 0 until n) {
                val angle = -PI / 2.0 + (2.0 * PI * i / n)
                val x = center.x + (r * cos(angle)).toFloat()
                val y = center.y + (r * sin(angle)).toFloat()
                if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
            }
            ringPath.close()
            drawPath(
                path = ringPath,
                color = borderColor,
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }

        // Axes spokes and labels
        for (i in 0 until n) {
            val angle = -PI / 2.0 + (2.0 * PI * i / n)
            val endX = center.x + (radius * cos(angle)).toFloat()
            val endY = center.y + (radius * sin(angle)).toFloat()
            drawLine(
                color = borderColor,
                start = center,
                end = Offset(endX, endY),
                strokeWidth = 1.dp.toPx(),
            )

            val labelText = chartItems[i].label.substringBefore(" (").take(14)
            val measured = textMeasurer.measure(labelText, labelStyle)
            val labelR = radius + 22.dp.toPx()
            val lx = center.x + (labelR * cos(angle)).toFloat() - measured.size.width / 2f
            val ly = center.y + (labelR * sin(angle)).toFloat() - measured.size.height / 2f
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = lx.coerceIn(4f, size.width - measured.size.width - 4f),
                    y = ly.coerceIn(4f, size.height - measured.size.height - 4f),
                ),
            )
        }

        // Data polygon
        val dataPath = Path()
        val points = mutableListOf<Offset>()
        for (i in 0 until n) {
            val angle = -PI / 2.0 + (2.0 * PI * i / n)
            val fraction = ((chartItems[i].normalizedPercent / 100.0).coerceIn(0.08, 1.0)).toFloat() * animProgress
            val r = radius * fraction
            val pt = Offset(
                x = center.x + (r * cos(angle)).toFloat(),
                y = center.y + (r * sin(angle)).toFloat(),
            )
            points.add(pt)
            if (i == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
        }
        dataPath.close()

        drawPath(
            path = dataPath,
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.34f), primary.copy(alpha = 0.24f)),
                center = center,
                radius = radius,
            ),
        )
        drawPath(
            path = dataPath,
            color = primary,
            style = Stroke(width = 2.4.dp.toPx()),
        )
        points.forEach { pt ->
            drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = pt)
            drawCircle(color = primary, radius = 3.dp.toPx(), center = pt)
        }
    }
}

@Composable
fun BipolarMbtiBars(
    axes: List<BipolarAxisScore>,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val extra = LocalPorsaColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        axes.forEach { axis ->
            val leftFraction = axis.leftCount / 20f
            val rightFraction = axis.rightCount / 20f
            val leftWins = axis.leftCount >= axis.rightCount

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, extra.border, RoundedCornerShape(14.dp))
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${axis.leftLabel} (${axis.leftCode}): ${axis.leftCount.toPersianDigits()}".toPersianDigits(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (leftWins) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "PCI ${axis.pciPercent.toPersianDigits()}٪",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        text = "${axis.rightLabel} (${axis.rightCode}): ${axis.rightCount.toPersianDigits()}".toPersianDigits(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (!leftWins) secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(extra.subtleSurface),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(leftFraction.coerceAtLeast(0.05f))
                            .fillMaxHeight()
                            .background(if (leftWins) primary else primary.copy(alpha = 0.3f)),
                    )
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.surface),
                    )
                    Box(
                        modifier = Modifier
                            .weight(rightFraction.coerceAtLeast(0.05f))
                            .fillMaxHeight()
                            .background(if (!leftWins) secondary else secondary.copy(alpha = 0.3f)),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = axis.clarityLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun NormalBellCurveChart(
    iqScore: Double,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val border = LocalPorsaColors.current.border
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()

    var started by remember { mutableStateOf(false) }
    LaunchedEffect(iqScore) { started = true }
    val anim by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "bellAnim",
    )

    val labelStyle = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontSize = 10.sp,
        color = textColor,
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .semantics { contentDescription = "منحنی توزیع نرمال ضریب هوشی با موقعیت ${iqScore.roundToInt()}" },
    ) {
        val padH = 20.dp.toPx()
        val padTop = 26.dp.toPx()
        val padBottom = 32.dp.toPx()
        val w = size.width - padH * 2
        val h = size.height - padTop - padBottom

        // Map IQ 55..145 -> z -3..+3
        val clampedIq = iqScore.coerceIn(55.0, 145.0)
        val userZ = (clampedIq - 100.0) / 15.0

        val curvePath = Path()
        val fillPath = Path()
        val steps = 90
        for (i in 0..steps) {
            val z = -3.0 + (6.0 * i / steps)
            val yNorm = exp(-0.5 * z.pow(2)) // peak 1.0 at z=0
            val px = padH + (i.toFloat() / steps) * w
            val py = padTop + h - (yNorm.toFloat() * h * anim)
            if (i == 0) {
                curvePath.moveTo(px, py)
                fillPath.moveTo(px, padTop + h)
                fillPath.lineTo(px, py)
            } else {
                curvePath.lineTo(px, py)
                fillPath.lineTo(px, py)
            }
        }
        fillPath.lineTo(padH + w, padTop + h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(primary.copy(alpha = 0.25f), secondary.copy(alpha = 0.05f)),
            ),
        )
        drawPath(
            path = curvePath,
            color = primary,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )

        // Baseline
        drawLine(
            color = border,
            start = Offset(padH, padTop + h),
            end = Offset(padH + w, padTop + h),
            strokeWidth = 1.5.dp.toPx(),
        )

        // User marker
        val userFraction = ((userZ + 3.0) / 6.0).toFloat().coerceIn(0f, 1f)
        val ux = padH + userFraction * w
        val uyNorm = exp(-0.5 * userZ.pow(2)).toFloat()
        val uy = padTop + h - (uyNorm * h * anim)
        drawLine(
            color = tertiary,
            start = Offset(ux, padTop + h),
            end = Offset(ux, uy),
            strokeWidth = 2.5.dp.toPx(),
        )
        drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(ux, uy))
        drawCircle(color = tertiary, radius = 4.dp.toPx(), center = Offset(ux, uy))

        val markerText = textMeasurer.measure(
            "شما: ${iqScore.roundToInt()}".toPersianDigits(),
            labelStyle.copy(color = tertiary, fontWeight = FontWeight.Bold),
        )
        drawText(
            textLayoutResult = markerText,
            topLeft = Offset(
                (ux - markerText.size.width / 2f).coerceIn(4f, size.width - markerText.size.width - 4f),
                4.dp.toPx(),
            ),
        )

        listOf(70, 85, 100, 115, 130).forEach { tick ->
            val tz = (tick - 100.0) / 15.0
            val tx = padH + (((tz + 3.0) / 6.0).toFloat() * w)
            val m = textMeasurer.measure(tick.toPersianDigits(), labelStyle)
            drawText(m, topLeft = Offset(tx - m.size.width / 2f, padTop + h + 6.dp.toPx()))
        }
    }
}

@Composable
fun SubscaleBarsList(
    subscales: List<SubscaleScore>,
    modifier: Modifier = Modifier,
) {
    val extra = LocalPorsaColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        subscales.forEach { item ->
            val barColor = if (item.isAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            val progress by animateFloatAsState(
                targetValue = (item.normalizedPercent / 100.0).toFloat().coerceIn(0f, 1f),
                animationSpec = tween(550, easing = FastOutSlowInEasing),
                label = "subBar_${item.key}",
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.dp,
                        color = if (item.isAlert) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else extra.border,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.label.toPersianDigits(),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (item.isAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${item.normalizedPercent.roundToInt().toPersianDigits()}٪",
                        style = MaterialTheme.typography.labelLarge,
                        color = barColor,
                        textAlign = TextAlign.End,
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = barColor,
                    trackColor = extra.subtleSurface,
                )
                if (item.secondaryText.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.secondaryText.toPersianDigits(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
