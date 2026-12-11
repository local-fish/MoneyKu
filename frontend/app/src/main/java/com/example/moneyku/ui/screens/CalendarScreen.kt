package com.example.moneyku.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.moneyku.ui.components.CategoryVisual
import com.example.moneyku.ui.components.ErrorCard
import com.example.moneyku.ui.components.LoadingRow
import com.example.moneyku.ui.components.appViewModel
import com.example.moneyku.ui.components.entryVisual
import com.example.moneyku.ui.theme.ThemeController
import com.example.moneyku.ui.theme.dm
import com.example.moneyku.ui.viewmodel.LedgerViewModel
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CalBackground: Color get() = Color(0xFFFAF8FF).dm()
private val CalTextPrimary: Color get() = Color(0xFF131B2E).dm()
private val CalTextMuted: Color get() = Color(0xFF6C7A71).dm()
private val CalGreen: Color get() = Color(0xFF10B981).dm()
private val CalGreenDark: Color get() = Color(0xFF006C49).dm()
private val CalTeal: Color get() = Color(0xFF006A61).dm()
private val CalRed: Color get() = Color(0xFFBA1A1A).dm()
private val CalCardBorder: Color get() = Color(0xCCE2E8F0).dm()
private val CalSky: Color get() = Color(0xFF0EA5E9).dm()
private val CalSkyText: Color get() = Color(0xFF0284C7).dm()
private val CalRose: Color get() = Color(0xFFF43F5E).dm()
private val CalRoseDark: Color get() = Color(0xFFE11D48).dm()
private val CalOutsideDay: Color get() = Color(0xFFCBD5E1).dm()
private val CalDivider: Color get() = Color(0xFFF1F5F9).dm()
private val CalAmber: Color get() = Color(0xFFFBBF24).dm()
private val CalAmberText: Color get() = Color(0xFFD97706).dm()
private val CalMint: Color get() = Color(0xFF6FFBBE).dm()

private data class CalTransaction(
    val entry: LedgerEntry,
    val date: LocalDate,
    val title: String,
    val place: String,
    val time: String,
    val amount: Long,
    val isIncome: Boolean,
    val method: String,
    val icon: CategoryVisual,
    val isPending: Boolean = false
)

private val CalTimeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

private fun LedgerEntry.toCalTransaction(): CalTransaction = CalTransaction(
    entry = this,
    date = dateTime.toLocalDate(),
    title = title,
    place = if (kind == EntryKind.SPLIT_BILL) detail else categoryName,
    time = dateTime.format(CalTimeFormat),
    amount = amount,
    isIncome = isIncome,
    method = when {
        kind == EntryKind.SPLIT_BILL && isPending -> "Pending"
        kind == EntryKind.SPLIT_BILL -> "Settled"
        else -> detail
    },
    icon = entryVisual(this),
    isPending = isPending
)

private val CalMonthFormat = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
private val CalDayFormat = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.ENGLISH)
private val CalWeekdays = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

private fun calDefaultDate(month: YearMonth): LocalDate {
    val today = LocalDate.now()
    return if (YearMonth.from(today) == month) today else month.atDay(1)
}

