package com.choochoo.traintracker.data.ui

import android.widget.ImageButton
import androidx.fragment.app.testing.launchFragmentInContainer
import androidx.navigation.fragment.NavHostFragment
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isPlatformPopup
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.isNotEnabled
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withParent
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.choochoo.traintracker.R
import org.hamcrest.Matchers.allOf
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * S01 검색 → S02 상세 시연용 테스트.
 *
 * 에뮬레이터 창을 띄워 둔 상태에서 Android Studio 의 ▶ 로 실행하면
 * 화면이 단계마다 [STEP_DELAY_MS] 만큼 멈추면서 진행돼서 눈으로 따라갈 수 있다.
 * 각 단계에서 화면 구성과 기능 동작을 함께 검증한다.
 * (세부 케이스별 검증은 SearchDetailFlowTest 에 있다.)
 */
@RunWith(AndroidJUnit4::class)
class UiDemoTest {

    @Before
    fun setUp() {
        val navArgs = NavHostFragment.create(R.navigation.nav_graph_snippet).arguments
        launchFragmentInContainer(
            fragmentArgs = navArgs,
            themeResId = R.style.Theme_TrainTracker
        ) { NavHostFragment() }
    }

    @Test
    fun demo_searchToDetailFlow() {
        // 1. 검색 화면: 입력창이 보인다
        onView(withId(R.id.searchInput)).check(matches(isDisplayed()))
        pause()

        // 2. "림" 입력 → 부분 일치 자동완성 (신림·대림·신도림)
        typeUntilSuggestion(R.id.searchInput, "림", "신도림")
        onView(withText("대림")).inRoot(isPlatformPopup()).check(matches(isDisplayed()))
        pause()

        // 3. 없는 역 입력 → 안내 문구
        type("없는역")
        onView(withId(R.id.emptyText)).check(matches(isDisplayed()))
        pause()

        // 4. "신도" 입력 → 드롭다운에서 신도림 선택 → 상세 화면
        typeUntilSuggestion(R.id.searchInput, "신도", "신도림")
        pause()
        selectSuggestion("신도림")
        eventually { onView(withId(R.id.arrivalList)).check(matches(isDisplayed())) }
        onView(allOf(withText("신도림"), isDescendantOfA(withId(R.id.toolbar)))).check(matches(isDisplayed()))
        onView(withId(R.id.trackButton)).check(matches(allOf(isNotEnabled(), withText("열차를 선택하세요"))))
        pause()

        // 5. 열차 2145 선택 → 추적 버튼 활성화
        onView(row("2145")).perform(click())
        onView(withId(R.id.trackButton)).check(matches(allOf(isEnabled(), withText("2145 열차 추적하기"))))
        pause()

        // 6. 외선 탭 → 외선 열차 목록, 선택 초기화
        onView(withText("외선")).perform(click())
        onView(withText("2146")).check(matches(isDisplayed()))
        onView(withId(R.id.trackButton)).check(matches(isNotEnabled()))
        pause()

        // 7. 뒤로 가기 → 검색 화면
        onView(allOf(isAssignableFrom(ImageButton::class.java), withParent(withId(R.id.toolbar)))).perform(click())
        onView(withId(R.id.searchInput)).check(matches(isDisplayed()))
        pause()
    }

    // ---------------------------------------------------------------- helpers

    private fun type(text: String) {
        onView(withId(R.id.searchInput)).perform(click(), closeSoftKeyboard(), replaceText(text))
    }

    private fun row(trainNo: String) =
        allOf(withParent(withId(R.id.arrivalList)), hasDescendant(withText(trainNo)))

    /** 사람이 화면을 볼 수 있도록 잠깐 멈춘다 */
    private fun pause() = Thread.sleep(STEP_DELAY_MS)

    private fun eventually(timeoutMs: Long = 3_000, block: () -> Unit) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (true) {
            try {
                block(); return
            } catch (e: Throwable) {
                if (System.currentTimeMillis() > deadline) throw e
                Thread.sleep(100)
            }
        }
    }

    companion object {
        /** 단계 사이 멈춤 시간. 더 천천히 보고 싶으면 늘린다. */
        const val STEP_DELAY_MS = 1_500L
    }
}
