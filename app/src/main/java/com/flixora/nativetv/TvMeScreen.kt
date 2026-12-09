package com.flixora.nativetv

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import coil.compose.AsyncImage
import com.flixora.nativetv.data.TvMediaItem
import org.json.JSONArray
import org.json.JSONObject

private val MeGold = Color(0xFFD6AD45)
private val MeGoldLight = Color(0xFFFFE7A0)
private val MeCharcoal = Color(0xFF252525)
private val MeMuted = Color(0xFFAAAAAA)
private val MeBackground = Color(0xFF080808)
private val TvMeRobotoSlab = FontFamily(
    Font(R.font.roboto_slab_variable, FontWeight.W400),
    Font(R.font.roboto_slab_variable, FontWeight.W500),
    Font(R.font.roboto_slab_variable, FontWeight.W700),
    Font(R.font.roboto_slab_variable, FontWeight.W900)
)

internal data class TvWatchRecord(
    val item: TvMediaItem,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
    val season: Int = 0,
    val episode: Int = 0
) {
    val percent: Int
        get() = if (durationMs > 0L) ((positionMs * 100L) / durationMs).toInt().coerceIn(0, 100) else 0
}

internal object TvWatchHistory {
    private const val PREFS = "flixora_tv_watch_history"
    private const val KEY = "records"

