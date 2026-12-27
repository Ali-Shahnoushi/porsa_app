package ir.porsa.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.porsa.app.R
import ir.porsa.app.domain.model.InProgressSession
import ir.porsa.app.domain.model.TestCategory
import ir.porsa.app.domain.model.TestManifestItem
import ir.porsa.app.ui.common.resolveTestCoverRes
import ir.porsa.app.ui.common.toPersianDigits
import ir.porsa.app.ui.theme.LocalPorsaColors

@Composable
fun HomeDashboardScreen(
    manifest: List<TestManifestItem>,
    sessions: List<InProgressSession>,
    onOpenTestIntro: (String) -> Unit,
    onResumeTest: (String) -> Unit,
    onDiscardSession: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<TestCategory?>(null) }

    val filtered = remember(manifest, searchQuery, selectedCategory) {
        manifest.filter { item ->
            val matchesCat = selectedCategory == null || item.category == selectedCategory
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.shortCode.contains(q, ignoreCase = true) ||
                item.subtitle.contains(q, ignoreCase = true) ||
                item.categoryTitle.contains(q, ignoreCase = true)
            matchesCat && matchesSearch
        }
    }

    val extra = LocalPorsaColors.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "پُرسا",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "آینه‌ای علمی به درون تو • ${manifest.sumOf { it.questionCount }.toPersianDigits()} سوال استاندارد",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(46.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground_img),
                        contentDescription = "پُرسا",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("جستجوی نام یا کد آزمون...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "پاک کردن جستجو")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = extra.border,
                ),
            )
        }

        // Category Filter Chips
        item {
            val categories = listOf(
                null to "همه",
                TestCategory.PERSONALITY to "شخصیت‌شناسی",
                TestCategory.INTELLIGENCE to "هوش و استعداد",
                TestCategory.CAREER to "شغلی و تحصیلی",
                TestCategory.CLINICAL to "بالینی و سلامت روان",
                TestCategory.MARRIAGE to "ازدواج",
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(categories) { (cat, label) ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.heightIn(min = 42.dp),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            }
        }

        // Resume Incomplete Sessions Banner
        if (sessions.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ادامه آزمون‌های نیمه‌تمام",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(sessions, key = { it.testId }) { session ->
                            val item = manifest.find { it.id == session.testId }
                            if (item != null) {
                                ResumeSessionCard(
                                    item = item,
                                    session = session,
                                    onResume = { onResumeTest(item.id) },
                                    onDiscard = { onDiscardSession(item.id) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Heading
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "مجموعه آزمون‌های علمی",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "${filtered.size.toPersianDigits()} آزمون",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Test Cards
        items(filtered, key = { it.id }) { item ->
            TestCatalogCard(
                item = item,
                hasInProgress = sessions.any { it.testId == item.id },
                onClick = { onOpenTestIntro(item.id) },
            )
        }
    }
}

@Composable
private fun ResumeSessionCard(
    item: TestManifestItem,
    session: InProgressSession,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
) {
    val answered = session.answers.size
    val total = item.questionCount.coerceAtLeast(1)
    val progress = (answered.toFloat() / total).coerceIn(0f, 1f)
    val extra = LocalPorsaColors.current

    Surface(
        modifier = Modifier
            .width(268.dp)
            .clickable(onClick = onResume),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.shortCode,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(
                    onClick = onDiscard,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف آزمون نیمه‌تمام",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                trackColor = extra.subtleSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${answered.toPersianDigits()} از ${total.toPersianDigits()} سوال پاسخ داده شده • ادامه",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun TestCatalogCard(
    item: TestManifestItem,
    hasInProgress: Boolean,
    onClick: () -> Unit,
) {
    val extra = LocalPorsaColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(resolveTestCoverRes(item.coverRes)),
                contentDescription = item.title,
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, extra.border, RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "\u2066${item.shortCode}\u2069",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = extra.subtleSurface,
                    ) {
                        Text(
                            text = item.categoryTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${item.questionCount.toPersianDigits()} سوال",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "حدود ${item.estimatedMinutes.toPersianDigits()} دقیقه",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (hasInProgress) {
                        Text(
                            text = "• نیمه‌تمام",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestIntroScreen(
    item: TestManifestItem,
    existingSession: InProgressSession?,
    onBack: () -> Unit,
    onStartOrResume: () -> Unit,
    onRestartFresh: () -> Unit,
) {
    val extra = LocalPorsaColors.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item.shortCode, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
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
            Image(
                painter = painterResource(resolveTestCoverRes(item.coverRes)),
                contentDescription = item.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, extra.border, RoundedCornerShape(22.dp)),
                contentScale = ContentScale.Crop,
            )

            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InfoPill(
                    icon = Icons.Rounded.Quiz,
                    title = "تعداد سوالات",
                    value = "${item.questionCount.toPersianDigits()} سوال",
                    modifier = Modifier.weight(1f),
                )
                InfoPill(
                    icon = Icons.Rounded.Schedule,
                    title = "زمان پیشنهادی",
                    value = "${item.estimatedMinutes.toPersianDigits()} دقیقه",
                    modifier = Modifier.weight(1f),
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extra.border),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("مبنای علمی و نحوه اجرا", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = item.scientificNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "تمامی پاسخ‌های شما به‌صورت خودکار ذخیره می‌شوند و هر زمان می‌توانید آزمون را متوقف کرده و بعداً ادامه دهید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            if (item.isClinical) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            Icons.Rounded.HealthAndSafety,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "تذکر اخلاقی و بالینی: این ابزار صرفاً جهت غربالگری و خودآگاهی طراحی شده است و به‌تنهایی جایگزین مصاحبه یا تشخیص متخصص روان‌شناس و روان‌پزشک نیست.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (existingSession != null) {
                Button(
                    onClick = onStartOrResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        "ادامه آزمون (${existingSession.answers.size.toPersianDigits()} از ${item.questionCount.toPersianDigits()})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(
                    onClick = onRestartFresh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text("شروع مجدد از سوال ۱")
                }
            } else {
                Button(
                    onClick = onStartOrResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        "شروع آزمون",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val extra = LocalPorsaColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.border),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}
