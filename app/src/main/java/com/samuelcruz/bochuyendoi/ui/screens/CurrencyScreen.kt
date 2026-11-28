package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.samuelcruz.bochuyendoi.core.currency.RateTable
import com.samuelcruz.bochuyendoi.core.currency.VcbRates
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.data.Prefs
import com.samuelcruz.bochuyendoi.data.RatesRepository
import com.samuelcruz.bochuyendoi.ui.Tool
import com.samuelcruz.bochuyendoi.ui.components.AllResultsCard
import com.samuelcruz.bochuyendoi.ui.components.ConvItem
import com.samuelcruz.bochuyendoi.ui.components.ConverterCard
import com.samuelcruz.bochuyendoi.ui.components.ErrorText
import com.samuelcruz.bochuyendoi.ui.components.Hint
import com.samuelcruz.bochuyendoi.ui.components.InfoNote
import com.samuelcruz.bochuyendoi.ui.components.ToolScaffold
import com.samuelcruz.bochuyendoi.ui.components.ToolTabs
import com.samuelcruz.bochuyendoi.ui.components.UnitSheet
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DateFormat
import java.util.Date

private fun decimalsOf(code: String) = if (code == "VND" || code == "JPY" || code == "KRW") 0 else 2

/** Cờ quốc gia từ mã tiền (2 chữ đầu = mã nước), EUR = cờ châu Âu. */
fun flagOf(code: String): String {
    val country = when (code) { "EUR" -> "EU"; else -> code.take(2) }
    if (country.length != 2 || !country.all { it in 'A'..'Z' }) return ""
    return country.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}

private fun currencyItem(t: RateTable, code: String): ConvItem =
    if (code == "VND") ConvItem("VND", "Đồng Việt Nam", "${flagOf("VND")} VND", section = "")
    else ConvItem(code, t.rate(code)?.let(VcbRates::displayName) ?: code, "${flagOf(code)} $code", section = "")

