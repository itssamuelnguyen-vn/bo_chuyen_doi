package com.samuelcruz.bochuyendoi.core.units

import com.samuelcruz.bochuyendoi.core.num.VnNumber
import java.math.BigDecimal

/** Một đơn vị: [factor] = bao nhiêu đơn vị gốc của nhóm (m, kg, m², lít, m/s, giây, byte). */
data class UnitDef(val id: String, val name: String, val symbol: String, val factor: BigDecimal, val note: String? = null)

/** Một nhóm đơn vị đổi được bằng phép nhân (mọi nhóm trừ nhiệt độ). */
class UnitGroup(val id: String, val title: String, val units: List<UnitDef>, val defaultFrom: String, val defaultTo: String) {
    fun unit(id: String): UnitDef = units.firstOrNull { it.id == id } ?: units.first()

    fun convert(value: BigDecimal, from: UnitDef, to: UnitDef): BigDecimal =
        if (from.id == to.id) value else value.multiply(from.factor, VnNumber.MATH).divide(to.factor, VnNumber.MATH)
}

private fun u(id: String, name: String, symbol: String, factor: String, note: String? = null) = UnitDef(id, name, symbol, BigDecimal(factor), note)

/**
 * Các nhóm đơn vị. Hệ số lấy theo định nghĩa chính xác (inch = 0,0254 m, pound = 0,45359237 kg, gallon Mỹ =
 * 3,785411784 lít...). Đơn vị cổ Việt Nam ghi rõ giá trị quy ước; sào / mẫu khác nhau theo miền.
 */
object Units {
    val LENGTH = UnitGroup(
        "length", "Độ dài",
        listOf(
            u("mm", "Milimét", "mm", "0.001"),
            u("cm", "Xentimét", "cm", "0.01"),
            u("dm", "Đềximét", "dm", "0.1"),
            u("m", "Mét", "m", "1"),
            u("km", "Kilômét", "km", "1000"),
            u("um", "Micrômét", "µm", "0.000001"),
            u("nm", "Nanômét", "nm", "0.000000001"),
            u("in", "Inch", "in", "0.0254"),
            u("ft", "Foot", "ft", "0.3048"),
            u("yd", "Yard", "yd", "0.9144"),
            u("mi", "Dặm Anh (mile)", "mi", "1609.344"),
            u("nmi", "Hải lý", "nmi", "1852"),
            u("thuoc", "Thước ta", "thước", "0.4", "cổ, 1 thước = 40 cm"),
            u("tac", "Tấc ta", "tấc", "0.04", "cổ, 1/10 thước = 4 cm"),
            u("truong", "Trượng", "trượng", "4", "cổ, 10 thước"),
            u("au", "Đơn vị thiên văn", "AU", "149597870700"),
            u("ly", "Năm ánh sáng", "ly", "9460730472580800"),
        ),
        "m", "cm",
    )

    val MASS = UnitGroup(
        "mass", "Trọng lượng",
        listOf(
            u("mg", "Miligam", "mg", "0.000001"),
            u("g", "Gam", "g", "0.001"),
            u("lang", "Lạng (chợ)", "lạng", "0.1", "1 lạng = 100 g"),
            u("kg", "Kilôgam (cân)", "kg", "1"),
            u("yen", "Yến", "yến", "10"),
            u("ta", "Tạ", "tạ", "100"),
            u("tan", "Tấn", "t", "1000"),
            u("luong", "Lượng / cây vàng", "lượng", "0.0375", "37,5 g"),
            u("chi", "Chỉ vàng", "chỉ", "0.00375", "3,75 g"),
            u("phanvang", "Phân vàng", "phân", "0.000375", "0,375 g"),
            u("ozt", "Ounce vàng (troy)", "ozt", "0.0311034768"),
            u("ct", "Carat", "ct", "0.0002"),
            u("lb", "Pound", "lb", "0.45359237"),
            u("oz", "Ounce", "oz", "0.028349523125"),
            u("st", "Stone", "st", "6.35029318"),
        ),
        "kg", "lb",
    )

