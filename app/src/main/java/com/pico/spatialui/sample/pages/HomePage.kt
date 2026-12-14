package com.pico.spatialui.sample.pages

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.surface.SpatialSurface
import com.pico.spatialui.sample.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class FlashcardItem(val question: String, val answer: String)

@Composable
fun HomePage() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("pico_ai_study_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var apiKey by remember { mutableStateOf(prefs.getString("gemini_api_key", "") ?: "") }
    var promptText by remember { mutableStateOf("Quantum Physics") }
    var aiResponse by remember {
        mutableStateOf("Welcome to PICO Spatial AI Study Hub!\n• Tap Explain, Quiz, Cards, or Plan to learn in 3D.\n• Paste your Gemini API key above for live AI.")
    }
    var isLoading by remember { mutableStateOf(false) }

    // Interactive Flashcards state
    var flashcards by remember { mutableStateOf<List<FlashcardItem>>(emptyList()) }
    var cardIndex by remember { mutableStateOf(0) }
    var isCardFlipped by remember { mutableStateOf(false) }

    // Multi-mode Focus Timer state
    var timerDuration by remember { mutableStateOf(25 * 60) }
    var secondsLeft by remember { mutableStateOf(25 * 60) }
    var timerRunning by remember { mutableStateOf(false) }

    // Persistent Spatial Notes state
    val notes = remember {
        mutableStateListOf<String>().apply {
            val saved = prefs.getString("saved_notes", null)
            if (saved != null) {
                runCatching {
                    val arr = JSONArray(saved)
                    for (i in 0 until arr.length()) add(arr.getString(i))
                }
            }
            if (isEmpty()) {
                add("Review superposition & entanglement")
                add("Complete 25m spatial focus sprint")
            }
        }
    }
    var newNote by remember { mutableStateOf("") }

    fun saveNotesToDisk() {
        val arr = JSONArray()
        notes.forEach { arr.put(it) }
        prefs.edit().putString("saved_notes", arr.toString()).apply()
    }

    LaunchedEffect(timerRunning) {
        while (timerRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
            if (secondsLeft == 0) {
                timerRunning = false
                runCatching {
                    val tone = ToneGenerator(AudioManager.STREAM_ALARM, 90)
                    tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 600)
                }
            }
        }
    }

    fun runAiTask(mode: String) {
        val topic = promptText.trim().ifEmpty { "Spatial Computing" }
        isLoading = true
        flashcards = emptyList()
        isCardFlipped = false
        cardIndex = 0

        scope.launch {
            if (apiKey.isBlank()) {
                delay(400)
                when (mode) {
                    "quiz" -> aiResponse = "Demo Quiz — $topic:\n1. Core principle? A) Superposition B) Friction [Ans: A]\n2. Key benefit? A) High speed B) Zero power [Ans: A]"
                    "plan" -> aiResponse = "5-Day Study Roadmap — $topic:\n• Day 1: Core Foundations & Terminology\n• Day 2: Real-World Examples & Diagrams\n• Day 3: Problem Solving & Formulas\n• Day 4: Mini Practice Quiz\n• Day 5: Final Revision & Summary"
                    "cards" -> {
                        flashcards = listOf(
                            FlashcardItem("What is the core idea of $topic?", "It explains fundamental mechanics and structured behavior in modern systems."),
                            FlashcardItem("Why is $topic important?", "It enables faster analysis, simulation, and real-world innovation."),
                            FlashcardItem("Key takeaway for exams?", "Focus on definitions, primary laws, and practical applications.")
                        )
                        aiResponse = "Interactive Flashcards ready! Tap the card below to flip."
                    }
                    else -> aiResponse = "Demo Summary — $topic:\n• Breaks down complex ideas into clear spatial notes.\n• Add your Gemini API key above for live AI answers."
                }
                isLoading = false
                return@launch
            }

            val instruction = when (mode) {
                "quiz" -> "Create a short 3-question multiple-choice quiz with answers on: $topic"
                "plan" -> "Create a concise 5-day step-by-step study roadmap (Day 1 to Day 5, 1 line each) for: $topic"
                "cards" -> "Create exactly 3 study flashcards on '$topic'. Format strictly as 3 lines: Q: question | A: short answer"
                else -> "Explain '$topic' in 4 short, clear bullet points for a student."
            }

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val endpoint = "https://googleapis.com{apiKey.trim()}"
                    val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        setRequestProperty("Content-Type", "application/json")
                        doOutput = true
                    }
                    val body = JSONObject().put(
                        "contents",
                        JSONArray().put(
                            JSONObject().put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", instruction))
                            )
                        )
                    )
                    conn.outputStream.use { it.write(body.toString().toByteArray()) }
                    val text = conn.inputStream.bufferedReader().readText()
                    JSONObject(text)
                        .getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")
                }.getOrElse { "Network/API Error: ${it.localizedMessage}" }
            }

            if (mode == "cards" && result.contains("|")) {
                val parsed = result.lines().mapNotNull { line ->
                    val parts = line.split("|")
                    if (parts.size >= 2) {
                        val q = parts[0].replace(Regex("^(Q:|\\d+\\.)\\s*", RegexOption.IGNORE_CASE), "").trim()
                        val a = parts[1].replace(Regex("^A:\\s*", RegexOption.IGNORE_CASE), "").trim()
                        if (q.isNotEmpty() && a.isNotEmpty()) FlashcardItem(q, a) else null
                    } else null
                }
                if (parsed.isNotEmpty()) {
                    flashcards = parsed
                    aiResponse = "Generated ${parsed.size} interactive flashcards! Tap card to flip."
                } else {
                    aiResponse = result
                }
            } else {
                aiResponse = result
            }
            isLoading = false
        }
    }

    SpatialSurface(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Column(
                modifier = Modifier.fillMaxSize().padding(bottom = 64.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("PICO Spatial AI Study & Focus Hub", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (apiKey.isBlank()) "Demo Mode Active (Key Saved Automatically)" else "Gemini Live AI Connected",
                            fontSize = 13.sp,
                            color = if (apiKey.isBlank()) Color(0xFFFFB74D) else Color(0xFF81C784)
                        )
                    }
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = {
                            apiKey = it
                            prefs.edit().putString("gemini_api_key", it).apply()
                        },
                        placeholder = { Text("Paste Gemini API Key", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.width(260.dp)
                    )
                }

                // Main Workspace Row
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
