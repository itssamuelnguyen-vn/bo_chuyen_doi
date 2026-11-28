package com.samuelcruz.bochuyendoi.data

import com.samuelcruz.bochuyendoi.core.currency.RateTable
import com.samuelcruz.bochuyendoi.core.currency.VcbRates
import com.samuelcruz.bochuyendoi.core.format.FormatError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneId

/**
 * Tải và lưu tỷ giá. Chỉ chỗ này dùng Internet. Bảng gần nhất được lưu trong SharedPreferences để dùng offline;
 * không tải lại trong vòng 5 phút (Vietcombank yêu cầu).
 */
class RatesRepository(private val prefs: Prefs) {
    private val json = Json { ignoreUnknownKeys = true }
    private val _table = MutableStateFlow(loadCached())
    val table: StateFlow<RateTable?> = _table.asStateFlow()

    private fun loadCached(): RateTable? =
        prefs.get(KEY, "").takeIf { it.isNotEmpty() }
            ?.let { runCatching { json.decodeFromString(RateTable.serializer(), it) }.getOrNull() }
            ?.let { t -> t.copy(rates = t.rates.distinctBy { it.code }) }

    /** Lần gần nhất Vietcombank TRẢ LỜI (kể cả lỗi HTTP): không gọi nhanh hơn 5 phút một lần. Mất mạng thì không tính. */
    @Volatile
    private var lastAttemptAt = 0L

    /** Còn phải chờ bao lâu (ms) mới được tải lại. Đồng hồ máy bị chỉnh lùi thì không bắt chờ quá 5 phút. */
    fun waitMs(now: Long = System.currentTimeMillis()): Long {
        val last = maxOf(_table.value?.fetchedAt ?: 0L, lastAttemptAt)
        return (last + VcbRates.MIN_INTERVAL_MS - now).coerceIn(0L, VcbRates.MIN_INTERVAL_MS)
    }

    /** Tải bảng mới (XML trước, JSON dự phòng). Ném lỗi với thông báo cho người dùng nếu thất bại. */
    suspend fun refresh(): RateTable = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val table = try {
            VcbRates.parseXml(get(VcbRates.XML_URL), now)
        } catch (first: Exception) {
            try {
                VcbRates.parseJson(get(VcbRates.jsonUrl(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toString())), now)
            } catch (second: Exception) {
                throw FormatError(
                    if (first is FormatError || second is FormatError) "Vietcombank trả về dữ liệu lạ, chưa đọc được tỷ giá."
                    else "Không tải được tỷ giá (mất mạng?). Đang dùng bảng đã lưu nếu có.",
                )
            }
        }
        prefs.set(KEY, json.encodeToString(RateTable.serializer(), table))
        _table.value = table
        table
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 15_000
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", "BoChuyenDoi/1.0 (Android)")
            val code = c.responseCode
            lastAttemptAt = System.currentTimeMillis()   // máy chủ đã trả lời: tính vào giới hạn 5 phút
            if (code != 200) throw java.io.IOException("HTTP $code")
            val out = ByteArrayOutputStream()
            c.inputStream.use { input ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > MAX_BYTES) throw FormatError("Dữ liệu tỷ giá quá lớn")
                }
            }
            return out.toString(Charsets.UTF_8.name())
        } finally {
            c.disconnect()
        }
    }

    companion object {
        private const val KEY = "rates.vcb"
        private const val MAX_BYTES = 1_000_000
    }
}
