package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.samuelcruz.bochuyendoi.core.finance.Inflation
import com.samuelcruz.bochuyendoi.core.finance.Loan
import com.samuelcruz.bochuyendoi.core.finance.SalaryVn
import com.samuelcruz.bochuyendoi.core.finance.Savings
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.data.Prefs
import com.samuelcruz.bochuyendoi.data.rememberPref
import com.samuelcruz.bochuyendoi.ui.Tool
import com.samuelcruz.bochuyendoi.ui.components.DetailCard
import com.samuelcruz.bochuyendoi.ui.components.DetailRow
import com.samuelcruz.bochuyendoi.ui.components.ErrorText
import com.samuelcruz.bochuyendoi.ui.components.Hint
import com.samuelcruz.bochuyendoi.ui.components.InfoNote
import com.samuelcruz.bochuyendoi.ui.components.InputCard
import com.samuelcruz.bochuyendoi.ui.components.NumberField
import com.samuelcruz.bochuyendoi.ui.components.SummaryCard
import com.samuelcruz.bochuyendoi.ui.components.ThinDivider
import com.samuelcruz.bochuyendoi.ui.components.ToolScaffold
import com.samuelcruz.bochuyendoi.ui.components.ToolTabs
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

private enum class FinanceTab(val label: String) { LOAN("Vay / trả góp"), SAVINGS("Tiết kiệm"), SALARY("Lương Gross ↔ Net"), INFLATION("Lạm phát") }

private fun vnd(v: BigDecimal) = VnNumber.money(v) + " ₫"

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun FinanceScreen(tool: Tool, prefs: Prefs, onBack: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(runCatching { FinanceTab.valueOf(prefs.get("fin.tab", "LOAN")) }.getOrDefault(FinanceTab.LOAN)) }
    ToolScaffold(tool.title, onBack, tool.icon, tool.accent) {
        ToolTabs(FinanceTab.entries, tab, { it.label }) { tab = it; prefs.set("fin.tab", it.name) }
        when (tab) {
            FinanceTab.LOAN -> LoanTab(tool, prefs)
            FinanceTab.SAVINGS -> SavingsTab(tool, prefs)
            FinanceTab.SALARY -> SalaryTab(tool, prefs)
            FinanceTab.INFLATION -> InflationTab(tool, prefs)
        }
    }
}

// ------------------------------------------------------------------------------------------------ vay

