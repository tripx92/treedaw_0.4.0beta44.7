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
private val GRAV_BANK_COUNTS = intArrayOf(70, 70, 70, 60, 60, 40, 50)

@Composable
private fun GravSpacetimeCanvas(ui: UiState, trackId: Int, fxSlot: Int, modifier: Modifier = Modifier) {
    val tele = remember { FloatArray(8) }
    ui.tick
    val ok = remember(ui.tick, trackId, fxSlot) { Native.gravScope(trackId, fxSlot, tele) }
    val stage = if (ok) tele[1].roundToInt() else 0
    val hP = if (ok) tele[2] else 0.15f * sin(ui.tick * 0.08f)
    val hX = if (ok) tele[3] else 0.15f * cos(ui.tick * 0.08f)
    val rad = if (ok) tele[4].coerceIn(0.06f, 1f) else 0.55f
    val ang = if (ok) tele[5] else ui.tick * 0.09f
    val flash = if (ok) tele[6].coerceIn(0f, 1f) else 0f

    Box(modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFF070A12)).border(1.dp, if (flash > 0.25f) Pal.orange else Color(0xFF1F2A44), RoundedCornerShape(4.dp))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val cx = w * 0.5f; val cy = h * 0.5f
            val cols = 14; val rows = 8
            val gridColor = Color(0xFF284B8C).copy(alpha = 0.45f)
            fun warp(gx: Float, gy: Float): Offset {
                val dx = (gx - 0.5f) * 2f; val dy = (gy - 0.5f) * 2f
                val falloff = exp(-(dx * dx + dy * dy + 0.08f) * 1.4f)
                val wx = dx + (hP * dx + hX * dy) * 0.28f * falloff
                val wy = dy + (-hP * dy + hX * dx) * 0.28f * falloff
                return Offset(cx + wx * w * 0.48f, cy + wy * h * 0.48f)
            }
            for (r in 0..rows) {
                val path = Path(); val gy = r.toFloat() / rows
                for (c in 0..cols) { val pt = warp(c.toFloat() / cols, gy); if (c == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y) }
                drawPath(path, gridColor, style = Stroke(1.dp.toPx()))
            }
            for (c in 0..cols) {
                val path = Path(); val gx = c.toFloat() / cols
                for (r in 0..rows) { val pt = warp(gx, r.toFloat() / rows); if (r == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y) }
                drawPath(path, gridColor, style = Stroke(1.dp.toPx()))
            }
            val orbitR = min(w, h) * 0.34f * rad
            val b1 = Offset(cx + cos(ang) * orbitR, cy + sin(ang) * orbitR)
            val b2 = Offset(cx - cos(ang) * orbitR, cy - sin(ang) * orbitR)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF38BDF8).copy(alpha = 0.32f + flash * 0.4f), Color.Transparent), Offset(cx, cy), min(w, h) * 0.48f), min(w, h) * 0.48f, Offset(cx, cy))
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.35f), orbitR, Offset(cx, cy), style = Stroke(1.dp.toPx()))
            val bhR = (4.5f + flash * 4f).dp.toPx()
            drawCircle(Color(0xFFF97316).copy(alpha = 0.65f), bhR * 1.8f, b1); drawCircle(Color.Black, bhR, b1)
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.65f), bhR * 1.8f, b2); drawCircle(Color.Black, bhR, b2)
        }
        val badge = when { flash > 0.25f || stage == 2 -> "⚡ MERGER"; stage == 1 -> "INSPIRAL"; stage == 3 -> "RINGDOWN"; else -> "SPACETIME" }
        Text(badge, color = if (flash > 0.25f || stage == 2) Pal.orange else Color(0xFF7DD3FC), fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopEnd).padding(horizontal = 5.dp, vertical = 2.dp))
    }
}

