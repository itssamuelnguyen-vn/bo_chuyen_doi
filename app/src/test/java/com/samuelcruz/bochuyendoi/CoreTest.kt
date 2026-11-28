package com.samuelcruz.bochuyendoi

import com.samuelcruz.bochuyendoi.core.calc.Bmi
import com.samuelcruz.bochuyendoi.core.calc.Discount
import com.samuelcruz.bochuyendoi.core.currency.VcbRates
import com.samuelcruz.bochuyendoi.core.date.DateCalc
import com.samuelcruz.bochuyendoi.core.date.LunarCalendar
import com.samuelcruz.bochuyendoi.core.date.LunarDate
import com.samuelcruz.bochuyendoi.core.finance.Inflation
import com.samuelcruz.bochuyendoi.core.finance.Loan
import com.samuelcruz.bochuyendoi.core.finance.SalaryVn
import com.samuelcruz.bochuyendoi.core.finance.Savings
import com.samuelcruz.bochuyendoi.core.format.FormatError
import com.samuelcruz.bochuyendoi.core.num.VnNumber
import com.samuelcruz.bochuyendoi.core.numbase.NumberBase
import com.samuelcruz.bochuyendoi.core.units.Temperature
import com.samuelcruz.bochuyendoi.core.units.Units
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger
import java.time.LocalDate

private fun bd(s: String) = BigDecimal(s)
private fun assertNum(expected: String, actual: BigDecimal) =
    assertEquals("expected $expected, got ${actual.toPlainString()}", 0, bd(expected).compareTo(actual))

class VnNumberTest {
    @Test
    fun sanitize_typingAndPasting() {
        fun typed(t: String) = VnNumber.sanitizeOrNull(t)
        fun pasted(t: String) = VnNumber.sanitizeOrNull(t, pasted = true)
        // Gõ phím: dấu chấm = thập phân, chỉ giữ dấu phẩy đầu
        assertEquals("12,5", typed("12.5"))
        assertEquals("12,345", typed("12.345"))
        assertEquals("12", typed("00012"))
        assertEquals("0,5", typed(",5"))
        assertEquals("1,25", typed("1,2,5"))
        assertEquals("15", typed("-15"))
        assertEquals("-15", VnNumber.sanitizeOrNull("-15", allowNegative = true))
        assertEquals("125", VnNumber.sanitizeOrNull("1,25", allowDecimal = false))
        assertNull(typed("1".repeat(41)))
        // Dán: đoán dạng số
        assertEquals("1234567", pasted("1.234.567"))
        assertEquals("1234,5", pasted("1.234,5"))
        assertEquals("50000", pasted("50.000 ₫"))          // kết quả copy từ chính app
        assertEquals("0,125", pasted("0.125"))             // không phải nghìn
        assertEquals("26030,00", pasted("26,030.00"))      // kiểu Anh
        assertEquals("1234567", pasted("1,234,567"))
        assertEquals("100000", pasted("100 000 ₫"))
        assertEquals("0,000000123", pasted("1,23 × 10⁻⁷"))  // dạng khoa học copy từ app
        assertEquals("100000", pasted("1e5"))
        assertEquals("-5", VnNumber.sanitizeOrNull("−5", allowNegative = true, pasted = true))   // dấu trừ Unicode
        assertNull(pasted("1 × 10²⁰⁰"))                    // quá lớn: bỏ qua, không đoán bừa
        assertEquals(60, VnNumber.parseIntIn("60", 1..600))
        assertNull(VnNumber.parseIntIn("4294967356", 1..600))
        assertNull(VnNumber.parseIntIn("1,5", 1..600))
        assertNull(VnNumber.toRaw(bd("1e60")))
    }

