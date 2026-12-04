package com.example.pulsesense

import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.hasErrorText
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.not
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Luồng UI chính trên thiết bị thật/emulator: điều hướng bottom nav, thêm bản ghi
 * thủ công (Create), thấy nó trong History (Read).
 */
@RunWith(AndroidJUnit4::class)
class NavigationFlowTest {

    @Before fun clean() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<PulseSenseApp>()
        app.container.sessionRepository.deleteAll()
        app.container.settingsRepository.update { it.copy(demoMode = true) }
    }

    @Test fun bottomNavReachesEveryTopLevelScreen() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText(R.string.home_title)).check(matches(isDisplayed()))
            onView(withId(R.id.historyFragment)).perform(click())
            onView(withId(R.id.input_search)).check(matches(isDisplayed()))
            onView(withId(R.id.airFragment)).perform(click())
            onView(withText(R.string.air_title)).check(matches(isDisplayed()))
            onView(withId(R.id.settingsFragment)).perform(click())
            onView(withId(R.id.btn_test)).check(matches(isDisplayed()))
        }
    }

    /** Regression: shortcut từ Home sang tab khác từng làm nút Home ở bottom nav không quay về được. */
    @Test fun homeShortcutsThenHomeTabReturnsHome() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.btn_open_history)).perform(scrollTo(), click())
            onView(withId(R.id.input_search)).check(matches(isDisplayed()))
            onView(withId(R.id.homeFragment)).perform(click())
            onView(withText(R.string.home_title)).check(matches(isDisplayed()))

            onView(withId(R.id.card_env)).perform(scrollTo(), click())
            onView(withText(R.string.air_title)).check(matches(isDisplayed()))
            onView(withId(R.id.homeFragment)).perform(click())
            onView(withText(R.string.home_title)).check(matches(isDisplayed()))
        }
    }

    @Test fun addManualReadingValidatesThenAppearsInHistory() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.historyFragment)).perform(click())
            onView(withId(R.id.fab_add)).perform(click())

            onView(withId(R.id.input_bpm)).perform(replaceText("300"), closeSoftKeyboard())
            onView(withId(R.id.layout_bpm)).check(matches(hasTextInputError()))
            onView(withId(R.id.btn_save)).check(matches(not(isEnabled())))

            onView(withId(R.id.input_bpm)).perform(replaceText("64"), closeSoftKeyboard())
            onView(withId(R.id.input_note)).perform(replaceText("espresso test"), closeSoftKeyboard())
            onView(withId(R.id.btn_save)).check(matches(isEnabled())).perform(click())

            onView(withText("64")).check(matches(isDisplayed()))
        }
    }

    @Test fun measureScreenStartsWithDemoSensor() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.fab_measure)).perform(click())
            onView(withId(R.id.ring)).check(matches(isDisplayed()))
            onView(withId(R.id.btn_back)).perform(click())
            onView(withText(R.string.home_title)).check(matches(isDisplayed()))
        }
    }

    private fun hasTextInputError() = object : org.hamcrest.TypeSafeMatcher<android.view.View>() {
        override fun describeTo(d: org.hamcrest.Description) { d.appendText("TextInputLayout with error") }
        override fun matchesSafely(v: android.view.View) =
            (v as? com.google.android.material.textfield.TextInputLayout)?.error != null
    }
}
