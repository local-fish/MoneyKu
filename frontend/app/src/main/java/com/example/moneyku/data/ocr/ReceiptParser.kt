package com.example.moneyku.data.ocr

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.math.abs

data class OcrLine(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val centerY: Int
        get() = (top + bottom) / 2

    val height: Int
        get() = (bottom - top).coerceAtLeast(1)
}

data class ParsedItem(
    val name: String,
    val quantity: Int,
    val unitPrice: Long,
    val isUncertain: Boolean
) {
    val total: Long
        get() = unitPrice * quantity
}

data class ParsedReceipt(
    val merchant: String?,
    val date: LocalDate?,
    val items: List<ParsedItem>,
    val tax: Long,
    val service: Long,
    val total: Long?
) {
    val subtotal: Long
        get() = items.sumOf { it.total }
}

object ReceiptParser {
    private val PriceToken = Regex("""(?<![\d.,])(?:rp\.?\s*)?(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{2})?|\d{3,9}(?:[.,]\d{2})?)(?![\d.,])""", RegexOption.IGNORE_CASE)
    private val QuantityPrefix = Regex("""^\s*(\d{1,2})\s*(?:x|X|@|pcs|PCS)\s*""")
    private val QuantityInline = Regex("""(?<![\d.,])(\d{1,2})\s*[xX@]\s*""")
    private val QuantityStandalone = Regex("""(?<![\d.,])(\d{1,2})(?![\d.,])""")
    private val DatePatterns = listOf(
        Regex("""(\d{1,2})[/.-](\d{1,2})[/.-](\d{4})""") to "d-M-yyyy",
        Regex("""(\d{4})[/.-](\d{1,2})[/.-](\d{1,2})""") to "yyyy-M-d",
        Regex("""(\d{1,2})[/.-](\d{1,2})[/.-](\d{2})(?!\d)""") to "d-M-yy"
    )
    private val TotalWords = listOf("grand total", "total", "jumlah", "amount due", "tagihan")
    private val SubtotalWords = listOf("subtotal", "sub total", "sub-total")
    private val TaxWords = listOf("ppn", "pajak", "tax", "vat", "pb1", "pbi")
    private val ServiceWords = listOf("service", "servis", "svc", "layanan")
    private val SkipWords = listOf(
        "cash", "tunai", "change", "kembali", "debit", "credit", "kredit", "kartu", "card", "qris", "ovo", "gopay",
        "dana", "shopeepay", "diskon", "discount", "disc", "telp", "tel.", "phone", "npwp", "kasir", "cashier",
        "member", "poin", "point", "bayar", "payment", "terima kasih", "thank", "struk", "receipt", "invoice",
        "no.", "nomor", "order", "table", "meja", "jam", "time", "tanggal", "date", "item", "qty", "kembalian",
        "rounding", "pembulatan", "www", "http", ".com", "wifi", "password", "tax invoice", "dpp"
    )

    fun parse(lines: List<OcrLine>): ParsedReceipt {
        val rows = groupRows(lines)
        val texts = rows.map { row -> row.joinToString(" ") { it.text.trim() }.replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotBlank() }
        return parseRows(texts)
    }

    fun parseText(text: String): ParsedReceipt =
        parseRows(text.lines().map { it.trim() }.filter { it.isNotBlank() })

    fun groupRows(lines: List<OcrLine>): List<List<OcrLine>> {
        val sorted = lines.filter { it.text.isNotBlank() }.sortedBy { it.centerY }
        val rows = mutableListOf<MutableList<OcrLine>>()
        sorted.forEach { line ->
            val row = rows.lastOrNull()
            if (row != null) {
                val anchor = row.first()
                val tolerance = minOf(anchor.height, line.height) * 0.6
                if (abs(anchor.centerY - line.centerY) <= tolerance) {
                    row.add(line)
                    return@forEach
                }
            }
            rows.add(mutableListOf(line))
        }
        return rows.map { row -> row.sortedBy { it.left } }
    }

    fun parseAmount(raw: String): Long? {
        var value = raw.lowercase().replace("rp", "").replace(" ", "").trim('.', ',', ' ')
        if (value.isEmpty()) return null
        Regex("""[.,]\d{2}$""").find(value)?.let { decimal ->
            if (decimal.range.first > 0) value = value.substring(0, decimal.range.first)
        }
        val digits = value.filter { it.isDigit() }
        if (digits.isEmpty() || digits.length > 10) return null
        return digits.toLongOrNull()
    }

    private fun prices(text: String): List<Pair<IntRange, Long>> =
        PriceToken.findAll(text).mapNotNull { match ->
            val amount = parseAmount(match.groupValues[1]) ?: return@mapNotNull null
            if (amount < 100) null else match.range to amount
        }.toList()