    @Test
    fun edit_cursorAndSeparators() {
        // Gõ "," vào ô trống: "0," và con trỏ sau dấu phẩy
        assertEquals("0," to 2, VnNumber.edit("", ",", 1, false, true))
        // Xóa "1" của "1,5": "0,5", gõ tiếp "2" ở đầu -> "2,5"
        assertEquals("0,5" to 1, VnNumber.edit("1,5", ",5", 0, false, true))
        assertEquals("2,5", VnNumber.edit("0,5", "02,5", 2, false, true)!!.first)
        // Đã có dấu phẩy: gõ "." hoặc "," bị bỏ qua, không dời dấu thập phân
        assertNull(VnNumber.edit("12,5", "12,5.", 5, false, true))
        assertNull(VnNumber.edit("1234,56", "12,34,56", 3, false, true))
        // Chọn hết rồi dán "50.000" = năm mươi nghìn (kể cả khi ô đang là "50000": khác nhau chỉ một dấu chấm)
        assertEquals("50000", VnNumber.edit("100000", "50.000", 6, false, true, oldSelection = 0 until 6)!!.first)
        assertEquals("50000", VnNumber.edit("50000", "50.000", 6, false, true, oldSelection = 0 until 5)!!.first)
        assertEquals("1000", VnNumber.edit("12000", "1.000", 5, false, true, oldSelection = 0 until 5)!!.first)
        // Ô số nguyên: dán "2,5" bị bỏ qua
        assertNull(VnNumber.sanitizeOrNull("2,5", allowDecimal = false, pasted = true))
        // Giới hạn số chữ số (ô ngày / người phụ thuộc)
        assertNull(VnNumber.edit("12", "123", 3, false, false, maxLength = 2))
        assertEquals("3", VnNumber.edit("", "3", 1, false, false, maxLength = 2)!!.first)
    }

    @Test
    fun group_andCursorMapping() {
        assertEquals("1.234.567,89", VnNumber.group("1234567,89"))
        assertEquals("-1.234", VnNumber.group("-1234"))
        assertEquals("999", VnNumber.group("999"))
        assertEquals("0,000123", VnNumber.group("0,000123"))
        val raw = "1234567"   // hiển thị 1.234.567
        assertEquals(0, VnNumber.rawToGrouped(raw, 0))
        assertEquals(1, VnNumber.rawToGrouped(raw, 1))
        assertEquals(3, VnNumber.rawToGrouped(raw, 2))
        assertEquals(9, VnNumber.rawToGrouped(raw, 7))
        assertEquals(2, VnNumber.groupedToRaw(raw, 3))
        assertEquals(7, VnNumber.groupedToRaw(raw, 9))
        for (i in 0..raw.length) assertEquals(i, VnNumber.groupedToRaw(raw, VnNumber.rawToGrouped(raw, i)))
    }

    @Test
    fun parseAndFormat() {
        assertNum("1234567.89", VnNumber.parse("1234567,89")!!)
        assertNum("12", VnNumber.parse("12,")!!)
        assertNull(VnNumber.parse(""))
        assertNull(VnNumber.parse("-"))
        assertEquals("1.234.567,891", VnNumber.format(bd("1234567.891")))
        assertEquals("0,5", VnNumber.format(bd("0.50")))
        assertEquals("1,23 × 10⁻⁷", VnNumber.format(bd("0.000000123")))
        assertEquals("1 × 10²⁰", VnNumber.format(bd("1e20")))
        assertEquals("0", VnNumber.format(BigDecimal.ZERO))
        assertEquals("1.000.000", VnNumber.money(bd("999999.5")))
        assertEquals("12,50", VnNumber.money(bd("12.5"), 2))
        assertEquals("1234,5", VnNumber.toRaw(bd("1234.50")))
    }
}

class UnitsTest {
    private fun conv(group: com.samuelcruz.bochuyendoi.core.units.UnitGroup, v: String, from: String, to: String) =
        group.convert(bd(v), group.unit(from), group.unit(to))

    @Test
    fun exactConversions() {
        assertNum("2.54", conv(Units.LENGTH, "1", "in", "cm"))
        assertNum("1.609344", conv(Units.LENGTH, "1", "mi", "km"))
        assertNum("360", conv(Units.AREA, "1", "saobac", "m2"))
        assertNum("10", conv(Units.AREA, "1", "maubac", "saobac"))
        assertNum("10", conv(Units.AREA, "1", "mautrung", "saotrung"))
        assertNum("1296", conv(Units.AREA, "1", "conglon", "m2"))
        assertNum("10", conv(Units.MASS, "1", "luong", "chi"))
        assertNum("37.5", conv(Units.MASS, "1", "luong", "g"))
        assertNum("1.073741824", conv(Units.DATA, "1", "GiB", "GB"))
        assertNum("100", conv(Units.DATA, "800", "Mbit", "MB"))
        assertNum("3.785411784", conv(Units.VOLUME, "1", "gal", "l"))
        assertNum("1000", conv(Units.VOLUME, "1", "m3", "l"))
        assertNum("86400", conv(Units.TIME, "1", "d", "s"))
        assertEquals("100", VnNumber.format(conv(Units.SPEED, "27.7777777777777777777777777777778", "ms", "kmh")))
        assertEquals("36", VnNumber.format(conv(Units.SPEED, "10", "ms", "kmh")))
        // Mọi đơn vị đổi qua lại không mất chính xác ở 12 chữ số
        for (g in Units.ALL) for (a in g.units) for (b in g.units) {
            val back = g.convert(g.convert(bd("123.456"), a, b), b, a)
            assertEquals("${g.id} ${a.id}->${b.id}", "123,456", VnNumber.format(back))
        }
        assertTrue(Units.ALL.all { g -> g.units.map { it.id }.toSet().size == g.units.size })
    }

