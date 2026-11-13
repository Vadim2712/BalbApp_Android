package ru.nickzhirnoff2.bulbapp.ui.main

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.data.AppEnvironment
import ru.nickzhirnoff2.bulbapp.ui.game.ChallengeDeck
import ru.nickzhirnoff2.bulbapp.ui.components.AvatarView
import ru.nickzhirnoff2.bulbapp.ui.packs.CommunityPack
import ru.nickzhirnoff2.bulbapp.ui.packs.PacksRail
import ru.nickzhirnoff2.bulbapp.ui.packs.toDeckChallenges
import ru.nickzhirnoff2.bulbapp.ui.startgame.SelectedSpinTouch
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors

private data class CategoryTile(
    val title: String,
    val imageRes: Int,
    val offsetX: Int,
    val offsetY: Int,
    val rotation: Float,
    val imageSize: Int,
    val mirrored: Boolean = false,
)

private val categoryTiles = listOf(
    CategoryTile("Truth or Dare", R.drawable.lips, offsetX = 33, offsetY = 37, rotation = -10.3f, imageSize = 150),
    CategoryTile("Tests", R.drawable.mirror, offsetX = 5, offsetY = 46, rotation = 4.3f, imageSize = 206),
    CategoryTile("CodeNames", R.drawable.rings, offsetX = 28, offsetY = 25, rotation = 0f, imageSize = 143),
    CategoryTile("Confess", R.drawable.hat, offsetX = 29, offsetY = 33, rotation = 15.4f, imageSize = 169, mirrored = true),
)

/**
 * Signed-in home: the hero carousel, the white category sheet pulled up over
 * it and the avatar button that opens the profile.
 */
@Composable
fun MainScreen(
    env: AppEnvironment,
    onOpenTruthOrDare: () -> Unit = {},
    onOpenTests: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onPlayPack: (SelectedSpinTouch, ChallengeDeck) -> Unit = { _, _ -> },
) {
    var comingSoon by remember { mutableStateOf<String?>(null) }
    var packToPlay by remember { mutableStateOf<CommunityPack?>(null) }
    val avatar by env.avatarStore.avatar.collectAsState()
    val scroll = rememberScrollState()

    Box(Modifier.fillMaxSize().background(bulbColors().backMain)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
        ) {
            HeroCarousel()

            // The white sheet with the rounded top rides up over the carousel.
            Column(
                Modifier
                    .fillMaxWidth()
                    .offset(y = (-52).dp)
                    .background(bulbColors().backMain, RoundedCornerShape(topStart = 52.dp, topEnd = 52.dp))
            ) {
                Spacer(Modifier.height(24.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    categoryTiles.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                            row.forEach { tile ->
                                GameViewButton(
                                    title = tile.title,
                                    imageRes = tile.imageRes,
                                    imageOffsetX = tile.offsetX.dp,
                                    imageOffsetY = tile.offsetY.dp,
                                    imageRotation = tile.rotation,
                                    imageSize = tile.imageSize.dp,
                                    mirrorHorizontally = tile.mirrored,
                                    onClick = {
                                        when (tile.title) {
                                            "Truth or Dare" -> onOpenTruthOrDare()
                                            "Tests" -> onOpenTests()
                                            else -> comingSoon = tile.title
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.height(34.dp))

                // Community packs rail.
                PacksRail(
                    onPlay = { pack -> packToPlay = pack },
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(40.dp))
            }
        }

        // Avatar button over the hero area.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 47.dp, end = 17.dp)
                .clickable(onClick = onOpenProfile)
        ) {
            AvatarView(avatar = avatar, size = 40.dp)
        }
    }

    if (comingSoon != null) {
        AlertDialog(
            onDismissRequest = { comingSoon = null },
            title = { Text("Coming soon") },
            text = { Text("${comingSoon} will be available in upcoming updates. Stay tuned!") },
            confirmButton = {
                TextButton(onClick = { comingSoon = null }) { Text("Got it") }
            },
        )
    }

    if (packToPlay != null) {
        val pack = packToPlay!!
        AlertDialog(
            onDismissRequest = { packToPlay = null },
            title = { Text("Play \"${pack.title}\"") },
            text = { Text("${pack.truths.size} truths and ${pack.dares.size} dares from ${pack.author}. Pick how to play:") },
            confirmButton = {
                TextButton(onClick = {
                    onPlayPack(SelectedSpinTouch.SPIN, ChallengeDeck(pack.toDeckChallenges()))
                    packToPlay = null
                }) { Text("Spin") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onPlayPack(SelectedSpinTouch.TOUCH, ChallengeDeck(pack.toDeckChallenges()))
                    packToPlay = null
                }) { Text("Touch") }
            },
        )
    }
}
