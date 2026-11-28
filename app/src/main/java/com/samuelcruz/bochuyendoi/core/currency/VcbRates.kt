package com.samuelcruz.bochuyendoi.core.currency

import com.samuelcruz.bochuyendoi.core.format.FormatError
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.math.BigDecimal

/** Tỷ giá một ngoại tệ (VND cho 1 đơn vị). null = ngân hàng không niêm yết (vd. không mua tiền mặt DKK). */
@Serializable
data class Rate(
    val code: String,
    val name: String,
    val cash: String? = null,
    val transfer: String? = null,
    val sell: String? = null,
) {
    fun cashValue(): BigDecimal? = cash?.toBigDecimalOrNull()
    fun transferValue(): BigDecimal? = transfer?.toBigDecimalOrNull()
    fun sellValue(): BigDecimal? = sell?.toBigDecimalOrNull()
}

/** Bảng tỷ giá đã tải (lưu lại để dùng offline). [updated] = giờ Vietcombank ghi trên bảng, dạng chữ. */
@Serializable
data class RateTable(val updated: String, val fetchedAt: Long, val source: String, val rates: List<Rate>) {
    fun rate(code: String): Rate? = rates.firstOrNull { it.code == code }
}

/**
 * Tỷ giá Vietcombank (công khai, không cần khóa API; "chỉ để tham khảo, tối đa 1 lần / 5 phút"):
 *  - XML: https://portal.vietcombank.com.vn/Usercontrols/TVPortal.TyGia/pXML.aspx — số dạng "25,650.00", "-" = không có.
 *  - JSON (dự phòng): https://www.vietcombank.com.vn/api/exchangerates?date=yyyy-MM-dd — số dạng "25650.00",
 *    "0.00" = không có.
 * Cả hai không có tài liệu chính thức, có thể đổi: phân tích chặt, lỗi thì báo, không đoán.
 */
object VcbRates {
    const val XML_URL = "https://portal.vietcombank.com.vn/Usercontrols/TVPortal.TyGia/pXML.aspx"
    fun jsonUrl(isoDate: String) = "https://www.vietcombank.com.vn/api/exchangerates?date=$isoDate"
    const val MIN_INTERVAL_MS = 5 * 60_000L
    private const val MAX_RATES = 200

    /** Tên tiếng Việt cho các mã VCB niêm yết (tên trong file là tiếng Anh, viết hoa). */
    val VI_NAMES = mapOf(
        "USD" to "Đô la Mỹ", "EUR" to "Euro", "JPY" to "Yên Nhật", "GBP" to "Bảng Anh", "AUD" to "Đô la Úc",
        "CAD" to "Đô la Canada", "CHF" to "Franc Thụy Sĩ", "CNY" to "Nhân dân tệ", "HKD" to "Đô la Hồng Kông",
        "SGD" to "Đô la Singapore", "THB" to "Bạt Thái", "KRW" to "Won Hàn Quốc", "MYR" to "Ringgit Malaysia",
        "INR" to "Rupee Ấn Độ", "KWD" to "Dinar Kuwait", "SAR" to "Riyal Ả Rập Xê Út", "RUB" to "Rúp Nga",
        "DKK" to "Krone Đan Mạch", "NOK" to "Krone Na Uy", "SEK" to "Krona Thụy Điển",
    )

    private val EXRATE = Regex("<Exrate\\s+([^>]*?)/?>")
    private val ATTR = Regex("(\\w+)=\"([^\"]*)\"")
    private val DATETIME = Regex("<DateTime>([^<]*)</DateTime>")

    fun parseXml(xml: String, fetchedAt: Long): RateTable {
        val rates = EXRATE.findAll(xml).take(MAX_RATES).mapNotNull { m ->
            val a = ATTR.findAll(m.groupValues[1]).associate { it.groupValues[1] to it.groupValues[2] }
            val code = a["CurrencyCode"]?.trim()?.uppercase()?.takeIf { it.matches(Regex("[A-Z]{3}")) } ?: return@mapNotNull null
            Rate(code, a["CurrencyName"]?.trim().orEmpty(), xmlNumber(a["Buy"]), xmlNumber(a["Transfer"]), xmlNumber(a["Sell"]))
        }.toList().distinctBy { it.code }
        val updated = DATETIME.find(xml)?.groupValues?.get(1)?.trim().orEmpty().take(40)
        return checked(RateTable(updated, fetchedAt, "Vietcombank", rates))
    }

    /** "25,650.00" -> "25650.00"; "-" hoặc trống -> null. Chỉ nhận dạng số bình thường (không có số mũ, không quá lớn). */
    private fun xmlNumber(v: String?): String? {
        val t = v?.trim()?.replace(",", "") ?: return null
        if (t.isEmpty() || t == "-") return null
        return strictNumber(t)
    }

    private val PLAIN_NUMBER = Regex("\\d{1,9}(\\.\\d{1,8})?")

    /** Số dương dạng "12345.67" (tối đa 9 chữ số phần nguyên, 8 chữ số lẻ); khác đi = null. */
    private fun strictNumber(t: String): String? =
        t.takeIf { PLAIN_NUMBER.matches(it) }?.toBigDecimalOrNull()?.takeIf { it.signum() > 0 }?.toPlainString()

