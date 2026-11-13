package ru.nickzhirnoff2.bulbapp.ui.mycards

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.data.api.ApiError
import ru.nickzhirnoff2.bulbapp.data.api.BackendConfig
import ru.nickzhirnoff2.bulbapp.data.service.CardLimits
import ru.nickzhirnoff2.bulbapp.data.service.TruthOrDareService
import ru.nickzhirnoff2.bulbapp.models.Card
import ru.nickzhirnoff2.bulbapp.models.CardIntensity
import ru.nickzhirnoff2.bulbapp.models.CardType
import ru.nickzhirnoff2.bulbapp.ui.components.BulbButton
import ru.nickzhirnoff2.bulbapp.ui.design.OptionGlow
import ru.nickzhirnoff2.bulbapp.ui.design.blockOverflowTaps
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.optionBackground
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors

import ru.nickzhirnoff2.bulbapp.ui.theme.DareCard
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.TruthCard
import ru.nickzhirnoff2.bulbapp.ui.theme.Type
import kotlin.math.max
import kotlin.math.min

/**
 * The player's own truth-or-dare cards: moderation status, deletion and the
 * creation flow. Cards paginate by fifty, deletion confirms first.
 */
@Composable
fun MyCardsScreen(
    service: TruthOrDareService,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var cards by remember { mutableStateOf(listOf<Card>()) }
    var total by rememberSaveable { mutableStateOf(0) }
    var isLoading by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var cardToDelete by remember { mutableStateOf<Card?>(null) }
    var isCreateVisible by rememberSaveable { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            isLoading = true
            try {
                val page = service.myCards(limit = 50, offset = 0)
                cards = page.cards
                total = page.total
                errorMessage = null
            } catch (e: ApiError) {
                errorMessage = e.displayMessage
            } catch (_: Exception) {
                errorMessage = "Something went wrong"
            }
            isLoading = false
        }
    }

    fun loadMore() {
        scope.launch {
            if (isLoading || cards.size >= total) return@launch
            isLoading = true
            try {
                val page = service.myCards(limit = 50, offset = cards.size)
                val known = cards.mapTo(mutableSetOf()) { it.id }
                cards = cards + page.cards.filter { it.id !in known }
                total = page.total
            } catch (_: Exception) {
                // The next open of the screen retries.
            }
            isLoading = false
        }
    }

    fun delete(card: Card) {
        scope.launch {
            try {
                service.deleteCard(card.id)
                cards = cards.filterNot { it.id == card.id }
                total -= 1
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(Unit) { reload() }

    Column(
        Modifier
            .fillMaxSize()
            .background(bulbColors().backMain)
            .blockOverflowTaps()
            .statusBarsPadding()
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 13.dp, start = 30.dp, end = 30.dp)
                .height(44.dp)
        ) {
            Text(
                "Cards ${cards.size}",
                style = Type.sectionHeader,
                color = bulbColors().text,
                modifier = Modifier.align(Alignment.Center),
            )
            Icon(
                painterResource(R.drawable.ic_close),
                contentDescription = "Close",
                tint = bulbColors().text.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(22.dp)
                    .clickable(onClick = onClose),
            )
        }

        Box(Modifier.weight(1f)) {
            if (cards.isEmpty()) {
                Placeholder(
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    onRetry = { reload() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 30.dp),
                )
            } else {
                LazyColumn(
                    Modifier
                        .fillMaxSize()
                        .padding(top = 16.dp),
                ) {
                    items(cards.size, key = { cards[it].id }) { index ->
                        val card = cards[index]
                        MyCardRow(
                            card = card,
                            onDelete = { cardToDelete = card },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 30.dp, vertical = 8.dp),
                        )
                        if (index == cards.size - 1) {
                            // The last row triggers the next page.
                            LaunchedEffect(card.id) { loadMore() }
                        }
                    }
                }
            }
        }

        BulbButton(
            title = "New Truth or Dare",
            iconRes = R.drawable.ic_plus,
            height = 52.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp, vertical = 4.dp),
            onClick = { isCreateVisible = true },
        )
    }

    if (isCreateVisible) {
        CreateCardScreen(
            service = service,
            onCreated = { card ->
                cards = listOf(card) + cards
                total += 1
                isCreateVisible = false
            },
            onDismiss = { isCreateVisible = false },
        )
    }

    if (cardToDelete != null) {
        AlertDialog(
            onDismissRequest = { cardToDelete = null },
            title = { Text("Delete this card?") },
            text = { Text("It will disappear from games for everyone.") },
            confirmButton = {
                TextButton(onClick = {
                    cardToDelete?.let { delete(it) }
                    cardToDelete = null
                }) { Text("Delete", color = Color(0xFFDB3345)) }
            },
            dismissButton = {
                TextButton(onClick = { cardToDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun Placeholder(
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        when {
            isLoading -> androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = StartAccent,
            )
            errorMessage != null -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    errorMessage,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = bulbColors().text.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
                Text(
                    "Try again",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StartAccent,
                    modifier = Modifier.clickable(onClick = onRetry),
                )
            }
            else -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "No cards yet",
                    style = Type.sectionHeader,
                    color = bulbColors().text,
                )
                Text(
                    "Write your own truth or dare. After moderation it will show up in other players' games.",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 22.sp,
                    color = bulbColors().text.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** A card row: type chip, moderation badge, text and the photo preview. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MyCardRow(card: Card, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .optionBackground(fill = bulbColors().card, cornerRadius = 24.dp)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = onDelete,
            )
            .padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TypeChip(card.type)
                ModerationBadge(card.intensity)
            }
            Text(
                card.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 22.sp,
                color = bulbColors().text,
            )
        }

        card.mediaUrl?.let { url ->
            AsyncImage(
                model = BackendConfig.rewriteLocalUrl(url),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .background(bulbColors().text.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp)),
            )
        }
    }
}

