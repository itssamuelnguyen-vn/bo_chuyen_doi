package com.samuelcruz.bochuyendoi.core.finance

import com.samuelcruz.bochuyendoi.core.num.VnNumber
import java.math.BigDecimal
import java.time.LocalDate

/**
 * Lương Gross ↔ Net cho người lao động cư trú, hợp đồng từ 3 tháng (khấu trừ theo biểu lũy tiến).
 *
 * Quy định lưu theo ngày áp dụng ([RULES]); chọn bộ quy định theo tháng nhận lương:
 *  - Thuế TNCN biểu 5 bậc: Luật Thuế TNCN 109/2025/QH15 (áp dụng thu nhập tiền lương từ kỳ tính thuế 2026),
 *    Nghị định 253/2026/NĐ-CP.
 *  - Giảm trừ gia cảnh 15,5 triệu (bản thân) / 6,2 triệu (mỗi người phụ thuộc): Nghị quyết 110/2025/UBTVQH15,
 *    từ 01/01/2026.
 *  - Bảo hiểm người lao động: BHXH 8%, BHYT 1,5%, BHTN 1% (Luật BHXH 41/2024/QH15, Luật Việc làm 74/2025/QH15).
 *    Trần BHXH, BHYT = 20 × lương cơ sở (2.340.000 → 2.530.000 từ 01/07/2026, NĐ 161/2026/NĐ-CP);
 *    trần BHTN = 20 × lương tối thiểu vùng (NĐ 293/2025/NĐ-CP từ 01/01/2026; NĐ 399/2026/NĐ-CP từ 01/01/2027).
 *  - Người sử dụng lao động: BHXH 17,5% (14% hưu trí + 3% ốm đau thai sản + 0,5% TNLĐ-BNN), BHYT 3%, BHTN 1%;
 *    kinh phí công đoàn 2% (tùy chọn).
 * Khi luật đổi: thêm một phần tử vào [RULES], đừng sửa phần tử cũ.
 */
object SalaryVn {
    data class Bracket(val upTo: BigDecimal?, val ratePercent: BigDecimal)

    data class Rules(
        val from: LocalDate,
        val label: String,
        val baseSalary: BigDecimal,
        /** Lương tối thiểu vùng I–IV (tháng). */
        val regionalMinimum: List<BigDecimal>,
        val personalDeduction: BigDecimal,
        val dependentDeduction: BigDecimal,
        val brackets: List<Bracket>,
    ) {
        val socialCap: BigDecimal get() = baseSalary.multiply(BigDecimal(20))
        fun unemploymentCap(region: Int): BigDecimal = regionalMinimum[region - 1].multiply(BigDecimal(20))
    }

    private fun m(v: Long) = BigDecimal(v)
    private val FIVE_BRACKETS = listOf(
        Bracket(m(10_000_000), BigDecimal(5)),
        Bracket(m(30_000_000), BigDecimal(10)),
        Bracket(m(60_000_000), BigDecimal(20)),
        Bracket(m(100_000_000), BigDecimal(30)),
        Bracket(null, BigDecimal(35)),
    )
    private val REGION_2026 = listOf(m(5_310_000), m(4_730_000), m(4_140_000), m(3_700_000))
    private val REGION_2027 = listOf(m(5_700_000), m(5_080_000), m(4_450_000), m(4_040_000))

    val RULES = listOf(
        Rules(LocalDate.of(2026, 1, 1), "T1–T6/2026", m(2_340_000), REGION_2026, m(15_500_000), m(6_200_000), FIVE_BRACKETS),
        Rules(LocalDate.of(2026, 7, 1), "T7–T12/2026", m(2_530_000), REGION_2026, m(15_500_000), m(6_200_000), FIVE_BRACKETS),
        Rules(LocalDate.of(2027, 1, 1), "Từ 01/2027", m(2_530_000), REGION_2027, m(15_500_000), m(6_200_000), FIVE_BRACKETS),
    )

    fun rulesFor(date: LocalDate): Rules = RULES.lastOrNull { !date.isBefore(it.from) } ?: RULES.first()

    val EMPLOYEE_SOCIAL = BigDecimal("8")
    val EMPLOYEE_HEALTH = BigDecimal("1.5")
    val EMPLOYEE_UNEMPLOYMENT = BigDecimal("1")
    val EMPLOYER_SOCIAL = BigDecimal("17.5")
    val EMPLOYER_HEALTH = BigDecimal("3")
    val EMPLOYER_UNEMPLOYMENT = BigDecimal("1")
    val UNION_FEE = BigDecimal("2")

    data class Input(
        val gross: BigDecimal,
        val dependents: Int = 0,
        /** Vùng lương tối thiểu 1–4 (trần BHTN). */
        val region: Int = 1,
        /** Lương đóng bảo hiểm nếu khác lương gross (nhiều công ty đóng trên mức thấp hơn); null = bằng gross. */
        val insuranceSalary: BigDecimal? = null,
        /** Mặc định: quy định đang áp dụng hôm nay. */
        val rules: Rules = rulesFor(LocalDate.now()),
        val unionFee: Boolean = false,
    )

