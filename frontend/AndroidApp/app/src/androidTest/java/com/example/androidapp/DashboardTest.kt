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
import org.hamcrest.Matchers.not
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DashboardTest {
    @get:Rule val activity = ActivityScenarioRule(MainActivity::class.java)

    private fun checkDestination(id: Int) {
        activity.scenario.onActivity { main ->
            val host = main.supportFragmentManager.findFragmentById(R.id.navHost) as NavHostFragment
            assertEquals(id, host.navController.currentDestination?.id)
        }
    }

    @Test
    fun profileDraftSurvivesRecreationAndBackDiscardsIt() {
        checkDestination(R.id.home)
        onView(withId(R.id.profile)).perform(click())
        checkDestination(R.id.profile)
        onView(withId(R.id.firstName)).perform(replaceText("Draft"), closeSoftKeyboard())
        activity.scenario.recreate()
        onView(withId(R.id.firstName)).check(matches(withText("Draft"))).perform(closeSoftKeyboard())
        pressBack()
        onView(withId(R.id.greeting)).inRoot(not(isDialog())).check(matches(withText("Hi, Alex!")))
        checkDestination(R.id.home)
    }

    @Test
    fun backFromMealEditorReturnsDirectlyHome() {
        onView(withId(R.id.meals)).perform(click())
        checkDestination(R.id.meals)
        onView(withId(R.id.editToday)).perform(scrollTo(), click())
        checkDestination(R.id.logRecordSheet)
        pressBack()
        onView(withId(R.id.greeting)).inRoot(not(isDialog())).check(matches(isDisplayed()))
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
        onView(withText("106%")).check(matches(isDisplayed()))
    }

    @Test
    fun profileChangesGreetingBmiAndGoal() {
        onView(withId(R.id.profileCard)).perform(click())
        onView(withId(R.id.firstName)).perform(replaceText("Sam"))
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
        activity.scenario.recreate()
        val expected = mapOf(R.id.sleepCard to 938, R.id.exerciseCard to 1000, R.id.nutritionCard to 725)
        for ((cardId, progress) in expected) {
            onView(withId(cardId)).check { view, error ->
                if (error != null) throw error
                assertEquals(progress, CardMetricBinding.bind(view).ring.progress)
            }
        }
    }

    @Test
    fun historyShowsEditedTotals() {
        onView(withId(R.id.records)).perform(click())
        checkDestination(R.id.records)
        onView(withText("Sleep and exercise")).check(matches(isDisplayed()))
        onView(withId(R.id.editToday)).perform(scrollTo(), click())
        onView(withId(R.id.calories)).perform(replaceText("1600"), closeSoftKeyboard())
        onView(withId(R.id.save)).perform(scrollTo(), click())
        checkDestination(R.id.home)
        onView(withText("80%")).check(matches(isDisplayed()))
        onView(withId(R.id.meals)).perform(click())
        onView(withText("1,600 kcal")).check(matches(isDisplayed()))
        pressBack()
        onView(withText("80%")).inRoot(not(isDialog())).check(matches(isDisplayed()))
    }
}
