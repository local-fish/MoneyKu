package com.example.moneyku.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneyku.R
import com.example.moneyku.data.model.EntryKind
import com.example.moneyku.data.model.LedgerEntry
import com.example.moneyku.ui.components.ChartPalette
import com.example.moneyku.ui.components.ErrorCard
import com.example.moneyku.ui.components.LoadingRow
import com.example.moneyku.ui.components.appViewModel
import com.example.moneyku.ui.components.entryVisual
import com.example.moneyku.ui.theme.ThemeController
import com.example.moneyku.ui.theme.dm
import com.example.moneyku.ui.viewmodel.InsightUiState
import com.example.moneyku.ui.viewmodel.InsightViewModel
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

private val InsBackground: Color get() = Color(0xFFFAF8FF).dm()
private val InsTextPrimary: Color get() = Color(0xFF131B2E).dm()
private val InsTextMuted: Color get() = Color(0xFF6C7A71).dm()
private val InsTextSecondary: Color get() = Color(0xFF3C4A42).dm()
private val InsGreen: Color get() = Color(0xFF10B981).dm()
private val InsGreenDark: Color get() = Color(0xFF006C49).dm()
private val InsRed: Color get() = Color(0xFFBA1A1A).dm()
private val InsCardBorder: Color get() = Color(0x0D0F172A).dm()
private val InsTrack: Color get() = Color(0xFFF1F5F9).dm()
private val InsAmber: Color get() = Color(0xFFF59E0B).dm()
private val InsAmberDark: Color get() = Color(0xFFB45309).dm()
private val InsAmberText: Color get() = Color(0xFFD97706).dm()
private val InsChartRed: Color get() = Color(0xFFDC2626).dm()
private val InsMonthRed: Color get() = Color(0xFFE11D48).dm()
private val InsSoftCard: Color get() = Color(0x80F8FAFC).dm()

private data class InsCategory(
    val name: String,
    val amount: Long,
    val color: Color,
    val ring: Color
)

private data class InsTopItem(
    val entry: LedgerEntry,
    val title: String,
    val dateText: String,
    val category: String,
    val categoryText: Color,
    val categoryBackground: Color,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBackground: Color,
    val amount: Long,
    val method: String
)

private class InsData(
    val monthShort: String,
    val previousMonthName: String,
    val totalSpending: Long,
    val lastMonthSpending: Long,
    val budgetLimit: Long,
    val income: Long,
    val cashLeft: Long,
    val categories: List<InsCategory>,
    val trendMonths: List<String>,
    val trendValues: List<Long>,
    val trendTitle: String,
    val topItems: List<InsTopItem>
)

private val InsShortMonth = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
private val InsLongMonth = DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH)
private val InsYear = DateTimeFormatter.ofPattern("yyyy", Locale.ENGLISH)
private val InsTopDate = DateTimeFormatter.ofPattern("dd MMM yyyy • HH:mm", Locale.ENGLISH)

private fun InsightUiState.toInsData(): InsData {
    val months = if (trend.isEmpty()) {
        (5 downTo 0).map { month.minusMonths(it.toLong()) to 0L }
    } else {
        trend
    }
    return InsData(
        monthShort = month.format(InsShortMonth),
        previousMonthName = month.minusMonths(1).format(InsLongMonth),
        totalSpending = totalSpending,
        lastMonthSpending = lastMonthSpending,
        budgetLimit = budgetLimit,
        income = income,
        cashLeft = cashLeft,
        categories = breakdown.mapIndexed { index, slice ->
            val colors = ChartPalette[index % ChartPalette.size]
            InsCategory(slice.name, slice.amount, colors.first, colors.second.dm())
        },
        trendMonths = months.map { it.first.format(InsShortMonth) },
        trendValues = months.map { it.second },
        trendTitle = "6-Month Trend (${months.first().first.format(InsShortMonth)} – ${months.last().first.format(InsShortMonth)} ${months.last().first.format(InsYear)})",
        topItems = topSpending.map { entry ->
            val visual = entryVisual(entry)
            InsTopItem(
                entry = entry,
                title = entry.title,
                dateText = entry.dateTime.format(InsTopDate),
                category = entry.categoryName,
                categoryText = visual.tint,
                categoryBackground = visual.background,
                icon = visual.icon,
                iconTint = visual.tint,
                iconBackground = visual.background,
                amount = entry.amount,
                method = if (entry.kind == EntryKind.SPLIT_BILL) "Split bill" else entry.detail.ifBlank { "-" }
            )
        }
    )
}

