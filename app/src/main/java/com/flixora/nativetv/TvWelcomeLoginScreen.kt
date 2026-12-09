package com.flixora.nativetv

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

private val WelcomeGold = Color(0xFFD6AD45)
private val WelcomeWhite = Color.White

@Composable
internal fun TvWelcomeLoginScreen(onAuthenticated: (TvAccount) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val transition = rememberInfiniteTransition(label = "welcomeGold")
    val shine by transition.animateFloat(
        initialValue = -260f, targetValue = 900f,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Restart),
        label = "goldSweep"
    )
    var page by remember { mutableStateOf("welcome") }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var pairing by remember { mutableStateOf<JSONObject?>(null) }
    var pairingStartedAt by remember { mutableLongStateOf(0L) }

    fun beginPairing() {
        page = "qr"
        loading = true
        message = ""
        pairing = null
        scope.launch {
            runCatching { TvAuthRepository.startPairing() }
                .onSuccess {
                    pairing = it
                    pairingStartedAt = System.currentTimeMillis()
                }
                .onFailure { message = it.message ?: "Could not create a TV sign-in request." }
            loading = false
        }
    }

    BackHandler(enabled = page == "qr") {
        page = "welcome"
        pairing = null
        message = ""
    }

    LaunchedEffect(pairing?.optString("session_id"), pairing?.optString("secret")) {
        val current = pairing ?: return@LaunchedEffect
        val id = current.optString("session_id")
        val secret = current.optString("secret")
        if (id.isBlank() || secret.isBlank()) return@LaunchedEffect
        while (true) {
            if (System.currentTimeMillis() - pairingStartedAt >= 5 * 60 * 1000L) {
                message = "This QR code expired. Select Refresh QR to try again."
                break
            }
            delay(2000L)
            val result = runCatching { TvAuthRepository.pollPairing(id, secret) }
            result.onSuccess { response ->
                when (response.optString("status")) {
                    "pending", "processing" -> Unit
                    "expired" -> {
                        message = "This QR code expired. Select Refresh QR to try again."
                        return@LaunchedEffect
                    }
                    "approved" -> {
                        runCatching { TvAuthRepository.saveApprovedSession(context, response) }
                            .onSuccess { account -> onAuthenticated(account); return@LaunchedEffect }
                            .onFailure { message = it.message ?: "Could not save the TV account session." }
                        return@LaunchedEffect
                    }
                }
            }.onFailure {
                message = it.message ?: "Waiting for FLIXORA account approval…"
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (page == "welcome") {
            Image(
                painter = painterResource(R.drawable.tv_welcome_background),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = .72f),
                    .42f to Color.Black.copy(alpha = .60f),
                    1f to Color.Black.copy(alpha = .90f)
                )
            ))
            Column(
                Modifier.fillMaxSize().padding(start = 76.dp, end = 76.dp, top = 48.dp, bottom = 42.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "FLIXORA TV",
                    style = androidx.compose.ui.text.TextStyle(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF9B6B18), Color(0xFFFFF2B9), WelcomeGold, Color(0xFFFFF7D7)),
                            start = Offset(shine, 0f), end = Offset(shine + 360f, 80f)
                        ),
                        fontSize = 42.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp
                    )
                )
                Column(Modifier.widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Text("Your entertainment, all in one place.", color = WelcomeWhite,
                        fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
                    WelcomePoint("Explore movies, series, anime and more")
                    WelcomePoint("Enjoy a smooth experience made for your TV")
                    WelcomePoint("Save titles and continue watching")
                    WelcomePoint("Connect your existing FLIXORA account")
                }
                Box(
                    Modifier.width(260.dp).height(58.dp).clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(
                            listOf(Color(0xFF8A5A12), Color(0xFFFFE9A3), WelcomeGold, Color(0xFFFFF4C8), Color(0xFF9B6B18)),
                            start = Offset(shine, 0f), end = Offset(shine + 420f, 80f)
                        ))
                        .clickable { beginPairing() }.focusable(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("GET STARTED", color = Color(0xFF171006), fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold, letterSpacing = 1.3.sp)
                }
            }
        } else {
            Box(Modifier.fillMaxSize().background(Color(0xFF080808)))
            Row(
                Modifier.fillMaxSize().padding(horizontal = 76.dp, vertical = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(72.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("CONNECT YOUR FLIXORA ACCOUNT", color = WelcomeGold,
                        fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("1. Open FLIXORA on your Android phone.", color = WelcomeWhite, fontSize = 17.sp)
                    Text("2. Go to Me and select “Sign in on TV”.", color = WelcomeWhite, fontSize = 17.sp)
                    Text("3. Scan this QR code and tap ALLOW.", color = WelcomeWhite, fontSize = 17.sp)
                    Text("Your TV will sign in automatically after approval.", color = Color.LightGray, fontSize = 14.sp)
                    if (message.isNotBlank()) Text(message, color = if (message.contains("expired", true)) WelcomeGold else Color(0xFFFFD7A0), fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Text("REFRESH QR", color = WelcomeGold, modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            .clickable { beginPairing() }.focusable().padding(10.dp), fontWeight = FontWeight.Bold)
                        Text("BACK", color = WelcomeWhite, modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            .clickable { page = "welcome"; pairing = null; message = "" }.focusable().padding(10.dp))
                    }
                }
                Box(
                    Modifier.size(330.dp).clip(RoundedCornerShape(22.dp)).background(Color.White).padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val id = pairing?.optString("session_id").orEmpty()
                    val secret = pairing?.optString("secret").orEmpty()
                    val qr = remember(id, secret) {
                        if (id.isNotBlank() && secret.isNotBlank()) makeTvQr(
                            JSONObject().put("type", "flixora_tv_login").put("session_id", id).put("secret", secret).toString()
                        ) else null
                    }
                    if (loading || qr == null) CircularProgressIndicator(color = WelcomeGold)
                    else Image(qr, contentDescription = "FLIXORA TV sign-in QR code", modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun WelcomePoint(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(Color.White))
        Text(text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium)
    }
}

private fun makeTvQr(payload: String): ImageBitmap {
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 480, 480,
        mapOf(EncodeHintType.MARGIN to 1))
    val bitmap = Bitmap.createBitmap(480, 480, Bitmap.Config.ARGB_8888)
    for (x in 0 until 480) for (y in 0 until 480) {
        bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
    }
    return bitmap.asImageBitmap()
}
