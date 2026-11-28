package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.core.units.Temperature
import com.samuelcruz.bochuyendoi.core.units.UnitGroup
import com.samuelcruz.bochuyendoi.data.Prefs
import com.samuelcruz.bochuyendoi.ui.components.ErrorText
import com.samuelcruz.bochuyendoi.ui.components.Hint
import com.samuelcruz.bochuyendoi.ui.components.NumberField
import com.samuelcruz.bochuyendoi.ui.components.Picker
import com.samuelcruz.bochuyendoi.ui.components.ToolScaffold
import com.samuelcruz.bochuyendoi.ui.components.copy

/** Một dòng kết quả đổi đơn vị: tên + ký hiệu, giá trị; bấm = copy, ⇅ = lấy làm đơn vị nguồn, ★ = ghim lên đầu. */
@Composable
private fun UnitRow(name: String, symbol: String, note: String?, value: String, favorite: Boolean?, onFavorite: () -> Unit, onUse: () -> Unit) {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth().clickable { copy(context, value) }) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(value, style = MaterialTheme.typography.titleMedium)
                Text(
                    "$name ($symbol)" + (note?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (favorite != null) {
                IconButton(onClick = onFavorite) {
                    Icon(if (favorite) Icons.Filled.Star else Icons.Outlined.StarOutline, if (favorite) "Bỏ ghim" else "Ghim lên đầu")
                }
            }
            IconButton(onClick = onUse) { Icon(Icons.Filled.SwapVert, "Đổi từ đơn vị này") }
        }
    }
}

/** Đổi đơn vị trong một nhóm (độ dài, trọng lượng, diện tích, thể tích, tốc độ, thời gian, dữ liệu). */
@Composable
fun UnitGroupScreen(group: UnitGroup, prefs: Prefs, onBack: () -> Unit) {
    var raw by remember { mutableStateOf(prefs.get("unit.${group.id}.value", "1")) }
    var fromId by remember { mutableStateOf(prefs.get("unit.${group.id}.from", group.defaultFrom)) }
    var favorites by remember { mutableStateOf(prefs.getSet("fav.${group.id}")) }
    val from = group.unit(fromId)
    val value = VnNumber.parse(raw)

    fun setRaw(r: String) { raw = r; prefs.set("unit.${group.id}.value", r) }
    fun setFrom(id: String) { fromId = id; prefs.set("unit.${group.id}.from", id) }
    fun toggleFav(id: String) {
        favorites = if (id in favorites) favorites - id else favorites + id
        prefs.setSet("fav.${group.id}", favorites)
    }

    ToolScaffold(group.title, onBack) {
        NumberField(raw, ::setRaw, "Giá trị", suffix = from.symbol)
        Picker("Đơn vị", group.units, from, { "${it.name} (${it.symbol})" }, { setFrom(it.id) })
        from.note?.let { Hint("${from.name}: $it") }
        if (value == null) {
            Hint("Nhập một số để xem kết quả.")
            return@ToolScaffold
        }
        // Ghim lên đầu, rồi theo thứ tự của nhóm.
        val others = group.units.filter { it.id != from.id }.sortedByDescending { it.id in favorites }
        others.forEach { to ->
            val result = group.convert(value, from, to)
            UnitRow(to.name, to.symbol, to.note, VnNumber.format(result), to.id in favorites, { toggleFav(to.id) }) {
                setRaw(VnNumber.toRaw(result))
                setFrom(to.id)
            }
        }
        Hint("Bấm vào một dòng để copy. ⇅ = đổi từ đơn vị đó, ★ = ghim lên đầu.")
    }
}

@Composable
fun TemperatureScreen(prefs: Prefs, onBack: () -> Unit) {
    var raw by remember { mutableStateOf(prefs.get("temp.value", "37")) }
    var fromId by remember { mutableStateOf(prefs.get("temp.from", "C")) }
    val from = Temperature.SCALES.firstOrNull { it.id == fromId } ?: Temperature.SCALES.first()
    val value = VnNumber.parse(raw)

    ToolScaffold("Nhiệt độ", onBack) {
        NumberField(raw, { raw = it; prefs.set("temp.value", it) }, "Nhiệt độ", suffix = from.symbol, allowNegative = true)
        Picker("Thang đo", Temperature.SCALES, from, { it.name }, { fromId = it.id; prefs.set("temp.from", it.id) })
        if (value == null) {
            Hint("Nhập một số để xem kết quả (gõ dấu − cho nhiệt độ âm).")
            return@ToolScaffold
        }
        if (Temperature.belowAbsoluteZero(value, from.id)) ErrorText("Thấp hơn độ không tuyệt đối (−273,15 °C): không có trong thực tế.")
        Temperature.SCALES.filter { it.id != from.id }.forEach { to ->
            val result = Temperature.convert(value, from.id, to.id)
            UnitRow(to.name, to.symbol, null, VnNumber.format(result, 10), favorite = null, onFavorite = {}) {
                raw = VnNumber.toRaw(result); fromId = to.id
                prefs.set("temp.value", raw); prefs.set("temp.from", to.id)
            }
        }
        Hint("Thân nhiệt bình thường khoảng 36,5–37,5 °C. Nước sôi 100 °C = 212 °F.")
    }
}
