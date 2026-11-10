package com.choochoo.traintracker.data.ui

import android.view.View
import android.widget.ListView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isPlatformPopup
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import org.hamcrest.Matcher

/**
 * 자동완성 드롭다운에서 [text] 항목을 고른다.
 *
 * API 37 에뮬레이터에서는 Espresso click() 도, 좌표로 보내는 `input tap` 도 팝업 창 항목에
 * 안정적으로 전달되지 않는다. (드롭다운만 닫히고 선택이 실행되지 않거나 테스트가 멈춘다.)
 * 그래서 터치가 들어왔을 때 ListView 가 최종적으로 부르는 performItemClick() 을 직접 호출한다.
 * AutoCompleteTextView 는 이걸 받아 입력값을 바꾸고 앱의 OnItemClickListener 를 부르므로
 * 앱 입장에서는 실제 탭과 같다.
 *
 * 드롭다운이 떠 있는 상태에서 호출해야 한다.
 */
fun selectSuggestion(text: String) {
    onView(isAssignableFrom(ListView::class.java)).inRoot(isPlatformPopup()).perform(object : ViewAction {
        override fun getConstraints(): Matcher<View> = isAssignableFrom(ListView::class.java)
        override fun getDescription() = "click dropdown item \"$text\""
        override fun perform(uiController: UiController, view: View) {
            val list = view as ListView
            val adapter = list.adapter
            val position = (0 until adapter.count).firstOrNull { adapter.getItem(it) == text }
                ?: error("드롭다운에 \"$text\" 항목이 없다: ${(0 until adapter.count).map(adapter::getItem)}")
            val row = list.getChildAt(position - list.firstVisiblePosition)
            list.performItemClick(row, position, adapter.getItemId(position))
            uiController.loopMainThreadUntilIdle()
        }
    })
}

/**
 * [inputId] 입력창에 [query] 를 넣고 드롭다운에 [expected] 가 뜰 때까지 기다린다.
 *
 * 에뮬레이터가 느릴 때는 키보드가 열리고 닫히는 사이에 창 포커스가 잠깐 빠져서
 * AutoCompleteTextView 가 드롭다운 표시를 한 번 건너뛸 때가 있다. 안 뜨면 다시 입력한다.
 */
fun typeUntilSuggestion(inputId: Int, query: String, expected: String, attempts: Int = 3) {
    repeat(attempts) { i ->
        onView(withId(inputId)).perform(click(), closeSoftKeyboard(), replaceText(""), replaceText(query))
        val deadline = System.currentTimeMillis() + 3_000
        while (System.currentTimeMillis() < deadline) {
            try {
                onView(withText(expected)).inRoot(isPlatformPopup()).check(matches(isDisplayed()))
                return
            } catch (e: Throwable) {
                if (i == attempts - 1 && System.currentTimeMillis() + 100 >= deadline) throw e
                Thread.sleep(100)
            }
        }
    }
}
