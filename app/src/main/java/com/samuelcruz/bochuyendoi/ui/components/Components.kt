package com.samuelcruz.bochuyendoi.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.ui.theme.Accent

/**
 * Hiển thị chuỗi số thô với dấu chấm nghìn chèn ngay khi gõ (1234567 -> 1.234.567). Chỉ là lớp hiển thị: giá trị
 * thật của ô vẫn là chuỗi thô, con trỏ được ánh xạ qua lại nên xóa / sửa giữa chừng không bị lệch.
 */
object VnGroupingTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val grouped = VnNumber.group(raw)
        return TransformedText(
            AnnotatedString(grouped),
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int = VnNumber.rawToGrouped(raw, offset.coerceIn(0, raw.length)).coerceIn(0, grouped.length)
                override fun transformedToOriginal(offset: Int): Int = VnNumber.groupedToRaw(raw, offset.coerceIn(0, grouped.length)).coerceIn(0, raw.length)
            },
        )
    }
}

/**
 * Giá trị ô nhập số (chữ + con trỏ). Dùng TextFieldValue để tự đặt con trỏ sau khi làm sạch chữ (vd. gõ "," vào ô
 * trống thành "0," thì con trỏ phải đứng sau dấu phẩy). Khi [raw] đổi từ bên ngoài (đảo chiều, xóa, ±) thì đồng bộ
 * ngay trong lần vẽ đó (không trễ một khung hình).
 */
@Composable
fun rememberNumberValue(raw: String): androidx.compose.runtime.MutableState<androidx.compose.ui.text.input.TextFieldValue> {
    val state = remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(raw, androidx.compose.ui.text.TextRange(raw.length))) }
    val seen = remember { mutableStateOf(raw) }
    if (seen.value != raw) {
        seen.value = raw
        if (state.value.text != raw) state.value = androidx.compose.ui.text.input.TextFieldValue(raw, androidx.compose.ui.text.TextRange(raw.length))
    }
    return state
}

/** Áp một lần sửa (xem [VnNumber.edit]); null = bỏ qua phím. Chữ không đổi gì thì giữ nguyên (không phá IME). */
fun applyNumberEdit(
    old: androidx.compose.ui.text.input.TextFieldValue,
    new: androidx.compose.ui.text.input.TextFieldValue,
    allowNegative: Boolean,
    allowDecimal: Boolean = true,
    maxLength: Int = VnNumber.MAX_RAW_LENGTH,
): androidx.compose.ui.text.input.TextFieldValue? {
    if (new.text == old.text) return new   // chỉ di chuyển con trỏ / chọn chữ
    val sel = old.selection
    val oldSelection = if (sel.collapsed) null else sel.min until sel.max
    val (s, cursor) = VnNumber.edit(old.text, new.text, new.selection.end, allowNegative, allowDecimal, maxLength, oldSelection) ?: return null
    if (s == new.text) return new
    return androidx.compose.ui.text.input.TextFieldValue(s, androidx.compose.ui.text.TextRange(cursor))
}

/** Đổi dấu chuỗi thô (nút ±: vài bàn phím số không có dấu trừ). */
fun toggleSign(raw: String): String = if (raw.startsWith("-")) raw.substring(1) else "-$raw"

/** Ô nhập số kiểu Việt Nam: chỉ nhận chữ số + một dấu phẩy, tự chèn dấu chấm nghìn. [raw] là chuỗi thô. */
@Composable
fun NumberField(
    raw: String,
    onRaw: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    allowNegative: Boolean = false,
    allowDecimal: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    /** false cho ô hẹp (ngày / tháng): nút xóa chiếm hết chỗ chữ. */
    showClear: Boolean = true,
    /** Số chữ số tối đa (vd. 2 cho ngày): phím vượt quá bị bỏ qua, ô không bao giờ hiện khác giá trị đang tính. */
    maxLength: Int = VnNumber.MAX_RAW_LENGTH,
) {
    var tfv by rememberNumberValue(raw)
    OutlinedTextField(
        value = tfv,
        // Dài quá giới hạn: giữ giá trị cũ (không cắt bớt làm sai số).
        onValueChange = { new ->
            val before = tfv.text
            applyNumberEdit(tfv, new, allowNegative, allowDecimal, maxLength)?.let { tfv = it; if (it.text != before) onRaw(it.text) }
        },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        suffix = suffix?.let { s -> { Text(s) } },
        trailingIcon = if (showClear && raw.isNotEmpty()) ({ IconButton(onClick = { onRaw("") }) { Icon(Icons.Filled.Clear, "Xóa") } }) else null,
        visualTransformation = VnGroupingTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = imeAction),
        textStyle = MaterialTheme.typography.titleMedium,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Biểu tượng công cụ trong vòng tròn màu nhận diện. */
@Composable
fun ToolIcon(icon: ImageVector, accent: Accent, size: Int = 48) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(accent.container),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = accent.content, modifier = Modifier.size((size * 0.55f).dp)) }
}

