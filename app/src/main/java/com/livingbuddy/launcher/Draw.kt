package com.livingbuddy.launcher

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Everything the world contains, drawn in one pass on a transparent full-screen canvas. */
fun DrawScope.drawWorld(wd: BuddyWorld) {
    // time-travel rings + tint
    if (wd.timeFxT > 0f) {
        val p = 1f - wd.timeFxT / 2.2f
        drawRect(Color(0xFF3949AB).copy(alpha = 0.12f * sin(p * PI.toFloat())), Offset.Zero, size)
        for (i in 0..2) {
            val ph = (p + i * 0.18f) % 1f
            drawCircle(Color(0xFF80DEEA).copy(alpha = 1f - ph), ph * wd.basePx * 2.5f, wd.timeFxPos, style = Stroke(wd.basePx * 0.04f))
        }
    }
    // magic pencil drawings
    for (d in wd.drawings) {
        val a = min(1f, d.ttl)
        for (i in 1 until d.revealed) drawLine(d.color.copy(alpha = a), d.pts[i - 1], d.pts[i], wd.basePx * 0.04f, StrokeCap.Round)
    }
    for (b in wd.sims) b.doorAt?.let { drawDoor(it, b.doorKind, b.sizePx(wd.basePx), b.phase) }
    for (b in wd.sims.sortedBy { it.y }) {
        val hideRect = if (b.act == Act.Hide) b.iconTarget?.let { wd.plats[it] } else null
        val fingerPt = if (b.act == Act.Reach) wd.finger else null
        if (!wd.unityActive) {
            if (hideRect != null) {
                // hiding behind an icon: everything inside the icon rectangle is cut away, so he is "behind" it
                clipRect(hideRect.left, hideRect.top, hideRect.right, hideRect.bottom + wd.basePx * 0.25f, ClipOp.Difference) {
                    drawBuddy(b, wd.basePx, fingerPt)
                }
            } else drawBuddy(b, wd.basePx, fingerPt)
        }
        val icon = wd.carried[b.profile.id]?.let { wd.iconImages[it] }
        if (icon != null) {
            val sz = b.sizePx(wd.basePx)
            val isz = (sz * 0.42f).toInt().coerceAtLeast(8)
            drawImage(
                icon,
                dstOffset = IntOffset((b.x + b.facing * sz * 0.34f - isz / 2f).toInt(), (b.y - sz * 0.5f - isz / 2f).toInt()),
                dstSize = IntSize(isz, isz),
            )
        }
    }
    for (bm in wd.beams) {
        drawLine(bm.color.copy(alpha = min(1f, bm.ttl * 3f)), bm.a, bm.b, wd.basePx * 0.08f, StrokeCap.Round)
    }
    for (p in wd.projectiles) drawRocket(p, wd.basePx)
    for (p in wd.particles) {
        val a = (p.life / p.maxLife).coerceIn(0f, 1f)
        when (p.kind) {
            1 -> drawCircle(p.color.copy(alpha = a * 0.8f), p.size, Offset(p.x, p.y), style = Stroke(2.5f))
            2 -> drawRect(p.color.copy(alpha = a), Offset(p.x - p.size, p.y - p.size * 0.4f), Size(p.size * 2f, p.size * 0.8f))
            else -> drawCircle(p.color.copy(alpha = a), p.size, Offset(p.x, p.y))
        }
    }
    for ((id, bub) in wd.bubbles) {
        val b = wd.find(id) ?: continue
        drawBubble(b, bub, wd)
    }
}

private fun DrawScope.drawDoor(pos: Offset, kind: Int, s: Float, ph: Float) {
    if (kind == 0) {
        drawRoundRect(Color(0xFFFF80AB), Offset(pos.x - s * 0.22f, pos.y - s * 0.9f), Size(s * 0.44f, s * 0.9f), CornerRadius(s * 0.05f))
        drawRoundRect(Color(0xFFC2185B), Offset(pos.x - s * 0.22f, pos.y - s * 0.9f), Size(s * 0.44f, s * 0.9f), CornerRadius(s * 0.05f), style = Stroke(s * 0.03f))
        drawCircle(Color(0xFFFFD54F), s * 0.03f, Offset(pos.x + s * 0.13f, pos.y - s * 0.45f))
    } else {
        val pulse = 0.85f + 0.15f * sin(ph * 8f)
        drawOval(Color(0xFF29B6F6).copy(alpha = 0.8f), Offset(pos.x - s * 0.22f * pulse, pos.y - s * 0.9f), Size(s * 0.44f * pulse, s * 0.9f), style = Stroke(s * 0.06f))
        drawOval(Color(0xFFFF9800).copy(alpha = 0.6f), Offset(pos.x - s * 0.14f * pulse, pos.y - s * 0.78f), Size(s * 0.28f * pulse, s * 0.66f), style = Stroke(s * 0.04f))
    }
}

