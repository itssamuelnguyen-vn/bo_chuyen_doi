package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.samuelcruz.bochuyendoi.core.date.DateCalc
import com.samuelcruz.bochuyendoi.core.date.LunarCalendar
import com.samuelcruz.bochuyendoi.core.date.LunarDate
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.ui.components.ChoiceChips
import com.samuelcruz.bochuyendoi.ui.components.ErrorText
import com.samuelcruz.bochuyendoi.ui.components.Hint
import com.samuelcruz.bochuyendoi.ui.components.NumberField
import com.samuelcruz.bochuyendoi.ui.components.ResultCard
import com.samuelcruz.bochuyendoi.ui.components.ResultLine
import com.samuelcruz.bochuyendoi.ui.components.ToolScaffold
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val DMY: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

fun formatDate(d: LocalDate): String = "${DateCalc.weekday(d)}, ${d.format(DMY)}"

/** Nút chọn ngày (mở lịch của Material 3). DatePicker dùng mili giây UTC nửa đêm. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, date: LocalDate, onPick: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().clickable { open = true }) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatDate(date), style = MaterialTheme.typography.titleMedium)
            }
            Icon(Icons.Filled.CalendarMonth, "Chọn ngày")
        }
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    open = false
                }) { Text("Chọn") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Hủy") } },
        ) { DatePicker(state = state) }
    }
}

private enum class DateTab(val label: String) { BETWEEN("Khoảng cách"), ADD("Cộng / trừ"), LUNAR("Âm ↔ Dương") }

@Composable
fun DateScreen(onBack: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(DateTab.BETWEEN) }
    ToolScaffold("Ngày", onBack) {
        ChoiceChips(DateTab.entries, tab, { it.label }) { tab = it }
        when (tab) {
            DateTab.BETWEEN -> BetweenTab()
            DateTab.ADD -> AddTab()
            DateTab.LUNAR -> LunarTab()
        }
    }
}

@Composable
private fun BetweenTab() {
    val today = LocalDate.now()
    var from by remember { mutableStateOf(today) }
    var to by remember { mutableStateOf(today.plusMonths(1)) }
    DateField("Từ ngày", from) { from = it }
    DateField("Đến ngày", to) { to = it }
    val b = DateCalc.between(from, to)
    ResultCard {
        ResultLine(if (b.days >= 0) "Cách nhau" else "Trước đó", "${VnNumber.plain(java.math.BigDecimal(kotlin.math.abs(b.days)))} ngày", emphasize = true)
        ResultLine("Theo lịch", DateCalc.describe(b.period))
        ResultLine("Theo tuần", "${b.weeks} tuần ${b.weekRemainderDays} ngày")
        ResultLine("Ngày làm việc (T2–T6)", "${b.workdays} ngày", note = "Chưa trừ ngày lễ, Tết")
    }
    Hint("Không tính ngày bắt đầu (như \"còn bao nhiêu ngày nữa\"). Tính cả hai đầu thì cộng thêm 1.")
}

@Composable
private fun AddTab() {
    var start by remember { mutableStateOf(LocalDate.now()) }
    var raw by remember { mutableStateOf("30") }
    var step by remember { mutableStateOf(DateCalc.Step.DAY) }
    var subtract by remember { mutableStateOf(false) }
    DateField("Ngày bắt đầu", start) { start = it }
    ChoiceChips(listOf(false, true), subtract, { if (it) "Trừ" else "Cộng" }) { subtract = it }
    NumberField(raw, { raw = it }, "Số lượng", allowDecimal = false, suffix = step.label)
    ChoiceChips(DateCalc.Step.entries, step, { it.label }) { step = it }
    val n = VnNumber.parse(raw)?.toLong()
    if (n == null || n > 100_000) {
        Hint("Nhập một số (tối đa 100.000).")
        return
    }
    val result = runCatching { DateCalc.add(start, if (subtract) -n else n, step) }.getOrNull() ?: run { ErrorText("Ngày nằm ngoài phạm vi"); return }
    ResultCard {
        ResultLine("Kết quả", formatDate(result), emphasize = true)
        if (result.year in LunarCalendar.YEARS) {
            val l = LunarCalendar.solarToLunar(result)
            ResultLine("Âm lịch", "$l (${LunarCalendar.canChiYear(l.year)})")
        }
    }
    if (step == DateCalc.Step.MONTH || step == DateCalc.Step.YEAR) Hint("Cộng tháng vào ngày 31 mà tháng sau không có ngày 31 thì ra ngày cuối tháng.")
}

@Composable
private fun LunarTab() {
    var solar by remember { mutableStateOf(LocalDate.now()) }
    DateField("Ngày dương lịch", solar) { solar = it }
    if (solar.year in LunarCalendar.YEARS) {
        val l = LunarCalendar.solarToLunar(solar)
        ResultCard {
            ResultLine("Âm lịch", "Ngày ${l.day} tháng ${l.month}${if (l.isLeap) " (nhuận)" else ""} năm ${l.year}", emphasize = true)
            ResultLine("Năm", LunarCalendar.canChiYear(l.year))
            ResultLine("Ngày", LunarCalendar.canChiDay(solar))
        }
    } else {
        ErrorText("Âm lịch chỉ tính được cho năm ${LunarCalendar.YEARS.first}–${LunarCalendar.YEARS.last}.")
    }

    SectionDivider()
    val init = LunarCalendar.solarToLunar(LocalDate.now())
    var day by remember { mutableStateOf(init.day.toString()) }
    var month by remember { mutableStateOf(init.month.toString()) }
    var year by remember { mutableStateOf(init.year.toString()) }
    var leap by remember { mutableStateOf(false) }
    Text("Âm lịch → dương lịch", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(day, { day = it.take(2) }, "Ngày", modifier = Modifier.weight(1f), allowDecimal = false)
        NumberField(month, { month = it.take(2) }, "Tháng", modifier = Modifier.weight(1f), allowDecimal = false)
        NumberField(year, { year = it.take(4) }, "Năm", modifier = Modifier.weight(1.4f), allowDecimal = false)
    }
    val y = year.toIntOrNull()
    val leapMonth = y?.takeIf { it in LunarCalendar.YEARS }?.let { LunarCalendar.leapMonthOf(it) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = leap, onCheckedChange = { leap = it }, enabled = leapMonth != null)
        Text(if (leapMonth != null) "Tháng nhuận (năm $y nhuận tháng $leapMonth)" else "Tháng nhuận (năm này không có)")
    }
    val d = day.toIntOrNull()
    val m = month.toIntOrNull()
    when {
        d == null || m == null || y == null -> Hint("Nhập ngày, tháng, năm âm lịch.")
        y !in LunarCalendar.YEARS -> ErrorText("Năm phải trong khoảng ${LunarCalendar.YEARS.first}–${LunarCalendar.YEARS.last}.")
        m !in 1..12 -> ErrorText("Tháng âm lịch từ 1 đến 12.")
        else -> {
            val result = LunarCalendar.lunarToSolar(LunarDate(d, m, y, leap && leapMonth == m))
            if (result == null) {
                val len = LunarCalendar.daysInLunarMonth(m, y, leap && leapMonth == m)
                ErrorText(if (leap && leapMonth != m) "Năm $y không nhuận tháng $m." else "Tháng $m năm $y (âm) chỉ có $len ngày.")
            } else {
                ResultCard { ResultLine("Dương lịch", formatDate(result), emphasize = true) }
            }
        }
    }
    Hint("Âm lịch Việt Nam (múi giờ UTC+7), có thể khác lịch Trung Quốc ở một vài năm.")
}

@Composable
private fun SectionDivider() = androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 8.dp))
