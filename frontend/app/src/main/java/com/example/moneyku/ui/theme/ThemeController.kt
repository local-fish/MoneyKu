package com.example.moneyku.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import java.util.concurrent.ConcurrentHashMap

enum class ThemeMode(val label: String, val description: String) {
    SYSTEM("Follow System", "Match your phone setting"),
    LIGHT("Light", "Luminous Emerald (Light Mode)"),
    DARK("Dark", "Obsidian Emerald (Dark Mode)")
}

object ThemeController {
    private const val PrefsName = "moneyku_settings"
    private const val ModeKey = "theme_mode"

    var mode by mutableStateOf(ThemeMode.SYSTEM)
        private set

    var systemDark by mutableStateOf(false)

    val isDark: Boolean
        get() = when (mode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }

    fun load(context: Context) {
        val saved = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).getString(ModeKey, null)
        mode = ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.SYSTEM
    }

    fun update(context: Context, newMode: ThemeMode) {
        mode = newMode
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).edit().putString(ModeKey, newMode.name).apply()
    }
}

private val DarkCache = ConcurrentHashMap<Long, Color>()

fun Color.dm(): Color {
    if (!ThemeController.isDark) return this
    val argb = DarkPalette.toArgb(red, green, blue, alpha)
    return DarkCache.getOrPut(argb) { Color(DarkPalette.darkArgb(argb).toInt()) }
}

fun heroGradient(): List<Color> =
    if (ThemeController.isDark) listOf(Color(0xFF064E3B), Color(0xFF0B6B52)) else listOf(Color(0xFF006C49), Color(0xFF10B981))

object Mk {
    val background: Color get() = Color(0xFFFAF8FF).dm()
    val surface: Color get() = Color.White.dm()
    val tint: Color get() = Color(0xFFF2F3FF).dm()
    val toggleTrack: Color get() = Color(0xFFEAEDFF).dm()
    val border: Color get() = Color(0xFFE2E8F0).dm()
    val divider: Color get() = Color(0xFFF1F5F9).dm()
    val textPrimary: Color get() = Color(0xFF131B2E).dm()
    val textSecondary: Color get() = Color(0xFF3C4A42).dm()
    val textMuted: Color get() = Color(0xFF6C7A71).dm()
    val green: Color get() = Color(0xFF10B981).dm()
    val greenDark: Color get() = Color(0xFF006C49).dm()
    val greenSoft: Color get() = Color(0xFFECFDF5).dm()
    val teal: Color get() = Color(0xFF006A61).dm()
    val red: Color get() = Color(0xFFBA1A1A).dm()
    val redSoft: Color get() = Color(0xFFFEF2F2).dm()
    val amber: Color get() = Color(0xFFF59E0B).dm()
    val amberText: Color get() = Color(0xFFB45309).dm()
    val amberSoft: Color get() = Color(0xFFFEF3C7).dm()
    val indigo: Color get() = Color(0xFF4F46E5).dm()
    val indigoSoft: Color get() = Color(0xFFEEF2FF).dm()
    val dashed: Color get() = Color(0xFFBBCABF).dm()
}
