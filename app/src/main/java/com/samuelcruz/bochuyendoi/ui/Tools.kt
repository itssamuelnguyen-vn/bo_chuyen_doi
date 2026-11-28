package com.samuelcruz.bochuyendoi.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.samuelcruz.bochuyendoi.ui.theme.Accent
import java.text.Normalizer

enum class Section(val title: String) { MONEY("Tiền & mua sắm"), MEASURE("Đo lường"), OTHER("Ngày & tính toán khác") }

/**
 * Các công cụ trên màn hình chính. [id] cũng là "route". [keywords] để ô tìm kiếm tìm theo đơn vị / việc cần làm
 * (gõ không dấu cũng được).
 */
enum class Tool(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Accent,
    val section: Section,
    val keywords: String,
) {
    CURRENCY("currency", "Ngoại tệ", "Tỷ giá Vietcombank", Icons.Filled.CurrencyExchange, Accent(Color(0xFF1E8E3E)), Section.MONEY,
        "tiền tệ tỷ giá đô usd euro yên won nhân dân tệ vietcombank đổi tiền"),
    FINANCE("finance", "Tài chính", "Vay, tiết kiệm, lương", Icons.Filled.AccountBalance, Accent(Color(0xFF3F51B5)), Section.MONEY,
        "vay trả góp lãi suất tiết kiệm gửi lương gross net thuế tncn bảo hiểm lạm phát"),
    DISCOUNT("discount", "Giảm giá", "%, giảm chồng, VAT", Icons.Filled.LocalOffer, Accent(Color(0xFFD81B60)), Section.MONEY,
        "sale khuyến mãi phần trăm voucher vat thuế"),
    LENGTH("length", "Độ dài", "m, km, inch, thước…", Icons.Filled.Straighten, Accent(Color(0xFF1E6FD9)), Section.MEASURE,
        "chiều dài mét cm mm km inch foot feet dặm mile hải lý thước tấc"),
    MASS("mass", "Trọng lượng", "kg, lạng, chỉ vàng…", Icons.Filled.MonitorWeight, Accent(Color(0xFFE8710A)), Section.MEASURE,
        "trọng lượng cân nặng kg gam lạng yến tạ tấn lượng chỉ vàng pound ounce"),
    AREA("area", "Diện tích", "m², ha, sào, công…", Icons.Filled.SquareFoot, Accent(Color(0xFF00897B)), Section.MEASURE,
        "đất mét vuông hecta sào mẫu công acre"),
    VOLUME("volume", "Thể tích", "lít, m³, gallon…", Icons.Filled.WaterDrop, Accent(Color(0xFF0097A7)), Section.MEASURE,
        "dung tích lít ml khối gallon cốc thìa"),
    TEMPERATURE("temperature", "Nhiệt độ", "°C, °F, K", Icons.Filled.Thermostat, Accent(Color(0xFFE53935)), Section.MEASURE,
        "độ c độ f celsius fahrenheit kelvin sốt"),
    SPEED("speed", "Tốc độ", "km/h, m/s, knot…", Icons.Filled.Speed, Accent(Color(0xFF8E24AA)), Section.MEASURE,
        "vận tốc km/h mph knot hải lý mach"),
    TIME("time", "Thời gian", "giây → thế kỷ", Icons.Filled.AccessTime, Accent(Color(0xFFC28A00)), Section.MEASURE,
        "giây phút giờ ngày tuần tháng năm"),
    DATA("data", "Dữ liệu", "KB, MB, GiB, Mbit…", Icons.Filled.SdStorage, Accent(Color(0xFF546E7A)), Section.MEASURE,
        "byte kb mb gb tb kib mib gib bit mbps dung lượng ổ cứng mạng"),
    DATE("date", "Ngày", "Khoảng cách, âm lịch", Icons.Filled.CalendarMonth, Accent(Color(0xFFEF6C00)), Section.OTHER,
        "lịch âm lịch dương lịch cộng ngày đếm ngày còn bao nhiêu ngày"),
    NUMBER_BASE("numbase", "Hệ đếm", "BIN, OCT, DEC, HEX", Icons.Filled.Numbers, Accent(Color(0xFF5E35B1)), Section.OTHER,
        "hệ thống số nhị phân thập lục phân hex binary bát phân"),
    BMI("bmi", "BMI", "Chỉ số cơ thể", Icons.Filled.FitnessCenter, Accent(Color(0xFF43A047)), Section.OTHER,
        "cân nặng chiều cao béo gầy sức khỏe");

    fun matches(query: String): Boolean {
        val q = fold(query)
        return q.isBlank() || fold("$title $subtitle $keywords").contains(q)
    }

    companion object {
        fun of(id: String?): Tool? = entries.firstOrNull { it.id == id }

        /** Bỏ dấu tiếng Việt, viết thường: "Lương" -> "luong". */
        fun fold(s: String): String =
            Normalizer.normalize(s.lowercase().replace('đ', 'd'), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").trim()
    }
}
