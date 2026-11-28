package com.samuelcruz.bochuyendoi.core.calc

import com.samuelcruz.bochuyendoi.core.num.VnNumber
import java.math.BigDecimal
import java.math.RoundingMode

/** Giảm giá: giảm theo %, giảm chồng (giảm thêm X% trên giá đã giảm), giảm số tiền cố định, thuế VAT. */
object Discount {
    private val HUNDRED = BigDecimal(100)
    private val MC = VnNumber.MATH

    data class Result(val final: BigDecimal, val saved: BigDecimal, val effectivePercent: BigDecimal, val vat: BigDecimal, val beforeVat: BigDecimal)

    /**
     * [percents]: các lần giảm theo thứ tự (20, 10 = giảm 20% rồi giảm thêm 10% trên giá còn lại = 28%).
     * [amountOff]: giảm thêm một số tiền cố định sau cùng (voucher). [vatPercent]: cộng VAT trên giá sau giảm.
     */
    fun apply(price: BigDecimal, percents: List<BigDecimal>, amountOff: BigDecimal = BigDecimal.ZERO, vatPercent: BigDecimal = BigDecimal.ZERO): Result {
        var p = price
        for (pct in percents) p = p.multiply(HUNDRED.subtract(pct), MC).divide(HUNDRED, MC)
        p = p.subtract(amountOff).max(BigDecimal.ZERO)
        val saved = price.subtract(p)
        val effective = if (price.signum() == 0) BigDecimal.ZERO else saved.multiply(HUNDRED, MC).divide(price, MC)
        val vat = p.multiply(vatPercent, MC).divide(HUNDRED, MC)
        return Result(p.add(vat), saved, effective, vat, p)
    }

    /** Biết giá gốc và giá bán: được giảm bao nhiêu %. */
    fun percentOff(original: BigDecimal, sale: BigDecimal): BigDecimal? =
        if (original.signum() <= 0) null else original.subtract(sale).multiply(HUNDRED, MC).divide(original, MC)

    /** Biết giá sau giảm và % giảm: giá gốc là bao nhiêu. */
    fun originalFrom(sale: BigDecimal, percent: BigDecimal): BigDecimal? {
        val left = HUNDRED.subtract(percent)
        return if (left.signum() <= 0) null else sale.multiply(HUNDRED, MC).divide(left, MC)
    }

    fun round(v: BigDecimal, decimals: Int = 0): BigDecimal = v.setScale(decimals, RoundingMode.HALF_UP)
}
