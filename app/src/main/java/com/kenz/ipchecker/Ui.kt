package com.kenz.ipchecker

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Cyan = Color(0xFF00E5FF)
private val Blue = Color(0xFF2979FF)
private val BgTop = Color(0xFF020409)
private val BgBottom = Color(0xFF07122A)
private val Dim = Color(0xFF8FA3BF)

@Composable
fun KenzApp(music: MusicController, onExport: (String, String) -> Unit) {
    var showSplash by remember { mutableStateOf(true) }
    MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, background = BgTop, surface = BgTop)) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BgTop, BgBottom)))) {
            Crossfade(targetState = showSplash, animationSpec = tween(700), label = "page") { splash ->
                if (splash) SplashScreen { showSplash = false; music.onDashboardShown() }
                else Dashboard(music, onExport)
            }
        }
    }
}

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "splash")
    val rot by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "rot")
    val pulse by inf.animateFloat(0.45f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse")
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(2600, easing = LinearEasing))
        delay(250)
        onDone()
    }
    Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 6.dp.toPx()
                drawArc(Cyan, rot, 110f, false, Offset(w, w), Size(size.width - 2 * w, size.height - 2 * w), style = Stroke(w, cap = StrokeCap.Round))
                val i = 26.dp.toPx()
                drawArc(Blue, -rot * 1.6f, 80f, false, Offset(i, i), Size(size.width - 2 * i, size.height - 2 * i), style = Stroke(w, cap = StrokeCap.Round))
            }
            Text("K", fontSize = 72.sp, fontWeight = FontWeight.Black, color = Cyan.copy(alpha = pulse),
                style = TextStyle(shadow = Shadow(Cyan, blurRadius = 36f)))
        }
        Spacer(Modifier.height(28.dp))
        Text("KENZ IP CHECKER", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = 4.sp,
            style = TextStyle(shadow = Shadow(Blue, blurRadius = 24f)))
        Text("CYBER INTELLIGENCE  •  V2", fontSize = 12.sp, color = Cyan, letterSpacing = 3.sp)
        Spacer(Modifier.height(36.dp))
        LinearProgressIndicator(progress = { progress.value }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
            color = Cyan, trackColor = Color(0x3300E5FF))
        Spacer(Modifier.height(10.dp))
        Text("INITIALIZING SECURE MODULES… ${(progress.value * 100).toInt()}%", fontSize = 11.sp, color = Dim, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun Glass(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0x2200E5FF), Color(0x112979FF))))
            .border(1.dp, Brush.linearGradient(listOf(Cyan.copy(alpha = 0.6f), Blue.copy(alpha = 0.2f))), shape)
            .padding(14.dp),
        content = content
    )
}

@Composable
private fun NeonButton(text: String, modifier: Modifier = Modifier, selected: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, enabled = enabled, modifier = modifier,
        border = BorderStroke(1.dp, if (enabled) Cyan else Dim),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) Cyan.copy(alpha = 0.22f) else Color.Transparent,
            contentColor = Cyan, disabledContentColor = Dim),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp)
    ) { Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
}