/** Khung chung: thanh tiêu đề (biểu tượng + tên công cụ), nội dung cuộn được, chừa chỗ cho bàn phím. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolScaffold(
    title: String,
    onBack: () -> Unit,
    icon: ImageVector? = null,
    accent: Accent? = null,
    actions: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (icon != null && accent != null) {
                            ToolIcon(icon, accent, 36)
                            Spacer(Modifier.width(12.dp))
                        }
                        Text(title, fontWeight = FontWeight.SemiBold)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") } },
                actions = { actions() },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/**
 * Chọn chế độ: 2–3 lựa chọn với nhãn ngắn = nút phân đoạn (không có dấu ✓ để đủ chỗ cho chữ); nhãn dài hoặc nhiều lựa
 * chọn = tab cuộn ngang (chữ không bao giờ bị cắt).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ToolTabs(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val maxLabel = (if (options.size == 2) 11 else 8)
    if (options.size <= 3 && options.all { label(it).length <= maxLabel }) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, o ->
                SegmentedButton(
                    selected = o == selected,
                    onClick = { onSelect(o) },
                    shape = SegmentedButtonDefaults.itemShape(i, options.size),
                    icon = {},
                    label = { Text(label(o), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                )
            }
        }
    } else {
        SecondaryScrollableTabRow(
            selectedTabIndex = options.indexOf(selected).coerceAtLeast(0),
            edgePadding = 0.dp,
            containerColor = Color.Transparent,
        ) {
            options.forEach { o -> Tab(selected = o == selected, onClick = { onSelect(o) }, text = { Text(label(o)) }) }
        }
    }
}

/** Nhóm ô nhập trong một thẻ. */
@Composable
fun InputCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

/**
 * Kết quả chính: số to trên nền màu nhận diện, bấm để copy; [details] = các dòng chi tiết bên dưới.
 */
@Composable
fun SummaryCard(accent: Accent, label: String, value: String, note: String? = null, details: @Composable ColumnScope.() -> Unit = {}) {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(containerColor = accent.container),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.clickable { copy(context, value) }.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = accent.onContainer)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = accent.onContainer)
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = accent.onContainer) }
        }
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp), content = details)
    }
}

/** Một dòng chi tiết gọn: nhãn bên trái, giá trị bên phải; bấm để copy giá trị. */
@Composable
fun DetailRow(label: String, value: String, note: String? = null, strong: Boolean = false) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().clickable { copy(context, value) }.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = if (strong) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.End)
        }
        note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

/** Thẻ chứa các dòng chi tiết (kết quả phụ), ngăn bằng đường kẻ mảnh. */
@Composable
fun DetailCard(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            title?.let {
                Text(it, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 6.dp))
            }
            content()
        }
    }
}

@Composable
fun ThinDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

/** Ghi chú / giải thích thu gọn: bấm "ⓘ" mới mở, để màn hình không rối. */
@Composable
fun InfoNote(text: String, title: String = "Giải thích") {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.clip(RoundedCornerShape(12.dp)).clickable { open = !open }.padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AnimatedVisibility(open) {
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
        }
    }
}

@Composable
fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun ErrorText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}

@Composable
fun SectionTitle(text: String) {
    Spacer(Modifier.height(4.dp))
    Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Nút nhỏ copy (dùng trong thẻ chuyển đổi). */
@Composable
fun CopyButton(value: String) {
    val context = LocalContext.current
    IconButton(onClick = { copy(context, value) }) { Icon(Icons.Filled.ContentCopy, "Copy", modifier = Modifier.size(20.dp)) }
}

fun copy(context: Context, text: String) {
    val cm = context.getSystemService(ClipboardManager::class.java) ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Bộ Chuyển Đổi", text))
    // Android 13+ tự hiện thông báo khi copy.
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) Toast.makeText(context, "Đã copy $text", Toast.LENGTH_SHORT).show()
}
