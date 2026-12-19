package com.pico.spatialui.sample.pages

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.windows.TabBar
import com.pico.spatial.ui.platform.ViewPoint
import com.pico.spatialui.sample.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

@Composable
fun HomePage(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(ctx) {
        val engine = TextToSpeech(ctx) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale.US }
        tts = engine
        onDispose { engine.stop(); engine.shutdown() }
    }

    var tab by remember { mutableIntStateOf(0) }
    var key by remember { mutableStateOf("") }
    var q by remember { mutableStateOf("") }
    var ans by remember { mutableStateOf("Context-Aware Gemini 3.5 Tutor Ready! Paste your API Key, add your own study notes on the right, and ask AI to quiz or summarize directly from your notes!") }
    var busy by remember { mutableStateOf(false) }
    var sec by remember { mutableIntStateOf(1500) }
    var run by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val notes = remember { mutableStateListOf("Spatial computing blends 3D virtual objects with the real world.", "Pomodoro technique uses 25-minute deep focus intervals.") }
    val cards = remember { mutableStateListOf("What is Spatial Computing?" to "Blending 3D content into physical reality.", "Why Context-Aware AI?" to "Answers strictly from your own study notes.", "How does Voice TTS help?" to "Hands-free audio learning inside VR.") }
    val flipped = remember { mutableStateMapOf<Int, Boolean>() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(run) { while (run && sec > 0) { delay(1000L); sec-- }; if (sec == 0) run = false }

    suspend fun callGemini(prompt: String): String = withContext(Dispatchers.IO) {
        try {
            val h = "generativelanguage" + ".googleapis.com"
            val u = URL("https://$h/v1beta/models/gemini-3.5-flash-lite:generateContent?key=$key")
            val c = (u.openConnection() as HttpURLConnection).apply { requestMethod = "POST"; setRequestProperty("Content-Type", "application/json"); doOutput = true }
            val b = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            OutputStreamWriter(c.outputStream).use { it.write(b.toString()) }
            val t = (if (c.responseCode in 200..299) c.inputStream else c.errorStream).bufferedReader().use { it.readText() }
            if (c.responseCode in 200..299) JSONObject(t).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
            else "API Error (${c.responseCode})"
        } catch (e: Exception) { "Error: ${e.message}" }
    }

    fun ask(p: String) {
        if (key.isBlank()) { ans = "[Demo Mode] Paste Gemini API Key above to unlock Context-Aware AI & 3D Flashcards!"; return }
        busy = true; ans = "Analyzing with Gemini 3.5 Flash Lite..."
        scope.launch { ans = callGemini(p); busy = false }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("PICO Spatial AI Study & Focus Hub", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text(if (key.isNotBlank()) "● Gemini 3.5 Context-Aware AI + Voice Live" else "● Demo Mode (Paste Gemini Key)", fontSize = 12.sp, color = if (key.isNotBlank()) Color(0xFF4CAF50) else Color(0xFFFFC107))
                }
                Box(modifier = Modifier.width(250.dp).background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)).padding(10.dp)) {
                    if (key.isEmpty()) Text("Paste Gemini API Key...", fontSize = 13.sp, color = Color(0x99FFFFFF))
                    BasicTextField(value = key, onValueChange = { key = it.trim() }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 13.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
                }
            }
            if (tab == 0) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(modifier = Modifier.weight(1.4f).fillMaxHeight().background(Color(0x22FFFFFF), RoundedCornerShape(20.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Context-Aware AI Tutor", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.background(Color(0xFF2E7D32), RoundedCornerShape(8.dp)).clickable { tts?.speak(ans, TextToSpeech.QUEUE_FLUSH, null, "tts") }.padding(horizontal = 10.dp, vertical = 6.dp)) { Text("Listen", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                                Box(modifier = Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(8.dp)).clickable { tts?.stop() }.padding(horizontal = 8.dp, vertical = 6.dp)) { Text("Stop", fontSize = 12.sp) }
                                Box(modifier = Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(8.dp)).clickable { if (ans.isNotBlank()) notes.add(0, ans.take(70) + "...") }.padding(horizontal = 8.dp, vertical = 6.dp)) { Text("Pin", fontSize = 12.sp) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.background(Color(0xFF6A1B9A), RoundedCornerShape(8.dp)).clickable {
                                if (!busy) ask("Based ONLY on these student notes:\n${notes.joinToString("\n")}\nCreate a 3-point summary and 2 exam questions.")
                            }.padding(horizontal = 10.dp, vertical = 7.dp)) { Text("Ask From My Notes", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            Box(modifier = Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(8.dp)).clickable {
                                if (!busy && q.isNotBlank()) ask("Create a 5-day structured study plan for: $q")
                            }.padding(horizontal = 10.dp, vertical = 7.dp)) { Text("5-Day Plan", fontSize = 12.sp) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.weight(1f).background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)).padding(10.dp)) {
                                if (q.isEmpty()) Text("Ask topic or question...", fontSize = 13.sp, color = Color(0x99FFFFFF))
                                BasicTextField(value = q, onValueChange = { q = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 13.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
                            }
                            Box(modifier = Modifier.background(Color(0xFF1976D2), RoundedCornerShape(10.dp)).clickable { if (!busy && q.isNotBlank()) ask("Explain concisely for VR student: $q") }.padding(10.dp)) { Text("Ask AI", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0x33000000), RoundedCornerShape(12.dp)).padding(12.dp).verticalScroll(rememberScrollState())) { Text(ans, fontSize = 14.sp) }
                    }
                    Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(0.85f).fillMaxWidth().background(Color(0x22FFFFFF), RoundedCornerShape(20.dp)).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text("Focus Timer", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(String.format("%02d:%02d", sec / 60, sec % 60), fontSize = 36.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {

Box(modifier = Modifier.background(Color(0xFF1976D2), RoundedCornerShape(8.dp)).clickable { run = !run }.padding(horizontal = 12.dp, vertical = 6.dp)) { Text(if (run) "Pause" else "Start", fontSize = 12.sp) }
Box(modifier = Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(8.dp)).clickable { run = false; sec = 1500 }.padding(horizontal = 12.dp, vertical = 6.dp)) { Text("Reset", fontSize = 12.sp) }
}
}
Column(modifier = Modifier.weight(1.15f).fillMaxWidth().background(Color(0x22FFFFFF), RoundedCornerShape(20.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
Text("My Study Notes (AI Context)", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
Box(modifier = Modifier.weight(1f).background(Color(0x33FFFFFF), RoundedCornerShape(8.dp)).padding(8.dp)) {
if (note.isEmpty()) Text("Add note for AI...", fontSize = 12.sp, color = Color(0x99FFFFFF))
BasicTextField(value = note, onValueChange = { note = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 12.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
}
Box(modifier = Modifier.background(Color(0xFF1976D2), RoundedCornerShape(8.dp)).clickable { if (note.isNotBlank()) { notes.add(0, note); note = "" } }.padding(8.dp)) { Text("Save", fontSize = 12.sp) }
}
notes.take(4).forEach { n -> Text("• $n", fontSize = 12.sp) }
}
}
}
} else {
Column(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0x22FFFFFF), RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
Text("3D Spatial AI Flashcards (Tap card to flip)", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
Box(modifier = Modifier.background(Color(0xFF6A1B9A), RoundedCornerShape(10.dp)).clickable {
if (!busy && key.isNotBlank()) {
busy = true
scope.launch {
val raw = callGemini("Generate 3 flashcards from these notes:\n${notes.joinToString("\n")}\nFormat strictly as Q: question | A: answer on separate lines.")
val parsed = raw.lines().mapNotNull { l -> if (l.contains("|")) l.split("|", limit = 2).let { p -> (p.getOrNull(0)?.replace("Q:", "")?.trim() ?: "") to (p.getOrNull(1)?.replace("A:", "")?.trim() ?: "") }.takeIf { it.first.isNotEmpty() && it.second.isNotEmpty() } else null }
if (parsed.isNotEmpty()) { cards.clear(); cards.addAll(parsed.take(3)); flipped.clear() }
busy = false
}
}
}.padding(horizontal = 14.dp, vertical = 8.dp)) { Text(if (busy) "Generating..." else "Generate Cards From Notes", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
}
Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
cards.forEachIndexed { i, (cq, ca) ->
val f = flipped[i] ?: false
Box(modifier = Modifier.weight(1f).fillMaxHeight().background(if (f) Color(0x442E7D32) else Color(0x441565C0), RoundedCornerShape(18.dp)).clickable { flipped[i] = !f }.padding(16.dp), contentAlignment = Alignment.Center) {
Column(horizontalAlignment = Alignment.CenterHorizontally) {
Text(if (f) "ANSWER" else "CARD ${i + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFBBDEFB))
Spacer(Modifier.height(10.dp))
Text(if (f) ca else cq, fontSize = 16.sp, textAlign = TextAlign.Center)
}
}
}
}
}
                }
            }
        }
                }
            }
        }
        TabBar(followViewpoints = setOf(ViewPoint.Front, ViewPoint.Left)) {
            listOf(Triple(R.drawable.feeds, "AI Workspace", 0), Triple(R.drawable.search, "3D Flashcards", 1)).forEach { (icon, label, i) ->
                Item(selected = (tab == i), onClick = { tab = i }, mainContent = { Icon(painterResource(icon), label) }, supportContent = { Text(label) })
            }
        }
    }
}