    fun all(context: Context): List<TvWatchRecord> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val row = array.optJSONObject(i) ?: continue
                    val id = row.optString("id")
                    val title = row.optString("title")
                    if (id.isBlank() || title.isBlank()) continue
                    val item = TvMediaItem(
                        id = id,
                        title = title,
                        isSeries = row.optBoolean("isSeries"),
                        detailPath = row.optString("detailPath"),
                        cover = row.optString("cover"),
                        backdrop = row.optString("backdrop"),
                        rating = row.optString("rating"),
                        year = row.optString("year"),
                        genre = row.optString("genre"),
                        country = row.optString("country"),
                        description = row.optString("description"),
                        durationMin = row.optInt("durationMin"),
                        subjectType = row.optInt("subjectType"),
                        sourceSection = row.optString("sourceSection"),
                        language = row.optString("language")
                    )
                    add(TvWatchRecord(item, row.optLong("position"), row.optLong("duration"),
                        row.optLong("updated"), row.optInt("season"), row.optInt("episode")))
                }
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun update(context: Context, item: TvMediaItem, positionMs: Long, durationMs: Long, season: Int, episode: Int) {
        if (positionMs <= 0L || durationMs <= 0L) return
        val records = all(context).filterNot { it.item.id == item.id }.toMutableList()
        records.add(0, TvWatchRecord(item, positionMs.coerceAtMost(durationMs), durationMs,
            System.currentTimeMillis(), season.coerceAtLeast(1), episode.coerceAtLeast(1)))
        val array = JSONArray()
        records.take(100).forEach { record ->
            val m = record.item
            array.put(JSONObject()
                .put("id", m.id).put("title", m.title).put("isSeries", m.isSeries)
                .put("detailPath", m.detailPath).put("cover", m.cover).put("backdrop", m.backdrop)
                .put("rating", m.rating).put("year", m.year).put("genre", m.genre)
                .put("country", m.country).put("description", m.description).put("durationMin", m.durationMin)
                .put("subjectType", m.subjectType).put("sourceSection", m.sourceSection).put("language", m.language)
                .put("position", record.positionMs).put("duration", record.durationMs)
                .put("updated", record.updatedAt).put("season", record.season).put("episode", record.episode))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    fun clearAll(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, "[]").apply()
    }

    fun clear(context: Context, id: String) {
        val array = JSONArray()
        all(context).filterNot { it.item.id == id }.forEach { record ->
            val m = record.item
            array.put(JSONObject()
                .put("id", m.id).put("title", m.title).put("isSeries", m.isSeries)
                .put("detailPath", m.detailPath).put("cover", m.cover).put("backdrop", m.backdrop)
                .put("rating", m.rating).put("year", m.year).put("genre", m.genre)
                .put("country", m.country).put("description", m.description).put("durationMin", m.durationMin)
                .put("subjectType", m.subjectType).put("sourceSection", m.sourceSection).put("language", m.language)
                .put("position", record.positionMs).put("duration", record.durationMs)
                .put("updated", record.updatedAt).put("season", record.season).put("episode", record.episode))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }
}

@Composable
internal fun TvMeScreen(
    openSettingsInitially: Boolean,
    onSettingsOpened: () -> Unit,
    profileImageUri: String?,
    onAvatarClick: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenItem: (TvMediaItem) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var page by remember { mutableStateOf("main") }
    var history by remember { mutableStateOf(TvWatchHistory.all(context)) }
    var studyMode by remember { mutableStateOf(context.getSharedPreferences("flixora_me_preferences", 0).getBoolean("study_mode", false)) }
    var showClearHistory by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = page != "main") { page = if (page == "history" || page == "settings") "main" else "settings" }

    LaunchedEffect(openSettingsInitially) {
        if (openSettingsInitially) {
            page = "settings"
            onSettingsOpened()
        }
    }

    LaunchedEffect(page) {
        if (page == "main" || page == "history") history = TvWatchHistory.all(context)
    }

    if (showClearHistory) {
        AlertDialog(
            onDismissRequest = { showClearHistory = false },
            containerColor = Color(0xFF17130C),
            title = { Text("Clear Watch History?", color = MeGoldLight, fontWeight = FontWeight.Bold) },
            text = { Text("This will remove all saved watch progress from this device.", color = MeMuted) },
            confirmButton = {
                TextButton(onClick = {
                    TvWatchHistory.clearAll(context)
                    history = emptyList()
                    showClearHistory = false
                    Toast.makeText(context, "Watch history cleared", Toast.LENGTH_SHORT).show()
                }) { Text("CLEAR ALL", color = MeGoldLight) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistory = false }) { Text("CANCEL", color = MeMuted) }
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = Color(0xFF17130C),
            title = { Text("Log out of FLIXORA?", color = MeGoldLight, fontWeight = FontWeight.Bold) },
            text = { Text("Your local profile picture will be removed from this TV. Downloaded videos and watch history will remain on this device.", color = MeMuted) },
            confirmButton = {
                TextButton(onClick = { showLogoutDialog = false; onLogout() }) {
                    Text("LOG OUT", color = MeGoldLight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("CANCEL", color = MeMuted) }
            }
        )
    }

    when (page) {
        "history" -> TvMeHistoryScreen(
            history = history,
            onBack = { page = "main" },
            onClearAll = { showClearHistory = true },
            onOpenItem = onOpenItem,
            onRemove = { id -> TvWatchHistory.clear(context, id); history = TvWatchHistory.all(context) }
        )
        "settings" -> TvMeSettingsScreen(onBack = { page = "main" })
        else -> Column(
            Modifier.fillMaxSize().background(MeBackground).padding(top = 92.dp)
                .verticalScroll(rememberScrollState()).padding(bottom = 28.dp)
        ) {
            Text(
                "FLIXORA WORLD",
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp),
                textAlign = TextAlign.Center,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                style = androidx.compose.ui.text.TextStyle(
                    brush = Brush.linearGradient(listOf(Color(0xFFFFF1B8), MeGoldLight, MeGold, Color(0xFFB8860B))),
                    fontFamily = TvMeRobotoSlab
                )
            )
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp).aspectRatio(1080f / 600f)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.me_header_background),
                    contentDescription = "Me profile header background",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.18f), Color.Black.copy(alpha = 0.42f)))
                ))
                Row(
                    Modifier.fillMaxSize().padding(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(84.dp).clip(CircleShape).background(Color(0xFF393126))
                            .border(1.dp, Color.White.copy(alpha = .20f), CircleShape)
                            .onFocusChanged { }.clickable(onClick = onAvatarClick).focusable(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profileImageUri.isNullOrBlank()) {
                            AsyncImage(profileImageUri, "Profile avatar", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Text("👤", fontSize = 42.sp)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    MeLogoutButton { showLogoutDialog = true }
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Watch History", color = MeGoldLight, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = TvMeRobotoSlab)
                Spacer(Modifier.weight(1f))
                if (history.isNotEmpty()) MeTextAction("Clear", { showClearHistory = true })
                MeTextAction("All", { page = "history" })
            }
            if (history.isEmpty()) {
                MeEmptyPanel("Your watch history will appear here")
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(history, key = { it.item.id }) { record ->
                        Column(Modifier.width(112.dp).focusable().clickable { onOpenItem(record.item) }) {
                            Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(10.dp)).background(MeCharcoal)) {
                                if (record.item.cover.isNotBlank()) {
                                    AsyncImage(record.item.cover, record.item.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                }
                                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp).background(Color(0xFF4C4C4C))) {
                                    Box(Modifier.fillMaxWidth(record.percent / 100f).fillMaxHeight().background(MeGold))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(record.item.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = TvMeRobotoSlab)
                            if ((record.item.isSeries || record.item.subjectType == 2 || record.item.subjectType == 6) && record.season > 0 && record.episode > 0) {
                                Text("S${record.season} • E${record.episode}", color = MeGoldLight, fontSize = 10.sp)
                            }
                            Text("${record.percent}% watched", color = MeGoldLight, fontSize = 11.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Spacer(Modifier.height(4.dp))
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                    .clip(RoundedCornerShape(13.dp)).background(MeCharcoal)
            ) {
                MeGroupedActionRow("My List", "Your saved movies and series", "bookmark", onOpenSaved)
                MeGroupDivider()
                MeGroupedActionRow("Settings", "App preferences and support", "settings", { page = "settings" })
                MeGroupDivider()
                MeGroupedActionRow(
                    "Study Mode", "Turn study mode on or off", "book",
                    onClick = {
                        studyMode = !studyMode
                        context.getSharedPreferences("flixora_me_preferences", 0).edit().putBoolean("study_mode", studyMode).apply()
                        Toast.makeText(context, if (studyMode) "Study Mode On" else "Study Mode Off", Toast.LENGTH_SHORT).show()
                    },
                    trailing = {
                        Switch(
                            checked = studyMode,
                            onCheckedChange = {
                                studyMode = it
                                context.getSharedPreferences("flixora_me_preferences", 0).edit().putBoolean("study_mode", it).apply()
                                Toast.makeText(context, if (it) "Study Mode On" else "Study Mode Off", Toast.LENGTH_SHORT).show()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF161616),
                                checkedTrackColor = MeGold,
                                uncheckedThumbColor = Color.LightGray,
                                uncheckedTrackColor = Color(0xFF555555)
                            ),
                            modifier = Modifier.focusable()
                        )
                    }
                )
                MeGroupDivider()
                MeGroupedActionRow("Feedback", "Share your feedback with FLIXORA", "message", {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:flixora.verify@gmail.com")))
                    }.onFailure {
                        Toast.makeText(context, "No email app found", Toast.LENGTH_SHORT).show()
                    }
                })
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun TvMeHistoryScreen(
    history: List<TvWatchRecord>,
    onBack: () -> Unit,
    onClearAll: () -> Unit,
    onOpenItem: (TvMediaItem) -> Unit,
    onRemove: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().background(MeBackground).padding(top = 92.dp)) {
        Row(Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            MeTextAction("‹", onBack, large = true)
            Spacer(Modifier.weight(1f))
            Text("Watch History", color = MeGoldLight, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = TvMeRobotoSlab)
            Spacer(Modifier.weight(1f))
            if (history.isNotEmpty()) MeTextAction("Clear All", onClearAll)
        }
        if (history.isEmpty()) {
            MeEmptyPanel("Your watch history will appear here")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(history, key = { it.item.id }) { record ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF141414)).focusable().clickable { onOpenItem(record.item) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.width(76.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)).background(MeCharcoal)) {
                            AsyncImage(record.item.cover, record.item.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp).background(Color(0xFF4C4C4C))) {
                                Box(Modifier.fillMaxWidth(record.percent / 100f).fillMaxHeight().background(MeGold))
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(record.item.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = TvMeRobotoSlab)
                            Text("${record.percent}% watched", color = MeGoldLight, fontSize = 12.sp)
                            if (record.season > 0 && record.episode > 0) Text("S${record.season} • E${record.episode}", color = MeMuted, fontSize = 11.sp)
                        }
                        MeTextAction("×", { onRemove(record.item.id) }, large = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun TvMeSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("flixora_me_preferences", 0) }
    var familyMode by remember { mutableStateOf(prefs.getBoolean("family_mode", false)) }
    var backgroundDownloads by remember { mutableStateOf(prefs.getBoolean("background_download", true)) }
    var autoSave by remember { mutableStateOf(prefs.getBoolean("auto_save_downloads", false)) }
    var notifications by remember { mutableStateOf(prefs.getBoolean("notifications", true)) }
    var language by remember { mutableStateOf(prefs.getString("language", "English") ?: "English") }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showVersionDialog by remember { mutableStateOf(false) }

    if (showAboutDialog || showVersionDialog) {
        val about = showAboutDialog
        AlertDialog(
            onDismissRequest = { showAboutDialog = false; showVersionDialog = false },
            containerColor = Color(0xFF17130C),
            title = {
                Text(if (about) "About FLIXORA TV" else "FLIXORA TV Version",
                    color = MeGoldLight, fontWeight = FontWeight.Bold, fontFamily = TvMeRobotoSlab)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("FLIXORA for Android TV", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Version: ${BuildConfig.VERSION_NAME}", color = MeGoldLight)
                    Text("Build: ${BuildConfig.VERSION_CODE}", color = MeMuted)
                    Text("Platform: Android TV / Google TV", color = MeMuted)
                    Text("Package: ${BuildConfig.APPLICATION_ID}", color = MeMuted, fontSize = 11.sp)
                    if (about) {
                        Text("Discover and enjoy movies, series, anime and more on your TV. Designed for the big screen and remote-friendly navigation.",
                            color = MeMuted)
                        Text("Support: flixora.verify@gmail.com", color = MeGoldLight)
                    } else {
                        Text("This is the version currently installed on this TV device.",
                            color = MeMuted)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false; showVersionDialog = false }) {
                    Text("DONE", color = MeGoldLight)
                }
            },
            dismissButton = if (about) ({
                TextButton(onClick = {
                    showAboutDialog = false
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://flixora-web-site.vercel.app/about"))) }
                }) { Text("MORE INFO", color = MeGoldLight) }
            }) else null
        )
    }

    Column(Modifier.fillMaxSize().background(MeBackground)) {
        Row(Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            MeTextAction("‹", onBack, large = true)
            Spacer(Modifier.weight(1f))
            Text("Settings", color = MeGoldLight, fontSize = 21.sp, fontWeight = FontWeight.Bold, fontFamily = TvMeRobotoSlab)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(34.dp))
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 8.dp)) {
            MeSettingsHeader("Your App and Preferences")
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(MeCharcoal)) {
                MeSettingsToggle("Notifications", "Receive app notifications", notifications) {
                    notifications = it; prefs.edit().putBoolean("notifications", it).apply()
                }
                MeGroupDivider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("文", color = MeGoldLight, fontSize = 21.sp)
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text("App Language", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(language, color = MeMuted, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("English", "বাংলা").forEach { option ->
                            MeTextAction(option, { language = option; prefs.edit().putString("language", option).apply() })
                        }
                    }
                }
                MeGroupDivider()
                MeSettingsToggle("Family Mode", "Enable family-friendly experience", familyMode) {
                    familyMode = it; prefs.edit().putBoolean("family_mode", it).apply()
                }
                MeGroupDivider()
                MeSettingsToggle("Download in Background", "Keep downloads running in background", backgroundDownloads) {
                    backgroundDownloads = it; prefs.edit().putBoolean("background_download", it).apply()
                }
                MeGroupDivider()
                MeSettingsToggle("Auto-save Downloads", "Save completed videos to your device's file manager", autoSave) {
                    autoSave = it; prefs.edit().putBoolean("auto_save_downloads", it).apply()
                }
                MeGroupDivider()
                MeSettingsAction("Privacy Settings", "Manage privacy options") {
                    Toast.makeText(context, "Privacy settings are not available on TV yet.", Toast.LENGTH_SHORT).show()
                }
            }
            Spacer(Modifier.height(20.dp))
            MeSettingsHeader("More Info or Support")
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(MeCharcoal)) {
                MeSettingsAction("Check Updates", "Check the installed FLIXORA TV version") {
                    showVersionDialog = true
                }
                MeGroupDivider()
                MeSettingsAction("About Us", "About FLIXORA for Android TV") {
                    showAboutDialog = true
                }
                MeGroupDivider()
                MeSettingsAction("Privacy Policy", "Read the FLIXORA privacy policy") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://flixora-web-site.vercel.app/privacy-policy"))) }
                }
                MeGroupDivider()
                MeSettingsAction("User Agreement", "Read the FLIXORA terms and conditions") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://flixora-web-site.vercel.app/terms-and-conditions"))) }
                }
            }
        }
    }
}

