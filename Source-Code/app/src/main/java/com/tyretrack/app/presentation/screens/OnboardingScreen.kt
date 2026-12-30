package com.tyretrack.app.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tyretrack.app.components.PrimaryButton
import com.tyretrack.app.components.SecondaryButton
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val title: String,
    val description: String,
    val illustration: Illustration
)

private enum class Illustration {
    Pressure,
    Rotation,
    Alerts
}

private val pages = listOf(
    OnboardingPage(
        "Know every tyre's pressure",
        "Log PSI or BAR readings, compare each position and keep a clear pressure history for every vehicle.",
        Illustration.Pressure
    ),
    OnboardingPage(
        "Plan rotations with confidence",
        "Schedule tyre rotations, track from/to positions and keep a complete record of every movement.",
        Illustration.Rotation
    ),
    OnboardingPage(
        "Never miss tyre maintenance",
        "Create pressure, rotation, replacement and service reminders before a small issue becomes a problem.",
        Illustration.Alerts
    )
)

@Composable
fun OnboardingScreen(onGetStarted: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val lastPage = pagerState.currentPage == pages.lastIndex

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        val compactHeight = maxHeight < 620.dp
        val illustrationSize = when {
            compactHeight -> 145.dp
            maxWidth < 380.dp -> 190.dp
            else -> 230.dp
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onGetStarted) {
                    Text("Skip")
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { page ->
                OnboardingPageContent(
                    page = pages[page],
                    illustrationSize = illustrationSize
                )
            }

            PageIndicators(
                count = pages.size,
                selected = pagerState.currentPage
            )

            Spacer(Modifier.height(if (compactHeight) 12.dp else 20.dp))

            Row(
                Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (pagerState.currentPage > 0) {
                    SecondaryButton(
                        text = "Back",
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                PrimaryButton(
                    text = if (lastPage) "Get started" else "Next",
                    onClick = {
                        if (lastPage) {
                            onGetStarted()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun OnboardingPageContent(page: OnboardingPage, illustrationSize: Dp) {
    Column(
        Modifier
            .fillMaxSize()
            .widthIn(max = 560.dp)
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        OnboardingIllustration(page.illustration, illustrationSize)
        Spacer(Modifier.height(24.dp))
        Text(
            page.title,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            page.description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PageIndicators(count: Int, selected: Int) {
    Row(horizontalArrangement = Arrangement.Center) {
        repeat(count) { index ->
            val isSelected = index == selected
            Box(
                Modifier
                    .size(if (isSelected) 28.dp else 8.dp, 8.dp)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        CircleShape
                    )
            )
            if (index != count - 1) Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
private fun OnboardingIllustration(type: Illustration, size: Dp) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outline

    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h / 2f)

        drawRoundRect(
            color = surface.copy(alpha = 0.92f),
            topLeft = Offset(w * 0.07f, h * 0.08f),
            size = Size(w * 0.86f, h * 0.84f),
            cornerRadius = CornerRadius(w * 0.09f)
        )

        when (type) {
            Illustration.Pressure -> {
                drawCircle(color = secondary, radius = w * 0.11f, center = Offset(w * 0.31f, h * 0.61f))
                drawCircle(color = secondary, radius = w * 0.11f, center = Offset(w * 0.69f, h * 0.61f))
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(w * 0.22f, h * 0.39f),
                    size = Size(w * 0.56f, h * 0.22f),
                    cornerRadius = CornerRadius(w * 0.07f)
                )
                drawRoundRect(
                    color = surface,
                    topLeft = Offset(w * 0.34f, h * 0.25f),
                    size = Size(w * 0.32f, h * 0.16f),
                    cornerRadius = CornerRadius(w * 0.04f)
                )
                drawCircle(
                    color = primary,
                    radius = w * 0.16f,
                    center = Offset(w * 0.52f, h * 0.56f),
                    style = Stroke(w * 0.025f)
                )
                drawLine(
                    color = primary,
                    start = Offset(w * 0.52f, h * 0.56f),
                    end = Offset(w * 0.61f, h * 0.46f),
                    strokeWidth = w * 0.025f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = primary, radius = w * 0.025f, center = Offset(w * 0.52f, h * 0.56f))
            }
            Illustration.Rotation -> {
                val tyreCenters = listOf(
                    Offset(w * 0.33f, h * 0.34f),
                    Offset(w * 0.67f, h * 0.34f),
                    Offset(w * 0.33f, h * 0.68f),
                    Offset(w * 0.67f, h * 0.68f)
                )
                tyreCenters.forEach { tyre ->
                    drawCircle(color = secondary, radius = w * 0.105f, center = tyre)
                    drawCircle(color = primary, radius = w * 0.052f, center = tyre)
                    drawCircle(color = surface, radius = w * 0.018f, center = tyre)
                }
                drawArc(
                    color = primary,
                    startAngle = 210f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(w * 0.23f, h * 0.22f),
                    size = Size(w * 0.54f, h * 0.56f),
                    style = Stroke(w * 0.028f, cap = StrokeCap.Round)
                )
                drawLine(
                    color = primary,
                    start = Offset(w * 0.75f, h * 0.39f),
                    end = Offset(w * 0.68f, h * 0.33f),
                    strokeWidth = w * 0.028f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = primary,
                    start = Offset(w * 0.75f, h * 0.39f),
                    end = Offset(w * 0.68f, h * 0.45f),
                    strokeWidth = w * 0.028f,
                    cap = StrokeCap.Round
                )
            }
            Illustration.Alerts -> {
                drawRoundRect(
                    color = secondary,
                    topLeft = Offset(w * 0.19f, h * 0.23f),
                    size = Size(w * 0.62f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.055f)
                )
                drawCircle(
                    color = primary,
                    radius = w * 0.17f,
                    center = Offset(w * 0.50f, h * 0.49f)
                )
                drawRoundRect(
                    color = surface,
                    topLeft = Offset(w * 0.45f, h * 0.34f),
                    size = Size(w * 0.10f, h * 0.23f),
                    cornerRadius = CornerRadius(w * 0.045f)
                )
                drawCircle(
                    color = surface,
                    radius = w * 0.045f,
                    center = Offset(w * 0.50f, h * 0.61f)
                )
                drawCircle(
                    color = primary,
                    radius = w * 0.055f,
                    center = Offset(w * 0.72f, h * 0.29f)
                )
                drawLine(
                    color = outline,
                    start = Offset(w * 0.30f, h * 0.84f),
                    end = Offset(w * 0.70f, h * 0.84f),
                    strokeWidth = w * 0.018f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
