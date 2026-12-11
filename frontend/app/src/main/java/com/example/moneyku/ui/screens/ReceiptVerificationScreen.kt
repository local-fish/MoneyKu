package com.example.moneyku.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.moneyku.R
import com.example.moneyku.data.local.AppPreferences
import com.example.moneyku.data.model.DefaultExpenseCategories
import com.example.moneyku.data.model.SplitPrefill
import com.example.moneyku.data.ocr.ReceiptScanner
import com.example.moneyku.ui.components.appViewModel
import com.example.moneyku.ui.components.categoryVisual
import com.example.moneyku.ui.components.formatRupiahAmount
import com.example.moneyku.ui.components.showToast
import com.example.moneyku.ui.theme.Mk
import com.example.moneyku.ui.viewmodel.ReceiptItemDraft
import com.example.moneyku.ui.viewmodel.ReceiptStep
import com.example.moneyku.ui.viewmodel.ReceiptUiState
import com.example.moneyku.ui.viewmodel.ReceiptViewModel
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val RcpDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
internal val RcpTimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val RcpFileFormat = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm", Locale.ENGLISH)

@Composable
fun ReceiptVerificationScreen(
    instanceKey: String,
    onCloseClick: () -> Unit,
    onSaved: () -> Unit,
    onSplitClick: (SplitPrefill) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel = appViewModel(key = "receipt_$instanceKey") { ReceiptViewModel(it.financeRepository) { bitmap -> ReceiptScanner.scan(bitmap) } }
    val uiState by viewModel.state.collectAsState()

    LaunchedEffect(uiState.error) {
        uiState.error?.let { message ->
            showToast(context, message)
            viewModel.clearError()
        }
    }
    LaunchedEffect(uiState.scanMessage) {
        uiState.scanMessage?.let { message ->
            showToast(context, message)
            viewModel.consumeScanMessage()
        }
    }

    fun split() {
        viewModel.splitPrefill()?.let(onSplitClick)
    }

    fun backFromVerify() {
        if (uiState.photo != null) viewModel.retake() else viewModel.goTo(ReceiptStep.EDIT)
    }

    fun backFromEdit() {
        if (uiState.isScanned) viewModel.goTo(ReceiptStep.VERIFY) else viewModel.retake()
    }

    BackHandler {
        when (uiState.step) {
            ReceiptStep.CAMERA -> onCloseClick()
            ReceiptStep.VERIFY -> backFromVerify()
            ReceiptStep.EDIT -> backFromEdit()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (uiState.step) {
            ReceiptStep.CAMERA -> ReceiptCameraStep(
                isScanning = uiState.isScanning,
                onClose = onCloseClick,
                onCaptured = { bitmap ->
                    viewModel.scan(bitmap) { found -> if (found) AppPreferences.addScannedReceipt(context) }
                },
                onManual = { viewModel.startManual() }
            )
            ReceiptStep.VERIFY -> ReceiptVerifyStep(
                state = uiState,
                onBack = { backFromVerify() },
                onRetake = { viewModel.retake() },
                onEdit = { viewModel.goTo(ReceiptStep.EDIT) },
                onAddItem = {
                    viewModel.addItem()
                    viewModel.goTo(ReceiptStep.EDIT)
                },
                onCategoryChange = { viewModel.setCategory(it) },
                onSplit = { split() },
                onSaveOnly = { viewModel.saveExpense(onSaved) }
            )
            ReceiptStep.EDIT -> ReceiptEditStep(
                state = uiState,
                viewModel = viewModel,
                onBack = { backFromEdit() },
                onDone = {
                    if (viewModel.cleanItems()) viewModel.goTo(ReceiptStep.VERIFY)
                }
            )
        }
    }
}

@Composable
private fun ReceiptVerifyStep(
    state: ReceiptUiState,
    onBack: () -> Unit,
    onRetake: () -> Unit,
    onEdit: () -> Unit,
    onAddItem: () -> Unit,
    onCategoryChange: (String) -> Unit,
    onSplit: () -> Unit,
    onSaveOnly: () -> Unit
) {
    var isViewingPhoto by remember { mutableStateOf(false) }
    var isCategoryOpen by remember { mutableStateOf(false) }
    val photo = state.photo
    val visual = categoryVisual(state.category)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Mk.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (photo != null) 230.dp else 120.dp)
                    .background(Color(0xFF0D1C2D))
            ) {
                if (photo != null) {
                    Image(
                        bitmap = photo.asImageBitmap(),
                        contentDescription = "Receipt photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0x99000000), Color(0x00000000), Color(0x99000000))))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x66000000))
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (state.isScanned) "SCAN COMPLETE" else "MANUAL ENTRY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(9999.dp))
                            .background(Color(0xFF10B981))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (photo != null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(Color(0x66000000))
                                .clickable { isViewingPhoto = true }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Outlined.OpenInFull, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "View Full", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
                if (photo != null) {
                    Text(
                        text = "receipt_${state.dateTime.format(RcpFileFormat)}.jpg",
                        fontSize = 11.sp,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, bottom = 34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x66000000))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-22).dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(Mk.background)
                    .padding(start = 16.dp, end = 16.dp, top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SplCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Mk.greenSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Outlined.Storefront, contentDescription = null, tint = Mk.greenDark, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = state.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Mk.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (state.isScanned) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(imageVector = Icons.Filled.Verified, contentDescription = "Verified", tint = Mk.green, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = "${state.date.format(RcpDateFormat)} • ${state.time.format(RcpTimeFormat)} • ${state.paymentMethod}",
                                fontSize = 12.sp,
                                color = Mk.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Mk.tint)
                                .clickable { onEdit() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Outlined.Edit, contentDescription = "Edit", tint = Mk.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(thickness = 1.dp, color = Mk.divider)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Category", fontSize = 13.sp, color = Mk.textMuted, modifier = Modifier.weight(1f))
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9999.dp))
                                    .background(visual.background)
                                    .border(1.dp, visual.ring, RoundedCornerShape(9999.dp))
                                    .clickable { isCategoryOpen = true }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = visual.icon, contentDescription = null, tint = visual.tint, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = state.category, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = visual.tint)
                                Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = null, tint = visual.tint, modifier = Modifier.size(16.dp))
                            }
                            DropdownMenu(expanded = isCategoryOpen, onDismissRequest = { isCategoryOpen = false }) {
                                DefaultExpenseCategories.forEach { name ->
                                    DropdownMenuItem(
                                        text = { Text(name) },
                                        onClick = {
                                            onCategoryChange(name)
                                            isCategoryOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Detected Items (${state.items.size})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Mk.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.uncertainCount > 0) {
                        Text(
                            text = "${state.uncertainCount} to review",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Mk.amberText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(Mk.amberSoft)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                state.items.forEachIndexed { index, item ->
                    RcpItemCard(number = index + 1, item = item, onClick = onEdit)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(BorderStroke(1.5.dp, Mk.dashed), RoundedCornerShape(14.dp))
                        .clickable { onAddItem() }
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Mk.greenDark, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Add Missed Item", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Mk.greenDark)
                }

                SplCard {
                    RcpTotalRow(label = "Subtotal", value = formatRupiahAmount(state.subtotal))
                    if (state.tax > 0) RcpTotalRow(label = "VAT (${state.taxPercent}%)", value = formatRupiahAmount(state.tax))
                    if (state.service > 0) RcpTotalRow(label = "Service", value = formatRupiahAmount(state.service))
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(thickness = 1.dp, color = Mk.divider)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (state.isScanned) "VERIFIED TOTAL" else "TOTAL",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = Mk.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatRupiahAmount(state.total),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Mk.greenDark
                        )
                    }
                    val detected = state.detectedTotal
                    if (detected != null && detected != state.total) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Mk.amberSoft)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Outlined.WarningAmber, contentDescription = null, tint = Mk.amberText, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "The receipt says ${formatRupiahAmount(detected)}. Tap an item to fix it.",
                                fontSize = 12.sp,
                                color = Mk.amberText
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Mk.greenSoft)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.maskot_receipt),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(text = "Kuki's tip", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Mk.greenDark)
                        Text(
                            text = "Eating with friends? Split this bill so only your share counts as your expense.",
                            fontSize = 12.sp,
                            color = Mk.textSecondary
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp)
                .background(Mk.surface)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .height(52.dp)
                        .clip(RoundedCornerShape(9999.dp))
                        .border(1.dp, Mk.border, RoundedCornerShape(9999.dp))
                        .clickable { onRetake() }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Outlined.Refresh, contentDescription = null, tint = Mk.textSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Retake", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Mk.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Mk.tint)
                        .clickable { onEdit() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Outlined.Tune, contentDescription = "Edit receipt", tint = Mk.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .shadow(if (state.canSubmit) 8.dp else 0.dp, RoundedCornerShape(9999.dp))
                        .clip(RoundedCornerShape(9999.dp))
                        .background(if (state.canSubmit) Mk.green else Mk.border)
                        .clickable(enabled = state.canSubmit) { onSplit() },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Outlined.CallSplit, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Save & Split", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            Text(
                text = if (state.isSaving) "Saving..." else "Save without splitting",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (state.canSubmit) Mk.greenDark else Mk.textMuted,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = state.canSubmit) { onSaveOnly() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }

    if (isViewingPhoto && photo != null) {
        Dialog(onDismissRequest = { isViewingPhoto = false }) {
            Image(
                bitmap = photo.asImageBitmap(),
                contentDescription = "Receipt photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { isViewingPhoto = false }
            )
        }
    }
}

@Composable
private fun RcpItemCard(number: Int, item: ReceiptItemDraft, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (item.isUncertain) Mk.amberSoft else Mk.surface)
            .border(1.dp, if (item.isUncertain) Mk.amber else Mk.border, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (item.isUncertain) Mk.amber else Mk.greenSoft),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (item.isUncertain) Color.White else Mk.greenDark
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name.ifBlank { "Unnamed item" },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Mk.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (item.isUncertain) "Please check • ${item.quantity}× @ ${formatRupiahAmount(item.unitPrice)}" else "${item.quantity}× @ ${formatRupiahAmount(item.unitPrice)}",
                fontSize = 12.sp,
                color = if (item.isUncertain) Mk.amberText else Mk.textMuted
            )
        }
        Text(
            text = formatRupiahAmount(item.total),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Mk.textPrimary
        )
    }
}

@Composable
internal fun RcpTotalRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(text = label, fontSize = 13.sp, color = Mk.textMuted, modifier = Modifier.weight(1f))
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Mk.textPrimary)
    }
}
