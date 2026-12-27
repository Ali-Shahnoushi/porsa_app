package ir.porsa.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.porsa.app.R
import ir.porsa.app.domain.model.ThemePreference
import ir.porsa.app.ui.common.toPersianDigits
import ir.porsa.app.ui.theme.LocalPorsaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    biometricRequired: Boolean,
    biometricFailedMessage: String?,
    onRequestBiometric: () -> Unit,
    onContinueAfterSplash: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.85f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "splashLogoScale",
    )

    LaunchedEffect(biometricRequired) {
        visible = true
        delay(950L)
        if (biometricRequired) {
            onRequestBiometric()
        } else {
            onContinueAfterSplash()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
                    ),
                ),
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp),
        ) {
            Surface(
                modifier = Modifier
                    .size(116.dp)
                    .scale(scale),
                shape = RoundedCornerShape(30.dp),
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.35f)),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground_img),
                    contentDescription = "لوگوی پُرسا",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Crop,
                )
            }
            Spacer(Modifier.height(24.dp))
            AnimatedVisibility(visible = visible, enter = fadeIn(tween(500))) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "پُرسا",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "آینه‌ای علمی به درون تو",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }
            if (biometricRequired) {
                Spacer(Modifier.height(36.dp))
                FilledTonalButton(
                    onClick = onRequestBiometric,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("باز کردن قفل امنیتی پُرسا")
                }
                if (!biometricFailedMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = biometricFailedMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private data class OnboardingSlide(
    val imageRes: Int,
    val title: String,
    val description: String,
)

@Composable
fun OnboardingScreen(
    currentTheme: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    onFinishOnboarding: (ThemePreference) -> Unit,
) {
    val slides = remember {
        listOf(
            OnboardingSlide(
                imageRes = R.drawable.onboarding_1,
                title = "خودشناسی علمی با ۱۰ ابزار استاندارد",
                description = "از تیپ‌شناسی MBTI و پنج‌عاملی نئو تا رغبت‌سنج هالند و هوش‌های چندگانه گاردنر؛ همه با الگوریتم‌های دقیق روان‌سنجی.",
            ),
            OnboardingSlide(
                imageRes = R.drawable.onboarding_2,
                title = "سنجش هوش سیال و سلامت روان",
                description = "۶۶ ماتریس تصویری ریون (APM و SPM) با امکان بزرگ‌نمایی دقیق و ابزارهای غربالگری بالینی با حفظ کامل حریم خصوصی روی دستگاه شما.",
            ),
            OnboardingSlide(
                imageRes = R.drawable.onboarding_3,
                title = "کارنامه تحلیلی، نمودار و تحلیل ترکیبی",
                description = "دریافت نمودارهای راداری، خروجی PDF فارسی و پکیج‌های ترکیبی هدایت شغلی و آمادگی ازدواج؛ بدون نیاز به اینترنت.",
            ),
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val extra = LocalPorsaColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "پُرسا (Porsa)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            TextButton(
                onClick = { onFinishOnboarding(currentTheme) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("رد شدن")
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { page ->
            val slide = slides[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Image(
                    painter = painterResource(slide.imageRes),
                    contentDescription = slide.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, extra.border, RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Crop,
                )
                Spacer(Modifier.height(28.dp))
                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = slide.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                if (page == slides.lastIndex) {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = "نمای ظاهری دلخواه خود را انتخاب کنید:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeChoiceChip(
                            label = "روشن",
                            icon = Icons.Rounded.LightMode,
                            selected = currentTheme == ThemePreference.LIGHT,
                            onClick = { onSelectTheme(ThemePreference.LIGHT) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeChoiceChip(
                            label = "تاریک",
                            icon = Icons.Rounded.DarkMode,
                            selected = currentTheme == ThemePreference.DARK,
                            onClick = { onSelectTheme(ThemePreference.DARK) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeChoiceChip(
                            label = "سیستم",
                            icon = Icons.Rounded.SettingsBrightness,
                            selected = currentTheme == ThemePreference.SYSTEM,
                            onClick = { onSelectTheme(ThemePreference.SYSTEM) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Page indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(slides.size) { index ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(if (isSelected) 24.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline,
                        ),
                )
            }
        }

        val isLast = pagerState.currentPage == slides.lastIndex
        Button(
            onClick = {
                if (isLast) {
                    onFinishOnboarding(currentTheme)
                } else {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                text = if (isLast) "شروع کاوش در پُرسا" else "ادامه (${(pagerState.currentPage + 1).toPersianDigits()} از ۳)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun ThemeChoiceChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val border = if (selected) MaterialTheme.colorScheme.primary else LocalPorsaColors.current.border
    val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}
