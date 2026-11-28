package com.samuelcruz.bochuyendoi.ui.screens

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.samuelcruz.bochuyendoi.core.numbase.NumberBase
import com.samuelcruz.bochuyendoi.data.Prefs
import com.samuelcruz.bochuyendoi.ui.components.ChoiceChips
import com.samuelcruz.bochuyendoi.ui.components.Hint
import com.samuelcruz.bochuyendoi.ui.components.Picker
import com.samuelcruz.bochuyendoi.ui.components.ResultCard
import com.samuelcruz.bochuyendoi.ui.components.ResultLine
import com.samuelcruz.bochuyendoi.ui.components.ToolScaffold

/** Hệ thống số: không dùng dấu chấm nghìn (hệ 16 có chữ A–F); nhị phân / hex nhóm theo 4 chữ số. */
@Composable
fun NumberBaseScreen(prefs: Prefs, onBack: () -> Unit) {
    var text by remember { mutableStateOf(prefs.get("base.value", "255")) }
    var radix by remember { mutableIntStateOf(prefs.get("base.radix", "10").toIntOrNull() ?: 10) }
    var other by remember { mutableIntStateOf(prefs.get("base.other", "36").toIntOrNull() ?: 36) }
    val value = NumberBase.parse(text, radix)

    ToolScaffold("Hệ thống số", onBack) {
        ChoiceChips(listOf(2, 8, 10, 16), radix.takeIf { it in listOf(2, 8, 10, 16) } ?: -1, { r -> NumberBase.COMMON.first { it.radix == r }.name.substringAfter("(").dropLast(1) }) { r ->
            // Đổi hệ của ô nhập: giữ nguyên giá trị, viết lại theo hệ mới.
            val v = NumberBase.parse(text, radix)
            radix = r
            text = v?.let { NumberBase.format(it, r) } ?: ""
            prefs.set("base.radix", r.toString()); prefs.set("base.value", text)
        }
        OutlinedTextField(
            value = text,
            onValueChange = { text = NumberBase.sanitize(it, radix); prefs.set("base.value", text) },
            label = { Text("Số hệ $radix") },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (radix <= 10) KeyboardType.Number else KeyboardType.Ascii,
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Hint(if (radix <= 10) "Chỉ nhận chữ số 0–${radix - 1}." else "Chữ số 0–9 và chữ A–${'A' + radix - 11}. Có thể gõ tiền tố 0x / 0b.")
        if (value == null) return@ToolScaffold
        ResultCard {
            NumberBase.COMMON.filter { it.radix != radix }.forEach { b ->
                ResultLine(b.name, NumberBase.grouped(value, b.radix))
            }
            ResultLine("Hệ $other", NumberBase.format(value, other))
        }
        Picker("Hệ khác", (2..36).toList(), other, { "Hệ $it" }, { other = it; prefs.set("base.other", it.toString()) })
        Hint("Số bit cần để lưu: ${value.abs().bitLength()} bit. Bấm vào một dòng để copy.")
    }
}
