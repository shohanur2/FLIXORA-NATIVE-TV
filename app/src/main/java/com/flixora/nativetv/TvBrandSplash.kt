package com.flixora.nativetv

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// Survives Activity recreation; resets only when the app process is started again.
internal object TvSplashSession {
    @Volatile var hasCompleted: Boolean = false
}

@Composable
internal fun TvBrandSplash(onFinished: () -> Unit) {
    val letters = remember { List(7) { Animatable(0f) } }
    var showFullLogo by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(1450L)
        showFullLogo = false
        delay(260L)
        letters.forEach { letter ->
            letter.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
            delay(95L)
        }
        delay(420L)
        onFinished()
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (showFullLogo) {
            Image(
                painter = painterResource(R.drawable.tv_app_logo),
                contentDescription = "FLIXORA TV",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth(0.82f).aspectRatio(1648f / 928f)
            )
        } else {
            // Reveal the F emblem from the left side of the supplied full-logo artwork.
            Box(
                modifier = Modifier.size(300.dp).align(Alignment.Center).offset(x = (-178).dp)
                    .clipToBounds(),
                contentAlignment = Alignment.CenterStart
            ) {
                Image(
                    painter = painterResource(R.drawable.tv_app_logo),
                    contentDescription = "FLIXORA emblem",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        scaleX = 3.5f
                        scaleY = 2.2f
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                )
            }

            Row(
                modifier = Modifier.align(Alignment.Center).offset(x = 168.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                "FLIXORA".forEachIndexed { index, letter ->
                    val progress = letters[index].value
                    Box(
                        modifier = Modifier.width(43.dp).height(76.dp)
                            .graphicsLayer {
                                translationX = -(68.dp.toPx() + index * 43.dp.toPx()) * progress
                                alpha = 1f - progress
                                scaleX = 1f - 0.22f * progress
                                scaleY = 1f - 0.22f * progress
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter.toString(),
                            color = Color.White,
                            fontSize = 53.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.SansSerif
                        )
                    }
                }
            }
        }
    }
}