@Composable
fun CalendarScreen(
    onAddTransactionClick: () -> Unit = {},
    onEntryClick: (LedgerEntry) -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val comingSoon = rememberCalComingSoon()
    val viewModel = appViewModel(key = "calendar") { LedgerViewModel(it.financeRepository, it.notificationRepository) }
    val uiState by viewModel.state.collectAsState()
    val month = uiState.month
    var selectedDate by remember { mutableStateOf(calDefaultDate(month)) }

    LaunchedEffect(Unit) { viewModel.refresh() }

    val monthItems = remember(uiState.entries, ThemeController.isDark) { uiState.entries.map { it.toCalTransaction() } }
    val income = uiState.monthIncome
    val expense = uiState.monthExpense
    val dayItems = monthItems.filter { it.date == selectedDate }.sortedByDescending { it.entry.dateTime }
    val dayTotal = dayItems.sumOf { if (it.isIncome) it.entry.netAmount else -it.entry.netAmount }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CalBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CalTopBar(
                onProfileClick = onProfileClick,
                onMoreClick = comingSoon,
                onNotificationsClick = onNotificationsClick,
                hasUnread = uiState.unreadNotifications > 0
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    CalMonthHeader(
                        label = month.format(CalMonthFormat),
                        onPrevious = {
                            val target = month.minusMonths(1)
                            selectedDate = calDefaultDate(target)
                            viewModel.showMonth(target)
                        },
                        onNext = {
                            val target = month.plusMonths(1)
                            selectedDate = calDefaultDate(target)
                            viewModel.showMonth(target)
                        }
                    )
                }

                uiState.error?.let { message ->
                    item {
                        ErrorCard(message = message, onRetry = { viewModel.refresh() })
                    }
                }

                item {
                    CalSummaryCard(income = income, expense = expense)
                }

                item {
                    CalMonthGrid(
                        month = month,
                        items = monthItems,
                        selectedDate = selectedDate,
                        onDateClick = { selectedDate = it }
                    )
                }

                item {
                    CalDayHeader(
                        label = selectedDate.format(CalDayFormat).uppercase(Locale.ENGLISH),
                        total = dayTotal,
                        showTotal = dayItems.isNotEmpty()
                    )
                }

                if (uiState.isLoading && dayItems.isEmpty()) {
                    item { LoadingRow() }
                } else if (dayItems.isEmpty()) {
                    item {
                        Text(
                            text = "No transactions on this day",
                            fontSize = 14.sp,
                            color = CalTextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(dayItems, key = { it.entry.kind.name + it.entry.id }) { transaction ->
                        CalTransactionCard(
                            transaction = transaction,
                            onClick = { onEntryClick(transaction.entry) }
                        )
                    }
                }
            }
        }

        CalAddFab(
            onClick = onAddTransactionClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
        )
    }
}

@Composable
private fun CalMonthHeader(
    label: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CalRoundButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            description = "Previous month",
            onClick = onPrevious
        )
        Text(
            text = label,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.55).sp,
            color = CalTextPrimary,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        CalRoundButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            description = "Next month",
            onClick = onNext
        )
    }
}

@Composable
private fun CalRoundButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.White.dm())
            .border(1.dp, Color(0xB3E2E8F0).dm(), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = CalTextPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun CalSummaryCard(income: Long, expense: Long) {
    val total = income - expense
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.dm())
            .border(1.dp, CalCardBorder, RoundedCornerShape(16.dp))
            .padding(vertical = 17.dp, horizontal = 13.dp)
    ) {
        CalSummaryItem(
            label = "Income",
            dot = CalSky,
            value = calRupiahShort(income),
            valueColor = CalSkyText,
            modifier = Modifier.weight(1f)
        )
        CalSummaryDivider()
        CalSummaryItem(
            label = "Expense",
            dot = CalRose,
            value = calRupiahShort(-expense),
            valueColor = CalRose,
            modifier = Modifier.weight(1f)
        )
        CalSummaryDivider()
        CalSummaryItem(
            label = "Total",
            dot = CalTextPrimary,
            value = calRupiahShort(total),
            valueColor = CalTextPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CalSummaryDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(44.dp)
            .background(CalDivider)
    )
}

