package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.VaultDatabase
import com.example.data.model.CurrencyOption
import com.example.data.model.RecordType
import com.example.util.VaultFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp")
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("OneVault", appName)
  }

  @Test
  fun `main activity launches and navigates across all tabs without crashing`() {
    assertTrue(composeTestRule.onAllNodesWithText("Ana Sayfa").fetchSemanticsNodes().isNotEmpty())
    composeTestRule.onNodeWithTag("privacy_shield_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_history").performClick()
    composeTestRule.onNodeWithTag("history_new_record_fab").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_analysis").performClick()
    composeTestRule.onNodeWithTag("analysis_tab_matrix").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_settings").performClick()
    composeTestRule.onNodeWithTag("settings_theme_light").performClick()
    composeTestRule.onNodeWithTag("settings_theme_dark").performClick()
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