@Composable
private fun LoanTab(tool: Tool, prefs: Prefs) {
    var amount by rememberPref(prefs, "loan.amount", "500000000")
    var rate by rememberPref(prefs, "loan.rate", "9")
    var months by rememberPref(prefs, "loan.months", "60")
    var method by remember { mutableStateOf(Loan.Method.ANNUITY) }
    var showAll by remember { mutableStateOf(false) }
    InputCard {
        NumberField(amount, { amount = it }, "Số tiền vay", suffix = "₫")
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
            NumberField(rate, { rate = it }, "Lãi suất", Modifier.weight(1f), suffix = "%/năm")
            NumberField(months, { months = it }, "Thời hạn", Modifier.weight(1f), suffix = "tháng", allowDecimal = false)
        }
        ToolTabs(Loan.Method.entries, method, { when (it) { Loan.Method.ANNUITY -> "Trả đều"; Loan.Method.EQUAL_PRINCIPAL -> "Gốc đều"; Loan.Method.FLAT -> "Lãi phẳng" } }) { method = it }
        Hint(method.label + ": " + method.note)
    }
    val p = VnNumber.parse(amount)
    val r = VnNumber.parse(rate)
    val n = VnNumber.parseIntIn(months, 1..Loan.MAX_MONTHS)
    if (p == null || r == null || months.isEmpty()) { Hint("Nhập số tiền, lãi suất và số tháng."); return }
    if (n == null) { ErrorText("Thời hạn từ 1 đến ${Loan.MAX_MONTHS} tháng."); return }
    if (r > BigDecimal(200)) { ErrorText("Lãi suất không hợp lý."); return }
    val plan = Loan.plan(p, r, n, method)
    SummaryCard(
        tool.accent,
        if (method == Loan.Method.ANNUITY) "Trả mỗi tháng" else "Tháng đầu trả",
        vnd(plan.firstPayment),
        if (method == Loan.Method.EQUAL_PRINCIPAL) "Giảm dần tới ${vnd(plan.lastPayment)} ở tháng cuối" else null,
    ) {
        DetailRow("Tổng tiền lãi", vnd(plan.totalInterest))
        DetailRow("Tổng phải trả", vnd(plan.totalPaid), strong = true)
        if (method == Loan.Method.FLAT) {
            DetailRow("Lãi thực tương đương", "≈ ${VnNumber.plain(Loan.flatToReducingAnnualPercent(r, n))}%/năm",
                note = "Lãi phẳng ${VnNumber.format(r)}% đắt ngang vay dư nợ giảm dần với lãi suất này")
        }
    }
    DetailCard("Lịch trả nợ") {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            listOf("Tháng", "Gốc", "Lãi", "Trả", "Còn nợ").forEach {
                Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
            }
        }
        ThinDivider()
        @androidx.compose.runtime.Composable
        fun ScheduleRow(i: Int, row: com.samuelcruz.bochuyendoi.core.finance.Installment) {
            val stripe = if (i % 2 == 1) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow
            Row(Modifier.fillMaxWidth().background(stripe, RoundedCornerShape(6.dp)).padding(vertical = 5.dp)) {
                listOf(row.month.toString(), short(row.principal), short(row.interest), short(row.payment), short(row.balance))
                    .forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End) }
            }
        }
        if (showAll && plan.rows.size > 24) {
            // Lịch dài (tới 600 tháng): danh sách cuộn riêng, chỉ vẽ các dòng đang thấy.
            androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(plan.rows.size) { i -> ScheduleRow(i, plan.rows[i]) }
            }
        } else {
            val rows = if (plan.rows.size <= 24) plan.rows else plan.rows.take(12) + plan.rows.takeLast(1)
            rows.forEachIndexed { i, row ->
                if (plan.rows.size > 24 && i == 12) Text("⋮", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                ScheduleRow(i, row)
            }
        }
        if (plan.rows.size > 24) TextButton(onClick = { showAll = !showAll }) { Text(if (showAll) "Thu gọn" else "Xem đủ ${plan.rows.size} tháng") }
    }
    InfoNote("Lãi tháng = lãi năm / 12, làm tròn tới đồng. Ngân hàng thực tế có thể tính theo số ngày, thả nổi lãi sau thời gian ưu đãi và thu thêm phí. Bảng: tr = triệu, N = nghìn.")
}

/** Số gọn cho bảng: 1,25 tr / 350 N. */
private fun short(v: BigDecimal): String {
    val a = v.abs()
    return when {
        a >= BigDecimal(1_000_000_000) -> VnNumber.format(v.divide(BigDecimal(1_000_000_000)), 4) + " tỷ"
        a >= BigDecimal(1_000_000) -> VnNumber.format(v.divide(BigDecimal(1_000_000)), 4) + " tr"
        a >= BigDecimal(1_000) -> VnNumber.format(v.divide(BigDecimal(1_000)), 4) + " N"
        else -> VnNumber.money(v)
    }
}

// ------------------------------------------------------------------------------------------------ tiết kiệm

private enum class SavingsMode(val label: String) { LUMP("Gửi một lần"), MONTHLY("Gửi góp") }

@Composable
private fun SavingsTab(tool: Tool, prefs: Prefs) {
    var mode by remember { mutableStateOf(SavingsMode.LUMP) }
    var amount by rememberPref(prefs, "save.amount", "100000000")
    var rate by rememberPref(prefs, "save.rate", "5,5")
    var term by rememberPref(prefs, "save.term", "12")
    var rollovers by rememberPref(prefs, "save.rollovers", "1")
    var compound by remember { mutableStateOf(true) }
    InputCard {
        ToolTabs(SavingsMode.entries, mode, { it.label }) { mode = it }
        NumberField(amount, { amount = it }, if (mode == SavingsMode.LUMP) "Số tiền gửi" else "Gửi mỗi tháng", suffix = "₫")
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
            NumberField(rate, { rate = it }, "Lãi suất", Modifier.weight(1f), suffix = "%/năm")
            NumberField(term, { term = it }, if (mode == SavingsMode.LUMP) "Kỳ hạn" else "Số tháng", Modifier.weight(1f), suffix = "tháng", allowDecimal = false)
        }
        if (mode == SavingsMode.LUMP) {
            NumberField(rollovers, { rollovers = it }, "Số kỳ gửi liên tiếp (tái tục)", allowDecimal = false)
            SwitchRow("Tái tục cả gốc lẫn lãi", compound) { compound = it }
        }
    }
    val p = VnNumber.parse(amount)
    val r = VnNumber.parse(rate)
    val n = VnNumber.parseIntIn(term, 1..600)
    val k = if (rollovers.isEmpty()) 1 else VnNumber.parseIntIn(rollovers, 1..100)
    if (p == null || r == null || term.isEmpty()) { Hint("Nhập số tiền, lãi suất và số tháng."); return }
    if (n == null || k == null || r > BigDecimal(100)) { ErrorText("Số tháng 1–600, số kỳ 1–100, lãi suất tối đa 100%/năm."); return }
    val result = if (mode == SavingsMode.LUMP) Savings.termDeposit(p, r, n, k, compound) else Savings.monthlyContribution(p, r, n)
    SummaryCard(tool.accent, if (mode == SavingsMode.LUMP && !compound) "Gốc + lãi đã rút" else "Nhận về", vnd(result.total), "Tiền lãi ${vnd(result.interest)}") {
        DetailRow("Tiền đã gửi", vnd(result.deposited))
        if (mode == SavingsMode.LUMP) DetailRow("Tổng thời gian", "${n * k} tháng")
    }
    InfoNote("Xấp xỉ theo tháng (ngân hàng tính theo số ngày thực / 365, chênh vài đồng). Gửi góp: gửi đầu mỗi tháng, lãi nhập gốc hàng tháng. Lãi tiền gửi tiết kiệm hiện được miễn thuế TNCN.")
}

