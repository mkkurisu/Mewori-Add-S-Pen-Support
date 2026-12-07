package com.mewori.app.domain.model

import com.mewori.app.R
import com.mewori.app.core.spen.DrawingSessionReducer
import com.mewori.app.core.spen.DrawingUiState
import com.mewori.app.core.spen.classifyCustomColorFamilyRes
import com.mewori.app.core.spen.defaultPenColorNameRes
import com.mewori.app.core.util.StrokeHitTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DomainModelsTest {

    @Test
    fun drawingStroke_roundTripSerialization_preservesAllFields() {
        val json = Json { ignoreUnknownKeys = true }
        val strokes = listOf(
            DrawingStroke(
                id = 1L,
                tool = PenToolType.HIGHLIGHTER,
                colorArgb = MeworiPenPalette.DEFAULT_HIGHLIGHTER_COLOR,
                strokeWidthDp = 16f,
                alpha = 0.36f,
                points = listOf(
                    StrokePoint(0.1f, 0.2f, 1.0f),
                    StrokePoint(0.5f, 0.6f, 0.8f),
                ),
            ),
            DrawingStroke(
                id = 2L,
                tool = PenToolType.ERASER,
                colorArgb = 0L,
                strokeWidthDp = 20f,
                alpha = 1.0f,
                points = listOf(StrokePoint(0.3f, 0.4f, 1.0f)),
            ),
        )

        val encoded = json.encodeToString(strokes)
        val decoded = json.decodeFromString<List<DrawingStroke>>(encoded)
        assertEquals(strokes, decoded)
    }

    @Test
    fun specialDay_yearlyAndWeeklyRepeat_workCleanly() {
        val valentines = SpecialDay(
            id = 1L,
            epochDay = LocalDate.of(2026, 2, 14).toEpochDay(),
            title = "Sevgililer Günü",
            categoryLabel = "Sevgililer Günü",
            repeatRule = SpecialDayRepeat.YEARLY,
        )
        val dec2026 = LocalDate.of(2026, 12, 5)
        assertEquals(LocalDate.of(2027, 2, 14), valentines.nextOccurrenceOnOrAfter(dec2026))
        assertTrue(valentines.occursOn(LocalDate.of(2027, 2, 14)))

        val weekly = SpecialDay(
            id = 2L,
            epochDay = LocalDate.of(2026, 12, 7).toEpochDay(),
            title = "Pazartesi Spor",
            categoryLabel = "Spor",
            repeatRule = SpecialDayRepeat.WEEKLY,
        )
        assertTrue(weekly.occursOn(LocalDate.of(2026, 12, 14)))
        assertEquals(LocalDate.of(2026, 12, 14), weekly.nextOccurrenceOnOrAfter(LocalDate.of(2026, 12, 8)))
    }

    @Test
    fun specialDay_monthlyRepeat_clamps31stToFebruaryEnd() {
        val monthly = SpecialDay(
            id = 3L,
            epochDay = LocalDate.of(2026, 1, 31).toEpochDay(),
            title = "Kira",
            categoryLabel = "Ödeme",
            repeatRule = SpecialDayRepeat.MONTHLY,
        )
        assertTrue(monthly.occursOn(LocalDate.of(2026, 2, 28)))
        assertEquals(
            LocalDate.of(2026, 2, 28),
            monthly.nextOccurrenceOnOrAfter(LocalDate.of(2026, 2, 1)),
        )
    }

    @Test
    fun taskItem_and_voiceNote_formatting_works() {
        val task = TaskItem(
            id = 1L,
            epochDay = 20000L,
            title = "Test",
            alarmEnabled = true,
            alarmHour = 8,
            alarmMinute = 5,
        )
        assertEquals("08:05", task.formattedAlarmTime)

        val voice = VoiceNoteItem(
            id = 1L,
            epochDay = 20000L,
            title = "Kayıt",
            filePath = "/tmp/test.m4a",
            durationMillis = 65_000L,
        )
        assertEquals("01:05", voice.formattedDuration)
    }

    @Test
    fun strokeHitTest_ignoresEmptyAreaAndFindsTouchedStroke() {
        val stroke = DrawingStroke(
            id = 42L,
            tool = PenToolType.PEN,
            colorArgb = MeworiPenPalette.DEFAULT_PEN_COLOR,
            strokeWidthDp = 4f,
            alpha = 1f,
            points = listOf(StrokePoint(0.2f, 0.2f), StrokePoint(0.6f, 0.2f)),
        )
        assertFalse(StrokeHitTest.touchesAnyStroke(listOf(StrokePoint(0.9f, 0.9f)), listOf(stroke)))
        assertEquals(
            setOf(42L),
            StrokeHitTest.findTouchedStrokeIds(listOf(StrokePoint(0.4f, 0.21f)), listOf(stroke)),
        )
    }

    @Test
    fun specialDay_pastNonRepeating_returnsNull_whilePastRepeating_advancesForward() {
        val today = LocalDate.of(2026, 12, 6)
        val pastNonRepeat = SpecialDay(
            id = 10L,
            epochDay = LocalDate.of(2026, 12, 1).toEpochDay(),
            title = "Tek seferlik",
            repeatRule = SpecialDayRepeat.NONE,
        )
        assertEquals(null, pastNonRepeat.nextOccurrenceOnOrAfter(today))

        val pastDaily = pastNonRepeat.copy(id = 11L, repeatRule = SpecialDayRepeat.DAILY)
        assertEquals(today, pastDaily.nextOccurrenceOnOrAfter(today))

        val pastWeekly = pastNonRepeat.copy(id = 12L, repeatRule = SpecialDayRepeat.WEEKLY)
        assertEquals(LocalDate.of(2026, 12, 8), pastWeekly.nextOccurrenceOnOrAfter(today))

        val pastMonthly = pastNonRepeat.copy(id = 13L, repeatRule = SpecialDayRepeat.MONTHLY)
        assertEquals(LocalDate.of(2027, 1, 1), pastMonthly.nextOccurrenceOnOrAfter(today))
    }

    @Test
    fun appColorTheme_parsesKnownAndRejectsUnknownNames() {
        assertEquals(
            com.mewori.app.data.local.datastore.AppColorTheme.CRIMSON,
            com.mewori.app.data.local.datastore.AppColorTheme.fromName("CRIMSON"),
        )
        assertEquals(
            com.mewori.app.data.local.datastore.AppColorTheme.WALLPAPER,
            com.mewori.app.data.local.datastore.AppColorTheme.fromName("WALLPAPER"),
        )
        assertEquals(null, com.mewori.app.data.local.datastore.AppColorTheme.fromName("UNKNOWN"))
    }

    @Test
    fun diaryReference_and_voiceNotePageIndex_defaultsWorkCleanly() {
        val ref = DiaryReference(
            id = 5L,
            sourceEpochDay = 20100L,
            targetEpochDay = 20070L,
            note = "Follow-up memory",
        )
        assertEquals(20100L, ref.sourceEpochDay)
        assertEquals(20070L, ref.targetEpochDay)
        assertEquals("Follow-up memory", ref.note)

        val notebookVoice = VoiceNoteItem(
            id = 1L,
            epochDay = 20100L,
            title = "Planner note",
            filePath = "/tmp/a.m4a",
            durationMillis = 5_000L,
        )
        assertEquals(0, notebookVoice.pageIndex)

        val diaryVoice = notebookVoice.copy(pageIndex = -1)
        assertEquals(-1, diaryVoice.pageIndex)
    }

    @Test
    fun specialDay_weekdaysWeekendsAndCustomWeeklyBitmask_workCleanly() {
        val sat = LocalDate.of(2026, 12, 5) // Saturday
        val sun = LocalDate.of(2026, 12, 6) // Sunday
        val mon = LocalDate.of(2026, 12, 7) // Monday
        val tue = LocalDate.of(2026, 12, 8) // Tuesday
        val wed = LocalDate.of(2026, 12, 9) // Wednesday
        val fri = LocalDate.of(2026, 12, 11) // Friday

        val weekdays = SpecialDay(
            id = 20L,
            epochDay = sat.toEpochDay(),
            title = "Standup",
            repeatRule = SpecialDayRepeat.WEEKDAYS,
        )
        assertFalse(weekdays.occursOn(sat))
        assertFalse(weekdays.occursOn(sun))
        assertTrue(weekdays.occursOn(mon))
        assertEquals(mon, weekdays.nextOccurrenceOnOrAfter(sat))

        val weekends = SpecialDay(
            id = 21L,
            epochDay = mon.toEpochDay(),
            title = "Kahvaltı",
            repeatRule = SpecialDayRepeat.WEEKENDS,
        )
        assertFalse(weekends.occursOn(mon))
        assertTrue(weekends.occursOn(LocalDate.of(2026, 12, 12)))
        assertEquals(LocalDate.of(2026, 12, 12), weekends.nextOccurrenceOnOrAfter(mon))

        val monWedFriMask = SpecialDay.bitFor(java.time.DayOfWeek.MONDAY) or
            SpecialDay.bitFor(java.time.DayOfWeek.WEDNESDAY) or
            SpecialDay.bitFor(java.time.DayOfWeek.FRIDAY)
        val gym = SpecialDay(
            id = 22L,
            epochDay = mon.toEpochDay(),
            title = "Spor",
            repeatRule = SpecialDayRepeat.WEEKLY,
            repeatDaysMask = monWedFriMask,
        )
        assertTrue(gym.occursOn(mon))
        assertFalse(gym.occursOn(tue))
        assertTrue(gym.occursOn(wed))
        assertTrue(gym.occursOn(fri))
        assertEquals(wed, gym.nextOccurrenceOnOrAfter(tue))
    }

    @Test
    fun stickerCatalog_hasPacksAndResolvesLegacyIds() {
        val pack1 = StickerCatalog.stickersForPack(StickerPackId.MEWORI_CATS)
        val pack2 = StickerCatalog.stickersForPack(StickerPackId.MEMORIES_MOOD)
        val pack3 = StickerCatalog.stickersForPack(StickerPackId.PLANNER_WASHI)
        val pack4 = StickerCatalog.stickersForPack(StickerPackId.SEASONAL_SAKURA)
        val pack5 = StickerCatalog.stickersForPack(StickerPackId.CAFE_CUPS)
        val pack6 = StickerCatalog.stickersForPack(StickerPackId.COOKIE_BUDDIES)
        val pack7 = StickerCatalog.stickersForPack(StickerPackId.CAKE_FACES)
        assertEquals(20, pack1.size)
        assertEquals(20, pack2.size)
        assertEquals(20, pack3.size)
        assertEquals(20, pack4.size)
        assertEquals(20, pack5.size)
        assertEquals(20, pack6.size)
        assertEquals(20, pack7.size)
        assertEquals(140, StickerCatalog.allStickers.size)
        assertEquals(StickerCatalog.allStickers.size, StickerCatalog.allStickers.map { it.id }.distinct().size)

        // Legacy backup IDs remain resolvable after removing old template pack
        assertEquals("cat_sakura", StickerCatalog.findById("black_cat")?.id)
        assertEquals("season_sakura_branch", StickerCatalog.findById("sakura")?.id)
        assertEquals("mood_tea_pot", StickerCatalog.findById("tea_cup")?.id)
        assertEquals("mood_ribbon", StickerCatalog.findById("pastel_bow")?.id)
        assertEquals("season_starlight", StickerCatalog.findById("sparkles")?.id)
        assertEquals(null, StickerCatalog.findById("does_not_exist"))
    }

    @Test
    fun legacyStrokePointJson_withoutTilt_deserializesWithDefaultZeroTilt() {
        val json = Json { ignoreUnknownKeys = true }
        val legacyJson = """[{"id":1,"tool":"PEN","colorArgb":4282002732,"strokeWidthDp":3.2,"alpha":1.0,"points":[{"x":0.1,"y":0.2,"pressure":0.9}]}]"""
        val decoded = json.decodeFromString<List<DrawingStroke>>(legacyJson)
        assertEquals(1, decoded.size)
        assertEquals(0f, decoded.first().points.first().tilt, 0.0001f)
        assertEquals(0.9f, decoded.first().points.first().pressure, 0.0001f)
    }

    @Test
    fun penPaletteCsv_roundTripsAndFallsBackOnInvalidTokens() {
        val custom = MeworiPenPalette.penColors.toMutableList()
        custom[0] = 0xFF123456L
        custom[4] = 0xFFABCDEFL
        val encoded = MeworiPenPalette.encodePenPaletteCsv(custom)
        val parsed = MeworiPenPalette.parsePenPaletteCsv(encoded)
        assertEquals(custom, parsed)

        val partial = MeworiPenPalette.parsePenPaletteCsv("not_a_number, 4278190080")
        assertEquals(MeworiPenPalette.penColors.size, partial.size)
        assertEquals(MeworiPenPalette.penColors[0], partial[0])
        assertEquals(0xFF000000L, partial[1])
        assertEquals(MeworiPenPalette.penColors[8], partial[8])
    }

    @Test
    fun diaryEntry_withStrokesOnly_isNotBlank() {
        val stroke = DrawingStroke(
            id = 10L,
            tool = PenToolType.PEN,
            colorArgb = MeworiPenPalette.DEFAULT_PEN_COLOR,
            strokeWidthDp = 3.2f,
            alpha = 1f,
            points = listOf(StrokePoint(0.2f, 0.3f)),
        )
        val empty = DiaryEntry(epochDay = 20000L)
        assertTrue(empty.isBlank)
        val handwrittenOnly = empty.copy(strokes = listOf(stroke))
        assertFalse(handwrittenOnly.isBlank)
    }

    @Test
    fun drawingSessionReducer_handlesButtonActionsAndHoldOverrides() {
        val settings = SPenSettings()
        var state = DrawingUiState()

        state = DrawingSessionReducer.selectColor(state, 0xFF7BA9D9L)
        assertEquals(0xFF7BA9D9L, state.activeColorArgb)
        assertEquals(MeworiPenPalette.DEFAULT_PEN_COLOR, state.previousColorArgb)

        state = DrawingSessionReducer.applyNonHistoryPressAction(state, SPenPressAction.PREVIOUS_COLOR, settings)
        assertEquals(MeworiPenPalette.DEFAULT_PEN_COLOR, state.activeColorArgb)

        state = DrawingSessionReducer.applyNonHistoryPressAction(state, SPenPressAction.TOGGLE_ERASER, settings)
        assertEquals(PenToolType.ERASER, state.activeTool)
        state = DrawingSessionReducer.applyNonHistoryPressAction(state, SPenPressAction.TOGGLE_ERASER, settings)
        assertEquals(PenToolType.PEN, state.activeTool)

        state = DrawingSessionReducer.applyNonHistoryPressAction(state, SPenPressAction.CYCLE_TOOL, settings)
        assertEquals(PenToolType.PENCIL, state.activeTool)

        state = DrawingSessionReducer.applyNonHistoryPressAction(state, SPenPressAction.SWITCH_STYLUS_WRITING_MODE, settings)
        assertEquals(SPenWritingMode.STYLUS_TO_TEXT, state.effectiveWritingMode(settings))

        state = DrawingSessionReducer.applyHoldStart(state, SPenHoldAction.TEMPORARY_ERASER)
        assertEquals(PenToolType.ERASER, state.temporaryToolOverride)
        state = DrawingSessionReducer.applyHoldEnd(state)
        assertEquals(null, state.temporaryToolOverride)
    }

    @Test
    fun colorNamingHelpers_matchDefaultsAndClassifyCustomColors() {
        assertEquals(R.string.pen_color_cat_black, defaultPenColorNameRes(MeworiPenPalette.penColors[0]))
        assertEquals(null, defaultPenColorNameRes(0xFF00FF00L))

        assertEquals(R.string.color_family_black, classifyCustomColorFamilyRes(0xFF050505L))
        assertEquals(R.string.color_family_white, classifyCustomColorFamilyRes(0xFFFAFAFAL))
        assertEquals(R.string.color_family_red, classifyCustomColorFamilyRes(0xFFE53935L))
        assertEquals(R.string.color_family_green, classifyCustomColorFamilyRes(0xFF43A047L))
        assertEquals(R.string.color_family_blue, classifyCustomColorFamilyRes(0xFF1E88E5L))
        assertEquals(R.string.color_family_purple, classifyCustomColorFamilyRes(0xFF8E24AAL))
    }
}
