package com.samuelcruz.bochuyendoi.core.num

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Số viết theo kiểu Việt Nam: dấu chấm phân cách hàng nghìn, dấu phẩy thập phân (1.234.567,89).
 *
 * Ô nhập giữ chuỗi "thô": chỉ chữ số, tối đa một dấu phẩy, có thể có dấu trừ ở đầu. Dấu chấm nghìn chỉ là lớp hiển
 * thị ([group]), nên con trỏ / xóa / sửa giữa chừng không bao giờ lệch.
 */
object VnNumber {
    const val DECIMAL = ','
    const val GROUP = '.'
    val MATH: MathContext = MathContext(34, RoundingMode.HALF_EVEN)
    private const val MAX_RAW_LENGTH = 40

    /**
     * Làm sạch chữ người dùng vừa gõ / dán thành chuỗi thô. Dấu chấm được hiểu là dấu thập phân (dấu nghìn đã tự chèn,
     * người dùng không cần gõ; vài bàn phím số chỉ có dấu chấm) — trừ khi chuỗi dán vào có từ hai dấu chấm
     * "1.234.567" hoặc có cả chấm lẫn phẩy kiểu Việt "1.234,5" (khi đó dấu chấm là dấu nghìn).
     */
    fun sanitize(input: String, allowNegative: Boolean = false, allowDecimal: Boolean = true): String {
        var text = input.trim().replace(" ", "").replace(" ", "")
        val hasComma = text.contains(',')
        val dots = text.count { it == '.' }
        text = when {
            hasComma && dots > 0 -> text.replace(".", "")                         // 1.234,5
            !hasComma && dots > 1 -> text.replace(".", "")                        // 1.234.567
            else -> text.replace('.', ',')                                         // gõ "." = dấu thập phân
        }
        val out = StringBuilder()
        var seenComma = false
        for ((i, c) in text.withIndex()) {
            when {
                c.isDigit() -> out.append(c)
                c == ',' && allowDecimal && !seenComma -> { seenComma = true; out.append(if (out.isEmpty() || out.toString() == "-") "0," else ",") }
                c == '-' && allowNegative && i == 0 -> out.append('-')
            }
            if (out.length >= MAX_RAW_LENGTH) break
        }
        // Bỏ số 0 thừa ở đầu ("007" -> "7", nhưng giữ "0,5").
        val s = out.toString()
        val neg = s.startsWith("-")
        var body = if (neg) s.substring(1) else s
        while (body.length > 1 && body[0] == '0' && body[1].isDigit()) body = body.substring(1)
        return (if (neg) "-" else "") + body
    }

    /** Chuỗi thô -> số; null nếu trống / chỉ có dấu trừ. */
    fun parse(raw: String): BigDecimal? {
        val t = raw.trim().replace(".", "").replace(',', '.')
        if (t.isEmpty() || t == "-" || t == "." || t == "-.") return null
        return try {
            BigDecimal(if (t.endsWith(".")) t.dropLast(1) else t)
        } catch (e: NumberFormatException) {
            null
        }
    }

    /** Chèn dấu chấm nghìn vào chuỗi thô (để hiển thị trong ô nhập). */
    fun group(raw: String): String {
        val neg = raw.startsWith("-")
        val body = if (neg) raw.substring(1) else raw
        val intPart = body.substringBefore(DECIMAL)
        val rest = if (body.contains(DECIMAL)) DECIMAL + body.substringAfter(DECIMAL) else ""
        return (if (neg) "-" else "") + groupDigits(intPart) + rest
    }

    private fun groupDigits(digits: String): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder()
        val first = digits.length % 3
        if (first > 0) sb.append(digits, 0, first)
        var i = first
        while (i < digits.length) {
            if (sb.isNotEmpty()) sb.append(GROUP)
            sb.append(digits, i, i + 3)
            i += 3
        }
        return sb.toString()
    }

    /** Vị trí trong chuỗi đã chèn dấu chấm ứng với vị trí [rawOffset] trong chuỗi thô (cho con trỏ). */
    fun rawToGrouped(raw: String, rawOffset: Int): Int {
        val grouped = group(raw)
        var r = 0
        var g = 0
        while (r < rawOffset && g < grouped.length) {
            if (grouped[g] == GROUP && (r >= raw.length || raw[r] != GROUP)) { g++; continue }
            r++; g++
        }
        // Con trỏ ngay sau một nhóm: đứng sau chữ số, không nhảy qua dấu chấm kế tiếp.
        return g
    }

    fun groupedToRaw(raw: String, groupedOffset: Int): Int {
        val grouped = group(raw)
        var r = 0
        for (g in 0 until minOf(groupedOffset, grouped.length)) {
            if (grouped[g] != GROUP) r++
        }
        return minOf(r, raw.length)
    }

    // ------------------------------------------------------------------ hiển thị kết quả

    private val SUPERSCRIPT = mapOf('0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴', '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹', '-' to '⁻')
    private val SCI_HIGH = BigDecimal("1e15")
    private val SCI_LOW = BigDecimal("1e-6")

    /**
     * Kết quả đổi đơn vị: tối đa [significant] chữ số có nghĩa, bỏ số 0 thừa; rất lớn / rất nhỏ thì viết dạng
     * "1,234 × 10⁻⁹".
     */
    fun format(value: BigDecimal, significant: Int = 12): String {
        if (value.signum() == 0) return "0"
        val abs = value.abs()
        val rounded = value.round(MathContext(significant, RoundingMode.HALF_UP)).stripTrailingZeros()
        if (abs >= SCI_HIGH || abs < SCI_LOW) {
            val exponent = rounded.precision() - rounded.scale() - 1
            val mantissa = rounded.movePointLeft(exponent).stripTrailingZeros()
            return plain(mantissa) + " × 10" + exponent.toString().map { SUPERSCRIPT[it] ?: it }.joinToString("")
        }
        return plain(rounded)
    }

    /** Số tiền: [decimals] chữ số thập phân cố định (VND: 0), làm tròn nửa lên. */
    fun money(value: BigDecimal, decimals: Int = 0): String {
        val v = value.setScale(decimals, RoundingMode.HALF_UP)
        return plain(v, keepScale = true)
    }

    /** Số thường, giữ đúng các chữ số đang có (không ký hiệu khoa học), có dấu chấm nghìn. */
    fun plain(value: BigDecimal, keepScale: Boolean = false): String {
        val v = if (keepScale) value else value.stripTrailingZeros()
        val text = (if (v.scale() < 0) v.setScale(0) else v).toPlainString()
        val neg = text.startsWith("-")
        val body = if (neg) text.substring(1) else text
        val intPart = body.substringBefore('.')
        val frac = body.substringAfter('.', "")
        return (if (neg) "-" else "") + groupDigits(intPart) + (if (frac.isNotEmpty()) "$DECIMAL$frac" else "")
    }

    /** Chuỗi thô của một số (để đưa kết quả vào ô nhập khi bấm "dùng giá trị này"). */
    fun toRaw(value: BigDecimal, significant: Int = 15): String {
        val v = value.round(MathContext(significant, RoundingMode.HALF_UP)).stripTrailingZeros()
        val s = (if (v.scale() < 0) v.setScale(0) else v).toPlainString()
        return s.replace('.', DECIMAL)
    }
}