    @Test
    fun temperature() {
        assertNum("212", Temperature.convert(bd("100"), "C", "F"))
        assertNum("-40", Temperature.convert(bd("-40"), "C", "F"))
        assertNum("-273.15", Temperature.convert(BigDecimal.ZERO, "K", "C"))
        assertEquals("37", VnNumber.format(Temperature.convert(Temperature.convert(bd("37"), "C", "R"), "R", "C"), 10))
        assertTrue(Temperature.belowAbsoluteZero(bd("-300"), "C"))
    }
}

class NumberBaseTest {
    @Test
    fun conversions() {
        assertEquals(BigInteger.valueOf(255), NumberBase.parse("0xff", 16))
        assertEquals("11111111", NumberBase.format(BigInteger.valueOf(255), 2))
        assertEquals("1111 1111", NumberBase.grouped(BigInteger.valueOf(255), 2))
        assertEquals("1.000.000", NumberBase.grouped(BigInteger.valueOf(1_000_000), 10))
        assertEquals("-FF", NumberBase.format(BigInteger.valueOf(-255), 16))
        assertEquals("10101", NumberBase.sanitize("1021 01", 2))
        assertNull(NumberBase.parse("", 10))
        assertEquals(BigInteger("123456789012345678901234567890"), NumberBase.parse(NumberBase.format(BigInteger("123456789012345678901234567890"), 36), 36))
    }
}

class DateTest {
    @Test
    fun tet() {
        val tet = mapOf(
            1985 to LocalDate.of(1985, 1, 21), 2007 to LocalDate.of(2007, 2, 17), 2014 to LocalDate.of(2014, 1, 31),
            2017 to LocalDate.of(2017, 1, 28), 2018 to LocalDate.of(2018, 2, 16), 2019 to LocalDate.of(2019, 2, 5),
            2020 to LocalDate.of(2020, 1, 25), 2021 to LocalDate.of(2021, 2, 12), 2022 to LocalDate.of(2022, 2, 1),
            2023 to LocalDate.of(2023, 1, 22), 2024 to LocalDate.of(2024, 2, 10), 2025 to LocalDate.of(2025, 1, 29),
            2026 to LocalDate.of(2026, 2, 17),
        )
        tet.forEach { (year, date) ->
            assertEquals("$year", LunarDate(1, 1, year), LunarCalendar.solarToLunar(date))
            assertEquals("$year", date, LunarCalendar.lunarToSolar(LunarDate(1, 1, year)))
            assertEquals(year - 1, LunarCalendar.solarToLunar(date.minusDays(1)).year)
        }
    }

    @Test
    fun leapMonths() {
        assertEquals(9, LunarCalendar.leapMonthOf(2014))
        assertEquals(6, LunarCalendar.leapMonthOf(2017))
        assertEquals(4, LunarCalendar.leapMonthOf(2020))
        assertEquals(2, LunarCalendar.leapMonthOf(2023))
        assertEquals(6, LunarCalendar.leapMonthOf(2025))
        assertNull(LunarCalendar.leapMonthOf(2024))
        assertEquals(LunarDate(30, 2, 2023), LunarCalendar.solarToLunar(LocalDate.of(2023, 3, 21)))
        assertEquals(LunarDate(1, 2, 2023, true), LunarCalendar.solarToLunar(LocalDate.of(2023, 3, 22)))
        assertEquals(LocalDate.of(2023, 3, 22), LunarCalendar.lunarToSolar(LunarDate(1, 2, 2023, true)))
        assertNull(LunarCalendar.lunarToSolar(LunarDate(1, 3, 2023, true)))
        assertEquals(LocalDate.of(2024, 9, 17), LunarCalendar.lunarToSolar(LunarDate(15, 8, 2024)))
        assertEquals("Bính Ngọ", LunarCalendar.canChiYear(2026))
    }

