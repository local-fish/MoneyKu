package com.example.moneyku.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AltRoute
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneyku.R
import com.example.moneyku.data.local.AppPreferences
import com.example.moneyku.data.model.Transaction
import com.example.moneyku.ui.components.appViewModel
import com.example.moneyku.ui.components.showToast
import com.example.moneyku.ui.theme.Mk
import com.example.moneyku.ui.theme.ThemeController
import com.example.moneyku.ui.theme.ThemeMode
import com.example.moneyku.ui.theme.dm
import com.example.moneyku.ui.viewmodel.ProfileViewModel
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PrfCsvDate = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ENGLISH)

private fun prfCsv(transactions: List<Transaction>): String = buildString {
    append("Date,Title,Category,Type,Amount,Payment Method\n")
    transactions.sortedBy { it.dateTime }.forEach { tx ->
        fun cell(value: String) = "\"" + value.replace("\"", "\"\"") + "\""
        append(
            listOf(
                cell(tx.dateTime.format(PrfCsvDate)),
                cell(tx.title),
                cell(tx.categoryName),
                if (tx.isIncome) "Income" else "Expense",
                tx.amount.toString(),
                cell(tx.note)
            ).joinToString(",")
        )
        append("\n")
    }
}

private fun prfExport(context: Context, transactions: List<Transaction>) {
    if (transactions.isEmpty()) {
        showToast(context, "No transactions this month to export")
        return
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, "MoneyKu transactions")
        putExtra(Intent.EXTRA_TEXT, prfCsv(transactions))
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Export transactions"))
    } catch (e: ActivityNotFoundException) {
        showToast(context, "No app available to export")
    }
}

