package ru.nickzhirnoff2.bulbapp.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.nickzhirnoff2.bulbapp.data.AppEnvironment
import ru.nickzhirnoff2.bulbapp.ui.theme.BackMain
import ru.nickzhirnoff2.bulbapp.ui.theme.TextPrimary

/**
 * The signed-in root. The hero carousel and the game grid land here next.
 */
@Composable
fun MainScreen(env: AppEnvironment) {
    Box(
        Modifier
            .fillMaxSize()
            .background(BackMain),
        contentAlignment = Alignment.Center,
    ) {
        Text("Main", color = TextPrimary)
    }
}