@Composable
private fun CalSummaryItem(
    label: String,
    dot: Color,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dot)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.24.sp,
                color = CalTextMuted
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun CalMonthGrid(
    month: YearMonth,
    items: List<CalTransaction>,
    selectedDate: LocalDate,
    onDateClick: (LocalDate) -> Unit
) {
    val firstDay = month.atDay(1)
    val leading = firstDay.dayOfWeek.value % 7
    val cellCount = ((leading + month.lengthOfMonth() + 6) / 7) * 7
    val start = firstDay.minusDays(leading.toLong())
    val dates = List(cellCount) { start.plusDays(it.toLong()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.dm())
            .border(1.dp, CalCardBorder, RoundedCornerShape(16.dp))
            .padding(13.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 5.dp)
        ) {
            CalWeekdays.forEachIndexed { index, day ->
                Text(
                    text = day,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (index == 0) FontWeight.Bold else FontWeight.SemiBold,
                    letterSpacing = 0.24.sp,
                    color = if (index == 0) CalRose else CalTextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = CalDivider)
        Spacer(modifier = Modifier.height(4.dp))

        dates.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    CalDayCell(
                        date = date,
                        items = items.filter { it.date == date },
                        isInMonth = YearMonth.from(date) == month,
                        isSelected = date == selectedDate,
                        onClick = { onDateClick(date) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalDayCell(
    date: LocalDate,
    items: List<CalTransaction>,
    isInMonth: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = when {
        items.isEmpty() -> null
        isSelected -> CalMint
        items.any { it.isPending } -> CalAmber
        else -> CalGreen
    }
    val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY
    val label = if (date.dayOfMonth == 1 && isInMonth) "${date.monthValue}/1" else date.dayOfMonth.toString()

    Box(
        modifier = modifier
            .height(52.dp)
            .then(if (isInMonth) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(36.dp)
                .height(44.dp)
                .then(
                    if (isSelected) {
                        Modifier
                            .shadow(4.dp, RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .background(CalGreenDark)
                            .border(2.dp, Color(0x9910B981).dm(), RoundedCornerShape(12.dp))
                    } else {
                        Modifier
                    }
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontSize = if (label.contains("/")) 12.sp else 14.sp,
                lineHeight = 20.sp,
                fontWeight = when {
                    isSelected -> FontWeight.Bold
                    label.contains("/") -> FontWeight.SemiBold
                    isSunday && isInMonth -> FontWeight.Medium
                    else -> FontWeight.Normal
                },
                color = when {
                    isSelected -> Color.White
                    !isInMonth -> CalOutsideDay
                    label.contains("/") -> CalTextMuted
                    isSunday -> CalRose
                    else -> CalTextPrimary
                }
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (dotColor != null && isInMonth) dotColor else Color.Transparent)
            )
        }
    }
}

@Composable
private fun CalDayHeader(
    label: String,
    total: Long,
    showTotal: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0x3310B981).dm()),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(CalGreen)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = CalTextPrimary
            )
        }
        if (showTotal) {
            val isNegative = total < 0
            Text(
                text = (if (isNegative) "-" else "+") + calRupiah(kotlin.math.abs(total)),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.24.sp,
                color = if (isNegative) CalRoseDark else CalGreenDark,
                modifier = Modifier
                    .clip(RoundedCornerShape(9999.dp))
                    .background(if (isNegative) Color(0xFFFFF1F2).dm() else Color(0xFFECFDF5).dm())
                    .border(
                        1.dp,
                        if (isNegative) Color(0xCCFECDD3).dm() else Color(0xCCA7F3D0).dm(),
                        RoundedCornerShape(9999.dp)
                    )
                    .padding(horizontal = 11.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun CalTransactionCard(
    transaction: CalTransaction,
    onClick: () -> Unit
) {
    val amountText = when {
        transaction.isPending -> calRupiah(transaction.amount)
        transaction.isIncome -> "+" + calRupiah(transaction.amount)
        else -> "-" + calRupiah(transaction.amount)
    }
    val amountColor = when {
        transaction.isPending -> CalAmberText
        transaction.isIncome -> CalGreenDark
        else -> CalRoseDark
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.dm())
            .border(1.dp, CalCardBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(transaction.icon.background)
                .border(1.dp, transaction.icon.ring, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = transaction.icon.icon,
                contentDescription = null,
                tint = transaction.icon.tint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.title,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = CalTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = transaction.place,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = CalTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(CalOutsideDay)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = transaction.time,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = CalTextMuted
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amountText,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.16).sp,
                color = amountColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = transaction.method,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.4.sp,
                color = CalTextMuted
            )
        }
    }
}

@Composable
private fun rememberCalComingSoon(): () -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show() }
    }
}

@Composable
private fun CalTopBar(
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
            .background(CalBackground)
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
                tint = CalTextPrimary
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
                    tint = CalTextPrimary
                )
            }
            if (hasUnread) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-8).dp, y = 8.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(CalBackground)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(CalRed)
                )
            }
        }
    }
}

@Composable
private fun CalAddFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(56.dp)
            .shadow(10.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(CalGreen, CalTeal)))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Add Transaction",
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

private fun calRupiah(amount: Long): String =
    "Rp " + NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(amount)

private fun calRupiahShort(amount: Long): String {
    val value = kotlin.math.abs(amount)
    val text = when {
        value >= 1_000_000L -> calTrimDecimal(value / 1_000_000.0) + "M"
        value >= 1_000L -> Math.round(value / 1_000.0).toString() + "K"
        else -> value.toString()
    }
    return (if (amount < 0) "-Rp " else "Rp ") + text
}

private fun calTrimDecimal(value: Double): String {
    val rounded = Math.round(value * 100) / 100.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}