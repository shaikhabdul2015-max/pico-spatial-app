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
import com.pico.spatial.ui.design.windows.TabBar
import com.pico.spatial.ui.design.windows.TabBarItem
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

@Composable
fun HomePage(modifier: Modifier = Modifier) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var apiKey by remember { mutableStateOf("") }
    val tabs = listOf(
        Triple(R.drawable.feeds, "Spatial Workspace", 0),
        Triple(R.drawable.search, "AI Flashcards", 1),
        Triple(R.drawable.ic_user_center, "Focus Mode", 2)
    )

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "PICO Spatial AI Study & Focus Hub", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (apiKey.isNotBlank()) "● Gemini 2.5 Flash Live" else "● Demo Mode (Paste Gemini API Key)",
                        fontSize = 13.sp,
                        color = if (apiKey.isNotBlank()) Color(0xFF4CAF50) else Color(0xFFFFC107)
                    )
                }
                SpatialInputBox(
                    value = apiKey,
                    onValueChange = { apiKey = it.trim() },
                    placeholder = "Paste Gemini API Key (AIza...)",
                    modifier = Modifier.width(270.dp)
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                    0 -> SpatialMultiPanelWorkspace(apiKey)
                    1 -> FlashcardsSection(apiKey)
                    2 -> FocusTimerSection(true)
                }
            }
        }
        TabBar(followViewpoints = setOf(ViewPoint.Front, ViewPoint.Left)) {
            tabs.forEach { (iconRes, label, index) ->
                TabBarItem(
                    selected = (selectedTab == index),
                    onClick = { selectedTab = index },
                    mainContent = { Icon(painter = painterResource(iconRes), contentDescription = label) },
                    supportContent = { Text(label) }
                )
            }
        }
    }
}

@Composable
fun SpatialMultiPanelWorkspace(apiKey: String) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            modifier = Modifier.weight(1.4f).fillMaxHeight()
                .background(Color(0x22FFFFFF), RoundedCornerShape(24.dp)).padding(18.dp)
        ) { AiTutorSection(apiKey) }
        Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier.weight(0.9f).fillMaxWidth()
                    .background(Color(0x22FFFFFF), RoundedCornerShape(24.dp)).padding(14.dp)
            ) { FocusTimerSection(false) }
            Box(
                modifier = Modifier.weight(1.1f).fillMaxWidth()
                    .background(Color(0x22FFFFFF), RoundedCornerShape(24.dp)).padding(14.dp)
            ) { SpatialNotesSection() }
        }
    }
}

suspend fun callGeminiApi(apiKey: String, prompt: String): String = withContext(Dispatchers.IO) {
    try {
        val url = URL("https://googleapis.com")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            doOutput = true
            connectTimeout = 15000
            readTimeout = 20000
        }
        val body = JSONObject().put(
            "contents",
            JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt))))
        )
        OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream).bufferedReader().use { it.readText() }
        if (code in 200..299) {
            JSONObject(text).getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
        } else {
            "API Error ($code): Check Gemini API Key."
        }
    } catch (e: Exception) {
        "Network Error: ${e.localizedMessage ?: "Failed"}"
    }
}

@Composable
fun AiTutorSection(apiKey: String) {
    var query by remember { mutableStateOf("") }
    var aiResponse by remember { mutableStateOf("Spatial AI Tutor Ready! Ask a question or generate a quiz side-by-side with your timer & notes.") }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()

    fun ask(prompt: String, fallback: String) {
        if (apiKey.isBlank()) { aiResponse = fallback; return }
        isLoading = true
        aiResponse = "Thinking with Google Gemini AI..."
        scope.launch {
            aiResponse = callGeminiApi(apiKey, prompt)
            isLoading = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = "Gemini AI Study Panel", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Quantum Physics", "Spatial UI", "Machine Learning").forEach { t ->
                SpatialActionBtn(label = t, primary = false, onClick = {
                    if (!isLoading) {
                        query = t
                        ask(
                            "Explain '$t' clearly for a student in 4 concise bullet points.",
                            "[Demo Mode] $t:\n• Paste Gemini API key at top right for live AI!"
                        )
                    }
                })
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpatialInputBox(
                value = query,
                onValueChange = { query = it },
                placeholder = "Ask any study question...",
                modifier = Modifier.weight(1f)
            )
            SpatialActionBtn(label = "Ask", onClick = {
                if (!isLoading && query.isNotBlank()) {
                    ask(
                        "Explain clearly as an XR study tutor: $query",
                        "[Demo Mode] Guide for '$query': Add Gemini API key for live answers."
                    )
                }
            })
            SpatialActionBtn(label = "Quiz", primary = false, onClick = {
                if (!isLoading && query.isNotBlank()) {
                    ask(
                        "Create a 3-question MCQ quiz with answers at bottom about: $query",
                        "[Demo Mode] Quiz for '$query': Add Gemini API key!"
                    )
                }
            })
        }
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .background(Color(0x33000000), RoundedCornerShape(14.dp))
                .padding(14.dp).verticalScroll(scroll)
        ) {
            Text(text = aiResponse, fontSize = 15.sp)
        }
    }
}

@Composable
fun FocusTimerSection(fullScreen: Boolean) {
    var secondsLeft by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        if (secondsLeft == 0) running = false
    }

    val mins = secondsLeft / 60
    val secs = secondsLeft % 60
    val timeStr = "%02d:%02d".format(mins, secs)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Focus Timer", fontSize = if (fullScreen) 24.sp else 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = timeStr, fontSize = if (fullScreen) 54.sp else 32.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SpatialActionBtn(label = if (running) "Pause" else "Start", onClick = { running = !running })

