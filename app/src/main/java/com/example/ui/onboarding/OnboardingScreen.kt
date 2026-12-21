package com.example.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.DarkOrangePrimary
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SoftNeutralSurface
import kotlinx.coroutines.launch

private data class MinimalSlide(
    val headline: String,
    val subtitle: String,
    val visualType: Int
)

private val MinimalSlides = listOf(
    MinimalSlide(
        headline = "Maîtrisez votre argent.",
        subtitle = "Chaque franc CFA, suivi en toute clarté.",
        visualType = 0
    ),
    MinimalSlide(
        headline = "Gardez la discipline.",
        subtitle = "Des plafonds simples pour tenir votre cap.",
        visualType = 1
    ),
    MinimalSlide(
        headline = "Bâtissez votre avenir.",
        subtitle = "Épargnez régulièrement, mois après mois.",
        visualType = 2
    )
)

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { MinimalSlides.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == MinimalSlides.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("korosili_onboarding_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimal Top Bar: Logo + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_korosili_piggy_fg_1797851059823),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "KOROSILI",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = PitchBlack
                    )
                }

                if (!isLastPage) {
                    TextButton(
                        onClick = onComplete,
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = "Passer",
                            style = MaterialTheme.typography.labelLarge,
                            color = MutedInk
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }

            // Clean Visual-First Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                MinimalSlidePage(slide = MinimalSlides[page])
            }

            // Bottom: Minimal Dots + Single Solid Action Button
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MinimalSlides.indices.forEach { index ->
                            val selected = pagerState.currentPage == index
                            val width by animateDpAsState(
                                targetValue = if (selected) 26.dp else 8.dp,
                                animationSpec = spring(),
                                label = "indicator_width"
                            )
                            val color by animateColorAsState(
                                targetValue = if (selected) DarkOrangePrimary else HairlineBorder,
                                label = "indicator_color"
                            )
                            Box(
                                modifier = Modifier
                                    .width(width)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (isLastPage) {
                            onComplete()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLastPage) DarkOrangePrimary else PitchBlack,
                        contentColor = PureWhiteSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag(if (isLastPage) "onboarding_start_button" else "onboarding_next_button")
                ) {
                    Text(
                        text = if (isLastPage) "Commencer" else "Suivant",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isLastPage) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalSlidePage(slide: MinimalSlide) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        // Hero Visual Frame (Clean, Zero Gradients)
        Surface(
            color = if (slide.visualType == 0) PureWhiteSurface else PitchBlack,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(
                1.dp,
                if (slide.visualType == 0) HairlineBorder else PitchBlack
            ),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .height(340.dp)
        ) {
            if (slide.visualType == 0) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_onboarding_hero_user),
                        contentDescription = "Gestion financière sereine avec Korosili",
                        contentScale = ContentScale.Crop,
                        alignment = BiasAlignment(0.55f, -0.15f),
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = PitchBlack,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "XOF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = DarkOrangePrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            } else {
                MinimalDisciplineGraphic(
                    type = slide.visualType,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = slide.headline,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = PitchBlack
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = slide.subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MutedInk
        )
    }
}

@Composable
private fun MinimalDisciplineGraphic(
    type: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        if (type == 1) {
            // Slide 2: Disciplined Cap Line + Controlled Vertical Columns
            val baselineY = h * 0.86f
            val capY = h * 0.34f
            val count = 5
            val gap = 16.dp.toPx()
            val totalW = w * 0.86f
            val startX = (w - totalW) / 2f
            val barW = (totalW - gap * (count - 1)) / count
            val ratios = listOf(0.42f, 0.56f, 0.48f, 0.62f, 0.50f)

            drawLine(
                color = DarkOrangePrimary,
                start = Offset(w * 0.04f, capY),
                end = Offset(w * 0.96f, capY),
                strokeWidth = 2.5.dp.toPx()
            )
            drawCircle(
                color = DarkOrangePrimary,
                radius = 5.dp.toPx(),
                center = Offset(w * 0.96f, capY)
            )

            ratios.forEachIndexed { idx, ratio ->
                val x = startX + idx * (barW + gap)
                val barH = (baselineY - h * 0.16f) * ratio
                val color = if (idx == 3) DarkOrangePrimary else if (idx % 2 == 0) PureWhiteSurface else SoftNeutralSurface
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, baselineY - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        } else {
            // Slide 3: Ascending Savings Pillars
            val baselineY = h * 0.88f
            val count = 5
            val gap = 16.dp.toPx()
            val totalW = w * 0.86f
            val startX = (w - totalW) / 2f
            val barW = (totalW - gap * (count - 1)) / count
            val ratios = listOf(0.24f, 0.40f, 0.56f, 0.74f, 0.92f)

            ratios.forEachIndexed { idx, ratio ->
                val x = startX + idx * (barW + gap)
                val barH = (h * 0.72f) * ratio
                val color = when (idx) {
                    4 -> DarkOrangePrimary
                    3 -> PureWhiteSurface
                    else -> CharcoalBorder
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, baselineY - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
            drawLine(
                color = CharcoalBorder,
                start = Offset(startX, baselineY + 6.dp.toPx()),
                end = Offset(startX + totalW, baselineY + 6.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}
