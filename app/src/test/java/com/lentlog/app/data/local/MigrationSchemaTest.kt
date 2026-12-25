package com.lentlog.app.data.local

import com.lentlog.app.domain.LoanDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MigrationSchemaTest {

    @Test
    fun migrationOneToTwoMatchesEntityDefaultAndSchemaV2() {
        assertEquals(1, LentLogDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, LentLogDatabase.MIGRATION_1_2.endVersion)
        assertEquals(
            "ALTER TABLE loans ADD COLUMN direction TEXT NOT NULL DEFAULT 'LENT'",
            LentLogDatabase.MIGRATION_1_2_SQL
        )

        val defaultEntity = LoanEntity(
            personName = "Legacy",
            amountMinor = 1000L,
            lentDateEpochDay = 20000L,
            dueDateEpochDay = null,
            note = "",
            createdAtEpochMillis = 1L
        )
        assertEquals("LENT", defaultEntity.direction)
        assertEquals(LoanDirection.LENT, defaultEntity.toDomain().direction)
    }

    @Test
    fun exportedSchemasV1AndV2MatchMigrationExactly() {
        val schemaV1 = File("schemas/com.lentlog.app.data.local.LentLogDatabase/1.json")
        assertTrue("Expected schema 1.json at ${schemaV1.absolutePath}", schemaV1.exists())
        val contentV1 = schemaV1.readText()
        assertTrue(contentV1.contains("\"version\": 1"))
        assertFalse(
            "Schema v1 should not yet contain direction column",
            contentV1.contains("\"columnName\": \"direction\"")
        )

        val schemaV2 = File("schemas/com.lentlog.app.data.local.LentLogDatabase/2.json")
        assertTrue("Expected schema 2.json at ${schemaV2.absolutePath}", schemaV2.exists())
        val contentV2 = schemaV2.readText()
        assertTrue(contentV2.contains("\"version\": 2"))
        assertTrue(contentV2.contains("\"columnName\": \"direction\""))
        assertTrue(contentV2.contains("\"notNull\": true"))
        assertTrue(contentV2.contains("\"defaultValue\": \"'LENT'\""))
        assertTrue(contentV2.contains("`direction` TEXT NOT NULL DEFAULT 'LENT'"))
    }
}