private val LocalInsData = staticCompositionLocalOf<InsData> { error("Insight data is missing") }

@Composable
fun InsightScreen(
    onEntryClick: (LedgerEntry) -> Unit = {},
    onSeeAllTransactionsClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val comingSoon = rememberInsComingSoon()
    var showPercentage by remember { mutableStateOf(true) }
    val viewModel = appViewModel(key = "insight") { InsightViewModel(it.financeRepository, it.notificationRepository) }
    val uiState by viewModel.state.collectAsState()
    val data = remember(uiState, ThemeController.isDark) { uiState.toInsData() }

    LaunchedEffect(Unit) { viewModel.refresh() }

    CompositionLocalProvider(LocalInsData provides data) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(InsBackground)
        ) {
            InsTopBar(
                onProfileClick = onProfileClick,
                onMoreClick = comingSoon,
                onNotificationsClick = onNotificationsClick,
                hasUnread = uiState.unreadNotifications > 0
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item { InsTitle() }
                uiState.error?.let { message ->
                    item { ErrorCard(message = message, onRetry = { viewModel.refresh() }) }
                }
                if (uiState.isLoading && !uiState.hasLoaded) {
                    item { LoadingRow() }
                }
                item { InsSpendingCard() }
                item {
                    InsStatCard(
                        label = "Income",
                        value = insRupiah(data.income),
                        icon = Icons.Default.ArrowDownward,
                        iconTint = Color(0xFF059669).dm(),
                        iconBackground = Color(0xFFECFDF5).dm()
                    )
                }
                item {
                    InsStatCard(
                        label = "Available Cash Left",
                        value = insRupiah(data.cashLeft),
                        icon = Icons.Outlined.AccountBalanceWallet,
                        iconTint = Color(0xFF0D9488).dm(),
                        iconBackground = Color(0xFFF0FDFA).dm()
                    )
                }
                item {
                    InsBreakdownCard(
                        showPercentage = showPercentage,
                        onModeChange = { showPercentage = it }
                    )
                }
                item { InsTrendCard(onLastMonthClick = comingSoon) }
                item {
                    InsTopSpendingCard(
                        onSeeAllClick = onSeeAllTransactionsClick,
                        onItemClick = onEntryClick
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .shadow(8.dp, RoundedCornerShape(9999.dp))
                            .clip(RoundedCornerShape(9999.dp))
                            .background(InsGreen)
                            .clickable { onSeeAllTransactionsClick() },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "View Full Cash Flow",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.14.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsTitle() {
    Column {
        Text(
            text = "Analysis & Reports",
            fontSize = 28.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.7).sp,
            color = InsTextPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Know where your money goes and build financial resilience.",
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = InsTextSecondary
        )
    }
}

@Composable
private fun InsCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.dm())
            .border(1.dp, InsCardBorder, RoundedCornerShape(16.dp))
    ) {
        content()
    }
}

