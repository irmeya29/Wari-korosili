package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BudgetAccount
import com.example.data.model.BudgetCategory
import com.example.data.model.BudgetTag
import com.example.data.model.BudgetTransaction
import com.example.data.model.TransactionType
import com.example.ui.theme.ChampagneAmber
import com.example.ui.theme.CoralError
import com.example.ui.theme.DarkOrangePrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoAmountLarge
import com.example.ui.theme.MonoAmountMedium
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.SkyTransfer
import com.example.ui.theme.parseHexColor
import com.example.util.AnnualMonthStats
import com.example.util.IconCatalog
import com.example.util.KoraDate
import com.example.util.XofFormatter
import com.example.viewmodel.CategoryExpenseSlice
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun ExecutiveCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        content = content
    )
}

@Composable
fun BudgetProgressBar(
    ratio: Float,
    modifier: Modifier = Modifier
) {
    val clamped = ratio.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "budget_progress"
    )
    val barColor = when {
        ratio > 1.0f -> CoralError
        ratio >= 0.8f -> ChampagneAmber
        else -> DarkOrangePrimary
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(7.dp)
                .clip(CircleShape)
                .background(barColor)
        )
    }
}

@Composable
fun InteractiveCategoryDonutChart(
    slices: List<CategoryExpenseSlice>,
    selectedIndex: Int?,
    onSelectSlice: (Int?) -> Unit,
    hideBalances: Boolean = false,
    defaultCenterLabel: String = "Dépenses",
    modifier: Modifier = Modifier
) {
    val totalXof = slices.sumOf { it.totalXof }
    var animTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(slices) { animTarget = 1f }
    val sweepProgress by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessLow),
        label = "donut_sweep"
    )

    val sliceAngles = remember(slices, totalXof) {
        var currentStart = -90f
        slices.map { slice ->
            val sweep = if (totalXof > 0L) (slice.totalXof.toFloat() / totalXof.toFloat()) * 360f else 0f
            val range = currentStart to sweep
            currentStart += sweep
            range
        }
    }

    val selectedSlice = selectedIndex?.let { slices.getOrNull(it) }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(204.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(192.dp)
                .pointerInput(sliceAngles) {
                    detectTapGestures { offset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        val dist = hypot(dx, dy)
                        val outerRadius = minOf(cx, cy)
                        val innerRadius = outerRadius * 0.45f
                        if (dist in innerRadius..outerRadius) {
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            if (angle < -90f) angle += 360f
                            val hitIdx = sliceAngles.indexOfFirst { (start, sweep) ->
                                angle >= start && angle <= start + sweep
                            }
                            if (hitIdx >= 0) {
                                onSelectSlice(if (selectedIndex == hitIdx) null else hitIdx)
                            }
                        } else {
                            onSelectSlice(null)
                        }
                    }
                }
        ) {
            val strokePx = 22.dp.toPx()
            val selectedStrokePx = 28.dp.toPx()
            val inset = selectedStrokePx / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            if (slices.isEmpty() || totalXof <= 0L) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx)
                )
            } else {
                slices.forEachIndexed { idx, slice ->
                    val (startAngle, fullSweep) = sliceAngles[idx]
                    val isSelected = selectedIndex == idx
                    val gap = if (slices.size > 1) 2.2f else 0f
                    val drawnSweep = ((fullSweep - gap).coerceAtLeast(1f)) * sweepProgress
                    val color = parseHexColor(slice.category?.colorHex ?: "#0A0A0A")
                    val alpha = if (selectedIndex == null || isSelected) 1f else 0.25f

                    drawArc(
                        color = color.copy(alpha = alpha),
                        startAngle = startAngle + gap / 2f,
                        sweepAngle = drawnSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = if (isSelected) selectedStrokePx else strokePx,
                            cap = StrokeCap.Butt
                        )
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Text(
                text = selectedSlice?.category?.name ?: if (selectedSlice != null) "Autre" else defaultCenterLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = XofFormatter.formatCompactOrMask(selectedSlice?.totalXof ?: totalXof, hideBalances),
                style = MonoAmountLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (selectedSlice != null) {
                    "${String.format(java.util.Locale.FRANCE, "%.1f", selectedSlice.sharePercent)} % • ${selectedSlice.transactionCount} op."
                } else {
                    "FCFA"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun AnnualComparisonBarChart(
    monthlyStats: List<AnnualMonthStats>,
    selectedMonth: Int?,
    onSelectMonth: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxVal = remember(monthlyStats) {
        max(1L, monthlyStats.maxOfOrNull { max(it.incomeXof, it.expenseXof) } ?: 1L)
    }
    var animTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(monthlyStats) { animTarget = 1f }
    val heightProgress by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
        label = "annual_bars"
    )

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val highlightBg = MaterialTheme.colorScheme.primaryContainer
    val incomeBarColor = MaterialTheme.colorScheme.onSurface

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp)
                .pointerInput(monthlyStats) {
                    detectTapGestures { offset ->
                        val colWidth = size.width / 12f
                        val idx = (offset.x / colWidth).toInt().coerceIn(0, 11)
                        onSelectMonth(idx + 1)
                    }
                }
        ) {
            val topPad = 14.dp.toPx()
            val bottomPad = 8.dp.toPx()
            val chartHeight = size.height - topPad - bottomPad
            val colWidth = size.width / 12f

            for (step in 0..3) {
                val y = topPad + chartHeight * (step / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val netPoints = mutableListOf<Offset>()

            monthlyStats.forEachIndexed { idx, stats ->
                val colLeft = idx * colWidth
                if (selectedMonth == stats.month) {
                    drawRoundRect(
                        color = highlightBg,
                        topLeft = Offset(colLeft + 2.dp.toPx(), topPad),
                        size = Size(colWidth - 4.dp.toPx(), chartHeight),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                }

                val barWidth = (colWidth * 0.30f).coerceAtLeast(4.dp.toPx())
                val centerX = colLeft + colWidth / 2f

                val incomeH = (stats.incomeXof.toFloat() / maxVal.toFloat()) * chartHeight * heightProgress
                val expenseH = (stats.expenseXof.toFloat() / maxVal.toFloat()) * chartHeight * heightProgress

                if (incomeH > 0f) {
                    drawRoundRect(
                        color = incomeBarColor,
                        topLeft = Offset(centerX - barWidth - 1.5.dp.toPx(), topPad + chartHeight - incomeH),
                        size = Size(barWidth, incomeH.coerceAtLeast(2.dp.toPx())),
                        cornerRadius = CornerRadius(3.dp.toPx())
                    )
                }
                if (expenseH > 0f) {
                    drawRoundRect(
                        color = DarkOrangePrimary,
                        topLeft = Offset(centerX + 1.5.dp.toPx(), topPad + chartHeight - expenseH),
                        size = Size(barWidth, expenseH.coerceAtLeast(2.dp.toPx())),
                        cornerRadius = CornerRadius(3.dp.toPx())
                    )
                }

                val netRatio = ((stats.netXof.coerceAtLeast(0L)).toFloat() / maxVal.toFloat()) * heightProgress
                netPoints.add(Offset(centerX, topPad + chartHeight - netRatio * chartHeight))
            }

            if (netPoints.size >= 2) {
                val path = Path().apply {
                    moveTo(netPoints.first().x, netPoints.first().y)
                    for (i in 1 until netPoints.size) {
                        lineTo(netPoints[i].x, netPoints[i].y)
                    }
                }
                drawPath(
                    path = path,
                    color = EmeraldPrimary,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            KoraDate.MONTH_SHORT_FR.forEachIndexed { idx, label ->
                val isSelected = selectedMonth == idx + 1
                Text(
                    text = label.take(1),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectMonth(idx + 1) }
                        .padding(vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionRowItem(
    transaction: BudgetTransaction,
    category: BudgetCategory?,
    account: BudgetAccount?,
    toAccount: BudgetAccount?,
    tags: List<BudgetTag>,
    hideBalances: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTransfer = transaction.transactionType == TransactionType.TRANSFER
    val accentColor = when (transaction.transactionType) {
        TransactionType.INCOME -> EmeraldPrimary
        TransactionType.EXPENSE -> DarkOrangePrimary
        TransactionType.TRANSFER -> SkyTransfer
    }
    val badgeColor = if (isTransfer) {
        SkyTransfer
    } else {
        parseHexColor(category?.colorHex ?: "#0A0A0A")
    }
    val iconVector = if (isTransfer) {
        Icons.Rounded.SwapHoriz
    } else {
        IconCatalog.iconFor(category?.iconKey)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("transaction_item_${transaction.id}"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = badgeColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = category?.name ?: transaction.transactionType.labelFr,
                        tint = badgeColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaLine = if (isTransfer) {
                    "${account?.name ?: "Compte"} → ${toAccount?.name ?: "Compte"}"
                } else {
                    listOfNotNull(category?.name, account?.name).joinToString(" • ")
                }
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (tags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(5.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tags.take(3).forEach { tag ->
                            val tagColor = parseHexColor(tag.colorHex)
                            Surface(
                                color = tagColor.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "#${tag.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tagColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                val formattedAmount = if (hideBalances) {
                    "•••••• F"
                } else {
                    when (transaction.transactionType) {
                        TransactionType.INCOME -> "+${XofFormatter.format(transaction.amountXof)}"
                        TransactionType.EXPENSE -> "-${XofFormatter.format(transaction.amountXof)}"
                        TransactionType.TRANSFER -> XofFormatter.format(transaction.amountXof)
                    }
                }
                Text(
                    text = formattedAmount,
                    style = MonoAmountMedium,
                    color = accentColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = KoraDate.fromEpochDay(transaction.dateEpochDay).formatDayMonthFr(),
                    style = MonoAmountSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    ExecutiveCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
