package com.pico.spatialui.sample.pages
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
        val engine = TextToSpeech(ctx) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale.US
        }
        tts = engine
        onDispose { engine.stop(); engine.shutdown() }
    }
    var tab by remember { mutableStateOf(0) }
    var q by remember { mutableStateOf("") }
    var qIdx by remember { mutableStateOf(0) }
    var qFeedback by remember { mutableStateOf("Select an option!") }
    var quizTopic by remember { mutableStateOf("") }
    var aiQuizText by remember { mutableStateOf("") }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                if (tab == 1) quizTopic = spoken else q = spoken
            }
        }
    }
    fun startVoiceInput() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your topic or question...")
            }
            voiceLauncher.launch(intent)
        } catch (e: Exception) {
            qFeedback = "Voice input unavailable on this device"
        }
    }
    var key by remember { mutableStateOf("") }
    var ans by remember { mutableStateOf("Voice-Enabled Gemini AI Tutor Ready! Paste your free API Key above, ask any topic, generate a 5-Day Study Plan, or tap Listen to hear answers in VR.") }
    var busy by remember { mutableStateOf(false) }
    var sec by remember { mutableIntStateOf(1500) }
    var run by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val notes = remember { mutableStateListOf("Spatial Voice AI Tutor Active", "25m Deep Focus Session") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(run) { while (run && sec > 0) { delay(1000L); sec-- }; if (sec == 0) run = false }
    fun ask(p: String) {
        if (key.isBlank()) { ans = "[Demo Mode] $p:\nPaste your free Google Gemini API Key at the top right to unlock live AI responses & voice tutoring!"; return }
        busy = true; ans = "Thinking with Gemini 2.5 Flash..."
        scope.launch {
            ans = withContext(Dispatchers.IO) {
                try {
                    val h = "generativelanguage" + ".googleapis.com"
                    val u = URL("https://$h/v1beta/models/gemini-3.5-flash-lite:generateContent?key=$key")
                    val c = (u.openConnection() as HttpURLConnection).apply { requestMethod = "POST"; setRequestProperty("Content-Type", "application/json"); doOutput = true }
                    val b = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", p)))))
                    OutputStreamWriter(c.outputStream).use { it.write(b.toString()) }
                    val t = (if (c.responseCode in 200..299) c.inputStream else c.errorStream).bufferedReader().use { it.readText() }
                    if (c.responseCode in 200..299) JSONObject(t).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                    else "API Error (${c.responseCode})"
                } catch (e: Exception) { "Error: ${e.message}" }
            }
            busy = false
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("PICO Spatial AI Study & Focus Hub", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(if (key.isNotBlank()) "● Gemini 2.5 Flash + Voice TTS Active" else "● Demo Mode (Paste Gemini Key)", fontSize = 13.sp, color = if (key.isNotBlank()) Color(0xFF4CAF50) else Color(0xFFFFC107))
                }
                Box(modifier = Modifier.width(260.dp).background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)).padding(10.dp)) {
                    if (key.isEmpty()) Text("Paste Gemini API Key...", fontSize = 13.sp, color = Color(0x99FFFFFF))
                    BasicTextField(value = key, onValueChange = { key = it.trim() }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 13.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
                }
            }
            if (tab == 0) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1.4f).fillMaxHeight().background(Color(0x22FFFFFF), RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Voice AI Study Tutor", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.background(Color(0xFF2E7D32), RoundedCornerShape(8.dp)).clickable { tts?.speak(ans, TextToSpeech.QUEUE_FLUSH, null, "ai_tts") }.padding(horizontal = 10.dp, vertical = 6.dp)) { Text("Listen", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            Box(modifier = Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(8.dp)).clickable { tts?.stop() }.padding(horizontal = 10.dp, vertical = 6.dp)) { Text("Stop", fontSize = 12.sp) }
                            Box(modifier = Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(8.dp)).clickable { if (ans.isNotBlank()) notes.add(0, ans.take(65) + "...") }.padding(horizontal = 10.dp, vertical = 6.dp)) { Text("Pin Note", fontSize = 12.sp) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f).background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)).padding(10.dp)) {
                            if (q.isEmpty()) Text("Ask topic or course...", fontSize = 14.sp, color = Color(0x99FFFFFF))
                            BasicTextField(value = q, onValueChange = { q = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
                        }
                        Box(modifier = Modifier.background(Color(0xFFE65100), RoundedCornerShape(10.dp)).clickable { startVoiceInput() }.padding(10.dp)) { Text("🎤 Mic", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    Box(modifier = Modifier.background(Color(0xFF1976D2), RoundedCornerShape(10.dp)).clickable { if (!busy && q.isNotBlank()) ask("Explain concisely for a VR student: $q") }.padding(10.dp)) { Text("Ask From Notes", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                        Box(modifier = Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)).clickable { if (!busy && q.isNotBlank()) ask("Create a 5-day structured study plan for: $q") }.padding(10.dp)) { Text("5-Day Plan", fontSize = 13.sp) }
                        Box(modifier = Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)).clickable { if (!busy && q.isNotBlank()) ask("Create a 3-question MCQ quiz with answers about: $q") }.padding(10.dp)) { Text("Quiz", fontSize = 13.sp) }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0x33000000), RoundedCornerShape(12.dp)).padding(12.dp).verticalScroll(rememberScrollState())) { Text(ans, fontSize = 15.sp) }
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(modifier = Modifier.weight(0.9f).fillMaxWidth().background(Color(0x22FFFFFF), RoundedCornerShape(20.dp)).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text("Focus Timer", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(String.format("%02d:%02d", sec / 60, sec % 60), fontSize = 38.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.background(Color(0xFF1976D2), RoundedCornerShape(8.dp)).clickable { run = !run }.padding(horizontal = 14.dp, vertical = 8.dp)) { Text(if (run) "Pause" else "Start") }
                            Box(modifier = Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(8.dp)).clickable { run = false; sec = 1500 }.padding(horizontal = 14.dp, vertical = 8.dp)) { Text("Reset") }
                        }
                    }
                    Column(modifier = Modifier.weight(1.1f).fillMaxWidth().background(Color(0x22FFFFFF), RoundedCornerShape(20.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Spatial Notes", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
Box(modifier = Modifier.weight(1f).background(Color(0x33FFFFFF), RoundedCornerShape(8.dp)).padding(10.dp)) {
if (note.isEmpty()) Text("New note...", fontSize = 13.sp, color = Color(0x99FFFFFF))
BasicTextField(value = note, onValueChange = { note = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 13.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
}
Box(modifier = Modifier.background(Color(0xFF1976D2), RoundedCornerShape(8.dp)).clickable { if (note.isNotBlank()) { notes.add(0, note); note = "" } }.padding(10.dp)) { Text("Save") }
}
notes.take(4).forEach { n -> Text("• $n", fontSize = 13.sp) }
}
}
    if (tab == 1) {
        val quiz = listOf(
            Triple("1. Which SDK powers Spatial UI on PICO?", listOf("PICO Spatial UI Compose", "UIKit", "SwiftUI"), 0),
            Triple("2. What does TTS stand for?", listOf("Text-To-Speech", "Time-To-Study", "Tap-To-Save"), 0),
            Triple("3. Which model powers fast AI responses?", listOf("Gemini 1.0", "Gemini 2.5 Flash", "Gemini Nano"), 1)
        )
        val cur = quiz[qIdx % quiz.size]
        Column(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0x22FFFFFF), RoundedCornerShape(20.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("AI Spatial Quiz & Practice", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Enter or speak any topic to generate a live AI quiz!", fontSize = 12.sp, color = Color(0xCCFFFFFF))
                }
                Box(modifier = Modifier.background(Color(0xFF2E7D32), RoundedCornerShape(8.dp)).clickable { tts?.speak(cur.first, TextToSpeech.QUEUE_FLUSH, null, "quiz_tts") }.padding(horizontal = 12.dp, vertical = 6.dp)) { Text("Listen", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f).background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)).padding(10.dp)) {
                    if (quizTopic.isEmpty()) Text("Type or speak topic for AI Quiz...", fontSize = 13.sp, color = Color(0x99FFFFFF))
                    BasicTextField(value = quizTopic, onValueChange = { quizTopic = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
                }
                Box(modifier = Modifier.background(Color(0xFFE65100), RoundedCornerShape(10.dp)).clickable { startVoiceInput() }.padding(10.dp)) { Text("🎤", fontSize = 13.sp) }
                Box(modifier = Modifier.background(Color(0xFF7B1FA2), RoundedCornerShape(10.dp)).clickable {
                    if (!busy && quizTopic.isNotBlank()) {
                        ask("Generate a 3-question multiple-choice quiz with answers on: $quizTopic")
                        aiQuizText = "Generating live AI quiz for '$quizTopic' — check Voice AI Hub response or practice below!"
                    }
                }.padding(10.dp)) { Text("Generate AI Quiz", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            }
            if (aiQuizText.isNotEmpty()) {
                Text(aiQuizText, fontSize = 13.sp, color = Color(0xFF81C784))
            }
            Text(cur.first, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            cur.second.forEachIndexed { idx, opt ->
                Box(modifier = Modifier.fillMaxWidth().background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)).clickable {
                    qFeedback = if (idx == cur.third) "Correct! Well done." else "Incorrect. Answer: " + cur.second[cur.third]
                }.padding(12.dp)) { Text(opt, fontSize = 15.sp) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(qFeedback, fontSize = 14.sp, color = Color(0xFFFFF176))
                Box(modifier = Modifier.background(Color(0xFF1976D2), RoundedCornerShape(8.dp)).clickable { qIdx++; qFeedback = "Select an option!" }.padding(horizontal = 14.dp, vertical = 8.dp)) { Text("Next", fontWeight = FontWeight.Bold) }
            }
        }
    if (tab == 2) {
        Column(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0x22FFFFFF), RoundedCornerShape(20.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Study Progress & Saved Notes", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                if (notes.isNotEmpty()) {
                    Box(modifier = Modifier.background(Color(0xFFD32F2F), RoundedCornerShape(8.dp)).clickable { notes.clear() }.padding(horizontal = 12.dp, vertical = 6.dp)) { Text("Clear Notes", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
            Text("Questions Attempted: $qIdx  |  Total Saved Notes: ${notes.size}", fontSize = 15.sp, color = Color(0xFF81C784))
            if (notes.isEmpty()) {
                Text("No saved notes yet. Add notes from the Voice AI Hub tab!", fontSize = 14.sp, color = Color(0xBBFFFFFF))
            } else {
                notes.forEachIndexed { i, item ->
                    Box(modifier = Modifier.fillMaxWidth().background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)).padding(10.dp)) {
                        Text("${i + 1}. $item", fontSize = 14.sp)
                    }
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(modifier = Modifier.background(if (tab == 0) Color(0xFF1976D2) else Color(0x33FFFFFF), RoundedCornerShape(12.dp)).clickable { tab = 0 }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.feeds), "Workspace")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Voice AI Hub", fontWeight = FontWeight.Bold)
        }
        Row(modifier = Modifier.background(if (tab == 1) Color(0xFF1976D2) else Color(0x33FFFFFF), RoundedCornerShape(12.dp)).clickable { tab = 1 }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.star), "Quiz")
            Spacer(modifier = Modifier.width(8.dp))
            Text("AI Quiz & Practice", fontWeight = FontWeight.Bold)
        }
        Row(modifier = Modifier.background(if (tab == 2) Color(0xFF1976D2) else Color(0x33FFFFFF), RoundedCornerShape(12.dp)).clickable { tab = 2 }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.history), "Progress")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Progress & Notes", fontWeight = FontWeight.Bold)
        }
    }
}
}
    }
}
}
}
