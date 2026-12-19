package com.raddware.flaremap.core.data.inventory

import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The CSV files of the export, each as the whole text a spreadsheet opens. */
class ExportCsvTest {
    @Test
    fun aCellIsQuotedWhenItNeedsToBe() {
        assertEquals("\uFEFFa,,c\r\n", csvText(listOf(listOf("a", null, "c"))))
        assertEquals(
            "\uFEFF\"a,b\",\"say \"\"hi\"\"\",\"two\nlines\",\" padded\"\r\n",
            csvText(listOf(listOf("a,b", "say \"hi\"", "two\nlines", " padded"))),
        )
    }

    @Test
    fun aCellCannotStartAFormula() {
        val typed = listOf("=1+1", "+1", "-1", "@SUM(A1)", "\t=1", "\r=1", "1-1")

        assertEquals("\uFEFF'=1+1,'+1,'-1,'@SUM(A1),\"'\t'=1\",\"'\r'=1\",1-1\r\n", csvText(listOf(typed)))
    }

    /** Excel splits on `;` where the decimal mark is a comma; a quote in the middle of a line then does nothing. */
    @Test
    fun aCellCannotStartAFormulaWhereASpreadsheetSplitsOnAnotherMark() {
        val typed = listOf("x;=1+1", "x\t@A1", "x\n-1", "x; +1", "x;y", "x\ty", "x-1; 2=2")

        assertEquals(
            "\uFEFF\"x;'=1+1\",\"x\t'@A1\",\"x\n'-1\",\"x; '+1\",\"x;y\",\"x\ty\",\"x-1; 2=2\"\r\n",
            csvText(listOf(typed)),
        )
    }

    /** Read with `;`, the quotes around the sign would be taken away and leave a cell that is exactly `=1+1`. */
    @Test
    fun aQuoteBeforeTheSignDoesNotGetAFormulaThrough() {
        assertEquals("\uFEFF\"x;\"\"'=1+1;y\"\r\n", csvText(listOf(listOf("x;\"=1+1;y"))))
        assertEquals("\uFEFF\"x\t \"\"\"\" '-1\"\r\n", csvText(listOf(listOf("x\t \"\" -1"))))
    }

    /** The price of the guard: every line of a list typed with dashes gets the apostrophe, the first one too (S895). */
    @Test
    fun aListTypedWithDashesGetsAnApostropheOnEachOfItsLines() {
        assertEquals(
            "\uFEFF\"'- rash\n'- itch\",\"Today:\n'- rash\"\r\n",
            csvText(listOf(listOf("- rash\n- itch", "Today:\n- rash"))),
        )
    }

    @Test
    fun thePeopleFile() = withDatabase { database ->
        database.assertSheet(
            "people",
            "Person,Relation,Hidden,Added",
            "Sam,Me,No,2026-12-18",
            "\"Alex, \"\"Al\"\"\",Someone I care for,Yes,2026-12-18",
        )
    }

    @Test
    fun theIllnessesFileHasARowPerMetricAndTheArchivedIllness() = withDatabase { database ->
        database.assertSheet(
            "illnesses",
            "Person,Illness,Added,Archived,Metric,Type,Unit,Better when,Required in check-in,No longer used since",
            "Sam,Eczema,2026-12-18,,Itch,Scale 0 to 10,,Lower,Yes,",
            "Sam,Eczema,2026-12-18,,Spots,Count,spots,Lower,No,",
            "Sam,Eczema,2026-12-18,,Areas,Body area,,,No,",
            "Sam,Eczema,2026-12-18,,Notes,Note,,,No,2026-12-18",
            "Sam,Eczema,2026-12-18,,Slept badly,Yes or no,,,No,",
            "Sam,Asthma,2026-12-18,2026-12-18,,,,,,",
        )
    }

    @Test
    fun theCheckInsFileHasARowPerValueAndNoDrinkOfAMeal() = withDatabase { database ->
        database.assertSheet(
            "check-ins",
            "Person,Date,Time,Illness,Item,Value,Unit",
            "Sam,2026-12-18,08:30,Eczema,Itch,7\u20138,",
            "Sam,2026-12-18,08:30,Eczema,Spots,3,spots",
            "Sam,2026-12-18,08:30,Eczema,Areas,\"Face 5; Neck (back) 2\",",
            "Sam,2026-12-18,08:30,Eczema,Notes,'=SUM(A1),",
            "Sam,2026-12-18,08:30,Eczema,Slept badly,Yes,",
            "Sam,2026-12-18,08:30,,Check-in note,\"Felt\ntired\",",
            "Sam,2026-12-18,08:30,,Travel,Yes,",
            "Sam,2026-12-18,08:30,,Stressful day,Yes,",
            "Sam,2026-12-18,08:30,,Stress,4,",
            "Sam,2026-12-18,09:30,,Exercise,30,minutes",
            "\"Alex, \"\"Al\"\"\",2026-12-18,08:30,,Water,1,glasses",
        )
    }

