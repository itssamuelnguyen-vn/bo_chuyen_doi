package com.samuelcruz.bochuyendoi.core.date

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

object DateCalc {
    val WEEKDAYS = listOf("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật")

    fun weekday(d: LocalDate): String = WEEKDAYS[d.dayOfWeek.value - 1]

    data class Between(
        val days: Long,
        /** Năm / tháng / ngày (theo lịch, vd. 1 năm 2 tháng 3 ngày). */
        val period: Period,
        val weeks: Long,
        val weekRemainderDays: Long,
        /** Ngày làm việc Thứ Hai – Thứ Sáu, không trừ ngày lễ. */
        val workdays: Long,
    )

    /** Khoảng cách từ [from] tới [to] (không tính ngày [from], như "còn bao nhiêu ngày"). Âm nếu [to] trước [from]. */
    fun between(from: LocalDate, to: LocalDate): Between {
        val days = ChronoUnit.DAYS.between(from, to)
        val (a, b) = if (days >= 0) from to to else to to from
        val period = Period.between(a, b)
        val abs = kotlin.math.abs(days)
        return Between(days, period, abs / 7, abs % 7, workdays(a, b))
    }

    /** Số ngày Thứ Hai – Thứ Sáu trong (a, b] — tính nhanh theo tuần, không lặp từng ngày. */
    fun workdays(a: LocalDate, b: LocalDate): Long {
        val total = ChronoUnit.DAYS.between(a, b)
        if (total <= 0) return 0
        val fullWeeks = total / 7
        var count = fullWeeks * 5
        var d = a.plusDays(fullWeeks * 7)
        while (d < b) {
            d = d.plusDays(1)
            if (d.dayOfWeek != DayOfWeek.SATURDAY && d.dayOfWeek != DayOfWeek.SUNDAY) count++
        }
        return count
    }

    enum class Step(val label: String) { DAY("ngày"), WEEK("tuần"), MONTH("tháng"), YEAR("năm") }

    /** Cộng (n > 0) hoặc trừ (n < 0); cộng tháng vào 31/1 ra 28 (29)/2 như lịch. */
    fun add(d: LocalDate, n: Long, step: Step): LocalDate = when (step) {
        Step.DAY -> d.plusDays(n)
        Step.WEEK -> d.plusWeeks(n)
        Step.MONTH -> d.plusMonths(n)
        Step.YEAR -> d.plusYears(n)
    }

    fun describe(p: Period): String = buildList {
        if (p.years != 0) add("${p.years} năm")
        if (p.months != 0) add("${p.months} tháng")
        if (p.days != 0 || isEmpty()) add("${p.days} ngày")
    }.joinToString(" ")
}
