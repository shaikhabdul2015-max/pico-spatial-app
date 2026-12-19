package com.pico.spatialui.sample.pages

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class Atom3D(val x: Float, val y: Float, val z: Float, val r: Float, val color: Color)

@Composable
fun Spatial3DLabPanel(
    callAiRaw: suspend (String) -> String,
    onUpdateExplanation: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var molQuery by remember { mutableStateOf("") }
    var modelName by remember { mutableStateOf("H2O Water") }
    var rotY by remember { mutableFloatStateOf(0.4f) }
    var rotX by remember { mutableFloatStateOf(0.3f) }
    var dragging by remember { mutableStateOf(false) }
    var building by remember { mutableStateOf(false) }
    var speedMult by remember { mutableFloatStateOf(1.0f) }
    var stateLabel by remember { mutableStateOf("EQUILIBRIUM") }
    val atoms = remember {
        mutableStateListOf(
            Atom3D(0f, 0.25f, 0f, 18f, Color(0xFFEF4444)),
            Atom3D(-0.75f, -0.35f, 0f, 11f, Color(0xFFF8FAFC)),
            Atom3D(0.75f, -0.35f, 0f, 11f, Color(0xFFF8FAFC))
        )
    }
    val bonds = remember { mutableStateListOf(0 to 1, 0 to 2) }
    val scope = rememberCoroutineScope()

    fun loadPreset(type: String) {
        speedMult = 1.0f; stateLabel = "EQUILIBRIUM"; atoms.clear(); bonds.clear()
        if (type == "CH4") {
            modelName = "CH4 Methane"
            atoms.addAll(listOf(
                Atom3D(0f, 0f, 0f, 16f, Color(0xFF64748B)),
                Atom3D(0.7f, 0.7f, 0.7f, 10f, Color(0xFF38BDF8)),
                Atom3D(-0.7f, -0.7f, 0.7f, 10f, Color(0xFF38BDF8)),
                Atom3D(-0.7f, 0.7f, -0.7f, 10f, Color(0xFF38BDF8)),
                Atom3D(0.7f, -0.7f, -0.7f, 10f, Color(0xFF38BDF8))
            ))
            bonds.addAll(listOf(0 to 1, 0 to 2, 0 to 3, 0 to 4))
            onUpdateExplanation("3D Methane (CH4): Symmetrical 109.5° tetrahedral carbon-hydrogen lattice.")
        } else if (type == "DNA") {
            modelName = "DNA Double Helix"
            for (i in -4..4) {
                val y = i * 0.22f; val a = i * 0.65f
                atoms.add(Atom3D(cos(a) * 0.65f, y, sin(a) * 0.65f, 8f, Color(0xFF3B82F6)))
                atoms.add(Atom3D(-cos(a) * 0.65f, y, -sin(a) * 0.65f, 8f, Color(0xFFEC4899)))
                bonds.add((atoms.size - 2) to (atoms.size - 1))
            }
            onUpdateExplanation("3D DNA Double Helix: Antiparallel strands connected via base pairs.")
        } else {
            modelName = "H2O Water"
            atoms.addAll(listOf(
                Atom3D(0f, 0.25f, 0f, 18f, Color(0xFFEF4444)),
                Atom3D(-0.75f, -0.35f, 0f, 11f, Color(0xFFF8FAFC)),
                Atom3D(0.75f, -0.35f, 0f, 11f, Color(0xFFF8FAFC))
            ))
            bonds.addAll(listOf(0 to 1, 0 to 2))
            onUpdateExplanation("3D Water (H2O): Bent 104.5° oxygen-hydrogen molecular geometry.")
        }
    }

    LaunchedEffect(dragging, speedMult) {
        while (!dragging) { delay(30L); rotY += 0.03f * speedMult }
    }

    Column(
        modifier = modifier.background(Color(0x22FFFFFF), RoundedCornerShape(20.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Text-to-3D AI Builder", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Drag 360°", fontSize = 11.sp, color = Color(0xFF90CAF9))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f).background(Color(0x33FFFFFF), RoundedCornerShape(8.dp)).padding(7.dp)) {
                if (molQuery.isEmpty()) Text("Molecule (e.g. CO2)...", fontSize = 11.sp, color = Color(0x99FFFFFF))
                BasicTextField(value = molQuery, onValueChange = { molQuery = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 11.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
            }
            Box(modifier = Modifier.background(Color(0xFF6A1B9A), RoundedCornerShape(8.dp)).clickable {
                if (!building && molQuery.isNotBlank()) {
                    building = true
                    onUpdateExplanation("Gemini 3.5 AI is generating 3D coordinates for $molQuery...")
                    scope.launch {
                        val raw = callAiRaw("Generate 3D coordinates for \"$molQuery\". Return ONLY valid JSON: {\"name\":\"title\",\"atoms\":[{\"x\":0.0,\"y\":0.0,\"z\":0.0,\"r\":12,\"color\":\"ef4444\"}],\"bonds\":[[0,1]],\"explanation\":\"3 concise bullets\"}. Keep x,y,z in -0.9..0.9, r in 8..18, max 12 atoms.")
                        val start = raw.indexOf("{"); val end = raw.lastIndexOf("}")
                        if (start >= 0 && end > start) {
                            try {
                                val j = JSONObject(raw.substring(start, end + 1))
                                val arr = j.getJSONArray("atoms")
                                if (arr.length() > 0) {
                                    atoms.clear(); bonds.clear()
                                    for (i in 0 until arr.length()) {
                                        val o = arr.getJSONObject(i)
                                        val hex = o.optString("color", "38bdf8").replace("#", "")
                                        val c = try { Color(android.graphics.Color.parseColor("#$hex")) } catch (_: Exception) { Color(0xFF38BDF8) }
                                        atoms.add(Atom3D(o.optDouble("x", 0.0).toFloat(), o.optDouble("y", 0.0).toFloat(), o.optDouble("z", 0.0).toFloat(), o.optDouble("r", 12.0).toFloat(), c))
                                    }
                                    val bArr = j.optJSONArray("bonds")
                                    if (bArr != null) {
                                        for (i in 0 until bArr.length()) {
                                            val pair = bArr.getJSONArray(i)
                                            bonds.add(pair.getInt(0) to pair.getInt(1))
                                        }
                                    }
                                    modelName = j.optString("name", molQuery)
                                    onUpdateExplanation(j.optString("explanation", "Generated 3D model for $molQuery"))
                                }
                            } catch (_: Exception) { onUpdateExplanation(raw) }
                        } else { onUpdateExplanation(raw) }
                        building = false
                    }
                }
            }.padding(horizontal = 9.dp, vertical = 7.dp)) { Text(if (building) "..." else "Build 3D", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("H2O", "CH4", "DNA").forEach { p ->
                Box(modifier = Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(7.dp)).clickable { loadPreset(p) }.padding(horizontal = 8.dp, vertical = 4.dp)) { Text(p, fontSize = 10.sp) }
            }
        }
        Canvas(
            modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0x55020617), RoundedCornerShape(14.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = { dragging = false },
                        onDrag = { change, drag -> change.consume(); rotY += drag.x * 0.01f; rotX += drag.y * 0.01f }
                    )
                }
        ) {
            val jitter = if (speedMult > 3f) (Random.nextFloat() - 0.5f) * 8f else 0f
            val cx = size.width / 2f + jitter
            val cy = size.height / 2f + jitter
            val scale = minOf(size.width, size.height) * 0.42f
            fun project(x: Float, y: Float, z: Float): Pair<Offset, Float> {
                val x1 = x * cos(rotY) - z * sin(rotY)
                val z1 = x * sin(rotY) + z * cos(rotY)
                val y2 = y * cos(rotX) - z1 * sin(rotX)
                val z2 = y * sin(rotX) + z1 * cos(rotX)
                val fov = 3.2f / (3.2f + z2)
                return Offset(cx + x1 * scale * fov, cy + y2 * scale * fov) to fov
            }
            val projected = atoms.map { project(it.x, it.y, it.z) }
            bonds.forEach { (i, j) ->
                if (i in projected.indices && j in projected.indices) {
                    drawLine(Color(0xAA94A3B8), projected[i].first, projected[j].first, strokeWidth = 4f)
                }
            }
            atoms.forEachIndexed { i, atom ->
                val (pt, fov) = projected[i]
                drawCircle(atom.color, radius = atom.r * fov, center = pt)
            }


        }
        Row(modifier = Modifier.fillMaxWidth().background(Color(0x44000000), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(modelName.take(14), fontSize = 10.sp, color = Color(0xFF38BDF8))
            Text("VEL: ${String.format("%.1f", speedMult)}x", fontSize = 10.sp, color = Color(0xFFFACC15))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(modifier = Modifier.weight(1f).background(Color(0xFFD97706), RoundedCornerShape(7.dp)).clickable { speedMult = 5.5f; stateLabel = "EXCITED" }.padding(vertical = 4.dp), contentAlignment = Alignment.Center) { Text("Excite", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            Box(modifier = Modifier.weight(1f).background(Color(0xFF0284C7), RoundedCornerShape(7.dp)).clickable { speedMult = 0.05f; stateLabel = "FROZEN" }.padding(vertical = 4.dp), contentAlignment = Alignment.Center) { Text("Freeze", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            Box(modifier = Modifier.weight(1f).background(Color(0xFF2E7D32), RoundedCornerShape(7.dp)).clickable { speedMult = 1.0f; stateLabel = "NORMAL" }.padding(vertical = 4.dp), contentAlignment = Alignment.Center) { Text("Reset", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