    /**
     * Bảng phải "hợp lý" mới được thay bảng đã lưu: có USD với giá chuyển khoản trong khoảng 1.000–1.000.000 VND.
     * Định dạng số của ngân hàng đổi (vd. "25.650,00") sẽ bị phát hiện ở đây thay vì âm thầm ra số sai.
     */
    private fun checked(t: RateTable): RateTable {
        val usd = t.rate("USD")?.transferValue()
        if (t.rates.isEmpty() || usd == null || usd < BigDecimal(1_000) || usd > BigDecimal(1_000_000)) {
            throw FormatError("Bảng tỷ giá không hợp lệ")
        }
        return t
    }

    fun parseJson(text: String, fetchedAt: Long): RateTable = try {
        val root = Json.parseToJsonElement(text).jsonObject
        val data = root["Data"]?.jsonArray ?: throw FormatError("Không đọc được bảng tỷ giá")
        val rates = data.take(MAX_RATES).mapNotNull { el ->
            val o = el as? kotlinx.serialization.json.JsonObject ?: return@mapNotNull null
            fun s(k: String) = (o[k] as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it.isString }?.content
            val code = s("currencyCode")?.trim()?.uppercase()?.takeIf { it.matches(Regex("[A-Z]{3}")) } ?: return@mapNotNull null
            fun num(k: String) = s(k)?.trim()?.let(::strictNumber)
            Rate(code, s("currencyName")?.trim().orEmpty().take(60), num("cash"), num("transfer"), num("sell"))
        }.distinctBy { it.code }
        val updated = (root["UpdatedDate"] as? kotlinx.serialization.json.JsonPrimitive)?.content.orEmpty().take(40)
        checked(RateTable(updated, fetchedAt, "Vietcombank", rates))
    } catch (e: FormatError) {
        throw e
    } catch (e: Exception) {
        // Sai cấu trúc JSON (mảng thay vì đối tượng, kiểu dữ liệu lạ...): báo "dữ liệu lạ", không phải "mất mạng".
        throw FormatError("Không đọc được bảng tỷ giá")
    }

    /** Loại tỷ giá dùng để đổi. */
    enum class Kind(val label: String, val note: String) {
        TRANSFER("Chuyển khoản", "Giá VCB mua chuyển khoản (bạn bán ngoại tệ, nhận VND qua tài khoản)"),
        CASH("Tiền mặt", "Giá VCB mua tiền mặt (bạn bán tiền mặt ngoại tệ)"),
        SELL("Bán ra", "Giá VCB bán (bạn mua ngoại tệ)"),
    }

    /** Tỷ giá loại [kind] (> 0), null nếu không có. Bảng lưu từ bản cũ có thể chứa "0": không bao giờ chia cho 0. */
    fun rateOf(r: Rate, kind: Kind): BigDecimal? = when (kind) {
        Kind.TRANSFER -> r.transferValue()
        Kind.CASH -> r.cashValue()
        Kind.SELL -> r.sellValue()
    }?.takeIf { it.signum() > 0 }

    /**
     * Đổi [amount] từ [from] sang [to] ("VND" hoặc mã ngoại tệ). null nếu thiếu tỷ giá cần dùng.
     *  - Có một bên là VND: dùng đúng loại tỷ giá [kind] đang chọn (quy đổi theo giá đó).
     *  - Hai ngoại tệ (vd. EUR → USD): như đổi thật ở ngân hàng: bán [from] cho ngân hàng (giá mua chuyển khoản, hoặc
     *    tiền mặt nếu đang chọn Tiền mặt) rồi mua [to] (giá bán ra).
     */
    fun convert(table: RateTable, amount: BigDecimal, from: String, to: String, kind: Kind): BigDecimal? {
        if (from == to) return amount
        val (fromKind, toKind) = legs(from, to, kind)
        val vnd = if (from == "VND") amount else rateOf(table.rate(from) ?: return null, fromKind)?.let { amount.multiply(it, VnNumber.MATH) } ?: return null
        if (to == "VND") return vnd
        val toRate = rateOf(table.rate(to) ?: return null, toKind) ?: return null
        return vnd.divide(toRate, VnNumber.MATH)
    }

    /**
     * Loại tỷ giá dùng cho từng phía. VND → ngoại tệ = bạn MUA ngoại tệ: luôn giá bán ra. Ngoại tệ → VND: theo [kind]
     * (Chuyển khoản / Tiền mặt = ngân hàng mua của bạn; Bán ra = giá để mua lượng ngoại tệ đó). Hai ngoại tệ: bán tiền
     * đi (giá mua CK hoặc TM) rồi mua tiền đến (giá bán ra).
     */
    fun legs(from: String, to: String, kind: Kind): Pair<Kind, Kind> = when {
        from == "VND" -> Kind.SELL to Kind.SELL
        to == "VND" -> kind to kind
        else -> (if (kind == Kind.CASH) Kind.CASH else Kind.TRANSFER) to Kind.SELL
    }

    fun displayName(r: Rate): String = VI_NAMES[r.code] ?: r.name.lowercase().replaceFirstChar { it.uppercase() }
}