// ------------------------------------------------------------------------------------------------ lương

private enum class SalaryDir(val label: String) { G2N("Gross → Net"), N2G("Net → Gross") }

@Composable
private fun SalaryTab(tool: Tool, prefs: Prefs) {
    var dir by remember { mutableStateOf(SalaryDir.G2N) }
    var amount by rememberPref(prefs, "salary.amount", "30000000")
    var dependents by rememberPref(prefs, "salary.dependents", "0")
    var region by remember { mutableStateOf(1) }
    var customIns by remember { mutableStateOf(false) }
    var insurance by rememberPref(prefs, "salary.insurance", "")
    var union by remember { mutableStateOf(false) }
    var rules by remember { mutableStateOf(SalaryVn.rulesFor(LocalDate.now())) }

    InputCard {
        ToolTabs(SalaryDir.entries, dir, { it.label }) { dir = it }
        NumberField(amount, { amount = it }, if (dir == SalaryDir.G2N) "Lương Gross" else "Lương Net mong muốn", suffix = "₫/tháng")
        NumberField(dependents, { dependents = it }, "Số người phụ thuộc", allowDecimal = false, maxLength = 2)
        Text("Vùng (nơi làm việc)", style = MaterialTheme.typography.labelLarge)
        ToolTabs(listOf(1, 2, 3, 4), region, { "Vùng " + listOf("I", "II", "III", "IV")[it - 1] }) { region = it }
        SwitchRow("Đóng bảo hiểm trên mức lương khác", customIns) { customIns = it }
        if (customIns) {
            NumberField(insurance, { insurance = it }, "Lương đóng bảo hiểm", suffix = "₫")
            if (VnNumber.parse(insurance) == null) Hint("Chưa nhập: đang tính bảo hiểm trên lương Gross.")
        }
        Text("Quy định áp dụng", style = MaterialTheme.typography.labelLarge)
        ToolTabs(SalaryVn.RULES, rules, { it.label }) { rules = it }
    }

    val a = VnNumber.parse(amount) ?: run { Hint("Nhập số tiền lương."); return }
    val dep = dependents.toIntOrNull() ?: 0
    if (dep > 50) { ErrorText("Số người phụ thuộc không hợp lý."); return }
    val input = SalaryVn.Input(a, dep, region, if (customIns) VnNumber.parse(insurance) else null, rules, union)
    val r = if (dir == SalaryDir.G2N) SalaryVn.grossToNet(input) else SalaryVn.netToGross(a, input)

    SummaryCard(
        tool.accent,
        if (dir == SalaryDir.G2N) "Lương Net (thực nhận)" else "Lương Gross cần thỏa thuận",
        vnd(if (dir == SalaryDir.G2N) r.net else r.gross),
        "Bảo hiểm ${vnd(r.insurance)} · Thuế TNCN ${vnd(r.tax)}",
    )
    DetailCard("Chi tiết") {
        DetailRow("Lương Gross", vnd(r.gross))
        DetailRow("BHXH (8%)", "− ${vnd(r.social)}")
        DetailRow("BHYT (1,5%)", "− ${vnd(r.health)}")
        DetailRow("BHTN (1%)", "− ${vnd(r.unemployment)}")
        DetailRow("Giảm trừ gia cảnh", vnd(r.deductions), note = "Bản thân ${VnNumber.money(rules.personalDeduction)} + $dep × ${VnNumber.money(rules.dependentDeduction)}")
        DetailRow("Thu nhập tính thuế", vnd(r.taxable))
        r.byBracket.forEach { (i, portion, tax) ->
            DetailRow("  Bậc $i (${VnNumber.format(rules.brackets[i - 1].ratePercent)}%)", vnd(tax), note = "trên ${vnd(portion)}")
        }
        DetailRow("Thuế TNCN", "− ${vnd(r.tax)}")
        ThinDivider()
        DetailRow("Lương Net", vnd(r.net), strong = true)
    }
    DetailCard("Chi phí của công ty") {
        DetailRow("BHXH (17,5%)", vnd(r.employerSocial))
        DetailRow("BHYT (3%)", vnd(r.employerHealth))
        DetailRow("BHTN (1%)", vnd(r.employerUnemployment))
        if (union) DetailRow("Kinh phí công đoàn (2%)", vnd(r.employerUnion))
        SwitchRow("Tính kinh phí công đoàn 2%", union) { union = it }
        ThinDivider()
        DetailRow("Tổng chi phí cho người này", vnd(r.employerCost), strong = true)
    }
    InfoNote(
        "Biểu thuế 5 bậc (Luật 109/2025/QH15), giảm trừ 15,5 triệu bản thân và 6,2 triệu mỗi người phụ thuộc (NQ 110/2025). " +
            "Trần BHXH, BHYT: ${VnNumber.money(rules.socialCap)} ₫ (20 × lương cơ sở ${VnNumber.money(rules.baseSalary)}); " +
            "trần BHTN vùng này: ${VnNumber.money(rules.unemploymentCap(region))} ₫. " +
            "Gross ở đây là các khoản chịu thuế; khoản được miễn (tiền ăn ca trong mức miễn, tiền làm thêm giờ, làm đêm… theo NĐ 253/2026) không tính. " +
            "Hợp đồng dưới 3 tháng: khấu trừ 10% thay vì biểu lũy tiến. Kết quả để tham khảo.",
    )
}

