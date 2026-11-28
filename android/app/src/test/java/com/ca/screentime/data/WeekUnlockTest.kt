package com.ca.screentime.data

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * "이번 주 제한 해제": 일주일에 한 번 쓸 수 있고, 사용한 그 날 하루만 적용된다.
 * 다음 날부터는 다시 시간 제한이 생기고, 다음 주 월요일부터 다시 쓸 수 있다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WeekUnlockTest {
    private lateinit var store: Store
    private val min = 60_000L
    private val mon = LocalDate.of(2026, 11, 23)
    private val wed = LocalDate.of(2026, 11, 25)
    private val thu = LocalDate.of(2026, 11, 26)
    private val sun = LocalDate.of(2026, 11, 29)
    private val nextMon = LocalDate.of(2026, 11, 30)

    @Before
    fun setUp() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("screen_time", Context.MODE_PRIVATE).edit().clear().commit()
        store = Store(app)
    }

    /** 그 날 한도(3시간)를 넘게 쓴 상태에서의 모드. */
    private fun modeWhenOverLimit(day: LocalDate): Mode = LimitRules.evaluate(
        usageMs = 200 * min,
        limitMinutes = 180,
        extraStartUsageMs = null,
        unlockedToday = store.unlockedOn(day),
        weekUnlockAvailable = store.weekUnlockAvailable(day),
    ).mode

    @Test
    fun appliesOnlyOnTheDayItIsUsed() {
        assertTrue(store.weekUnlockAvailable(wed))
        assertEquals(Mode.OVER, modeWhenOverLimit(wed))

        assertTrue(store.useWeekUnlock(wed))
        assertTrue(store.unlockedOn(wed))
        assertEquals("사용한 당일은 제한 해제", Mode.UNLOCKED_TODAY, modeWhenOverLimit(wed))

        // 다음 날(목)부터 일요일까지: 다시 제한, 이번 주에는 다시 못 씀
        for (day in listOf(thu, sun)) {
            assertFalse(store.unlockedOn(day))
            assertFalse(store.weekUnlockAvailable(day))
            assertEquals("$day 에는 다시 제한", Mode.OVER, modeWhenOverLimit(day))
            assertFalse("$day 에는 다시 쓸 수 없음", store.useWeekUnlock(day))
        }

        // 다음 주 월요일: 다시 쓸 수 있음 (그 전까지는 제한 유지)
        assertTrue(store.weekUnlockAvailable(nextMon))
        assertEquals(Mode.OVER, modeWhenOverLimit(nextMon))
        assertTrue(store.useWeekUnlock(nextMon))
        assertEquals(Mode.UNLOCKED_TODAY, modeWhenOverLimit(nextMon))
    }

    @Test
    fun mondayUseDoesNotCarryOverToTuesday() {
        assertTrue(store.useWeekUnlock(mon))
        assertEquals(Mode.UNLOCKED_TODAY, modeWhenOverLimit(mon))
        assertEquals(Mode.OVER, modeWhenOverLimit(mon.plusDays(1)))
    }

    @Test
    fun recordFromOlderVersionCountsAsUsedButNotActive() {
        // 이전 버전은 사용한 주의 월요일만 저장했다.
        RuntimeEnvironment.getApplication().getSharedPreferences("screen_time", Context.MODE_PRIVATE)
            .edit().putString("week_unlock", mon.toString()).commit()
        assertFalse(store.weekUnlockAvailable(thu))
        assertFalse(store.unlockedOn(thu))
        assertEquals(Mode.OVER, modeWhenOverLimit(thu))
        assertTrue(store.weekUnlockAvailable(nextMon))
    }
}
