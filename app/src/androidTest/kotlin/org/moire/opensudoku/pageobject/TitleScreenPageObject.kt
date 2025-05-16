package org.moire.opensudoku.pageobject

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import org.hamcrest.CoreMatchers.not
import org.moire.opensudoku.R

fun onTitleScreen() = TitleScreenPageObject()

class TitleScreenPageObject : BasePageObject() {

	fun dismissChallengeDialog() = apply {
		onView(withText(R.string.what_is_new))
			.check(matches(isDisplayed()))
		onView(withText(android.R.string.ok))
			.perform(click())
	}

	fun startNewGame() = apply {
		onView(withText(R.string.random_unsolved_puzzle))
			.perform(click())
	}

	fun assertResumeButtonVisibility(visible: Boolean) = apply {
		val view = onView(withText(R.string.resume))
		if (visible) {
			view.check(matches(isDisplayed()))
		} else {
			view.check(matches(not(isDisplayed())))
		}
	}
}
