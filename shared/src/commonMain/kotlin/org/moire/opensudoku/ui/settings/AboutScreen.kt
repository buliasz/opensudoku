/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.moire.opensudoku.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.OpenSudokuVersion
import org.moire.opensudoku.ui.common.OpenSudokuTopBar
import org.moire.opensudoku.ui.theme.LocalSudokuColors

@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            OpenSudokuTopBar(
                title = "About",
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        AboutContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        )
    }
}

@Composable
fun AboutContent(
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // App Header
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.keypadButtonBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "9",
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = colors.activeModeBackground
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Open Sudoku",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textGivenValue
        )

        Text(
            text = "v.${OpenSudokuVersion.VERSION_NAME}",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.activeModeBackground
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Open Sudoku is an Open Source Sudoku game.",
            fontSize = 13.sp,
            color = colors.textGivenValue,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Features Section
        AboutSectionCard(title = "Features") {
            val features = listOf(
                "Without ads",
                "Puzzles can be downloaded from web, entered by hand or generated on the project's homepage",
                "Game stats (time spent, mistakes)",
                "Next step hints with multiple strategies suggestions",
                "Import to and export from a file",
                "Visual themes including custom theme editor",
                "Several input modes (finger-friendly numpad, popup, keyboard etc.)",
                "Primary & Secondary pencil marks",
                "…and much more."
            )
            features.forEach { feature ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "•",
                        fontSize = 13.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.6f),
                        modifier = Modifier.width(14.dp)
                    )
                    Text(
                        text = feature,
                        fontSize = 12.sp,
                        color = colors.keypadButtonContent,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Web Links Section
        AboutSectionCard(title = "Home page") {
            Text(
                text = "More information (including how to report ideas and issues) can be found on the project's home page:",
                fontSize = 12.sp,
                color = colors.keypadButtonContent,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            ClickableLinkButton(
                title = "🌐  https://opensudoku.moire.org/",
                onClick = { uriHandler.openUri("https://opensudoku.moire.org/") }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        AboutSectionCard(title = "Privacy Policy") {
            ClickableLinkButton(
                title = "🔒  https://opensudoku.moire.org/privacy/",
                onClick = { uriHandler.openUri("https://opensudoku.moire.org/privacy/") }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Credits Section
        AboutSectionCard(title = "Open Sudoku Author (since v.4)") {
            Text(
                text = "Bart Uliasz",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textGivenValue
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        AboutSectionCard(title = "Previous Authors") {
            Text(
                text = "Óscar García Amor\nRoman Mašek",
                fontSize = 12.sp,
                color = colors.keypadButtonContent,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        AboutSectionCard(title = "Contributors") {
            Text(
                text = "Rainer Popella\nNik Clayton\nSergey Pimanov\nTacoTheDank\nsteve3424\nChris Lane\nJustin Nordin\nJesus Fuentes\nDaniel\nРоман",
                fontSize = 12.sp,
                color = colors.keypadButtonContent,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        AboutSectionCard(title = "Localization Contributors") {
            Text(
                text = "Andreas Pettersson\nAndyRn.t.me\nanenasa\nBart Uliasz\nbebehei\nbittin\nceskyDJ\nChristian Weiske (cweiske)\nClaudio Strizzolo\ncyclingcat\nDiego Pierotto\nDragos Miron\nDream X\nE2EEAES256\nErik Dorner\nEttore Atalan\nfabpolli\ngallegonovato\nGokay Can Kayki\nguy-teube\nhamburger2048\nJens Persson\nJoan Montané\nJoaquim Pedroto Costa\nJoonas Reinholm\nJosé M.\nkaajjo\nkevinshq\nLaur\nLibor Rejč\nLuan M. D. Lima\nLula Bye\nmadcrow\nMaksim_220 Кабанов\nManuel Tassi\nMartin Helff\nMartin Sobola\nMichalis\nmichte\nMuha Aliss\nNico\nONE (LonelyChinaDay)\nOğuz Ersen\nPaulo Schopf\nPoesty Li\nPorrumentzio\nRainer Popella\nRainSlide\nssantos\nStankendesokies\nStunkymonkey\ntetify\nTubix\nVit Hnilica\nXavier FORESTIER\nYurt Page\nzatrit\nÓscar García Amor\nȘtefan Zaharia\nதமிழ்நேரம் (anishprabu.t)\n大王叫我来巡山",
                fontSize = 12.sp,
                color = colors.keypadButtonContent,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Licensed under the GNU General Public License v3.0 (GPL-3.0).",
            fontSize = 11.sp,
            color = colors.keypadButtonContent.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun AboutSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = LocalSudokuColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.keypadButtonBackground.copy(alpha = 0.6f))
            .padding(14.dp)
    ) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textGivenValue
        )
        Spacer(modifier = Modifier.height(6.dp))
        content()
    }
}

@Composable
private fun ClickableLinkButton(
    title: String,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.keypadButtonBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.activeModeBackground
        )
    }
}
