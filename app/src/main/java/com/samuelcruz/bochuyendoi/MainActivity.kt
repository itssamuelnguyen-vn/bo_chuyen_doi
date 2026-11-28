package com.samuelcruz.bochuyendoi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
                var recent by remember { mutableStateOf(app.prefs.get(RECENT, "").split(',').mapNotNull { Tool.of(it) }) }
                val tool = Tool.of(current)
                val back = { current = null }
                BackHandler(enabled = tool != null) { back() }
                when (tool) {
                    null -> HomeScreen(app.rates, recent) { t ->
                        recent = (listOf(t) + recent.filter { it != t }).take(3)
                        app.prefs.set(RECENT, recent.joinToString(",") { it.id })
                        current = t.id
                    }
                    Tool.CURRENCY -> CurrencyScreen(tool, app.prefs, app.rates, back)
                    Tool.FINANCE -> FinanceScreen(tool, app.prefs, back)
                    Tool.DATE -> DateScreen(tool, back)
                    Tool.DISCOUNT -> DiscountScreen(tool, app.prefs, back)
                    Tool.NUMBER_BASE -> NumberBaseScreen(tool, app.prefs, back)
                    Tool.TEMPERATURE -> TemperatureScreen(tool, app.prefs, back)
                    Tool.BMI -> BmiScreen(tool, app.prefs, back)
                    else -> {
                        val group = Units.group(tool.id)
                        if (group != null) UnitGroupScreen(tool, group, app.prefs, back)
                        else androidx.compose.runtime.LaunchedEffect(tool) { current = null }
                    }
                }
            }
        }
    }

    private companion object {
        const val RECENT = "recent.tools"
    }
}
