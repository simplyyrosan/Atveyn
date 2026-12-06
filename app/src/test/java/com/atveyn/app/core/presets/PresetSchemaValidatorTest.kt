package com.atveyn.app.core.presets

import com.atveyn.app.core.database.entity.SubjectEntity
import com.atveyn.app.core.database.entity.TimetableEntryEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetSchemaValidatorTest {

    @Test
    fun `export builds valid clean preset without personal or attendance fields`() {
        val subjects = listOf(
            SubjectEntity(id = 1, name = "Circuit Theory", code = "EET2111", colorHex = "#7059FE"),
            SubjectEntity(id = 2, name = "Archived Sub", code = "ARC101", colorHex = "#10B981", isArchived = true)
        )
        val entries = listOf(
            TimetableEntryEntity(
                id = 10,
                subjectId = 1,
                dayOfWeek = 1,
                startTime = "12:00",
                endTime = "13:00",
                room = "E-301",
                faculty = "Prof. Jena",
                classType = "LECTURE"
            ),
            TimetableEntryEntity(
                id = 11,
                subjectId = 2,
                dayOfWeek = 2,
                startTime = "09:00",
                endTime = "10:00"
            )
        )

        val preset = PresetSerializer.buildPresetFromTimetable(
            subjects = subjects,
            entries = entries,
            metadata = PresetMetadata(
                title = "BTech 3rd Sem ECE",
                description = "Section U2",
                institution = "ITER",
                course = "ECE",
                semester = "Sem 3",
                tags = listOf("ece", "sem3")
            )
        )

        val json = PresetSerializer.toJsonString(preset)
        assertFalse(json.contains("classSessions"))
        assertFalse(json.contains("attendance"))
        assertFalse(json.contains("Archived Sub"))

        val validation = PresetSchemaValidator.validateJsonString(json)
        assertTrue("Expected valid preset JSON, got: ${validation.errors}", validation.isValid)
    }

    @Test
    fun `rejects preset JSON containing attendance or personal keys`() {
        val maliciousJson = """
            {
              "schemaVersion": 1,
              "type": "atveyn_timetable_preset",
              "metadata": {
                "title": "Test",
                "institution": "Test Uni",
                "course": "CSE",
                "semester": "Sem 3"
              },
              "subjects": [
                { "key": "sub_1", "name": "Math", "code": "MTH101", "colorHex": "#7059FE" }
              ],
              "schedule": [
                { "subjectKey": "sub_1", "dayOfWeek": 1, "startTime": "09:00", "endTime": "10:00", "classType": "LECTURE" }
              ],
              "classSessions": [
                { "date": "2026-10-01", "status": "PRESENT" }
              ],
              "registrationNumber": "2341011223"
            }
        """.trimIndent()

        val result = PresetSchemaValidator.validateJsonString(maliciousJson)
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("prohibited", ignoreCase = true) })
    }

    @Test
    fun `rejects invalid time ranges, unsupported days, and broken subjectKey`() {
        val badPreset = TimetablePreset(
            metadata = PresetMetadata(title = "Bad", institution = "Uni", course = "CSE", semester = "Sem 1"),
            subjects = listOf(PresetSubject(key = "sub_1", name = "Math", code = "M1", colorHex = "NOT_HEX")),
            schedule = listOf(
                PresetScheduleEntry(subjectKey = "sub_1", dayOfWeek = 9, startTime = "14:00", endTime = "13:00"),
                PresetScheduleEntry(subjectKey = "missing_key", dayOfWeek = 1, startTime = "10:00", endTime = "11:00")
            )
        )

        val res = PresetSchemaValidator.validateModel(badPreset)
        assertFalse(res.isValid)
        assertTrue(res.errors.any { it.contains("colorHex") })
        assertTrue(res.errors.any { it.contains("dayOfWeek") })
        assertTrue(res.errors.any { it.contains("start must be earlier than end") })
        assertTrue(res.errors.any { it.contains("unknown subjectKey") })
    }

    @Test
    fun `detects overlapping slots as warning in schema validation`() {
        val overlappingPreset = TimetablePreset(
            metadata = PresetMetadata(title = "Overlap", institution = "Uni", course = "CSE", semester = "Sem 1"),
            subjects = listOf(
                PresetSubject(key = "sub_1", name = "Math", code = "M1", colorHex = "#7059FE"),
                PresetSubject(key = "sub_2", name = "Lab", code = "L1", colorHex = "#10B981")
            ),
            schedule = listOf(
                PresetScheduleEntry(subjectKey = "sub_1", dayOfWeek = 1, startTime = "10:00", endTime = "12:00"),
                PresetScheduleEntry(subjectKey = "sub_2", dayOfWeek = 1, startTime = "11:00", endTime = "13:00", classType = PresetClassType.LAB)
            )
        )

        val res = PresetSchemaValidator.validateModel(overlappingPreset)
        assertTrue(res.isValid)
        assertTrue(res.warnings.isNotEmpty())
    }
}
