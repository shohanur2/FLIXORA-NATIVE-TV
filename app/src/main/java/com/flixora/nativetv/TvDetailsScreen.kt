package com.flixora.nativetv

import com.flixora.nativetv.data.SparkBoxCoreRepository

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.flixora.nativetv.data.TvMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val DetailsRoboto = FontFamily(Font(R.font.roboto_variable, FontWeight.Normal))
private val DetailsBackground = Color(0xFF080808)
private val DetailsPanel = Color(0xFF191919)
private val DetailsText = Color.White
private val DetailsMuted = Color(0xFF9A9A9A)
private val DetailsGold = Color(0xFFD6AD45)

private fun detailsArtworkGradient(bitmap: Bitmap): List<Color> {
    var red = 0L
    var green = 0L
    var blue = 0L
    var count = 0L
    val stepX = (bitmap.width / 32).coerceAtLeast(1)
    val stepY = (bitmap.height / 32).coerceAtLeast(1)
    for (y in 0 until bitmap.height step stepY) {
        for (x in 0 until bitmap.width step stepX) {
            val pixel = bitmap.getPixel(x, y)
            val alpha = android.graphics.Color.alpha(pixel)
            val r = android.graphics.Color.red(pixel)
            val g = android.graphics.Color.green(pixel)
            val b = android.graphics.Color.blue(pixel)
            val brightness = (r + g + b) / 3
            if (alpha > 160 && brightness in 12..245) {
                red += r
                green += g
                blue += b
                count++
            }
        }
    }
    if (count == 0L) return listOf(DetailsBackground, DetailsBackground, DetailsBackground)
    val r = (red.toFloat() / count / 255f).coerceIn(0f, 1f)
    val g = (green.toFloat() / count / 255f).coerceIn(0f, 1f)
    val b = (blue.toFloat() / count / 255f).coerceIn(0f, 1f)
    fun shade(factor: Float) = Color(
        red = (r * factor).coerceIn(0f, 1f),
        green = (g * factor).coerceIn(0f, 1f),
        blue = (b * factor).coerceIn(0f, 1f),
        alpha = 1f
    )
    return listOf(shade(0.72f), shade(0.43f), shade(0.19f))
}

@Composable
internal fun TvDetailsScreen(
    item: TvMediaItem,
    detail: JSONObject?,
    onBack: () -> Unit,
    onPlay: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(item.id) { SparkBoxCoreRepository.prewarmPlayback(item) }
    val artworkUrl = item.backdrop.ifBlank { item.cover }
    var artworkPalette by remember(item.id) {
        mutableStateOf(listOf(DetailsBackground, DetailsBackground, DetailsBackground))
    }
    val gradientTop by animateColorAsState(artworkPalette[0], animationSpec = tween(900), label = "detailsGradientTop")
    val gradientMiddle by animateColorAsState(artworkPalette[1], animationSpec = tween(900), label = "detailsGradientMiddle")
    val gradientBottom by animateColorAsState(artworkPalette[2], animationSpec = tween(900), label = "detailsGradientBottom")

    LaunchedEffect(item.id, artworkUrl) {
        artworkPalette = listOf(DetailsBackground, DetailsBackground, DetailsBackground)
        if (artworkUrl.isNotBlank()) {
            val sampled = runCatching {
                val request = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .allowHardware(false)
                    .build()
                val drawable = context.imageLoader.execute(request).drawable
                    ?: throw IllegalStateException("Artwork image unavailable")
                val bitmap = drawable.toBitmap(width = 64, height = 64, config = Bitmap.Config.ARGB_8888)
                try {
                    withContext(Dispatchers.Default) { detailsArtworkGradient(bitmap) }
                } finally {
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
            }.getOrNull()
            if (sampled != null) artworkPalette = sampled
        }
    }

    val richItem = detail?.optJSONObject("item")
    val description = richItem?.optString("description")
        ?.takeIf { !it.isNullOrBlank() } ?: item.description
    val dubs = detail?.optJSONArray("dubs")
    var backFocused by remember(item.id) { mutableStateOf(false) }
    var watchFocused by remember(item.id) { mutableStateOf(false) }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(gradientTop, gradientMiddle, gradientBottom))
        )
    ) {
        // Keep the Android 16:9 artwork treatment while sizing it for a landscape TV viewport.
        val artworkHeight = maxHeight * 0.47f
        Column(
            modifier = Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "‹  Back",
                    color = DetailsText,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                        .background(if (backFocused) Color.White.copy(alpha = 0.10f) else Color.Transparent)
                        .border(
                            if (backFocused) 1.dp else 0.dp,
                            if (backFocused) DetailsGold else Color.Transparent,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable(onClick = onBack)
                        .onFocusChanged { backFocused = it.isFocused }
                        .focusable()
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "FLIXORA",
                    color = DetailsText,
                    fontWeight = FontWeight.Bold,
                    fontFamily = DetailsRoboto,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth()
                    .height(artworkHeight)
                    .background(DetailsPanel),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            }

            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Text(
                    item.title,
                    color = DetailsText,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = DetailsRoboto
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.year, color = DetailsMuted, fontSize = 12.sp, fontFamily = DetailsRoboto)
                    item.rating.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.width(8.dp))
                        TvDetailsGoldenRating(it, 12.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (item.isSeries) "Series" else "Movie",
                        color = DetailsMuted,
                        fontSize = 12.sp,
                        fontFamily = DetailsRoboto
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    description.ifBlank { "No description available." },
                    color = DetailsMuted,
                    fontSize = 14.sp,
                    fontFamily = DetailsRoboto
                )
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .graphicsLayer {
                            val scale = if (watchFocused) 1.015f else 1f
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(
                            if (watchFocused) 2.dp else 0.dp,
                            if (watchFocused) DetailsGold else Color.Transparent,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(onClick = onPlay)
                        .onFocusChanged { watchFocused = it.isFocused }
                        .focusable()
                        .padding(15.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "▶  Watch Now",
                        color = DetailsBackground,
                        fontWeight = FontWeight.Bold,
                        fontFamily = DetailsRoboto
                    )
                }

                if (dubs != null && dubs.length() > 0) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Available audio versions",
                        color = DetailsText,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = DetailsRoboto
                    )
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (i in 0 until dubs.length()) {
                            val dub = dubs.optJSONObject(i) ?: continue
                            val name = dub.optString("name").takeIf { it.isNotBlank() && it != "null" } ?: continue
                            Text(
                                name,
                                color = DetailsText,
                                modifier = Modifier.clip(RoundedCornerShape(18.dp))
                                    .background(DetailsPanel)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                fontSize = 12.sp,
                                fontFamily = DetailsRoboto
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun TvDetailsGoldenRating(value: String, fontSize: TextUnit) {
    Text(
        text = "★ $value",
        style = TextStyle(
            brush = Brush.linearGradient(
                listOf(
                    Color(0xFFFFF3C4),
                    Color(0xFFFFD76A),
                    Color(0xFFD6AD45),
                    Color(0xFFFFE9A3),
                    Color(0xFFB8860B)
                )
            ),
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            shadow = Shadow(color = Color(0x99D6AD45), blurRadius = 7f)
        ),
        fontFamily = DetailsRoboto
    )
}
