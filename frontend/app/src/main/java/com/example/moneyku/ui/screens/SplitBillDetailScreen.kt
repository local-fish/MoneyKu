package com.example.moneyku.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneyku.data.model.SplitBill
import com.example.moneyku.data.model.SplitShare
import com.example.moneyku.ui.components.ConfirmDialog
import com.example.moneyku.ui.components.ErrorCard
import com.example.moneyku.ui.components.LoadingRow
import com.example.moneyku.ui.components.appViewModel
import com.example.moneyku.ui.components.categoryVisual
import com.example.moneyku.ui.components.formatRupiahAmount
import com.example.moneyku.ui.components.showToast
import com.example.moneyku.ui.theme.Mk
import com.example.moneyku.ui.theme.heroGradient
import com.example.moneyku.ui.viewmodel.SplitBillDetailViewModel
import com.example.moneyku.ui.viewmodel.SplitBillListViewModel
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SplDateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
private val SplDateTimeFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH)

private fun splDisplayName(share: SplitShare): String = if (share.isOwner) "Me" else share.name

private fun splIsEqual(bill: SplitBill): Boolean {
    val amounts = bill.shares.map { it.amount }
    return amounts.isNotEmpty() && (amounts.max() - amounts.min()) <= 1
}

private fun splSummaryText(bill: SplitBill): String = buildString {
    append("Split Bill - ${bill.title} (${bill.dateTime.format(SplDateFormat)})\n")
    append("Total: ${formatRupiahAmount(bill.total)}\n")
    if (bill.tax > 0 || bill.service > 0) {
        append("Includes tax ${formatRupiahAmount(bill.tax)} and service ${formatRupiahAmount(bill.service)}\n")
    }
    append("\n")
    bill.friends.forEach { share ->
        append("${share.name}: ${formatRupiahAmount(share.amount)} (${if (share.isPaid) "Paid" else "Not paid yet"})\n")
    }
}

private fun splReminderText(bill: SplitBill, only: SplitShare? = null): String = buildString {
    append("Hi! Friendly reminder for \"${bill.title}\" on ${bill.dateTime.format(SplDateFormat)}.\n")
    val targets = if (only != null) listOf(only) else bill.friends.filterNot { it.isPaid }
    targets.forEach { share ->
        append("${share.name}: ${formatRupiahAmount(share.amount)}\n")
    }
    append("Thank you!")
}

