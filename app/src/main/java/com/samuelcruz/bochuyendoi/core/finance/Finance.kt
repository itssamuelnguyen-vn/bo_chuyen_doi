package com.samuelcruz.bochuyendoi.core.finance

import com.samuelcruz.bochuyendoi.core.num.VnNumber
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

private val MC: MathContext = VnNumber.MATH
private val HUNDRED = BigDecimal(100)
private val TWELVE = BigDecimal(12)

/** Một dòng lịch trả nợ. */
data class Installment(val month: Int, val principal: BigDecimal, val interest: BigDecimal, val payment: BigDecimal, val balance: BigDecimal)

data class LoanPlan(val rows: List<Installment>) {
    val totalInterest: BigDecimal get() = rows.fold(BigDecimal.ZERO) { a, r -> a.add(r.interest) }
    val totalPaid: BigDecimal get() = rows.fold(BigDecimal.ZERO) { a, r -> a.add(r.payment) }
    val firstPayment: BigDecimal get() = rows.firstOrNull()?.payment ?: BigDecimal.ZERO
    val lastPayment: BigDecimal get() = rows.lastOrNull()?.payment ?: BigDecimal.ZERO
}

/**
 * Vay / trả góp. Lãi suất nhập theo %/năm, tính lãi theo tháng (lãi năm / 12), như cách ngân hàng Việt Nam thường
 * báo. Số tiền làm tròn tới đồng; dòng cuối trả nốt phần lẻ để dư nợ về đúng 0.
 */
object Loan {
    enum class Method(val label: String, val note: String) {
        ANNUITY("Dư nợ giảm dần, trả đều", "Mỗi tháng trả cùng một số tiền (gốc tăng dần, lãi giảm dần)"),
        EQUAL_PRINCIPAL("Dư nợ giảm dần, gốc đều", "Gốc chia đều, lãi tính trên dư nợ còn lại: tháng đầu trả nhiều nhất"),
        FLAT("Lãi phẳng (trên dư nợ ban đầu)", "Lãi tính trên toàn bộ số vay suốt kỳ hạn, hay gặp ở vay tiêu dùng / trả góp: lãi thực cao hơn nhiều"),
    }

    const val MAX_MONTHS = 600

    fun plan(principal: BigDecimal, annualPercent: BigDecimal, months: Int, method: Method): LoanPlan {
        require(months in 1..MAX_MONTHS)
        val r = annualPercent.divide(HUNDRED, MC).divide(TWELVE, MC)   // lãi tháng
        val rows = ArrayList<Installment>(months)
        var balance = principal
        when (method) {
            Method.ANNUITY -> {
                val pay = annuityPayment(principal, r, months)
                val payRounded = vnd(pay)
                for (m in 1..months) {
                    val interest = vnd(balance.multiply(r, MC))
                    var p = payRounded.subtract(interest)
                    if (m == months || p > balance) p = balance
                    balance = balance.subtract(p)
                    rows += Installment(m, p, interest, p.add(interest), balance)
                }
            }
            Method.EQUAL_PRINCIPAL -> {
                val p = vnd(principal.divide(BigDecimal(months), MC))
                for (m in 1..months) {
                    val interest = vnd(balance.multiply(r, MC))
                    val pp = if (m == months) balance else p.min(balance)
                    balance = balance.subtract(pp)
                    rows += Installment(m, pp, interest, pp.add(interest), balance)
                }
            }
            Method.FLAT -> {
                val p = vnd(principal.divide(BigDecimal(months), MC))
                val interest = vnd(principal.multiply(r, MC))
                for (m in 1..months) {
                    val pp = if (m == months) balance else p.min(balance)
                    balance = balance.subtract(pp)
                    rows += Installment(m, pp, interest, pp.add(interest), balance)
                }
            }
        }
        return LoanPlan(rows)
    }

    /** P × r / (1 − (1 + r)^−n); lãi 0 (hoặc nhỏ tới mức (1 + r)^n làm tròn bằng 1) = chia đều gốc. */
    private fun annuityPayment(principal: BigDecimal, r: BigDecimal, months: Int): BigDecimal {
        if (r.signum() == 0) return principal.divide(BigDecimal(months), MC)
        val pow = BigDecimal.ONE.add(r).pow(months, MC)
        val denominator = pow.subtract(BigDecimal.ONE)
        if (denominator.signum() == 0) return principal.divide(BigDecimal(months), MC)
        return principal.multiply(r, MC).multiply(pow, MC).divide(denominator, MC)
    }

