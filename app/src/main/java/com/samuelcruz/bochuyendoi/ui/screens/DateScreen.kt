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
import com.samuelcruz.bochuyendoi.ui.Tool
import com.samuelcruz.bochuyendoi.ui.components.DetailRow
import com.samuelcruz.bochuyendoi.ui.components.ErrorText
import com.samuelcruz.bochuyendoi.ui.components.Hint
import com.samuelcruz.bochuyendoi.ui.components.InfoNote
import com.samuelcruz.bochuyendoi.ui.components.InputCard
import com.samuelcruz.bochuyendoi.ui.components.NumberField
import com.samuelcruz.bochuyendoi.ui.components.SummaryCard
import com.samuelcruz.bochuyendoi.ui.components.ToolScaffold
import com.samuelcruz.bochuyendoi.ui.components.ToolTabs
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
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
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().clickable { open = true },
    ) {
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
fun DateScreen(tool: Tool, onBack: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(DateTab.BETWEEN) }
    ToolScaffold(tool.title, onBack, tool.icon, tool.accent) {
        ToolTabs(DateTab.entries, tab, { it.label }) { tab = it }
        when (tab) {
            DateTab.BETWEEN -> BetweenTab(tool)
            DateTab.ADD -> AddTab(tool)
            DateTab.LUNAR -> LunarTab(tool)
        }
    }
}

@Composable
private fun BetweenTab(tool: Tool) {
    val today = LocalDate.now()
    var from by remember { mutableStateOf(today) }
    var to by remember { mutableStateOf(today.plusMonths(1)) }
    InputCard {
        DateField("Từ ngày", from) { from = it }
        DateField("Đến ngày", to) { to = it }
    }
    val b = DateCalc.between(from, to)
    SummaryCard(tool.accent, if (b.days >= 0) "Cách nhau" else "Đã qua (ngày đến ở trước ngày bắt đầu)", "${VnNumber.plain(java.math.BigDecimal(kotlin.math.abs(b.days)))} ngày", DateCalc.describe(b.period)) {
        DetailRow("Theo tuần", "${b.weeks} tuần ${b.weekRemainderDays} ngày")
        DetailRow("Ngày làm việc (T2–T6)", "${b.workdays} ngày", note = "Chưa trừ ngày lễ, Tết")
    }
    InfoNote("Không tính ngày bắt đầu (như \"còn bao nhiêu ngày nữa\"). Muốn tính cả hai đầu thì cộng thêm 1.")
}

@Composable
private fun AddTab(tool: Tool) {
    var start by remember { mutableStateOf(LocalDate.now()) }
    var raw by remember { mutableStateOf("30") }
    var step by remember { mutableStateOf(DateCalc.Step.DAY) }
    var subtract by remember { mutableStateOf(false) }
    InputCard {
        DateField("Ngày bắt đầu", start) { start = it }
        ToolTabs(listOf(false, true), subtract, { if (it) "Trừ đi" else "Cộng thêm" }) { subtract = it }
        NumberField(raw, { raw = it }, "Số lượng", allowDecimal = false, suffix = step.label)
        ToolTabs(DateCalc.Step.entries, step, { it.label.replaceFirstChar { c -> c.uppercase() } }) { step = it }
    }
    val n = VnNumber.parseIntIn(raw, 0..100_000)?.toLong()
    if (n == null) {
        if (raw.isEmpty()) Hint("Nhập số lượng.") else ErrorText("Nhập số nguyên từ 0 đến 100.000.")
        return
    }
    val result = runCatching { DateCalc.add(start, if (subtract) -n else n, step) }.getOrNull() ?: run { ErrorText("Ngày nằm ngoài phạm vi"); return }
    val lunar = if (result.year in LunarCalendar.YEARS) LunarCalendar.solarToLunar(result) else null
    SummaryCard(tool.accent, "Kết quả", formatDate(result), lunar?.let { "Âm lịch $it (${LunarCalendar.canChiYear(it.year)})" })
    if (step == DateCalc.Step.MONTH || step == DateCalc.Step.YEAR) InfoNote("Cộng tháng vào ngày 31 mà tháng đích không có ngày 31 thì ra ngày cuối tháng (31/1 + 1 tháng = 28 hoặc 29/2).")
}

