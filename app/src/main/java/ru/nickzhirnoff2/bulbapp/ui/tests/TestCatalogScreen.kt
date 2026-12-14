package ru.nickzhirnoff2.bulbapp.ui.tests

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.data.api.ApiError
import ru.nickzhirnoff2.bulbapp.data.service.TestsService
import ru.nickzhirnoff2.bulbapp.models.TestSummary
import ru.nickzhirnoff2.bulbapp.ui.components.BulbButton
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.design.topSafe
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors

/**
 * The tests catalog, matching the web build: a grid of picture cards with
 * the estimated time badge and a magnifier that expands into a search field
 * (the backend `q=` search). Failures render a styled error with a retry —
 * a failed request never falls back to offline mocks.
 */
@Composable
fun TestCatalogScreen(
    tests: TestsService,
    onOpen: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = bulbStrings()
    val colors = bulbColors()

    var items by remember { mutableStateOf<List<TestSummary>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var searchVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(query, reloadKey) {
        loading = true
        errorText = null
        try {
            items = tests.listTests(query = query.ifBlank { null })
        } catch (e: ApiError) {
            errorText = e.displayMessage()
        } catch (_: Exception) {
            errorText = strings.errNetwork
        }
        loading = false
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.backMain)
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onDismiss),
            ) {
                Icon(
                    painterResource(R.drawable.ic_chevron_left),
                    contentDescription = strings.exit,
                    tint = colors.text.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(3.dp))
                Text(strings.exit, fontSize = 16.sp, color = colors.text.copy(alpha = 0.7f))
            }
            Spacer(Modifier.weight(1f))
            Text(
                strings.testsCatalogTitle,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text,
            )
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.card)
                    .clickable { searchVisible = !searchVisible },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_search),
                    contentDescription = strings.testsSearchHint,
                    tint = colors.text,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (searchVisible) {
            SearchField(
                value = query,
                onValueChange = { query = it },
                hint = strings.testsSearchHint,
                onClose = {
                    searchVisible = false
                    if (query.isNotEmpty()) query = ""
                },
            )
        } else {
            Spacer(Modifier.height(12.dp))
        }

        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    strings.aiPending,
                    fontSize = 14.sp,
                    color = colors.textSecondary,
                )
            }
            errorText != null -> TestsErrorState(
                message = errorText,
                onRetry = { reloadKey++ },
                onExit = onDismiss,
                compact = false,
            )
            items.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    strings.errNotFound,
                    fontSize = 15.sp,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).padding(top = 12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
            ) {
                items(items, key = { it.id }) { test ->
                    TestCard(
                        title = test.title,
                        imageUrl = test.imageUrl,
                        minutes = test.estimatedMinutes,
                        onClick = { onOpen(test.id) },
                    )
                }
            }
        }
    }
}


@Composable
private fun TestCard(title: String, imageUrl: String?, minutes: Int?, onClick: () -> Unit) {
    val strings = bulbStrings()
    val colors = bulbColors()
    Column(
        Modifier
            .fillMaxWidth()
            .softDropShadow(cornerRadius = 20.dp, alpha = 0.2f, offsetY = 3.dp, blur = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF101010))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.86f)) {
            if (imageUrl != null) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(StartGradientPlaceholder()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Text(
                title,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 3,
            )
            if (minutes != null && minutes > 0) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        strings.minutesBadge(minutes),
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

private fun StartGradientPlaceholder() = androidx.compose.ui.graphics.Brush.linearGradient(
    listOf(Color(0xFF3A2A55), Color(0xFF1C1430))
)

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, hint: String, onClose: () -> Unit) {
    val colors = bulbColors()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .softDropShadow(cornerRadius = 24.dp, alpha = 0.12f, offsetY = 2.dp, blur = 5.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.text.BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = colors.text,
                fontSize = 15.sp,
            ),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(hint, fontSize = 15.sp, color = colors.textSecondary)
                }
                inner()
            },
        )
        Icon(
            painterResource(R.drawable.ic_close),
            contentDescription = null,
            tint = colors.text.copy(alpha = 0.6f),
            modifier = Modifier
                .size(20.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        )
    }
}

/**
 * The styled failure state: a friendly message (the backend 404 text lands
 * here) with retry and exit — no silent fallback to offline mocks.
 */
@Composable
fun TestsErrorState(
    message: String?,
    onRetry: () -> Unit,
    onExit: () -> Unit,
    compact: Boolean = true,
) {
    val strings = bulbStrings()
    val colors = bulbColors()
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.backMain)
            .statusBarsPadding()
            .padding(horizontal = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                strings.exit,
                fontSize = 16.sp,
                color = colors.text.copy(alpha = 0.7f),
                modifier = Modifier.clickable(onClick = onExit),
            )
        }
        Spacer(Modifier.weight(if (compact) 1f else 0.8f))
        Text(
            "404",
            fontSize = 56.sp,
            fontWeight = FontWeight.Bold,
            color = StartAccent404(),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            message ?: strings.errNotFound,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
        BulbButton(
            title = strings.retry,
            height = 48.dp,
            modifier = Modifier.fillMaxWidth(),
            onClick = onRetry,
        )
        Spacer(Modifier.weight(1f))
    }
}

private fun StartAccent404() = ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