    private fun hasWord(text: String, words: List<String>): Boolean {
        val lower = text.lowercase()
        return words.any { word ->
            if (word.any { !it.isLetter() && it != ' ' }) lower.contains(word)
            else Regex("""(?<![a-z])${Regex.escape(word)}(?![a-z])""").containsMatchIn(lower)
        }
    }

    private fun letters(text: String): Int = text.count { it.isLetter() }

    private fun cleanName(text: String): String =
        text.replace(PriceToken, " ")
            .replace(QuantityPrefix, " ")
            .replace(Regex("""(?<![\d.,])\d{1,2}\s*[xX@]\s*"""), " ")
            .replace(Regex("""\brp\.?\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""[^\p{L}\p{N}&'()/+\-. ]"""), " ")
            .replace(Regex("\\s+"), " ")
            .trim(' ', '-', '.', ':')

    private fun parseDate(texts: List<String>): LocalDate? {
        texts.forEach { text ->
            DatePatterns.forEach { (regex, pattern) ->
                regex.find(text)?.let { match ->
                    val normalized = match.groupValues.drop(1).joinToString("-")
                    try {
                        val date = LocalDate.parse(normalized, DateTimeFormatter.ofPattern(pattern))
                        if (date.year in 2000..2100) return date
                    } catch (e: DateTimeParseException) {
                        Unit
                    }
                }
            }
        }
        return null
    }

    private fun parseRows(texts: List<String>): ParsedReceipt {
        val merchant = texts.take(5).firstOrNull { text ->
            letters(text) >= 3 && prices(text).isEmpty() && !hasWord(text, SkipWords) &&
                letters(text) >= text.count { it.isDigit() } * 2
        }?.let { cleanName(it) }?.takeIf { it.length >= 3 }?.take(60)

        val items = mutableListOf<ParsedItem>()
        var tax = 0L
        var service = 0L
        var total: Long? = null
        var pendingName: String? = null
        var reachedTotals = false

        texts.forEachIndexed { index, text ->
            val found = prices(text)
            val isSubtotal = hasWord(text, SubtotalWords)
            val isTax = hasWord(text, TaxWords)
            val isService = hasWord(text, ServiceWords)
            val isTotal = !isSubtotal && hasWord(text, TotalWords)

            when {
                isSubtotal -> {
                    reachedTotals = true
                    pendingName = null
                }
                isTax -> {
                    found.lastOrNull()?.let { tax = it.second }
                    pendingName = null
                }
                isService -> {
                    found.lastOrNull()?.let { service = it.second }
                    pendingName = null
                }
                isTotal -> {
                    reachedTotals = true
                    if (total == null) total = found.lastOrNull()?.second
                    pendingName = null
                }
                reachedTotals || hasWord(text, SkipWords) || (merchant != null && index < 5 && cleanName(text) == merchant) -> {
                    pendingName = null
                }
                found.isEmpty() -> {
                    pendingName = if (letters(text) >= 2) cleanName(text).takeIf { it.isNotBlank() } else null
                }
                else -> {
                    val lineTotal = found.last().second
                    val explicit = QuantityPrefix.find(text) ?: QuantityInline.find(text)
                    val standalone = if (explicit == null && found.size >= 2) {
                        QuantityStandalone.findAll(text.substring(0, found[found.size - 2].first.first))
                            .lastOrNull { match ->
                                val count = match.groupValues[1].toLong()
                                count > 1 && count * found[found.size - 2].second == lineTotal
                            }
                    } else {
                        null
                    }
                    val nameSource = if (standalone != null) text.removeRange(standalone.range) else text
                    val name = cleanName(nameSource).takeIf { letters(it) >= 2 } ?: pendingName
                    if (name != null) {
                        val quantity = (explicit ?: standalone)
                            ?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 99) ?: 1
                        val unit = when {
                            quantity > 1 && found.size >= 2 && found[found.size - 2].second * quantity == lineTotal -> found[found.size - 2].second
                            quantity > 1 && lineTotal % quantity == 0L -> lineTotal / quantity
                            else -> lineTotal
                        }
                        val finalQuantity = if (quantity > 1 && unit * quantity == lineTotal) quantity else 1
                        val finalUnit = if (finalQuantity == 1) lineTotal else unit
                        val uncertain = letters(name) < 3 || name.length > 40 || cleanName(nameSource).isBlank()
                        items.add(ParsedItem(name.take(60), finalQuantity, finalUnit, uncertain))
                    }
                    pendingName = null
                }
            }
        }

        val subtotal = items.sumOf { it.total }
        val checkedTotal = total
        val flagged = if (checkedTotal != null && checkedTotal > 0 && subtotal + tax + service != checkedTotal && subtotal != checkedTotal) {
            items.map { if (it.total == items.maxOf { item -> item.total }) it.copy(isUncertain = true) else it }
        } else {
            items
        }

        return ParsedReceipt(
            merchant = merchant,
            date = parseDate(texts),
            items = flagged,
            tax = tax,
            service = service,
            total = total
        )
    }
}
