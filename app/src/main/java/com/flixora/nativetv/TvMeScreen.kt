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
    accountName: String,
    accountEmail: String,
    accountId: String,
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
    var avatarFocused by remember { mutableStateOf(false) }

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
            text = { Text("Your FLIXORA account will be disconnected from this TV. Your local downloads and watch history will remain on this device.", color = MeMuted) },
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
                        Modifier.size(84.dp).clip(CircleShape)
                            .background(if (avatarFocused) MeGold.copy(alpha = .24f) else Color(0xFF393126))
                            .border(if (avatarFocused) 3.dp else 1.dp, if (avatarFocused) MeGoldLight else Color.White.copy(alpha = .35f), CircleShape)
                            .onFocusChanged { avatarFocused = it.isFocused }
                            .clickable(onClick = onAvatarClick).focusable(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profileImageUri.isNullOrBlank()) {
                            AsyncImage(profileImageUri, "Profile avatar", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Text("👤", fontSize = 42.sp)
                        }
                    }
                    Spacer(Modifier.width(18.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(accountName.ifBlank { "FLIXORA User" }, color = Color.White,
                            fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (accountEmail.isNotBlank()) Text(accountEmail, color = Color.White.copy(alpha = .82f),
                            fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (accountId.isNotBlank()) Text("Account ID: $accountId", color = Color.White.copy(alpha = .68f),
                            fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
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
                        var cardFocused by remember { mutableStateOf(false) }
                        Column(
                            Modifier.width(112.dp).clip(RoundedCornerShape(11.dp))
                                .background(if (cardFocused) MeGold.copy(alpha = .16f) else Color.Transparent)
                                .border(if (cardFocused) 2.dp else 1.dp, if (cardFocused) MeGoldLight else Color.Transparent, RoundedCornerShape(11.dp))
                                .onFocusChanged { cardFocused = it.isFocused }
                                .clickable { onOpenItem(record.item) }.focusable()
                                .padding(4.dp)
                        ) {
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
                    var rowFocused by remember { mutableStateOf(false) }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (rowFocused) MeGold.copy(alpha = .17f) else Color(0xFF141414))
                            .border(if (rowFocused) 2.dp else 1.dp, if (rowFocused) MeGoldLight else Color.White.copy(alpha = .06f), RoundedCornerShape(10.dp))
                            .onFocusChanged { rowFocused = it.isFocused }
                            .clickable { onOpenItem(record.item) }.focusable()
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
    var detailPage by remember { mutableStateOf<String?>(null) }
    var showVersionDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = detailPage != null) { detailPage = null }

    if (showVersionDialog) {
        AlertDialog(
            onDismissRequest = { showVersionDialog = false },
            containerColor = Color(0xFF17130C),
            title = { Text("FLIXORA TV Version", color = MeGoldLight, fontWeight = FontWeight.Bold, fontFamily = TvMeRobotoSlab) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("FLIXORA for Android TV", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Version: ${BuildConfig.VERSION_NAME}", color = MeGoldLight)
                    Text("Build: ${BuildConfig.VERSION_CODE}", color = MeMuted)
                    Text("Platform: Android TV / Google TV", color = MeMuted)
                    Text("This is the version currently installed on this TV device. Check the official FLIXORA website for release announcements.", color = MeMuted)
                }
            },
            confirmButton = { TextButton(onClick = { showVersionDialog = false }) { Text("DONE", color = MeGoldLight) } },
            dismissButton = {
                TextButton(onClick = {
                    showVersionDialog = false
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://flixora-web-site.vercel.app/#apps"))) }
                }) { Text("OFFICIAL WEBSITE", color = MeGoldLight) }
            }
        )
    }

    Column(Modifier.fillMaxSize().background(MeBackground)) {
        Row(Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            MeTextAction("‹", { if (detailPage != null) detailPage = null else onBack() }, large = true)
            Spacer(Modifier.weight(1f))
            Text(detailPage ?: "Settings", color = MeGoldLight, fontSize = 21.sp, fontWeight = FontWeight.Bold, fontFamily = TvMeRobotoSlab)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(34.dp))
        }

        if (detailPage == null) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 8.dp)) {
                MeSettingsHeader("Your App and Preferences")
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(MeCharcoal)) {
                    MeSettingsToggle("Notifications", "Receive FLIXORA TV notifications", notifications) {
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
                    MeSettingsToggle("Family Mode", "Enable family-friendly experience on this TV", familyMode) {
                        familyMode = it; prefs.edit().putBoolean("family_mode", it).apply()
                    }
                    MeGroupDivider()
                    MeSettingsToggle("Download in Background", "Keep TV downloads running in background", backgroundDownloads) {
                        backgroundDownloads = it; prefs.edit().putBoolean("background_download", it).apply()
                    }
                    MeGroupDivider()
                    MeSettingsToggle("Auto-save Downloads", "Save completed videos to this TV's file manager", autoSave) {
                        autoSave = it; prefs.edit().putBoolean("auto_save_downloads", it).apply()
                    }
                    MeGroupDivider()
                    MeSettingsAction("Privacy Settings", "Manage privacy and local TV data information") { detailPage = "Privacy Settings" }
                }
                Spacer(Modifier.height(20.dp))
                MeSettingsHeader("More Info or Support")
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(MeCharcoal)) {
                    MeSettingsAction("Check Updates", "Check the installed FLIXORA TV version") { showVersionDialog = true }
                    MeGroupDivider()
                    MeSettingsAction("About Us", "About FLIXORA for Android TV") { detailPage = "About Us" }
                    MeGroupDivider()
                    MeSettingsAction("Privacy Policy", "Read the FLIXORA TV privacy policy") { detailPage = "Privacy Policy" }
                    MeGroupDivider()
                    MeSettingsAction("User Agreement", "Read the FLIXORA TV user agreement") { detailPage = "User Agreement" }
                }
                Spacer(Modifier.height(24.dp))
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 12.dp)) {
                when (detailPage) {
                    "About Us" -> TvAboutUsContent()
                    "Privacy Policy" -> TvPrivacyPolicyContent()
                    "User Agreement" -> TvUserAgreementContent()
                    "Privacy Settings" -> TvPrivacySettingsContent(
                        onOpenPrivacy = { detailPage = "Privacy Policy" },
                        onOpenAgreement = { detailPage = "User Agreement" },
                        onContact = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:flixora.verify@gmail.com"))) }
                        }
                    )
                }
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

