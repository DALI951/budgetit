package com.budgetit.app

import com.budgetit.app.update.UpdateManager
import com.budgetit.app.util.CalculatorEngine
import com.budgetit.app.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetCoreTest {
    @Test
    fun calculator_handlesPrecedenceAndOperators() {
        assertEquals(35.0, CalculatorEngine.evaluate("25+10")!!, 0.001)
        assertEquals(14.0, CalculatorEngine.evaluate("2+3x4")!!, 0.001)
        assertEquals(7.5, CalculatorEngine.evaluate("15÷2")!!, 0.001)
        assertEquals(12.25, CalculatorEngine.evaluate("20.5-8.25")!!, 0.001)
        assertEquals("35", CalculatorEngine.formatDisplay(35.0))
        assertEquals("35.5", CalculatorEngine.formatDisplay(35.50))
    }

    @Test
    fun formatters_formatsTunisianDinarAndPrivacyMode() {
        assertEquals("35.00 د.ت", Formatters.formatMoney(35.0, "TND"))
        assertEquals("10 د.ت", Formatters.formatMoney(10.0, "TND", compactWhole = true))
        assertEquals("+ 35.00 د.ت", Formatters.formatMoney(35.0, "TND", forcePlus = true))
        assertEquals("- 10.00 د.ت", Formatters.formatMoney(10.0, "TND", forceMinus = true))
        assertEquals("••••", Formatters.formatMoney(35.0, "TND", hideBalances = true))
    }

    @Test
    fun updateManager_comparesSemanticVersions() {
        assertTrue(UpdateManager.compareSemVer("v1.0.1", "1.0.0") > 0)
        assertTrue(UpdateManager.compareSemVer("v2.0.0", "v1.9.9") > 0)
        assertEquals(0, UpdateManager.compareSemVer("v1.0.0", "1.0.0"))
        assertTrue(UpdateManager.compareSemVer("1.0.0", "v1.1.0") < 0)
    }
}
