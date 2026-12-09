package com.example.moneyku.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneyku.data.model.DefaultExpenseCategories
import com.example.moneyku.data.model.SplitBillDraft
import com.example.moneyku.data.model.SplitMath
import com.example.moneyku.data.model.SplitOwnerName
import com.example.moneyku.data.model.SplitParticipantDraft
import com.example.moneyku.data.model.SplitPrefill
import com.example.moneyku.ui.components.appViewModel
import com.example.moneyku.ui.components.categoryVisual
import com.example.moneyku.ui.components.digitsOnly
import com.example.moneyku.ui.components.formatRupiahAmount
import com.example.moneyku.ui.components.showToast
import com.example.moneyku.ui.theme.Mk
import com.example.moneyku.ui.theme.dm
import com.example.moneyku.ui.viewmodel.SplitBillCreateViewModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val SplBackground: Color get() = Mk.background
internal val SplTextPrimary: Color get() = Mk.textPrimary
internal val SplTextMuted: Color get() = Mk.textMuted
internal val SplTextSecondary: Color get() = Mk.textSecondary
internal val SplGreen: Color get() = Mk.green
internal val SplGreenDark: Color get() = Mk.greenDark
internal val SplGreenSoft: Color get() = Mk.greenSoft
internal val SplTint: Color get() = Mk.tint
internal val SplToggleTrack: Color get() = Mk.toggleTrack
internal val SplBorder: Color get() = Mk.border
internal val SplAmber: Color get() = Mk.amber
internal val SplAmberSoft: Color get() = Mk.amberSoft
internal val SplAmberText: Color get() = Mk.amberText
internal val SplRed: Color get() = Mk.red
internal val SplHostGreen: Color get() = Color(0xFF064E3B)

private val SplAvatarColors = listOf(
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFF4F46E5),
    Color(0xFFF43F5E),
    Color(0xFF0EA5E9),
    Color(0xFF9333EA)
)

private val SplCreateDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

internal fun splAvatarColor(name: String): Color =
    if (name == SplitOwnerName) SplGreen else SplAvatarColors[Math.floorMod(name.lowercase().hashCode(), SplAvatarColors.size)].dm()

internal fun splShare(context: Context, text: String, preferWhatsApp: Boolean) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    if (preferWhatsApp) {
        try {
            context.startActivity(Intent(intent).setPackage("com.whatsapp"))
            return
        } catch (e: ActivityNotFoundException) {
            showToast(context, "WhatsApp not found, choose another app")
        }
    }
    try {
        context.startActivity(Intent.createChooser(intent, null))
    } catch (e: ActivityNotFoundException) {
        showToast(context, "No app available to share")
    }
}

internal fun splCopy(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Split Bill", text))
    showToast(context, "Copied to clipboard")
}

@Composable
internal fun SplCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Mk.surface)
            .border(1.dp, SplBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        content()
    }
}

@Composable
internal fun SplTopBar(
    title: String,
    subtitle: String?,
    onBackClick: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp)
            .background(Mk.surface)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = SplTextPrimary
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SplTextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = SplTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        actions()
    }
}

@Composable
internal fun SplAvatar(name: String, size: Int = 36) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(splAvatarColor(name)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.trim().take(1).uppercase(),
            fontSize = (size * 0.42f).sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
internal fun SplPrimaryButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(if (enabled) 8.dp else 0.dp, RoundedCornerShape(9999.dp))
            .clip(RoundedCornerShape(9999.dp))
            .background(if (enabled) SplGreen else SplBorder)
            .clickable(enabled = enabled) { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = if (enabled) Color.White else SplTextMuted, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) Color.White else SplTextMuted
        )
    }
}

@Composable
internal fun SplOutlinedButton(
    label: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(9999.dp))
            .border(1.dp, SplBorder, RoundedCornerShape(9999.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = SplTextSecondary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SplTextSecondary)
    }
}

@Composable
internal fun splFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SplGreen,
    unfocusedBorderColor = SplBorder,
    focusedLabelColor = SplGreenDark,
    cursorColor = SplGreen,
    focusedTextColor = SplTextPrimary,
    unfocusedTextColor = SplTextPrimary
)

@Composable
private fun SplToggleOption(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9999.dp))
            .background(if (isSelected) Mk.surface else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) SplGreenDark else SplTextMuted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) SplGreenDark else SplTextMuted
        )
    }
}