// ------------------------------------------------------------------------------------------------ lạm phát

@Composable
private fun InflationTab(tool: Tool, prefs: Prefs) {
    var amount by rememberPref(prefs, "infl.amount", "100000000")
    var rate by rememberPref(prefs, "infl.rate", "4")
    var years by rememberPref(prefs, "infl.years", "10")
    var nominal by rememberPref(prefs, "infl.nominal", "5,5")
    InputCard {
        NumberField(amount, { amount = it }, "Số tiền / giá hôm nay", suffix = "₫")
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
            NumberField(rate, { rate = it }, "Lạm phát", Modifier.weight(1f), suffix = "%/năm")
            NumberField(years, { years = it }, "Sau", Modifier.weight(1f), suffix = "năm", allowDecimal = false)
        }
    }
    val a = VnNumber.parse(amount)
    val r = VnNumber.parse(rate)
    val y = VnNumber.parseIntIn(years, 0..200)
    if (a == null || r == null || years.isEmpty()) { Hint("Nhập số tiền, lạm phát và số năm."); return }
    if (y == null || r > BigDecimal(1000)) { ErrorText("Số năm từ 0 đến 200, lạm phát tối đa 1.000%."); return }
    SummaryCard(tool.accent, "Món đồ đó sau $y năm có giá", vnd(Inflation.futurePrice(a, r, y))) {
        DetailRow("${vnd(a)} sau $y năm chỉ còn mua được bằng", vnd(Inflation.purchasingPower(a, r, y)), note = "tiền hôm nay")
    }
    InputCard {
        NumberField(nominal, { nominal = it }, "Lãi suất tiết kiệm / đầu tư", suffix = "%/năm")
        VnNumber.parse(nominal)?.let { n ->
            val real = Inflation.realRatePercent(n, r)
            DetailRow("Lãi suất thực (sau lạm phát)", VnNumber.format(real.setScale(2, RoundingMode.HALF_UP)) + "%/năm", strong = true,
                note = if (real.signum() < 0) "Âm: tiền gửi đang mất giá" else null)
        }
    }
    InfoNote("Tính theo lạm phát bình quân cố định (lãi kép). Lạm phát Việt Nam (CPI) những năm gần đây khoảng 3–4%/năm.")
}
