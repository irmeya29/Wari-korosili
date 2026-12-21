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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.DarkOrangePrimary
import com.example.ui.theme.DarkOrangeTint
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SoftNeutralSurface
import kotlinx.coroutines.launch

private data class DisciplineSlide(
    val stepIndex: String,
    val pillarLabel: String,
    val headline: String,
    val body: String,
    val disciplineQuote: String,
    val illustrationIndex: Int
)

private val DisciplineSlides = listOf(
    DisciplineSlide(
        stepIndex = "01",
        pillarLabel = "CLARTÉ & MAÎTRISE",
        headline = "La discipline avant les chiffres.",
        body = "Savoir où va chaque franc CFA est le premier acte de sérénité. Observez vos flux essentiels sans bruit ni surcharge.",
        disciplineQuote = "Ce qui se mesure calmement se maîtrise durablement.",
        illustrationIndex = 0
    ),
    DisciplineSlide(
        stepIndex = "02",
        pillarLabel = "RIGUEUR AU QUOTIDIEN",
        headline = "Fixez un cap. Tenez la ligne.",
        body = "Un budget respecté n'est pas une privation : c'est une décision consciente qui protège vos priorités mois après mois.",
        disciplineQuote = "Des habitudes régulières créent une liberté durable.",
        illustrationIndex = 1
    ),
    DisciplineSlide(
        stepIndex = "03",
        pillarLabel = "VISION LONG TERME",
        headline = "Bâtissez votre patrimoine, pas à pas.",
        body = "Prenez de la hauteur sur votre année entière, sécurisez votre épargne et avancez avec la précision d'un gestionnaire.",
        disciplineQuote = "La constance l'emporte toujours sur l'urgence.",
        illustrationIndex = 2
    )
)

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { DisciplineSlides.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == DisciplineSlides.lastIndex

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
                .widthIn(max = 580.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Minimal Brand Mark + Skip button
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
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "KOROSILI",
                        style = MaterialTheme.typography.titleMedium,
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

            // Editorial Horizontal Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                DisciplineSlideContent(slide = DisciplineSlides[page])
            }

            // Bottom Controls: Flat Indicator Pills + Institutional CTA
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DisciplineSlides.indices.forEach { index ->
                            val selected = pagerState.currentPage == index
                            val width by animateDpAsState(
                                targetValue = if (selected) 28.dp else 8.dp,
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

                    Text(
                        text = "${pagerState.currentPage + 1} / ${DisciplineSlides.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedInk
                    )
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
                        text = if (isLastPage) "Commencer avec discipline" else "Continuer",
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
private fun DisciplineSlideContent(slide: DisciplineSlide) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        // Architectural Flat Swiss Fintech Visual Frame (ZERO Gradients)
        Surface(
            color = PitchBlack,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(236.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = "PRINCIPE ${slide.stepIndex}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DarkOrangePrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                DisciplineGeometricArt(
                    illustrationIndex = slide.illustrationIndex,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .align(Alignment.BottomCenter)
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = slide.pillarLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
            color = DarkOrangePrimary
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = slide.headline,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = PitchBlack
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = slide.body,
            style = MaterialTheme.typography.bodyLarge,
            color = MutedInk
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Crisp Editorial Discipline Quote Strip
        Surface(
            color = PureWhiteSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(28.dp)
                        .clip(CircleShape)
                        .background(DarkOrangePrimary)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = slide.disciplineQuote,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = PitchBlack
                )
            }
        }
    }
}

@Composable
private fun DisciplineGeometricArt(
    illustrationIndex: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        when (illustrationIndex) {
            0 -> {
                // Slide 1: Precision ring + balanced horizontal discipline rails
                val radius = minOf(w, h) * 0.36f
                val center = Offset(w * 0.28f, h * 0.56f)
                drawCircle(
                    color = CharcoalBorder,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 12.dp.toPx())
                )
                drawArc(
                    color = DarkOrangePrimary,
                    startAngle = -90f,
                    sweepAngle = 245f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Butt)
                )
                drawCircle(
                    color = PureWhiteSurface,
                    radius = 6.dp.toPx(),
                    center = center
                )

                val leftX = w * 0.54f
                val barW = w * 0.40f
                val barH = 10.dp.toPx()
                val ys = listOf(h * 0.32f, h * 0.52f, h * 0.72f)
                val fills = listOf(0.92f, 0.64f, 0.42f)
                val colors = listOf(PureWhiteSurface, DarkOrangePrimary, DarkOrangeTint)
                ys.forEachIndexed { idx, y ->
                    drawRoundRect(
                        color = CharcoalBorder,
                        topLeft = Offset(leftX, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        color = colors[idx],
                        topLeft = Offset(leftX, y),
                        size = Size(barW * fills[idx], barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }

            1 -> {
                // Slide 2: Disciplined Cap Line + Controlled Vertical Columns
                val baselineY = h * 0.88f
                val capY = h * 0.34f
                val count = 6
                val slotW = w / (count + 1)
                val barW = slotW * 0.54f
                val heights = listOf(0.42f, 0.58f, 0.50f, 0.64f, 0.54f, 0.48f)

                // Horizontal cap reference line in Dark Orange
                drawLine(
                    color = DarkOrangePrimary,
                    start = Offset(w * 0.05f, capY),
                    end = Offset(w * 0.95f, capY),
                    strokeWidth = 2.dp.toPx()
                )
                drawCircle(
                    color = DarkOrangePrimary,
                    radius = 5.dp.toPx(),
                    center = Offset(w * 0.95f, capY)
                )

                heights.forEachIndexed { idx, ratio ->
                    val cx = slotW * (idx + 1)
                    val barH = (baselineY - h * 0.14f) * ratio
                    val color = if (idx == 3) DarkOrangePrimary else if (idx % 2 == 0) PureWhiteSurface else SoftNeutralSurface
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(cx - barW / 2f, baselineY - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }

            else -> {
                // Slide 3: Compounding Discipline Pillars Ascending Cleanly
                val baselineY = h * 0.90f
                val count = 5
                val gap = 14.dp.toPx()
                val totalW = w * 0.84f
                val startX = (w - totalW) / 2f
                val barW = (totalW - gap * (count - 1)) / count
                val ratios = listOf(0.26f, 0.42f, 0.58f, 0.74f, 0.94f)

                ratios.forEachIndexed { idx, ratio ->
                    val x = startX + idx * (barW + gap)
                    val barH = (h * 0.76f) * ratio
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
                // Crisp anchor baseline
                drawLine(
                    color = CharcoalBorder,
                    start = Offset(startX, baselineY + 4.dp.toPx()),
                    end = Offset(startX + totalW, baselineY + 4.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }
    }
}
