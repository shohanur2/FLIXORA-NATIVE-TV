package com.flixora.nativetv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val FlixoraBlack = Color(0xFF080808)
private val FlixoraGold = Color(0xFFD6AD45)
private val FlixoraMuted = Color(0xFF9A9A9A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = FlixoraBlack) {
                    NativeTvFoundationScreen()
                }
            }
        }
    }
}

@Composable
private fun NativeTvFoundationScreen() {
    val sections = listOf("Home", "Browse", "Search", "Saved", "Me")
    var selectedSection by remember { mutableStateOf(0) }

    Column(
        Modifier.fillMaxSize().background(FlixoraBlack).padding(horizontal = 56.dp, vertical = 30.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("FLIXORA", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("NATIVE TV", color = FlixoraGold, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
        }
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            sections.forEachIndexed { index, label ->
                TvNavigationItem(label, selectedSection == index) { selectedSection = index }
            }
        }
        Spacer(Modifier.height(34.dp))
        Column(
            Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text("FLIXORA Native TV", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text("Native Android TV foundation is ready.", color = FlixoraMuted, fontSize = 18.sp)
            Spacer(Modifier.height(8.dp))
            Text("Provider integration and TV screens are the next development stages.", color = FlixoraMuted, fontSize = 14.sp)
        }
        Text("ONE UNIVERSAL ANDROID TV APK", color = FlixoraGold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    }
}

@Composable
private fun TvNavigationItem(label: String, selected: Boolean, onFocused: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val active = selected || focused
    Box(
        Modifier.width(112.dp).height(46.dp)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .border(if (active) 1.5.dp else 1.dp, if (active) FlixoraGold else Color(0xFF292929), RoundedCornerShape(24.dp))
            .background(if (active) Color(0xFF211B0D) else Color(0xFF111111), RoundedCornerShape(24.dp))
            .focusable(),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) FlixoraGold else Color.White, fontSize = 14.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
    }
}
