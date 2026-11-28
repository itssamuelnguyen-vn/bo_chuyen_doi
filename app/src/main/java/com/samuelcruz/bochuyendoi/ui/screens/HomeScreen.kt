package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.samuelcruz.bochuyendoi.core.currency.VcbRates
import com.samuelcruz.bochuyendoi.core.date.DateCalc
import com.samuelcruz.bochuyendoi.core.date.LunarCalendar
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.data.RatesRepository
import com.samuelcruz.bochuyendoi.ui.Section
import com.samuelcruz.bochuyendoi.ui.Tool
import com.samuelcruz.bochuyendoi.ui.components.ToolIcon
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Màn hình chính: thẻ "Hôm nay" (ngày dương / âm, tỷ giá USD, EUR), ô tìm công cụ, hàng "Dùng gần đây",
 * rồi các công cụ chia theo nhóm, 3 cột.
 */
@Composable
fun HomeScreen(rates: RatesRepository, recent: List<Tool>, onOpen: (Tool) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            full("title") {
                Text("Bộ Chuyển Đổi", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            }
            full("today") { TodayCard(rates) { onOpen(Tool.CURRENCY) } }
            full("search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Tìm: inch, lương, âm lịch, sào…") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, "Xóa") } },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotBlank()) {
                val found = Tool.entries.filter { it.matches(query) }
                if (found.isEmpty()) full("none") { Text("Không có công cụ nào khớp \"$query\"", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(found, key = { "q:${it.id}" }) { ToolTile(it) { onOpen(it) } }
                return@LazyVerticalGrid
            }
            if (recent.isNotEmpty()) {
                full("recent") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel("Dùng gần đây")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            recent.take(3).forEach { t ->
                                AssistChip(
                                    onClick = { onOpen(t) },
                                    label = { Text(t.title, maxLines = 1) },
                                    leadingIcon = { Icon(t.icon, null, tint = t.accent.content, modifier = Modifier.padding(0.dp)) },
                                    colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                )
                            }
                        }
                    }
                }
            }
            Section.entries.forEach { section ->
                full("s:${section.name}") { SectionLabel(section.title) }
                items(Tool.entries.filter { it.section == section }, key = { it.id }) { ToolTile(it) { onOpen(it) } }
            }
        }
    }
}

private fun LazyGridScope.full(key: String, content: @Composable () -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun ToolTile(tool: Tool, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ToolIcon(tool.icon, tool.accent, 48)
            Text(tool.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, minLines = 1)
        }
    }
}

private val DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Thẻ đầu trang: hôm nay (dương + âm lịch) và tỷ giá USD / EUR đã lưu (bấm để mở Ngoại tệ). */
@Composable
private fun TodayCard(rates: RatesRepository, onCurrency: () -> Unit) {
    var today by remember { mutableStateOf(LocalDate.now()) }
    // Mở lại app sau nửa đêm: cập nhật ngày.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        today = LocalDate.now()
        onPauseOrDispose { }
    }
    val lunar = remember(today) { LunarCalendar.solarToLunar(today) }
    val table by rates.table.collectAsState()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("${DateCalc.weekday(today)}, ${today.format(DMY)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(
                "Âm lịch ${lunar.day}/${lunar.month}${if (lunar.isLeap) " nhuận" else ""} · năm ${LunarCalendar.canChiYear(lunar.year)}",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            val t = table
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().clickable(onClick = onCurrency), verticalAlignment = Alignment.CenterVertically) {
                if (t == null) {
                    Text("Tỷ giá: bấm để tải từ Vietcombank", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                } else {
                    listOf("USD", "EUR").forEach { code ->
                        t.rate(code)?.let { VcbRates.rateOf(it, VcbRates.Kind.TRANSFER) }?.let { v ->
                            Text(
                                "${flagOf(code)} $code ${VnNumber.money(v)} ₫",
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(Modifier.width(16.dp))
                        }
                    }
                }
            }
        }
    }
}