@Composable
private fun TypeChip(type: CardType) {
    val tint = when (type) {
        CardType.TRUTH -> TruthCard
        CardType.DARE -> DareCard
    }
    Text(
        type.title,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color.Black,
        modifier = Modifier
            .background(tint.copy(alpha = 0.35f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun ModerationBadge(intensity: CardIntensity) {
    val label = when (intensity) {
        CardIntensity.PENDING -> "On review"
        CardIntensity.SAFE -> "Safe"
        CardIntensity.WILD -> "Wild"
    }
    Text(
        label,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = bulbColors().text.copy(alpha = 0.6f),
        modifier = Modifier
            .background(bulbColors().text.copy(alpha = 0.06f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** The card creation sheet: text, type and an optional photo. */
@Composable
fun CreateCardScreen(
    service: TruthOrDareService,
    onCreated: (Card) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    var type by remember { mutableStateOf(CardType.TRUTH) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var isPublishing by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val trimmed = text.trim()
    val canPublish = trimmed.length in CardLimits.TEXT_MIN..CardLimits.TEXT_MAX && !isPublishing

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                photo = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        BitmapFactory.decodeStream(input)
                    }
                }
            }
        }
    }

    fun publish() {
        if (!canPublish) return
        isPublishing = true
        scope.launch {
            try {
                val upload = photo?.let { bitmap ->
                    withContext(Dispatchers.IO) { prepareUpload(bitmap) }
                }
                val card = service.createCard(text = trimmed, type = type, image = upload)
                onCreated(card)
            } catch (e: ApiError) {
                errorMessage = e.displayMessage
            } catch (_: Exception) {
                errorMessage = "Something went wrong. Please try again."
            }
            isPublishing = false
        }
    }

    Box(Modifier.fillMaxSize().background(bulbColors().backMain).blockOverflowTaps()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, start = 30.dp, end = 30.dp)
                    .height(44.dp)
            ) {
                Text(
                    "New Truth or Dare",
                    style = Type.sectionHeader,
                    color = bulbColors().text,
                    modifier = Modifier.align(Alignment.Center),
                )
                Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = "Close",
                    tint = bulbColors().text.copy(alpha = 0.7f),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(22.dp)
                        .clickable(onClick = onDismiss),
                )
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, start = 30.dp, end = 30.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                // The draft card: text on top, the type switch and the counter
                // along the bottom — like the "Add cards" design.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .optionBackground(fill = bulbColors().card, cornerRadius = 32.dp)
                ) {
                    Column {
                        BasicTextField(
                            value = text,
                            onValueChange = { if (it.length <= CardLimits.TEXT_MAX) text = it },
                            textStyle = TextStyle(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = bulbColors().text,
                                lineHeight = 24.sp,
                            ),
                            cursorBrush = SolidColor(StartAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 110.dp)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_smile),
                                contentDescription = null,
                                tint = bulbColors().text.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp),
                            )
                            MiniTypePill("truth", CardType.TRUTH, type) { type = CardType.TRUTH }
                            MiniTypePill("dare", CardType.DARE, type) { type = CardType.DARE }
                            Spacer(Modifier.weight(1f))
                            Text(
                                "${text.length}/${CardLimits.TEXT_MAX}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = bulbColors().text.copy(alpha = 0.45f),
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                    if (text.isEmpty()) {
                        Text(
                            if (type == CardType.TRUTH) "Ask something honest…" else "Dare them to…",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = bulbColors().text.copy(alpha = 0.35f),
                            modifier = Modifier.padding(start = 19.dp, top = 22.dp),
                        )
                    }
                }

                val photoPickerLauncher = photoPicker
                if (photo != null) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(24.dp))
                    ) {
                        androidx.compose.foundation.Image(
                            bitmap = photo!!.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = "Remove photo",
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(26.dp)
                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                .padding(4.dp)
                                .clickable { photo = null },
                        )
                    }
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .optionBackground(fill = bulbColors().card, cornerRadius = 32.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(R.drawable.ic_photo),
                                contentDescription = null,
                                tint = bulbColors().text,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                "Add image",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = bulbColors().text,
                            )
                        }
                    }
                }

                Text(
                    "Cards are checked by moderators before they show up in other players' games.",
                    fontSize = 14.sp,
                    color = bulbColors().text.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        BulbButton(
            title = "save",
            enabled = trimmed.length in CardLimits.TEXT_MIN..CardLimits.TEXT_MAX,
            isLoading = isPublishing,
            height = 52.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 30.dp, vertical = 4.dp),
            onClick = { publish() },
        )
    }

    if (errorMessage != null) {
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            title = { Text("Couldn't publish the card") },
            text = { Text(errorMessage.orEmpty()) },
            confirmButton = { TextButton(onClick = { errorMessage = null }) { Text("OK") } },
        )
    }
}