@Composable
fun SplitBillListScreen(
    onBackClick: () -> Unit,
    onBillClick: (String) -> Unit,
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel = appViewModel(key = "split_list") { SplitBillListViewModel(it.financeRepository) }
    val uiState by viewModel.state.collectAsState()

    LaunchedEffect(Unit) { viewModel.refresh() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SplBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SplTopBar(title = "Split Bills", subtitle = "Track who still owes you", onBackClick = onBackClick)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                uiState.error?.let { message ->
                    item { ErrorCard(message = message, onRetry = { viewModel.refresh() }) }
                }
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(8.dp, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(heroGradient()))
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Waiting from friends",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xCCFFFFFF)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatRupiahAmount(uiState.pendingFromFriends),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "${uiState.bills.count { !it.isSettled }} active split bills",
                            fontSize = 12.sp,
                            color = Color(0xCCFFFFFF)
                        )
                    }
                }
                if (uiState.bills.isEmpty()) {
                    item {
                        if (uiState.isLoading) {
                            LoadingRow()
                        } else if (uiState.error == null) {
                            Text(
                                text = "No split bills yet. Tap + to split your first bill.",
                                fontSize = 13.sp,
                                color = SplTextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                            )
                        }
                    }
                }
                items(uiState.bills, key = { it.id }) { bill ->
                    SplBillCard(bill = bill, onClick = { onBillClick(bill.id) })
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .size(56.dp)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(Color(0xFF10B981), Color(0xFF006A61))))
                .clickable { onCreateClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "New split bill",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun SplBillCard(bill: SplitBill, onClick: () -> Unit) {
    val visual = categoryVisual(bill.categoryName)
    val progress = if (bill.friendsTotal > 0) bill.paidByFriends.toFloat() / bill.friendsTotal else 1f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Mk.surface)
            .border(1.dp, SplBorder, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(visual.background),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = visual.icon, contentDescription = null, tint = visual.tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bill.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SplTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${bill.categoryName} • ${bill.dateTime.format(SplDateFormat)} • ${bill.shares.size} people",
                    fontSize = 11.sp,
                    color = SplTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = formatRupiahAmount(bill.total),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SplTextPrimary
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = SplGreen,
            trackColor = SplAmberSoft
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (bill.isSettled) "All friends have paid" else "Waiting ${formatRupiahAmount(bill.pendingFromFriends)}",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (bill.isSettled) SplGreenDark else SplAmberText
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitBillDetailScreen(
    billId: String,
    onBackClick: () -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel = appViewModel(key = "split_detail_$billId") { SplitBillDetailViewModel(it.financeRepository, billId) }
    val uiState by viewModel.state.collectAsState()
    var isConfirmingDelete by remember { mutableStateOf(false) }
    var isMenuOpen by remember { mutableStateOf(false) }
    var confirmingShare by remember { mutableStateOf<SplitShare?>(null) }
    var undoingShare by remember { mutableStateOf<SplitShare?>(null) }
    val bill = uiState.bill

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(uiState.message) {
        uiState.message?.let { message ->
            showToast(context, message)
            viewModel.consumeMessage()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SplBackground)
    ) {
        SplTopBar(
            title = "Split Bill Detail",
            subtitle = bill?.title,
            onBackClick = onBackClick
        ) {
            if (bill != null) {
                Box {
                    IconButton(onClick = { isMenuOpen = true }) {
                        Icon(imageVector = Icons.Default.MoreVert, contentDescription = "More", tint = SplTextPrimary)
                    }
                    DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Share summary") },
                            leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                            onClick = {
                                isMenuOpen = false
                                splShare(context, splSummaryText(bill), preferWhatsApp = false)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy summary") },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                            onClick = {
                                isMenuOpen = false
                                splCopy(context, splSummaryText(bill))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Remind everyone") },
                            leadingIcon = { Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null) },
                            onClick = {
                                isMenuOpen = false
                                if (bill.isSettled) showToast(context, "Everyone has paid") else splShare(context, splReminderText(bill), preferWhatsApp = true)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = SplRed) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = SplRed) },
                            onClick = {
                                isMenuOpen = false
                                isConfirmingDelete = true
                            }
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            uiState.error?.let { message ->
                item { ErrorCard(message = message, onRetry = { viewModel.refresh() }) }
            }
            if (bill == null) {
                if (uiState.isLoading) item { LoadingRow() }
            } else {
                item { SplSummaryCard(bill) }
                item {
                    val paidCount = bill.friends.count { it.isPaid }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SplStatCard(
                            icon = Icons.Filled.CheckCircle,
                            label = "Paid back",
                            amount = bill.paidByFriends,
                            caption = "$paidCount of ${bill.friends.size} friends paid",
                            tint = SplGreenDark,
                            background = SplGreenSoft,
                            modifier = Modifier.weight(1f)
                        )
                        SplStatCard(
                            icon = Icons.Outlined.HourglassTop,
                            label = "Still waiting",
                            amount = bill.pendingFromFriends,
                            caption = "${bill.friends.size - paidCount} friends left",
                            tint = SplAmberText,
                            background = SplAmberSoft,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Mk.indigoSoft)
                            .border(1.dp, Mk.indigo.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Icon(imageVector = Icons.Outlined.Info, contentDescription = null, tint = Mk.indigo, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(text = "FINANCIAL IMPACT", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp, color = Mk.indigo)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Your personal expense is recorded as ${formatRupiahAmount(bill.ownerShare)}, not ${formatRupiahAmount(bill.total)}. " +
                                    "So far ${formatRupiahAmount(bill.paidByFriends)} has gone back to your ${bill.categoryName} budget.",
                                fontSize = 13.sp,
                                color = SplTextSecondary
                            )
                        }
                    }
                }
                item {
                    SplCard {
                        Text(
                            text = "Members (${bill.shares.size} People)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SplTextPrimary
                        )
                        bill.shares.sortedBy { if (it.isOwner) 0 else 1 }.forEachIndexed { index, share ->
                            Spacer(modifier = Modifier.height(10.dp))
                            if (index > 0) {
                                HorizontalDivider(thickness = 1.dp, color = Mk.divider)
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            SplMemberRow(
                                share = share,
                                isUpdating = uiState.updatingShareId == share.id,
                                onMarkPaid = { confirmingShare = share },
                                onUndo = { undoingShare = share },
                                onRemind = { splShare(context, splReminderText(bill, share), preferWhatsApp = true) }
                            )
                        }
                    }
                }
                item {
                    SplCard {
                        Text(text = "Payment History", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SplTextPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        val events = buildList {
                            add(Triple(Icons.AutoMirrored.Outlined.ReceiptLong, "You paid ${formatRupiahAmount(bill.total)} to the merchant", bill.dateTime.format(SplDateTimeFormat)))
                            bill.friends.filter { it.isPaid }.forEach { share ->
                                add(Triple(Icons.Outlined.Payments, "${share.name} paid back ${formatRupiahAmount(share.amount)}", "Returned to ${bill.categoryName}"))
                            }
                            bill.friends.filterNot { it.isPaid }.forEach { share ->
                                add(Triple(Icons.Outlined.HourglassTop, "Waiting for ${share.name}", formatRupiahAmount(share.amount)))
                            }
                        }
                        events.forEachIndexed { index, (icon, title, caption) ->
                            SplTimelineRow(icon = icon, title = title, caption = caption, isLast = index == events.lastIndex)
                        }
                    }
                }
            }
        }
    }

    confirmingShare?.let { share ->
        var method by remember(share.id) { mutableStateOf("Transfer") }
        ModalBottomSheet(
            onDismissRequest = { confirmingShare = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Mk.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SplAvatar(name = share.name, size = 56)
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Confirm Payment", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SplTextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Has ${share.name} paid their share of ${formatRupiahAmount(share.amount)}?",
                    fontSize = 14.sp,
                    color = SplTextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "RECEIVED VIA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = SplTextMuted,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("Transfer" to Icons.Outlined.AccountBalance, "Cash" to Icons.Outlined.Payments).forEach { (label, icon) ->
                        val isSelected = method == label
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) SplGreenSoft else Mk.surface)
                                .border(1.5.dp, if (isSelected) SplGreen else SplBorder, RoundedCornerShape(12.dp))
                                .clickable { method = label }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = icon, contentDescription = null, tint = if (isSelected) SplGreenDark else SplTextMuted, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (isSelected) SplGreenDark else SplTextSecondary)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SplOutlinedButton(label = "Cancel", icon = null, onClick = { confirmingShare = null }, modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.width(10.dp))
                    SplPrimaryButton(
                        label = "Yes, Paid",
                        enabled = uiState.updatingShareId == null,
                        onClick = {
                            viewModel.setPaid(share.id, true)
                            showToast(context, "${share.name} marked as paid via $method")
                            confirmingShare = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    undoingShare?.let { share ->
        ConfirmDialog(
            title = "Mark as unpaid?",
            message = "${share.name}'s ${formatRupiahAmount(share.amount)} will be taken out of the budget again.",
            confirmLabel = "Mark Unpaid",
            isSaving = uiState.updatingShareId != null,
            onDismiss = { undoingShare = null },
            onConfirm = {
                viewModel.setPaid(share.id, false)
                undoingShare = null
            }
        )
    }

    if (isConfirmingDelete) {
        ConfirmDialog(
            title = "Delete split bill?",
            message = "The unpaid part of this bill will be returned to the budget.",
            confirmLabel = "Delete",
            isSaving = uiState.isDeleting,
            onDismiss = { isConfirmingDelete = false },
            onConfirm = {
                viewModel.delete(onDeleted = {
                    isConfirmingDelete = false
                    onDeleted()
                })
            }
        )
    }
}

@Composable
private fun SplSummaryCard(bill: SplitBill) {
    val visual = categoryVisual(bill.categoryName)
    val progress = if (bill.friendsTotal > 0) bill.paidByFriends.toFloat() / bill.friendsTotal else 1f
    val ringTrack = Mk.tint
    val ringColor = Mk.green
    SplCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9999.dp))
                            .background(visual.background)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = visual.icon, contentDescription = null, tint = visual.tint, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = bill.categoryName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = visual.tint)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = bill.dateTime.format(SplDateFormat), fontSize = 11.sp, color = SplTextMuted)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = bill.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SplTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 8.dp.toPx()
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(stroke / 2, stroke / 2)
                    drawArc(ringTrack, -90f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
                    drawArc(ringColor, -90f, 360f * progress.coerceIn(0f, 1f), false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Text(
                    text = "${(progress.coerceIn(0f, 1f) * 100).toInt()}%",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SplTextPrimary
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(thickness = 1.dp, color = Mk.divider)
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Total Shared Bill", fontSize = 12.sp, color = SplTextMuted)
                Text(text = formatRupiahAmount(bill.total), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = SplTextPrimary)
            }
            Text(
                text = "${if (splIsEqual(bill)) "Equal" else "By Item"} - ${bill.shares.size} people",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SplGreenDark,
                modifier = Modifier
                    .clip(RoundedCornerShape(9999.dp))
                    .background(SplGreenSoft)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        if (bill.tax > 0 || bill.service > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Includes tax ${formatRupiahAmount(bill.tax)} and service ${formatRupiahAmount(bill.service)}",
                fontSize = 11.sp,
                color = SplTextMuted
            )
        }
    }
}

@Composable
private fun SplStatCard(
    icon: ImageVector,
    label: String,
    amount: Long,
    caption: String,
    tint: Color,
    background: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tint)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = formatRupiahAmount(amount), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = SplTextPrimary)
        Text(text = caption, fontSize = 11.sp, color = SplTextSecondary)
    }
}