@Composable
private fun TableCard(title: String, rows: List<Pair<String, String>>) {
    Glass {
        Text(title, color = Cyan, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("LABEL", Modifier.weight(0.42f), color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("VALUE", Modifier.weight(0.58f), color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        rows.forEach { (k, v) ->
            HorizontalDivider(color = Color(0x2200E5FF))
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(k, Modifier.weight(0.42f), color = Dim, fontSize = 12.sp)
                Text(v, Modifier.weight(0.58f), color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun MusicPanel(music: MusicController) {
    Glass {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("BACKGROUND MUSIC", color = Cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 2.sp)
                val label = when (music.status) {
                    MusicController.Status.OFF -> "● OFF"
                    MusicController.Status.IDLE -> "● READY"
                    MusicController.Status.WAITING -> "● AUTO PLAY IN %d:%02d".format(music.countdown / 60, music.countdown % 60)
                    MusicController.Status.PLAYING -> "▶ PLAYING"
                    MusicController.Status.PAUSED -> "❚❚ PAUSED"
                }
                Text(label, color = if (music.status == MusicController.Status.PLAYING) Cyan else Dim, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }
            Text(if (music.enabled) "ON" else "OFF", color = Dim, fontSize = 12.sp)
            Spacer(Modifier.width(6.dp))
            Switch(checked = music.enabled, onCheckedChange = { music.toggle(it) },
                colors = SwitchDefaults.colors(checkedTrackColor = Cyan, checkedThumbColor = Color.Black))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeonButton("▶ PLAY", Modifier.weight(1f)) { music.play() }
            NeonButton("❚❚ PAUSE", Modifier.weight(1f)) { music.pause() }
            NeonButton("⟲ REPLAY", Modifier.weight(1f)) { music.replay() }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("VOL", color = Dim, fontSize = 11.sp)
            Slider(value = music.volume, onValueChange = { music.changeVolume(it) }, modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                colors = SliderDefaults.colors(thumbColor = Cyan, activeTrackColor = Cyan, inactiveTrackColor = Color(0x3300E5FF)))
            Text("${(music.volume * 100).toInt()}%", color = Dim, fontSize = 11.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Dashboard(music: MusicController, onExport: (String, String) -> Unit) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var data by remember { mutableStateOf<IpData?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableIntStateOf(0) }

    fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()

    fun check(detect: Boolean) {
        keyboard?.hide()
        error = null
        val q = query.trim()
        if (!detect) {
            if (q.isEmpty()) { error = "Masukkan alamat IP terlebih dahulu."; return }
            if (IpLookup.validate(q) == null) { error = "Format IP tidak valid: $q"; return }
        }
        loading = true
        scope.launch {
            try {
                val d = withContext(Dispatchers.IO) { if (detect) IpLookup.detectMine() else IpLookup.lookup(q) }
                data = d
                if (detect) query = d.ip
            } catch (e: Exception) {
                error = e.message ?: "Pemeriksaan gagal"
            } finally { loading = false }
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("KENZ IP CHECKER", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 3.sp,
                style = TextStyle(shadow = Shadow(Blue, blurRadius = 22f)))
            Text("ADVANCED IP LOOKUP + ASN DETECTOR  •  V2", fontSize = 10.sp, color = Cyan, letterSpacing = 1.sp)
        }
        item { MusicPanel(music) }
        item {
            Glass {
                OutlinedTextField(
                    value = query, onValueChange = { v -> query = v.filter { c -> !c.isWhitespace() } },
                    label = { Text("IP Address (IPv4 / IPv6)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { check(false) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Cyan, unfocusedBorderColor = Cyan.copy(alpha = 0.4f),
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        cursorColor = Cyan, focusedLabelColor = Cyan, unfocusedLabelColor = Dim)
                )
                error?.let { Text(it, color = Color(0xFFFF5252), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonButton("DETECT MY IP", Modifier.weight(1f), enabled = !loading) { check(true) }
                    NeonButton("CHECK IP", Modifier.weight(1f), selected = true, enabled = !loading) { check(false) }
                }
                if (loading) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = Cyan, trackColor = Color(0x3300E5FF))
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonButton("IP INFO", Modifier.weight(1f), selected = tab == 0) { tab = 0 }
                NeonButton("ASN DETECTOR", Modifier.weight(1f), selected = tab == 1) { tab = 1 }
            }
        }
        data?.let { d ->
            if (tab == 0) {
                d.sections().forEach { (title, rows) -> item { TableCard(title, rows) } }
            } else {
                item { TableCard("ASN DETECTOR", d.asnRows()) }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonButton("COPY IP", Modifier.weight(1f)) { clipboard.setText(AnnotatedString(d.ip)); toast("IP disalin") }
                        NeonButton("COPY ALL", Modifier.weight(1f)) { clipboard.setText(AnnotatedString(d.toReport())); toast("Hasil disalin") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonButton("SHARE RESULT", Modifier.weight(1f)) {
                            val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, d.toReport()) }
                            ctx.startActivity(Intent.createChooser(i, "Share hasil"))
                        }
                        NeonButton("EXPORT TXT", Modifier.weight(1f)) { onExport("kenz_ip_${d.ip.replace(':', '_')}.txt", d.toReport()) }
                    }
                    NeonButton("CHECK AGAIN", Modifier.fillMaxWidth(), selected = true, enabled = !loading) { query = d.ip; check(false) }
                }
            }
        }
        item {
            Text("Data dari API publik (ip-api.com, ipwho.is, ipapi.co, RIPEstat). Lokasi IP hanyalah perkiraan, bukan alamat rumah, dan akurasi tidak dijamin.",
                color = Dim, fontSize = 10.sp)
        }
    }
}