@Composable
private fun InsSpendingCard() {
    val data = LocalInsData.current
    val growth = if (data.lastMonthSpending > 0) {
        ((data.totalSpending - data.lastMonthSpending) * 100 / data.lastMonthSpending).toInt()
    } else {
        0
    }
    val usage = if (data.budgetLimit > 0) (data.totalSpending * 100 / data.budgetLimit).toInt() else 0
    val comparison = when {
        data.lastMonthSpending == 0L -> "No spending recorded in ${data.previousMonthName}"
        growth >= 0 -> "Up $growth% from ${data.previousMonthName} (${insRupiah(data.lastMonthSpending)})"
        else -> "Down ${-growth}% from ${data.previousMonthName} (${insRupiah(data.lastMonthSpending)})"
    }

    InsCard {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 24.dp, y = 24.dp)
                .size(128.dp)
                .blur(20.dp)
                .clip(CircleShape)
                .background(Color(0x1A10B981).dm())
        )
        Column(modifier = Modifier.padding(21.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "TOTAL SPENDING THIS MONTH",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    color = InsTextSecondary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = InsTextMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = insRupiah(data.totalSpending),
                fontSize = 36.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.9).sp,
                color = InsTextPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(9999.dp))
                    .background(Color(0xFFFFFBEB).dm())
                    .border(1.dp, Color(0x99FDE68A).dm(), RoundedCornerShape(9999.dp))
                    .padding(horizontal = 13.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                    contentDescription = null,
                    tint = InsAmberDark,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = comparison,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.24.sp,
                    color = InsAmberDark
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 1.dp, color = InsTrack)
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Monthly budget usage (Max. ${insRupiah(data.budgetLimit)})",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = InsTextSecondary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "$usage% used",
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.16).sp,
                    color = InsTextPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            InsProgressBar(
                fraction = (usage / 100f).coerceIn(0f, 1f),
                color = InsAmber,
                track = InsTrack,
                height = 8
            )
        }
    }
}

@Composable
private fun InsProgressBar(
    fraction: Float,
    color: Color,
    track: Color,
    height: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(9999.dp))
            .background(track)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(9999.dp))
                .background(color)
        )
    }
}

@Composable
private fun InsStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    iconBackground: Color
) {
    InsCard {
        Row(
            modifier = Modifier.padding(17.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.24.sp,
                    color = InsTextSecondary
                )
                Text(
                    text = value,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.16).sp,
                    color = InsTextPrimary
                )
            }
        }
    }
}

@Composable
private fun InsSectionTitle(title: String, subtitle: String) {
    Column {
        Text(
            text = title,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            color = InsTextPrimary
        )
        Text(
            text = subtitle,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = InsTextSecondary
        )
    }
}

@Composable
private fun InsBreakdownCard(
    showPercentage: Boolean,
    onModeChange: (Boolean) -> Unit
) {
    val data = LocalInsData.current
    val total = data.categories.sumOf { it.amount }

    InsCard {
        Column(modifier = Modifier.padding(start = 21.dp, end = 21.dp, top = 25.dp, bottom = 21.dp)) {
            InsSectionTitle(title = "Spending Breakdown", subtitle = "Cost breakdown by main category")
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InsToggleChip(label = "Percentage", isSelected = showPercentage, onClick = { onModeChange(true) })
                InsToggleChip(label = "Amount", isSelected = !showPercentage, onClick = { onModeChange(false) })
            }
            Spacer(modifier = Modifier.height(17.dp))
            HorizontalDivider(thickness = 1.dp, color = InsTrack)
            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(224.dp)
            ) {
                InsDonut(
                    total = total,
                    modifier = Modifier
                        .size(224.dp)
                        .align(Alignment.Center)
                )
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "TOTAL COST",
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = InsTextMuted
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = insRupiah(total),
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.16).sp,
                        color = InsTextPrimary
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.maskot_waving),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (-8).dp)
                        .width(98.dp)
                        .height(109.dp)
                        .graphicsLayer { scaleX = -1f }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (data.categories.isEmpty()) {
                    Text(
                        text = "No spending this month yet",
                        fontSize = 12.sp,
                        color = InsTextMuted,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
                data.categories.forEach { category ->
                    InsLegendItem(
                        category = category,
                        percent = if (total > 0) Math.round(category.amount * 100.0 / total).toInt() else 0,
                        showPercentage = showPercentage
                    )
                }
            }
        }
    }
}

