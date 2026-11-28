package com.samuelcruz.bochuyendoi.core.calc

/**
 * BMI = cân nặng (kg) / chiều cao² (m). Mặc định dùng ngưỡng cho người châu Á của WHO (khu vực Tây Thái Bình Dương,
 * 2000), Bộ Y tế Việt Nam cũng dùng: từ 23 là thừa cân, từ 25 là béo phì. Có ngưỡng quốc tế để so sánh.
 */
object Bmi {
    enum class Standard(val label: String) { ASIA("Châu Á (WHO 2000)"), WHO("Quốc tế (WHO)") }

    data class Band(val from: Double, val to: Double, val label: String)

    val ASIA = listOf(
        Band(0.0, 18.5, "Thiếu cân"),
        Band(18.5, 23.0, "Bình thường"),
        Band(23.0, 25.0, "Thừa cân"),
        Band(25.0, 30.0, "Béo phì độ I"),
        Band(30.0, Double.MAX_VALUE, "Béo phì độ II"),
    )
    val WHO = listOf(
        Band(0.0, 18.5, "Thiếu cân"),
        Band(18.5, 25.0, "Bình thường"),
        Band(25.0, 30.0, "Thừa cân"),
        Band(30.0, 35.0, "Béo phì độ I"),
        Band(35.0, 40.0, "Béo phì độ II"),
        Band(40.0, Double.MAX_VALUE, "Béo phì độ III"),
    )

    fun bands(s: Standard) = if (s == Standard.ASIA) ASIA else WHO

    /** null nếu số đo không hợp lý (chiều cao 50–250 cm, cân nặng 2–400 kg). */
    fun bmi(weightKg: Double, heightCm: Double): Double? {
        if (heightCm !in 50.0..250.0 || weightKg !in 2.0..400.0) return null
        val m = heightCm / 100
        return weightKg / (m * m)
    }

    fun band(bmi: Double, s: Standard): Band = bands(s).first { bmi < it.to }

    /** Cân nặng "bình thường" cho chiều cao này (kg, từ – đến). */
    fun healthyRange(heightCm: Double, s: Standard): Pair<Double, Double> {
        val m = heightCm / 100
        val normal = bands(s)[1]
        return normal.from * m * m to normal.to * m * m
    }
}
