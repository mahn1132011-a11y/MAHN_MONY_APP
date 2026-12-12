package com.mahn.mony.core.finance

import com.mahn.mony.data.local.db.entities.CategoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class FinanceCoreTest {

    @Test
    fun currencyConversionBetweenSypUsdAndEurIsAccurate() {
        val usdRate = 15_000.0
        val eurRate = 16_500.0

        assertEquals(150_000.0, CurrencyConverter.toSyp(10.0, AppCurrency.USD, usdRate, eurRate), 0.001)
        assertEquals(20.0, CurrencyConverter.fromSyp(300_000.0, AppCurrency.USD, usdRate, eurRate), 0.001)
        assertEquals(11.0, CurrencyConverter.convert(10.0, AppCurrency.EUR, AppCurrency.USD, usdRate, eurRate), 0.001)
    }

    @Test
    fun zeroExchangeRateReturnsZeroSafelyWithoutNaN() {
        assertEquals(0.0, CurrencyConverter.fromSyp(50_000.0, AppCurrency.USD, 0.0, 0.0), 0.0)
        assertEquals(0.0, CurrencyConverter.toSyp(10.0, AppCurrency.EUR, 0.0, 0.0), 0.0)
    }

    @Test
    fun autoClassifierSuggestsExpectedArabicExpenseCategory() {
        val cats = listOf(
            CategoryEntity(accountId = "a1", name = "الطعام", flowType = "EXPENSE", iconKey = "FOOD", colorHex = 0xFF0000),
            CategoryEntity(accountId = "a1", name = "المواصلات", flowType = "EXPENSE", iconKey = "CAR", colorHex = 0xFF0000),
            CategoryEntity(accountId = "a1", name = "الصحة", flowType = "EXPENSE", iconKey = "MED", colorHex = 0xFF0000)
        )
        assertEquals("الطعام", AutoCategoryClassifier.suggestCategory("غداء في مطعم", cats)?.name)
        assertEquals("المواصلات", AutoCategoryClassifier.suggestCategory("أجرة تاكسي", cats)?.name)
        assertNotNull(AutoCategoryClassifier.suggestCategory("شراء دواء من الصيدلية", cats))
    }
}
