package com.ca.screentime.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 사용시간 초과 화면의 "이번 주 제한 해제" 버튼: 오늘 하루만 해제, 이번 주에 이미 썼으면 비활성. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-port-xxhdpi")
class OverLimitScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(weekAvailable: Boolean, onWeekUnlock: () -> Unit = {}) {
        compose.mainClock.autoAdvance = false // 캐릭터 애니메이션이 계속 돌기 때문
        compose.setContent {
            AppTheme {
                OverLimitScreen(
                    OverlayModel(
                        dateText = "11월 27일 금요일",
                        limitLine = "한도 3시간",
                        limitWords = "3시간",
                        tenUsed = false,
                        weekAvailable = weekAvailable,
                        unlockUntilText = "11월 27일(금) 24:00",
                        nextWeekText = "11월 30일(월) 00:00",
                        onUseTen = {},
                        onWeekUnlock = onWeekUnlock,
                        onCall = {},
                    ),
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
    }

    @Test
    fun usedEarlierThisWeekShowsDisabledButtonWithNextDate() {
        show(weekAvailable = false)
        compose.onNodeWithText("이번 주 제한 해제").assertIsNotEnabled()
        compose.onNodeWithText("다음 사용: 11월 30일(월) 00:00").assertExists()
    }

    @Test
    fun confirmSheetSaysTodayOnlyAndUnlocks() {
        var unlocked = 0
        show(weekAvailable = true) { unlocked++ }
        compose.onNodeWithText("이번 주 제한 해제").assertIsEnabled().performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("오늘 하루 제한을 해제할까요?").assertExists()
        compose.onNodeWithText(
            "11월 27일(금) 24:00까지 오늘 하루만 사용시간 제한 없이 쓸 수 있어요. 내일부터는 다시 제한돼요.",
            substring = true,
        ).assertExists()
        compose.onNodeWithText("해제하기").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(1, unlocked)
    }
}