    data class Result(
        val gross: BigDecimal,
        val social: BigDecimal,
        val health: BigDecimal,
        val unemployment: BigDecimal,
        val deductions: BigDecimal,
        val taxable: BigDecimal,
        val tax: BigDecimal,
        val net: BigDecimal,
        /** Thuế theo từng bậc (bậc, thu nhập trong bậc, thuế). */
        val byBracket: List<Triple<Int, BigDecimal, BigDecimal>>,
        val employerSocial: BigDecimal,
        val employerHealth: BigDecimal,
        val employerUnemployment: BigDecimal,
        val employerUnion: BigDecimal,
    ) {
        val insurance: BigDecimal get() = social.add(health).add(unemployment)
        val employerCost: BigDecimal get() = gross.add(employerSocial).add(employerHealth).add(employerUnemployment).add(employerUnion)
    }

    private fun pct(base: BigDecimal, percent: BigDecimal) = vnd(base.multiply(percent, VnNumber.MATH).divide(BigDecimal(100), VnNumber.MATH))

    fun grossToNet(input: Input): Result {
        require(input.region in 1..4 && input.dependents in 0..50)
        val r = input.rules
        val insBase = (input.insuranceSalary ?: input.gross).max(BigDecimal.ZERO)
        val socialBase = insBase.min(r.socialCap)
        val unemploymentBase = insBase.min(r.unemploymentCap(input.region))
        val social = pct(socialBase, EMPLOYEE_SOCIAL)
        val health = pct(socialBase, EMPLOYEE_HEALTH)
        val unemployment = pct(unemploymentBase, EMPLOYEE_UNEMPLOYMENT)
        val deductions = r.personalDeduction.add(r.dependentDeduction.multiply(BigDecimal(input.dependents)))
        val taxable = input.gross.subtract(social).subtract(health).subtract(unemployment).subtract(deductions).max(BigDecimal.ZERO)
        val (tax, byBracket) = progressiveTax(taxable, r.brackets)
        val net = input.gross.subtract(social).subtract(health).subtract(unemployment).subtract(tax)
        return Result(
            gross = input.gross, social = social, health = health, unemployment = unemployment,
            deductions = deductions, taxable = taxable, tax = tax, net = net, byBracket = byBracket,
            employerSocial = pct(socialBase, EMPLOYER_SOCIAL),
            employerHealth = pct(socialBase, EMPLOYER_HEALTH),
            employerUnemployment = pct(unemploymentBase, EMPLOYER_UNEMPLOYMENT),
            employerUnion = if (input.unionFee) pct(socialBase, UNION_FEE) else BigDecimal.ZERO,
        )
    }

    /** Thuế lũy tiến từng phần: mỗi bậc chỉ đánh trên phần thu nhập nằm trong bậc đó. */
    fun progressiveTax(taxable: BigDecimal, brackets: List<Bracket>): Pair<BigDecimal, List<Triple<Int, BigDecimal, BigDecimal>>> {
        var lower = BigDecimal.ZERO
        var total = BigDecimal.ZERO
        val parts = ArrayList<Triple<Int, BigDecimal, BigDecimal>>()
        for ((i, b) in brackets.withIndex()) {
            if (taxable <= lower) break
            val upper = b.upTo ?: taxable
            val portion = taxable.min(upper).subtract(lower)
            val t = pct(portion, b.ratePercent)
            total = total.add(t)
            parts += Triple(i + 1, portion, t)
            lower = upper
        }
        return total to parts
    }

    /**
     * Net → Gross: tìm lương gross cho đúng số net mong muốn (net tăng theo gross nên chia đôi được; trần bảo hiểm
     * và các bậc thuế làm hàm gãy khúc nên không có công thức đóng gọn).
     */
    fun netToGross(targetNet: BigDecimal, input: Input): Result {
        val target = vnd(targetNet.max(BigDecimal.ZERO))
        // Net không bao giờ lớn hơn gross: gross = net là cận dưới; nếu đã đủ (không bảo hiểm, không thuế) thì xong.
        var lo = target
        val atLo = grossToNet(input.copy(gross = lo))
        if (atLo.net >= target) return atLo
        var hi = target.multiply(BigDecimal(2)).add(m(50_000_000))
        while (grossToNet(input.copy(gross = hi)).net < target) hi = hi.multiply(BigDecimal(2))
        // Chia đôi tới khi hai cận cách nhau 1 đồng: hi là gross nhỏ nhất cho net ≥ mục tiêu.
        while (hi.subtract(lo) > BigDecimal.ONE) {
            val mid = vnd(lo.add(hi).divide(BigDecimal(2), VnNumber.MATH))
            if (grossToNet(input.copy(gross = mid)).net < target) lo = mid else hi = mid
        }
        return grossToNet(input.copy(gross = hi))
    }
}
