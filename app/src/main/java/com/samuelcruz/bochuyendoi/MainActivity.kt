package com.samuelcruz.bochuyendoi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import com.samuelcruz.bochuyendoi.core.units.Units
import com.samuelcruz.bochuyendoi.ui.Tool
import com.samuelcruz.bochuyendoi.ui.screens.BmiScreen
import com.samuelcruz.bochuyendoi.ui.screens.CurrencyScreen
import com.samuelcruz.bochuyendoi.ui.screens.DateScreen
import com.samuelcruz.bochuyendoi.ui.screens.DiscountScreen
import com.samuelcruz.bochuyendoi.ui.screens.FinanceScreen
import com.samuelcruz.bochuyendoi.ui.screens.HomeScreen
import com.samuelcruz.bochuyendoi.ui.screens.NumberBaseScreen
import com.samuelcruz.bochuyendoi.ui.screens.TemperatureScreen
import com.samuelcruz.bochuyendoi.ui.screens.UnitGroupScreen
import com.samuelcruz.bochuyendoi.ui.theme.BoChuyenDoiTheme

/** Một activity, điều hướng bằng một biến trạng thái (màn chính ↔ một công cụ), không cần thư viện navigation. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as BoChuyenDoiApp
        setContent {
            BoChuyenDoiTheme {
                var current by rememberSaveable { mutableStateOf<String?>(null) }
                val tool = Tool.of(current)
                val back = { current = null }
                BackHandler(enabled = tool != null) { back() }
                when (tool) {
                    null -> HomeScreen { current = it.id }
                    Tool.CURRENCY -> CurrencyScreen(app.prefs, app.rates, back)
                    Tool.FINANCE -> FinanceScreen(app.prefs, back)
                    Tool.DATE -> DateScreen(back)
                    Tool.DISCOUNT -> DiscountScreen(back)
                    Tool.NUMBER_BASE -> NumberBaseScreen(app.prefs, back)
                    Tool.TEMPERATURE -> TemperatureScreen(app.prefs, back)
                    Tool.BMI -> BmiScreen(app.prefs, back)
                    else -> UnitGroupScreen(Units.group(tool.id)!!, app.prefs, back)
                }
            }
        }
    }
}
