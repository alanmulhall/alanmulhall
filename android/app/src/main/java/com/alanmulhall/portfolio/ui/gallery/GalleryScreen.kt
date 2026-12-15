package com.alanmulhall.portfolio.ui.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import coil3.compose.AsyncImage
import com.alanmulhall.portfolio.data.WorkImage
import com.alanmulhall.portfolio.ui.theme.Border
import com.alanmulhall.portfolio.ui.theme.Ink
import com.alanmulhall.portfolio.ui.theme.Muted
import com.alanmulhall.portfolio.ui.theme.Paper
import kotlinx.coroutines.launch

private const val TABLET_BREAKPOINT_DP = 840

@Composable
fun GalleryScreen(
    state: GalleryUiState,
    onRetry: () -> Unit,
    onContact: () -> Unit,
    onImageClick: (WorkImage) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .safeDrawingPadding(),
    ) {
        Header(onContact = onContact)

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val isTablet = maxWidth >= TABLET_BREAKPOINT_DP.dp
            when (state) {
                GalleryUiState.Loading -> CenteredView { LoadingIndicator() }
                GalleryUiState.Empty -> CenteredView {
                    Message(text = "No works to show.", actionLabel = "retry", onAction = onRetry)
                }
                is GalleryUiState.Error -> CenteredView {
                    Message(text = state.message, actionLabel = "retry", onAction = onRetry)
                }
                is GalleryUiState.Success -> Slider(
                    images = state.images,
                    isTablet = isTablet,
                    onImageClick = onImageClick,
                )
            }
        }

        if (state !is GalleryUiState.Success) Footer()
    }
}

@Composable
private fun Header(onContact: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Text(
            text = "Alan Mulhall",
            style = MaterialTheme.typography.titleLarge,
            color = Ink,
        )
        Text(
            text = "contact",
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier.clickable(onClick = onContact),
        )
    }
}

@Composable
private fun Footer() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Text(
            text = "Alan Mulhall | \u00A9 ${java.time.Year.now().value}",
            style = MaterialTheme.typography.labelSmall,
            color = Muted,
        )
    }
}

@Composable
private fun Slider(
    images: List<WorkImage>,
    isTablet: Boolean,
    onImageClick: (WorkImage) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { images.size })
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                Slide(image = images[page], onImageClick = onImageClick)
            }

            if (isTablet) {
                ArrowButton(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    contentDescription = "Previous",
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 24.dp),
                )
                ArrowButton(
                    onClick = {
                        if (pagerState.currentPage < images.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    contentDescription = "Next",
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 24.dp),
                )
            }
        }

        if (isTablet) {
            Footer()
        } else {
            HorizontalDivider(color = Border)
            PhoneNavigation(pagerState.currentPage, images.size) { page ->
                scope.launch { pagerState.animateScrollToPage(page) }
            }
        }
    }
}

@Composable
private fun Slide(image: WorkImage, onImageClick: (WorkImage) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val density = LocalDensity.current
        val artworkWidth = remember(image.url, density) { mutableStateOf(Dp.Unspecified) }
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val ratio = remember(image.url) { mutableStateOf<Float?>(null) }
            AsyncImage(
                model = image.url,
                onSuccess = { state ->
                    val artwork = state.result.image
                    if (artwork.width > 0 && artwork.height > 0) {
                        ratio.value = artwork.width.toFloat() / artwork.height
                    }
                },
                contentDescription = image.title.ifBlank { null },
                alignment = Alignment.BottomCenter,
                modifier = (ratio.value?.let { Modifier.aspectRatio(it) } ?: Modifier.fillMaxSize())
                    .onSizeChanged { size ->
                        artworkWidth.value = with(density) { size.width.toDp() }
                    }
                    .clickable { onImageClick(image) },
            )
        }
        ArtworkCaption(image, artworkWidth.value)
    }
}

@Composable
private fun PhoneNavigation(current: Int, total: Int, onPage: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gallery_navigation"),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (total > 1) {
            ArrowButton(
                onClick = { onPage((current + total - 1) % total) },
                contentDescription = "Previous",
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            )
        }
        PositionCounter(position = current + 1, total = total)
        if (total > 1) {
            ArrowButton(
                onClick = { onPage((current + 1) % total) },
                contentDescription = "Next",
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            )
        }
    }
}

@Composable
private fun PositionCounter(position: Int, total: Int, modifier: Modifier = Modifier) {
    Text(
        text = "${position.toString().padStart(total.toString().length, '0')} / $total",
        style = MaterialTheme.typography.labelSmall,
        color = Muted,
        modifier = modifier,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun ArrowButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = Ink)
    }
}

@Composable
private fun CenteredView(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun LoadingIndicator() {
    CircularProgressIndicator(
        modifier = Modifier
            .size(24.dp)
            .testTag("loading_indicator"),
        color = Muted,
        strokeWidth = 2.dp,
    )
}

@Composable
private fun Message(text: String, actionLabel: String, onAction: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Muted,
        )
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = Ink,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier
                .padding(top = 8.dp)
                .clickable(onClick = onAction),
        )
    }
}

@Composable
private fun ArtworkCaption(image: WorkImage, width: Dp) {
    val details = listOfNotNull(image.year?.toString(), image.medium, image.dimensions)
        .filter { it.isNotBlank() }
        .joinToString("\n")
    if (image.title.isBlank() && details.isEmpty()) return

    Spacer(modifier = Modifier.height(4.dp))
    Column(
        modifier = Modifier.width(width).testTag("slide_caption"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (image.title.isNotBlank()) {
            Text(
                text = image.title,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
            )
        }
        if (details.isNotEmpty()) {
            Text(text = details, style = MaterialTheme.typography.labelSmall, color = Muted)
        }
    }
}
