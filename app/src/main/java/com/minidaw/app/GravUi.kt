package com.minidaw.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*
import kotlinx.coroutines.launch

private val GRAV_SYNTH_BANKS = listOf("Binary Mergers", "Horizon Bass", "Cosmic Drones", "Spacetime Leads", "Relativistic FX", "Grav Perc")
private val GRAV_BANK_OFFSETS = intArrayOf(0, 70, 140, 210, 270, 330, 370)
private fun cleanF(v: Float, fb: Float): Float = if (v.isFinite()) v else fb

@Composable
private fun GravSpacetimeCanvas(ui: UiState, trackId: Int, fxSlot: Int, modifier: Modifier = Modifier) {
    val tele = remember { FloatArray(8) }
    ui.tick
    val ok = remember(ui.tick, trackId, fxSlot) { Native.gravScope(trackId, fxSlot, tele) }
    val stage = if (ok) cleanF(tele[1], 0f).roundToInt() else 0
    val hP = if (ok) cleanF(tele[2], 0f).coerceIn(-1.2f, 1.2f) else 0.18f * sin(ui.tick * 0.08f)
    val hX = if (ok) cleanF(tele[3], 0f).coerceIn(-1.2f, 1.2f) else 0.18f * cos(ui.tick * 0.08f)
    val rad = if (ok) cleanF(tele[4], 0.55f).coerceIn(0.05f, 1f) else 0.55f
    val ang = if (ok) cleanF(tele[5], 0f) else ui.tick * 0.09f
    val flash = if (ok) cleanF(tele[6], 0f).coerceIn(0f, 1f) else 0f

    Box(modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFF050811)).border(1.dp, if (flash > 0.25f) Color(0xFFF97316) else Color(0xFF263859), RoundedCornerShape(6.dp))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val cx = w * 0.5f; val cy = h * 0.52f
            drawRect(Brush.radialGradient(listOf(Color(0xFF101C36), Color(0xFF050811)), Offset(cx, cy), max(w, h) * 0.75f))
            for (s in 0..27) {
                val sx = ((s * 97 + 13) % 100) / 100f * w; val sy = ((s * 53 + 29) % 100) / 100f * h
                drawCircle(Color.White.copy(alpha = 0.18f + (s % 4) * 0.12f), (1f + (s % 2)).dp.toPx() * 0.6f, Offset(sx, sy))
            }
            val cols = 18; val rows = 10
            fun warp(gx: Float, gy: Float): Offset {
                val dx = (gx - 0.5f) * 2f; val dy = (gy - 0.5f) * 2f
                val r2 = dx * dx + dy * dy + 0.06f
                val well = 0.22f * exp(-r2 * 2.2f) * (1f + flash * 0.8f)
                val falloff = exp(-r2 * 1.3f)
                val wx = dx + (hP * dx + hX * dy) * 0.26f * falloff
                val wy = dy * 0.86f + (-hP * dy + hX * dx) * 0.26f * falloff + well
                return Offset(cx + wx * w * 0.49f, cy + wy * h * 0.49f)
            }
            for (r in 0..rows) {
                val path = Path(); val gy = r.toFloat() / rows
                val cRow = if (r == rows / 2) Color(0xFF38BDF8).copy(alpha = 0.65f) else Color(0xFF3B82F6).copy(alpha = 0.30f)
                for (c in 0..cols) { val pt = warp(c.toFloat() / cols, gy); if (c == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y) }
                drawPath(path, cRow, style = Stroke(if (r == rows / 2) 1.3.dp.toPx() else 0.9.dp.toPx()))
            }
            for (c in 0..cols) {
                val path = Path(); val gx = c.toFloat() / cols
                for (r in 0..rows) { val pt = warp(gx, r.toFloat() / rows); if (r == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y) }
                drawPath(path, Color(0xFF6366F1).copy(alpha = 0.28f), style = Stroke(0.9.dp.toPx()))
            }
            val orbitR = min(w, h) * 0.36f * rad
            for (ring in 1..3) {
                val rr = orbitR + ring * min(w, h) * 0.09f * (1f + abs(hP) * 0.25f)
                drawCircle(Color(0xFF38BDF8).copy(alpha = (0.32f - ring * 0.08f).coerceAtLeast(0.05f)), rr, Offset(cx, cy), style = Stroke(1.dp.toPx()))
            }
            for (tr in 1..8) {
                val aT = ang - tr * 0.24f; val rT = orbitR * (1f + tr * 0.03f)
                val al = (0.55f - tr * 0.06f).coerceAtLeast(0.04f)
                drawCircle(Color(0xFFF97316).copy(alpha = al), 2.5.dp.toPx(), Offset(cx + cos(aT) * rT, cy + sin(aT) * rT * 0.78f))
                drawCircle(Color(0xFF38BDF8).copy(alpha = al), 2.5.dp.toPx(), Offset(cx - cos(aT) * rT, cy - sin(aT) * rT * 0.78f))
            }
            val b1 = Offset(cx + cos(ang) * orbitR, cy + sin(ang) * orbitR * 0.78f)
            val b2 = Offset(cx - cos(ang) * orbitR, cy - sin(ang) * orbitR * 0.78f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFF97316).copy(alpha = (0.28f + flash * 0.55f).coerceIn(0f, 1f)), Color.Transparent), Offset(cx, cy), min(w, h) * 0.45f), min(w, h) * 0.45f, Offset(cx, cy))
            val bhR = (4.8f + flash * 4.5f).dp.toPx()
            drawCircle(Color(0xFFF97316).copy(alpha = 0.85f), bhR * 1.9f, b1); drawCircle(Color.Black, bhR, b1)
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.85f), bhR * 1.9f, b2); drawCircle(Color.Black, bhR, b2)
        }
        val badge = when { flash > 0.25f || stage == 2 -> "⚡ MERGER"; stage == 1 -> "● INSPIRAL"; stage == 3 -> "◈ RINGDOWN"; else -> "✦ SPACETIME" }
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("h+ ${String.format(java.util.Locale.US, "%+.2f", hP)}  h× ${String.format(java.util.Locale.US, "%+.2f", hX)}", color = Color(0xFF94A3B8), fontSize = 8.sp)
            Text(badge, color = if (flash > 0.25f || stage == 2) Color(0xFFF97316) else Color(0xFF38BDF8), fontSize = 8.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun GravSectionBox(title: String, accent: Color, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Column(modifier.background(Color(0xFF0B0F1A), RoundedCornerShape(5.dp)).border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(5.dp)).padding(horizontal = 5.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, content = content)
    }
}

