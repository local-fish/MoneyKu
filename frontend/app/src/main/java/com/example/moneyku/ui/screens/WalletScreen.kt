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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneyku.R
import com.example.moneyku.data.model.Category
import com.example.moneyku.data.model.DefaultExpenseCategories
import com.example.moneyku.ui.components.AmountInputDialog
import com.example.moneyku.ui.components.BudgetCreateDialog
import com.example.moneyku.ui.components.ConfirmDialog
import com.example.moneyku.ui.components.ErrorCard
import com.example.moneyku.ui.components.LoadingRow
import com.example.moneyku.ui.components.appViewModel
import com.example.moneyku.ui.components.categoryVisual
import com.example.moneyku.ui.components.showToast
import com.example.moneyku.ui.theme.dm
import com.example.moneyku.ui.theme.heroGradient
import com.example.moneyku.ui.viewmodel.WalletViewModel
import java.text.NumberFormat
import java.util.Locale

private val WalBackground: Color get() = Color(0xFFFAF8FF).dm()
private val WalTextPrimary: Color get() = Color(0xFF131B2E).dm()
private val WalTextMuted: Color get() = Color(0xFF6C7A71).dm()
private val WalTextSecondary: Color get() = Color(0xFF3C4A42).dm()
private val WalGreen: Color get() = Color(0xFF10B981).dm()
private val WalGreenDark: Color get() = Color(0xFF006C49).dm()
private val WalTeal: Color get() = Color(0xFF006A61).dm()
private val WalRed: Color get() = Color(0xFFBA1A1A).dm()
private val WalDashed: Color get() = Color(0xFFBBCABF).dm()
private val WalIndigo: Color get() = Color(0xFF494BD6).dm()
private val WalPillBackground: Color get() = Color(0xFFEAEDFF).dm()
private val WalCardBorder: Color get() = Color(0x0D000000).dm()

private data class WalWallet(
    val name: String,
    val type: String,
    val balance: Long,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBackground: Color,
    val iconRing: Color,
    val isActive: Boolean
)

private data class WalDebt(
    val name: String,
    val amount: Long,
    val isOwed: Boolean
)

private sealed class WalDialog {
    object Deposit : WalDialog()
    object CreateBudget : WalDialog()
    data class BudgetActions(val category: Category) : WalDialog()
    data class TopUp(val category: Category) : WalDialog()
    data class MoveBack(val category: Category) : WalDialog()
    data class Delete(val category: Category) : WalDialog()
}

