package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.VaultDatabase
import com.example.data.model.CurrencyOption
import com.example.data.model.RecordType
import com.example.util.VaultFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("OneVault", appName)
  }

  @Test
  fun `formatters and initial vault seed data are valid`() {
    val seeds = VaultDatabase.initialSeedData()
    assertTrue(seeds.isNotEmpty())
    assertTrue(seeds.any { it.type == RecordType.INCOME })
    assertTrue(seeds.any { it.type == RecordType.EXPENSE })
    assertTrue(seeds.any { it.type == RecordType.SAVING })

    val formattedIncome = VaultFormatters.formatSignedCurrency(
      amountMinor = 4_250_000L,
      type = RecordType.INCOME,
      currency = CurrencyOption.TRY
    )
    assertEquals("+₺42.500,00", formattedIncome)
  }
}
