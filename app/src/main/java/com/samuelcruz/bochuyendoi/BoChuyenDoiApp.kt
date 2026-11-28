package com.samuelcruz.bochuyendoi

import android.app.Application
import com.samuelcruz.bochuyendoi.data.Prefs
import com.samuelcruz.bochuyendoi.data.RatesRepository

/** Giữ các đối tượng dùng chung (giống initializer trong Rails). Không có DI. */
class BoChuyenDoiApp : Application() {
    lateinit var prefs: Prefs
        private set
    lateinit var rates: RatesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        rates = RatesRepository(prefs)
    }
}
