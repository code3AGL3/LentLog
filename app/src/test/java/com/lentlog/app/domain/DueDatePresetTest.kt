package com.lentlog.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DueDatePresetTest {

    @Test
    fun presetsOffsetRelativeToSelectedLoanDate() {
        val base = LocalDate.of(2026, 12, 10).toEpochDay()
        assertEquals(LocalDate.of(2026, 12, 17).toEpochDay(), DueDatePreset.PLUS_7_DAYS.applyTo(base))
        assertEquals(LocalDate.of(2026, 12, 25).toEpochDay(), DueDatePreset.PLUS_15_DAYS.applyTo(base))
        assertEquals(LocalDate.of(2027, 1, 9).toEpochDay(), DueDatePreset.PLUS_30_DAYS.applyTo(base))
        assertEquals(LocalDate.of(2027, 1, 10).toEpochDay(), DueDatePreset.PLUS_1_MONTH.applyTo(base))
    }

    @Test
    fun plusOneMonthClampsMonthEndForNonLeapAndLeapYears() {
        val nonLeapJan31 = LocalDate.of(2026, 1, 31).toEpochDay()
        assertEquals(LocalDate.of(2026, 2, 28).toEpochDay(), DueDatePreset.PLUS_1_MONTH.applyTo(nonLeapJan31))

        val leapJan31 = LocalDate.of(2024, 1, 31).toEpochDay()
        assertEquals(LocalDate.of(2024, 2, 29).toEpochDay(), DueDatePreset.PLUS_1_MONTH.applyTo(leapJan31))
    }
}