    @Test
    fun theMealsFileHasTheTagsAndDrinksAndTheZoneOfEachMeal() = withDatabase { database ->
        database.assertSheet(
            "meals",
            "Person,Date,Time,Meal,Portion,Tags,Drinks,Eating out",
            "Sam,2026-12-18,08:30,Porridge,Small,\"Dairy; Oats\",Water: 2 glasses,No",
            "\"Alex, \"\"Al\"\"\",2026-12-18,15:30,,Large,,,Yes",
        )
    }

    @Test
    fun theSleepFileHasNightsAndNaps() = withDatabase { database ->
        database.assertSheet(
            "sleep",
            "Person,Type,Date,Start,End,Minutes,Quality (1 to 5),Times woken,Woken by,Tags,Day type",
            "Sam,Night,2026-12-18,2026-12-17 23:30,2026-12-18 07:30,480,4,2,Eczema," +
                "\"Late meal; Screens\",Work day",
            "\"Alex, \"\"Al\"\"\",Nap,2026-12-18,2026-12-18 13:30,2026-12-18 13:55,25,,,,,",
        )
    }

    @Test
    fun theTreatmentsFileHasARowPerDoseAndTheTreatmentWithNone() = withDatabase { database ->
        database.assertSheet(
            "treatments",
            "Person,Treatment,Type,Dose note,Illnesses,As needed,Start date,Stop date,Date,Scheduled time,Status," +
                "Marked at,Reason",
            "Sam,Cream,Cream,Thin layer,Eczema,No,2026-12-10,2026-12-18,2026-12-18,08:00,Taken,2026-12-18 08:30,",
            "Sam,Cream,Cream,Thin layer,Eczema,No,2026-12-10,2026-12-18,2026-12-18,20:00,Skipped,2026-12-18 08:30," +
                "Ran out",
            "Sam,Inhaler,Medicine,,,Yes,2026-12-18,,,,,,",
        )
    }

    @Test
    fun theFilesAreInTheLanguageAskedFor() = withDatabase { database ->
        database.fillEveryTable()
        val sheets = database.sheets(AppLanguage.Arabic)

        assertContains(sheets.getValue("meals"), "صغيرة,\"ألبان; Oats\",الماء: كوبان,لا")
        assertContains(sheets.getValue("check-ins"), "Eczema,Areas,\"الوجه 5; الرقبة (من الخلف) 2\",")
        assertContains(sheets.getValue("people"), "الشخص,الصلة,مخفي,تاريخ الإضافة\r\nSam,أنا,لا,")
    }

    @Test
    fun aStoredKeyOrZoneTheAppDoesNotKnowIsStillExported() = withDatabase { database ->
        database.fillEveryTable()
        database.execute("UPDATE tracker_entry SET tracker_key = 'cycle', zone_id = 'Mars/Base' WHERE id = 'k3'")
        database.execute("UPDATE night SET day_kind = 'holiday'")
        database.execute("UPDATE food_tag SET starter_key = 'insects' WHERE id = 't1'")
        val sheets = database.sheets(AppLanguage.English)

        // The device's zone stands in for the unknown one: 09:30 in UTC.
        assertContains(sheets.getValue("check-ins"), "Sam,2026-12-18,12:30,,cycle,30,\r\n")
        assertContains(sheets.getValue("sleep"), ",holiday\r\n")
        assertContains(sheets.getValue("meals"), ",\"insects; Oats\",")
    }

    /** Invisible marks would keep a search or a filter in a spreadsheet from matching (owner, 2026-12-19; S894). */
    @Test
    fun noCellHoldsAnIsolateMark() = withDatabase { database ->
        database.fillEveryTable()

        for (language in AppLanguage.entries) {
            for ((name, text) in database.sheets(language)) {
                assertTrue(text.none { it in '\u2066'..'\u2069' }, "$name in $language")
            }
        }
    }

    private suspend fun AppDatabase.assertSheet(name: String, vararg lines: String) {
        fillEveryTable()
        assertEquals("\uFEFF" + lines.joinToString("") { "$it\r\n" }, sheets(AppLanguage.English).getValue(name))
    }

    private suspend fun AppDatabase.sheets(language: AppLanguage): Map<String, String> =
        exportFiles(RoomDataExportReader(this).read {}, cells(language), EVENING, DAY_NAME).drop(1)
            .associate { file ->
                val name = file.name.removePrefix("flaremap-$DAY_NAME-").removeSuffix(".csv")
                name to file.content().decodeToString()
            }
}

private const val DAY_NAME = "2026-12-19"
