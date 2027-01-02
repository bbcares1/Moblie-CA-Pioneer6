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
import org.hamcrest.Matchers.not
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import android.os.SystemClock
import com.example.androidapp.databinding.FragmentDashboardBinding
import com.example.androidapp.databinding.SheetEditorBinding
import org.junit.Test

// Authors: bbcares1, Ryan, Junie, Tai Yu Ko and Imran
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
        // A bottom sheet finishes its dismissal animation before Navigation removes it.
        var current: Int? = null
        repeat(40) {
            activity.scenario.onActivity { main ->
                val host = main.supportFragmentManager.findFragmentById(R.id.navHost) as NavHostFragment
                current = host.navController.currentDestination?.id
            }
            if (current == id) return
            SystemClock.sleep(50)
        }
        assertEquals(id, current)
    }

    @Test
    fun profileIsLockedWhileLoading() {
        activity.scenario.onActivity { main ->
            val host = main.supportFragmentManager.findFragmentById(R.id.navHost) as NavHostFragment
            host.navController.navigate(R.id.editProfile)
            host.childFragmentManager.executePendingTransactions()
            val sheet = host.childFragmentManager.fragments.filterIsInstance<androidx.fragment.app.DialogFragment>().single()
            val form = SheetEditorBinding.bind(sheet.requireView())
            assertEquals(main.getString(R.string.your_profile), form.title.text.toString())
            assertEquals(main.getString(R.string.profile_loading), form.save.text.toString())
            val fields = listOf(form.firstName, form.heightCm, form.weightKg, form.sleepHours,
                form.exerciseMinutes, form.calories, form.save)
            for (field in fields) assertEquals(false, field.isEnabled)
        }
    }

    @Test
    fun profileDraftSurvivesRecreationAndBackDiscardsIt() {
        checkDestination(R.id.home)
        onView(withId(R.id.profile)).perform(click())
        var before = ""
        onView(withId(R.id.greeting)).check { view, _ -> before = (view as TextView).text.toString() }
        onView(withId(R.id.editProfile)).perform(scrollTo(), click())
        checkDestination(R.id.editProfile)
        onView(withId(R.id.firstName)).perform(replaceText("Draft"), closeSoftKeyboard())
        onView(withId(R.id.heightCm)).perform(replaceText("177"), closeSoftKeyboard())
        onView(withId(R.id.weightKg)).perform(replaceText("72"), closeSoftKeyboard())
        onView(withId(R.id.sleepHours)).perform(replaceText("7.5"), closeSoftKeyboard())
        onView(withId(R.id.exerciseMinutes)).perform(replaceText("45"), closeSoftKeyboard())
        onView(withId(R.id.calories)).perform(replaceText("2100"), closeSoftKeyboard())
        activity.scenario.recreate()
        onView(withId(R.id.firstName)).check(matches(withText("Draft"))).perform(closeSoftKeyboard())
        onView(withId(R.id.heightCm)).check(matches(withText("177")))
        onView(withId(R.id.weightKg)).check(matches(withText("72")))
        onView(withId(R.id.sleepHours)).check(matches(withText("7.5")))
        onView(withId(R.id.exerciseMinutes)).check(matches(withText("45")))
        onView(withId(R.id.calories)).check(matches(withText("2100")))
        pressBack()
        onView(withId(R.id.greeting)).inRoot(not(isDialog())).check(matches(withText(before)))
        checkDestination(R.id.profile)
    }

    @Test
    fun accountBackReturnsToProfileWithoutSigningOut() {
        onView(withId(R.id.profile)).perform(click())
        onView(withId(R.id.accountButton)).perform(click())
        onView(withId(R.id.back_button)).perform(click())
        checkDestination(R.id.profile)
        onView(withId(R.id.editGoals)).check(matches(isDisplayed()))
    }

    @Test
    fun addMealNeedsOnlyCaloriesAndBackReturnsToRecords() {
        onView(withId(R.id.nutritionCard)).perform(scrollTo(), click())
        onView(withId(R.id.addMeal)).perform(click())
        var calorieError = ""
        checkDestination(R.id.mealForm)
        onView(withId(R.id.save)).perform(scrollTo(), click())
        checkDestination(R.id.mealForm)
        activity.scenario.onActivity { main ->
            calorieError = main.getString(R.string.meal_calorie_error, 99999)
        }
        onView(withText(calorieError)).check(matches(isDisplayed()))
        pressBack()
        checkDestination(R.id.records)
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
    fun logRecordRejectsInvalidSleep() {
        onView(withId(R.id.logRecord)).perform(scrollTo(), click())
        onView(withId(R.id.sleepHours)).perform(replaceText("25"), closeSoftKeyboard())
        onView(withId(R.id.save)).perform(scrollTo(), click())
        checkDestination(R.id.logRecordSheet)
        onView(withId(R.id.sleepHours)).check(matches(hasErrorText("Enter a value from 0 to 24")))
    }

    @Test
    fun profileChangesGreetingBmiAndGoal() {
        onView(withId(R.id.profile)).perform(click())
        onView(withId(R.id.editProfile)).perform(scrollTo(), click())
        onView(withId(R.id.firstName)).perform(replaceText("Sam"))
        onView(withId(R.id.heightCm)).perform(replaceText("175"))
        onView(withId(R.id.weightKg)).perform(replaceText("70"))
        onView(withId(R.id.exerciseMinutes)).perform(replaceText("50"), closeSoftKeyboard())
        onView(withId(R.id.save)).perform(scrollTo(), click())
        activity.scenario.recreate()
        onView(withId(R.id.greeting)).check(matches(withText("Sam")))
        onView(withId(R.id.bmiValue)).check(matches(withText("22.9")))
        onView(withId(R.id.home)).perform(click())
        onView(withText("Goal 50 min")).check(matches(isDisplayed()))
    }

    @Test
    fun recreationRestoresEachMetricSeparately() {
        val cards = listOf(R.id.sleepCard, R.id.exerciseCard, R.id.nutritionCard)
        val expected = mutableMapOf<Int, Int>()
        for (id in cards) {
            onView(withId(id)).check { view, error ->
                if (error != null) throw error
                expected[id] = CardMetricBinding.bind(view).progress.progress
            }
        }
        activity.scenario.recreate()
        for (id in cards) {
            onView(withId(id)).check { view, error ->
                if (error != null) throw error
                assertEquals(expected.getValue(id), CardMetricBinding.bind(view).progress.progress)
            }
        }
    }

    @Test
    fun emptyLogRecordIsNotSaved() {
        onView(withId(R.id.logRecord)).perform(scrollTo(), click())
        onView(withId(R.id.save)).perform(scrollTo(), click())
        checkDestination(R.id.logRecordSheet)
        onView(withText(R.string.log_record_empty)).check(matches(isDisplayed()))
        pressBack()
        onView(withId(R.id.logRecord)).inRoot(not(isDialog())).check(matches(isDisplayed()))
        checkDestination(R.id.home)
    }
}
