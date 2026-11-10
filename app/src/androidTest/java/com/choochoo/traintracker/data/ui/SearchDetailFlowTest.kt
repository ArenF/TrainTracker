package com.choochoo.traintracker.data.ui

import android.view.View
import android.widget.ImageButton
import androidx.fragment.app.testing.FragmentScenario
import androidx.fragment.app.testing.launchFragmentInContainer
import androidx.navigation.fragment.NavHostFragment
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.pressImeActionButton
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isPlatformPopup
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.isNotEnabled
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withParent
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.choochoo.traintracker.R
import org.hamcrest.Description
import org.hamcrest.Matcher
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.not
import org.hamcrest.TypeSafeMatcher
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * S01 검색 → S02 상세 UI 플로우 계측 테스트.
 *
 * 실제 nav_graph_snippet 을 띄운 NavHostFragment 를 FragmentScenario 로 실행하므로
 * 화면 전환(action_search_to_detail), 인자 전달(stationName), 뒤로 가기까지 실제 경로로 검증한다.
 * 데이터는 Phase 1 더미(DummyStationSource / DummyArrivalSource)를 그대로 사용한다.
 *
 * 한글 입력은 typeText(키 이벤트)로 보낼 수 없어서 click() 으로 포커스를 준 뒤 replaceText() 를 쓴다.
 */
@RunWith(AndroidJUnit4::class)
class SearchDetailFlowTest {

    private lateinit var scenario: FragmentScenario<NavHostFragment>

    @Before
    fun setUp() {
        // FragmentScenario 는 생성된 프래그먼트의 arguments 를 fragmentArgs 로 덮어쓰므로
        // NavHostFragment.create() 가 만든 그래프 인자를 그대로 넘겨 줘야 한다.
        val navArgs = NavHostFragment.create(R.navigation.nav_graph_snippet).arguments
        scenario = launchFragmentInContainer(
            fragmentArgs = navArgs,
            themeResId = R.style.Theme_TrainTracker
        ) { NavHostFragment() }
    }

    // ---------------------------------------------------------------- S01 검색

    @Test
    fun search_initialScreen_showsInputAndHidesEmptyText() {
        onView(withId(R.id.searchInput)).check(matches(isDisplayed()))
        onView(withId(R.id.emptyText)).check(matches(withEffectiveVisibility(Visibility.GONE)))
    }

    @Test
    fun search_noMatch_showsEmptyText() {
        onView(withId(R.id.searchInput)).perform(click(), closeSoftKeyboard(), replaceText("없는역"))
        onView(withId(R.id.emptyText)).check(matches(isDisplayed()))
    }

    @Test
    fun search_clearingQuery_hidesEmptyTextAgain() {
        onView(withId(R.id.searchInput)).perform(click(), closeSoftKeyboard(), replaceText("없는역"))
        onView(withId(R.id.emptyText)).check(matches(isDisplayed()))

        onView(withId(R.id.searchInput)).perform(replaceText(""))
        onView(withId(R.id.emptyText)).check(matches(withEffectiveVisibility(Visibility.GONE)))
    }

    @Test
    fun search_partialQuery_showsSuggestionInDropdown() {
        // "림" 은 앞글자가 아니어도 부분 일치로 신도림·신림·대림이 나와야 한다
        typeUntilSuggestion(R.id.searchInput, "림", "신도림")
        onView(withText("대림")).inRoot(isPlatformPopup()).check(matches(isDisplayed()))
    }

    // ---------------------------------------------------------- 검색 → 상세 이동

    @Test
    fun search_selectSuggestion_opensDetailWithStationTitle() {
        openDetailBySuggestion(query = "신도", station = "신도림")
        onView(toolbarTitle("신도림")).check(matches(isDisplayed()))
    }

    @Test
    fun search_imeSearchWithExactName_opensDetail() {
        onView(withId(R.id.searchInput)).perform(click(), closeSoftKeyboard(), replaceText("강남"), pressImeActionButton())
        onView(toolbarTitle("강남")).check(matches(isDisplayed()))
    }

    @Test
    fun search_imeSearchWithPartialName_staysOnSearch() {
        // findExact 는 정확히 일치할 때만 이동한다
        onView(withId(R.id.searchInput)).perform(click(), closeSoftKeyboard(), replaceText("강"), pressImeActionButton())
        onView(withId(R.id.searchInput)).check(matches(isDisplayed()))
    }

    // ---------------------------------------------------------------- S02 상세

    @Test
    fun detail_innerTab_showsInnerLineTrains() {
        openDetailBySuggestion("신도", "신도림")

        // 기본 탭 = 내선(0)
        onView(withText("2145")).check(matches(isDisplayed()))
        onView(withText("2147")).check(matches(isDisplayed()))
        onView(withText("2161")).check(matches(isDisplayed()))
        onView(withText("2146")).check(doesNotExistInList())

        // ETA 표시 규칙: 120초 → "2분 후", 시간 없음 → 도착 메시지 "진입"
        onView(allOf(withId(R.id.eta), isDescendantOf(arrivalRow("2145")))).check(matches(withText("2분 후")))
        onView(allOf(withId(R.id.eta), isDescendantOf(arrivalRow("2161")))).check(matches(withText("진입")))

        // 막차 배지는 2161 에만 보인다
        onView(allOf(withId(R.id.lastBadge), isDescendantOf(arrivalRow("2161")))).check(matches(isDisplayed()))
        onView(allOf(withId(R.id.lastBadge), isDescendantOf(arrivalRow("2145"))))
            .check(matches(withEffectiveVisibility(Visibility.GONE)))
    }

