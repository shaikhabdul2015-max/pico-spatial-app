package com.pico.spatialui.sample.pages

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun Spatial3DLabPanel(onSimulatePhysics: (String, String) -> Unit, modifier: Modifier = Modifier) {
    var modelIdx by remember { mutableIntStateOf(0) }
    var rotY by remember { mutableFloatStateOf(0.4f) }
    var rotX by remember { mutableFloatStateOf(0.3f) }
    var dragging by remember { mutableStateOf(false) }
    var speedMult by remember { mutableFloatStateOf(1.0f) }
    var stateLabel by remember { mutableStateOf("EQUILIBRIUM") }
    var coreCol by remember { mutableStateOf(Color(0xFFEF4444)) }
    var orbitCol by remember { mutableStateOf(Color(0xFF38BDF8)) }
    val names = listOf("3D Quantum Atom", "3D Solar System", "3D DNA Double Helix")

    LaunchedEffect(dragging, speedMult) {
        while (!dragging) { delay(30L); rotY += 0.03f * speedMult }
    }

    Column(
        modifier = modifier.background(Color(0x22FFFFFF), RoundedCornerShape(20.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("AI 3D Physics Lab", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Drag 360°", fontSize = 11.sp, color = Color(0xFF90CAF9))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Atom", "Solar", "DNA").forEachIndexed { idx, label ->
                Box(
                    modifier = Modifier.background(if (modelIdx == idx) Color(0xFF6A1B9A) else Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                        .clickable { modelIdx = idx; speedMult = 1.0f; stateLabel = "EQUILIBRIUM"; coreCol = Color(0xFFEF4444); orbitCol = Color(0xFF38BDF8) }.padding(horizontal = 10.dp, vertical = 4.dp)
                ) { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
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
            val scale = minOf(size.width, size.height) * 0.36f
            fun project(x: Float, y: Float, z: Float): Pair<Offset, Float> {
                val x1 = x * cos(rotY) - z * sin(rotY)
                val z1 = x * sin(rotY) + z * cos(rotY)
                val y2 = y * cos(rotX) - z1 * sin(rotX)
                val z2 = y * sin(rotX) + z1 * cos(rotX)
                val fov = 3.2f / (3.2f + z2)
                return Offset(cx + x1 * scale * fov, cy + y2 * scale * fov) to fov
            }
            if (modelIdx == 0) {
                drawCircle(coreCol, radius = scale * 0.22f, center = Offset(cx, cy))
                listOf(0f, 1.05f, -1.05f).forEachIndexed { oi, tilt ->
                    for (s in 0 until 36) {
                        val a = s * (Math.PI.toFloat() * 2f / 36f)
                        val (pt, _) = project(cos(a) * cos(tilt), sin(a) * 0.45f + cos(a) * sin(tilt), sin(a))
                        drawCircle(orbitCol, radius = 2.5f, center = pt)
                    }
                    val ea = rotY * 2f + oi * 2f
                    val (ept, efov) = project(cos(ea) * cos(tilt), sin(ea) * 0.45f + cos(ea) * sin(tilt), sin(ea))
                    drawCircle(Color(0xFFFACC15), radius = 7f * efov, center = ept)
                }
            } else if (modelIdx == 1) {
                drawCircle(Color(0xFFF59E0B), radius = scale * 0.26f, center = Offset(cx, cy))
                listOf(Triple(0.55f, Color(0xFF94A3B8), 6f), Triple(0.82f, orbitCol, 9f), Triple(1.08f, coreCol, 7f)).forEachIndexed { pi, (r, col, rad) ->
                    for (s in 0 until 40) {
                        val a = s * (Math.PI.toFloat() * 2f / 40f)
                        val (pt, _) = project(cos(a) * r, 0f, sin(a) * r)
                        drawCircle(Color(0x6694A3B8), radius = 2f, center = pt)
                    }
                    val pa = rotY * (1.8f - pi * 0.3f) + pi
                    val (ppt, pfov) = project(cos(pa) * r, 0f, sin(pa) * r)
                    drawCircle(col, radius = rad * pfov, center = ppt)
                }
            } else {
                for (i in -7..7) {
                    val y = i * 0.14f
                    val a = i * 0.55f
                    val (p1, f1) = project(cos(a) * 0.55f, y, sin(a) * 0.55f)
                    val (p2, f2) = project(-cos(a) * 0.55f, y, -sin(a) * 0.55f)
                    drawLine(Color(0x9994A3B8), p1, p2, strokeWidth = 3f)
                    drawCircle(orbitCol, radius = 7f * f1, center = p1)
                    drawCircle(coreCol, radius = 7f * f2, center = p2)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().background(Color(0x44000000), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("STATE: $stateLabel", fontSize = 10.sp, color = Color(0xFF38BDF8))
            Text("VEL: ${String.format("%.1f", speedMult)}x", fontSize = 10.sp, color = Color(0xFFFACC15))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(modifier = Modifier.weight(1f).background(Color(0xFFD97706), RoundedCornerShape(8.dp)).clickable {
                speedMult = 5.5f; stateLabel = "HIGH ENERGY"; coreCol = Color(0xFFFF2A00); orbitCol = Color(0xFFFACC15)
                onSimulatePhysics(names[modelIdx], "High quantum thermal energy excitation (5.5x orbital velocity)")
            }.padding(vertical = 5.dp), contentAlignment = Alignment.Center) { Text("Excite", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            Box(modifier = Modifier.weight(1f).background(Color(0xFF0284C7), RoundedCornerShape(8.dp)).clickable {
                speedMult = 0.05f; stateLabel = "0 KELVIN"; coreCol = Color(0xFF06B6D4); orbitCol = Color(0xFFBAE6FD)
                onSimulatePhysics(names[modelIdx], "Cooling near Absolute Zero 0 Kelvin (0.05x frozen motion)")
            }.padding(vertical = 5.dp), contentAlignment = Alignment.Center) { Text("Freeze", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            Box(modifier = Modifier.weight(1f).background(Color(0xFF2E7D32), RoundedCornerShape(8.dp)).clickable {
                speedMult = 1.0f; stateLabel = "EQUILIBRIUM"; coreCol = Color(0xFFEF4444); orbitCol = Color(0xFF38BDF8)
                onSimulatePhysics(names[modelIdx], "Balanced stable equilibrium (1.0x normal velocity)")
            }.padding(vertical = 5.dp), contentAlignment = Alignment.Center) { Text("Reset", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
