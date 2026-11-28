package com.samuelcruz.bochuyendoi.core.date

import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/** Một ngày âm lịch; [isLeap] = ngày trong tháng nhuận. */
data class LunarDate(val day: Int, val month: Int, val year: Int, val isLeap: Boolean = false) {
    override fun toString(): String = "$day/$month${if (isLeap) " nhuận" else ""}/$year"
}

/**
 * Âm lịch Việt Nam theo thuật toán của Hồ Ngọc Đức (https://www.informatik.uni-leipzig.de/~duc/amlich/), tính cho
 * múi giờ UTC+7 (âm lịch Việt Nam khác Trung Quốc ở vài năm, vd. Tết 1985). Chính xác khoảng 1800–2199.
 * Chuyển từ app amlich_vietnam (Dart).
 */
object LunarCalendar {
    private const val TIME_ZONE = 7.0
    val CAN = listOf("Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý")
    val CHI = listOf("Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi")

    fun jdFromDate(dd: Int, mm: Int, yy: Int): Int {
        val a = (14 - mm) / 12
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        var jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        if (jd < 2299161) jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083
        return jd
    }

    fun jdFromDate(d: LocalDate): Int = jdFromDate(d.dayOfMonth, d.monthValue, d.year)

    fun jdToDate(jd: Int): LocalDate {
        val b: Int
        val c: Int
        if (jd > 2299160) {
            val a = jd + 32044
            b = (4 * a + 3) / 146097
            c = a - (b * 146097) / 4
        } else {
            b = 0
            c = jd + 32082
        }
        val d = (4 * c + 3) / 1461
        val e = c - (1461 * d) / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = b * 100 + d - 4800 + m / 10
        return LocalDate.of(year, month, day)
    }

