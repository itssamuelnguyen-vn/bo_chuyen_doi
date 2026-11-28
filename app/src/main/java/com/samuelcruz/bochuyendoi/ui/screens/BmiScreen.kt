package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.samuelcruz.bochuyendoi.core.calc.Bmi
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

private fun one(v: Double) = VnNumber.plain(BigDecimal(v).setScale(1, java.math.RoundingMode.HALF_UP), keepScale = true)

@Composable
fun BmiScreen(prefs: Prefs, onBack: () -> Unit) {
    var weight by remember { mutableStateOf(prefs.get("bmi.weight", "")) }
    var height by remember { mutableStateOf(prefs.get("bmi.height", "")) }
    var standard by remember { mutableStateOf(if (prefs.get("bmi.std", "ASIA") == "WHO") Bmi.Standard.WHO else Bmi.Standard.ASIA) }
    ToolScaffold("BMI", onBack) {
        NumberField(weight, { weight = it; prefs.set("bmi.weight", it) }, "Cân nặng", suffix = "kg")
        NumberField(height, { height = it; prefs.set("bmi.height", it) }, "Chiều cao", suffix = "cm")
        ChoiceChips(Bmi.Standard.entries, standard, { it.label }) { standard = it; prefs.set("bmi.std", it.name) }
        val w = VnNumber.parse(weight)?.toDouble()
        val h = VnNumber.parse(height)?.toDouble()
        if (w == null || h == null) { Hint("Nhập cân nặng (kg) và chiều cao (cm)."); return@ToolScaffold }
        val bmi = Bmi.bmi(w, h) ?: run { ErrorText("Số đo chưa hợp lý (chiều cao 50–250 cm, cân nặng 2–400 kg)."); return@ToolScaffold }
        val band = Bmi.band(bmi, standard)
        val (lo, hi) = Bmi.healthyRange(h, standard)
        ResultCard {
            ResultLine("BMI", one(bmi), emphasize = true, note = band.label)
            ResultLine("Cân nặng bình thường cho chiều cao này", "${one(lo)} – ${one(hi)} kg")
            val diff = when {
                w < lo -> "Cần tăng khoảng ${one(lo - w)} kg"
                w > hi -> "Cần giảm khoảng ${one(w - hi)} kg"
                else -> null
            }
            diff?.let { ResultLine("So với mức bình thường", it) }
        }
        SectionTitle("Phân loại (${standard.label})")
        Bmi.bands(standard).forEach { b ->
            val range = if (b.to == Double.MAX_VALUE) "≥ ${one(b.from)}" else if (b.from == 0.0) "< ${one(b.to)}" else "${one(b.from)} – < ${one(b.to)}"
            Row(Modifier.fillMaxWidth()) {
                Text(b.label, Modifier.weight(1f), fontWeight = if (b == band) FontWeight.Bold else FontWeight.Normal,
                    color = if (b == band) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                Text(range, fontWeight = if (b == band) FontWeight.Bold else FontWeight.Normal)
            }
        }
        Hint("Người Việt Nam nên dùng ngưỡng châu Á (từ 23 là thừa cân). BMI không phân biệt cơ và mỡ; không áp dụng cho trẻ em dưới 18 tuổi, phụ nữ mang thai.")
    }
}