    /**
     * Lãi suất năm tương đương theo dư nợ giảm dần (APR) của khoản vay lãi phẳng: cùng số tiền trả mỗi tháng thì lãi
     * dư nợ giảm dần là bao nhiêu %/năm. Tìm bằng chia đôi.
     */
    fun flatToReducingAnnualPercent(flatAnnualPercent: BigDecimal, months: Int): BigDecimal {
        // Không làm tròn tới đồng ở đây (số tiền vay lớn, so sánh chính xác).
        val principal = BigDecimal("1000000000000")
        val r0 = flatAnnualPercent.divide(HUNDRED, MC).divide(TWELVE, MC)
        val pay = principal.divide(BigDecimal(months), MC).add(principal.multiply(r0, MC))
        var lo = BigDecimal.ZERO
        var hi = BigDecimal(500)
        repeat(60) {
            val mid = lo.add(hi).divide(BigDecimal(2), MC)
            val annuity = annuityPayment(principal, mid.divide(HUNDRED, MC).divide(TWELVE, MC), months)
            if (annuity < pay) lo = mid else hi = mid
        }
        return lo.setScale(2, RoundingMode.HALF_UP)
    }
}

/**
 * Tiết kiệm. Ngân hàng Việt Nam tính lãi có kỳ hạn theo số ngày thực / 365; ở đây xấp xỉ theo tháng (lãi năm × số
 * tháng / 12), chênh lệch vài đồng. Thuế thu nhập từ lãi tiền gửi hiện được miễn.
 */
object Savings {
    data class Row(val period: Int, val interest: BigDecimal, val balance: BigDecimal)

    data class Result(val interest: BigDecimal, val total: BigDecimal, val deposited: BigDecimal, val rows: List<Row>)

    /**
     * Gửi một lần [principal], kỳ hạn [termMonths], lãi trả cuối kỳ. [rollovers] = số kỳ gửi liên tiếp; tái tục cả gốc
     * lẫn lãi ([compound] = true) hoặc rút lãi mỗi kỳ.
     */
    fun termDeposit(principal: BigDecimal, annualPercent: BigDecimal, termMonths: Int, rollovers: Int = 1, compound: Boolean = true): Result {
        require(termMonths in 1..600 && rollovers in 1..100)
        val rate = annualPercent.divide(HUNDRED, MC).multiply(BigDecimal(termMonths), MC).divide(TWELVE, MC)
        var balance = principal
        var totalInterest = BigDecimal.ZERO
        val rows = ArrayList<Row>()
        for (i in 1..rollovers) {
            val base = if (compound) balance else principal
            val interest = vnd(base.multiply(rate, MC))
            totalInterest = totalInterest.add(interest)
            balance = if (compound) balance.add(interest) else principal
            rows += Row(i, interest, if (compound) balance else principal.add(totalInterest))
        }
        return Result(totalInterest, principal.add(totalInterest), principal, rows)
    }

    /** Gửi góp: mỗi đầu tháng gửi thêm [monthly], lãi nhập gốc hàng tháng, sau [months] tháng có bao nhiêu. */
    fun monthlyContribution(monthly: BigDecimal, annualPercent: BigDecimal, months: Int, initial: BigDecimal = BigDecimal.ZERO): Result {
        require(months in 1..600)
        val r = annualPercent.divide(HUNDRED, MC).divide(TWELVE, MC)
        var balance = initial
        var deposited = initial
        var totalInterest = BigDecimal.ZERO
        val rows = ArrayList<Row>()
        for (m in 1..months) {
            balance = balance.add(monthly)
            deposited = deposited.add(monthly)
            val interest = vnd(balance.multiply(r, MC))
            balance = balance.add(interest)
            totalInterest = totalInterest.add(interest)
            rows += Row(m, interest, balance)
        }
        return Result(totalInterest, balance, deposited, rows)
    }
}

/** Lạm phát: giá trị tiền theo thời gian với lạm phát bình quân X%/năm (lãi kép). */
object Inflation {
    /** Món đồ giá [amount] hôm nay, sau [years] năm sẽ có giá bao nhiêu. */
    fun futurePrice(amount: BigDecimal, annualPercent: BigDecimal, years: Int): BigDecimal =
        amount.multiply(factor(annualPercent, years), MC)

    /** [amount] sau [years] năm chỉ còn mua được lượng hàng bằng bao nhiêu tiền hôm nay. */
    fun purchasingPower(amount: BigDecimal, annualPercent: BigDecimal, years: Int): BigDecimal =
        amount.divide(factor(annualPercent, years), MC)

    /** Lãi suất thực ≈ (1 + lãi danh nghĩa) / (1 + lạm phát) − 1, theo %. */
    fun realRatePercent(nominalPercent: BigDecimal, inflationPercent: BigDecimal): BigDecimal {
        val n = BigDecimal.ONE.add(nominalPercent.divide(HUNDRED, MC))
        val i = BigDecimal.ONE.add(inflationPercent.divide(HUNDRED, MC))
        return n.divide(i, MC).subtract(BigDecimal.ONE).multiply(HUNDRED, MC)
    }

    private fun factor(annualPercent: BigDecimal, years: Int): BigDecimal {
        require(years in 0..200)
        return BigDecimal.ONE.add(annualPercent.divide(HUNDRED, MC)).pow(years, MC)
    }
}

/** Làm tròn tới đồng. */
internal fun vnd(v: BigDecimal): BigDecimal = v.setScale(0, RoundingMode.HALF_UP)
