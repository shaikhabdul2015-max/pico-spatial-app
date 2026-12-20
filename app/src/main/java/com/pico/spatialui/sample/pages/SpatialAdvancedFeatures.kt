package com.pico.spatialui.sample.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class SpatialMindMapNode(
    val id: Int,
    val title: String,
    val summary: String,
    val pos3D: Triple<Float, Float, Float>,
    val quizQuestion: String,
    val options: List<String>,
    val correctIndex: Int,
    var isMastered: Boolean = false
)

object SpatialMindMapEngine {
    fun generateNodes(topic: String, rawJson: String? = null): List<SpatialMindMapNode> {
        if (!rawJson.isNullOrBlank()) {
            try {
                val clean = rawJson.replace("```json", "").replace("```", "").trim()
                val arr = JSONArray(clean)
                return List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    val opts = o.getJSONArray("options")
                    SpatialMindMapNode(
                        id = o.getInt("id"),
                        title = o.getString("title"),
                        summary = o.getString("summary"),
                        pos3D = Triple(o.getDouble("x").toFloat(), o.getDouble("y").toFloat(), o.getDouble("z").toFloat()),
                        quizQuestion = o.getString("quizQuestion"),
                        options = List(opts.length()) { idx -> opts.getString(idx) },
                        correctIndex = o.getInt("correctIndex")
                    )
                }
            } catch (_: Exception) { }
        }
        return listOf(
            SpatialMindMapNode(1, "Core Structure", "Spatial architecture of $topic.", Triple(-0.35f, 0.2f, -0.1f), "How does 6DoF help $topic?", listOf("Full 3D depth", "2D text only"), 0),
            SpatialMindMapNode(2, "AI Synthesis", "Gemini contextual analysis for $topic.", Triple(0.35f, 0.2f, -0.1f), "Role of AI in Spatial Study?", listOf("Adaptive 3D tutoring", "Static image"), 0),
            SpatialMindMapNode(3, "Spatial Lab", "Gesture & voice inspection of $topic.", Triple(0.0f, -0.2f, 0.15f), "Best input in PICO XR?", listOf("Hand Pinch + Voice", "Keyboard only"), 0)
        )
    }
}

data class SpatialModelPart(val name: String, val description: String, val explodeDir: Triple<Float, Float, Float>)

object SpatialExplodeController {
    fun partsFor(model: String): List<SpatialModelPart> = when {
        model.contains("Atom", true) -> listOf(
            SpatialModelPart("Nucleus", "Protons and neutrons core.", Triple(0f, 0f, 0f)),
            SpatialModelPart("Inner Shell", "K-shell high-energy electrons.", Triple(0.35f, 0.15f, 0f)),
            SpatialModelPart("Valence Shell", "Outer bonding electrons.", Triple(-0.35f, -0.15f, 0.1f))
        )
        model.contains("DNA", true) -> listOf(
            SpatialModelPart("Sugar-Phosphate Backbone", "Outer double helix rails.", Triple(0f, 0.35f, 0f)),
            SpatialModelPart("Base Pairs", "A-T and G-C genetic rungs.", Triple(0f, -0.35f, 0.15f))
        )
        else -> listOf(
            SpatialModelPart("Solar Core", "15M °C nuclear fusion center.", Triple(0f, 0f, 0f)),
            SpatialModelPart("Rocky Planets", "Inner terrestrial orbits.", Triple(0.4f, 0.1f, 0f)),
            SpatialModelPart("Gas Giants", "Outer Jovian orbits.", Triple(-0.4f, -0.1f, 0.1f))
        )
    }
}

