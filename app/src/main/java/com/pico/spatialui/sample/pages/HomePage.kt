package com.pico.spatialui.sample.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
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
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Spatial Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PICO Spatial AI Study & Focus Hub",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (apiKey.isNotBlank()) "● Gemini 2.5 Flash Live" else "● Demo Mode (Paste Gemini API Key for Live AI)",
                        fontSize = 13.sp,
                        color = if (apiKey.isNotBlank()) Color(0xFF4CAF50) else Color(0xFFFFC107)
                    )
                }

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it.trim() },
                    modifier = Modifier.width(280.dp),
                    singleLine = true,
                    placeholder = { Text(text = "Paste Gemini API Key (AIza...)") }
                )
            }

            // Spatial Multi-View Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                    0 -> SpatialMultiPanelWorkspace(apiKey = apiKey)
                    1 -> FlashcardsSection(apiKey = apiKey)
                    2 -> FocusTimerSection(fullScreen = true)
                }
            }
        }

        // PICO Floating Viewpoint TabBar
        TabBar(
            followViewpoints = setOf(ViewPoint.Front, ViewPoint.Left)
        ) {
            tabs.forEach { (iconRes, label, index) ->
                Item(
                    selected = (selectedTab == index),
                    onClick = { selectedTab = index },
                    mainContent = {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = label
                        )
                    },
                    supportContent = {
                        Text(text = label)
                    }
                )
            }
        }
    }
}

@Composable
fun SpatialMultiPanelWorkspace(apiKey: String) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Major Spatial Panel: Gemini AI Tutor
        Box(
            modifier = Modifier
                .weight(1.4f)
                .fillMaxHeight()
                .background(Color(0x22FFFFFF), RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            AiTutorSection(apiKey = apiKey)
        }

        // Right Split Spatial Panels: Timer (Top) + Floating Notes (Bottom)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxWidth()
                    .background(Color(0x22FFFFFF), RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                FocusTimerSection(fullScreen = false)
            }

            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxWidth()
                    .background(Color(0x22FFFFFF), RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                SpatialNotesSection()
            }
        }
    }
}

suspend fun callGeminiApi(apiKey: String, prompt: String): String = withContext(Dispatchers.IO) {
    try {
        val domain = "generativelanguage" + ".googleapis.com"
        val path = "/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
        val url = URL("https://$domain$path")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true
        conn.connectTimeout = 15000
        conn.readTimeout = 20000

        val textPart = JSONObject().put("text", prompt)
        val partsArray = JSONArray().put(textPart)
        val contentObj = JSONObject().put("parts", partsArray)
        val contentsArray = JSONArray().put(contentObj)
        val bodyJson = JSONObject().put("contents", contentsArray)

        OutputStreamWriter(conn.outputStream).use { it.write(bodyJson.toString()) }

        val responseCode = conn.responseCode
        val stream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
        val responseText = stream.bufferedReader().use { it.readText() }

        if (responseCode in 200..299) {
            val json = JSONObject(responseText)
            val candidates = json.getJSONArray("candidates")
            val content = candidates.getJSONObject(0).getJSONObject("content")
            val parts = content.getJSONArray("parts")
            parts.getJSONObject(0).getString("text")
        } else {
            "API Error ($responseCode): Please check your Gemini API Key."
        }
    } catch (e: Exception) {
        "Network Error: ${e.localizedMessage ?: "Unable to reach Gemini AI"}"
    }
}

@Composable
fun AiTutorSection(apiKey: String) {
    var query by remember { mutableStateOf("") }
    var aiResponse by remember {
        mutableStateOf("Spatial AI Tutor Ready! Ask any question, tap a topic, or generate a quiz while keeping your timer & notes visible side-by-side.")
    }
    var isLoading by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val quickTopics = listOf("Quantum Physics", "Spatial UI", "Machine Learning")

    fun askGemini(customPrompt: String, fallbackText: String) {
        if (apiKey.isBlank()) {
            aiResponse = fallbackText
            return
        }
        isLoading = true
        aiResponse = "Thinking with Google Gemini AI..."
        coroutineScope.launch {
            aiResponse = callGeminiApi(apiKey, customPrompt)
            isLoading = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = "Gemini AI Study Panel", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            quickTopics.forEach { topic ->
                OutlinedButton(
                    enabled = !isLoading,
                    onClick = {
                        query = topic
                        askGemini(
                            customPrompt = "Explain '$topic' clearly for a student in 4 concise bullet points.",
                            fallbackText = "[Demo Mode] $topic:\n• Core principles explained for spatial learning.\n• Paste your Gemini API key above for live AI answers!"
                        )
                    }
                ) {
                    Text(text = topic, fontSize = 12.sp)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text(text = "Ask any study question...") }
            )
            Button(
                enabled = !isLoading && query.isNotBlank(),
                onClick = {
                    askGemini(
                        customPrompt = "You are an XR study tutor. Explain clearly and concisely: $query",
