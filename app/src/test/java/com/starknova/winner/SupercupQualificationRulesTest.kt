package com.starknova.winner

import com.starknova.winner.domain.SupercupQualificationRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SupercupQualificationRulesTest {
    @Test
    fun oneSlotIsReservedForLeagueChampion() {
        assertEquals("LIGAS", SupercupQualificationRules.slotForCategory("LIGA"))
    }

    @Test
    fun oneSlotIsReservedForCupChampion() {
        assertEquals("COPAS", SupercupQualificationRules.slotForCategory("COPA"))
    }

    @Test
    fun supercupCannotQualifyItself() {
        assertNull(SupercupQualificationRules.slotForCategory("SUPERCOPA"))
    }

    @Test
    fun requiredSlotsRemainOnePerCategory() {
        assertEquals(1, SupercupQualificationRules.REQUIRED_SLOTS_PER_CATEGORY)
    }
}
