package com.samuelcruz.bochuyendoi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.samuelcruz.bochuyendoi.ui.Tool
import com.samuelcruz.bochuyendoi.ui.theme.Accent

/** Một lựa chọn trong bảng chọn đơn vị / tiền tệ. [badge] = ký hiệu ngắn (hoặc cờ + mã tiền). */
data class ConvItem(val id: String, val name: String, val badge: String, val note: String? = null, val section: String = "")

/** Nút đơn vị dạng viên thuốc: ký hiệu + mũi tên, bấm để mở bảng chọn. */
@Composable
private fun UnitButton(item: ConvItem, accent: Accent, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.widthIn(max = 160.dp),
    ) {
        Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(item.badge, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = accent.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(Icons.Filled.ArrowDropDown, "Chọn đơn vị", tint = accent.content)
        }
    }
}

/**
 * Thẻ chuyển đổi chính: "Từ" (ô nhập số to) và "Sang" (kết quả to), mỗi dòng một nút chọn đơn vị, nút ⇅ đảo chiều.
 * Bấm kết quả để copy.
 */
@Composable
fun ConverterCard(
    accent: Accent,
    raw: String,
    onRaw: (String) -> Unit,
    from: ConvItem,
    to: ConvItem,
    result: String,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
    onSwap: () -> Unit,
    allowNegative: Boolean = false,
) {
    val context = LocalContext.current
    var tfv by rememberNumberValue(raw)
    Card(
        colors = CardDefaults.cardColors(containerColor = accent.container),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text("Từ · ${from.name}", style = MaterialTheme.typography.labelLarge, color = accent.onContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (allowNegative) {
                    // Vài bàn phím số (vd. Samsung) không có dấu trừ.
                    TextButton(onClick = { onRaw(toggleSign(raw)) }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text("±", style = MaterialTheme.typography.titleLarge, color = accent.content)
                    }
                }
                BasicTextField(
                    value = tfv,
                    onValueChange = { new ->
                        val before = tfv.text
                        applyNumberEdit(tfv, new, allowNegative)?.let { tfv = it; if (it.text != before) onRaw(it.text) }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold, color = accent.onContainer),
                    cursorBrush = SolidColor(accent.content),
                    visualTransformation = VnGroupingTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    decorationBox = { inner ->
                        Box {
                            if (raw.isEmpty()) Text("0", style = MaterialTheme.typography.headlineMedium, color = accent.onContainer.copy(alpha = 0.35f))
                            inner()
                        }
                    },
                    modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                )
                UnitButton(from, accent, onPickFrom)
            }
            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).heightIn(min = 1.dp).background(accent.onContainer.copy(alpha = 0.15f)))
                FilledIconButton(
                    onClick = onSwap,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = accent.content, contentColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                ) { Icon(Icons.Filled.SwapVert, "Đảo chiều") }
            }
            Text("Sang · ${to.name}", style = MaterialTheme.typography.labelLarge, color = accent.onContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Không giới hạn số dòng: cắt bớt có thể làm mất phần "× 10ⁿ" và hiện sai giá trị.
                Text(
                    result,
                    style = if (result.length > 16) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent.onContainer,
                    modifier = Modifier.weight(1f).clickable(enabled = result.isNotEmpty() && result != "—") { copy(context, result) }.padding(vertical = 6.dp),
                )
                UnitButton(to, accent, onPickTo)
            }
        }
    }
}

/** Bảng chọn đơn vị trượt từ dưới lên: ô tìm kiếm (không dấu cũng được), mục đã ghim trên cùng, chia nhóm. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitSheet(title: String, items: List<ConvItem>, favorites: Set<String>, selected: String, onPick: (ConvItem) -> Unit, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Tìm đơn vị…") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
        }
        val q = Tool.fold(query)
        val shown = items.filter { q.isBlank() || Tool.fold("${it.name} ${it.badge} ${it.id} ${it.note.orEmpty()}").contains(q) }
        val groups = buildList {
            val fav = shown.filter { it.id in favorites }
            if (fav.isNotEmpty() && q.isBlank()) add("Đã ghim" to fav)
            shown.groupBy { it.section }.forEach { (s, list) -> add(s to list) }
        }
        LazyColumn(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
            groups.forEach { (section, list) ->
                if (section.isNotEmpty()) {
                    item(key = "h:$section") {
                        Text(section, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp))
                    }
                }
                items(list, key = { "$section:${it.id}" }) { item ->
                    val isSelected = item.id == selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(item) }
                            .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0f))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(item.badge, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(76.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.bodyLarge)
                            item.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
            }
            if (shown.isEmpty()) item { Text("Không tìm thấy", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

/**
 * Danh sách gọn "tất cả đơn vị": mỗi dòng ký hiệu + tên + kết quả; bấm dòng = đưa lên làm đơn vị "Sang",
 * ★ = ghim (lên đầu danh sách và bảng chọn).
 */
@Composable
fun AllResultsCard(
    title: String,
    accent: Accent,
    rows: List<Pair<ConvItem, String>>,
    favorites: Set<String>?,
    onToggleFavorite: (String) -> Unit,
    onSelect: (ConvItem) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp))
        rows.forEachIndexed { i, (item, value) ->
            if (i > 0) ThinDivider()
            Row(
                Modifier.fillMaxWidth().clickable { onSelect(item) }.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.widthIn(min = 52.dp).background(accent.container, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(item.badge, style = MaterialTheme.typography.labelLarge, color = accent.onContainer, maxLines = 1) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    Text(
                        item.name + (item.note?.let { " · $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (favorites != null) {
                    val fav = item.id in favorites
                    IconButton(onClick = { onToggleFavorite(item.id) }) {
                        Icon(
                            if (fav) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            if (fav) "Bỏ ghim" else "Ghim",
                            tint = if (fav) accent.content else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.size(6.dp))
    }
}