@Composable
fun WalletScreen(
    onAddTransactionClick: () -> Unit = {},
    onSplitBillsClick: () -> Unit = {},
    onCreateSplitBillClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val comingSoon = rememberWalComingSoon()
    var isBalanceHidden by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<WalDialog?>(null) }
    val viewModel = appViewModel(key = "wallet") { WalletViewModel(it.financeRepository, it.notificationRepository) }
    val uiState by viewModel.state.collectAsState()

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(uiState.message) {
        uiState.message?.let { message ->
            showToast(context, message)
            viewModel.consumeMessage()
        }
    }

    val wallets = listOf(
        WalWallet("Main Balance", "Unallocated", uiState.account.unallocated, Icons.Outlined.Payments, Color(0xFF059669).dm(), Color(0xFFECFDF5).dm(), Color(0xFFA7F3D0).dm(), true),
        WalWallet("In Budgets", "Allocated", uiState.account.totalBudget, Icons.Outlined.AccountBalance, Color(0xFF9333EA).dm(), Color(0xFFFAF5FF).dm(), Color(0xFFE9D5FF).dm(), false)
    )
    val debts = uiState.friendDebts.map { WalDebt(it.name, it.amount, false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WalBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            WalTopBar(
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
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                uiState.error?.let { message ->
                    item { ErrorCard(message = message, onRetry = { viewModel.refresh() }) }
                }

                item {
                    WalHeroCard(
                        totalBalance = uiState.account.totalBalance,
                        pendingFromFriends = uiState.pendingFromFriends,
                        isHidden = isBalanceHidden,
                        onToggleHidden = { isBalanceHidden = !isBalanceHidden },
                        onPendingClick = onSplitBillsClick
                    )
                }

                if (uiState.isLoading && !uiState.hasLoaded) {
                    item { LoadingRow() }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WalSectionHeader(
                            title = "Wallet",
                            barColor = WalGreen,
                            manageLabel = "Add Wallet",
                            onManageClick = comingSoon
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            wallets.forEachIndexed { index, wallet ->
                                WalWalletCard(
                                    wallet = wallet,
                                    isHidden = isBalanceHidden,
                                    onClick = { if (index == 0) dialog = WalDialog.Deposit },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        WalDashedButton(
                            label = "+ Add Money",
                            icon = Icons.Outlined.AddCircleOutline,
                            onClick = { dialog = WalDialog.Deposit }
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WalSectionHeader(
                            title = "Budget",
                            barColor = WalTeal,
                            manageLabel = "Add (${uiState.categories.size})",
                            onManageClick = { dialog = WalDialog.CreateBudget }
                        )
                        if (uiState.categories.isEmpty()) {
                            WalEmptyCard(
                                icon = Icons.Outlined.DonutLarge,
                                iconTint = WalTeal,
                                iconBackground = Color(0x6686F2E4).dm(),
                                title = "No budgets yet",
                                subtitle = "Create a budget and move money from your main balance into it.",
                                buttonLabel = "+ Add Budget",
                                onClick = { dialog = WalDialog.CreateBudget }
                            )
                        } else {
                            uiState.categories.forEach { category ->
                                WalBudgetCard(
                                    category = category,
                                    isHidden = isBalanceHidden,
                                    onClick = { dialog = WalDialog.BudgetActions(category) }
                                )
                            }
                            WalDashedButton(
                                label = "+ Add Budget",
                                icon = Icons.Outlined.AddCircleOutline,
                                onClick = { dialog = WalDialog.CreateBudget }
                            )
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WalSectionHeader(
                            title = "Goal",
                            barColor = WalIndigo,
                            pill = "Target",
                            pillColor = WalIndigo,
                            manageLabel = "Manage",
                            onManageClick = comingSoon
                        )
                        WalEmptyCard(
                            icon = Icons.Outlined.Savings,
                            iconTint = WalIndigo,
                            iconBackground = Color(0xFFE1E0FF).dm(),
                            title = "Achieve your financial dreams",
                            subtitle = "Create savings goals for holidays, gadgets, or emergencies.",
                            buttonLabel = "+ Add Goal",
                            onClick = comingSoon
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WalSectionHeader(
                            title = "Debt",
                            barColor = WalRed,
                            manageLabel = "Manage (${debts.size})",
                            onManageClick = onSplitBillsClick
                        )
                        if (debts.isEmpty()) {
                            Text(
                                text = "Nobody owes you money right now.",
                                fontSize = 12.sp,
                                color = WalTextMuted,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                        debts.forEach { debt ->
                            WalDebtCard(
                                debt = debt,
                                isHidden = isBalanceHidden,
                                onClick = onSplitBillsClick
                            )
                        }
                        WalDashedButton(
                            label = "+ New Split Bill",
                            icon = Icons.Outlined.AddCircleOutline,
                            onClick = onCreateSplitBillClick
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WalSectionHeader(
                            title = "Recurring",
                            barColor = WalGreen,
                            pill = "Routine",
                            pillColor = WalGreenDark,
                            manageLabel = "Manage",
                            onManageClick = comingSoon
                        )
                        WalDashedButton(
                            label = "+ Add Recurring Subscription",
                            icon = Icons.Outlined.Autorenew,
                            onClick = comingSoon,
                            verticalPadding = 15.dp
                        )
                    }
                }
            }
        }

        WalAddFab(
            onClick = onAddTransactionClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
        )
    }

    val closeDialog = { dialog = null }
    when (val current = dialog) {
        WalDialog.Deposit -> AmountInputDialog(
            title = "Add Money",
            message = "Add money to your main balance. You can move it into budgets later.",
            confirmLabel = "Add",
            isSaving = uiState.isSaving,
            onDismiss = closeDialog,
            onConfirm = { amount -> viewModel.deposit(amount, onDone = closeDialog) }
        )
        WalDialog.CreateBudget -> BudgetCreateDialog(
            suggestions = DefaultExpenseCategories.filterNot { name ->
                uiState.categories.any { it.name.equals(name, ignoreCase = true) }
            },
            isSaving = uiState.isSaving,
            onDismiss = closeDialog,
            onConfirm = { name, amount -> viewModel.createBudget(name, amount, onDone = closeDialog) }
        )
        is WalDialog.BudgetActions -> AlertDialog(
            onDismissRequest = closeDialog,
            title = { Text(current.category.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Balance: ${walRupiahSigned(current.category.balance)}",
                        fontSize = 14.sp,
                        color = WalTextSecondary
                    )
                    Text(
                        text = "Main balance available: ${walRupiahSigned(uiState.account.unallocated)}",
                        fontSize = 12.sp,
                        color = WalTextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = { dialog = WalDialog.TopUp(current.category) }) {
                        Text("Top up from main balance", color = WalGreenDark, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = { dialog = WalDialog.MoveBack(current.category) },
                        enabled = current.category.balance > 0
                    ) {
                        Text("Move money back to main balance", fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { dialog = WalDialog.Delete(current.category) }) {
                        Text("Delete budget", color = WalRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = closeDialog) {
                    Text("Close", color = WalTextMuted)
                }
            }
        )
        is WalDialog.TopUp -> AmountInputDialog(
            title = "Top Up ${current.category.name}",
            message = "Move money from your main balance into this budget.",
            confirmLabel = "Top Up",
            isSaving = uiState.isSaving,
            maxAmount = uiState.account.unallocated.coerceAtLeast(0),
            onDismiss = closeDialog,
            onConfirm = { amount -> viewModel.allocate(current.category.id, amount, onDone = closeDialog) }
        )
        is WalDialog.MoveBack -> AmountInputDialog(
            title = "Move Back",
            message = "Move money from ${current.category.name} back to your main balance.",
            confirmLabel = "Move",
            isSaving = uiState.isSaving,
            maxAmount = current.category.balance.coerceAtLeast(0),
            onDismiss = closeDialog,
            onConfirm = { amount -> viewModel.release(current.category.id, amount, onDone = closeDialog) }
        )
        is WalDialog.Delete -> ConfirmDialog(
            title = "Delete ${current.category.name}?",
            message = "The remaining balance goes back to your main balance. Budgets that still have transactions can't be deleted.",
            confirmLabel = "Delete",
            isSaving = uiState.isSaving,
            onDismiss = closeDialog,
            onConfirm = { viewModel.deleteBudget(current.category.id, onDone = closeDialog) }
        )
        null -> Unit
    }
}

@Composable
private fun WalBudgetCard(
    category: Category,
    isHidden: Boolean,
    onClick: () -> Unit
) {
    val visual = categoryVisual(category.name)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.dm())
            .border(1.dp, WalCardBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(visual.background)
                .border(1.dp, visual.ring, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = visual.icon,
                contentDescription = null,
                tint = visual.tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = category.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = WalTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (category.balance < 0) "Over budget" else "Available",
                fontSize = 11.sp,
                color = if (category.balance < 0) WalRed else WalTextMuted
            )
        }
        Text(
            text = if (isHidden) "Rp •••••" else walRupiahSigned(category.balance),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (category.balance < 0) WalRed else WalTextPrimary
        )
    }
}

private fun walRupiahSigned(amount: Long): String =
    if (amount < 0) "-" + walRupiah(-amount) else walRupiah(amount)

private fun Modifier.walDashedBorder(color: Color, radius: Dp): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(radius.toPx(), radius.toPx()),
        style = Stroke(
            width = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
        )
    )
}

@Composable
private fun WalHeroCard(
    totalBalance: Long,
    pendingFromFriends: Long,
    isHidden: Boolean,
    onToggleHidden: () -> Unit,
    onPendingClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(heroGradient()))
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 32.dp, y = (-32).dp)
                .size(144.dp)
                .blur(12.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.1f))
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total Net Balance",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.3.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Icon(
                        imageVector = if (isHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (isHidden) "Show balance" else "Hide balance",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .clickable { onToggleHidden() }
                    )
                }
                Text(
                    text = if (isHidden) "Rp ••••••••" else walRupiahSigned(totalBalance),
                    fontSize = 36.sp,
                    lineHeight = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.9).sp,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = Color(0x4DFBBF24))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x33F59E0B))
                    .clickable { onPendingClick() }
                    .padding(start = 20.dp, end = 20.dp, top = 11.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.HourglassTop,
                        contentDescription = null,
                        tint = Color(0xFFFDE68A),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Waiting from friends:",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = Color(0xFFFEF3C7)
                    )
                }
                Text(
                    text = if (isHidden) "Rp •••••" else walRupiah(pendingFromFriends),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.24.sp,
                    color = Color(0xFFFDE68A)
                )
            }
        }
    }
}

