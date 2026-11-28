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
    const val MAX_RAW_LENGTH = 40

    /**
     * Làm sạch chữ người dùng vừa gõ / dán thành chuỗi thô. Dấu chấm được hiểu là dấu thập phân (dấu nghìn đã tự chèn,
     * người dùng không cần gõ; vài bàn phím số chỉ có dấu chấm) — trừ khi chuỗi dán vào có từ hai dấu chấm
     * "1.234.567" hoặc có cả chấm lẫn phẩy kiểu Việt "1.234,5" (khi đó dấu chấm là dấu nghìn).
     */
    /**
     * Làm sạch chữ thành chuỗi thô; null nếu dài quá [MAX_RAW_LENGTH] (ô nhập giữ giá trị cũ thay vì cắt bớt).
     *  - Gõ phím ([pasted] = false): dấu chấm = dấu thập phân (dấu nghìn đã tự chèn); chỉ giữ dấu phẩy đầu tiên.
     *  - Dán ([pasted] = true): đoán theo dạng số: "50.000" / "1.234.567" / "1.234,5" kiểu Việt, "1,234,567" /
     *    "26,030.00" kiểu Anh, "1,23 × 10⁻⁷" hay "1e5" dạng khoa học (cả kết quả copy từ chính app).
     */
    fun sanitizeOrNull(input: String, allowNegative: Boolean = false, allowDecimal: Boolean = true, pasted: Boolean = false): String? {
        var text = input.trim().replace('\u2212', '-').filterNot { it.isWhitespace() || it == '₫' || it == 'đ' }
        if (pasted) {
            scientific(text)?.let { v -> return toRaw(v)?.let { sanitizeOrNull(it, allowNegative, allowDecimal) } }
            if (looksScientific(text)) return null   // dạng khoa học không đọc được: bỏ qua, không đoán bừa
            val commas = text.count { it == ',' }
            val dots = text.count { it == '.' }
            text = when {
                commas > 0 && dots > 0 -> if (text.lastIndexOf('.') > text.lastIndexOf(',')) text.replace(",", "").replace('.', ',') else text.replace(".", "")
                dots > 1 -> text.replace(".", "")                                      // 1.234.567
                dots == 1 && PASTED_GROUPED.matches(text) -> text.replace(".", "")     // 50.000 (không nhận 0.125)
                commas > 1 && groupedBy(text, ',') -> text.replace(",", "")            // 1,234,567
                else -> text.replace('.', ',')
            }
            // Ô số nguyên (tháng, năm, ngày) mà dán "2,5": bỏ qua, không biến thành 25.
            if (!allowDecimal && text.substringAfter(',', "").any { it in '1'..'9' }) return null
        } else {
            text = text.replace('.', ',')
        }
        val out = StringBuilder()
        var seenComma = false
        for ((i, c) in text.withIndex()) {
            when {
                c.isDigit() -> out.append(c)
                c == ',' && allowDecimal && !seenComma -> { seenComma = true; out.append(if (out.isEmpty() || out.toString() == "-") "0," else ",") }
                c == '-' && allowNegative && i == 0 -> out.append('-')
            }
        }
        // Bỏ số 0 thừa ở đầu ("007" -> "7", nhưng giữ "0,5").
        val s = out.toString()
        val neg = s.startsWith("-")
        var body = if (neg) s.substring(1) else s
        while (body.length > 1 && body[0] == '0' && body[1].isDigit()) body = body.substring(1)
        val result = (if (neg) "-" else "") + body
        return if (result.length > MAX_RAW_LENGTH) null else result
    }

    private val PASTED_GROUPED = Regex("-?[1-9]\\d{0,2}\\.\\d{3}")
    private val SUPER_DIGITS = mapOf('⁰' to '0', '¹' to '1', '²' to '2', '³' to '3', '⁴' to '4', '⁵' to '5', '⁶' to '6', '⁷' to '7', '⁸' to '8', '⁹' to '9', '⁻' to '-')
    private val SCI_TIMES = Regex("(-?[\\d.,]+)[×x*]10\\^?([-⁻]?[\\d⁰¹²³⁴⁵⁶⁷⁸⁹]+)")
    private val SCI_E = Regex("(-?[\\d.,]+)[eE]([-+]?\\d{1,4})")

    private fun looksScientific(t: String) = t.contains('×') || t.any { it in SUPER_DIGITS } || Regex("\\d[eE][-+]?\\d").containsMatchIn(t)

    /** "1,23×10⁻⁷" / "1.5e3" -> số; null nếu không phải dạng khoa học. Phần định trị theo kiểu Việt (dấu phẩy thập phân). */
    private fun scientific(t: String): BigDecimal? {
        val m = SCI_TIMES.matchEntire(t) ?: SCI_E.matchEntire(t) ?: return null
        val mantissa = m.groupValues[1].let { if (it.contains(',')) it.replace(".", "").replace(',', '.') else it }
        val exp = m.groupValues[2].map { SUPER_DIGITS[it] ?: it }.joinToString("").removePrefix("+").toIntOrNull() ?: return null
        if (exp !in -60..60) return null
        return mantissa.toBigDecimalOrNull()?.scaleByPowerOfTen(exp)
    }

    /** "1,234,567": mọi nhóm sau dấu phân cách đều đúng 3 chữ số. */
    private fun groupedBy(text: String, sep: Char): Boolean {
        val parts = text.trimStart('-').split(sep)
        return parts.size > 1 && parts[0].isNotEmpty() && parts[0].length <= 3 && parts.drop(1).all { it.length == 3 && it.all(Char::isDigit) }
    }

    /**
     * Một lần sửa trong ô nhập số: [oldText] -> [newText] (con trỏ [newCursor]). Trả về (chuỗi thô, con trỏ) hoặc null =
     * bỏ qua phím này. Chèn hơn 1 ký tự (kể cả chọn hết rồi dán) = dán. Gõ dấu thập phân khi đã có dấu phẩy = bỏ qua
     * (không dời dấu phẩy). Con trỏ giữ khoảng cách tới cuối chữ như trước khi làm sạch.
     */
    fun edit(
        oldText: String,
        newText: String,
        newCursor: Int,
        allowNegative: Boolean,
        allowDecimal: Boolean,
        maxLength: Int = MAX_RAW_LENGTH,
        /** Vùng đang chọn trước khi sửa (chọn hết rồi dán: chữ dán vào = từ đầu vùng chọn tới con trỏ mới). */
        oldSelection: IntRange? = null,
    ): Pair<String, Int>? {
        val inserted = if (oldSelection != null && !oldSelection.isEmpty() && oldSelection.first in 0..newCursor && newCursor <= newText.length) {
            newText.substring(oldSelection.first, newCursor)
        } else {
            var prefix = 0
            while (prefix < oldText.length && prefix < newText.length && oldText[prefix] == newText[prefix]) prefix++
            var suffix = 0
            while (suffix < oldText.length - prefix && suffix < newText.length - prefix &&
                oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]) suffix++
            newText.substring(prefix, newText.length - suffix)
        }
        val pasted = inserted.length > 1
        if (!pasted && (inserted == "." || inserted == ",") && oldText.contains(',')) return null
        val s = sanitizeOrNull(newText, allowNegative, allowDecimal, pasted) ?: return null
        if (s.trimStart('-').length > maxLength) return null
        val fromEnd = (newText.length - newCursor).coerceAtLeast(0)
        return s to (s.length - fromEnd).coerceIn(0, s.length)
    }

    /** Số nguyên trong khoảng [range]; null nếu trống, có phần lẻ, hoặc ngoài khoảng (không bao giờ cắt bit âm thầm). */
    fun parseIntIn(raw: String, range: IntRange): Int? {
        val v = parse(raw) ?: return null
        if (v.signum() != 0 && v.stripTrailingZeros().scale() > 0) return null
        if (v < java.math.BigDecimal(range.first) || v > java.math.BigDecimal(range.last)) return null
        return v.toInt()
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

    /**
     * Chuỗi thô của một số (để đưa kết quả vào ô nhập khi đảo chiều). null nếu quá dài cho ô nhập (số cực lớn / cực nhỏ):
     * khi đó giữ nguyên giá trị đang nhập.
     */
    fun toRaw(value: BigDecimal, significant: Int = 15): String? {
        val v = value.round(MathContext(significant, RoundingMode.HALF_UP)).stripTrailingZeros()
        if (v.precision() - v.scale() > MAX_RAW_LENGTH || v.scale() > MAX_RAW_LENGTH - 2) return null
        val s = (if (v.scale() < 0) v.setScale(0) else v).toPlainString()
        return s.replace('.', DECIMAL).takeIf { it.length <= MAX_RAW_LENGTH }
    }
}
