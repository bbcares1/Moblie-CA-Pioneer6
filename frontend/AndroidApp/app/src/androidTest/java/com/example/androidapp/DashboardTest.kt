package com.example.androidapp

import androidx.navigation.fragment.NavHostFragment
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.example.androidapp.databinding.CardMetricBinding
import android.widget.TextView
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.not
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import android.os.SystemClock
import com.example.androidapp.databinding.FragmentDashboardBinding
import org.junit.Test

// Authors: bbcares1, Ryan and Junie
class DashboardTest {
    @get:Rule val activity = ActivityScenarioRule(MainActivity::class.java)

    // Run on a test device signed in to the local API.
    @Before
    fun waitForAccount() {
        repeat(80) {
            var loaded = false
            activity.scenario.onActivity { main ->
                val host = main.supportFragmentManager.findFragmentById(R.id.navHost) as NavHostFragment
                val home = host.childFragmentManager.primaryNavigationFragment!!
                val binding = FragmentDashboardBinding.bind(home.requireView())
                loaded = binding.dayStatus.text != main.getString(R.string.loading_records)
            }
            if (loaded) return
            SystemClock.sleep(100)
        }
        error("Sign into the test API before running dashboard tests.")
    }

    private fun checkDestination(id: Int) {
        activity.scenario.onActivity { main ->
            val host = main.supportFragmentManager.findFragmentById(R.id.navHost) as NavHostFragment
            assertEquals(id, host.navController.currentDestination?.id)
        }
    }

    @Test
    fun profileDraftSurvivesRecreationAndBackDiscardsIt() {
        checkDestination(R.id.home)
        var before = ""
        onView(withId(R.id.greeting)).check { view, _ -> before = (view as TextView).text.toString() }
        onView(withId(R.id.profile)).perform(click())
        checkDestination(R.id.profile)
        onView(withId(R.id.firstName)).perform(replaceText("Draft"), closeSoftKeyboard())
        activity.scenario.recreate()
        onView(withId(R.id.firstName)).check(matches(withText("Draft"))).perform(closeSoftKeyboard())
        pressBack()
        onView(withId(R.id.greeting)).inRoot(not(isDialog())).check(matches(withText(before)))
        checkDestination(R.id.home)
    }

    @Test
    fun quickAddMealChecksInputAndBackReturnsHome() {
        onView(allOf(withId(R.id.quickAdd), withEffectiveVisibility(Visibility.VISIBLE))).perform(scrollTo(), click())
        checkDestination(R.id.mealForm)
        onView(withId(android.R.id.button1)).perform(click())
        checkDestination(R.id.mealForm)
        onView(withText(R.string.record_food_error)).check(matches(isDisplayed()))
        pressBack()
        onView(withId(R.id.greeting)).inRoot(not(isDialog())).check(matches(isDisplayed()))
        checkDestination(R.id.home)
    }

    @Test
    fun nutritionCardOpensFilteredRecordsAndHomeTabReturns() {
        onView(withId(R.id.nutritionCard)).perform(scrollTo(), click())
        checkDestination(R.id.records)
        onView(withId(R.id.addMeal)).check(matches(isDisplayed()))
        onView(withId(R.id.home)).perform(click())
        checkDestination(R.id.home)
    }

    @Test
    fun recordUpdatesDailyProgress() {
        onView(withId(R.id.logRecord)).perform(scrollTo(), click())
        onView(withId(R.id.sleepHours)).perform(replaceText("25"))
        onView(withId(R.id.save)).check(matches(not(isEnabled())))
        onView(withId(R.id.sleepHours)).perform(replaceText("8.5"), closeSoftKeyboard())
        onView(withId(R.id.save)).perform(scrollTo(), click())
        onView(withText("8.5")).check(matches(isDisplayed()))
        onView(withId(R.id.dayStatus)).check(matches(withText(R.string.preview_only)))
    }

    @Test
    fun profileChangesGreetingBmiAndGoal() {
        onView(withId(R.id.profileCard)).perform(click())
        onView(withId(R.id.firstName)).perform(replaceText("Sam"))
        onView(withId(R.id.heightCm)).perform(replaceText("175"))
        onView(withId(R.id.weightKg)).perform(replaceText("70"))
        onView(withId(R.id.exerciseMinutes)).perform(replaceText("50"), closeSoftKeyboard())
        onView(withId(R.id.save)).perform(scrollTo(), click())
        activity.scenario.recreate()
        onView(withId(R.id.greeting)).check(matches(withText("Hi, Sam!")))
        onView(withId(R.id.bmiValue)).check(matches(withText("22.9")))
        onView(withText("Goal · 50 min")).check(matches(isDisplayed()))
    }

    @Test
    fun recreationRestoresEachRingSeparately() {
        val cards = listOf(R.id.sleepCard, R.id.exerciseCard, R.id.nutritionCard)
        val expected = mutableMapOf<Int, Int>()
        for (id in cards) {
            onView(withId(id)).check { view, error ->
                if (error != null) throw error
                expected[id] = CardMetricBinding.bind(view).ring.progress
            }
        }
        activity.scenario.recreate()
        for (id in cards) {
            onView(withId(id)).check { view, error ->
                if (error != null) throw error
                assertEquals(expected.getValue(id), CardMetricBinding.bind(view).ring.progress)
            }
        }
    }

    @Test
    fun previewIsSeparateFromSavedHistory() {
        onView(withId(R.id.logRecord)).perform(scrollTo(), click())
        onView(withId(R.id.calories)).perform(replaceText("1600"), closeSoftKeyboard())
        onView(withId(R.id.save)).perform(scrollTo(), click())
        checkDestination(R.id.home)
        onView(withId(R.id.dayStatus)).check(matches(withText(R.string.preview_only)))
        // Returning from Records reads the saved totals again.
        onView(withId(R.id.records)).perform(click())
        checkDestination(R.id.records)
        onView(withId(R.id.home)).perform(click())
        onView(withId(R.id.dayStatus)).check(matches(not(withText(R.string.preview_only))))
    }
}