object Tripo3DGenerator {
    suspend fun createTask(prompt: String, apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            delay(600)
            return@withContext Result.success("DEMO_GLB:spatial_${prompt.lowercase().replace(" ", "_")}.glb")
        }
        try {
            val conn = (URL("https://tripo3d.ai").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
            }
            val body = JSONObject().apply { put("type", "text_to_model"); put("prompt", prompt) }
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val resp = conn.inputStream.bufferedReader().readText()
            Result.success(JSONObject(resp).getJSONObject("data").getString("task_id"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

@Composable
fun SpatialV2ControlDeck(
    currentModelName: String = "Quantum Atom",
    tripoApiKey: String = "",
    onAskVoiceTutor: (String) -> Unit = {},
    onLoadGeneratedGlb: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var topic by remember { mutableStateOf("Quantum Computing") }
    var nodes by remember { mutableStateOf(SpatialMindMapEngine.generateNodes("Quantum Computing")) }
    var selected by remember { mutableStateOf<SpatialMindMapNode?>(nodes.first()) }
    var feedback by remember { mutableStateOf("") }
    var explode by remember { mutableFloatStateOf(0f) }
    val parts = remember(currentModelName) { SpatialExplodeController.partsFor(currentModelName) }
    var prompt3D by remember { mutableStateOf("") }
    var status3D by remember { mutableStateOf("Ready for Tripo AI .GLB generation") }
    var passthrough by remember { mutableStateOf(true) }
    var audioScene by remember { mutableStateOf("Cosmic Rain") }
    var audioPlaying by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().background(Color(0xFF121622), RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("🚀 PICO Spatial V2 Command Deck", color = Color(0xFF8EA0FF), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("3D Map", "Explode", "Tripo 3D", "Focus").forEachIndexed { idx, label ->
                Button(
                    onClick = { tab = idx },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (tab == idx) Color(0xFF4C5FD5) else Color(0xFF23293D))
                ) { Text(label, fontSize = 11.sp, color = Color.White) }
            }
        }
        when (tab) {
            0 -> {
                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { nodes = SpatialMindMapEngine.generateNodes(topic); selected = nodes.firstOrNull(); feedback = "" }, modifier = Modifier.fillMaxWidth()) {
                    Text("Generate 3D Knowledge Graph")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    nodes.forEach { n ->
                        AssistChip(onClick = { selected = n; feedback = "" }, label = { Text(if (n.isMastered) "✓ ${n.title}" else n.title, fontSize = 10.sp) })
                    }
                }
                selected?.let { n ->
                    Text(n.summary, color = Color.White, fontSize = 12.sp)
                    Text("Quiz: ${n.quizQuestion}", color = Color(0xFFFFD166), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    n.options.forEachIndexed { i, opt ->
                        OutlinedButton(onClick = {
                            if (i == n.correctIndex) { feedback = "✅ Mastered!"; n.isMastered = true } else { feedback = "❌ Try again!" }
                        }, modifier = Modifier.fillMaxWidth()) { Text(opt, color = Color.White, fontSize = 11.sp) }
                    }
                    if (feedback.isNotEmpty()) Text(feedback, color = Color(0xFF06D6A0), fontSize = 12.sp)
                }
            }
            1 -> {
                Text("Explode View: ${(explode * 100).toInt()}%", color = Color.White, fontSize = 12.sp)
                Slider(value = explode, onValueChange = { explode = it })
                parts.forEach { p ->
                    Card(modifier = Modifier.fillMaxWidth().clickable { onAskVoiceTutor("Explain ${p.name} in $currentModelName") }, colors = CardDefaults.cardColors(containerColor = Color(0xFF1D2336))) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("🔍 ${p.name} (Tap to Ask AI)", color = Color(0xFF7CE8FF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(p.description, color = Color.White, fontSize = 11.sp)
                        }
                    }
                }
            }
            2 -> {
                OutlinedTextField(value = prompt3D, onValueChange = { prompt3D = it }, label = { Text("3D Object Prompt") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    if (prompt3D.isNotBlank()) {
                        status3D = "⏳ Generating .GLB..."
                        scope.launch {
                            Tripo3DGenerator.createTask(prompt3D, tripoApiKey).onSuccess {
                                status3D = "✅ Ready: $it"; onLoadGeneratedGlb(it)

cat << 'EOF' >> app/src/main/java/com/pico/spatialui/sample/pages/SpatialAdvancedFeatures.kt
                            }.onFailure { status3D = "⚠️ ${it.message}" }
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Generate 3D Model") }
                Text(status3D, color = Color(0xFF06D6A0), fontSize = 11.sp)
            }
            3 -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("MR Passthrough", color = Color.White, fontSize = 13.sp)
                    Switch(checked = passthrough, onCheckedChange = { passthrough = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Cosmic Rain", "Lo-Fi Orbit").forEach { s ->
                        FilterChip(selected = audioScene == s, onClick = { audioScene = s }, label = { Text(s, fontSize = 11.sp) })
                    }
                }
                Button(onClick = { audioPlaying = !audioPlaying }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (audioPlaying) "⏹ Stop Spatial Audio" else "▶ Start Spatial Audio")
                }
            }
        }
    }
}