    private fun newMoon(k: Int): Double {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = PI / 180
        var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * dr * m)
        c1 = c1 - 0.4068 * sin(mpr * dr) + 0.0161 * sin(dr * 2 * mpr)
        c1 = c1 - 0.0004 * sin(dr * 3 * mpr)
        c1 = c1 + 0.0104 * sin(dr * 2 * f) - 0.0051 * sin(dr * (m + mpr))
        c1 = c1 - 0.0074 * sin(dr * (m - mpr)) + 0.0004 * sin(dr * (2 * f + m))
        c1 = c1 - 0.0004 * sin(dr * (2 * f - m)) - 0.0006 * sin(dr * (2 * f + mpr))
        c1 = c1 + 0.0010 * sin(dr * (2 * f - mpr)) + 0.0005 * sin(dr * (2 * mpr + m))
        val deltaT = if (t < -11) 0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        else -0.000278 + 0.000265 * t + 0.000262 * t2
        return jd1 + c1 - deltaT
    }

    private fun sunLongitude(jdn: Double): Double {
        val t = (jdn - 2451545.0) / 36525
        val t2 = t * t
        val dr = PI / 180
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl = dl + (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = (l0 + dl) * dr
        l -= PI * 2 * floor(l / (PI * 2))
        return l
    }

    private fun sunSegment(dayNumber: Int, segments: Int): Int =
        floor(sunLongitude(dayNumber - 0.5 - TIME_ZONE / 24) / PI * (segments / 2.0)).toInt()

    private fun newMoonDay(k: Int): Int = floor(newMoon(k) + 0.5 + TIME_ZONE / 24).toInt()

    private fun lunarMonth11(yy: Int): Int {
        val off = jdFromDate(31, 12, yy) - 2415021
        val k = floor(off / 29.530588853).toInt()
        var nm = newMoonDay(k)
        if (sunSegment(nm, 12) >= 9) nm = newMoonDay(k - 1)
        return nm
    }

    private fun leapMonthOffset(a11: Int): Int {
        val k = floor((a11 - 2415021.076998695) / 29.530588853 + 0.5).toInt()
        var i = 1
        var arc = sunSegment(newMoonDay(k + i), 12)
        var last: Int
        do {
            last = arc
            i++
            arc = sunSegment(newMoonDay(k + i), 12)
        } while (arc != last && i < 14)
        return i - 1
    }

    fun solarToLunar(date: LocalDate): LunarDate {
        val dayNumber = jdFromDate(date)
        // Ước lượng k có thể lệch một tháng gần ngày sóc (vd. 7/5/2054): dịch cho tới khi tháng chứa ngày đó.
        var k = floor((dayNumber - 2415021.076998695) / 29.530588853).toInt() + 1
        while (newMoonDay(k) > dayNumber) k--
        while (newMoonDay(k + 1) <= dayNumber) k++
        val monthStart = newMoonDay(k)
        var a11 = lunarMonth11(date.year)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = date.year
            a11 = lunarMonth11(date.year - 1)
        } else {
            lunarYear = date.year + 1
            b11 = lunarMonth11(date.year + 1)
        }
        val lunarDay = dayNumber - monthStart + 1
        val diff = (monthStart - a11) / 29
        var isLeap = false
        var lunarMonth = diff + 11
        if (b11 - a11 > 365) {
            val leapDiff = leapMonthOffset(a11)
            if (diff >= leapDiff) {
                lunarMonth = diff + 10
                if (diff == leapDiff) isLeap = true
            }
        }
        if (lunarMonth > 12) lunarMonth -= 12
        if (lunarMonth >= 11 && diff < 4) lunarYear -= 1
        return LunarDate(lunarDay, lunarMonth, lunarYear, isLeap)
    }

    private fun lunarMonthStart(month: Int, year: Int, isLeap: Boolean): Int? {
        val a11: Int
        val b11: Int
        if (month < 11) {
            a11 = lunarMonth11(year - 1)
            b11 = lunarMonth11(year)
        } else {
            a11 = lunarMonth11(year)
            b11 = lunarMonth11(year + 1)
        }
        val k = floor(0.5 + (a11 - 2415021.076998695) / 29.530588853).toInt()
        var off = month - 11
        if (off < 0) off += 12
        if (b11 - a11 > 365) {
            val leapOff = leapMonthOffset(a11)
            var leapMonth = leapOff - 2
            if (leapMonth < 0) leapMonth += 12
            if (isLeap && month != leapMonth) return null
            if (isLeap || off >= leapOff) off += 1
        } else if (isLeap) {
            return null
        }
        return newMoonDay(k + off)
    }

    /** Ngày dương của [lunar]; null nếu tháng nhuận không có hoặc ngày vượt quá số ngày của tháng. */
    fun lunarToSolar(lunar: LunarDate): LocalDate? {
        val start = lunarMonthStart(lunar.month, lunar.year, lunar.isLeap) ?: return null
        if (lunar.day < 1 || lunar.day > daysInLunarMonth(lunar.month, lunar.year, lunar.isLeap)) return null
        return jdToDate(start + lunar.day - 1)
    }

    /** 29 hoặc 30; 0 nếu tháng nhuận không có. */
    fun daysInLunarMonth(month: Int, year: Int, isLeap: Boolean = false): Int {
        val start = lunarMonthStart(month, year, isLeap) ?: return 0
        val k = floor((start - 2415021.076998695) / 29.530588853 + 0.5).toInt()
        return newMoonDay(k + 1) - start
    }

    /** Tháng nhuận của năm âm [year] (1–12), null nếu năm không nhuận. */
    fun leapMonthOf(year: Int): Int? = (1..12).firstOrNull { lunarMonthStart(it, year, true) != null }

    fun canChiYear(lunarYear: Int): String = "${CAN[(lunarYear + 6) % 10]} ${CHI[(lunarYear + 8) % 12]}"

    fun canChiDay(date: LocalDate): String {
        val jd = jdFromDate(date)
        return "${CAN[(jd + 9) % 10]} ${CHI[(jd + 1) % 12]}"
    }

    /** Năm hỗ trợ (độ chính xác của thuật toán). */
    val YEARS = 1800..2199
}
