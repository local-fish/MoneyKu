package com.example.moneyku.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.moneyku.data.model.DefaultExpenseCategories
import com.example.moneyku.data.model.PaymentMethods
import com.example.moneyku.ui.components.digitsOnly
import com.example.moneyku.ui.components.formatRupiahAmount
import com.example.moneyku.ui.theme.Mk
import com.example.moneyku.ui.viewmodel.ReceiptItemDraft
import com.example.moneyku.ui.viewmodel.ReceiptUiState
import com.example.moneyku.ui.viewmodel.ReceiptViewModel
import java.time.LocalDate
import java.time.LocalTime

@Composable
private fun rcpFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Mk.green,
    unfocusedBorderColor = Mk.border,
    focusedLabelColor = Mk.greenDark,
    cursorColor = Mk.green,
    focusedTextColor = Mk.textPrimary,
    unfocusedTextColor = Mk.textPrimary,
    focusedContainerColor = Mk.surface,
    unfocusedContainerColor = Mk.surface
)

@Composable
internal fun ReceiptEditStep(
    state: ReceiptUiState,
    viewModel: ReceiptViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    var isViewingPhoto by remember { mutableStateOf(false) }
    val photo = state.photo

    fun pickDate() {
        DatePickerDialog(
            context,
            { _, year, month, day -> viewModel.setDate(LocalDate.of(year, month + 1, day)) },
            state.date.year,
            state.date.monthValue - 1,
            state.date.dayOfMonth
        ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
    }

    fun pickTime() {
        TimePickerDialog(
            context,
            { _, hour, minute -> viewModel.setTime(LocalTime.of(hour, minute)) },
            state.time.hour,
            state.time.minute,
            true
        ).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Mk.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(1.dp)
                .background(Mk.surface)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Mk.textPrimary)
            }
            Text(
                text = "Correct Receipt Data",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Mk.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Save",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Mk.greenDark,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onDone() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SplCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Mk.tint),
                        contentAlignment = Alignment.Center
                    ) {
                        if (photo != null) {
                            Image(
                                bitmap = photo.asImageBitmap(),
                                contentDescription = "Receipt photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(imageVector = Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, tint = Mk.textMuted)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (photo != null) "Receipt photo" else "Manual entry",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Mk.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                state.isScanned -> "OCR OK"
                                photo != null -> "Not read"
                                else -> "No photo"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.isScanned) Mk.greenDark else Mk.amberText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(if (state.isScanned) Mk.greenSoft else Mk.amberSoft)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (photo != null) {
                        Text(
                            text = "View Receipt",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Mk.greenDark,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isViewingPhoto = true }
                                .padding(6.dp)
                        )
                    }
                }
            }

            SplCard {
                Text(text = "Transaction Info", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Mk.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.merchant,
                    onValueChange = { viewModel.setMerchant(it) },
                    label = { Text("Description") },
                    placeholder = { Text("e.g. Ranch Market") },
                    singleLine = true,
                    colors = rcpFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RcpPickerField(
                        label = "Date",
                        value = state.date.format(RcpDateFormat),
                        icon = Icons.Outlined.CalendarMonth,
                        onClick = { pickDate() },
                        modifier = Modifier.weight(1f)
                    )
                    RcpPickerField(
                        label = "Time",
                        value = state.time.format(RcpTimeFormat),
                        icon = Icons.Outlined.Schedule,
                        onClick = { pickTime() },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                RcpDropdownField(
                    label = "Payment Method",
                    value = state.paymentMethod,
                    options = PaymentMethods,
                    onSelect = { viewModel.setPaymentMethod(it) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                RcpDropdownField(
                    label = "Category",
                    value = state.category,
                    options = DefaultExpenseCategories,
                    onSelect = { viewModel.setCategory(it) }
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Items (${state.items.size} Items)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Mk.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (state.uncertainCount > 0) {
                    Icon(imageVector = Icons.Outlined.WarningAmber, contentDescription = null, tint = Mk.amberText, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "${state.uncertainCount} need review", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Mk.amberText)
                }
            }

            state.items.forEach { item ->
                RcpEditableItem(item = item, viewModel = viewModel)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(BorderStroke(1.5.dp, Mk.dashed), RoundedCornerShape(14.dp))
                    .clickable { viewModel.addItem() }
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Mk.greenDark, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Add Item", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Mk.greenDark)
            }

            SplCard {
                Text(text = "Payment Summary", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Mk.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                RcpTotalRow(label = "Subtotal", value = formatRupiahAmount(state.subtotal))
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Tax / VAT", fontSize = 13.sp, color = Mk.textMuted)
                    Spacer(modifier = Modifier.width(8.dp))
                    listOf(0, 10, 11).forEach { percent ->
                        val isSelected = state.taxPercent == percent && (percent > 0 || state.tax == 0L)
                        Text(
                            text = "$percent%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Mk.greenDark else Mk.textMuted,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .clip(RoundedCornerShape(9999.dp))
                                .background(if (isSelected) Mk.greenSoft else Mk.tint)
                                .clickable { viewModel.setTaxPercent(percent) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RcpMoneyInput(
                        label = "Tax",
                        value = state.tax,
                        onValueChange = { viewModel.setTax(it) },
                        modifier = Modifier.weight(1f)
                    )
                    RcpMoneyInput(
                        label = "Service",
                        value = state.service,
                        onValueChange = { viewModel.setService(it) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 1.dp, color = Mk.divider)
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Final Total",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Mk.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatRupiahAmount(state.total),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Mk.greenDark
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp)
                .background(Mk.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SplPrimaryButton(label = "Save Changes", enabled = state.items.isNotEmpty(), onClick = onDone)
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
private fun RcpEditableItem(item: ReceiptItemDraft, viewModel: ReceiptViewModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (item.isUncertain) Mk.amberSoft else Mk.surface)
            .border(1.dp, if (item.isUncertain) Mk.amber else Mk.border, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        if (item.isUncertain) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Outlined.WarningAmber, contentDescription = null, tint = Mk.amberText, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Low confidence, please check", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Mk.amberText)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = item.name,
                onValueChange = { viewModel.updateItem(item.id, name = it) },
                label = { Text("Item name") },
                singleLine = true,
                colors = rcpFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { viewModel.removeItem(item.id) }) {
                Icon(imageVector = Icons.Outlined.DeleteOutline, contentDescription = "Remove item", tint = Mk.red)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(9999.dp))
                    .background(Mk.tint)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RcpStepperButton(icon = Icons.Default.Remove, enabled = item.quantity > 1) {
                    viewModel.updateItem(item.id, quantity = item.quantity - 1)
                }
                Text(
                    text = item.quantity.toString(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Mk.textPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                RcpStepperButton(icon = Icons.Default.Add, enabled = item.quantity < 99) {
                    viewModel.updateItem(item.id, quantity = item.quantity + 1)
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            RcpMoneyInput(
                label = "Price",
                value = item.unitPrice,
                onValueChange = { viewModel.updateItem(item.id, unitPrice = it) },
                modifier = Modifier.weight(1f)
            )
        }
        if (item.quantity > 1 && item.unitPrice > 0) {
            Text(
                text = "Total ${formatRupiahAmount(item.total)}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Mk.textMuted,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun RcpStepperButton(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (enabled) Mk.surface else Color.Transparent)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = if (enabled) Mk.greenDark else Mk.textMuted, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun RcpMoneyInput(label: String, value: Long, onValueChange: (Long) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = if (value > 0) value.toString() else "",
        onValueChange = { onValueChange(digitsOnly(it).toLongOrNull() ?: 0L) },
        label = { Text(label) },
        prefix = { Text("Rp ") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = rcpFieldColors(),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    )
}

@Composable
private fun RcpPickerField(label: String, value: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Mk.surface)
            .border(1.dp, Mk.border, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(text = label, fontSize = 11.sp, color = Mk.textMuted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = Mk.greenDark, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Mk.textPrimary)
        }
    }
}

@Composable
private fun RcpDropdownField(label: String, value: String, options: List<String>, onSelect: (String) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Mk.surface)
                .border(1.dp, Mk.border, RoundedCornerShape(12.dp))
                .clickable { isOpen = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, fontSize = 11.sp, color = Mk.textMuted)
                Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Mk.textPrimary)
            }
            Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Mk.textMuted)
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        isOpen = false
                    }
                )
            }
        }
    }
}
