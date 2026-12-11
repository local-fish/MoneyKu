package com.example.moneyku.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneyku.ui.theme.dm

private val DialogGreen: Color get() = Color(0xFF10B981).dm()
private val DialogGreenDark: Color get() = Color(0xFF006C49).dm()
private val DialogMuted: Color get() = Color(0xFF6C7A71).dm()
private val DialogRed: Color get() = Color(0xFFBA1A1A).dm()

fun digitsOnly(value: String, maxLength: Int = 12): String = value.filter { it.isDigit() }.take(maxLength)

@Composable
private fun dialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = DialogGreen,
    focusedLabelColor = DialogGreenDark,
    cursorColor = DialogGreen
)

@Composable
fun MoneyField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val amount = value.toLongOrNull() ?: 0L
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(digitsOnly(it)) },
        label = { Text(label) },
        prefix = { Text("Rp ") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = if (amount > 0) {
            { Text(formatRupiahAmount(amount), color = DialogGreenDark) }
        } else {
            null
        },
        colors = dialogFieldColors(),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun DialogConfirmButton(label: String, enabled: Boolean, isSaving: Boolean, isDestructive: Boolean = false, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled && !isSaving) {
        if (isSaving) {
            CircularProgressIndicator(
                color = DialogGreen,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                color = when {
                    !enabled -> DialogMuted
                    isDestructive -> DialogRed
                    else -> DialogGreenDark
                }
            )
        }
    }
}

@Composable
fun AmountInputDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
    maxAmount: Long? = null
) {
    var value by remember { mutableStateOf("") }
    val amount = value.toLongOrNull() ?: 0L
    val tooMuch = maxAmount != null && amount > maxAmount
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(message, fontSize = 13.sp, color = DialogMuted)
                MoneyField(value = value, onValueChange = { value = it }, label = "Amount")
                if (tooMuch) {
                    Text(
                        text = "Maximum is ${formatRupiahAmount(maxAmount ?: 0L)}",
                        fontSize = 12.sp,
                        color = DialogRed
                    )
                }
            }
        },
        confirmButton = {
            DialogConfirmButton(
                label = confirmLabel,
                enabled = amount > 0 && !tooMuch,
                isSaving = isSaving,
                onClick = { onConfirm(amount) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel", color = DialogMuted)
            }
        }
    )
}

@Composable
fun BudgetCreateDialog(
    suggestions: List<String>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("New Budget", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Name your budget and optionally move money into it from your main balance.",
                    fontSize = 13.sp,
                    color = DialogMuted
                )
                if (suggestions.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(suggestions) { suggestion ->
                            FilterChip(
                                selected = name == suggestion,
                                onClick = { name = suggestion },
                                label = { Text(suggestion, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFFECFDF5).dm(),
                                    selectedLabelColor = DialogGreenDark
                                )
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100) },
                    label = { Text("Budget name") },
                    singleLine = true,
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                MoneyField(value = value, onValueChange = { value = it }, label = "Starting amount (optional)")
            }
        },
        confirmButton = {
            DialogConfirmButton(
                label = "Create",
                enabled = name.isNotBlank(),
                isSaving = isSaving,
                onClick = { onConfirm(name.trim(), value.toLongOrNull() ?: 0L) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel", color = DialogMuted)
            }
        }
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message, fontSize = 14.sp, color = DialogMuted) },
        confirmButton = {
            DialogConfirmButton(
                label = confirmLabel,
                enabled = true,
                isSaving = isSaving,
                isDestructive = true,
                onClick = onConfirm
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel", color = DialogMuted)
            }
        }
    )
}
