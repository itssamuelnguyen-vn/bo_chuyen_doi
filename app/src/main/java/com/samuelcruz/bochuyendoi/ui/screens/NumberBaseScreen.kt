package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.samuelcruz.bochuyendoi.core.numbase.NumberBase
import com.samuelcruz.bochuyendoi.data.Prefs
import com.samuelcruz.bochuyendoi.ui.Tool
import com.samuelcruz.bochuyendoi.ui.components.DetailCard
import com.samuelcruz.bochuyendoi.ui.components.DetailRow
import com.samuelcruz.bochuyendoi.ui.components.InfoNote
import com.samuelcruz.bochuyendoi.ui.components.InputCard
import com.samuelcruz.bochuyendoi.ui.components.ThinDivider
import com.samuelcruz.bochuyendoi.ui.components.ToolScaffold
import com.samuelcruz.bochuyendoi.ui.components.ToolTabs

private val COMMON = listOf(2, 8, 10, 16)
private val SHORT = mapOf(2 to "BIN", 8 to "OCT", 10 to "DEC", 16 to "HEX")

/** Hệ thống số: không dùng dấu chấm nghìn (hệ 16 có chữ A–F); nhị phân / hex nhóm theo 4 chữ số. */
@Composable
fun NumberBaseScreen(tool: Tool, prefs: Prefs, onBack: () -> Unit) {
    var text by remember { mutableStateOf(prefs.get("base.value", "255")) }
    var radix by remember { mutableIntStateOf(prefs.get("base.radix", "10").toIntOrNull()?.takeIf { it in COMMON } ?: 10) }
    var other by remember { mutableIntStateOf(prefs.get("base.other", "36").toIntOrNull()?.takeIf { it in 2..36 } ?: 36) }
    val value = NumberBase.parse(text, radix)

    ToolScaffold(tool.title, onBack, tool.icon, tool.accent) {
        InputCard {
            ToolTabs(COMMON, radix, { SHORT.getValue(it) }) { r ->
                // Đổi hệ của ô nhập: giữ nguyên giá trị, viết lại theo hệ mới.
                val v = NumberBase.parse(text, radix)
                radix = r
                text = v?.let { NumberBase.format(it, r) } ?: ""
                prefs.set("base.radix", r.toString()); prefs.set("base.value", text)
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = NumberBase.sanitize(it, radix); prefs.set("base.value", text) },
                label = { Text("Số hệ $radix (${SHORT[radix]})") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (radix <= 10) KeyboardType.Number else KeyboardType.Ascii,
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                ),
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    // Vài bàn phím số không có dấu trừ.
                    androidx.compose.material3.TextButton(onClick = {
                        text = if (text.startsWith("-")) text.substring(1) else "-$text"
                        prefs.set("base.value", text)
                    }) { Text("±", style = MaterialTheme.typography.titleLarge) }
                },
            )
        }
        if (value == null) return@ToolScaffold
        DetailCard("Kết quả") {
            COMMON.filter { it != radix }.forEachIndexed { i, b ->
                if (i > 0) ThinDivider()
                DetailRow("${SHORT[b]} · hệ $b", NumberBase.grouped(value, b), strong = true)
            }
        }
        DetailCard("Hệ khác (2–36)") {
            ToolTabs((2..36).toList(), other, { "Hệ $it" }) { other = it; prefs.set("base.other", it.toString()) }
            DetailRow("Hệ $other", NumberBase.format(value, other), strong = true)
        }
        InfoNote("Chỉ nhận số nguyên (có thể âm). Hệ 16 dùng chữ A–F, gõ tiền tố 0x / 0b cũng được. Cần ${value.abs().bitLength()} bit để lưu số này. Bấm một dòng để copy.")
    }
}
