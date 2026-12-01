package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.HolidayVillage
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Movie
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.CurrencyOption
import com.example.data.model.RecordType
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object VaultFormatters {
    private val trLocale = Locale("tr", "TR")

    val turkishMonthsFull = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    )

    val turkishMonthsShort = listOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara"
    )

    private val trSymbols = DecimalFormatSymbols(trLocale).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    fun formatAmountNumber(amountMinor: Long): String {
        val absMinor = kotlin.math.abs(amountMinor)
        val whole = absMinor / 100.0
        val df = DecimalFormat("#,##0.00", trSymbols)
        return df.format(whole)
    }

    fun splitWholeAndDecimal(amountMinor: Long): Pair<String, String> {
        val absMinor = kotlin.math.abs(amountMinor)
        val integerPart = absMinor / 100
        val decimalPart = absMinor % 100
        val intFmt = DecimalFormat("#,##0", trSymbols).format(integerPart)
        val decFmt = String.format(Locale.US, ",%02d", decimalPart)
        return intFmt to decFmt
    }

    fun formatSignedCurrency(
        amountMinor: Long,
        type: RecordType,
        currency: CurrencyOption
    ): String {
        val number = formatAmountNumber(amountMinor)
        return when (type) {
            RecordType.INCOME -> "+${currency.symbol}$number"
            RecordType.EXPENSE -> "-${currency.symbol}$number"
            RecordType.SAVING -> "${currency.symbol}$number"
        }
    }

    fun formatNetCurrency(
        netMinor: Long,
        currency: CurrencyOption
    ): String {
        val sign = if (netMinor >= 0) "+" else "-"
        return "$sign${currency.symbol}${formatAmountNumber(netMinor)}"
    }

    fun formatPlainCurrency(
        amountMinor: Long,
        currency: CurrencyOption
    ): String {
        return "${currency.symbol}${formatAmountNumber(amountMinor)}"
    }

    fun formatCompactCurrency(
        amountMinor: Long,
        currency: CurrencyOption
    ): String {
        val integerPart = kotlin.math.abs(amountMinor) / 100
        val df = DecimalFormat("#,##0", trSymbols)
        return "${currency.symbol}${df.format(integerPart)}"
    }

    fun formatDateFull(millis: Long): String {
        val sdf = SimpleDateFormat("d MMMM yyyy", trLocale)
        return sdf.format(Date(millis))
    }

    fun formatDateWithDayName(millis: Long): String {
        val sdf = SimpleDateFormat("d MMMM yyyy EEEE", trLocale)
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("d MMMM yyyy, HH:mm", trLocale)
        return sdf.format(Date(millis))
    }

    fun formatTimeOnly(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", trLocale)
        return sdf.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd.MM.yyyy", trLocale)
        return sdf.format(Date(millis))
    }

    fun formatMonthYear(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val month = turkishMonthsFull.getOrElse(cal.get(Calendar.MONTH)) { "" }
        val year = cal.get(Calendar.YEAR)
        return "$month $year"
    }

    fun formatDayMonth(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = turkishMonthsFull.getOrElse(cal.get(Calendar.MONTH)) { "" }
        return "$day $month"
    }

    fun formatGroupHeader(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val now = Calendar.getInstance()

        val dayKey = dayKey(cal)
        val todayKey = dayKey(now)
        val yesterdayCal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayKey = dayKey(yesterdayCal)

        val dayNum = cal.get(Calendar.DAY_OF_MONTH)
        val monthName = turkishMonthsFull.getOrElse(cal.get(Calendar.MONTH)) { "" }
        val dayName = SimpleDateFormat("EEEE", trLocale).format(Date(millis))

        return when (dayKey) {
            todayKey -> "Bugün, $dayNum $monthName"
            yesterdayKey -> "Dün, $dayNum $monthName"
            else -> "$dayNum $monthName $dayName"
        }
    }

    fun dayKey(cal: Calendar): String =
        "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"

    fun yearOf(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.YEAR)

    fun monthOf(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.MONTH)

    fun categoryIcon(category: String, type: RecordType, title: String = ""): ImageVector {
        val lowerTitle = title.lowercase(trLocale)
        if (lowerTitle.contains("kahve")) return Icons.Filled.Coffee
        if (lowerTitle.contains("elektrik")) return Icons.Filled.ElectricBolt

        return when (category) {
            "Maaş" -> Icons.Filled.Payments
            "Prim", "Prim / İkramiye" -> Icons.Filled.CardGiftcard
            "Kira Geliri" -> Icons.Filled.HolidayVillage
            "Temettü", "Temettü / Yatırım" -> Icons.Filled.TrendingUp
            "Freelance", "Serbest Meslek" -> Icons.Filled.LaptopMac
            "Diğer Gelir" -> Icons.Filled.Paid

            "Market" -> Icons.Filled.ShoppingCart
            "Fatura" -> Icons.Filled.ReceiptLong
            "Kira" -> Icons.Filled.Home
            "Ulaşım" -> Icons.Filled.DirectionsSubway
            "Alışveriş" -> Icons.Filled.Checkroom
            "Sağlık" -> Icons.Filled.Favorite
            "Eğlence" -> Icons.Filled.Movie

            "Nakit" -> Icons.Filled.Payments
            "Altın" -> Icons.Filled.MonetizationOn
            "Döviz" -> Icons.Filled.CurrencyExchange
            "Borsa" -> Icons.Filled.TrendingUp
            "Mevduat" -> Icons.Filled.AccountBalance

            else -> when (type) {
                RecordType.INCOME -> Icons.Filled.Payments
                RecordType.EXPENSE -> Icons.Filled.MoreHoriz
                RecordType.SAVING -> Icons.Filled.Savings
            }
        }
    }
}