    @Test
    fun roundTrip1900to2100() {
        var d = LocalDate.of(1900, 1, 1)
        while (d.year <= 2100) {
            val l = LunarCalendar.solarToLunar(d)
            assertEquals("$d -> $l", d, LunarCalendar.lunarToSolar(l))
            d = d.plusDays(1)
        }
    }

    @Test
    fun between() {
        val b = DateCalc.between(LocalDate.of(2024, 1, 1), LocalDate.of(2025, 1, 1))
        assertEquals(366, b.days)
        assertEquals("1 năm", DateCalc.describe(b.period))
        assertEquals(52, b.weeks); assertEquals(2, b.weekRemainderDays)
        assertEquals(5, DateCalc.workdays(LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 30)))   // T2 -> T2
        assertEquals(-10, DateCalc.between(LocalDate.of(2026, 1, 11), LocalDate.of(2026, 1, 1)).days)
        assertEquals(LocalDate.of(2026, 2, 28), DateCalc.add(LocalDate.of(2026, 1, 31), 1, DateCalc.Step.MONTH))
        assertEquals("Thứ Bảy", DateCalc.weekday(LocalDate.of(2026, 11, 28)))
    }
}

class CalcTest {
    @Test
    fun discount() {
        val r = Discount.apply(bd("1000000"), listOf(bd("20"), bd("10")))
        assertNum("720000", r.final)
        assertNum("28", r.effectivePercent)
        val v = Discount.apply(bd("100000"), listOf(bd("10")), bd("5000"), bd("8"))
        assertNum("85000", v.beforeVat); assertNum("91800", v.final)
        assertNum("25", Discount.percentOff(bd("200000"), bd("150000"))!!)
        assertNum("200000", Discount.originalFrom(bd("150000"), bd("25"))!!)
        assertNull(Discount.originalFrom(bd("1"), bd("100")))
    }

    @Test
    fun bmi() {
        val v = Bmi.bmi(70.0, 170.0)!!
        assertEquals(24.22, v, 0.01)
        assertEquals("Thừa cân", Bmi.band(v, Bmi.Standard.ASIA).label)
        assertEquals("Bình thường", Bmi.band(v, Bmi.Standard.WHO).label)
        assertNull(Bmi.bmi(70.0, 17.0))
        val (lo, hi) = Bmi.healthyRange(170.0, Bmi.Standard.ASIA)
        assertEquals(53.5, lo, 0.1); assertEquals(66.5, hi, 0.1)
    }
}

class FinanceTest {
    @Test
    fun loanAnnuity() {
        val plan = Loan.plan(bd("100000000"), bd("12"), 12, Loan.Method.ANNUITY)
        assertNum("8884879", plan.firstPayment)
        assertNum("0", plan.rows.last().balance)
        assertNum("100000000", plan.rows.fold(BigDecimal.ZERO) { a, r -> a + r.principal })
        assertTrue(plan.totalInterest in bd("6618000")..bd("6619000"))
    }

    @Test
    fun loanEqualPrincipalAndFlat() {
        val eq = Loan.plan(bd("120000000"), bd("12"), 12, Loan.Method.EQUAL_PRINCIPAL)
        assertNum("11200000", eq.firstPayment)       // 10 tr gốc + 1,2 tr lãi
        assertNum("10100000", eq.lastPayment)
        assertNum("0", eq.rows.last().balance)
        val flat = Loan.plan(bd("120000000"), bd("12"), 12, Loan.Method.FLAT)
        assertNum("11200000", flat.firstPayment)
        assertNum("14400000", flat.totalInterest)
        val apr = Loan.flatToReducingAnnualPercent(bd("12"), 12)
        assertTrue("apr $apr", apr in bd("21")..bd("22"))
        val zero = Loan.plan(bd("1200"), BigDecimal.ZERO, 12, Loan.Method.ANNUITY)
        assertNum("100", zero.firstPayment)
        // Lãi cực nhỏ: (1 + r)^n làm tròn bằng 1 -> không chia cho 0
        assertNum("100", Loan.plan(bd("1200"), bd("0.0000000000000000000000000000000001"), 12, Loan.Method.ANNUITY).firstPayment)
    }

