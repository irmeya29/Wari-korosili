package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountType
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CoralError
import com.example.ui.theme.DarkOrangePrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoAmountLarge
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.OnDarkMuted
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.parseHexColor
import com.example.util.IconCatalog
import com.example.util.XofFormatter
import com.example.viewmodel.AccountWithBalance
import java.util.Locale

data class SegmentedOption<T>(
    val value: T,
    val label: String,
    val testTag: String? = null
)

/**
 * Uniform flat Swiss Fintech segmented control (zero checkmarks, high contrast, 48.dp touch targets).
 */
@Composable
fun <T> KorosiliSegmentedBar(
    options: List<SegmentedOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
    accentSelected: Boolean = true
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        val rowModifier = if (scrollable) {
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(4.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(4.dp)
        }

        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                val isSelected = option.value == selected
                val bgColor by animateColorAsState(
                    targetValue = when {
                        isSelected && accentSelected -> DarkOrangePrimary
                        isSelected -> MaterialTheme.colorScheme.secondary
                        else -> Color.Transparent
                    },
                    animationSpec = tween(durationMillis = 180),
                    label = "seg_bg"
                )
                val textColor by animateColorAsState(
                    targetValue = when {
                        isSelected && accentSelected -> PureWhiteSurface
                        isSelected -> MaterialTheme.colorScheme.onSecondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(durationMillis = 180),
                    label = "seg_text"
                )

                val itemMod = if (scrollable) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bgColor)
                        .clickable { onSelect(option.value) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                } else {
                    Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bgColor)
                        .clickable { onSelect(option.value) }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = if (option.testTag != null) itemMod.testTag(option.testTag) else itemMod
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Flat institutional Fintech wallet card for Accounts (ZERO gradients).
 * Uses Pitch Black cards for Vaults/Bank accounts and crisp bordered surface for Mobile Money/Cash.
 */
@Composable
fun AccountWalletCard(
    item: AccountWithBalance,
    hideBalances: Boolean,
    onClick: () -> Unit,
    onQuickTransfer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val acc = item.account
    val isDarkCard = acc.isVault || acc.accountType == AccountType.BANK || acc.accountType == AccountType.SAVINGS
    val containerColor = if (isDarkCard) PitchBlack else MaterialTheme.colorScheme.surface
    val borderColor = when {
        acc.isVault -> DarkOrangePrimary
        isDarkCard -> CharcoalBorder
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val primaryTextColor = if (isDarkCard) PureWhiteSurface else MaterialTheme.colorScheme.onSurface
    val secondaryTextColor = if (isDarkCard) OnDarkMuted else MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = if (isDarkCard) CharcoalBorder else MaterialTheme.colorScheme.outlineVariant
    val accent = parseHexColor(acc.colorHex)

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (acc.isVault) 1.5.dp else 1.dp, borderColor),
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("wallet_card_${acc.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top Row: Icon + Name + Type/Vault Badge + Share %
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (isDarkCard) CharcoalSurface else accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = if (isDarkCard) BorderStroke(1.dp, CharcoalBorder) else null,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (acc.isVault) Icons.Rounded.Lock else IconCatalog.iconFor(acc.iconKey),
                            contentDescription = acc.name,
                            tint = if (acc.isVault) DarkOrangePrimary else accent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = acc.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (acc.isVault) {
                            Surface(
                                color = DarkOrangePrimary,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "COFFRE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhiteSurface,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = acc.accountType.labelFr,
                        style = MaterialTheme.typography.labelMedium,
                        color = secondaryTextColor
                    )
                }

                if (item.wealthSharePercent > 0f) {
                    Surface(
                        color = if (isDarkCard) CharcoalSurface else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(8.dp),
                        border = if (isDarkCard) BorderStroke(1.dp, CharcoalBorder) else null
                    ) {
                        Text(
                            text = "${String.format(Locale.FRANCE, "%.0f", item.wealthSharePercent)} %",
                            style = MonoAmountSmall,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Balance Row + Quick Transfer pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SOLDE ACTUEL",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = XofFormatter.formatOrMask(item.currentBalanceXof, hideBalances),
                        style = MonoAmountLarge,
                        color = if (item.currentBalanceXof >= 0L) primaryTextColor else CoralError,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = if (isDarkCard) CharcoalSurface else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isDarkCard) CharcoalBorder else DarkOrangePrimary.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onQuickTransfer)
                        .testTag("wallet_transfer_${acc.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "Transférer depuis ${acc.name}",
                            tint = DarkOrangePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Transférer",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkCard) PureWhiteSurface else DarkOrangePrimary
                        )
                    }
                }
            }

            // Optional Vault Savings Goal Progress Bar
            val goal = acc.savingsGoalXof
            if (acc.isVault && goal != null && goal > 0L) {
                val ratio = (item.currentBalanceXof.coerceAtLeast(0L).toFloat() / goal.toFloat()).coerceIn(0f, 1f)
                val pct = (ratio * 100f).toInt()
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Objectif : ${XofFormatter.formatOrMask(goal, hideBalances)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor
                    )
                    Text(
                        text = "$pct %",
                        style = MonoAmountSmall,
                        fontWeight = FontWeight.Bold,
                        color = DarkOrangePrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (isDarkCard) CharcoalSurface else MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(DarkOrangePrimary)
                    )
                }
            }

            // Monthly Inflows / Outflows Footer Strip
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = dividerColor, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SouthWest,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Ce mois : +${XofFormatter.formatCompactOrMask(item.monthlyInflowXof, hideBalances)}",
                        style = MonoAmountSmall,
                        color = secondaryTextColor
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NorthEast,
                        contentDescription = null,
                        tint = CoralError,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "-${XofFormatter.formatCompactOrMask(item.monthlyOutflowXof, hideBalances)}",
                        style = MonoAmountSmall,
                        color = secondaryTextColor
                    )
                }
            }
        }
    }
}

/**
 * Sleek flat pulsing Skeleton loader mirroring the Korosili Dashboard (ZERO gradients).
 */
@Composable
fun KorosiliSkeletonScreen(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "korosili_skeleton")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    val blockColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = pulseAlpha)
    val darkBlockColor = CharcoalSurface.copy(alpha = pulseAlpha)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            userScrollEnabled = false
        ) {
            // Header skeleton
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(blockColor)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(96.dp)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(blockColor)
                            )
                            Box(
                                modifier = Modifier
                                    .width(142.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(blockColor)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(blockColor)
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(blockColor)
                        )
                    }
                }
            }

            // Hero black card skeleton
            item {
                Surface(
                    color = PitchBlack,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(116.dp)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(darkBlockColor)
                            )
                            Box(
                                modifier = Modifier
                                    .width(90.dp)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(darkBlockColor)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(170.dp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(darkBlockColor)
                        )
                        Box(
                            modifier = Modifier
                                .width(220.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(darkBlockColor)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(darkBlockColor)
                        )
                    }
                }
            }

            // Tabs skeleton
            item {
                ExecutiveCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(blockColor)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(blockColor)
                        )
                    }
                }
            }

            // Donut card skeleton
            item {
                ExecutiveCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(156.dp)
                                .clip(CircleShape)
                                .background(blockColor)
                        )
                        repeat(3) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(130.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(blockColor)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(84.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(blockColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
