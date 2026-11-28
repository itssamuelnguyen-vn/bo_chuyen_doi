package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.samuelcruz.bochuyendoi.core.calc.Discount
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.ui.Tool
import com.samuelcruz.bochuyendoi.data.Prefs
import com.samuelcruz.bochuyendoi.data.rememberPref
import com.samuelcruz.bochuyendoi.ui.components.DetailRow
import com.samuelcruz.bochuyendoi.ui.components.ErrorText
import com.samuelcruz.bochuyendoi.ui.components.Hint
import com.samuelcruz.bochuyendoi.ui.components.InfoNote
import com.samuelcruz.bochuyendoi.ui.components.InputCard
import com.samuelcruz.bochuyendoi.ui.components.NumberField
import com.samuelcruz.bochuyendoi.ui.components.SummaryCard
import com.samuelcruz.bochuyendoi.ui.components.ToolScaffold
import com.samuelcruz.bochuyendoi.ui.components.ToolTabs
import java.math.BigDecimal

private enum class DiscountTab(val label: String) { APPLY("Sau giảm"), PERCENT("% giảm"), ORIGINAL("Giá gốc") }

private fun vnd(v: BigDecimal) = VnNumber.money(v) + " ₫"
private fun pct(v: BigDecimal) = VnNumber.format(v.setScale(2, java.math.RoundingMode.HALF_UP), 6) + "%"

@Composable
fun DiscountScreen(tool: Tool, prefs: Prefs, onBack: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(DiscountTab.APPLY) }
    ToolScaffold(tool.title, onBack, tool.icon, tool.accent) {
        ToolTabs(DiscountTab.entries, tab, { it.label }) { tab = it }
        when (tab) {
            DiscountTab.APPLY -> ApplyTab(tool, prefs)
            DiscountTab.PERCENT -> PercentTab(tool, prefs)
            DiscountTab.ORIGINAL -> OriginalTab(tool, prefs)
        }
    }
}

@Composable
private fun ApplyTab(tool: Tool, prefs: Prefs) {
    var price by rememberPref(prefs, "disc.price", "1000000")
    var p1 by rememberPref(prefs, "disc.p1", "20")
    var p2 by rememberPref(prefs, "disc.p2", "")
    var off by rememberPref(prefs, "disc.off", "")
    var vat by rememberPref(prefs, "disc.vat", "")
    InputCard {
        NumberField(price, { price = it }, "Giá gốc", suffix = "₫")
        NumberField(p1, { p1 = it }, "Giảm", suffix = "%")
        NumberField(p2, { p2 = it }, "Giảm thêm (trên giá đã giảm)", suffix = "%")
        NumberField(off, { off = it }, "Voucher / giảm tiền mặt", suffix = "₫")
        NumberField(vat, { vat = it }, "VAT cộng thêm", suffix = "%")
    }
    val base = VnNumber.parse(price) ?: run { Hint("Nhập giá gốc."); return }
    val percents = listOfNotNull(VnNumber.parse(p1), VnNumber.parse(p2))
    if (percents.any { it > BigDecimal(100) }) { ErrorText("Phần trăm giảm không quá 100%."); return }
    val r = Discount.apply(base, percents, VnNumber.parse(off) ?: BigDecimal.ZERO, VnNumber.parse(vat) ?: BigDecimal.ZERO)
    SummaryCard(tool.accent, "Phải trả", vnd(r.final), "Tiết kiệm ${vnd(r.saved)} (giảm tổng cộng ${pct(r.effectivePercent)})") {
        if (r.vat.signum() != 0) {
            DetailRow("Giá sau giảm (chưa VAT)", vnd(r.beforeVat))
            DetailRow("Tiền VAT", vnd(r.vat))
        }
    }
    InfoNote("Giảm 20% rồi giảm thêm 10% KHÔNG bằng giảm 30%: lần sau chỉ giảm trên giá còn lại (thực tế giảm 28%). Voucher trừ sau cùng; VAT cộng trên giá sau giảm (khi giá niêm yết chưa gồm thuế).")
}

@Composable
private fun PercentTab(tool: Tool, prefs: Prefs) {
    var original by rememberPref(prefs, "disc.original", "")
    var sale by rememberPref(prefs, "disc.sale", "")
    InputCard {
        NumberField(original, { original = it }, "Giá gốc", suffix = "₫")
        NumberField(sale, { sale = it }, "Giá bán", suffix = "₫")
    }
    val o = VnNumber.parse(original)
    val s = VnNumber.parse(sale)
    if (o == null || s == null) { Hint("Nhập cả giá gốc và giá bán."); return }
    val p = Discount.percentOff(o, s) ?: run { ErrorText("Giá gốc phải lớn hơn 0."); return }
    SummaryCard(tool.accent, if (p.signum() >= 0) "Được giảm" else "Bị tăng giá", pct(p.abs()), "Chênh lệch ${vnd(o.subtract(s).abs())}")
}

@Composable
private fun OriginalTab(tool: Tool, prefs: Prefs) {
    var sale by rememberPref(prefs, "disc.sale", "")
    var percent by rememberPref(prefs, "disc.percent", "")
    InputCard {
        NumberField(sale, { sale = it }, "Giá sau giảm", suffix = "₫")
        NumberField(percent, { percent = it }, "Đã giảm", suffix = "%")
    }
    val s = VnNumber.parse(sale)
    val p = VnNumber.parse(percent)
    if (s == null || p == null) { Hint("Nhập giá sau giảm và % đã giảm."); return }
    val o = Discount.originalFrom(s, p) ?: run { ErrorText("Phần trăm giảm phải nhỏ hơn 100%."); return }
    SummaryCard(tool.accent, "Giá gốc", vnd(o), "Được giảm ${vnd(o.subtract(s))}")
}
