package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RecordType {
    INCOME,
    EXPENSE,
    SAVING
}

enum class CurrencyOption(val symbol: String, val displayLabel: String, val code: String) {
    TRY("₺", "Türk Lirası (₺)", "TRY"),
    USD("$", "Amerikan Doları ($)", "USD"),
    EUR("€", "Euro (€)", "EUR")
}

enum class DefaultPeriodOption(val label: String) {
    MONTHLY("Aylık Görünüm"),
    QUARTERLY("3 Aylık Görünüm"),
    YEARLY("Yıllık Görünüm")
}

enum class FirstDayOption(val label: String) {
    MONDAY("Pazartesi"),
    SUNDAY("Pazar")
}

enum class AutoLockOption(val label: String) {
    IMMEDIATE("Anında"),
    ONE_MINUTE("1 Dakika Sonra"),
    FIVE_MINUTES("5 Dakika Sonra"),
    OFF("Kapalı")
}

enum class ThemeModeOption(val label: String, val shortLabel: String) {
    SYSTEM("Sistem Varsayılanı", "Sistem"),
    LIGHT("Açık Tema", "Açık"),
    DARK("Koyu Tema", "Koyu")
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: RecordType,
    val amountMinor: Long,
    val category: String,
    val categorySubLabel: String,
    val title: String,
    val note: String,
    val paymentChannel: String,
    val paymentChannelTag: String = "",
    val timestampMillis: Long,
    val hasDigitalReceipt: Boolean = false
)
