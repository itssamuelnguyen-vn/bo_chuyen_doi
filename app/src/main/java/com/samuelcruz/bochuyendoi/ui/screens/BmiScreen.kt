package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samuelcruz.bochuyendoi.core.calc.Bmi
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.data.Prefs
import com.samuelcruz.bochuyendoi.ui.Tool
import com.samuelcruz.bochuyendoi.ui.components.DetailCard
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
import java.math.RoundingMode

private fun one(v: Double) = VnNumber.plain(BigDecimal(v).setScale(1, RoundingMode.HALF_UP), keepScale = true)

/** Màu từng mức: thiếu cân xanh dương, bình thường xanh lá, rồi vàng → cam → đỏ. */
private val BAND_COLORS = listOf(Color(0xFF42A5F5), Color(0xFF43A047), Color(0xFFFBC02D), Color(0xFFFB8C00), Color(0xFFE53935), Color(0xFFB71C1C))

@Composable
fun BmiScreen(tool: Tool, prefs: Prefs, onBack: () -> Unit) {
    var weight by remember { mutableStateOf(prefs.get("bmi.weight", "")) }
    var height by remember { mutableStateOf(prefs.get("bmi.height", "")) }
    var standard by remember { mutableStateOf(if (prefs.get("bmi.std", "ASIA") == "WHO") Bmi.Standard.WHO else Bmi.Standard.ASIA) }
    ToolScaffold(tool.title, onBack, tool.icon, tool.accent) {
        InputCard {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(weight, { weight = it; prefs.set("bmi.weight", it) }, "Cân nặng", Modifier.weight(1f), suffix = "kg")
                NumberField(height, { height = it; prefs.set("bmi.height", it) }, "Chiều cao", Modifier.weight(1f), suffix = "cm")
            }
            ToolTabs(Bmi.Standard.entries, standard, { it.label }) { standard = it; prefs.set("bmi.std", it.name) }
        }
        val w = VnNumber.parse(weight)?.toDouble()
        val h = VnNumber.parse(height)?.toDouble()
        if (w == null || h == null) { Hint("Nhập cân nặng (kg) và chiều cao (cm)."); return@ToolScaffold }
        val bmi = Bmi.bmi(w, h) ?: run { ErrorText("Số đo chưa hợp lý (chiều cao 50–250 cm, cân nặng 2–400 kg)."); return@ToolScaffold }
        val bands = Bmi.bands(standard)
        val band = Bmi.band(bmi, standard)
        val (lo, hi) = Bmi.healthyRange(h, standard)
        val advice = when {
            w < lo -> "Cần tăng khoảng ${one(lo - w)} kg để vào mức bình thường"
            w > hi -> "Cần giảm khoảng ${one(w - hi)} kg để vào mức bình thường"
            else -> "Cân nặng đang ở mức bình thường"
        }
        SummaryCard(tool.accent, "BMI", one(bmi), band.label) {
            BmiGauge(bmi, bands, band)
            DetailRow("Cân nặng bình thường", "${one(lo)} – ${one(hi)} kg", note = advice)
        }
        DetailCard("Phân loại theo ngưỡng ${if (standard == Bmi.Standard.ASIA) "châu Á" else "quốc tế"} (WHO)") {
            bands.forEachIndexed { i, b ->
                val range = if (b.to == Double.MAX_VALUE) "≥ ${one(b.from)}" else if (b.from == 0.0) "< ${one(b.to)}" else "${one(b.from)} – < ${one(b.to)}"
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.padding(top = 5.dp, end = 10.dp).size(10.dp).background(BAND_COLORS[i], androidx.compose.foundation.shape.CircleShape),
                    )
                    Text(b.label, Modifier.weight(1f), fontWeight = if (b == band) FontWeight.Bold else FontWeight.Normal)
                    Text(range, fontWeight = if (b == band) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        InfoNote("Người Việt Nam nên dùng ngưỡng châu Á (từ 23 là thừa cân, Bộ Y tế cũng dùng). BMI không phân biệt cơ và mỡ; không áp dụng cho trẻ em dưới 18 tuổi, phụ nữ mang thai, vận động viên.")
    }
}

/** Thanh màu các mức BMI (15–40) với vạch chỉ vị trí hiện tại. */
@Composable
private fun BmiGauge(bmi: Double, bands: List<Bmi.Band>, current: Bmi.Band) {
    val min = 15.0
    val max = 40.0
    val marker = MaterialTheme.colorScheme.onSurface
    Column(Modifier.padding(vertical = 8.dp)) {
        Canvas(Modifier.fillMaxWidth().height(28.dp)) {
            val barTop = 10.dp.toPx()
            val barH = 12.dp.toPx()
            fun x(v: Double) = ((v.coerceIn(min, max) - min) / (max - min) * size.width).toFloat()
            bands.forEachIndexed { i, b ->
                val left = x(b.from)
                val right = x(if (b.to == Double.MAX_VALUE) max else b.to)
                if (right > left) drawRoundRect(BAND_COLORS[i], Offset(left, barTop), Size(right - left, barH), CornerRadius(4.dp.toPx()))
            }
            val mx = x(bmi)
            drawRect(marker, Offset(mx - 1.5.dp.toPx(), 0f), Size(3.dp.toPx(), size.height))
        }
        Text("Bạn đang ở mức: ${current.label}", style = MaterialTheme.typography.bodySmall)
    }
}
