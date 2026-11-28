package com.samuelcruz.bochuyendoi.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

/** Các công cụ trên màn hình chính, theo thứ tự người dùng liệt kê. [id] cũng là "route". */
enum class Tool(val id: String, val title: String, val subtitle: String, val icon: ImageVector) {
    CURRENCY("currency", "Ngoại tệ", "Tỷ giá Vietcombank", Icons.Filled.CurrencyExchange),
    LENGTH("length", "Độ dài", "m, km, inch, thước…", Icons.Filled.Straighten),
    MASS("mass", "Trọng lượng", "kg, lạng, chỉ vàng…", Icons.Filled.MonitorWeight),
    AREA("area", "Diện tích", "m², ha, sào, công…", Icons.Filled.SquareFoot),
    TIME("time", "Thời gian", "giây → thế kỷ", Icons.Filled.AccessTime),
    FINANCE("finance", "Tài chính", "Vay, tiết kiệm, lương", Icons.Filled.AccountBalance),
    DATA("data", "Dữ liệu", "KB, MB, GiB, Mbit…", Icons.Filled.SdStorage),
    DATE("date", "Ngày", "Khoảng cách, âm lịch", Icons.Filled.CalendarMonth),
    DISCOUNT("discount", "Giảm giá", "%, giảm chồng, VAT", Icons.Filled.LocalOffer),
    VOLUME("volume", "Thể tích", "lít, m³, gallon…", Icons.Filled.WaterDrop),
    NUMBER_BASE("numbase", "Hệ thống số", "BIN, OCT, DEC, HEX", Icons.Filled.Numbers),
    SPEED("speed", "Tốc độ", "km/h, m/s, knot…", Icons.Filled.Speed),
    TEMPERATURE("temperature", "Nhiệt độ", "°C, °F, K", Icons.Filled.Thermostat),
    BMI("bmi", "BMI", "Chỉ số cơ thể", Icons.Filled.FitnessCenter);

    companion object {
        fun of(id: String?): Tool? = entries.firstOrNull { it.id == id }
    }
}