private fun DrawScope.drawRocket(p: Projectile, base: Float) {
    val ang = atan2(p.to.y - p.from.y, p.to.x - p.from.x) * 180f / PI.toFloat()
    val s = base * 0.32f
    withTransform({ rotate(ang, pivot = p.pos) }) {
        drawRoundRect(Color(0xFFE53935), Offset(p.pos.x - s / 2, p.pos.y - s * 0.16f), Size(s, s * 0.32f), CornerRadius(s * 0.15f))
        val nose = Path().apply {
            moveTo(p.pos.x + s / 2, p.pos.y - s * 0.16f)
            lineTo(p.pos.x + s * 0.8f, p.pos.y)
            lineTo(p.pos.x + s / 2, p.pos.y + s * 0.16f)
            close()
        }
        drawPath(nose, Color(0xFFFFEB3B))
        drawRect(Color(0xFF424242), Offset(p.pos.x - s / 2, p.pos.y - s * 0.26f), Size(s * 0.18f, s * 0.52f))
    }
}

private fun DrawScope.drawBubble(b: BuddySim, bub: Bubble, wd: BuddyWorld) {
    val sz = b.sizePx(wd.basePx)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        textSize = 13.dp.toPx()
    }
    val maxW = size.width * 0.6f
    val lines = ArrayList<String>()
    var cur = ""
    for (word in bub.text.split(" ")) {
        val test = if (cur.isEmpty()) word else "$cur $word"
        if (paint.measureText(test) > maxW && cur.isNotEmpty()) { lines.add(cur); cur = word } else cur = test
    }
    if (cur.isNotEmpty()) lines.add(cur)
    val lh = paint.textSize * 1.25f
    val pad = 8.dp.toPx()
    val bw = (lines.maxOfOrNull { paint.measureText(it) } ?: 0f) + pad * 2
    val bh = lines.size * lh + pad
    val left = (b.x - bw / 2).coerceIn(4f, size.width - bw - 4f)
    val top = (b.y - sz * 1.05f - bh - 6.dp.toPx()).coerceAtLeast(4f)
    val a = min(1f, bub.ttl * 2f)
    drawRoundRect(Color.White.copy(alpha = 0.95f * a), Offset(left, top), Size(bw, bh), CornerRadius(pad * 1.2f))
    val tail = Path().apply {
        moveTo(b.x - 6.dp.toPx(), top + bh)
        lineTo(b.x, top + bh + 7.dp.toPx())
        lineTo(b.x + 6.dp.toPx(), top + bh)
        close()
    }
    drawPath(tail, Color.White.copy(alpha = 0.95f * a))
    paint.alpha = (255 * a).toInt()
    lines.forEachIndexed { i, l -> drawContext.canvas.nativeCanvas.drawText(l, left + pad, top + pad * 0.5f + lh * (i + 0.85f), paint) }
}

/**
 * Procedural placeholder human (head, face, eyebrows, ears, hair, torso, arms, legs, shoes, backpack,
 * accessories, expressions). This is replaced by the real rigged 3D model when Unity is integrated.
 */
