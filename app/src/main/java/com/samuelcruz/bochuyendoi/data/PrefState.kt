package com.samuelcruz.bochuyendoi.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

/** Trạng thái Compose tự lưu vào [Prefs] mỗi lần đổi: mở lại tab / app vẫn còn số đã nhập. */
private class PrefState(private val prefs: Prefs, private val key: String, default: String) : MutableState<String> {
    private val inner = mutableStateOf(prefs.get(key, default))
    override var value: String
        get() = inner.value
        set(v) {
            inner.value = v
            prefs.set(key, v)
        }
    override fun component1(): String = value
    override fun component2(): (String) -> Unit = { value = it }
}

@Composable
fun rememberPref(prefs: Prefs, key: String, default: String): MutableState<String> = remember(key) { PrefState(prefs, key, default) }
