package org.moire.opensudoku.test

import androidx.test.ext.junit.rules.DeleteFilesRule
import androidx.test.ext.junit.rules.activityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.moire.opensudoku.gui.screen.title.TitleScreenActivity
import org.moire.opensudoku.pageobject.onSudokuPlayScreen
import org.moire.opensudoku.pageobject.onTitleScreen

@RunWith(AndroidJUnit4::class)
class TitleScreenTest {

	@get:Rule
	val rule = RuleChain.outerRule(activityScenarioRule<TitleScreenActivity>())
		.around(DeleteFilesRule())

	@Test
	fun startNewGameAndCheckIfItCanBeResumed() {
		onTitleScreen()
			.dismissChallengeDialog()
			.assertResumeButtonVisibility(false)
			.startNewGame()
		onSudokuPlayScreen()
			.dismissWelcomeDialog()
			.dismissPopUpDialog()
			.assertSudokuBoardVisible()
			.goBack()
		onTitleScreen()
			.assertResumeButtonVisibility(true)
	}
}