fun DrawScope.drawBuddy(b: BuddySim, base: Float, reachTo: Offset? = null) {
    val s = b.sizePx(base)
    val a = b.alpha.coerceIn(0f, 1f)
    if (a < 0.02f) return
    fun Color.al(): Color = if (b.isHolo) Color(0xFF00E5FF).copy(alpha = 0.8f * a) else copy(alpha = alpha * a)
    val ph = b.phase
    val sleeping = b.act == Act.Sleep
    val cx = s * 0.4f
    val feetY = s * 0.97f

    withTransform({
        translate(b.x - cx, b.y - feetY)
        scale(b.facing.toFloat(), 1f, pivot = Offset(cx, s / 2))
        if (b.act == Act.Sleep) rotate(80f, pivot = Offset(cx, feetY))
        if (b.act == Act.Fall) rotate(88f, pivot = Offset(cx, feetY))
    }) {
        drawHumanBody(b, s, a, reachTo)
    }

    // screen-space extras (not flipped / rotated)
    if (sleeping) {
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE; textSize = s * 0.16f
        }
        val dy = (ph * 20f) % 24f
        drawContext.canvas.nativeCanvas.drawText("Zzz", b.x + s * 0.1f, b.y - s * 0.55f - dy, paint)
    }
    if (b.flyKind == 2) {
        drawArc(Color(0xFFE53935).al(), 180f, 180f, true, Offset(b.x - s * 0.38f, b.y - s * 1.35f), Size(s * 0.76f, s * 0.5f))
        drawLine(Color(0xFF5D4037).al(), Offset(b.x, b.y - s * 1.1f), Offset(b.x, b.y - s * 0.85f), s * 0.02f)
    }
    if (b.flyKind == 3) {
        drawRoundRect(Color(0xFFFFC107).al(), Offset(b.x - s * 0.55f, b.y - s * 0.42f), Size(s * 1.1f, s * 0.3f), CornerRadius(s * 0.1f))
        drawRoundRect(Color(0xFFFF8F00).al(), Offset(b.x - s * 0.55f, b.y - s * 0.42f), Size(s * 1.1f, s * 0.3f), CornerRadius(s * 0.1f), style = Stroke(s * 0.02f))
        drawArc(Color(0xFF81D4FA).copy(alpha = 0.5f * a), 180f, 180f, true, Offset(b.x - s * 0.22f, b.y - s * 0.58f), Size(s * 0.44f, s * 0.3f))
        drawCircle(Color(0xFF263238).al(), s * 0.08f, Offset(b.x - s * 0.32f, b.y - s * 0.12f))
        drawCircle(Color(0xFF263238).al(), s * 0.08f, Offset(b.x + s * 0.32f, b.y - s * 0.12f))
        drawCircle(Color(0xFFFF7043).copy(alpha = (0.5f + 0.4f * abs(sin(ph * 20f))) * a), s * 0.05f, Offset(b.x - s * 0.58f, b.y - s * 0.28f))
    }
    if (b.holoT > 0f) {
        val hx = b.x + b.facing * s * 0.55f
        val hy2 = b.y - s * 0.95f
        drawRoundRect(Color(0xFF00E5FF).copy(alpha = 0.25f * a), Offset(hx - s * 0.28f, hy2 - s * 0.2f), Size(s * 0.56f, s * 0.4f), CornerRadius(s * 0.03f))
        drawRoundRect(Color(0xFF00E5FF).copy(alpha = 0.9f * a), Offset(hx - s * 0.28f, hy2 - s * 0.2f), Size(s * 0.56f, s * 0.4f), CornerRadius(s * 0.03f), style = Stroke(s * 0.012f))
        for (i in 0..3) {
            val wv = (0.3f + 0.6f * abs(sin(ph * 3f + i))) * s * 0.4f
            drawLine(Color(0xFF00E5FF).copy(alpha = 0.8f * a), Offset(hx - s * 0.22f, hy2 - s * 0.13f + i * s * 0.08f), Offset(hx - s * 0.22f + wv, hy2 - s * 0.13f + i * s * 0.08f), s * 0.012f)
        }
    }
    if (b.droneT > 0f) {
        val dx = b.x + cos(ph * 1.5f) * s * 0.8f
        val dy = b.y - s * 1.3f + sin(ph * 3f) * s * 0.05f
        drawCircle(Color(0xFF455A64).al(), s * 0.06f, Offset(dx, dy))
        val rot = sin(ph * 40f) * s * 0.1f
        drawLine(Color(0xFF90A4AE).al(), Offset(dx - s * 0.12f - rot * 0.2f, dy - s * 0.04f), Offset(dx + s * 0.12f + rot * 0.2f, dy - s * 0.04f), s * 0.015f)
        drawCircle(Color(0xFFFF1744).al(), s * 0.015f, Offset(dx, dy))
    }
}