@Composable
private fun SplSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = SplTextSecondary,
        modifier = modifier
    )
}

private class SplItemState(
    val id: Long,
    val name: String,
    val price: Long,
    val quantity: Int,
    val assignees: Set<String>
) {
    val total: Long
        get() = price * quantity
}

private fun splItemSubtotals(items: List<SplItemState>, people: List<String>): Map<String, Long> {
    val result = people.associateWith { 0L }.toMutableMap()
    items.forEach { item ->
        val assigned = people.filter { it in item.assignees }
        if (assigned.isNotEmpty()) {
            SplitMath.equalParts(item.total, assigned.size).forEachIndexed { index, part ->
                val name = assigned[index]
                result[name] = (result[name] ?: 0L) + part
            }
        }
    }
    return result
}

private fun splBillText(title: String, date: LocalDateTime, total: Long, shares: List<Pair<String, Long>>): String = buildString {
    append("Split Bill - $title (${date.format(SplCreateDate)})\n")
    append("Total: ${formatRupiahAmount(total)}\n\n")
    shares.forEach { (name, amount) ->
        append("${if (name == SplitOwnerName) "Me" else name}: ${formatRupiahAmount(amount)}\n")
    }
    append("\nPlease send your share. Thank you!")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SplitBillCreateScreen(
    instanceKey: String,
    prefill: SplitPrefill? = null,
    onBackClick: () -> Unit,
    onCreated: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel = appViewModel(key = "split_create_$instanceKey") { SplitBillCreateViewModel(it.financeRepository) }
    val uiState by viewModel.state.collectAsState()
    val fromReceipt = prefill?.items?.isNotEmpty() == true
    val billDate = remember { prefill?.dateTime ?: LocalDateTime.now() }

    var title by remember { mutableStateOf(prefill?.title.orEmpty()) }
    var category by remember { mutableStateOf(prefill?.categoryName ?: DefaultExpenseCategories.first()) }
    var isCategoryOpen by remember { mutableStateOf(false) }
    var isByItem by remember { mutableStateOf(fromReceipt) }
    var subtotalInput by remember { mutableStateOf(prefill?.subtotal?.takeIf { it > 0 }?.toString().orEmpty()) }
    var includeExtras by remember { mutableStateOf((prefill?.tax ?: 0L) > 0 || (prefill?.service ?: 0L) > 0) }
    var tax by remember { mutableStateOf(prefill?.tax?.takeIf { it > 0 }?.toString().orEmpty()) }
    var service by remember { mutableStateOf(prefill?.service?.takeIf { it > 0 }?.toString().orEmpty()) }
    val people = remember { mutableStateListOf(SplitOwnerName) }
    var activeMember by remember { mutableStateOf(SplitOwnerName) }
    var nextItemId by remember { mutableStateOf(1L) }
    val items = remember {
        mutableStateListOf<SplItemState>().apply {
            prefill?.items.orEmpty().forEachIndexed { index, item ->
                add(SplItemState(index + 1000L, item.name, item.price, item.quantity, emptySet()))
            }
        }
    }
    var nameDialog by remember { mutableStateOf<String?>(null) }
    var isAddingFriend by remember { mutableStateOf(false) }
    var editingItemId by remember { mutableStateOf<Long?>(null) }
    var isAddingItem by remember { mutableStateOf(false) }

    BackHandler(onBack = onBackClick)

    LaunchedEffect(uiState.error) {
        uiState.error?.let { message ->
            showToast(context, message)
            viewModel.clearError()
        }
    }

    val taxValue = if (includeExtras) tax.toLongOrNull() ?: 0L else 0L
    val serviceValue = if (includeExtras) service.toLongOrNull() ?: 0L else 0L
    val equalSubtotal = if (items.isNotEmpty()) items.sumOf { it.total } else subtotalInput.toLongOrNull() ?: 0L
    val subtotals: Map<String, Long> = if (isByItem) {
        splItemSubtotals(items, people)
    } else {
        val parts = SplitMath.equalParts(equalSubtotal, people.size)
        people.mapIndexed { index, name -> name to parts.getOrElse(index) { 0L } }.toMap()
    }
    val included = people.filter { (subtotals[it] ?: 0L) > 0L }
    val finals = SplitMath.distribute(included.map { subtotals[it] ?: 0L }, taxValue, serviceValue)
    val finalByName = included.zip(finals).toMap()
    val billSubtotal = subtotals.values.sum()
    val grandTotal = billSubtotal + taxValue + serviceValue
    val friendsIncluded = included.count { it != SplitOwnerName }
    val unassignedItems = if (isByItem) items.count { item -> people.none { it in item.assignees } } else 0
    val canSave = !uiState.isSaving && billSubtotal > 0 && friendsIncluded > 0 && unassignedItems == 0
    val billTitle = title.trim().ifBlank { category }
    val shareText = splBillText(billTitle, billDate, grandTotal, people.map { it to (finalByName[it] ?: 0L) })

    fun addPerson(raw: String): Boolean {
        val name = raw.trim().take(100)
        when {
            name.isBlank() -> return false
            name.equals(SplitOwnerName, ignoreCase = true) || name.equals("Me", ignoreCase = true) -> showToast(context, "You are already in the list")
            people.any { it.equals(name, ignoreCase = true) } -> showToast(context, "$name is already in the list")
            else -> {
                people.add(name)
                return true
            }
        }
        return false
    }

    fun removePerson(name: String) {
        people.remove(name)
        if (activeMember == name) activeMember = SplitOwnerName
        for (index in items.indices) {
            val item = items[index]
            items[index] = SplItemState(item.id, item.name, item.price, item.quantity, item.assignees - name)
        }
    }

    fun renamePerson(old: String, raw: String) {
        val name = raw.trim().take(100)
        if (name.isBlank() || name == old) return
        if (people.any { it.equals(name, ignoreCase = true) } || name.equals(SplitOwnerName, ignoreCase = true)) {
            showToast(context, "$name is already in the list")
            return
        }
        val index = people.indexOf(old)
        if (index < 0) return
        people[index] = name
        if (activeMember == old) activeMember = name
        for (itemIndex in items.indices) {
            val item = items[itemIndex]
            if (old in item.assignees) {
                items[itemIndex] = SplItemState(item.id, item.name, item.price, item.quantity, item.assignees - old + name)
            }
        }
    }

    fun addPlaceholderFriend() {
        var number = people.size + 1
        while (people.any { it.equals("Friend $number", ignoreCase = true) }) number += 1
        people.add("Friend $number")
    }

    fun toggleAssignee(itemId: Long, name: String) {
        val index = items.indexOfFirst { it.id == itemId }
        if (index < 0) return
        val item = items[index]
        val next = if (name in item.assignees) item.assignees - name else item.assignees + name
        items[index] = SplItemState(item.id, item.name, item.price, item.quantity, next)
    }

    fun save() {
        if (friendsIncluded == 0) {
            viewModel.showError("Add at least one friend with an amount")
            return
        }
        if (unassignedItems > 0) {
            viewModel.showError("Assign every item to at least one person")
            return
        }
        val text = shareText
        viewModel.save(
            SplitBillDraft(
                title = billTitle,
                categoryName = category,
                tax = taxValue,
                service = serviceValue,
                participants = included.map { SplitParticipantDraft(it, subtotals[it] ?: 0L) },
                dateTime = billDate
            ),
            onSaved = { id ->
                onCreated(id)
                splShare(context, text, preferWhatsApp = true)
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SplBackground)
    ) {
        SplTopBar(
            title = "Split Bill",
            subtitle = title.ifBlank { "New bill" },
            onBackClick = onBackClick,
            actions = {
                if (isByItem && fromReceipt) {
                    Row(
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .clip(RoundedCornerShape(9999.dp))
                            .background(SplGreenSoft)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, tint = SplGreenDark, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Receipt", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SplGreenDark)
                    }
                }
                IconButton(onClick = { splShare(context, shareText, preferWhatsApp = false) }, enabled = grandTotal > 0) {
                    Icon(imageVector = Icons.Outlined.Share, contentDescription = "Share", tint = SplTextPrimary)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9999.dp))
                    .background(SplToggleTrack)
                    .padding(4.dp)
            ) {
                SplToggleOption(
                    label = "Equal",
                    icon = Icons.Outlined.DonutLarge,
                    isSelected = !isByItem,
                    onClick = { isByItem = false },
                    modifier = Modifier.weight(1f)
                )
                SplToggleOption(
                    label = "By Item",
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    isSelected = isByItem,
                    onClick = { isByItem = true },
                    modifier = Modifier.weight(1f)
                )
            }

            val visual = categoryVisual(category)
            SplCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(visual.background)
                                .border(1.dp, visual.ring, RoundedCornerShape(9999.dp))
                                .clickable { isCategoryOpen = true }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = visual.icon, contentDescription = null, tint = visual.tint, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = category, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = visual.tint)
                            Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = null, tint = visual.tint, modifier = Modifier.size(14.dp))
                        }
                        DropdownMenu(expanded = isCategoryOpen, onDismissRequest = { isCategoryOpen = false }) {
                            val names = if (category in DefaultExpenseCategories) DefaultExpenseCategories else DefaultExpenseCategories + category
                            names.forEach { name ->
                                DropdownMenuItem(
                                    text = { Text(name) },
                                    onClick = {
                                        category = name
                                        isCategoryOpen = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(text = billDate.format(SplCreateDate), fontSize = 12.sp, color = SplTextMuted)
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(150) },
                    label = { Text("What is this bill for?") },
                    placeholder = { Text("e.g. Dinner at Sushi Tei") },
                    singleLine = true,
                    colors = splFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "Total Bill", fontSize = 12.sp, color = SplTextMuted)
                if (!isByItem && items.isEmpty()) {
                    OutlinedTextField(
                        value = subtotalInput,
                        onValueChange = { subtotalInput = digitsOnly(it) },
                        prefix = { Text("Rp ", fontSize = 22.sp, fontWeight = FontWeight.Bold) },
                        placeholder = { Text("0", fontSize = 22.sp) },
                        textStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = splFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (includeExtras && grandTotal > billSubtotal) {
                        Text(
                            text = "With tax & service: ${formatRupiahAmount(grandTotal)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SplGreenDark,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                } else {
                    Text(
                        text = formatRupiahAmount(grandTotal),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SplTextPrimary
                    )
                }
                if (fromReceipt) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9999.dp))
                            .background(SplGreenSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Outlined.Sync, contentDescription = null, tint = SplGreenDark, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Synced from Receipt", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SplGreenDark)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 1.dp, color = Mk.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isByItem) "Split tax & service proportionally" else "Incl. Tax & Service",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SplTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = includeExtras,
                        onCheckedChange = { includeExtras = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SplGreen,
                            checkedBorderColor = SplGreen
                        )
                    )
                }
                if (includeExtras) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SplMoneyInput(label = "Tax", value = tax, onValueChange = { tax = it }, modifier = Modifier.weight(1f))
                        SplMoneyInput(label = "Service", value = service, onValueChange = { service = it }, modifier = Modifier.weight(1f))
                    }
                }
            }

            if (!isByItem) {
                SplCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Number of People", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SplTextPrimary)
                            Text(
                                text = "Share per person ${formatRupiahAmount(if (people.isNotEmpty()) (grandTotal + people.size - 1) / people.size else 0L)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SplGreenDark
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(SplTint)
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SplStepButton(icon = Icons.Default.Remove, enabled = people.size > 1) {
                                people.lastOrNull { it != SplitOwnerName }?.let { removePerson(it) }
                            }
                            Text(
                                text = people.size.toString(),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SplTextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                            SplStepButton(icon = Icons.Default.Add, enabled = people.size < 30) { addPlaceholderFriend() }
                        }
                    }
                }

                SplCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Members (${people.size - 1} Friends)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SplTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "+ Add Friend",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = SplGreenDark,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isAddingFriend = true }
                                .padding(4.dp)
                        )
                    }
                    people.forEach { name ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = name != SplitOwnerName) { nameDialog = name }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SplAvatar(name = name, size = 38)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (name == SplitOwnerName) "Me (You / Host)" else name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SplTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (name == SplitOwnerName) "Pays the bill first" else "Tap to rename",
                                    fontSize = 11.sp,
                                    color = SplTextMuted
                                )
                            }
                            Text(
                                text = formatRupiahAmount(finalByName[name] ?: 0L),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = SplTextPrimary
                            )
                            if (name != SplitOwnerName) {
                                IconButton(onClick = { removePerson(name) }) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = "Remove $name", tint = SplTextMuted, modifier = Modifier.size(16.dp))
                                }
                            } else {
                                Spacer(modifier = Modifier.width(48.dp))
                            }
                        }
                    }
                }
            } else {
                SplSectionLabel("SPLIT MEMBERS (${people.size})")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    people.forEach { name ->
                        val isActive = name == activeMember
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(if (isActive) SplHostGreen else Mk.surface)
                                .border(1.dp, if (isActive) SplHostGreen else SplBorder, RoundedCornerShape(9999.dp))
                                .clickable { activeMember = name }
                                .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SplAvatar(name = name, size = 26)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (name == SplitOwnerName) "Me" else name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) Color.White else SplTextPrimary
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(BorderStroke(1.5.dp, Mk.dashed), CircleShape)
                            .clickable { isAddingFriend = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add friend", tint = SplGreenDark, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = "Tap an item to assign it to ${if (activeMember == SplitOwnerName) "me" else activeMember}.",
                    fontSize = 12.sp,
                    color = SplTextMuted
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Receipt Items (${items.size} Items)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = SplTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "+ Add Item",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SplGreenDark,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { isAddingItem = true }
                            .padding(4.dp)
                    )
                }

                if (items.isEmpty()) {
                    Text(
                        text = "No items yet. Add each item from the receipt.",
                        fontSize = 13.sp,
                        color = SplTextMuted
                    )
                }

                items.forEach { item ->
                    val assigned = people.filter { it in item.assignees }
                    val isUnassigned = assigned.isEmpty()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isUnassigned) SplAmberSoft else Mk.surface)
                            .border(
                                BorderStroke(if (isUnassigned) 1.5.dp else 1.dp, if (isUnassigned) SplAmber else SplBorder),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { toggleAssignee(item.id, activeMember) }
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isUnassigned) Mk.surface else SplGreenSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                                    contentDescription = null,
                                    tint = if (isUnassigned) SplAmberText else SplGreenDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SplTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.quantity}× @ ${formatRupiahAmount(item.price)}",
                                    fontSize = 12.sp,
                                    color = SplTextMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatRupiahAmount(item.total),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SplTextPrimary
                                )
                                if (assigned.size > 1) {
                                    Text(
                                        text = "${formatRupiahAmount((item.total + assigned.size - 1) / assigned.size)} / person",
                                        fontSize = 11.sp,
                                        color = SplGreenDark
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        if (isUnassigned) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Not assigned yet",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SplAmberText,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "+ Assign",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9999.dp))
                                        .background(SplAmber)
                                        .clickable { toggleAssignee(item.id, activeMember) }
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "Assigned:", fontSize = 12.sp, color = SplTextMuted)
                                Spacer(modifier = Modifier.width(6.dp))
                                FlowRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    assigned.forEach { name ->
                                        Text(
                                            text = if (name == SplitOwnerName) "Me" else name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(9999.dp))
                                                .background(splAvatarColor(name))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Edit",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SplGreenDark,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { editingItemId = item.id }
                                        .padding(4.dp)
                                )
                            }
                        }
                    }
                }

                SplCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Summary per Person",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SplTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (taxValue + serviceValue > 0) {
                            Text(
                                text = "Incl. Tax & Service",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SplGreenDark,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9999.dp))
                                    .background(SplGreenSoft)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    people.forEach { name ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SplAvatar(name = name, size = 30)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (name == SplitOwnerName) "Me" else name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SplTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatRupiahAmount(finalByName[name] ?: 0L),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = SplTextPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 1.dp, color = Mk.divider)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Grand Total", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SplTextPrimary, modifier = Modifier.weight(1f))
                        Text(text = formatRupiahAmount(grandTotal), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = SplGreenDark)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, SplBorder, RoundedCornerShape(12.dp))
                    .clickable(enabled = grandTotal > 0) { splCopy(context, shareText) }
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = Icons.Outlined.ContentCopy, contentDescription = null, tint = SplTextSecondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Copy Details to Clipboard", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SplTextSecondary)
            }
            Text(
                text = "You pay the whole bill first. Friends' shares go back to your $category budget when you mark them as paid.",
                fontSize = 12.sp,
                color = SplTextMuted
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp)
                .background(Mk.surface)
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Total ${formatRupiahAmount(grandTotal)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SplTextPrimary, modifier = Modifier.weight(1f))
                Text(
                    text = when {
                        unassignedItems > 0 -> "$unassignedItems item(s) not assigned"
                        friendsIncluded == 0 -> "Add a friend to split"
                        else -> "$friendsIncluded friend(s) will pay you back"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canSave) SplGreenDark else SplAmberText
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isByItem) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .border(1.dp, SplBorder, CircleShape)
                            .clickable(enabled = grandTotal > 0) { splShare(context, shareText, preferWhatsApp = false) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Outlined.Share, contentDescription = "Share", tint = SplTextSecondary)
                    }
                } else {
                    SplOutlinedButton(label = "Add Friend", icon = Icons.Outlined.PersonAdd, onClick = { isAddingFriend = true })
                }
                Spacer(modifier = Modifier.width(10.dp))
                SplPrimaryButton(
                    label = when {
                        uiState.isSaving -> "Saving..."
                        isByItem -> "Save & Send Bill"
                        else -> "Save & Send via WhatsApp"
                    },
                    enabled = canSave,
                    onClick = { save() },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (isAddingFriend) {
        SplNameDialog(
            title = "Add Friend",
            initial = "",
            confirmLabel = "Add",
            onDismiss = { isAddingFriend = false },
            onConfirm = { name ->
                if (addPerson(name)) {
                    isAddingFriend = false
                    if (isByItem) activeMember = name.trim().take(100)
                }
            }
        )
    }

    nameDialog?.let { current ->
        SplNameDialog(
            title = "Rename Friend",
            initial = current,
            confirmLabel = "Save",
            onDismiss = { nameDialog = null },
            onConfirm = { name ->
                renamePerson(current, name)
                nameDialog = null
            }
        )
    }

    if (isAddingItem) {
        SplItemDialog(
            title = "Add Item",
            initialName = "",
            initialPrice = 0L,
            initialQuantity = 1,
            onDismiss = { isAddingItem = false },
            onDelete = null,
            onConfirm = { name, price, quantity ->
                items.add(SplItemState(nextItemId, name, price, quantity, setOf(activeMember)))
                nextItemId += 1
                isAddingItem = false
            }
        )
    }

    editingItemId?.let { id ->
        val item = items.firstOrNull { it.id == id }
        if (item == null) {
            editingItemId = null
        } else {
            SplItemDialog(
                title = "Edit Item",
                initialName = item.name,
                initialPrice = item.price,
                initialQuantity = item.quantity,
                onDismiss = { editingItemId = null },
                onDelete = {
                    items.removeAll { it.id == id }
                    editingItemId = null
                },
                onConfirm = { name, price, quantity ->
                    val index = items.indexOfFirst { it.id == id }
                    if (index >= 0) items[index] = SplItemState(id, name, price, quantity, items[index].assignees)
                    editingItemId = null
                }
            )
        }
    }
}