    @Test
    fun savingsAndInflation() {
        assertNum("6000000", Savings.termDeposit(bd("100000000"), bd("6"), 12).interest)
        val two = Savings.termDeposit(bd("100000000"), bd("6"), 12, rollovers = 2)
        assertNum("12360000", two.interest)                     // lãi kép: 6 tr + 6,36 tr
        assertNum("12000000", Savings.termDeposit(bd("100000000"), bd("6"), 12, rollovers = 2, compound = false).interest)
        val monthly = Savings.monthlyContribution(bd("1000000"), BigDecimal.ZERO, 12)
        assertNum("12000000", monthly.total)
        assertNum("121", Inflation.futurePrice(bd("100"), bd("10"), 2))
        assertEquals("100", VnNumber.format(Inflation.purchasingPower(bd("121"), bd("10"), 2)))
        assertTrue(Inflation.realRatePercent(bd("5"), bd("6")).signum() < 0)
    }

    @Test
    fun salaryGrossToNet() {
        val rules = SalaryVn.rulesFor(LocalDate.of(2026, 11, 28))
        assertNum("2530000", rules.baseSalary)
        val r = SalaryVn.grossToNet(SalaryVn.Input(bd("30000000"), rules = rules))
        assertNum("2400000", r.social); assertNum("450000", r.health); assertNum("300000", r.unemployment)
        assertNum("11350000", r.taxable)
        assertNum("635000", r.tax)
        assertNum("26215000", r.net)
        // Lương cao: chạm trần BHXH / BHYT (20 × 2,53 tr = 50,6 tr), BHTN chưa chạm trần vùng I (106,2 tr)
        val high = SalaryVn.grossToNet(SalaryVn.Input(bd("100000000"), rules = rules))
        assertNum("4048000", high.social); assertNum("759000", high.health); assertNum("1000000", high.unemployment)
        assertNum("14107900", high.tax)
        assertNum("80085100", high.net)
        // Người phụ thuộc, lương thấp: không phải nộp thuế
        val low = SalaryVn.grossToNet(SalaryVn.Input(bd("20000000"), dependents = 1, rules = rules))
        assertNum("0", low.tax)
        // Biểu thuế 5 bậc đúng với công thức rút gọn ở mọi mốc
        for ((t, expected) in listOf("10000000" to "500000", "30000000" to "2500000", "60000000" to "8500000", "100000000" to "20500000", "150000000" to "38000000")) {
            assertNum(expected, SalaryVn.progressiveTax(bd(t), rules.brackets).first)
        }
        assertEquals(1, SalaryVn.rulesFor(LocalDate.of(2026, 3, 1)).let { SalaryVn.RULES.indexOf(it) + 1 })
        assertNum("5700000", SalaryVn.rulesFor(LocalDate.of(2027, 1, 1)).regionalMinimum[0])
    }

    @Test
    fun salaryCapsAndOptions() {
        val rules = SalaryVn.rulesFor(LocalDate.of(2026, 11, 1))
        // Vùng IV: trần BHTN 20 × 3,7 tr = 74 tr
        val r = SalaryVn.grossToNet(SalaryVn.Input(bd("90000000"), region = 4, rules = rules))
        assertNum("740000", r.unemployment)
        // Đóng bảo hiểm trên lương thấp hơn + công đoàn
        val low = SalaryVn.grossToNet(SalaryVn.Input(bd("30000000"), insuranceSalary = bd("10000000"), rules = rules, unionFee = true))
        assertNum("800000", low.social); assertNum("200000", low.employerUnion)
        // Nửa đầu 2026: lương cơ sở 2,34 tr -> trần 46,8 tr
        assertNum("3744000", SalaryVn.grossToNet(SalaryVn.Input(bd("100000000"), rules = SalaryVn.rulesFor(LocalDate.of(2026, 3, 1)))).social)
        // Net = gross khi không đóng bảo hiểm, không phải nộp thuế
        val same = SalaryVn.netToGross(bd("10000000"), SalaryVn.Input(BigDecimal.ZERO, insuranceSalary = BigDecimal.ZERO, rules = rules))
        assertNum("10000000", same.gross)
    }

    @Test
    fun salaryNetToGross() {
        val input = SalaryVn.Input(BigDecimal.ZERO, dependents = 2, region = 2, rules = SalaryVn.rulesFor(LocalDate.of(2026, 11, 1)))
        for (net in listOf("8000000", "26215000", "45000000", "120000000")) {
            val r = SalaryVn.netToGross(bd(net), input)
            assertTrue("net $net -> ${r.net}", r.net >= bd(net) && r.net - bd(net) <= bd("2"))
        }
    }
}