@Composable
private fun WalSectionHeader(
    title: String,
    barColor: Color,
    manageLabel: String,
    onManageClick: () -> Unit,
    pill: String? = null,
    pillColor: Color = WalGreenDark
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(6.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(9999.dp))
                .background(barColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            color = WalTextPrimary
        )
        if (pill != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = pill,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = pillColor,
                modifier = Modifier
                    .clip(RoundedCornerShape(9999.dp))
                    .background(WalPillBackground)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onManageClick() }
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = manageLabel,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.24.sp,
                color = WalGreenDark
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = WalGreenDark,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun WalWalletCard(
    wallet: WalWallet,
    isHidden: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(128.dp)
            .shadow(1.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.dm())
            .border(1.dp, WalCardBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        if (wallet.isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 16.dp, y = 16.dp)
                    .size(64.dp)
                    .blur(12.dp)
                    .clip(CircleShape)
                    .background(Color(0x4D89F5E7).dm())
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(9.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(wallet.iconBackground)
                        .border(1.dp, wallet.iconRing, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = wallet.icon,
                        contentDescription = null,
                        tint = wallet.iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (wallet.isActive) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(WalGreen)
                    )
                } else {
                    Text(
                        text = wallet.type,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.4.sp,
                        color = WalDashed
                    )
                }
            }
            Column {
                Text(
                    text = wallet.name,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = WalTextSecondary
                )
                Text(
                    text = if (isHidden) "Rp •••••" else walRupiah(wallet.balance),
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.16).sp,
                    color = if (wallet.balance > 0) WalTextPrimary else WalTextMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun WalDashedButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    verticalPadding: Dp = 13.dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(WalGreen)
            .clickable { onClick() }
            .padding(horizontal = 17.dp, vertical = verticalPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.14.sp,
            color = Color.White
        )
    }
}

@Composable
private fun WalEmptyCard(
    icon: ImageVector,
    iconTint: Color,
    iconBackground: Color,
    title: String,
    subtitle: String,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.dm())
            .walDashedBorder(WalDashed, 12.dp)
            .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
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
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = WalTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = WalTextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9999.dp))
                .background(WalGreen)
                .clickable { onClick() }
                .padding(horizontal = 17.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = buttonLabel.removePrefix("+ "),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.24.sp,
                color = Color.White
            )
        }
    }
}

@Composable
private fun WalDebtCard(
    debt: WalDebt,
    isHidden: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.dm())
            .border(1.dp, WalCardBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFFFFDAD6).dm()),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = debt.name.take(1).uppercase(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF93000A).dm()
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = debt.name,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = WalTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (isHidden) "Rp •••••" else (if (debt.isOwed) "-" else "+") + walRupiah(debt.amount),
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            color = if (debt.isOwed) WalRed else WalGreenDark,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun rememberWalComingSoon(): () -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show() }
    }
}

@Composable
private fun WalTopBar(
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
            .background(WalBackground)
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
                tint = WalTextPrimary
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
                    tint = WalTextPrimary
                )
            }
            if (hasUnread) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-8).dp, y = 8.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(WalBackground)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(WalRed)
                )
            }
        }
    }
}

@Composable
private fun WalAddFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(56.dp)
            .shadow(10.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(WalGreen, WalTeal)))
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

private fun walRupiah(amount: Long): String =
    "Rp " + NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(amount)