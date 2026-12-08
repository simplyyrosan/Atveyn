package com.atveyn.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TimetablePresetHelperTest {

    @Test
    fun parsePresetJson_validPreset_returnsSubjectsAndTimingsOnly() {
        val json = """
            {
              "schemaVersion": 1,
              "type": "atveyn-timetable-preset",
              "id": "iter-3rd-sem",
              "name": "3rd Sem CSE",
              "institution": "ITER",
              "semester": "3rd Sem",
              "author": "simplyyrosan",
              "subjects": [
                { "id": 1, "name": "Circuit Theory", "code": "CT", "colorHex": "#7059FE", "targetThreshold": 75.0 },
                { "id": 2, "name": "Microeconomics", "code": "IM", "colorHex": "#06B6D4", "targetThreshold": 80.0 }
              ],
              "timetableEntries": [
                { "subjectId": 1, "dayOfWeek": 1, "startTime": "13:50", "endTime": "15:50", "room": "E-009" },
                { "subjectId": 2, "dayOfWeek": 2, "startTime": "09:00", "endTime": "10:00", "room": "E-222" }
              ]
            }
        """.trimIndent()

        val preset = TimetablePresetHelper.parsePresetJson(json)
        assertNotNull(preset)
        assertEquals("3rd Sem CSE", preset!!.name)
        assertEquals("ITER", preset.institution)
        assertEquals(2, preset.subjects.size)
        assertEquals(2, preset.timetableEntries.size)
        assertEquals("13:50", preset.timetableEntries[0].startTime)
        assertEquals("E-009", preset.timetableEntries[0].room)
    }

    @Test
    fun parsePresetJson_invalidTimeOrEmptySubjects_returnsNull() {
        val invalidJson = """
            {
              "name": "Broken Preset",
              "subjects": [],
              "timetableEntries": []
            }
        """.trimIndent()
        assertNull(TimetablePresetHelper.parsePresetJson(invalidJson))
    }
}
