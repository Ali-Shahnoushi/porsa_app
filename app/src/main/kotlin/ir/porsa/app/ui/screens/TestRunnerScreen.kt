package ir.porsa.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import ir.porsa.app.ui.common.formatTimerSeconds
import ir.porsa.app.ui.common.toPersianDigits
import ir.porsa.app.ui.theme.LocalPorsaColors
import ir.porsa.app.ui.viewmodel.RunnerQuestion
import ir.porsa.app.ui.viewmodel.TestRunnerViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestRunnerScreen(
    viewModel: TestRunnerViewModel,
    onExitToHome: () -> Unit,
    onCompletedResult: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val extra = LocalPorsaColors.current

    var showExitDialog by remember { mutableStateOf(false) }
    var showNavigatorSheet by remember { mutableStateOf(false) }
    var showIncompleteWarning by remember { mutableStateOf(false) }

    BackHandler { showExitDialog = true }

    if (state.isLoading || state.questions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val totalCount = state.questions.size
    val currentQ = state.questions[state.currentIndex]
    val answeredCount = state.answers.size
    val progressFraction by animateFloatAsState(
        targetValue = (state.currentIndex + 1).toFloat() / totalCount,
        animationSpec = tween(250),
        label = "runnerProgress",
    )

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = { showExitDialog = true }) {
                        Icon(Icons.Rounded.Close, contentDescription = "خروج از آزمون")
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showNavigatorSheet = true }
                            .padding(vertical = 4.dp),
                    ) {
                        Text(
                            text = "سوال ${(state.currentIndex + 1).toPersianDigits()} از ${totalCount.toPersianDigits()}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${answeredCount.toPersianDigits()} پاسخ ثبت شده • مرور سوالات",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    if (state.remainingSeconds != null) {
                        val sec = state.remainingSeconds ?: 0
                        val lowTime = sec <= 120
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (lowTime) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = "زمان باقی‌مانده",
                                    tint = if (lowTime) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = formatTimerSeconds(sec),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (lowTime) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }
                }
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = extra.subtleSurface,
                )
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extra.border),
                modifier = Modifier.navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { viewModel.goToPrevious() },
                        enabled = state.currentIndex > 0,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("قبلی")
                    }

                    Spacer(Modifier.weight(1f))

                    val isLast = state.currentIndex == totalCount - 1
                    val allAnswered = answeredCount == totalCount
                    if (isLast || allAnswered) {
                        Button(
                            onClick = {
                                if (!allAnswered) {
                                    showIncompleteWarning = true
                                } else {
                                    scope.launch {
                                        val id = viewModel.submitTest()
                                        if (id > 0) onCompletedResult(id)
                                    }
                                }
                            },
                            enabled = !state.isSubmitting,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.isSubmitting) "در حال محاسبه..." else "پایان و تحلیل نتیجه")
                        }
                    } else {
                        Button(
                            onClick = { viewModel.goToNext() },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("بعدی")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = state.currentIndex,
            transitionSpec = {
                val forward = targetState >= initialState
                (slideInHorizontally(tween(260)) { if (forward) -it / 3 else it / 3 } + fadeIn(tween(240))) togetherWith
                    (slideOutHorizontally(tween(220)) { if (forward) it / 3 else -it / 3 } + fadeOut(tween(180)))
            },
            label = "questionTransition",
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) { idx ->
            val q = state.questions[idx]
            val selectedVal = state.answers[q.id]

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                ) {
                    Text(
                        text = q.subscaleLabel.toPersianDigits(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                when (q) {
                    is RunnerQuestion.Mbti -> {
                        Text(
                            text = "کدام گزینه نمایانگر عملکرد طبیعی‌تر و بدون سانسور شماست؟",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        RunnerOptionCard(
                            badge = "الف",
                            text = q.q.optionA.text,
                            selected = selectedVal == 0,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.selectAnswer(q.id, 0, onCompletedResult)
                            },
                        )
                        RunnerOptionCard(
                            badge = "ب",
                            text = q.q.optionB.text,
                            selected = selectedVal == 1,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.selectAnswer(q.id, 1, onCompletedResult)
                            },
                        )
                    }

                    is RunnerQuestion.Likert -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, extra.border),
                        ) {
                            Text(
                                text = q.q.text.toPersianDigits(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(18.dp),
                            )
                        }
                        q.options.forEach { (scoreVal, label) ->
                            RunnerOptionCard(
                                badge = scoreVal.toPersianDigits(),
                                text = label,
                                selected = selectedVal == scoreVal,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.selectAnswer(q.id, scoreVal, onCompletedResult)
                                },
                            )
                        }
                    }

                    is RunnerQuestion.Bdi -> {
                        val promptText = q.q.stem?.takeIf { it.isNotBlank() }
                            ?: "در بازه دو هفته گذشته تا امروز، کدام عبارت وضعیت شما را دقیق‌تر توصیف می‌کند؟"
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, extra.border),
                        ) {
                            Text(
                                text = promptText.toPersianDigits(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(18.dp),
                            )
                        }
                        q.q.options.forEach { opt ->
                            RunnerOptionCard(
                                badge = opt.score.toPersianDigits(),
                                text = opt.text,
                                selected = selectedVal == opt.score,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.selectAnswer(q.id, opt.score, onCompletedResult)
                                },
                            )
                        }
                    }

                    is RunnerQuestion.Raven -> {
                        Text(
                            text = "الگوی حاکم بر سطرها و ستون‌ها را کشف کرده و گزینه جایگزین [ ؟ ] را انتخاب کنید (برای بزرگ‌نمایی دو انگشت را باز کنید):",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        ZoomableRavenMatrixCard(imageAsset = q.q.imageAsset)

                        val letters = listOf("A", "B", "C", "D", "E", "F")
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                for (rowIdx in 0..1) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        for (colIdx in 0..2) {
                                            val optIdx = rowIdx * 3 + colIdx
                                            val letter = letters[optIdx]
                                            val isSel = selectedVal == optIdx
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 52.dp)
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        viewModel.selectAnswer(q.id, optIdx, onCompletedResult)
                                                    },
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(
                                                    width = if (isSel) 2.dp else 1.dp,
                                                    color = if (isSel) MaterialTheme.colorScheme.primary else extra.border,
                                                ),
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                                                    Text(
                                                        text = "گزینه $letter",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("توقف موقت آزمون") },
            text = { Text("پاسخ‌های ثبت‌شده شما ذخیره شده‌اند. آیا می‌خواهید از آزمون خارج شوید و بعداً ادامه دهید؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.persistProgressOnExit()
                        showExitDialog = false
                        onExitToHome()
                    },
                ) {
                    Text("ذخیره و خروج")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("ادامه آزمون")
                }
            },
        )
    }

    if (showIncompleteWarning) {
        val firstUnansweredIdx = state.questions.indexOfFirst { it.id !in state.answers }
        AlertDialog(
            onDismissRequest = { showIncompleteWarning = false },
            title = { Text("سوالات بی‌پاسخ") },
            text = {
                Text(
                    "تاکنون ${answeredCount.toPersianDigits()} از ${totalCount.toPersianDigits()} سوال پاسخ داده شده است. برای محاسبه دقیق علمی، بهتر است به تمام سوالات پاسخ دهید.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showIncompleteWarning = false
                        if (firstUnansweredIdx >= 0) {
                            viewModel.jumpToQuestion(firstUnansweredIdx)
                        }
                    },
                ) {
                    Text("رفتن به اولین سوال بی‌پاسخ")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showIncompleteWarning = false
                        scope.launch {
                            val id = viewModel.submitTest()
                            if (id > 0) onCompletedResult(id)
                        }
                    },
                ) {
                    Text("ثبت نهایی با وضعیت فعلی")
                }
            },
        )
    }

    if (showNavigatorSheet) {
        ModalBottomSheet(onDismissRequest = { showNavigatorSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "نقشه سوالات (${answeredCount.toPersianDigits()} از ${totalCount.toPersianDigits()} تکمیل شده)",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 48.dp),
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(state.questions) { index, q ->
                        val isAnswered = q.id in state.answers
                        val isCurrent = index == state.currentIndex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isCurrent -> MaterialTheme.colorScheme.primary
                                        isAnswered -> MaterialTheme.colorScheme.secondaryContainer
                                        else -> extra.subtleSurface
                                    },
                                )
                                .clickable {
                                    viewModel.jumpToQuestion(index)
                                    showNavigatorSheet = false
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = (index + 1).toPersianDigits(),
                                style = MaterialTheme.typography.labelLarge,
                                color = when {
                                    isCurrent -> MaterialTheme.colorScheme.onPrimary
                                    isAnswered -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RunnerOptionCard(
    badge: String,
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val extra = LocalPorsaColors.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        animationSpec = tween(180),
        label = "optBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else extra.border,
        animationSpec = tween(180),
        label = "optBorder",
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.01f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "optScale",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.8.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else extra.subtleSurface,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = text.toPersianDigits(),
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ZoomableRavenMatrixCard(imageAsset: String) {
    var scale by remember(imageAsset) { mutableFloatStateOf(1f) }
    var offset by remember(imageAsset) { mutableStateOf(Offset.Zero) }
    val extra = LocalPorsaColors.current

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Controlled light surface even in Dark Theme so matrix geometric contrast stays exact
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.35f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .border(1.5.dp, extra.border, RoundedCornerShape(18.dp))
                .pointerInput(imageAsset) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 3f)
                        scale = nextScale
                        offset = if (nextScale > 1f) {
                            Offset(
                                (offset.x + pan.x).coerceIn(-300f, 300f),
                                (offset.y + pan.y).coerceIn(-240f, 240f),
                            )
                        } else {
                            Offset.Zero
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = "file:///android_asset/$imageAsset",
                contentDescription = "ماتریس تصویری ریون",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
                contentScale = ContentScale.Fit,
            )

            if (scale > 1.05f) {
                SmallFloatingActionButton(
                    onClick = {
                        scale = 1f
                        offset = Offset.Zero
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                ) {
                    Icon(
                        Icons.Rounded.ZoomOutMap,
                        contentDescription = "بازنشانی بزرگ‌نمایی",
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
        Text(
            text = if (scale > 1.05f) "بزرگ‌نمایی فعال است" else "برای بزرگ‌نمایی ماتریس، تصویر را با دو انگشت بکشید",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