@Composable
internal fun GravSynthPanel(ui: UiState, t: TrackUi, bindCol: Color?, expanded: Boolean = false) {
    var presetIdx by remember(t.id) { mutableIntStateOf(0) }
    val bank = remember(presetIdx) { Native.gravPresetBank(presetIdx).coerceIn(0, 5) }
    val presetName = remember(presetIdx) { Native.gravPresetName(presetIdx) }
    fun selectPreset(idx: Int) {
        val clamped = idx.coerceIn(0, 369); presetIdx = clamped
        Native.c(Native.OP_INST_SET, t.id, 16, 0, clamped.toFloat(), 0f)
        ui.scope.launch { kotlinx.coroutines.delay(50); ui.refreshTrack(t) }
    }
    val names = Names.instParams.getOrNull(13) ?: emptyList()
    val kb = if (expanded) 46.dp else 36.dp
    @Composable fun GKnob(i: Int, col: Color) {
        val v = t.cfg[25 + i]
        Knob(names.getOrElse(i) { "P$i" }, v, "${(v * 100f).roundToInt()}%", col, { ui.setInst(t, i, it) },
            mods = ui.modsOn(t, 7, 0, i), bindColor = bindCol, bindDepth = if (ui.modBind >= 0) ui.routeDepth(t, ui.modBind, 7, 0, i) else 0f,
            onBind = { d -> ui.bindRoute(t, ui.modBind, 7, 0, i, d) }, knob = kb)
    }
    Column(Modifier.fillMaxWidth().background(Color(0xFF070A12), RoundedCornerShape(6.dp)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Chooser(GRAV_SYNTH_BANKS, bank, { b -> selectPreset(GRAV_BANK_OFFSETS[b]) }, Modifier.width(126.dp))
            Btn("◀", false, Modifier.size(22.dp), Pal.orange) { selectPreset(if (presetIdx > 0) presetIdx - 1 else 369) }
            Box(Modifier.weight(1f).height(22.dp).background(Color(0xFF101726), RoundedCornerShape(3.dp)).border(1.dp, Color(0xFF263859), RoundedCornerShape(3.dp)).padding(horizontal = 6.dp), contentAlignment = Alignment.CenterStart) {
                Text("${presetIdx + 1}/370 · $presetName", color = Color(0xFFE2E8F0), fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Btn("▶", false, Modifier.size(22.dp), Pal.orange) { selectPreset((presetIdx + 1) % 370) }
        }
        GravSpacetimeCanvas(ui, t.id, -1, Modifier.fillMaxWidth().height(if (expanded) 150.dp else 76.dp))
        GravSectionBox("GRAVITATIONAL CORE", Color(0xFFF97316), Modifier.fillMaxWidth()) {
            for (i in 0..5) GKnob(i, Color(0xFFF97316))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            GravSectionBox("QNM RESONATOR", Color(0xFF38BDF8), Modifier.weight(4f)) {
                for (i in 6..9) GKnob(i, Color(0xFF38BDF8))
            }
            GravSectionBox("ENVELOPE & ORBIT", Color(0xFFA78BFA), Modifier.weight(6f)) {
                for (i in 10..15) GKnob(i, Color(0xFFA78BFA))
            }
        }
    }
}

@Composable
internal fun GravSynthFull(ui: UiState, t: TrackUi, onClose: () -> Unit) {
    val bindCol = if (ui.modBind >= 0) MOD_COLORS[ui.modBind] else null
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(Modifier.width(820.dp).background(Color(0xFF070A12), RoundedCornerShape(10.dp)).border(1.5.dp, Color(0xFFF97316), RoundedCornerShape(10.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("✦ GRAVITATIONAL WAVE ENGINE · ${t.name}", color = Color(0xFFF97316), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Btn(L("Закрыть", "Close"), false, Modifier.width(72.dp).height(26.dp), Pal.orange) { onClose() }
            }
            GravSynthPanel(ui, t, bindCol, expanded = true)
        }
    }
}

@Composable
internal fun GravFxPanel(ui: UiState, t: TrackUi, slot: Int, p: FloatArray, bindCol: Color?) {
    var fxPreset by remember(t.id, slot) { mutableIntStateOf(0) }
    val presetName = remember(fxPreset) { Native.gravPresetName(370 + fxPreset) }
    fun selectFxPreset(idx: Int) {
        val c = idx.coerceIn(0, 49); fxPreset = c
        Native.c(Native.OP_FX_EXT, t.id, slot, 0, c.toFloat(), 0f)
        ui.scope.launch { kotlinx.coroutines.delay(50); ui.refreshTrack(t) }
    }
    Column(Modifier.fillMaxWidth().background(Color(0xFF070A12), RoundedCornerShape(6.dp)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Btn("◀", false, Modifier.size(22.dp), Color(0xFF38BDF8)) { selectFxPreset(if (fxPreset > 0) fxPreset - 1 else 49) }
            Box(Modifier.weight(1f).height(22.dp).background(Color(0xFF101726), RoundedCornerShape(3.dp)).border(1.dp, Color(0xFF263859), RoundedCornerShape(3.dp)).padding(horizontal = 6.dp), contentAlignment = Alignment.CenterStart) {
                Text("GravFX ${fxPreset + 1}/50 · $presetName", color = Color(0xFFE2E8F0), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Btn("▶", false, Modifier.size(22.dp), Color(0xFF38BDF8)) { selectFxPreset((fxPreset + 1) % 50) }
            val trig = p[4] >= 0.5f
            Btn(if (trig) "TRIG" else "LFO", trig, Modifier.width(44.dp).height(22.dp), Pal.orange) { ui.setFx(t, slot, 4, if (trig) 0f else 1f) }
        }
        GravSpacetimeCanvas(ui, t.id, slot, Modifier.fillMaxWidth().height(64.dp))
        GravSectionBox("LIGO SPACETIME INTERFEROMETER", Color(0xFF38BDF8), Modifier.fillMaxWidth()) {
            val names = Names.fxParams.getOrNull(28) ?: emptyList()
            for (i in 0..7) {
                val v = p[i]; val lbl = names.getOrElse(i) { "P$i" }
                val txt = if (i == 2) (if (v < 0.33f) "+ Plus" else if (v > 0.66f) "× Cross" else "+/× Mix") else "${(v * 100f).roundToInt()}%"
                Knob(lbl, v, txt, Color(0xFF38BDF8), { ui.setFx(t, slot, i, it) }, knob = 36.dp)
            }
        }
    }
}
