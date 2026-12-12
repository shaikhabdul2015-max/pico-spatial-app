package com.pico.spatialui.sample.pages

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text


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

@Composable
fun HomePage(modifier: Modifier = Modifier) {
    var tab by remember { mutableIntStateOf(0) }
    var key by remember { mutableStateOf("") }
    var q by remember { mutableStateOf("") }
    var ans by remember { mutableStateOf("Gemini AI Study Hub Ready! Paste API Key above and ask anything.") }
    var busy by remember { mutableStateOf(false) }
    var sec by remember { mutableIntStateOf(1500) }
    var run by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val notes = remember { mutableStateListOf("Spatial UI Workspace Ready", "25m Focus Session") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(run) { while (run && sec > 0) { delay(1000L); sec-- }; if (sec == 0) run = false }

    fun ask(p: String) {
        if (key.isBlank()) { ans = "[Demo] $p: Paste Gemini API Key at top right for live AI!"; return }
        busy = true; ans = "Thinking with Gemini AI..."
        scope.launch {
            ans = withContext(Dispatchers.IO) {
                try {
                    val u = URL("https://generativelanguage" + "about:sanitized")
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
                Text("PICO Spatial AI Study & Focus Hub", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Box(modifier = Modifier.width(260.dp).background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)).padding(10.dp)) {
                    if (key.isEmpty()) Text("Paste Gemini API Key...", fontSize = 13.sp, color = Color(0x99FFFFFF))
                    BasicTextField(value = key, onValueChange = { key = it.trim() }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 13.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
                }
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1.4f).fillMaxHeight().background(Color(0x22FFFFFF), RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Gemini AI Study Panel", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f).background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)).padding(10.dp)) {
                            if (q.isEmpty()) Text("Ask any topic...", fontSize = 14.sp, color = Color(0x99FFFFFF))
                            BasicTextField(value = q, onValueChange = { q = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
                        }
                        Box(modifier = Modifier.background(Color(0xFF1976D2), RoundedCornerShape(10.dp)).clickable { if (!busy && q.isNotBlank()) ask("Explain concisely: $q") }.padding(12.dp)) { Text("Ask AI", fontWeight = FontWeight.Bold) }
                        Box(modifier = Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)).clickable { if (!busy && q.isNotBlank()) ask("Create a 3-question MCQ quiz with answers about: $q") }.padding(12.dp)) { Text("Quiz") }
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
            }
        }
             Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
                .background(Color(0x44000000), RoundedCornerShape(50))
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painter = painterResource(R.drawable.feeds), contentDescription = "Workspace")
            Text("Study Hub", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
 
    }
}
