package com.kojo.bobstfaults

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CodeMatcherTest {
    private val db = FaultDb.parse(File("src/main/assets/faults.json").readText())

    @Test fun databaseLoads() {
        assertEquals(151, db.faults.size)
        assertTrue(db.byCode.getValue("B0302008").any { it.title == "Movable guard" })
    }

    @Test fun everyFaultHasItsIcon() {
        db.faults.forEach { f ->
            assertTrue(File("src/main/assets/" + f.icon!!).exists())
            f.causeIcons.filterNotNull().forEach { assertTrue(File("src/main/assets/$it").exists()) }
        }
    }

    @Test fun cleanCode() {
        val r = CodeMatcher.match("RID 51S12  FIL 4711  GEO 12.3  FUN 77  DEF B0302008", db)
        assertEquals(listOf("B0302008"), r.codes)
        assertEquals("4711", r.fields["FIL"])
    }

    @Test fun ocrConfusions() {
        assertEquals(listOf("B0302008"), CodeMatcher.match("DEF BO3O2OO8", db).codes)
        assertEquals(listOf("B0302008"), CodeMatcher.match("DEF 8 0302 008", db).codes)
        assertEquals(listOf("B0303778"), CodeMatcher.match("0303778 Immaterial guard", db).codes)
    }

    @Test fun bareSixDigitsNeedDefLabel() {
        assertEquals(listOf("B0302008"), CodeMatcher.match("Movable guard\nDEF 302008", db).codes)
        assertTrue(CodeMatcher.match("counter 302008", db).codes.isEmpty())
    }

    @Test fun oneDigitOffIsNearMatch() {
        val r = CodeMatcher.match("DEF B0302009", db)
        assertTrue(r.codes.isEmpty())
        assertEquals("B0302008", r.near.single().code)
    }

    @Test fun multipleCodes() {
        assertEquals(listOf("B0401088", "B0304018"), CodeMatcher.match("B0401088 and B0304018", db).codes)
    }

    @Test fun titleFallback() {
        val r = CodeMatcher.match("Gripper bar chain locking device", db)
        assertTrue(r.titleHits.any { it.code == "B0301548" })
    }

    @Test fun noFalsePositives() {
        assertTrue(CodeMatcher.match("FIL 1030200812 random 4402008 SPEED 7500", db).isEmpty)
    }

    @Test fun search() {
        assertTrue(db.search("302008", null).all { it.code == "B0302008" })
        assertTrue(db.search("guard", "Loader AF").all { it.machine == "Loader AF" })
    }
}