/** The compact truth/dare switch inside the draft card. */
@Composable
private fun MiniTypePill(title: String, type: CardType, selected: CardType, onSelect: () -> Unit) {
    val isSelected = type == selected
    val tint = when (type) {
        CardType.TRUTH -> TruthCard
        CardType.DARE -> DareCard
    }
    Text(
        title,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = bulbColors().text,
        modifier = Modifier
            .background(
                if (isSelected) tint.copy(alpha = 0.3f) else Color.Transparent,
                CircleShape,
            )
            .then(
                if (isSelected) Modifier
                else Modifier.background(Color.Transparent, CircleShape)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSelect,
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun TypePill(title: String, isSelected: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    val fill by animateColorAsState(
        targetValue = if (isSelected) Color(0xFFEFEFEF) else bulbColors().card,
        animationSpec = tween(200),
        label = "typeFill",
    )
    Box(
        modifier
            .height(60.dp)
            .optionBackground(
                fill = fill,
                cornerRadius = 32.dp,
                glow = if (isSelected) OptionGlow.Soft else OptionGlow.None,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSelect,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = bulbColors().text)
    }
}

/** JPEG-compresses the picture into the backend's 5 MB budget. */
private fun prepareUpload(source: Bitmap): ru.nickzhirnoff2.bulbapp.models.CardImage {
    val maxSide = 2048f
    val scale = min(1f, maxSide / maxOf(source.width, source.height))
    val resized = if (scale < 1f) {
        Bitmap.createScaledBitmap(source, (source.width * scale).toInt(), (source.height * scale).toInt(), true)
    } else {
        source
    }
    for (quality in intArrayOf(85, 70, 50, 30)) {
        val data = java.io.ByteArrayOutputStream().also { buffer ->
            resized.compress(Bitmap.CompressFormat.JPEG, quality, buffer)
        }.toByteArray()
        if (data.size <= CardLimits.IMAGE_MAX_BYTES) {
            return ru.nickzhirnoff2.bulbapp.models.CardImage(data, "image/jpeg")
        }
    }
    throw ApiError.Http(status = 413, code = "image_too_large", serverMessage = null)
}