class RatesTest {
    private val xml = """<!--For reference only. Only one request every 5 minutes!-->
<ExrateList>
  <DateTime>11/28/2026 7:40:32 PM</DateTime>
  <Exrate CurrencyCode="AUD" CurrencyName="AUSTRALIAN DOLLAR   " Buy="16,761.24" Transfer="16,930.55" Sell="17,473.23" />
  <Exrate CurrencyCode="DKK" CurrencyName="DANISH KRONE        " Buy="-" Transfer="3,725.21" Sell="3,867.76" />
  <Exrate CurrencyCode="JPY" CurrencyName="YEN                 " Buy="156.25" Transfer="157.83" Sell="167.01" />
  <Exrate CurrencyCode="USD" CurrencyName="US DOLLAR           " Buy="25,620.00" Transfer="25,650.00" Sell="26,030.00" />
  <Source>Joint Stock Commercial Bank for Foreign Trade of Vietnam - Vietcombank</Source>
</ExrateList>"""

    @Test
    fun parseXml_andConvert() {
        val t = VcbRates.parseXml(xml, 1L)
        assertEquals(4, t.rates.size)
        assertEquals("11/28/2026 7:40:32 PM", t.updated)
        val usd = t.rate("USD")!!
        assertNum("25650", usd.transferValue()!!)
        assertNull(t.rate("DKK")!!.cashValue())
        assertEquals("YEN", t.rate("JPY")!!.name)
        assertNum("2565000", VcbRates.convert(t, bd("100"), "USD", "VND", VcbRates.Kind.TRANSFER)!!)
        assertNum("100", VcbRates.convert(t, bd("2603000"), "VND", "USD", VcbRates.Kind.SELL)!!)
        // VND -> ngoại tệ = mua ngoại tệ: luôn giá bán ra, dù đang chọn Chuyển khoản
        assertNum("100", VcbRates.convert(t, bd("2603000"), "VND", "USD", VcbRates.Kind.TRANSFER)!!)
        assertNull(VcbRates.convert(t, bd("1"), "DKK", "VND", VcbRates.Kind.CASH))
        // USD -> JPY như đổi thật: bán USD (mua CK 25.650) rồi mua JPY (bán ra 167,01)
        assertEquals("15.358,4", VnNumber.format(VcbRates.convert(t, bd("100"), "USD", "JPY", VcbRates.Kind.TRANSFER)!!, 6))
        assertEquals("15.358,4", VnNumber.format(VcbRates.convert(t, bd("100"), "USD", "JPY", VcbRates.Kind.SELL)!!, 6))
        assertEquals("15.340,4", VnNumber.format(VcbRates.convert(t, bd("100"), "USD", "JPY", VcbRates.Kind.CASH)!!, 6))
    }

    @Test
    fun parseJson_andRejectGarbage() {
        val json = """{"Count":2,"Date":"2026-11-27T00:00:00","UpdatedDate":"2026-11-27T23:00:00+07:00","Data":[
            {"currencyName":"US DOLLAR","currencyCode":"USD","cash":"25620.00","transfer":"25650.00","sell":"26030.00","icon":"x"},
            {"currencyName":"DANISH KRONE","currencyCode":"DKK","cash":"0.00","transfer":"3725.21","sell":"3867.76","icon":"x"}]}"""
        val t = VcbRates.parseJson(json, 1L)
        assertEquals(2, t.rates.size)
        assertNull(t.rate("DKK")!!.cashValue())
        assertNum("26030", t.rate("USD")!!.sellValue()!!)
        assertThrows(FormatError::class.java) { VcbRates.parseXml("<html>maintenance</html>", 1L) }
        assertThrows(FormatError::class.java) { VcbRates.parseJson("not json", 1L) }
        assertThrows(FormatError::class.java) { VcbRates.parseJson("{\"Data\":[]}", 1L) }
        assertThrows(FormatError::class.java) { VcbRates.parseJson("{\"Data\":[1,2,\"x\"]}", 1L) }
        assertThrows(FormatError::class.java) { VcbRates.parseJson("{\"Data\":{}}", 1L) }
        // Số mũ khổng lồ / định dạng số đổi kiểu Việt: bị từ chối, không làm hết RAM hay ra số sai
        assertThrows(FormatError::class.java) { VcbRates.parseXml(xml.replace("25,650.00", "1E+999999999"), 1L) }
        assertThrows(FormatError::class.java) { VcbRates.parseXml(xml.replace("25,650.00", "25.650,00"), 1L) }
        assertThrows(FormatError::class.java) { VcbRates.parseJson(json.replace("\"25650.00\"", "\"25,650.00\""), 1L) }
    }
}
