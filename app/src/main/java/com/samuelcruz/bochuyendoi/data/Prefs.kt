package com.samuelcruz.bochuyendoi.data

import android.content.Context

/** Lưu lựa chọn gần nhất (đơn vị nguồn, giá trị đang nhập...) để mở lại app vẫn như cũ. Không có dữ liệu nhạy cảm. */
class Prefs(context: Context) {
    private val p = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)

    fun get(key: String, default: String): String = p.getString(key, default) ?: default
    fun set(key: String, value: String) = p.edit().putString(key, value).apply()

    fun has(key: String): Boolean = p.contains(key)

    fun getSet(key: String): Set<String> = p.getStringSet(key, emptySet()) ?: emptySet()
    fun setSet(key: String, value: Set<String>) = p.edit().putStringSet(key, value).apply()
}