@Composable
private fun MeSettingsHeader(title: String) {
    Text(title, Modifier.padding(top = 8.dp, bottom = 9.dp), color = MeGoldLight, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = TvMeRobotoSlab)
}

@Composable
private fun MeSettingsToggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 15.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = MeMuted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF161616), checkedTrackColor = MeGold,
                uncheckedThumbColor = Color.LightGray, uncheckedTrackColor = Color(0xFF555555)),
            modifier = Modifier.focusable())
    }
}

@Composable
private fun MeSettingsAction(title: String, subtitle: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().focusable().clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = MeMuted, fontSize = 11.sp)
        }
        Text("›", color = MeGoldLight, fontSize = 24.sp)
    }
}

@Composable
private fun MeGroupedActionRow(
    title: String,
    subtitle: String,
    icon: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = { Text("›", color = MeGoldLight, fontSize = 23.sp) }
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }
            .background(if (focused) Color.White.copy(alpha = .06f) else Color.Transparent)
            .clickable(onClick = onClick).focusable()
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MePremiumIcon(icon, Modifier.size(34.dp))
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = MeMuted, fontSize = 11.sp)
        }
        trailing()
    }
}

@Composable
private fun MePremiumIcon(kind: String, modifier: Modifier = Modifier) {
    Box(modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF3A3020)),
        contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(23.dp)) {
            val w = size.width
            val h = size.height
            val sw = w * .075f
            val stroke = Stroke(width = sw)
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(MeGoldLight, Offset(x1*w,y1*h), Offset(x2*w,y2*h), sw)
            when (kind) {
                "bookmark" -> {
                    val p = Path().apply { moveTo(w*.27f,h*.12f); lineTo(w*.73f,h*.12f); lineTo(w*.73f,h*.88f); lineTo(w*.5f,h*.70f); lineTo(w*.27f,h*.88f); close() }
                    drawPath(p, MeGoldLight, style = stroke)
                }
                "settings" -> {
                    drawCircle(MeGoldLight, radius=w*.24f, center=Offset(w*.5f,h*.5f), style=stroke)
                    drawCircle(MeGoldLight, radius=w*.07f, center=Offset(w*.5f,h*.5f))
                    for (a in 0 until 8) {
                        val angle = a * (Math.PI / 4.0)
                        line((.5 + .31*kotlin.math.cos(angle)).toFloat(),(.5 + .31*kotlin.math.sin(angle)).toFloat(),
                            (.5 + .43*kotlin.math.cos(angle)).toFloat(),(.5 + .43*kotlin.math.sin(angle)).toFloat())
                    }
                }
                "book" -> {
                    line(.5f,.2f,.5f,.84f); line(.5f,.25f,.22f,.16f); line(.22f,.16f,.22f,.78f); line(.22f,.78f,.5f,.86f)
                    line(.5f,.25f,.78f,.16f); line(.78f,.16f,.78f,.78f); line(.78f,.78f,.5f,.86f)
                    line(.3f,.35f,.43f,.39f); line(.3f,.49f,.43f,.53f); line(.57f,.39f,.7f,.35f); line(.57f,.53f,.7f,.49f)
                }
                "message" -> {
                    val p = Path().apply { moveTo(w*.16f,h*.2f); lineTo(w*.84f,h*.2f); lineTo(w*.84f,h*.68f); lineTo(w*.48f,h*.68f); lineTo(w*.28f,h*.86f); lineTo(w*.3f,h*.68f); lineTo(w*.16f,h*.68f); close() }
                    drawPath(p, MeGoldLight, style=stroke); line(.25f,.36f,.75f,.36f); line(.25f,.5f,.62f,.5f)
                }
            }
        }
    }
}

