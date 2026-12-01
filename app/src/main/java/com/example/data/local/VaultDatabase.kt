package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.RecordType
import com.example.data.model.TransactionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

@Database(
    entities = [TransactionEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(VaultTypeConverters::class)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: VaultDatabase? = null

        fun getInstance(context: Context): VaultDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VaultDatabase::class.java,
                    "onevault_encrypted_db"
                )
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private fun ts(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
            val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, monthZeroBased)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

        fun initialSeedData(): List<TransactionEntity> = listOf(
            // March 2024 (Mart)
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 145000L, // 1.450,00
                category = "Market",
                categorySubLabel = "Market & Gıda",
                title = "Migros Sanal Market",
                note = "Kişisel temel tüketim",
                paymentChannel = "Kredi Kartı (Bonus)",
                paymentChannelTag = "Temassız",
                timestampMillis = ts(2024, Calendar.MARCH, 24, 16, 42),
                hasDigitalReceipt = true
            ),
            TransactionEntity(
                type = RecordType.SAVING,
                amountMinor = 1000000L, // 10.000,00
                category = "Altın",
                categorySubLabel = "Kıymetli Maden",
                title = "Gram Altın Alımı",
                note = "Fiziki altın portföy eklemesi",
                paymentChannel = "Kasa Hesabı",
                paymentChannelTag = "Özkaynak",
                timestampMillis = ts(2024, Calendar.MARCH, 24, 11, 15),
                hasDigitalReceipt = false
            ),
            TransactionEntity(
                type = RecordType.INCOME,
                amountMinor = 4200000L, // 42.000,00
                category = "Maaş",
                categorySubLabel = "Düzenli Gelir",
                title = "Maaş Yatışı",
                note = "Mart ayı maaş hakediş ödemesi",
                paymentChannel = "Vadesiz TL",
                paymentChannelTag = "Havale",
                timestampMillis = ts(2024, Calendar.MARCH, 23, 8, 30),
                hasDigitalReceipt = true
            ),
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 16500L, // 165,00
                category = "Diğer",
                categorySubLabel = "Kafe & Sosyal",
                title = "Kronotrop Kahve",
                note = "Kahve ve çalışma molası",
                paymentChannel = "Temassız Kart",
                paymentChannelTag = "Temassız",
                timestampMillis = ts(2024, Calendar.MARCH, 23, 15, 10),
                hasDigitalReceipt = false
            ),
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 68000L, // 680,00
                category = "Fatura",
                categorySubLabel = "Faturalar",
                title = "Enerjisa Elektrik Faturası",
                note = "Mart dönemi elektrik tüketimi",
                paymentChannel = "Otomatik Ödeme",
                paymentChannelTag = "Otomatik",
                timestampMillis = ts(2024, Calendar.MARCH, 21, 10, 4),
                hasDigitalReceipt = true
            ),
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 730000L, // 7.300,00
                category = "Kira",
                categorySubLabel = "Konut & Kira",
                title = "Konut Kira Ödemesi",
                note = "Mart ayı apartman kira transferi",
                paymentChannel = "Havale",
                paymentChannelTag = "FAST",
                timestampMillis = ts(2024, Calendar.MARCH, 15, 9, 15),
                hasDigitalReceipt = true
            ),
            TransactionEntity(
                type = RecordType.INCOME,
                amountMinor = 1250000L, // 12.500,00
                category = "Freelance",
                categorySubLabel = "Proje & Danışmanlık",
                title = "UI Mimari Danışmanlık",
                note = "Mobil arayüz tasarım projesi",
                paymentChannel = "Vadesiz TL",
                paymentChannelTag = "EFT",
                timestampMillis = ts(2024, Calendar.MARCH, 12, 14, 20),
                hasDigitalReceipt = true
            ),
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 320000L, // 3.200,00
                category = "Ulaşım",
                categorySubLabel = "Ulaşım & Yakıt",
                title = "Shell Akaryakıt",
                note = "Tam depo yakıt dolumu",
                paymentChannel = "Kredi Kartı",
                paymentChannelTag = "Temassız",
                timestampMillis = ts(2024, Calendar.MARCH, 9, 18, 45),
                hasDigitalReceipt = false
            ),
            TransactionEntity(
                type = RecordType.SAVING,
                amountMinor = 1250000L, // 12.500,00
                category = "Borsa",
                categorySubLabel = "Hisse & Fon",
                title = "Teknoloji Fonu Alımı",
                note = "Aylık düzenli portföy aktarımı",
                paymentChannel = "Yatırım Hesabı",
                paymentChannelTag = "Özkaynak",
                timestampMillis = ts(2024, Calendar.MARCH, 6, 10, 30),
                hasDigitalReceipt = true
            ),
            // February 2024 (Şubat)
            TransactionEntity(
                type = RecordType.INCOME,
                amountMinor = 4550000L, // 45.500,00
                category = "Maaş",
                categorySubLabel = "Düzenli Gelir",
                title = "Şubat Maaş & Prim",
                note = "Aylık maaş ve performans primi",
                paymentChannel = "Vadesiz TL",
                paymentChannelTag = "Havale",
                timestampMillis = ts(2024, Calendar.FEBRUARY, 23, 8, 30),
                hasDigitalReceipt = true
            ),
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 730000L,
                category = "Kira",
                categorySubLabel = "Konut & Kira",
                title = "Şubat Kira Ödemesi",
                note = "Konut kirası",
                paymentChannel = "Havale",
                paymentChannelTag = "FAST",
                timestampMillis = ts(2024, Calendar.FEBRUARY, 15, 9, 0),
                hasDigitalReceipt = true
            ),
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 845000L,
                category = "Market",
                categorySubLabel = "Market & Gıda",
                title = "Aylık Mutfak Alışverişi",
                note = "Şubat temel gıda alışverişleri",
                paymentChannel = "Kredi Kartı",
                paymentChannelTag = "Temassız",
                timestampMillis = ts(2024, Calendar.FEBRUARY, 11, 17, 25),
                hasDigitalReceipt = false
            ),
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 620000L,
                category = "Fatura",
                categorySubLabel = "Faturalar & Aidat",
                title = "Doğalgaz, Elektrik & Aidat",
                note = "Şubat dönemi sabit faturalar",
                paymentChannel = "Otomatik Ödeme",
                paymentChannelTag = "Otomatik",
                timestampMillis = ts(2024, Calendar.FEBRUARY, 8, 10, 15),
                hasDigitalReceipt = true
            ),
            TransactionEntity(
                type = RecordType.SAVING,
                amountMinor = 1250000L,
                category = "Mevduat",
                categorySubLabel = "Vadeli Mevduat",
                title = "Vadeli Mevduat Aktarımı",
                note = "Kısa vadeli likit birikim",
                paymentChannel = "Kasa Hesabı",
                paymentChannelTag = "Özkaynak",
                timestampMillis = ts(2024, Calendar.FEBRUARY, 5, 11, 0),
                hasDigitalReceipt = true
            ),
            // January 2024 (Ocak)
            TransactionEntity(
                type = RecordType.INCOME,
                amountMinor = 4500000L,
                category = "Maaş",
                categorySubLabel = "Düzenli Gelir",
                title = "Ocak Maaş Ödemesi",
                note = "Ocak ayı maaş ödemesi",
                paymentChannel = "Vadesiz TL",
                paymentChannelTag = "Havale",
                timestampMillis = ts(2024, Calendar.JANUARY, 24, 8, 30),
                hasDigitalReceipt = true
            ),
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 728800L,
                category = "Kira",
                categorySubLabel = "Konut & Kira",
                title = "Ocak Kira Ödemesi",
                note = "Konut kirası",
                paymentChannel = "Havale",
                paymentChannelTag = "FAST",
                timestampMillis = ts(2024, Calendar.JANUARY, 15, 9, 10),
                hasDigitalReceipt = true
            ),
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 651600L,
                category = "Market",
                categorySubLabel = "Market & Gıda",
                title = "Macrocenter & Pazar",
                note = "Ocak ayı gıda harcaması",
                paymentChannel = "Kredi Kartı",
                paymentChannelTag = "Temassız",
                timestampMillis = ts(2024, Calendar.JANUARY, 12, 19, 15),
                hasDigitalReceipt = false
            ),
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 543200L,
                category = "Fatura",
                categorySubLabel = "Faturalar & Aidat",
                title = "Kış Dönemi Faturalar",
                note = "Doğalgaz, su ve fiber internet",
                paymentChannel = "Otomatik Ödeme",
                paymentChannelTag = "Otomatik",
                timestampMillis = ts(2024, Calendar.JANUARY, 9, 11, 40),
                hasDigitalReceipt = true
            ),
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 637600L,
                category = "Ulaşım",
                categorySubLabel = "Ulaşım & Yakıt",
                title = "Ulaşım & Bakım",
                note = "Kış lastiği ve yakıt gideri",
                paymentChannel = "Kredi Kartı",
                paymentChannelTag = "Taksit",
                timestampMillis = ts(2024, Calendar.JANUARY, 6, 14, 5),
                hasDigitalReceipt = false
            ),
            TransactionEntity(
                type = RecordType.EXPENSE,
                amountMinor = 804300L,
                category = "Alışveriş",
                categorySubLabel = "Diğer Harcamalar",
                title = "Kışlık Giyim & Sağlık",
                note = "Sezonluk ihtiyaç harcaması",
                paymentChannel = "Kredi Kartı",
                paymentChannelTag = "Temassız",
                timestampMillis = ts(2024, Calendar.JANUARY, 4, 16, 50),
                hasDigitalReceipt = false
            )
        )
    }
}
