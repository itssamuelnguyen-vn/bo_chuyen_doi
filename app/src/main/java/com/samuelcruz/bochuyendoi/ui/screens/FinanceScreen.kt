package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.style.TextAlign
import com.samuelcruz.bochuyendoi.core.finance.Inflation
import com.samuelcruz.bochuyendoi.core.finance.Loan
import com.samuelcruz.bochuyendoi.core.finance.SalaryVn
import com.samuelcruz.bochuyendoi.core.finance.Savings
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.data.Prefs
import com.samuelcruz.bochuyendoi.ui.components.ChoiceChips
import com.samuelcruz.bochuyendoi.ui.components.ErrorText
import com.samuelcruz.bochuyendoi.ui.components.Hint
import com.samuelcruz.bochuyendoi.ui.components.NumberField
import com.samuelcruz.bochuyendoi.ui.components.ResultCard
import com.samuelcruz.bochuyendoi.ui.components.ResultLine
import com.samuelcruz.bochuyendoi.ui.components.SectionTitle
import com.samuelcruz.bochuyendoi.ui.components.ToolScaffold
import java.math.BigDecimal
import java.time.LocalDate

private enum class FinanceTab(val label: String) { LOAN("Vay / trả góp"), SAVINGS("Tiết kiệm"), SALARY("Lương Gross ↔ Net"), INFLATION("Lạm phát") }

private fun vnd(v: BigDecimal) = VnNumber.money(v) + " ₫"

@Composable
fun FinanceScreen(prefs: Prefs, onBack: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(runCatching { FinanceTab.valueOf(prefs.get("fin.tab", "LOAN")) }.getOrDefault(FinanceTab.LOAN)) }
    ToolScaffold("Tài chính", onBack) {
        ChoiceChips(FinanceTab.entries, tab, { it.label }) { tab = it; prefs.set("fin.tab", it.name) }
        when (tab) {
            FinanceTab.LOAN -> LoanTab()
            FinanceTab.SAVINGS -> SavingsTab()
            FinanceTab.SALARY -> SalaryTab()
            FinanceTab.INFLATION -> InflationTab()
        }
    }
}

// ------------------------------------------------------------------------------------------------ vay

@Composable
private fun LoanTab() {
    var amount by remember { mutableStateOf("500000000") }
    var rate by remember { mutableStateOf("9") }
    var months by remember { mutableStateOf("60") }
    var method by remember { mutableStateOf(Loan.Method.ANNUITY) }
    var showAll by remember { mutableStateOf(false) }
    NumberField(amount, { amount = it }, "Số tiền vay", suffix = "₫")
    NumberField(rate, { rate = it }, "Lãi suất", suffix = "%/năm")
    NumberField(months, { months = it }, "Thời hạn", suffix = "tháng", allowDecimal = false)
    ChoiceChips(Loan.Method.entries, method, { it.label }) { method = it }
    Hint(method.note)
    val p = VnNumber.parse(amount)
    val r = VnNumber.parse(rate)
    val n = VnNumber.parse(months)?.toInt()
    if (p == null || r == null || n == null) { Hint("Nhập số tiền, lãi suất và số tháng."); return }
    if (n !in 1..Loan.MAX_MONTHS) { ErrorText("Thời hạn từ 1 đến ${Loan.MAX_MONTHS} tháng."); return }
    if (r > BigDecimal(200)) { ErrorText("Lãi suất không hợp lý."); return }
    val plan = Loan.plan(p, r, n, method)
    ResultCard {
        if (method == Loan.Method.ANNUITY) ResultLine("Trả mỗi tháng", vnd(plan.firstPayment), emphasize = true)
        else {
            ResultLine("Tháng đầu trả", vnd(plan.firstPayment), emphasize = true)
            if (method == Loan.Method.EQUAL_PRINCIPAL) ResultLine("Tháng cuối trả", vnd(plan.lastPayment))
        }
        ResultLine("Tổng tiền lãi", vnd(plan.totalInterest))
        ResultLine("Tổng phải trả", vnd(plan.totalPaid))
        if (method == Loan.Method.FLAT) {
            ResultLine("Lãi thực (dư nợ giảm dần tương đương)", "≈ ${VnNumber.plain(Loan.flatToReducingAnnualPercent(r, n))}%/năm",
                note = "Lãi phẳng ${VnNumber.format(r)}% đắt ngang vay dư nợ giảm dần với lãi suất này")
        }
    }
    SectionTitle("Lịch trả nợ")
    Row(Modifier.fillMaxWidth()) {
        listOf("Tháng", "Gốc", "Lãi", "Phải trả", "Còn nợ").forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End) }
    }
    val rows = if (showAll || plan.rows.size <= 24) plan.rows else plan.rows.take(12) + plan.rows.takeLast(1)
    rows.forEachIndexed { i, row ->
        if (!showAll && plan.rows.size > 24 && i == 12) Text("…", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth()) {
            listOf(row.month.toString(), short(row.principal), short(row.interest), short(row.payment), short(row.balance))
                .forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End) }
        }
    }
    if (plan.rows.size > 24) TextButton(onClick = { showAll = !showAll }) { Text(if (showAll) "Thu gọn" else "Xem đủ ${plan.rows.size} tháng") }
    Hint("Lãi tính theo tháng = lãi năm / 12, làm tròn tới đồng. Ngân hàng thực tế có thể tính theo số ngày, thả nổi lãi sau thời gian ưu đãi và thu phí.")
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

