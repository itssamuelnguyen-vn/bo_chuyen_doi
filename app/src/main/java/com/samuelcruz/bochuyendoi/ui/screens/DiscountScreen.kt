package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.samuelcruz.bochuyendoi.core.calc.Discount
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.ui.components.ChoiceChips
import com.samuelcruz.bochuyendoi.ui.components.ErrorText
import com.samuelcruz.bochuyendoi.ui.components.Hint
import com.samuelcruz.bochuyendoi.ui.components.NumberField
import com.samuelcruz.bochuyendoi.ui.components.ResultCard
import com.samuelcruz.bochuyendoi.ui.components.ResultLine
import com.samuelcruz.bochuyendoi.ui.components.ToolScaffold
import java.math.BigDecimal

private enum class DiscountTab(val label: String) { APPLY("Tính giá sau giảm"), PERCENT("Được giảm bao nhiêu %"), ORIGINAL("Tìm giá gốc") }

private fun vnd(v: BigDecimal) = VnNumber.money(v) + " ₫"
private fun pct(v: BigDecimal) = VnNumber.format(v.setScale(2, java.math.RoundingMode.HALF_UP), 6) + "%"

@Composable
fun DiscountScreen(onBack: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(DiscountTab.APPLY) }
    ToolScaffold("Giảm giá", onBack) {
        ChoiceChips(DiscountTab.entries, tab, { it.label }) { tab = it }
        when (tab) {
            DiscountTab.APPLY -> ApplyTab()
            DiscountTab.PERCENT -> PercentTab()
            DiscountTab.ORIGINAL -> OriginalTab()
        }
    }
}

@Composable
private fun ApplyTab() {
    var price by remember { mutableStateOf("1000000") }
    var p1 by remember { mutableStateOf("20") }
    var p2 by remember { mutableStateOf("") }
    var off by remember { mutableStateOf("") }
    var vat by remember { mutableStateOf("") }
    NumberField(price, { price = it }, "Giá gốc", suffix = "₫")
    NumberField(p1, { p1 = it }, "Giảm", suffix = "%")
    NumberField(p2, { p2 = it }, "Giảm thêm (trên giá đã giảm)", suffix = "%")
    NumberField(off, { off = it }, "Voucher / giảm tiền mặt", suffix = "₫")
    NumberField(vat, { vat = it }, "VAT cộng thêm (nếu giá chưa gồm thuế)", suffix = "%")
    val base = VnNumber.parse(price) ?: run { Hint("Nhập giá gốc."); return }
    val percents = listOfNotNull(VnNumber.parse(p1), VnNumber.parse(p2))
    if (percents.any { it > BigDecimal(100) }) { ErrorText("Phần trăm giảm không quá 100%."); return }
    val r = Discount.apply(base, percents, VnNumber.parse(off) ?: BigDecimal.ZERO, VnNumber.parse(vat) ?: BigDecimal.ZERO)
    ResultCard {
        ResultLine("Phải trả", vnd(r.final), emphasize = true)
        ResultLine("Tiết kiệm", vnd(r.saved), note = "Tổng cộng giảm ${pct(r.effectivePercent)}")
        if (r.vat.signum() != 0) {
            ResultLine("Giá sau giảm (chưa VAT)", vnd(r.beforeVat))
            ResultLine("Tiền VAT", vnd(r.vat))
        }
    }
    if (percents.size == 2) Hint("Giảm ${VnNumber.format(percents[0])}% rồi giảm thêm ${VnNumber.format(percents[1])}% KHÔNG bằng giảm ${VnNumber.format(percents[0] + percents[1])}%: lần sau chỉ giảm trên giá còn lại.")
}

@Composable
private fun PercentTab() {
    var original by remember { mutableStateOf("") }
    var sale by remember { mutableStateOf("") }
    NumberField(original, { original = it }, "Giá gốc", suffix = "₫")
    NumberField(sale, { sale = it }, "Giá bán", suffix = "₫")
    val o = VnNumber.parse(original)
    val s = VnNumber.parse(sale)
    if (o == null || s == null) { Hint("Nhập cả giá gốc và giá bán."); return }
    val p = Discount.percentOff(o, s) ?: run { ErrorText("Giá gốc phải lớn hơn 0."); return }
    ResultCard {
        ResultLine(if (p.signum() >= 0) "Được giảm" else "Bị tăng giá", pct(p.abs()), emphasize = true)
        ResultLine("Chênh lệch", vnd(o.subtract(s).abs()))
    }
}

@Composable
private fun OriginalTab() {
    var sale by remember { mutableStateOf("") }
    var percent by remember { mutableStateOf("") }
    NumberField(sale, { sale = it }, "Giá sau giảm", suffix = "₫")
    NumberField(percent, { percent = it }, "Đã giảm", suffix = "%")
    val s = VnNumber.parse(sale)
    val p = VnNumber.parse(percent)
    if (s == null || p == null) { Hint("Nhập giá sau giảm và % đã giảm."); return }
    val o = Discount.originalFrom(s, p) ?: run { ErrorText("Phần trăm giảm phải nhỏ hơn 100%."); return }
    ResultCard {
        ResultLine("Giá gốc", vnd(o), emphasize = true)
        ResultLine("Số tiền được giảm", vnd(o.subtract(s)))
    }
}
