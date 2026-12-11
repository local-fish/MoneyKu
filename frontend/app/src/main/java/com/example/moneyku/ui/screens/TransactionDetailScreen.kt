package com.example.moneyku.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.moneyku.ui.components.ConfirmDialog
import com.example.moneyku.ui.components.ErrorCard
import com.example.moneyku.ui.components.LoadingRow
import com.example.moneyku.ui.components.StatusBadge
import com.example.moneyku.ui.components.appViewModel
import com.example.moneyku.ui.components.categoryVisual
import com.example.moneyku.ui.components.formatRupiahAmount
import com.example.moneyku.ui.theme.dm
import com.example.moneyku.ui.viewmodel.TransactionDetailViewModel
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DetailDateFormat = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale.ENGLISH)

@Composable
fun TransactionDetailScreen(
    transactionId: String,
    onBackClick: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onDeleted: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val viewModel = appViewModel(key = "detail_$transactionId") { TransactionDetailViewModel(it.financeRepository, transactionId) }
    val uiState by viewModel.state.collectAsState()
    var isConfirmingDelete by remember { mutableStateOf(false) }
    val transaction = uiState.transaction

    LaunchedEffect(Unit) { viewModel.refresh() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }

                Text(
                    text = "Transaction Detail",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )

                Row {
                    IconButton(onClick = onEditClick, enabled = transaction != null) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { isConfirmingDelete = true }, enabled = transaction != null) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444).dm())
                    }
                }
            }
        }

        uiState.error?.let { message ->
            item { ErrorCard(message = message, onRetry = { viewModel.refresh() }) }
        }

        if (transaction == null) {
            if (uiState.isLoading) {
                item { LoadingRow() }
            }
        } else {
            val visual = categoryVisual(transaction.categoryName)
            val accent = if (transaction.isIncome) Color(0xFF006C49).dm() else Color(0xFFBA1A1A).dm()

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(visual.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            visual.icon,
                            contentDescription = null,
                            tint = visual.tint,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = transaction.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = (if (transaction.isIncome) "+" else "-") + formatRupiahAmount(transaction.amount),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    StatusBadge(status = if (transaction.isIncome) "Income" else "Expense")
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DetailRow(label = "Date & Time", value = transaction.dateTime.format(DetailDateFormat))
                        DetailRow(label = "Category", value = "● " + transaction.categoryName, valueColor = visual.tint)
                        DetailRow(label = "Type", value = if (transaction.isIncome) "Income" else "Expense")
                        DetailRow(label = "Payment Method", value = transaction.note.ifBlank { "-" })
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { isConfirmingDelete = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444).dm(), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete", color = Color(0xFFEF4444).dm(), fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onEditClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Transaction", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (isConfirmingDelete) {
        ConfirmDialog(
            title = "Delete transaction?",
            message = "This transaction will be removed and its amount will be returned to the budget.",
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
private fun DetailRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            textAlign = TextAlign.End
        )
    }
}