@Composable
fun CurrencyScreen(tool: Tool, prefs: Prefs, rates: RatesRepository, onBack: () -> Unit) {
    val table by rates.table.collectAsState()
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var raw by remember { mutableStateOf(prefs.get("cur.value", "100")) }
    var from by remember { mutableStateOf(prefs.get("cur.from", "USD")) }
    var to by remember { mutableStateOf(prefs.get("cur.to", "VND")) }
    var kind by remember { mutableStateOf(runCatching { VcbRates.Kind.valueOf(prefs.get("cur.kind", "TRANSFER")) }.getOrDefault(VcbRates.Kind.TRANSFER)) }
    var favorites by remember { mutableStateOf(if (prefs.has("fav.currency")) prefs.getSet("fav.currency") else setOf("USD", "EUR", "JPY")) }
    var picking by remember { mutableStateOf<Picking?>(null) }

    fun refresh(auto: Boolean = false) {
        if (loading) return
        val wait = rates.waitMs()
        if (wait > 0) {
            // Tự tải khi mở màn hình: im lặng; người dùng bấm ⟳: báo phải chờ.
            if (!auto) error = "Vietcombank chỉ cho tải 5 phút một lần. Thử lại sau ${(wait + 59_999) / 60_000} phút."
            return
        }
        loading = true
        error = null
        scope.launch {
            try {
                rates.refresh()
            } catch (e: Exception) {
                error = e.message ?: "Không tải được tỷ giá"
            } finally {
                loading = false
            }
        }
    }
    // Mở màn hình: tải nếu chưa có bảng hoặc bảng đã cũ hơn 1 giờ.
    LaunchedEffect(Unit) {
        val t = table
        if (t == null || System.currentTimeMillis() - t.fetchedAt > 60 * 60_000L) refresh(auto = true)
    }

    ToolScaffold(tool.title, onBack, tool.icon, tool.accent, actions = {
        if (loading) CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
        else IconButton(onClick = { refresh() }) { Icon(Icons.Filled.Refresh, "Cập nhật tỷ giá") }
    }) {
        val t = table
        error?.let { ErrorText(it) }
        if (t == null) {
            Hint(if (loading) "Đang tải tỷ giá Vietcombank…" else "Chưa có tỷ giá. Lần đầu cần Internet để tải.")
            Button(onClick = { refresh() }, enabled = !loading) { Text("Tải tỷ giá") }
            return@ToolScaffold
        }
        val codes = listOf("VND") + t.rates.map { it.code }
        val fromCode = from.takeIf { it in codes } ?: "USD"
        val toCode = to.takeIf { it in codes && it != fromCode } ?: if (fromCode == "VND") "USD" else "VND"
        val amount = VnNumber.parse(raw)
        fun convert(target: String) = amount?.let { VcbRates.convert(t, it, fromCode, target, kind) }
        fun show(v: BigDecimal?, code: String) = v?.let { VnNumber.money(it, decimalsOf(code)) } ?: "—"

        ConverterCard(
            accent = tool.accent,
            raw = raw,
            onRaw = { raw = it; prefs.set("cur.value", it) },
            from = currencyItem(t, fromCode),
            to = currencyItem(t, toCode),
            result = if (amount == null) "" else show(convert(toCode), toCode),
            onPickFrom = { picking = Picking.FROM },
            onPickTo = { picking = Picking.TO },
            onSwap = {
                convert(toCode)?.let { VnNumber.toRaw(it.setScale(decimalsOf(toCode), RoundingMode.HALF_UP)) }?.let { raw = it; prefs.set("cur.value", it) }
                from = toCode; to = fromCode
                prefs.set("cur.from", from); prefs.set("cur.to", to)
            },
        )
        // Từ VND: luôn giá bán ra (không cần chọn). Hai ngoại tệ: chỉ chọn bán tiền đi theo chuyển khoản hay tiền mặt.
        val kinds = when {
            fromCode == "VND" -> emptyList()
            toCode == "VND" -> VcbRates.Kind.entries
            else -> listOf(VcbRates.Kind.TRANSFER, VcbRates.Kind.CASH)
        }
        if (kinds.isNotEmpty()) ToolTabs(kinds, if (kind in kinds) kind else kinds.first(), { it.label }) { kind = it; prefs.set("cur.kind", it.name) }
        // Đúng các tỷ giá mà phép đổi đang dùng.
        val (fromKind, toKind) = VcbRates.legs(fromCode, toCode, kind)
        val used = listOfNotNull(
            fromCode.takeIf { it != "VND" }?.let { c -> t.rate(c)?.let { VcbRates.rateOf(it, fromKind) }?.let { "1 $c = ${VnNumber.plain(it)} ₫ (${fromKind.label.lowercase()})" } },
            toCode.takeIf { it != "VND" }?.let { c -> t.rate(c)?.let { VcbRates.rateOf(it, toKind) }?.let { "1 $c = ${VnNumber.plain(it)} ₫ (${toKind.label.lowercase()})" } },
        )
        Hint(
            when {
                fromCode == "VND" -> "Đổi VND sang ngoại tệ = bạn mua ngoại tệ: dùng giá bán ra."
                toCode != "VND" -> "Đổi hai ngoại tệ: bán $fromCode cho ngân hàng rồi mua $toCode."
                else -> kind.note
            } + used.joinToString("") { " · $it" },
        )
        UpdatedLine(t)

        if (amount != null) {
            val rows = codes.filter { it != fromCode && it != toCode }
                .sortedByDescending { it == "VND" || it in favorites }
                .map { code -> currencyItem(t, code) to show(convert(code), code) }
            AllResultsCard("Tiền tệ khác", tool.accent, rows, favorites, onToggleFavorite = { code ->
                favorites = if (code in favorites) favorites - code else favorites + code
                prefs.setSet("fav.currency", favorites)
            }) { to = it.id; prefs.set("cur.to", it.id) }
        }
        InfoNote(
            "Tỷ giá Vietcombank, chỉ để tham khảo. Chuyển khoản / Tiền mặt = giá ngân hàng MUA ngoại tệ của bạn; Bán ra = giá bạn MUA " +
                "ngoại tệ từ ngân hàng. \"—\" = ngân hàng không niêm yết loại giá đó. App tự cập nhật khi mở nếu bảng cũ hơn 1 giờ " +
                "(tối đa 5 phút một lần); không có mạng thì dùng bảng đã lưu.",
        )
    }

    val t = table
    if (t != null) picking?.let { which ->
        val codes = listOf("VND") + t.rates.map { it.code }
        UnitSheet(
            title = if (which == Picking.FROM) "Đổi từ" else "Đổi sang",
            items = codes.map { currencyItem(t, it) },
            favorites = favorites,
            selected = if (which == Picking.FROM) from else to,
            onPick = { picked ->
                if (which == Picking.FROM) { from = picked.id; prefs.set("cur.from", picked.id) } else { to = picked.id; prefs.set("cur.to", picked.id) }
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

@Composable
private fun UpdatedLine(t: RateTable) {
    val fetched = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(t.fetchedAt))
    val ageDays = (System.currentTimeMillis() - t.fetchedAt) / (24 * 60 * 60_000L)
    Text(
        "Vietcombank: ${t.updated.ifBlank { "?" }} · tải lúc $fetched" + if (ageDays >= 1) " (đã cũ $ageDays ngày)" else "",
        style = MaterialTheme.typography.bodySmall,
        color = if (ageDays >= 1) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