    val AREA = UnitGroup(
        "area", "Diện tích",
        listOf(
            u("mm2", "Milimét vuông", "mm²", "0.000001"),
            u("cm2", "Xentimét vuông", "cm²", "0.0001"),
            u("m2", "Mét vuông", "m²", "1"),
            u("a", "A (are)", "a", "100"),
            u("ha", "Héc-ta", "ha", "10000"),
            u("km2", "Kilômét vuông", "km²", "1000000"),
            u("saobac", "Sào Bắc Bộ", "sào", "360", "360 m²"),
            u("maubac", "Mẫu Bắc Bộ", "mẫu", "3600", "10 sào = 3.600 m²"),
            u("thuocbac", "Thước Bắc Bộ", "thước", "24", "1/15 sào = 24 m²"),
            u("saotrung", "Sào Trung Bộ", "sào", "497", "497 m² (1/10 mẫu)"),
            u("mautrung", "Mẫu Trung Bộ", "mẫu", "4970", "4.970 m²"),
            u("cong", "Công đất Nam Bộ", "công", "1000", "công tầm nhỏ, 1.000 m²"),
            u("conglon", "Công tầm lớn", "công", "1296", "1.296 m²"),
            u("in2", "Inch vuông", "in²", "0.00064516"),
            u("ft2", "Foot vuông", "ft²", "0.09290304"),
            u("yd2", "Yard vuông", "yd²", "0.83612736"),
            u("acre", "Mẫu Anh (acre)", "ac", "4046.8564224"),
            u("mi2", "Dặm vuông", "mi²", "2589988.110336"),
        ),
        "m2", "saobac",
    )

    val VOLUME = UnitGroup(
        "volume", "Thể tích",
        listOf(
            u("ml", "Mililít", "ml", "0.001"),
            u("cl", "Xentilít", "cl", "0.01"),
            u("dl", "Đềxilít", "dl", "0.1"),
            u("l", "Lít", "l", "1"),
            u("m3", "Mét khối (khối)", "m³", "1000"),
            u("cm3", "Xentimét khối (cc)", "cm³", "0.001"),
            u("tsp", "Thìa cà phê (Mỹ)", "tsp", "0.00492892159375"),
            u("tbsp", "Thìa canh (Mỹ)", "tbsp", "0.01478676478125"),
            u("floz", "Fluid ounce (Mỹ)", "fl oz", "0.0295735295625"),
            u("cup", "Cốc (Mỹ)", "cup", "0.2365882365"),
            u("pt", "Pint (Mỹ)", "pt", "0.473176473"),
            u("qt", "Quart (Mỹ)", "qt", "0.946352946"),
            u("gal", "Gallon (Mỹ)", "gal", "3.785411784"),
            u("galuk", "Gallon (Anh)", "gal UK", "4.54609"),
            u("bbl", "Thùng dầu", "bbl", "158.987294928"),
            u("ft3", "Foot khối", "ft³", "28.316846592"),
            u("in3", "Inch khối", "in³", "0.016387064"),
        ),
        "l", "ml",
    )

    val SPEED = UnitGroup(
        "speed", "Tốc độ",
        listOf(
            u("kmh", "Kilômét / giờ", "km/h", "0.27777777777777777777777777777778"),
            u("ms", "Mét / giây", "m/s", "1"),
            u("mph", "Dặm / giờ", "mph", "0.44704"),
            u("kn", "Hải lý / giờ (knot)", "kn", "0.51444444444444444444444444444444"),
            u("fts", "Foot / giây", "ft/s", "0.3048"),
            u("mach", "Mach", "Mach", "343", "≈ 343 m/s (không khí 20 °C)"),
            u("c", "Tốc độ ánh sáng", "c", "299792458"),
        ),
        "kmh", "ms",
    )

    val TIME = UnitGroup(
        "time", "Thời gian",
        listOf(
            u("ns", "Nano giây", "ns", "0.000000001"),
            u("us", "Micro giây", "µs", "0.000001"),
            u("msec", "Mili giây", "ms", "0.001"),
            u("s", "Giây", "s", "1"),
            u("min", "Phút", "phút", "60"),
            u("h", "Giờ", "giờ", "3600"),
            u("d", "Ngày", "ngày", "86400"),
            u("wk", "Tuần", "tuần", "604800"),
            u("mo", "Tháng", "tháng", "2629746", "trung bình 30,44 ngày"),
            u("yr", "Năm", "năm", "31556952", "trung bình 365,2425 ngày"),
            u("dec", "Thập kỷ", "thập kỷ", "315569520"),
            u("cen", "Thế kỷ", "thế kỷ", "3155695200"),
        ),
        "h", "min",
    )