    @Test
    fun detail_outerTab_showsOuterLineTrains() {
        openDetailBySuggestion("신도", "신도림")

        onView(withText("외선")).perform(click())

        onView(withText("2146")).check(matches(isDisplayed()))
        onView(withText("2148")).check(matches(isDisplayed()))
        onView(withText("2145")).check(doesNotExistInList())
        // 45초 → "곧 도착"
        onView(allOf(withId(R.id.eta), isDescendantOf(arrivalRow("2146")))).check(matches(withText("곧 도착")))
    }

    @Test
    fun detail_selectTrain_enablesTrackButton_andTogglesOff() {
        openDetailBySuggestion("신도", "신도림")

        onView(withId(R.id.trackButton)).check(matches(allOf(isNotEnabled(), withText("열차를 선택하세요"))))

        // 선택
        onView(arrivalRow("2145")).perform(click())
        onView(arrivalRow("2145")).check(matches(isActivated()))
        onView(withId(R.id.trackButton)).check(matches(allOf(isEnabled(), withText("2145 열차 추적하기"))))

        // 다른 열차를 고르면 단일 선택으로 바뀐다
        onView(arrivalRow("2147")).perform(click())
        onView(arrivalRow("2147")).check(matches(isActivated()))
        onView(arrivalRow("2145")).check(matches(not(isActivated())))
        onView(withId(R.id.trackButton)).check(matches(withText("2147 열차 추적하기")))

        // 같은 열차를 다시 누르면 해제
        onView(arrivalRow("2147")).perform(click())
        onView(arrivalRow("2147")).check(matches(not(isActivated())))
        onView(withId(R.id.trackButton)).check(matches(allOf(isNotEnabled(), withText("열차를 선택하세요"))))
    }

    @Test
    fun detail_switchingTab_clearsSelection() {
        openDetailBySuggestion("신도", "신도림")

        onView(arrivalRow("2145")).perform(click())
        onView(withId(R.id.trackButton)).check(matches(isEnabled()))

        onView(withText("외선")).perform(click())
        onView(withId(R.id.trackButton)).check(matches(allOf(isNotEnabled(), withText("열차를 선택하세요"))))

        // 내선으로 돌아와도 선택은 초기화된 상태
        onView(withText("내선")).perform(click())
        onView(arrivalRow("2145")).check(matches(not(isActivated())))
    }

    @Test
    fun detail_loadedState_hidesProgressAndEmptyText() {
        openDetailBySuggestion("신도", "신도림")
        onView(withId(R.id.progress)).check(matches(withEffectiveVisibility(Visibility.GONE)))
        // 상세로 이동하면 검색 화면의 뷰는 파괴되므로 emptyText 는 상세 화면 것 하나뿐이다
        onView(withId(R.id.emptyText)).check(matches(withEffectiveVisibility(Visibility.GONE)))
    }

    // ------------------------------------------------------------- 상세 → 검색 복귀

    @Test
    fun detail_toolbarUp_returnsToSearch() {
        openDetailBySuggestion("신도", "신도림")

        onView(allOf(isAssignableFrom(ImageButton::class.java), withParent(withId(R.id.toolbar))))
            .perform(click())

        onView(withId(R.id.searchInput)).check(matches(isDisplayed()))
    }

    /** 전체 시나리오: 검색 → 상세 → 외선 선택 → 열차 선택 → 뒤로 → 다른 역 검색 */
    @Test
    fun fullFlow_searchSelectTrackBackAndSearchAgain() {
        openDetailBySuggestion("신도", "신도림")
        onView(toolbarTitle("신도림")).check(matches(isDisplayed()))

        onView(withText("외선")).perform(click())
        onView(arrivalRow("2148")).perform(click())
        onView(withId(R.id.trackButton)).check(matches(allOf(isEnabled(), withText("2148 열차 추적하기"))))
        onView(withId(R.id.trackButton)).perform(click())   // 현재는 Toast 만 띄움 (T10 연결 예정)

        onView(allOf(isAssignableFrom(ImageButton::class.java), withParent(withId(R.id.toolbar))))
            .perform(click())
        onView(withId(R.id.searchInput)).check(matches(isDisplayed()))

        openDetailBySuggestion("잠실새", "잠실새내")
        onView(toolbarTitle("잠실새내")).check(matches(isDisplayed()))
        // 새 상세 화면은 선택 상태 없이 시작한다
        onView(withId(R.id.trackButton)).check(matches(isNotEnabled()))
    }

    // ---------------------------------------------------------------- helpers

    private fun openDetailBySuggestion(query: String, station: String) {
        typeUntilSuggestion(R.id.searchInput, query, station)
        selectSuggestion(station)
        eventually { onView(withId(R.id.arrivalList)).check(matches(isDisplayed())) }
    }

    /**
     * AutoCompleteTextView 의 Filter 는 백그라운드 스레드에서 돌기 때문에 Espresso 가 기다려 주지 않는다.
     * 드롭다운이 뜰 때까지 짧게 재시도한다.
     */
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

    private fun toolbarTitle(title: String): Matcher<View> =
        allOf(withText(title), isDescendantOfA(withId(R.id.toolbar)))

    /** 도착 목록에서 열차번호가 [trainNo] 인 행(아이템 루트) */
    private fun arrivalRow(trainNo: String): Matcher<View> =
        allOf(withParent(withId(R.id.arrivalList)), hasDescendant(withText(trainNo)))

    private fun isDescendantOf(parent: Matcher<View>): Matcher<View> = isDescendantOfA(parent)

    /** 목록 안에 해당 열차가 없어야 한다 */
    private fun doesNotExistInList() =
        androidx.test.espresso.assertion.ViewAssertions.doesNotExist()

    private fun isActivated(): Matcher<View> = object : TypeSafeMatcher<View>() {
        override fun describeTo(description: Description) {
            description.appendText("is activated (selected arrival row)")
        }
        override fun matchesSafely(item: View) = item.isActivated
    }
}