@Composable
private fun InsToggleChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Text(
        text = label,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp,
        color = if (isSelected) Color.White else InsTextSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(9999.dp))
            .background(if (isSelected) InsGreen else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun InsDonut(
    total: Long,
    modifier: Modifier = Modifier
) {
    val categories = LocalInsData.current.categories
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.14f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        if (total <= 0L) {
            drawArc(
                color = InsTrack,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )
            return@Canvas
        }
        val gap = if (categories.size > 1) 2f else 0f
        var startAngle = -90f
        categories.forEach { category ->
            val sweep = 360f * category.amount / total
            drawArc(
                color = category.color,
                startAngle = startAngle + gap / 2f,
                sweepAngle = (sweep - gap).coerceAtLeast(0f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            startAngle += sweep
        }
    }
}

@Composable
private fun InsLegendItem(
    category: InsCategory,
    percent: Int,
    showPercentage: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(InsSoftCard)
            .border(1.dp, InsTrack, RoundedCornerShape(12.dp))
            .padding(13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(category.ring),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(category.color)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = category.name,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                color = InsTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (showPercentage) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "($percent%)",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = category.color
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = insRupiah(category.amount),
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.16).sp,
                color = InsTextPrimary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        InsProgressBar(
            fraction = percent / 100f,
            color = category.color,
            track = Color(0xB3E2E8F0).dm(),
            height = 6
        )
    }
}

@Composable
private fun InsTrendCard(onLastMonthClick: () -> Unit) {
    val data = LocalInsData.current
    val average = data.trendValues.sum() / data.trendValues.size
    val lastMonth = data.trendValues[data.trendValues.size - 2]
    val thisMonth = data.trendValues.last()
    val isHighest = thisMonth > 0 && thisMonth >= (data.trendValues.maxOrNull() ?: 0L)

    InsCard {
        Column(modifier = Modifier.padding(start = 21.dp, end = 21.dp, top = 25.dp, bottom = 21.dp)) {
            InsSectionTitle(
                title = data.trendTitle,
                subtitle = "Monthly spending comparison"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Avg: ${insRupiahShort(average)}/mo",
                fontSize = 10.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp,
                color = InsTextSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(9999.dp))
                    .background(Color(0xFFE2E7FF).dm())
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                InsLineChart(modifier = Modifier.fillMaxSize())
                Text(
                    text = insRupiahShort(thisMonth).removePrefix("Rp "),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = InsChartRed,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                data.trendMonths.forEachIndexed { index, label ->
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                        color = if (index == data.trendMonths.lastIndex) InsMonthRed else InsTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 1.dp, color = InsTrack)
            Spacer(modifier = Modifier.height(17.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xB3F8FAFC).dm())
                    .border(1.dp, InsTrack, RoundedCornerShape(12.dp))
                    .clickable { onLastMonthClick() }
                    .padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = InsTextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Last Month",
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            color = InsTextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = insRupiah(lastMonth),
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = InsTextPrimary
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = InsTextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x99ECFDF5).dm())
                    .border(1.dp, Color(0x80A7F3D0).dm(), RoundedCornerShape(12.dp))
                    .padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = InsGreenDark,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "This Month (${data.monthShort})",
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.4.sp,
                            color = InsGreenDark
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = insRupiah(thisMonth),
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = InsGreen
                    )
                }
                if (isHighest) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9999.dp))
                            .background(Color(0xB3FEF3C7).dm())
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = InsAmberText,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "Highest",
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            color = InsAmberText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsLineChart(modifier: Modifier = Modifier) {
    val trendValues = LocalInsData.current.trendValues
    Canvas(modifier = modifier) {
        val maxValue = (trendValues.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
        val left = size.width * 0.06f
        val right = size.width * 0.94f
        val top = size.height * 0.19f
        val bottom = size.height * 0.81f
        val step = (right - left) / (trendValues.size - 1)
        val points = trendValues.mapIndexed { index, value ->
            Offset(left + step * index, bottom - (bottom - top) * (value / maxValue))
        }

        drawLine(
            color = Color(0xFFE2E8F0).dm(),
            start = Offset(size.width * 0.04f, bottom),
            end = Offset(size.width * 0.96f, bottom),
            strokeWidth = 1.3.dp.toPx()
        )

        val area = Path().apply {
            moveTo(points.first().x, bottom)
            points.forEach { lineTo(it.x, it.y) }
            lineTo(points.last().x, bottom)
            close()
        }
        drawPath(
            path = area,
            brush = Brush.verticalGradient(
                colors = listOf(InsChartRed.copy(alpha = 0.25f), InsChartRed.copy(alpha = 0f)),
                startY = top,
                endY = bottom
            )
        )

        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(
            path = line,
            color = InsChartRed,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEachIndexed { index, point ->
            val isLast = index == points.lastIndex
            drawCircle(
                color = Color.White,
                radius = if (isLast) 5.dp.toPx() else 3.5.dp.toPx(),
                center = point
            )
            drawCircle(
                color = if (isLast) InsChartRed else Color(0xFFCBD5E1).dm(),
                radius = if (isLast) 3.5.dp.toPx() else 2.dp.toPx(),
                center = point
            )
        }
    }
}

@Composable
private fun InsTopSpendingCard(
    onSeeAllClick: () -> Unit,
    onItemClick: (LedgerEntry) -> Unit
) {
    val items = LocalInsData.current.topItems
    InsCard {
        Column(modifier = Modifier.padding(start = 21.dp, end = 21.dp, top = 25.dp, bottom = 21.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    InsSectionTitle(
                        title = "Top Spending",
                        subtitle = "Top 3 highest transactions this month"
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSeeAllClick() }
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "All Transactions",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.24.sp,
                        color = InsGreenDark
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = InsGreenDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            if (items.isEmpty()) {
                Text(
                    text = "No expenses this month yet",
                    fontSize = 12.sp,
                    color = InsTextMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    textAlign = TextAlign.Center
                )
            }
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(thickness = 1.dp, color = InsTrack)
                }
                InsTopRow(item = item, onClick = { onItemClick(item.entry) })
            }
        }
    }
}

@Composable
private fun InsTopRow(
    item: InsTopItem,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(item.iconBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = item.iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                color = InsTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.dateText,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = InsTextMuted
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.category,
                fontSize = 10.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = item.categoryText,
                modifier = Modifier
                    .clip(RoundedCornerShape(9999.dp))
                    .background(item.categoryBackground)
                    .padding(horizontal = 8.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "-" + insRupiah(item.amount),
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.16).sp,
                color = InsTextPrimary,
                maxLines = 1
            )
            Text(
                text = "Method: ${item.method}",
                fontSize = 10.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = InsTextMuted
            )
        }
    }
}