private enum class SavingsMode(val label: String) { LUMP("Gửi một lần"), MONTHLY("Gửi góp hàng tháng") }

@Composable
private fun SavingsTab() {
    var mode by remember { mutableStateOf(SavingsMode.LUMP) }
    var amount by remember { mutableStateOf("100000000") }
    var rate by remember { mutableStateOf("5,5") }
    var term by remember { mutableStateOf("12") }
    var rollovers by remember { mutableStateOf("1") }
    var compound by remember { mutableStateOf(true) }
    ChoiceChips(SavingsMode.entries, mode, { it.label }) { mode = it }
    NumberField(amount, { amount = it }, if (mode == SavingsMode.LUMP) "Số tiền gửi" else "Gửi mỗi tháng", suffix = "₫")
    NumberField(rate, { rate = it }, "Lãi suất", suffix = "%/năm")
    NumberField(term, { term = it }, if (mode == SavingsMode.LUMP) "Kỳ hạn" else "Số tháng gửi", suffix = "tháng", allowDecimal = false)
    if (mode == SavingsMode.LUMP) {
        NumberField(rollovers, { rollovers = it }, "Số kỳ gửi liên tiếp (tái tục)", allowDecimal = false)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tái tục cả gốc lẫn lãi", Modifier.weight(1f))
            Switch(checked = compound, onCheckedChange = { compound = it })
        }
    }
    val p = VnNumber.parse(amount)
    val r = VnNumber.parse(rate)
    val n = VnNumber.parse(term)?.toInt()
    val k = VnNumber.parse(rollovers)?.toInt() ?: 1
    if (p == null || r == null || n == null) { Hint("Nhập số tiền, lãi suất và số tháng."); return }
    if (n !in 1..600 || k !in 1..100 || r > BigDecimal(100)) { ErrorText("Số tháng 1–600, số kỳ 1–100, lãi suất hợp lý."); return }
    val result = if (mode == SavingsMode.LUMP) Savings.termDeposit(p, r, n, k, compound) else Savings.monthlyContribution(p, r, n)
    ResultCard {
        ResultLine(if (mode == SavingsMode.LUMP && !compound) "Gốc + lãi đã rút" else "Nhận về", vnd(result.total), emphasize = true)
        ResultLine("Tiền lãi", vnd(result.interest))
        ResultLine("Tiền đã gửi", vnd(result.deposited))
        if (mode == SavingsMode.LUMP) ResultLine("Tổng thời gian", "${n * k} tháng")
    }
    Hint("Xấp xỉ theo tháng (ngân hàng tính theo số ngày thực / 365). Lãi tiền gửi tiết kiệm hiện được miễn thuế TNCN.")
}

// ------------------------------------------------------------------------------------------------ lương

private enum class SalaryDir(val label: String) { G2N("Gross → Net"), N2G("Net → Gross") }