@Composable
private fun LunarTab(tool: Tool) {
    var solar by remember { mutableStateOf(LocalDate.now()) }
    Text("Dương lịch → âm lịch", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    InputCard { DateField("Ngày dương lịch", solar) { solar = it } }
    if (solar.year in LunarCalendar.YEARS) {
        val l = LunarCalendar.solarToLunar(solar)
        SummaryCard(tool.accent, "Âm lịch", "${l.day}/${l.month}${if (l.isLeap) " nhuận" else ""}/${l.year}", "Năm ${LunarCalendar.canChiYear(l.year)} · ngày ${LunarCalendar.canChiDay(solar)}")
    } else {
        ErrorText("Âm lịch chỉ tính được cho năm ${LunarCalendar.YEARS.first}–${LunarCalendar.YEARS.last}.")
    }

    SectionDivider()
    val init = LunarCalendar.solarToLunar(LocalDate.now())
    var day by remember { mutableStateOf(init.day.toString()) }
    var month by remember { mutableStateOf(init.month.toString()) }
    var year by remember { mutableStateOf(init.year.toString()) }
    var leap by remember { mutableStateOf(false) }
    Text("Âm lịch → dương lịch", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val y = year.toIntOrNull()
    val leapMonth = y?.takeIf { it in LunarCalendar.YEARS }?.let { LunarCalendar.leapMonthOf(it) }
    // Đổi sang năm không nhuận: bỏ chọn "tháng nhuận" (không để ô bị khóa mà vẫn đang chọn).
    androidx.compose.runtime.LaunchedEffect(leapMonth) { if (leapMonth == null) leap = false }
    InputCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(day, { day = it }, "Ngày", modifier = Modifier.weight(1f), allowDecimal = false, showClear = false, maxLength = 2)
            NumberField(month, { month = it }, "Tháng", modifier = Modifier.weight(1f), allowDecimal = false, showClear = false, maxLength = 2)
            NumberField(year, { year = it }, "Năm", modifier = Modifier.weight(1.3f), allowDecimal = false, showClear = false, maxLength = 4)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = leap, onCheckedChange = { leap = it }, enabled = leapMonth != null)
            Text(if (leapMonth != null) "Tháng nhuận (năm $y nhuận tháng $leapMonth)" else "Tháng nhuận (năm này không có)", style = MaterialTheme.typography.bodyMedium)
        }
    }
    val d = day.toIntOrNull()
    val m = month.toIntOrNull()
    when {
        d == null || m == null || y == null -> Hint("Nhập ngày, tháng, năm âm lịch.")
        y !in LunarCalendar.YEARS -> ErrorText("Năm phải trong khoảng ${LunarCalendar.YEARS.first}–${LunarCalendar.YEARS.last}.")
        m !in 1..12 -> ErrorText("Tháng âm lịch từ 1 đến 12.")
        d !in 1..30 -> ErrorText("Ngày âm lịch từ 1 đến 30.")
        leap && leapMonth != m -> ErrorText("Năm $y (âm) không có tháng $m nhuận" + (leapMonth?.let { " (chỉ nhuận tháng $it)" } ?: "") + ".")
        else -> {
            val result = LunarCalendar.lunarToSolar(LunarDate(d, m, y, leap))
            if (result == null) {
                ErrorText("Tháng $m${if (leap) " nhuận" else ""} năm $y (âm) chỉ có ${LunarCalendar.daysInLunarMonth(m, y, leap)} ngày.")
            } else {
                SummaryCard(tool.accent, "Dương lịch", formatDate(result))
            }
        }
    }
    InfoNote("Âm lịch Việt Nam (múi giờ UTC+7), có thể khác lịch Trung Quốc ở một vài năm. Tính được cho năm 1800–2199.")
}

@Composable
private fun SectionDivider() = androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 8.dp))