@Composable
private fun rememberInsComingSoon(): () -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show() }
    }
}

@Composable
private fun InsTopBar(
    onProfileClick: () -> Unit,
    onMoreClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    hasUnread: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(1.dp)
            .background(InsBackground)
            .height(56.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.maskot_waving),
            contentDescription = "Profile",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(36.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onProfileClick() }
        )
        Spacer(modifier = Modifier.weight(1f))
        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More",
                tint = InsTextPrimary
            )
        }
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center
        ) {
            IconButton(onClick = onNotificationsClick) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    tint = InsTextPrimary
                )
            }
            if (hasUnread) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-8).dp, y = 8.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(InsBackground)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(InsRed)
                )
            }
        }
    }
}

private fun insRupiah(amount: Long): String =
    "Rp " + NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(amount)

private fun insRupiahShort(amount: Long): String {
    val value = kotlin.math.abs(amount)
    val text = when {
        value >= 1_000_000L -> insTrimDecimal(value / 1_000_000.0) + "M"
        value >= 1_000L -> Math.round(value / 1_000.0).toString() + "K"
        else -> value.toString()
    }
    return (if (amount < 0) "-Rp " else "Rp ") + text
}

private fun insTrimDecimal(value: Double): String {
    val rounded = Math.round(value * 100) / 100.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}