@Composable
private fun TvAboutUsContent() {
    Text("Your World of Entertainment", color = MeGoldLight, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 29.sp, fontFamily = TvMeRobotoSlab)
    Spacer(Modifier.height(7.dp))
    Text("Discover FLIXORA, built for your Android TV and Google TV experience.", color = MeMuted, fontSize = 13.sp, lineHeight = 19.sp)
    Spacer(Modifier.height(22.dp))
    TvLegalSectionHeader("ABOUT FLIXORA TV")
    TvLegalBody("Welcome to FLIXORA for Android TV — an entertainment app designed for the big screen. FLIXORA brings movie, series, anime and other entertainment discovery together with a clean TV interface, remote-friendly navigation and a convenient viewing experience.")
    Spacer(Modifier.height(20.dp))
    TvLegalSectionHeader("WHAT FLIXORA TV OFFERS")
    listOf(
        "Explore Movies and Series" to "Browse available movies, web series, dramas, anime and other entertainment categories on your television.",
        "Detailed Content Information" to "View posters, backdrops, ratings, release information, descriptions and other available title details.",
        "TV-Friendly Navigation" to "Navigate the app using your television remote with a layout designed for the big screen.",
        "Saved Titles" to "Keep movies and series in your Saved list so you can find them again easily.",
        "Downloads and Offline Viewing" to "Manage supported downloads and play completed videos from this TV when available.",
        "Watch History" to "Keep track of playback progress and resume supported titles from where you left off.",
        "Continuous Improvements" to "FLIXORA TV is updated with improvements to stability, playback, compatibility and the overall viewing experience."
    ).forEachIndexed { index, item -> TvLegalNumberedItem(index + 1, item.first, item.second) }
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("OUR MISSION")
    TvLegalBody("Our mission is to make entertainment discovery and viewing simple, accessible and enjoyable on supported Android TV devices.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("OUR VISION")
    TvLegalBody("Our vision is to build a reliable, user-focused entertainment experience across supported screens, with simplicity, innovation and quality at its heart.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("TV APP INFORMATION")
    TvLegalInfoRow("Application Name", "FLIXORA TV")
    TvLegalInfoRow("Version", BuildConfig.VERSION_NAME)
    TvLegalInfoRow("Build Code", BuildConfig.VERSION_CODE.toString())
    TvLegalInfoRow("Platform", "Android TV / Google TV")
    TvLegalInfoRow("Application Type", "Entertainment for TV")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("DEVELOPER INFORMATION")
    TvLegalBody("Developed and maintained by")
    Spacer(Modifier.height(7.dp))
    Text("MD : SHOHANUR ISLAM SHRABON", color = MeGoldLight, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
    Spacer(Modifier.height(7.dp))
    TvLegalBody("Founder and Developer of FLIXORA")
    Spacer(Modifier.height(18.dp))
    TvLegalBody("Thank you for choosing FLIXORA TV. Your support motivates us to keep improving the big-screen entertainment experience.")
    Spacer(Modifier.height(16.dp))
    Text("FLIXORA TV", color = MeGoldLight, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    Text("Entertainment Beyond Boundaries.", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    Text("© FLIXORA. All Rights Reserved.", color = MeMuted, fontSize = 11.sp)
}

@Composable
private fun TvPrivacyPolicyContent() {
    TvLegalPageTitle("FLIXORA TV – Privacy Policy")
    TvLegalBody("Welcome to FLIXORA TV. Your privacy is important to us. This Privacy Policy explains how information may be handled when you use the FLIXORA Android TV application and its supported services. By using FLIXORA TV, you agree to the practices described here.")
    Spacer(Modifier.height(20.dp))
    TvLegalSectionHeader("1. INFORMATION WE HANDLE")
    TvLegalBody("Depending on the features you use, FLIXORA TV may store or process the following information:")
    TvLegalBullet("Profile information", "The profile image you select is referenced locally on your TV so it can appear in the app.")
    TvLegalBullet("Watch history", "Playback progress, duration and title details may be stored on the TV to support Resume Watching and Watch History.")
    TvLegalBullet("Saved titles", "Your Saved list is used to keep track of movies and series you choose to save.")
    TvLegalBullet("Download information", "Download tasks, progress and local file paths are used to manage downloads and offline playback.")
    TvLegalBullet("Device and diagnostic information", "Basic technical information may be processed by Android, hosting infrastructure or third-party services to provide playback, compatibility and troubleshooting.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("2. HOW INFORMATION IS USED")
    listOf("To operate the FLIXORA TV application and its features.", "To remember playback progress and saved titles on this device.", "To manage downloads and supported offline playback.", "To maintain app stability, troubleshoot issues and improve performance.", "To communicate important service or support information when necessary.").forEach { TvLegalBullet(it) }
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("3. PROFILE AND DEVICE STORAGE")
    TvLegalBody("Profile image references, watch history and certain preferences may be stored locally on your TV. Removing app data or uninstalling the app may remove locally stored information. Downloaded media files may be stored separately in the device storage and are managed through the TV download manager or file manager.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("4. DOWNLOADS AND FILE ACCESS")
    TvLegalBody("FLIXORA TV uses Android storage and file access features as needed to save and play supported downloads. Access is limited to app functionality. FLIXORA does not claim ownership of files stored on your personal device. Availability of downloads depends on the source and applicable rights.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("5. PERMISSIONS")
    TvLegalBody("FLIXORA TV aims to use only permissions required for its features, such as internet access, network status and supported download or notification functions. Permission availability and prompts may vary by Android TV version and device manufacturer.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("6. THIRD-PARTY SERVICES AND CONTENT")
    TvLegalBody("The app may access third-party content sources, hosting services or external platforms. Those services may process information under their own privacy policies and terms. FLIXORA does not control the independent privacy practices or availability of external services.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("7. DATA SECURITY")
    TvLegalBody("We take reasonable steps to protect information used by the app. However, no internet transmission or electronic storage system can be guaranteed to be completely secure.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("8. DATA RETENTION AND DELETION")
    TvLegalBody("Locally stored preferences and watch history remain on the TV until cleared by the app, app data is removed or the application is uninstalled. Downloaded files may remain in device storage until removed through the download manager or file manager. For privacy questions or requests, contact the FLIXORA support team.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("9. CHILDREN'S PRIVACY")
    TvLegalBody("FLIXORA TV is not intended to knowingly collect personal information from children without appropriate authorization. Parents or guardians who have privacy concerns may contact the support team.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("10. CHANGES TO THIS POLICY")
    TvLegalBody("This Privacy Policy may be updated when the TV application, its features or applicable requirements change. Updated information will be published through the app or the official FLIXORA website.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("11. CONTACT US")
    TvLegalInfoRow("App Name", "FLIXORA TV")
    TvLegalInfoRow("Platform", "Android TV / Google TV")
    TvLegalInfoRow("Support Email", "flixora.verify@gmail.com")
    TvLegalInfoRow("Official Website", "flixora-web-site.vercel.app")
    Spacer(Modifier.height(18.dp))
    TvLegalBody("Thank you for choosing FLIXORA TV. Your privacy matters to us.")
    Text("Team FLIXORA", color = MeGoldLight, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
private fun TvUserAgreementContent() {
    TvLegalPageTitle("FLIXORA TV – USER AGREEMENT")
    Text("Terms and Conditions", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(5.dp))
    Text("Last Updated: December 9, 2026", color = MeMuted, fontSize = 11.sp)
    Spacer(Modifier.height(18.dp))
    TvLegalBody("Welcome to FLIXORA TV. These Terms and Conditions govern your access to and use of the FLIXORA Android TV application and related services. By installing, accessing or using FLIXORA TV, you acknowledge that you have read and agree to these terms. If you do not agree, please discontinue using the application.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("1. ABOUT FLIXORA TV")
    TvLegalBody("FLIXORA TV is an entertainment application designed for supported Android TV and Google TV devices. It provides discovery, playback and related features for movies, series, anime and other available entertainment content.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("2. ACCEPTANCE AND ELIGIBILITY")
    listOf("Use the application responsibly and lawfully.", "Follow applicable laws and regulations.", "Respect intellectual property rights and content restrictions.", "Avoid activities that may negatively affect the application, its services or other users.", "Comply with these Terms and Conditions.").forEach { TvLegalBullet(it) }
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("3. APPLICATION USAGE")
    TvLegalBody("FLIXORA TV is provided for personal entertainment use on supported television devices. You must not reverse engineer, modify, exploit, redistribute unauthorized copies or attempt to disrupt, damage or interfere with the application or its services.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("4. CONTENT AND COPYRIGHT")
    TvLegalBody("FLIXORA respects the intellectual property rights of content creators, production companies and copyright holders. Trademarks, logos and third-party materials remain the property of their respective owners. Content availability may depend on external sources and services. Users are responsible for respecting applicable rights and usage restrictions.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("5. PLAYBACK AND DOWNLOADS")
    TvLegalBody("Playback and download availability may vary by title, source, region, network and device. Users are responsible for ensuring that their use of streamed or downloaded content complies with applicable copyright laws and licensing restrictions. Unauthorized copying, redistribution or commercial exploitation of copyrighted content is prohibited.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("6. THIRD-PARTY SERVICES")
    TvLegalBody("FLIXORA TV may connect to third-party sources, services or websites. FLIXORA is not responsible for the availability, accuracy, policies or practices of external services. Use of third-party services may be subject to their own terms and policies.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("7. APPLICATION UPDATES")
    TvLegalBody("Updates may be released to improve compatibility, performance, playback, security, stability and features. We may modify, add, suspend or discontinue features when necessary. Users are encouraged to use the latest available FLIXORA TV version.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("8. SERVICE AVAILABILITY")
    TvLegalBody("We aim to provide a smooth and reliable experience, but uninterrupted service cannot be guaranteed. Interruptions may occur due to maintenance, technical issues, internet connectivity, device limitations or third-party service availability.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("9. USER RESPONSIBILITIES")
    listOf("Use FLIXORA TV in accordance with applicable laws.", "Keep your TV device and local files secure.", "Avoid unauthorized distribution or commercial use of content.", "Do not attempt to compromise application security.", "Respect the rights of content owners and other users.").forEach { TvLegalBullet(it) }
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("10. DISCLAIMER AND LIMITATION")
    TvLegalBody("FLIXORA TV is provided on an “AS IS” and “AS AVAILABLE” basis. To the extent permitted by applicable law, FLIXORA and its team are not liable for indirect loss, interruptions, third-party services, network failures or misuse of the application. Nothing in these terms excludes liability that cannot legally be excluded.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("11. SUSPENSION OR TERMINATION")
    TvLegalBody("We may restrict, suspend or terminate access to features or services where necessary if these terms are violated, the application is misused or required by applicable law.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("12. CHANGES TO THIS AGREEMENT")
    TvLegalBody("These terms may be updated to reflect changes in FLIXORA TV or applicable requirements. Updated terms may be published through the application or official FLIXORA website. Continued use after an update becomes effective indicates acceptance to the extent permitted by law.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("13. CONTACT INFORMATION")
    TvLegalInfoRow("Application Name", "FLIXORA TV")
    TvLegalInfoRow("Platform", "Android TV / Google TV")
    TvLegalInfoRow("Official Email", "flixora.verify@gmail.com")
    TvLegalInfoRow("Official Website", "flixora-web-site.vercel.app")
    Spacer(Modifier.height(18.dp))
    TvLegalBody("Thank you for choosing FLIXORA TV. We value your feedback and will make reasonable efforts to respond to support inquiries.")
    Text("Team FLIXORA", color = MeGoldLight, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
private fun TvPrivacySettingsContent(
    onOpenPrivacy: () -> Unit,
    onOpenAgreement: () -> Unit,
    onContact: () -> Unit
) {
    TvLegalPageTitle("Privacy Settings")
    TvLegalBody("Manage privacy information related to FLIXORA TV on this device. FLIXORA TV does not provide a remote account privacy dashboard or TV sign-in option.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("LOCAL TV DATA")
    TvLegalBullet("Profile image", "The selected avatar is stored as a local image reference on this TV.")
    TvLegalBullet("Watch history", "Playback progress and title details are stored locally to support resume playback.")
    TvLegalBullet("Saved titles and preferences", "Your list and app preferences are retained on this device.")
    TvLegalBullet("Downloaded files", "Completed downloads are stored in TV device storage and can be managed from Downloads or the TV file manager.")
    Spacer(Modifier.height(18.dp))
    TvLegalSectionHeader("POLICY AND SUPPORT")
    MeSettingsAction("Privacy Policy", "Read how FLIXORA TV handles information", onOpenPrivacy)
    MeGroupDivider()
    MeSettingsAction("User Agreement", "Read the FLIXORA TV terms", onOpenAgreement)
    MeGroupDivider()
    MeSettingsAction("Contact Support", "flixora.verify@gmail.com", onContact)
}

@Composable
private fun TvLegalPageTitle(title: String) {
    Text(title, color = MeGoldLight, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 29.sp, fontFamily = TvMeRobotoSlab)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun TvLegalSectionHeader(title: String) {
    Text(title, color = MeGoldLight, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, fontFamily = TvMeRobotoSlab)
    Spacer(Modifier.height(9.dp))
}

@Composable
private fun TvLegalBody(text: String) {
    Text(text, color = Color(0xFFCCCCCC), fontSize = 13.sp, lineHeight = 20.sp)
}

@Composable
private fun TvLegalBullet(title: String, description: String? = null) {
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.Top) {
        Text("•", color = MeGoldLight, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            if (description != null) {
                Spacer(Modifier.height(3.dp))
                TvLegalBody(description)
            }
        }
    }
}

@Composable
private fun TvLegalNumberedItem(number: Int, title: String, description: String) {
    Row(Modifier.fillMaxWidth().padding(bottom = 11.dp), verticalAlignment = Alignment.Top) {
        Text("$number.", color = MeGoldLight, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            TvLegalBody(description)
        }
    }
}

@Composable
private fun TvLegalInfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = MeMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MeSettingsHeader(title: String) {
    Text(title, Modifier.padding(top = 8.dp, bottom = 9.dp), color = MeGoldLight, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = TvMeRobotoSlab)
}

@Composable
private fun MeSettingsToggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Row(Modifier.fillMaxWidth().clip(shape)
        .background(if (focused) MeGold.copy(alpha = .17f) else Color.Transparent)
        .border(if (focused) 2.dp else 1.dp, if (focused) MeGoldLight else Color.Transparent, shape)
        .onFocusChanged { focused = it.isFocused }
        .clickable { onChange(!checked) }.focusable()
        .padding(horizontal = 15.dp, vertical = 11.dp),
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
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Row(Modifier.fillMaxWidth().clip(shape)
        .background(if (focused) MeGold.copy(alpha = .18f) else Color.Transparent)
        .border(if (focused) 2.dp else 1.dp, if (focused) MeGoldLight else Color.Transparent, shape)
        .onFocusChanged { focused = it.isFocused }
        .clickable(onClick = onClick).focusable().padding(horizontal = 15.dp, vertical = 13.dp),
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
    val shape = RoundedCornerShape(11.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (focused) MeGold.copy(alpha = .18f) else Color.Transparent)
            .border(if (focused) 2.dp else 1.dp, if (focused) MeGoldLight else Color.Transparent, shape)
            .onFocusChanged { focused = it.isFocused }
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
    Text(text, modifier = Modifier.clip(RoundedCornerShape(7.dp))
        .background(if (focused) MeGold.copy(alpha = .20f) else Color.Transparent)
        .border(if (focused) 2.dp else 1.dp, if (focused) MeGoldLight else Color.Transparent, RoundedCornerShape(7.dp))
        .onFocusChanged { focused = it.isFocused }
        .clickable(onClick = onClick).focusable().padding(horizontal = 9.dp, vertical = 6.dp),
        color = MeGoldLight, fontSize = if (large) 26.sp else 12.sp, fontWeight = FontWeight.Bold)
}