@Composable
fun ProfileScreen(
    onLogoutClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onOpenWallet: () -> Unit = {},
    onOpenSplitBills: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val comingSoon = { showToast(context, "Coming soon") }
    val viewModel = appViewModel(key = "profile") { ProfileViewModel(it.authRepository, it.financeRepository) }
    val uiState by viewModel.state.collectAsState()
    var isEditing by remember { mutableStateOf(false) }
    var isPickingTheme by remember { mutableStateOf(false) }
    var budgetReminders by remember { mutableStateOf(AppPreferences.budgetReminders(context)) }
    var receiptsScanned by remember { mutableIntStateOf(AppPreferences.receiptsScanned(context)) }
    val displayName = uiState.profile?.username ?: uiState.cachedName
    val displayEmail = uiState.profile?.email ?: uiState.cachedEmail

    LaunchedEffect(Unit) {
        receiptsScanned = AppPreferences.receiptsScanned(context)
        viewModel.refresh()
    }
    LaunchedEffect(uiState.message) {
        uiState.message?.let { message ->
            showToast(context, message)
            viewModel.consumeMessage()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Mk.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(1.dp)
                .background(Mk.background)
                .height(56.dp)
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Profile & Settings",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Mk.textPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "v1.0.0",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Mk.greenDark,
                modifier = Modifier
                    .clip(RoundedCornerShape(9999.dp))
                    .background(Color(0xFF6FFBBE).dm())
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onNotificationsClick) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    tint = Mk.textPrimary
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(Mk.surface)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 30.dp, y = (-30).dp)
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(Color(0x1A10B981))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = (-30).dp, y = 30.dp)
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(Color(0x1A10B981))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Mk.green, Color(0xFF6FFBBE))))
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(Mk.greenSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.maskot_waving),
                                    contentDescription = "Avatar",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Mk.green)
                                    .border(2.dp, Mk.surface, CircleShape)
                                    .clickable { comingSoon() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = "Change photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = displayName.ifBlank { "MoneyKu User" },
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Mk.textPrimary
                        )
                        Text(
                            text = displayEmail,
                            fontSize = 14.sp,
                            color = Mk.textSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .border(1.dp, Mk.border, RoundedCornerShape(9999.dp))
                                .clickable(enabled = uiState.profile != null) { isEditing = true }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = Mk.greenDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Edit Profile",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Mk.textPrimary
                            )
                        }
                    }
                }
            }

            item {
                PrfCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PrfStat(Icons.Outlined.SwapHoriz, uiState.transactionsThisMonth.toString(), "Transactions\nthis month", Modifier.weight(1f))
                        Box(modifier = Modifier.width(1.dp).height(44.dp).background(Mk.border))
                        PrfStat(Icons.Outlined.DocumentScanner, receiptsScanned.toString(), "Receipts scanned\n(OCR)", Modifier.weight(1f))
                        Box(modifier = Modifier.width(1.dp).height(44.dp).background(Mk.border))
                        PrfStat(Icons.Outlined.AltRoute, uiState.activeSplitBills.toString(), "Active split\nbills", Modifier.weight(1f))
                    }
                }
            }

            item { PrfSectionHeader("FINANCE & ACCOUNT") }
            item {
                PrfCard {
                    PrfRow(Icons.Outlined.AccountBalanceWallet, Mk.green, Mk.greenSoft, "Wallets & Accounts", "Main balance and ${uiState.budgetCount} budgets", onClick = onOpenWallet)
                    PrfDivider()
                    PrfRow(Icons.Outlined.Category, Color(0xFF0D9488).dm(), Color(0xFFCCFBF1).dm(), "Transaction Categories", "Manage expense & income categories", onClick = onOpenWallet)
                    PrfDivider()
                    PrfRow(Icons.Outlined.Payments, Mk.indigo, Mk.indigoSoft, "Currency & Format", "Indonesian Rupiah (IDR - Rp)", onClick = comingSoon)
                }
            }

            item { PrfSectionHeader("SPLIT BILL") }
            item {
                PrfCard {
                    PrfRow(Icons.Outlined.Group, Mk.indigo, Mk.indigoSoft, "Friends", "${uiState.friendsCount} friends in your split bills", onClick = onOpenSplitBills)
                    PrfDivider()
                    PrfRow(Icons.Outlined.Chat, Mk.green, Mk.greenSoft, "Reminder Template", "Customize WhatsApp bill message", onClick = comingSoon)
                }
            }

            item { PrfSectionHeader("PREFERENCES & NOTIFICATIONS") }
            item {
                PrfCard {
                    PrfRow(
                        icon = Icons.Outlined.Alarm,
                        tint = Mk.green,
                        background = Mk.greenSoft,
                        title = "Budget Reminders",
                        subtitle = "Send daily spending limit alerts",
                        onClick = {
                            budgetReminders = !budgetReminders
                            AppPreferences.setBudgetReminders(context, budgetReminders)
                        },
                        trailing = {
                            Switch(
                                checked = budgetReminders,
                                onCheckedChange = {
                                    budgetReminders = it
                                    AppPreferences.setBudgetReminders(context, it)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Mk.green,
                                    checkedBorderColor = Mk.green
                                )
                            )
                        }
                    )
                    PrfDivider()
                    PrfRow(
                        icon = Icons.Outlined.Palette,
                        tint = Mk.indigo,
                        background = Mk.indigoSoft,
                        title = "Display Mode",
                        subtitle = ThemeController.mode.description,
                        subtitleColor = Mk.green,
                        onClick = { isPickingTheme = true }
                    )
                    PrfDivider()
                    PrfRow(Icons.Outlined.Language, Color(0xFF0D9488).dm(), Color(0xFFCCFBF1).dm(), "Language", "English", onClick = comingSoon)
                }
            }

            item { PrfSectionHeader("SECURITY & DATA") }
            item {
                PrfCard {
                    PrfRow(Icons.Outlined.Fingerprint, Mk.green, Mk.greenSoft, "App Lock & Biometrics", "PIN & Fingerprint", onClick = comingSoon)
                    PrfDivider()
                    PrfRow(Icons.Outlined.Download, Mk.indigo, Mk.indigoSoft, "Export Financial Data", "Share this month's transactions as CSV", onClick = { prfExport(context, uiState.monthTransactions) })
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Mk.surface)
                        .border(1.dp, Color(0xFFF2B8B5).dm(), RoundedCornerShape(16.dp))
                        .clickable { viewModel.logout(onDone = onLogoutClick) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        tint = Mk.red,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Log Out",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Mk.red
                    )
                }
            }
        }
    }

    if (isEditing) {
        EditProfileDialog(
            initialUsername = uiState.profile?.username.orEmpty(),
            initialPhone = uiState.profile?.phoneNumber.orEmpty(),
            isSaving = uiState.isSaving,
            onDismiss = { isEditing = false },
            onSave = { username, phone -> viewModel.updateProfile(username, phone, onDone = { isEditing = false }) }
        )
    }

    if (isPickingTheme) {
        AlertDialog(
            onDismissRequest = { isPickingTheme = false },
            containerColor = Mk.surface,
            title = { Text("Display Mode", fontWeight = FontWeight.Bold, color = Mk.textPrimary) },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    ThemeController.update(context, mode)
                                    isPickingTheme = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = ThemeController.mode == mode,
                                onClick = {
                                    ThemeController.update(context, mode)
                                    isPickingTheme = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = Mk.green)
                            )
                            Column {
                                Text(mode.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Mk.textPrimary)
                                Text(mode.description, fontSize = 12.sp, color = Mk.textMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { isPickingTheme = false }) {
                    Text("Close", color = Mk.textMuted)
                }
            }
        )
    }
}

@Composable
private fun PrfCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Mk.surface)
    ) {
        content()
    }
}

@Composable
private fun PrfStat(icon: ImageVector, value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = Mk.greenDark, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Mk.textPrimary)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Mk.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PrfSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = Mk.textSecondary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp)
    )
}

@Composable
private fun PrfDivider() {
    HorizontalDivider(thickness = 1.dp, color = Mk.divider, modifier = Modifier.padding(horizontal = 16.dp))
}

@Composable
private fun PrfRow(
    icon: ImageVector,
    tint: Color,
    background: Color,
    title: String,
    subtitle: String,
    subtitleColor: Color = Mk.textSecondary,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(background),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Mk.textPrimary)
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Mk.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    initialUsername: String,
    initialPhone: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var username by remember { mutableStateOf(initialUsername) }
    var phone by remember { mutableStateOf(initialPhone) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Mk.green,
        focusedLabelColor = Mk.greenDark,
        cursorColor = Mk.green,
        focusedTextColor = Mk.textPrimary,
        unfocusedTextColor = Mk.textPrimary
    )
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = Mk.surface,
        title = { Text("Edit Profile", fontWeight = FontWeight.Bold, color = Mk.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.take(50) },
                    label = { Text("Username") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { char -> char.isDigit() || char == '+' }.take(16) },
                    label = { Text("Phone number (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(username, phone) }, enabled = !isSaving && username.isNotBlank()) {
                Text(if (isSaving) "Saving..." else "Save", fontWeight = FontWeight.Bold, color = Mk.greenDark)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel", color = Mk.textMuted)
            }
        }
    )
}
