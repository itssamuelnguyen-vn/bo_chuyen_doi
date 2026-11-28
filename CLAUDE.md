# Bộ Chuyển Đổi

Unit / money converter for the owner's Android phone (sideloaded APK, never on the Play Store). 14 tools: currency,
length, mass, area, time, finance (loan, savings, Gross ↔ Net salary, inflation), data, dates (between, add, lunar
↔ solar), discount, volume, number bases, speed, temperature, BMI. **UI is Vietnamese only** (strings inline);
code comments are Vietnamese, names English, this file English, README Vietnamese. The owner is a Rails developer
new to Android: explain Android concepts by comparison with Rails. Build rules (no Android Studio, no emulator) are
in `~/.claude/CLAUDE.md`.

## Build, test, install

```powershell
$env:JAVA_HOME='D:\dev\android-sdk\jbr'
.\gradlew.bat testReleaseUnitTest                                 # JVM tests (shares compileReleaseKotlin with the APK)
powershell -ExecutionPolicy Bypass -File tool\build_apk.ps1        # = Ctrl+Shift+B → build\apk\bochuyendoi-<ver>-<stamp>.apk
```

From WSL: redirect Gradle output to a file, feed stdin from /dev/null and wrap in `timeout` (powershell.exe can
hang after Gradle finishes): `timeout 1500 powershell.exe -NoProfile -Command "cd D:\dev\customized_apps\bo_chuyen_doi;
.\gradlew.bat testReleaseUnitTest assembleRelease *> build\gradle.log" < /dev/null` (log is UTF-16). Do not stop
the Gradle daemon between builds. Bump `versionCode` / `versionName` in `app/build.gradle.kts` for each APK.

Stack: Kotlin, Compose + Material 3 (+ icons extended), kotlinx.serialization (rate cache), no Room, no navigation
library (MainActivity switches on a saveable tool id), SharedPreferences (`data/Prefs`) for last inputs, favourites
and the cached rate table. compile/target SDK 37, minSdk 28.

## Layout

```
BoChuyenDoiApp  wiring: prefs, rates (RatesRepository)
MainActivity    Home grid ↔ one tool screen (BackHandler)
core/           pure Kotlin, JVM-tested (app/src/test/.../CoreTest.kt)
  num/          VnNumber: Vietnamese number format ('.' thousands, ',' decimal); sanitize typed text into a raw
                string (digits + one ','), group() for display, cursor offset mapping, format results
                (12 significant digits, "× 10ⁿ" outside 1e-6..1e15), money()
  units/        Units: UnitGroup (factor to a base unit, BigDecimal, MathContext 34) for length, mass, area, volume,
                speed, time, data (incl. Vietnamese units: thước/tấc ta, lạng, yến, tạ, lượng/chỉ vàng, sào/mẫu Bắc
                & Trung Bộ, công); Temperature (offset scales)
  numbase/      NumberBase: BigInteger, radix 2–36, grouping
  date/         LunarCalendar (Hồ Ngọc Đức algorithm, UTC+7, ported from amlich_vietnam, 1800–2199), DateCalc
  calc/         Discount (stacked %, voucher, VAT, reverse), Bmi (WHO Asia-Pacific default, WHO international)
  finance/      Loan (annuity, equal principal, flat + equivalent APR), Savings (term deposit + rollover,
                monthly contributions), Inflation, SalaryVn (dated RULES)
  currency/     VcbRates: parse Vietcombank XML (primary) / JSON (fallback), convert via VND by rate kind
data/           Prefs, RatesRepository (only network code: HttpURLConnection, 1 MB cap, 5-minute minimum interval,
                cache in prefs)
ui/             Tools (home entries), theme/, components/ (NumberField + VnGroupingTransformation, ToolScaffold,
                ResultLine copy-on-tap, ChoiceChips, Picker), screens/
```

## Rules worth knowing

- **Numbers:** every amount is `BigDecimal`; money is rounded to whole đồng (`HALF_UP`). Input fields hold a
  `TextFieldValue` over the raw string (`rememberNumberValue` resyncs synchronously when the raw value changes
  outside, `applyNumberEdit` → pure `VnNumber.edit`, JVM-tested): typed '.' = decimal comma, a second separator is
  ignored, `maxLength` rejects keystrokes (never truncates), the cursor keeps its distance from the end. A paste
  (more than one inserted char, measured from the old selection) is parsed by shape: "50.000", "1.234,5",
  "1,234,567", "26,030.00", "1,23 × 10⁻⁷", "1e5". Over 40 chars = ignored. Number bases never use thousands dots.
- **UI:** fixed palette (no dynamic colour) + one `Accent` per tool (`ui/Tools.kt`); Home = Today card (solar +
  lunar date, cached USD / EUR), search (diacritics folded), recent tools, 3-column sections. Unit / currency
  screens = `ConverterCard` (from / to, ⇅) + `UnitSheet` (bottom sheet, search, sections) + `AllResultsCard`.
  Other tools = `ToolTabs` (segmented for short labels, scrollable tabs otherwise) + `InputCard` + `SummaryCard` /
  `DetailCard` + `InfoNote` (collapsed explanations). Tab inputs persist via `data/PrefState.rememberPref`.
- **Salary (Gross ↔ Net):** `SalaryVn.RULES` is a dated list; add a new entry when the law changes, never edit an
  old one. Current sources (researched 2026-11-28): PIT 5 brackets 5/10/20/30/35% at 10/30/60/100 M (Law
  109/2025/QH15, applies to salary from tax year 2026; Decree 253/2026/NĐ-CP); family deduction 15.5 M + 6.2 M per
  dependent (Resolution 110/2025/UBTVQH15); employee insurance 8% + 1.5% + 1%, employer 17.5% + 3% + 1% (+2%
  union fee optional); BHXH/BHYT cap 20 × base salary (2.34 M → 2.53 M from 2026-07-01, Decree 161/2026); BHTN cap
  20 × regional minimum (Decree 293/2025 for 2026, Decree 399/2026 from 2027-01-01). Net → Gross is a bisection
  (net is monotonic in gross). Exempt allowances and the <3-month 10% flat rule are not modelled (hint text).
- **Currency maths:** VND → foreign always uses the sell rate; foreign → VND the chosen kind (transfer / cash buy,
  or sell); foreign → foreign = sell the source at its buy rate, buy the target at its sell rate (`VcbRates.legs`).
- **Exchange rates:** Vietcombank public endpoints, undocumented, "for reference only, one request per 5 minutes".
  XML numbers "25,650.00", "-" = none; JSON numbers "25650.00", "0.00" = none. The app refreshes on open when the
  cache is older than 1 hour, otherwise on ⟳, never faster than 5 minutes after the server last answered (a network
  failure does not count). A new table must contain a plausible USD rate before it replaces the cache; numbers must
  be plain decimals (no exponent). INTERNET is the only permission;
  cleartext is disabled.
- **Lunar calendar:** tests replay the amlich_vietnam suite (Tết 1985–2026, leap months, round trip every day
  1900–2100).