@Composable
private fun MeLogoutButton(onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(8.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF8A6422), Color(0xFFFFE7A0), Color(0xFFD6AD45))))
            .clickable(onClick = onClick).focusable()
            .padding(horizontal = 15.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text("LOGOUT", color = Color(0xFF17120A), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .5.sp)
    }
}

@Composable
private fun MeGroupDivider() {
    Box(Modifier.fillMaxWidth().padding(start = 48.dp, end = 14.dp).height(1.dp).background(Color(0xFF484848)))
}

@Composable
private fun MeEmptyPanel(message: String) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).clip(RoundedCornerShape(12.dp))
        .background(MeCharcoal).padding(18.dp), contentAlignment = Alignment.Center) {
        Text(message, color = MeMuted, fontSize = 12.sp)
    }
}

@Composable
private fun MeTextAction(text: String, onClick: () -> Unit, large: Boolean = false) {
    var focused by remember { mutableStateOf(false) }
    Text(text, modifier = Modifier.onFocusChanged { focused = it.isFocused }
        .background(if (focused) Color.White.copy(alpha = .08f) else Color.Transparent, RoundedCornerShape(6.dp))
        .clickable(onClick = onClick).focusable().padding(horizontal = 9.dp, vertical = 6.dp),
        color = MeGoldLight, fontSize = if (large) 26.sp else 12.sp, fontWeight = FontWeight.Bold)
}
