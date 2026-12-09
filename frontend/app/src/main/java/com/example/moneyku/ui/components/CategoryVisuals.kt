package com.example.moneyku.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.moneyku.data.model.EntryKind
import com.example.moneyku.data.model.LedgerEntry
import com.example.moneyku.ui.theme.ThemeController
import com.example.moneyku.ui.theme.dm

data class CategoryVisual(
    val icon: ImageVector,
    val background: Color,
    val tint: Color,
    val ring: Color,
    val chart: Color,
    val chartSoft: Color
)

private val Amber = CategoryVisual(Icons.Outlined.Restaurant, Color(0xFFFFFBEB), Color(0xFFD97706), Color(0x99FDE68A), Color(0xFF10B981), Color(0xFFD1FAE5))
private val Rose = CategoryVisual(Icons.Outlined.DirectionsCar, Color(0xFFFFF1F2), Color(0xFFE11D48), Color(0x99FECDD3), Color(0xFFF59E0B), Color(0xFFFEF3C7))
private val Indigo = CategoryVisual(Icons.Outlined.ShoppingBag, Color(0xFFEEF2FF), Color(0xFF4F46E5), Color(0x99C7D2FE), Color(0xFF4F46E5), Color(0xFFE0E7FF))
private val Sky = CategoryVisual(Icons.AutoMirrored.Outlined.ReceiptLong, Color(0xFFF0F9FF), Color(0xFF0284C7), Color(0x99BAE6FD), Color(0xFF0EA5E9), Color(0xFFE0F2FE))
private val Pink = CategoryVisual(Icons.Outlined.Movie, Color(0xFFFDF2F8), Color(0xFFDB2777), Color(0x99FBCFE8), Color(0xFFF43F5E), Color(0xFFFFE4E6))
private val Red = CategoryVisual(Icons.Outlined.MedicalServices, Color(0xFFFEF2F2), Color(0xFFDC2626), Color(0x99FECACA), Color(0xFFDC2626), Color(0xFFFEE2E2))
private val Blue = CategoryVisual(Icons.Outlined.School, Color(0xFFEFF6FF), Color(0xFF2563EB), Color(0x99BFDBFE), Color(0xFF2563EB), Color(0xFFDBEAFE))
private val Slate = CategoryVisual(Icons.Outlined.MoreHoriz, Color(0xFFF8FAFC), Color(0xFF475569), Color(0x99CBD5E1), Color(0xFF64748B), Color(0xFFF1F5F9))
private val Green = CategoryVisual(Icons.Outlined.Payments, Color(0xFFECFDF5), Color(0xFF059669), Color(0x99A7F3D0), Color(0xFF059669), Color(0xFFD1FAE5))
private val Teal = CategoryVisual(Icons.Outlined.Work, Color(0xFFF0FDFA), Color(0xFF0D9488), Color(0x9999F6E4), Color(0xFF0D9488), Color(0xFFCCFBF1))
private val Purple = CategoryVisual(Icons.Outlined.CardGiftcard, Color(0xFFFAF5FF), Color(0xFF9333EA), Color(0x99E9D5FF), Color(0xFF9333EA), Color(0xFFF3E8FF))
private val Emerald = CategoryVisual(Icons.AutoMirrored.Outlined.TrendingUp, Color(0xFFECFDF5), Color(0xFF047857), Color(0x99A7F3D0), Color(0xFF047857), Color(0xFFD1FAE5))
private val Split = CategoryVisual(Icons.Outlined.Groups, Color(0xFFFFFBEB), Color(0xFFD97706), Color(0x99FDE68A), Color(0xFFF59E0B), Color(0xFFFEF3C7))

private val Fallbacks = listOf(
    Indigo.copy(icon = Icons.Outlined.Category),
    Teal.copy(icon = Icons.Outlined.Category),
    Pink.copy(icon = Icons.Outlined.Category),
    Sky.copy(icon = Icons.Outlined.Category),
    Purple.copy(icon = Icons.Outlined.Category)
)

fun categoryVisual(name: String): CategoryVisual = baseVisual(name).themed()

private fun CategoryVisual.themed(): CategoryVisual =
    if (ThemeController.isDark) copy(background = background.dm(), tint = tint.dm(), ring = ring.dm(), chartSoft = chartSoft.dm()) else this

private fun baseVisual(name: String): CategoryVisual = when (name.trim().lowercase()) {
    "food & drinks", "food", "drinks", "restaurant" -> Amber
    "transport", "transportation" -> Rose
    "shopping" -> Indigo
    "bills" -> Sky
    "entertainment" -> Pink
    "health" -> Red
    "education" -> Blue
    "others", "other" -> Slate
    "salary", "income" -> Green
    "freelance" -> Teal
    "gift" -> Purple
    "investment" -> Emerald
    else -> Fallbacks[Math.floorMod(name.lowercase().hashCode(), Fallbacks.size)]
}

fun entryVisual(entry: LedgerEntry): CategoryVisual = when {
    entry.kind == EntryKind.SPLIT_BILL -> Split.themed()
    entry.isIncome && baseVisual(entry.categoryName) == Slate -> Green.themed()
    else -> categoryVisual(entry.categoryName)
}

val ChartPalette = listOf(
    Color(0xFF10B981) to Color(0xFFD1FAE5),
    Color(0xFF4F46E5) to Color(0xFFE0E7FF),
    Color(0xFFF59E0B) to Color(0xFFFEF3C7),
    Color(0xFFF43F5E) to Color(0xFFFFE4E6),
    Color(0xFF0EA5E9) to Color(0xFFE0F2FE),
    Color(0xFF9333EA) to Color(0xFFF3E8FF),
    Color(0xFF64748B) to Color(0xFFF1F5F9)
)
