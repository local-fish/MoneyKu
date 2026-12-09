package com.example.moneyku.ui.theme

object DarkPalette {
    private val Overrides: Map<Long, Long> = mapOf(
        0xFAF8FFL to 0x051424L,
        0xFFFFFFL to 0x0D1C2DL,
        0xF2F3FFL to 0x1E2D3EL,
        0xEAEDFFL to 0x1E2D3EL,
        0xE2E7FFL to 0x1E2D3EL,
        0xE2E8F0L to 0x1E293BL,
        0xF1F5F9L to 0x1E293BL,
        0xF8FAFCL to 0x10202FL,
        0x131B2EL to 0xF8FAFCL,
        0x0F172AL to 0xF8FAFCL,
        0x3C4A42L to 0xCBD5E1L,
        0x6C7A71L to 0x94A3B8L,
        0x006C49L to 0x34D399L,
        0x10B981L to 0x10B981L,
        0xECFDF5L to 0x064E3BL,
        0xD1FAE5L to 0x065F46L,
        0xBA1A1AL to 0xF87171L,
        0xF59E0BL to 0xF59E0BL,
        0x006A61L to 0x2DD4BFL,
        0xFEF3C7L to 0x422006L,
        0xFFFBEBL to 0x3A2A08L
    )

    fun toArgb(red: Float, green: Float, blue: Float, alpha: Float): Long {
        val a = (alpha * 255f + 0.5f).toInt().coerceIn(0, 255).toLong()
        val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255).toLong()
        val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255).toLong()
        val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255).toLong()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun darkArgb(argb: Long): Long {
        val alpha = (argb shr 24) and 0xFF
        val rgb = argb and 0xFFFFFF
        Overrides[rgb]?.let { return (alpha shl 24) or it }
        val r = ((rgb shr 16) and 0xFF) / 255.0
        val g = ((rgb shr 8) and 0xFF) / 255.0
        val b = (rgb and 0xFF) / 255.0
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val l = (max + min) / 2.0
        val d = max - min
        val s = if (d == 0.0) 0.0 else d / (1.0 - kotlin.math.abs(2.0 * l - 1.0))
        val h = when {
            d == 0.0 -> 0.0
            max == r -> 60.0 * (((g - b) / d) % 6.0)
            max == g -> 60.0 * (((b - r) / d) + 2.0)
            else -> 60.0 * (((r - g) / d) + 4.0)
        }.let { if (it < 0) it + 360.0 else it }

        val (nh, ns, nl) = when {
            l >= 0.85 && s < 0.15 -> Triple(213.0, 0.5, 0.10 + (1.0 - l) * 0.9)
            l >= 0.85 -> Triple(h, 0.45, 0.13 + (1.0 - l) * 0.9)
            s >= 0.5 && l < 0.62 -> Triple(h, s, maxOf(l, 0.62))
            l < 0.2 -> Triple(h, minOf(s, 0.2), 0.95)
            else -> Triple(h, minOf(s, 0.25), (1.0 - l).coerceIn(0.4, 0.85))
        }
        return (alpha shl 24) or hslToRgb(nh, ns, nl)
    }

    private fun hslToRgb(h: Double, s: Double, l: Double): Long {
        val c = (1.0 - kotlin.math.abs(2.0 * l - 1.0)) * s
        val x = c * (1.0 - kotlin.math.abs((h / 60.0) % 2.0 - 1.0))
        val m = l - c / 2.0
        val (r1, g1, b1) = when {
            h < 60 -> Triple(c, x, 0.0)
            h < 120 -> Triple(x, c, 0.0)
            h < 180 -> Triple(0.0, c, x)
            h < 240 -> Triple(0.0, x, c)
            h < 300 -> Triple(x, 0.0, c)
            else -> Triple(c, 0.0, x)
        }
        fun channel(v: Double): Long = ((v + m) * 255.0 + 0.5).toInt().coerceIn(0, 255).toLong()
        return (channel(r1) shl 16) or (channel(g1) shl 8) or channel(b1)
    }
}