@Composable
private fun SplStepButton(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (enabled) Mk.surface else Color.Transparent)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = if (enabled) SplGreenDark else SplTextMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SplMoneyInput(label: String, value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(digitsOnly(it)) },
        label = { Text(label) },
        prefix = { Text("Rp ") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = splFieldColors(),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    )
}

@Composable
private fun SplNameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Mk.surface,
        title = { Text(title, fontWeight = FontWeight.Bold, color = SplTextPrimary) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(100) },
                label = { Text("Friend's name") },
                singleLine = true,
                colors = splFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text(confirmLabel, fontWeight = FontWeight.Bold, color = SplGreenDark)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SplTextMuted)
            }
        }
    )
}

@Composable
private fun SplItemDialog(
    title: String,
    initialName: String,
    initialPrice: Long,
    initialQuantity: Int,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onConfirm: (String, Long, Int) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var price by remember { mutableStateOf(if (initialPrice > 0) initialPrice.toString() else "") }
    var quantity by remember { mutableStateOf(initialQuantity.toString()) }
    val priceValue = price.toLongOrNull() ?: 0L
    val quantityValue = (quantity.toIntOrNull() ?: 1).coerceIn(1, 99)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Mk.surface,
        title = { Text(title, fontWeight = FontWeight.Bold, color = SplTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100) },
                    label = { Text("Item name") },
                    singleLine = true,
                    colors = splFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SplMoneyInput(label = "Price", value = price, onValueChange = { price = it }, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = digitsOnly(it, 2) },
                        label = { Text("Qty") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = splFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.width(80.dp)
                    )
                }
                if (onDelete != null) {
                    Text(
                        text = "Remove this item",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SplRed,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onDelete() }
                            .padding(4.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim(), priceValue, quantityValue) },
                enabled = name.isNotBlank() && priceValue > 0
            ) {
                Text("Save", fontWeight = FontWeight.Bold, color = SplGreenDark)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SplTextMuted)
            }
        }
    )
}
