package ru.nickzhirnoff2.bulbapp.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.ui.theme.Type
import ru.nickzhirnoff2.bulbapp.ui.i18n.Strings
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings
import androidx.compose.runtime.remember

private const val AUTO_ADVANCE_MILLIS = 3000L

private data class HeroSlide(val imageRes: Int, val title: String, val style: TextStyle)

private fun heroSlides(s: Strings): List<HeroSlide> = listOf(
    HeroSlide(
        imageRes = R.drawable.main_image_1,
        title = s.heroVillainTitle,
        // The hero display face falls back to a heavy default like the design.
        style = Type.heroDisplay,
    ),
    HeroSlide(
        imageRes = R.drawable.main_image_2,
        title = s.heroAiTitle,
        style = TextStyle(fontSize = 24.sp, lineHeight = 30.sp),
    ),
)

/**
 * Two hero banners that auto-advance every three seconds, with the darkening
 * gradient and the headline over the picture.
 */
@Composable
fun HeroCarousel(modifier: Modifier = Modifier, autoAdvance: Boolean = true) {
    val strings = bulbStrings()
    val slides = remember(strings) { heroSlides(strings) }
    val pagerState = rememberPagerState(pageCount = { slides.size })

    LaunchedEffect(pagerState, autoAdvance) {
        while (autoAdvance) {
            delay(AUTO_ADVANCE_MILLIS)
            val next = (pagerState.currentPage + 1) % slides.size
            pagerState.animateScrollToPage(next)
        }
    }

    Box(modifier) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().height(537.dp),
        ) { page ->
            val slide = slides[page]
            Box(Modifier.fillMaxSize()) {
                Image(
                    painterResource(slide.imageRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                // Darkening from the bottom third down.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.45f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.9f),
                            )
                        )
                )
                Text(
                    slide.title,
                    style = slide.style,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 96.dp)
                        .padding(horizontal = 24.dp),
                )
            }
        }
        // Sits above the category sheet that overlaps the carousel bottom.
        PageIndicator(
            pageCount = slides.size,
            currentPage = pagerState.currentPage,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 70.dp),
        )
    }
}

@Composable
private fun PageIndicator(pageCount: Int, currentPage: Int, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Row(
        modifier,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val isActive = index == currentPage
            Box(
                Modifier
                    .background(
                        color = if (isActive) Color.White else Color.White.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(50),
                    )
                    .then(
                        if (isActive) Modifier.width(19.dp).height(7.dp)
                        else Modifier.size(7.dp)
                    )
            )
        }
    }
}
