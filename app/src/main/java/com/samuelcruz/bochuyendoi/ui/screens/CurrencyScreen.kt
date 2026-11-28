package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.samuelcruz.bochuyendoi.core.currency.RateTable
import com.samuelcruz.bochuyendoi.core.currency.VcbRates
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.data.Prefs
import com.samuelcruz.bochuyendoi.data.RatesRepository
import com.samuelcruz.bochuyendoi.ui.components.ChoiceChips
import com.samuelcruz.bochuyendoi.ui.components.ErrorText
import com.samuelcruz.bochuyendoi.ui.components.Hint
import com.samuelcruz.bochuyendoi.ui.components.NumberField
import com.samuelcruz.bochuyendoi.ui.components.Picker
import com.samuelcruz.bochuyendoi.ui.components.SectionTitle
import com.samuelcruz.bochuyendoi.ui.components.ToolScaffold
import com.samuelcruz.bochuyendoi.ui.components.copy
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.DateFormat
import java.util.Date

private fun decimalsOf(code: String) = if (code == "VND" || code == "JPY" || code == "KRW") 0 else 2

private fun money(v: BigDecimal, code: String) = VnNumber.money(v, decimalsOf(code))

@Composable
fun CurrencyScreen(prefs: Prefs, rates: RatesRepository, onBack: () -> Unit) {
    val table by rates.table.collectAsState()
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var raw by remember { mutableStateOf(prefs.get("cur.value", "100")) }
    var from by remember { mutableStateOf(prefs.get("cur.from", "USD")) }
    var kind by remember { mutableStateOf(runCatching { VcbRates.Kind.valueOf(prefs.get("cur.kind", "TRANSFER")) }.getOrDefault(VcbRates.Kind.TRANSFER)) }
    var favorites by remember { mutableStateOf(prefs.getSet("fav.currency").ifEmpty { setOf("USD", "EUR", "JPY") }) }

    fun refresh(force: Boolean) {
        if (loading) return
        if (!force && table != null) return
        val wait = rates.waitMs()
        if (wait > 0) {
            error = "Vietcombank chỉ cho tải 5 phút một lần. Thử lại sau ${(wait + 59_999) / 60_000} phút."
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
        if (t == null || System.currentTimeMillis() - t.fetchedAt > 60 * 60_000L) refresh(force = true)
    }

    ToolScaffold("Ngoại tệ", onBack, actions = {
        if (loading) CircularProgressIndicator(Modifier.padding(12.dp))
        else IconButton(onClick = { refresh(force = true) }) { Icon(Icons.Filled.Refresh, "Cập nhật tỷ giá") }
    }) {
        val t = table
        error?.let { ErrorText(it) }
        if (t == null) {
            Hint(if (loading) "Đang tải tỷ giá Vietcombank…" else "Chưa có tỷ giá. Bấm ⟳ để tải (cần Internet lần đầu).")
            OutlinedButton(onClick = { refresh(force = true) }, enabled = !loading) { Text("Tải tỷ giá") }
            return@ToolScaffold
        }
        val codes = listOf("VND") + t.rates.map { it.code }
        val fromCode = from.takeIf { it in codes } ?: "USD"
        NumberField(raw, { raw = it; prefs.set("cur.value", it) }, "Số tiền", suffix = fromCode)
        Picker("Từ", codes, fromCode, { c -> if (c == "VND") "VND · Đồng Việt Nam" else "$c · ${t.rate(c)?.let(VcbRates::displayName)}" }, { from = it; prefs.set("cur.from", it) })
        ChoiceChips(VcbRates.Kind.entries, kind, { it.label }) { kind = it; prefs.set("cur.kind", it.name) }
        Hint(kind.note)
        UpdatedLine(t)

        val amount = VnNumber.parse(raw) ?: run { Hint("Nhập số tiền."); return@ToolScaffold }
        val targets = codes.filter { it != fromCode }.sortedByDescending { it == "VND" || it in favorites }
        targets.forEach { code ->
            val result = VcbRates.convert(t, amount, fromCode, code, kind)
            CurrencyRow(
                code = code,
                name = if (code == "VND") "Đồng Việt Nam" else t.rate(code)?.let(VcbRates::displayName).orEmpty(),
                value = result?.let { money(it, code) },
                rate = if (code == "VND") null else t.rate(code)?.let { VcbRates.rateOf(it, kind) }?.let { "1 $code = ${VnNumber.plain(it)} ₫" },
                favorite = if (code == "VND") null else code in favorites,
                onFavorite = {
                    favorites = if (code in favorites) favorites - code else favorites + code
                    prefs.setSet("fav.currency", favorites)
                },
                onUse = result?.let { r -> { raw = VnNumber.toRaw(r.setScale(decimalsOf(code), java.math.RoundingMode.HALF_UP)); from = code; prefs.set("cur.value", raw); prefs.set("cur.from", code) } },
            )
        }
        Hint("Tỷ giá Vietcombank chỉ để tham khảo; giá giao dịch thực tế có thể khác. \"—\" = ngân hàng không niêm yết loại tỷ giá này.")
    }
}

@Composable
private fun UpdatedLine(t: RateTable) {
    val fetched = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(t.fetchedAt))
    val ageMin = (System.currentTimeMillis() - t.fetchedAt) / 60_000
    Text(
        "Vietcombank cập nhật: ${t.updated.ifBlank { "?" }} · tải lúc $fetched" + if (ageMin > 24 * 60) " (đã cũ ${ageMin / (24 * 60)} ngày)" else "",
        style = MaterialTheme.typography.bodySmall,
        color = if (ageMin > 24 * 60) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CurrencyRow(code: String, name: String, value: String?, rate: String?, favorite: Boolean?, onFavorite: () -> Unit, onUse: (() -> Unit)?) {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth().clickable(enabled = value != null) { value?.let { copy(context, it) } }) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${value ?: "—"} $code", style = MaterialTheme.typography.titleMedium)
                Text(name + (rate?.let { " · $it" } ?: ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (favorite != null) {
                IconButton(onClick = onFavorite) { Icon(if (favorite) Icons.Filled.Star else Icons.Outlined.StarOutline, "Ghim") }
            }
            if (onUse != null) IconButton(onClick = onUse) { Icon(Icons.Filled.SwapVert, "Đổi từ tiền này") }
        }
    }
}