@Composable
internal fun GravSynthPanel(ui: UiState, t: TrackUi, bindCol: Color?, expanded: Boolean = false) {
    var presetIdx by remember(t.id) { mutableIntStateOf(0) }
    val bank = remember(presetIdx) { Native.gravPresetBank(presetIdx).coerceIn(0, 5) }
    val presetName = remember(presetIdx) { Native.gravPresetName(presetIdx) }
    fun selectPreset(idx: Int) {
        val clamped = idx.coerceIn(0, 369)
        presetIdx = clamped
        Native.c(Native.OP_INST_SET, t.id, 16, 0, clamped.toFloat(), 0f)
        ui.scope.launch { kotlinx.coroutines.delay(50); ui.refreshTrack(t) }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Chooser(GRAV_SYNTH_BANKS, bank, { b -> selectPreset(GRAV_BANK_OFFSETS[b]) }, Modifier.width(126.dp))
            Btn("◀", false, Modifier.size(22.dp)) { selectPreset(if (presetIdx > 0) presetIdx - 1 else 369) }
            Box(Modifier.weight(1f).height(22.dp).background(Pal.panel2, RoundedCornerShape(2.dp)).border(1.dp, Pal.line, RoundedCornerShape(2.dp)).padding(horizontal = 6.dp), contentAlignment = Alignment.CenterStart) {
                Text("${presetIdx + 1}/370 · $presetName", color = Pal.text, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Btn("▶", false, Modifier.size(22.dp)) { selectPreset((presetIdx + 1) % 370) }
        }
        GravSpacetimeCanvas(ui, t.id, -1, Modifier.fillMaxWidth().height(if (expanded) 136.dp else 64.dp))
        val names = Names.instParams.getOrNull(13) ?: emptyList()
        for (row in 0..1) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                for (col in 0..7) {
                    val i = row * 8 + col; val v = t.cfg[25 + i]
                    val colAcc = if (i < 6) Pal.orange else if (i < 10) Pal.blue else Pal.green
                    Knob(names.getOrElse(i) { "P$i" }, v, "${(v * 100f).roundToInt()}%", colAcc, { ui.setInst(t, i, it) },
                        mods = ui.modsOn(t, 7, 0, i), bindColor = bindCol, bindDepth = if (ui.modBind >= 0) ui.routeDepth(t, ui.modBind, 7, 0, i) else 0f,
                        onBind = { d -> ui.bindRoute(t, ui.modBind, 7, 0, i, d) }, knob = if (expanded) 48.dp else 38.dp)
                }
            }
        }
    }
}

@Composable
internal fun GravSynthFull(ui: UiState, t: TrackUi, onClose: () -> Unit) {
    val bindCol = if (ui.modBind >= 0) MOD_COLORS[ui.modBind] else null
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(Modifier.width(760.dp).background(Pal.panel, RoundedCornerShape(8.dp)).border(1.dp, Pal.orange, RoundedCornerShape(8.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("GRAVITATIONAL WAVE ENGINE · ${t.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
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
        val c = idx.coerceIn(0, 49)
        fxPreset = c
        Native.c(Native.OP_FX_EXT, t.id, slot, 0, c.toFloat(), 0f)
        ui.scope.launch { kotlinx.coroutines.delay(50); ui.refreshTrack(t) }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Btn("◀", false, Modifier.size(22.dp)) { selectFxPreset(if (fxPreset > 0) fxPreset - 1 else 49) }
            Box(Modifier.weight(1f).height(22.dp).background(Pal.panel2, RoundedCornerShape(2.dp)).border(1.dp, Pal.line, RoundedCornerShape(2.dp)).padding(horizontal = 6.dp), contentAlignment = Alignment.CenterStart) {
                Text("GravFX ${fxPreset + 1}/50 · $presetName", color = Pal.text, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Btn("▶", false, Modifier.size(22.dp)) { selectFxPreset((fxPreset + 1) % 50) }
            val trig = p[4] >= 0.5f
            Btn(if (trig) "TRIG" else "LFO", trig, Modifier.width(44.dp).height(22.dp), Pal.orange) { ui.setFx(t, slot, 4, if (trig) 0f else 1f) }
        }
        GravSpacetimeCanvas(ui, t.id, slot, Modifier.fillMaxWidth().height(56.dp))
        val names = Names.fxParams.getOrNull(28) ?: emptyList()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (i in 0..7) {
                val v = p[i]; val lbl = names.getOrElse(i) { "P$i" }
                val txt = if (i == 2) (if (v < 0.33f) "+ Plus" else if (v > 0.66f) "× Cross" else "+/× Mix") else "${(v * 100f).roundToInt()}%"
                Knob(lbl, v, txt, Pal.yellow, { ui.setFx(t, slot, i, it) }, knob = 38.dp)
            }
        }
    }
}