@Composable
private fun SplMemberRow(
    share: SplitShare,
    isUpdating: Boolean,
    onMarkPaid: () -> Unit,
    onUndo: () -> Unit,
    onRemind: () -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SplAvatar(name = share.name, size = 40)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = splDisplayName(share),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SplTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (share.isOwner) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Host",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(SplHostGreen)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = when {
                        share.isOwner -> "Paid the bill"
                        share.isPaid -> "Paid back"
                        else -> "Waiting for payment"
                    },
                    fontSize = 11.sp,
                    color = SplTextMuted
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(text = formatRupiahAmount(share.amount), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SplTextPrimary)
                if (!share.isOwner) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (share.isPaid) "Paid" else "Pending",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (share.isPaid) SplGreenDark else SplAmberText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(9999.dp))
                            .background(if (share.isPaid) SplGreenSoft else SplAmberSoft)
                            .clickable(enabled = share.isPaid && !isUpdating) { onUndo() }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        if (!share.isOwner && !share.isPaid) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(50.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.dp, SplBorder, CircleShape)
                        .clickable { onRemind() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Outlined.ChatBubbleOutline, contentDescription = "Remind", tint = SplTextSecondary, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(9999.dp))
                        .background(if (isUpdating) SplBorder else SplHostGreen)
                        .clickable(enabled = !isUpdating) { onMarkPaid() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isUpdating) "Updating..." else "Mark as Paid",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun SplTimelineRow(icon: ImageVector, title: String, caption: String, isLast: Boolean) {
    Row {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(SplGreenSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = SplGreenDark, modifier = Modifier.size(16.dp))
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(22.dp)
                        .background(SplBorder)
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.padding(top = 4.dp, bottom = if (isLast) 0.dp else 8.dp)) {
            Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SplTextPrimary)
            Text(text = caption, fontSize = 11.sp, color = SplTextMuted)
        }
    }
}
