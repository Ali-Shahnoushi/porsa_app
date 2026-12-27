package ir.porsa.app.ui.screens

import androidx.biometric.BiometricManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.porsa.app.domain.model.TestManifestItem
import ir.porsa.app.domain.model.TestResult
import ir.porsa.app.domain.model.ThemePreference
import ir.porsa.app.domain.model.UserPreferences
import ir.porsa.app.domain.scoring.CrossInsightPackage
import ir.porsa.app.ui.common.formatPersianDateTime
import ir.porsa.app.ui.common.toPersianDigits
import ir.porsa.app.ui.theme.LocalPorsaColors

@Composable
fun InsightsScreen(
    careerPackage: CrossInsightPackage,
    marriagePackage: CrossInsightPackage,
    manifest: List<TestManifestItem>,
    onOpenTestIntro: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "تحلیل ترکیبی چندآزمونی",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "پُرسا نتایج آزمون‌های مکمل را کنار هم می‌گذارد تا تصویری جامع‌تر از مسیر شغلی و آمادگی عاطفی شما بسازد.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        CrossPackageCard(
            pkg = careerPackage,
            icon = Icons.Rounded.WorkOutline,
            manifest = manifest,
            onOpenTestIntro = onOpenTestIntro,
        )
        CrossPackageCard(
            pkg = marriagePackage,
            icon = Icons.Rounded.FavoriteBorder,
            manifest = manifest,
            onOpenTestIntro = onOpenTestIntro,
        )
    }
}

@Composable
private fun CrossPackageCard(
    pkg: CrossInsightPackage,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    manifest: List<TestManifestItem>,
    onOpenTestIntro: (String) -> Unit,
) {
    val extra = LocalPorsaColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (pkg.isReady) MaterialTheme.colorScheme.secondary else extra.border),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (pkg.isReady) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = if (pkg.isReady) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(pkg.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(pkg.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (pkg.isReady) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f) else extra.subtleSurface,
            ) {
                Text(
                    text = pkg.headline.toPersianDigits(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (pkg.isReady) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            Text(
                text = pkg.synthesis.toPersianDigits(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Required test chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pkg.requiredTestIds.forEach { tid ->
                    val done = tid in pkg.completedTestIds
                    val item = manifest.find { it.id == tid }
                    AssistChip(
                        onClick = { onOpenTestIntro(tid) },
                        label = {
                            Text(
                                text = (item?.shortCode ?: tid) + if (done) " ✓" else "",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (done) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (pkg.actionItems.isNotEmpty()) {
                HorizontalDivider(color = extra.border)
                pkg.actionItems.forEach { line ->
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = line.toPersianDigits(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    results: List<TestResult>,
    onOpenResult: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = LocalPorsaColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
    ) {
        Text(
            text = "تاریخچه ارزیابی‌ها",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "تمامی کارنامه‌ها به‌صورت آفلاین و امن روی گوشی شما نگهداری می‌شوند.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))

        if (results.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Rounded.HistoryEdu,
                        contentDescription = null,
                        modifier = Modifier.size(54.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    )
                    Text("هنوز هیچ آزمونی تکمیل نشده است.", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "از صفحه اصلی یکی از ۱۰ آزمون علمی را انتخاب و شروع کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(results, key = { "${it.id}_${it.completedAtMillis}" }) { res ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenResult(res.id) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extra.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (res.hasClinicalCrisisAlert) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.widthIn(min = 72.dp),
                            ) {
                                Text(
                                    text = res.primaryScoreDisplay.toPersianDigits(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (res.hasClinicalCrisisAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(res.testTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = res.classificationTitle.toPersianDigits(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                                Text(
                                    text = formatPersianDateTime(res.completedAtMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onSelectTheme: (ThemePreference) -> Unit,
    onToggleAutoAdvance: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extra = LocalPorsaColors.current
    var showClearConfirm by remember { mutableStateOf(false) }

    val biometricAvailable = remember {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL,
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "تنظیمات و حریم خصوصی",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )

        // Theme Setting
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extra.border),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("نمای ظاهری اپلیکیشن", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val modes = listOf(
                    ThemePreference.SYSTEM to "هماهنگ با سیستم",
                    ThemePreference.LIGHT to "تم روشن",
                    ThemePreference.DARK to "تم تاریک",
                )
                modes.forEach { (pref, title) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onSelectTheme(pref) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = preferences.themePreference == pref,
                            onClick = { onSelectTheme(pref) },
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(title, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }

        // Interaction & Security Switches
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extra.border),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("انتقال خودکار به سوال بعدی", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "پس از انتخاب گزینه با مکث کوتاه ۲۸۰ میلی‌ثانیه‌ای به سوال بعدی می‌رود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = preferences.autoAdvanceEnabled,
                        onCheckedChange = onToggleAutoAdvance,
                    )
                }

                HorizontalDivider(color = extra.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("قفل بیومتریک هنگام ورود", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (biometricAvailable) "محافظت از نتایج روان‌سنجی با اثر انگشت یا رمز دستگاه"
                            else "سخت‌افزار بیومتریک یا قفل صفحه روی این دستگاه تنظیم نشده است",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = preferences.biometricLockEnabled,
                        enabled = biometricAvailable,
                        onCheckedChange = onToggleBiometric,
                    )
                }
            }
        }

        // Privacy & Clear Data
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extra.border),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("ذخیره‌سازی ۱۰۰٪ آفلاین و محلی", style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    "هیچ پاسخ یا نتیجه‌ای به سرور ارسال نمی‌شود. پُرسا بدون اینترنت کار می‌کند و تمام سوابق فقط در حافظه گوشی شما ذخیره می‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { showClearConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("پاک‌سازی کامل تاریخچه و آزمون‌های نیمه‌تمام")
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("پاک‌سازی داده‌های کاربری") },
            text = { Text("تمامی کارنامه‌های ذخیره‌شده و آزمون‌های نیمه‌تمام به‌صورت دائمی حذف خواهند شد. ادامه می‌دهید؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllData()
                        showClearConfirm = false
                    },
                ) {
                    Text("حذف کامل", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("انصراف") }
            },
        )
    }
}