@Composable
private fun SalaryTab() {
    var dir by remember { mutableStateOf(SalaryDir.G2N) }
    var amount by remember { mutableStateOf("30000000") }
    var dependents by remember { mutableStateOf("0") }
    var region by remember { mutableStateOf(1) }
    var customIns by remember { mutableStateOf(false) }
    var insurance by remember { mutableStateOf("") }
    var union by remember { mutableStateOf(false) }
    var rules by remember { mutableStateOf(SalaryVn.rulesFor(LocalDate.now())) }

    ChoiceChips(SalaryDir.entries, dir, { it.label }) { dir = it }
    NumberField(amount, { amount = it }, if (dir == SalaryDir.G2N) "Lương Gross" else "Lương Net mong muốn", suffix = "₫/tháng")
    NumberField(dependents, { dependents = it.take(2) }, "Số người phụ thuộc", allowDecimal = false)
    Text("Vùng lương tối thiểu (nơi làm việc)", style = MaterialTheme.typography.labelLarge)
    ChoiceChips(listOf(1, 2, 3, 4), region, { "Vùng " + listOf("I", "II", "III", "IV")[it - 1] }) { region = it }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Đóng bảo hiểm trên mức lương khác", Modifier.weight(1f))
        Switch(checked = customIns, onCheckedChange = { customIns = it })
    }
    if (customIns) NumberField(insurance, { insurance = it }, "Lương đóng bảo hiểm", suffix = "₫")
    Text("Quy định áp dụng", style = MaterialTheme.typography.labelLarge)
    ChoiceChips(SalaryVn.RULES, rules, { it.label }) { rules = it }

    val a = VnNumber.parse(amount) ?: run { Hint("Nhập số tiền lương."); return }
    val dep = dependents.toIntOrNull() ?: 0
    if (dep > 50) { ErrorText("Số người phụ thuộc không hợp lý."); return }
    val input = SalaryVn.Input(a, dep, region, if (customIns) VnNumber.parse(insurance) else null, rules, union)
    val r = if (dir == SalaryDir.G2N) SalaryVn.grossToNet(input) else SalaryVn.netToGross(a, input)

    ResultCard {
        if (dir == SalaryDir.G2N) ResultLine("Lương Net (thực nhận)", vnd(r.net), emphasize = true)
        else ResultLine("Lương Gross cần thỏa thuận", vnd(r.gross), emphasize = true)
        ResultLine("BHXH (8%)", vnd(r.social))
        ResultLine("BHYT (1,5%)", vnd(r.health))
        ResultLine("BHTN (1%)", vnd(r.unemployment))
        ResultLine("Giảm trừ gia cảnh", vnd(r.deductions), note = "Bản thân ${VnNumber.money(rules.personalDeduction)} + $dep × ${VnNumber.money(rules.dependentDeduction)}")
        ResultLine("Thu nhập tính thuế", vnd(r.taxable))
        ResultLine("Thuế TNCN", vnd(r.tax))
        if (dir == SalaryDir.N2G) ResultLine("Net", vnd(r.net))
    }
    if (r.byBracket.isNotEmpty()) {
        SectionTitle("Thuế theo bậc")
        r.byBracket.forEach { (i, portion, tax) ->
            val b = rules.brackets[i - 1]
            ResultLine("Bậc $i (${VnNumber.format(b.ratePercent)}%)", vnd(tax), note = "trên ${vnd(portion)}")
        }
    }
    SectionTitle("Chi phí của công ty")
    ResultCard {
        ResultLine("Tổng chi phí cho người này", vnd(r.employerCost), emphasize = true)
        ResultLine("BHXH (17,5%)", vnd(r.employerSocial))
        ResultLine("BHYT (3%)", vnd(r.employerHealth))
        ResultLine("BHTN (1%)", vnd(r.employerUnemployment))
        if (union) ResultLine("Kinh phí công đoàn (2%)", vnd(r.employerUnion))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Tính kinh phí công đoàn 2% (công ty đóng)", Modifier.weight(1f))
        Switch(checked = union, onCheckedChange = { union = it })
    }
    Hint(
        "Biểu thuế 5 bậc (Luật 109/2025/QH15), giảm trừ 15,5 triệu / 6,2 triệu mỗi người phụ thuộc (NQ 110/2025). " +
            "Trần BHXH, BHYT: ${VnNumber.money(rules.socialCap)} ₫ (20 × lương cơ sở ${VnNumber.money(rules.baseSalary)}); " +
            "trần BHTN vùng này: ${VnNumber.money(rules.unemploymentCap(region))} ₫. " +
            "Gross ở đây gồm các khoản chịu thuế; phụ cấp được miễn (ăn ca tới 1,2 triệu, làm thêm giờ…) không tính. " +
            "Hợp đồng dưới 3 tháng: khấu trừ 10% thay vì biểu lũy tiến. Kết quả tham khảo.",
    )
}

// ------------------------------------------------------------------------------------------------ lạm phát

@Composable
private fun InflationTab() {
    var amount by remember { mutableStateOf("100000000") }
    var rate by remember { mutableStateOf("4") }
    var years by remember { mutableStateOf("10") }
    var nominal by remember { mutableStateOf("5,5") }
    NumberField(amount, { amount = it }, "Số tiền / giá hôm nay", suffix = "₫")
    NumberField(rate, { rate = it }, "Lạm phát bình quân", suffix = "%/năm")
    NumberField(years, { years = it }, "Sau", suffix = "năm", allowDecimal = false)
    val a = VnNumber.parse(amount)
    val r = VnNumber.parse(rate)
    val y = VnNumber.parse(years)?.toInt()
    if (a == null || r == null || y == null) { Hint("Nhập số tiền, lạm phát và số năm."); return }
    if (y !in 0..200 || r > BigDecimal(1000)) { ErrorText("Số năm 0–200."); return }
    ResultCard {
        ResultLine("Món đồ đó sau $y năm có giá", vnd(Inflation.futurePrice(a, r, y)), emphasize = true)
        ResultLine("${vnd(a)} sau $y năm chỉ mua được bằng", vnd(Inflation.purchasingPower(a, r, y)), note = "tiền hôm nay")
    }
    SectionTitle("Lãi suất thực")
    NumberField(nominal, { nominal = it }, "Lãi suất tiết kiệm / đầu tư", suffix = "%/năm")
    VnNumber.parse(nominal)?.let { n ->
        val real = Inflation.realRatePercent(n, r)
        ResultCard {
            ResultLine("Lãi suất thực (sau lạm phát)", VnNumber.format(real.setScale(2, java.math.RoundingMode.HALF_UP)) + "%/năm", emphasize = true,
                note = if (real.signum() < 0) "Âm: tiền gửi đang mất giá" else null)
        }
    }
    Hint("Lạm phát Việt Nam (CPI) những năm gần đây khoảng 3–4%/năm.")
}
