package com.samuelcruz.bochuyendoi.core.numbase

import java.math.BigInteger

/** Đổi số nguyên giữa các hệ cơ số 2–36 (số lớn tùy ý, có số âm). */
object NumberBase {
    const val MAX_DIGITS = 4096
    private const val DIGITS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"

    data class Base(val radix: Int, val name: String)

    val COMMON = listOf(Base(2, "Nhị phân (BIN)"), Base(8, "Bát phân (OCT)"), Base(10, "Thập phân (DEC)"), Base(16, "Thập lục phân (HEX)"))

    /** Chỉ giữ ký tự hợp lệ của hệ [radix] (bỏ khoảng trắng, tiền tố 0x / 0b / 0o), in hoa. */
    fun sanitize(input: String, radix: Int): String {
        var t = input.trim().uppercase().replace(" ", "").replace("_", "")
        val neg = t.startsWith("-")
        if (neg) t = t.substring(1)
        if (t.length > 2 && t[0] == '0' && ((radix == 16 && t[1] == 'X') || (radix == 2 && t[1] == 'B') || (radix == 8 && t[1] == 'O'))) t = t.substring(2)
        val allowed = DIGITS.take(radix)
        val body = t.filter { it in allowed }.take(MAX_DIGITS)
        return (if (neg) "-" else "") + body
    }

    fun parse(text: String, radix: Int): BigInteger? {
        val t = sanitize(text, radix)
        if (t.isEmpty() || t == "-") return null
        return try {
            BigInteger(t, radix)
        } catch (e: NumberFormatException) {
            null
        }
    }

    fun format(value: BigInteger, radix: Int): String = value.toString(radix).uppercase()

    /** Nhóm chữ số cho dễ đọc: nhị phân / hex theo 4, thập phân theo 3 (dấu chấm), còn lại không nhóm. */
    fun grouped(value: BigInteger, radix: Int): String {
        val s = format(value, radix)
        val neg = s.startsWith("-")
        val body = if (neg) s.substring(1) else s
        val size = when (radix) { 2, 16 -> 4; 10 -> 3; 8 -> 3; else -> 0 }
        if (size == 0 || body.length <= size) return s
        val sep = if (radix == 10) "." else " "
        val first = body.length % size
        val parts = buildList {
            if (first > 0) add(body.substring(0, first))
            var i = first
            while (i < body.length) { add(body.substring(i, i + size)); i += size }
        }
        return (if (neg) "-" else "") + parts.joinToString(sep)
    }
}
