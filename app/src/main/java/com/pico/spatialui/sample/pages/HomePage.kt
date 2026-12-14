package com.pico.spatialui.sample.pages

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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

data class FlashcardItem(val question: String, val answer: String)

@Composable
fun PicoPillButton(
    label: String,
    active: Boolean = false,
    bgColor: Color = Color(0x33FFFFFF),
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(if (active) Color(0xFF2563EB) else bgColor, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
fun PicoInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color(0x28000000), RoundedCornerShape(10.dp))
            .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(text = placeholder, fontSize = 12.sp, color = Color(0x99FFFFFF))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
            cursorBrush = SolidColor(Color.White),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun HomePage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("pico_ai_study_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var apiKey by remember { mutableStateOf(prefs.getString("gemini_api_key", "") ?: "") }
    var promptText by remember { mutableStateOf("Quantum Physics") }
    var aiResponse by remember {
        mutableStateOf("Welcome to PICO Spatial AI Study Hub!\n• Tap Explain, Quiz, Cards, or 5-Day Plan to learn in 3D.\n• Paste your Gemini API key above for live AI.")
    }
    var isLoading by remember { mutableStateOf(false) }

    var flashcards by remember { mutableStateOf<List<FlashcardItem>>(emptyList()) }
    var cardIndex by remember { mutableStateOf(0) }
    var isCardFlipped by remember { mutableStateOf(false) }

    var timerDuration by remember { mutableStateOf(25 * 60) }
    var secondsLeft by remember { mutableStateOf(25 * 60) }
    var timerRunning by remember { mutableStateOf(false) }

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
        if (isLoading) return
        val topic = promptText.trim().ifEmpty { "Spatial Computing" }
        isLoading = true
        flashcards = emptyList()
        isCardFlipped = false
        cardIndex = 0

        scope.launch {
            if (apiKey.isBlank()) {
                delay(350)
                when (mode) {
                    "quiz" -> aiResponse = "Demo Quiz — $topic:\n1. Core principle? A) Superposition B) Friction [Ans: A]\n2. Key benefit? A) High speed B) Zero power [Ans: A]"
                    "plan" -> aiResponse = "5-Day Study Roadmap — $topic:\n• Day 1: Core Foundations & Terminology\n• Day 2: Real-World Examples & Diagrams\n• Day 3: Problem Solving & Formulas\n• Day 4: Mini Practice Quiz\n• Day 5: Final Revision & Summary"
                    "cards" -> {
                        flashcards = listOf(
                            FlashcardItem("What is the core idea of $topic?", "It explains fundamental mechanics and structured behavior in modern systems."),
                            FlashcardItem("Why is $topic important?", "It enables faster analysis, simulation, and real-world innovation."),
                            FlashcardItem("Key takeaway for exams?", "Focus on definitions, primary laws, and practical applications.")
                        )
                        aiResponse = "Interactive Flashcards ready! Tap the card above to flip."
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
                    val host = "generativelanguage" + ".googleapis" + ".com"
                    val endpoint = "https://$host/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey.trim()}"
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
                    OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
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

    Box(modifier = modifier.fillMaxSize().padding(24.dp)) {
                Column(
            modifier = Modifier.fillMaxSize().padding(bottom = 64.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PICO Spatial AI Study & Focus Hub",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (apiKey.isBlank()) "Demo Mode Active (Key Auto-Saved)" else "Gemini Live AI Connected",
                        fontSize = 13.sp,
                        color = if (apiKey.isBlank()) Color(0xFFFFB74D) else Color(0xFF81C784)
                    )
                }
                PicoInputBox(
                    value = apiKey,
                    onValueChange = {
                        apiKey = it
                        prefs.edit().putString("gemini_api_key", it).apply()
                    },
                    placeholder = "Paste Gemini API Key...",
                    modifier = Modifier.width(250.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.45f)
                        .fillMaxHeight()
                        .background(Color(0x22FFFFFF), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Gemini AI Study Tutor",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Quantum Physics", "Spatial UI", "Machine Learning").forEach { topic ->
                            PicoPillButton(
                                label = topic,
                                active = promptText == topic,
                                onClick = { promptText = topic; runAiTask("explain") }
                            )
                        }
                    }

                    PicoInputBox(
                        value = promptText,
                        onValueChange = { promptText = it },
                        placeholder = "Enter any study topic...",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PicoPillButton(label = "Explain", active = true, onClick = { runAiTask("explain") })
                        PicoPillButton(label = "Quiz", onClick = { runAiTask("quiz") })
                        PicoPillButton(label = "Cards", onClick = { runAiTask("cards") })
                        PicoPillButton(label = "5-Day Plan", onClick = { runAiTask("plan") })
                    }

                    if (flashcards.isNotEmpty()) {
                        val currentCard = flashcards[cardIndex]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0x551E293B), RoundedCornerShape(14.dp))
                                .clickable { isCardFlipped = !isCardFlipped }
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isCardFlipped) "ANSWER (Tap to flip)" else "QUESTION ${cardIndex + 1}/${flashcards.size} (Tap to flip)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF38BDF8)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "◀ Prev",
                                        fontSize = 12.sp,
                                        color = Color.White,
                                        modifier = Modifier.clickable {
                                            cardIndex = (cardIndex - 1 + flashcards.size) % flashcards.size
                                            isCardFlipped = false
                                        }
                                    )
                                    Text(
                                        text = "Next ▶",
                                        fontSize = 12.sp,
                                        color = Color.White,
                                        modifier = Modifier.clickable {
                                            cardIndex = (cardIndex + 1) % flashcards.size
                                            isCardFlipped = false
                                        }
                                    )
                                }
                            }
                            Text(
                                text = if (isCardFlipped) currentCard.answer else currentCard.question,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x33000000), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = if (isLoading) "Generating spatial study content..." else aiResponse,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x22FFFFFF), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Spatial Focus Timer",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("25m" to 25, "5m Break" to 5, "50m" to 50).forEach { (label, mins) ->
                                PicoPillButton(
                                    label = label,
                                    active = timerDuration == mins * 60,
                                    onClick = {
                                        timerRunning = false
                                        timerDuration = mins * 60
                                        secondsLeft = mins * 60
                                    }
                                )
                            }
                        }
                        Text(
                            text = String.format("%02d:%02d", secondsLeft / 60, secondsLeft % 60),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PicoPillButton(
                                label = if (timerRunning) "Pause" else "Start",
                                active = true,
                                onClick = { timerRunning = !timerRunning }
                            )
                            PicoPillButton(
                                label = "Reset",
                                onClick = { timerRunning = false; secondsLeft = timerDuration }
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x22FFFFFF), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Persistent Spatial Notes",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                                                Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PicoInputBox(
                                value = newNote,
                                onValueChange = { newNote = it },
                                placeholder = "Add note...",
                                modifier = Modifier.weight(1f)
                            )
                            PicoPillButton(
                                label = "+",
                                active = true,
                                onClick = {
                                    if (newNote.isNotBlank()) {
                                        notes.add(0, newNote.trim())
                                        saveNotesToDisk()
                                        newNote = ""
                                    }
                                }
                            )
                        }
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            notes.forEachIndexed { idx, n ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "• $n",
                                        fontSize = 13.sp,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "✕",
                                        fontSize = 13.sp,
                                        color = Color(0xFFF87171),
                                        modifier = Modifier
                                            .clickable {
                                                notes.removeAt(idx)
                                                saveNotesToDisk()
                                            }
                                            .padding(horizontal = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .background(Color(0x44000000), RoundedCornerShape(50))
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(10.dp).background(Color(0xFF38BDF8), RoundedCornerShape(50)))
            Text(
                text = "Study Hub • XR Pro",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}