    val DATA = UnitGroup(
        "data", "Dữ liệu",
        listOf(
            u("bit", "Bit", "bit", "0.125"),
            u("B", "Byte", "B", "1"),
            u("KB", "Kilobyte", "KB", "1000", "1.000 byte"),
            u("MB", "Megabyte", "MB", "1000000"),
            u("GB", "Gigabyte", "GB", "1000000000"),
            u("TB", "Terabyte", "TB", "1000000000000"),
            u("PB", "Petabyte", "PB", "1000000000000000"),
            u("KiB", "Kibibyte", "KiB", "1024", "1.024 byte (Windows ghi \"KB\")"),
            u("MiB", "Mebibyte", "MiB", "1048576"),
            u("GiB", "Gibibyte", "GiB", "1073741824"),
            u("TiB", "Tebibyte", "TiB", "1099511627776"),
            u("kbit", "Kilobit", "kbit", "125"),
            u("Mbit", "Megabit", "Mbit", "125000", "tốc độ mạng \"Mbps\""),
            u("Gbit", "Gigabit", "Gbit", "125000000"),
        ),
        "GB", "GiB",
    )

    val ALL = listOf(LENGTH, MASS, AREA, VOLUME, SPEED, TIME, DATA)

    private val VIETNAMESE = setOf(
        "thuoc", "tac", "truong", "lang", "yen", "ta", "luong", "chi", "phanvang",
        "saobac", "maubac", "thuocbac", "saotrung", "mautrung", "cong", "conglon",
    )
    private val IMPERIAL = setOf(
        "in", "ft", "yd", "mi", "lb", "oz", "st", "in2", "ft2", "yd2", "acre", "mi2",
        "tsp", "tbsp", "floz", "cup", "pt", "qt", "gal", "galuk", "bbl", "ft3", "in3", "mph", "fts",
    )
    private val OTHER = setOf("au", "ly", "nmi", "kn", "ozt", "ct", "mach", "c")

    /** Nhóm hiển thị trong bảng chọn đơn vị ("" = không chia nhóm). */
    fun sectionOf(group: UnitGroup, unit: UnitDef): String = when {
        group.id == "time" -> ""
        group.id == "data" -> when {
            unit.id.endsWith("iB") -> "Nhị phân (1.024)"
            unit.id.contains("bit") -> "Bit (tốc độ mạng)"
            else -> "Thập phân (1.000)"
        }
        unit.id in VIETNAMESE -> "Việt Nam"
        unit.id in IMPERIAL -> "Anh – Mỹ"
        unit.id in OTHER -> "Khác"
        else -> "Hệ mét"
    }

    fun group(id: String): UnitGroup? = ALL.firstOrNull { it.id == id }
}

/** Nhiệt độ: không chỉ nhân mà còn cộng (0 °C = 32 °F = 273,15 K). */
object Temperature {
    data class Scale(val id: String, val name: String, val symbol: String)

    val SCALES = listOf(
        Scale("C", "Độ C (Celsius)", "°C"),
        Scale("F", "Độ F (Fahrenheit)", "°F"),
        Scale("K", "Kelvin", "K"),
        Scale("R", "Rankine", "°R"),
        Scale("Re", "Réaumur", "°Ré"),
    )

    private val K0 = BigDecimal("273.15")
    private val NINE = BigDecimal(9)
    private val FIVE = BigDecimal(5)
    private val FOUR = BigDecimal(4)
    private val F0 = BigDecimal(32)
    private val MC = VnNumber.MATH

    private fun toCelsius(v: BigDecimal, from: String): BigDecimal = when (from) {
        "C" -> v
        "F" -> v.subtract(F0).multiply(FIVE).divide(NINE, MC)
        "K" -> v.subtract(K0)
        "R" -> v.multiply(FIVE).divide(NINE, MC).subtract(K0)
        "Re" -> v.multiply(FIVE).divide(FOUR, MC)
        else -> v
    }

    private fun fromCelsius(c: BigDecimal, to: String): BigDecimal = when (to) {
        "C" -> c
        "F" -> c.multiply(NINE).divide(FIVE, MC).add(F0)
        "K" -> c.add(K0)
        "R" -> c.add(K0).multiply(NINE).divide(FIVE, MC)
        "Re" -> c.multiply(FOUR).divide(FIVE, MC)
        else -> c
    }

    fun convert(value: BigDecimal, from: String, to: String): BigDecimal = fromCelsius(toCelsius(value, from), to)

    /** Dưới độ không tuyệt đối (−273,15 °C) thì không có nghĩa vật lý. */
    fun belowAbsoluteZero(value: BigDecimal, from: String): Boolean = toCelsius(value, from) < K0.negate()
}
