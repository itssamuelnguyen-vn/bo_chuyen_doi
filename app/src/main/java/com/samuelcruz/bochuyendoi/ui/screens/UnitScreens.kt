package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.core.units.Temperature
import com.samuelcruz.bochuyendoi.core.units.UnitDef
import com.samuelcruz.bochuyendoi.core.units.UnitGroup
import com.samuelcruz.bochuyendoi.core.units.Units
import com.samuelcruz.bochuyendoi.data.Prefs
import com.samuelcruz.bochuyendoi.ui.Tool
import com.samuelcruz.bochuyendoi.ui.components.AllResultsCard
import com.samuelcruz.bochuyendoi.ui.components.ConvItem
import com.samuelcruz.bochuyendoi.ui.components.ConverterCard
import com.samuelcruz.bochuyendoi.ui.components.ErrorText
import com.samuelcruz.bochuyendoi.ui.components.InfoNote
import com.samuelcruz.bochuyendoi.ui.components.ToolScaffold
import com.samuelcruz.bochuyendoi.ui.components.UnitSheet

internal enum class Picking { FROM, TO }

private fun item(group: UnitGroup, u: UnitDef) = ConvItem(u.id, u.name, u.symbol, u.note, Units.sectionOf(group, u))

/** Đổi đơn vị trong một nhóm (độ dài, trọng lượng, diện tích, thể tích, tốc độ, thời gian, dữ liệu). */
@Composable
fun UnitGroupScreen(tool: Tool, group: UnitGroup, prefs: Prefs, onBack: () -> Unit) {
    val key = "unit.${group.id}"
    var raw by remember { mutableStateOf(prefs.get("$key.value", "1")) }
    var fromId by remember { mutableStateOf(prefs.get("$key.from", group.defaultFrom)) }
    var toId by remember { mutableStateOf(prefs.get("$key.to", group.defaultTo)) }
    var favorites by remember { mutableStateOf(prefs.getSet("fav.${group.id}")) }
    var picking by remember { mutableStateOf<Picking?>(null) }
    val from = group.unit(fromId)
    val to = group.unit(toId)
    val value = VnNumber.parse(raw)

    fun setRaw(r: String) { raw = r; prefs.set("$key.value", r) }
    fun setFrom(id: String) { fromId = id; prefs.set("$key.from", id) }
    fun setTo(id: String) { toId = id; prefs.set("$key.to", id) }

    ToolScaffold(tool.title, onBack, tool.icon, tool.accent) {
        ConverterCard(
            accent = tool.accent,
            raw = raw,
            onRaw = ::setRaw,
            from = item(group, from),
            to = item(group, to),
            result = value?.let { VnNumber.format(group.convert(it, from, to)) } ?: "",
            onPickFrom = { picking = Picking.FROM },
            onPickTo = { picking = Picking.TO },
            onSwap = {
                val converted = value?.let { group.convert(it, from, to) }
                val oldFrom = fromId
                setFrom(toId); setTo(oldFrom)
                converted?.let { VnNumber.toRaw(it) }?.let(::setRaw)   // số quá dài cho ô nhập: giữ nguyên
            },
        )
        if (value != null) {
            // Đã ghim lên đầu, rồi theo thứ tự của nhóm; bỏ hai đơn vị đang ở thẻ chính.
            val rows = group.units.filter { it.id != from.id && it.id != to.id }
                .sortedByDescending { it.id in favorites }
                .map { item(group, it) to VnNumber.format(group.convert(value, from, it)) }
            AllResultsCard("Đơn vị khác", tool.accent, rows, favorites, onToggleFavorite = { id ->
                favorites = if (id in favorites) favorites - id else favorites + id
                prefs.setSet("fav.${group.id}", favorites)
            }) { setTo(it.id) }
        }
        InfoNote("Bấm kết quả để copy. Bấm tên đơn vị (▾) để chọn đơn vị khác, ⇅ để đảo chiều. Ở danh sách bên dưới: bấm một dòng để đưa đơn vị đó lên thẻ chính, ★ để ghim lên đầu." +
            if (group.id == "area") " Sào, mẫu khác nhau theo miền: Bắc Bộ 1 sào = 360 m², Trung Bộ 1 sào = 497 m²." else "")
    }

    picking?.let { which ->
        UnitSheet(
            title = if (which == Picking.FROM) "Đổi từ" else "Đổi sang",
            items = group.units.map { item(group, it) },
            favorites = favorites,
            selected = if (which == Picking.FROM) fromId else toId,
            onPick = { picked ->
                if (which == Picking.FROM) setFrom(picked.id) else setTo(picked.id)
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

@Composable
fun TemperatureScreen(tool: Tool, prefs: Prefs, onBack: () -> Unit) {
    var raw by remember { mutableStateOf(prefs.get("temp.value", "37")) }
    var fromId by remember { mutableStateOf(prefs.get("temp.from", "C")) }
    var toId by remember { mutableStateOf(prefs.get("temp.to", "F")) }
    var picking by remember { mutableStateOf<Picking?>(null) }
    val items = Temperature.SCALES.map { ConvItem(it.id, it.name, it.symbol) }
    val from = items.firstOrNull { it.id == fromId } ?: items[0]
    val to = items.firstOrNull { it.id == toId } ?: items[1]
    val value = VnNumber.parse(raw)

    fun setRaw(r: String) { raw = r; prefs.set("temp.value", r) }

    ToolScaffold(tool.title, onBack, tool.icon, tool.accent) {
        ConverterCard(
            accent = tool.accent,
            raw = raw,
            onRaw = ::setRaw,
            from = from,
            to = to,
            result = value?.let { VnNumber.format(Temperature.convert(it, from.id, to.id), 10) } ?: "",
            onPickFrom = { picking = Picking.FROM },
            onPickTo = { picking = Picking.TO },
            onSwap = {
                value?.let { VnNumber.toRaw(Temperature.convert(it, from.id, to.id)) }?.let(::setRaw)
                fromId = to.id; toId = from.id
                prefs.set("temp.from", fromId); prefs.set("temp.to", toId)
            },
            allowNegative = true,
        )
        if (value != null) {
            if (Temperature.belowAbsoluteZero(value, from.id)) ErrorText("Thấp hơn độ không tuyệt đối (−273,15 °C): không có trong thực tế.")
            val rows = items.filter { it.id != from.id && it.id != to.id }.map { it to VnNumber.format(Temperature.convert(value, from.id, it.id), 10) }
            AllResultsCard("Thang đo khác", tool.accent, rows, favorites = null, onToggleFavorite = {}) { toId = it.id; prefs.set("temp.to", it.id) }
        }
        InfoNote("Bấm ± để đổi dấu (nhiệt độ âm). Thân nhiệt bình thường 36,5–37,5 °C; nước sôi 100 °C = 212 °F; 0 K = −273,15 °C.")
    }

    picking?.let { which ->
        UnitSheet(
            title = if (which == Picking.FROM) "Đổi từ" else "Đổi sang",
            items = items, favorites = emptySet(),
            selected = if (which == Picking.FROM) fromId else toId,
            onPick = { picked ->
                if (which == Picking.FROM) { fromId = picked.id; prefs.set("temp.from", picked.id) } else { toId = picked.id; prefs.set("temp.to", picked.id) }
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}
