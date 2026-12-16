package com.example.novyra

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

private val novyraStickerCategoryNames = listOf(
    "Коты", "Собаки", "Еноты", "Обезьяны", "Иван Золо",
    "Михаил Литвин", "Мемы", "Эмоции", "Лягушки", "Игры"
)

private val stickerPalettes = listOf(
    listOf(Color(0xFFFFB45C), Color(0xFFFFD166), Color(0xFFFF8FAB), Color(0xFFB88CFF)),
    listOf(Color(0xFFB9825A), Color(0xFFE6B77A), Color(0xFF8DC9FF), Color(0xFFFFA6C8)),
    listOf(Color(0xFF9B8B82), Color(0xFFB5A69B), Color(0xFF7C91A8), Color(0xFFC5A0D8)),
    listOf(Color(0xFFB97852), Color(0xFFE0A36F), Color(0xFF8ED6B0), Color(0xFFFFC56D)),
    listOf(Color(0xFFB68CFF), Color(0xFFFF77B7), Color(0xFF7BDFFF), Color(0xFFFFC56D)),
    listOf(Color(0xFFFF785A), Color(0xFFFFB347), Color(0xFF8DABFF), Color(0xFF70E1C1)),
    listOf(Color(0xFF9B8CFF), Color(0xFFFF7E9D), Color(0xFF69D8D0), Color(0xFFFFC45C)),
    listOf(Color(0xFFFF8FB1), Color(0xFFFFC1D6), Color(0xFF9D8BFF), Color(0xFFFFD166)),
    listOf(Color(0xFF73D69B), Color(0xFF9CEB83), Color(0xFF55C9B0), Color(0xFFB8E986)),
    listOf(Color(0xFF7B9CFF), Color(0xFF9B7BFF), Color(0xFF54D6E8), Color(0xFFFFC45C))
)

fun novyraStickerMarker(categoryIndex: Int, stickerIndex: Int): String =
    "[[NOVYRA_STICKER:$categoryIndex:$stickerIndex]]"

@Composable
fun NovyraStickerOrText(text: String, modifier: Modifier = Modifier) {
    val match = Regex("""^\[\[NOVYRA_STICKER:(\d+):(\d+)\]\]$""").matchEntire(text)
    if (match == null) {
        Text(text, modifier = modifier, color = Color.White, fontSize = 14.sp)
        return
    }
    val category = match.groupValues[1].toIntOrNull() ?: -1
    val index = match.groupValues[2].toIntOrNull() ?: -1
    if (category !in novyraStickerCategoryNames.indices || index !in 0 until 10) {
        Text(text, modifier = modifier, color = Color.White, fontSize = 14.sp)
    } else {
        NovyraStickerArt(category, index, modifier = modifier.size(116.dp))
    }
}

@Composable
fun NovyraStickerPicker(
    onDismiss: () -> Unit,
    onStickerSelected: (Int, Int) -> Unit
) {
    var selectedCategory by remember { mutableIntStateOf(0) }
    Card(
        modifier = Modifier.fillMaxWidth().heightIn(max = 350.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF191324))
    ) {
        Column(Modifier.fillMaxWidth().padding(11.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("NOVYRA STICKERS", Modifier.weight(1f), color = Color(0xFFFFFAFF), fontSize = 14.sp)
                TextButton(onClick = onDismiss) { Text("Закрыть", color = Color(0xFFB978FF)) }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                novyraStickerCategoryNames.forEachIndexed { index, name ->
                    FilterChip(
                        selected = selectedCategory == index,
                        onClick = { selectedCategory = index },
                        label = { Text(name, fontSize = 11.sp) }
                    )
                }
            }
            Spacer(Modifier.height(9.dp))
            repeat(2) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    repeat(5) { column ->
                        val stickerIndex = row * 5 + column
                        Surface(
                            onClick = { onStickerSelected(selectedCategory, stickerIndex) },
                            modifier = Modifier.weight(1f).aspectRatio(1f),
                            shape = RoundedCornerShape(15.dp),
                            color = Color(0xFF090611)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                NovyraStickerArt(
                                    category = selectedCategory,
                                    index = stickerIndex,
                                    modifier = Modifier.fillMaxSize().padding(3.dp)
                                )
                            }
                        }
                    }
                }
                if (row == 0) Spacer(Modifier.height(7.dp))
            }
        }
    }
}

/**
 * Original vector sticker artwork. Every sticker is drawn locally with Compose Canvas:
 * no emoji glyphs, remote image URLs, or extra image libraries are required.
 */
@Composable
fun NovyraStickerArt(category: Int, index: Int, modifier: Modifier = Modifier) {
    val safeCategory = category.coerceIn(0, 9)
    val safeIndex = index.coerceIn(0, 9)
    val transition = rememberInfiniteTransition(label = "novyraSticker")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(850 + (safeIndex % 5) * 170),
            RepeatMode.Reverse
        ),
        label = "stickerMotion"
    )
    val wave = sin(phase * PI).toFloat()
    val palette = stickerPalettes[safeCategory]
    val main = palette[safeIndex % palette.size]
    val accent = palette[(safeIndex + 1) % palette.size]
    val ink = Color(0xFF30243D)

    Canvas(modifier) {
        val u = size.minDimension / 100f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val bounce = when (safeCategory) {
            1, 8 -> wave * 5f * u
            6 -> wave * 2f * u
            else -> wave * 3f * u
        }
        val tilt = when (safeCategory) {
            2, 5 -> wave * 8f
            7 -> wave * 3f
            else -> wave * 5f
        }

        // Every design gets a die-cut white sticker edge and a soft offset shadow.
        rotate(tilt, pivot = Offset(cx, cy)) {
            scale(0.94f + wave * 0.035f, 0.94f + wave * 0.035f, pivot = Offset(cx, cy)) {
                val silhouette = Path().apply {
                    when (safeCategory) {
                        0 -> { // Cat: pointed ears and round cheeks.
                            moveTo(cx - 34*u, cy - 7*u + bounce)
                            lineTo(cx - 31*u, cy - 35*u + bounce)
                            quadraticTo(cx - 17*u, cy - 31*u + bounce, cx - 8*u, cy - 25*u + bounce)
                            quadraticTo(cx, cy - 29*u + bounce, cx + 8*u, cy - 25*u + bounce)
                            quadraticTo(cx + 18*u, cy - 32*u + bounce, cx + 31*u, cy - 35*u + bounce)
                            lineTo(cx + 34*u, cy - 7*u + bounce)
                            quadraticTo(cx + 40*u, cy + 30*u + bounce, cx, cy + 34*u + bounce)
                            quadraticTo(cx - 40*u, cy + 30*u + bounce, cx - 34*u, cy - 7*u + bounce)
                            close()
                        }
                        8 -> { // Frog: broad low body with two eye stalks.
                            moveTo(cx - 34*u, cy - 7*u + bounce)
                            quadraticTo(cx - 36*u, cy - 28*u + bounce, cx - 18*u, cy - 22*u + bounce)
                            quadraticTo(cx, cy - 31*u + bounce, cx + 18*u, cy - 22*u + bounce)
                            quadraticTo(cx + 36*u, cy - 28*u + bounce, cx + 34*u, cy - 7*u + bounce)
                            quadraticTo(cx + 37*u, cy + 30*u + bounce, cx, cy + 31*u + bounce)
                            quadraticTo(cx - 37*u, cy + 30*u + bounce, cx - 34*u, cy - 7*u + bounce)
                            close()
                        }
                        6 -> { // Meme: spiky comic burst.
                            for (i in 0 until 16) {
                                val angle = (i * 22.5 - 90.0) * PI / 180.0
                                val radius = if (i % 2 == 0) 38.0 else 31.0
                                val x = cx + kotlin.math.cos(angle).toFloat() * radius.toFloat() * u
                                val y = cy + kotlin.math.sin(angle).toFloat() * radius.toFloat() * u + bounce
                                if (i == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            close()
                        }
                        7 -> { // Emotion: heart silhouette.
                            moveTo(cx, cy + 34*u + bounce)
                            cubicTo(cx - 48*u, cy + 5*u + bounce, cx - 39*u, cy - 34*u + bounce, cx - 13*u, cy - 29*u + bounce)
                            cubicTo(cx - 2*u, cy - 27*u + bounce, cx, cy - 17*u + bounce, cx, cy - 17*u + bounce)
                            cubicTo(cx + 4*u, cy - 35*u + bounce, cx + 40*u, cy - 37*u + bounce, cx + 43*u, cy - 7*u + bounce)
                            cubicTo(cx + 45*u, cy + 12*u + bounce, cx + 20*u, cy + 28*u + bounce, cx, cy + 34*u + bounce)
                            close()
                        }
                        9 -> { // Game controller.
                            moveTo(cx - 36*u, cy - 15*u + bounce)
                            quadraticTo(cx - 42*u, cy - 29*u + bounce, cx - 27*u, cy - 29*u + bounce)
                            lineTo(cx + 27*u, cy - 29*u + bounce)
                            quadraticTo(cx + 42*u, cy - 29*u + bounce, cx + 36*u, cy - 15*u + bounce)
                            lineTo(cx + 30*u, cy + 23*u + bounce)
                            quadraticTo(cx + 25*u, cy + 35*u + bounce, cx + 14*u, cy + 25*u + bounce)
                            lineTo(cx - 14*u, cy + 25*u + bounce)
                            quadraticTo(cx - 25*u, cy + 35*u + bounce, cx - 30*u, cy + 23*u + bounce)
                            close()
                        }
                        else -> { // Dog, raccoon, monkey and creator-reaction mascots.
                            addOval(androidx.compose.ui.geometry.Rect(
                                cx - 34*u, cy - 31*u + bounce,
                                cx + 34*u, cy + 34*u + bounce
                            ))
                        }
                    }
                }

                // Shadow, thick white sticker contour, then the colored cut-out.
                drawPath(
                    silhouette,
                    Color.Black.copy(alpha = 0.22f),
                    style = Stroke(width = 13*u)
                )
                drawPath(silhouette, Color.White)
                drawPath(silhouette, Brush.linearGradient(listOf(main, accent)))

                // Category-specific silhouettes and accessories.
                when (safeCategory) {
                    0 -> { // Cat ears, inner ear triangles and whiskers.
                        val ear = Path().apply {
                            moveTo(cx - 27*u, cy - 24*u + bounce)
                            lineTo(cx - 30*u, cy - 39*u + bounce)
                            lineTo(cx - 12*u, cy - 28*u + bounce)
                            close()
                            moveTo(cx + 27*u, cy - 24*u + bounce)
                            lineTo(cx + 30*u, cy - 39*u + bounce)
                            lineTo(cx + 12*u, cy - 28*u + bounce)
                            close()
                        }
                        drawPath(ear, main)
                        drawLine(ink, Offset(cx - 20*u, cy + 9*u + bounce), Offset(cx - 37*u, cy + 5*u + bounce), 1.5f*u)
                        drawLine(ink, Offset(cx + 20*u, cy + 9*u + bounce), Offset(cx + 37*u, cy + 5*u + bounce), 1.5f*u)
                    }
                    1 -> { // Puppy: floppy ears and muzzle.
                        drawOval(main, androidx.compose.ui.geometry.Rect(cx - 39*u, cy - 19*u + bounce, cx - 21*u, cy + 16*u + bounce))
                        drawOval(main, androidx.compose.ui.geometry.Rect(cx + 21*u, cy - 19*u + bounce, cx + 39*u, cy + 16*u + bounce))
                        drawOval(Color(0xFFFFE6D0), androidx.compose.ui.geometry.Rect(cx - 17*u, cy + 7*u + bounce, cx + 17*u, cy + 27*u + bounce))
                    }
                    2 -> { // Raccoon: dark eye mask and striped tail.
                        drawRoundRect(ink.copy(alpha = .88f), Offset(cx - 28*u, cy - 8*u + bounce), Size(56*u, 16*u), CornerRadius(8*u))
                        drawCircle(Color.White, 2*u, Offset(cx - 12*u, cy - 1*u + bounce))
                        drawCircle(Color.White, 2*u, Offset(cx + 12*u, cy - 1*u + bounce))
                        val tail = Path().apply {
                            moveTo(cx + 26*u, cy + 20*u + bounce)
                            quadraticTo(cx + 48*u, cy + 30*u + bounce, cx + 37*u, cy + 39*u + bounce)
                            quadraticTo(cx + 27*u, cy + 43*u + bounce, cx + 22*u, cy + 29*u + bounce)
                        }
                        drawPath(tail, main, style = Stroke(width = 8*u))
                        drawLine(Color.White, Offset(cx + 31*u, cy + 29*u + bounce), Offset(cx + 38*u, cy + 31*u + bounce), 3*u)
                    }
                    3 -> { // Monkey: oversized ears and a warm muzzle.
                        drawCircle(main, 11*u, Offset(cx - 34*u, cy - 5*u + bounce))
                        drawCircle(main, 11*u, Offset(cx + 34*u, cy - 5*u + bounce))
                        drawOval(Color(0xFFFFD1A8), androidx.compose.ui.geometry.Rect(cx - 19*u, cy + 7*u + bounce, cx + 19*u, cy + 28*u + bounce))
                    }
                    4 -> { // Creator reaction pack: headphones + microphone, not a fake portrait.
                        drawArc(ink, 180f, 180f, false, Offset(cx - 29*u, cy - 39*u + bounce), Size(58*u, 52*u), style = Stroke(5*u))
                        drawRoundRect(Color(0xFF29243A), Offset(cx - 36*u, cy - 9*u + bounce), Size(9*u, 25*u), CornerRadius(4*u))
                        drawRoundRect(Color(0xFF29243A), Offset(cx + 27*u, cy - 9*u + bounce), Size(9*u, 25*u), CornerRadius(4*u))
                        drawLine(Color(0xFF29243A), Offset(cx + 28*u, cy + 20*u + bounce), Offset(cx + 37*u, cy + 29*u + bounce), 3*u)
                        drawCircle(Color(0xFFFFE58A), 4*u, Offset(cx + 38*u, cy + 30*u + bounce))
                    }
                    5 -> { // High-energy challenge/reaction pack: lightning bolt badge.
                        val bolt = Path().apply {
                            moveTo(cx + 25*u, cy - 35*u + bounce)
                            lineTo(cx + 9*u, cy - 12*u + bounce)
                            lineTo(cx + 21*u, cy - 12*u + bounce)
                            lineTo(cx + 5*u, cy + 8*u + bounce)
                            lineTo(cx + 13*u, cy - 3*u + bounce)
                            lineTo(cx + 2*u, cy - 3*u + bounce)
                            close()
                        }
                        drawPath(bolt, Color(0xFFFFE36E))
                    }
                    6 -> { // Meme burst: little comic impact lines.
                        repeat(4) { i ->
                            val x = cx + (if (i % 2 == 0) -1 else 1) * (37 + i * 2) * u
                            val y = cy + (-15 + i * 10) * u + bounce
                            drawLine(Color.White, Offset(x, y), Offset(x + (if (i % 2 == 0) -1 else 1) * 7*u, y - 7*u), 2*u)
                        }
                    }
                    7 -> { // Emotion: small floating tear/heart/sparkle changes by index.
                        if (safeIndex % 3 == 0) {
                            drawCircle(Color(0xFF79DFFF), 5*u, Offset(cx + 27*u, cy - 22*u + bounce))
                        } else if (safeIndex % 3 == 1) {
                            drawCircle(Color(0xFFFFE58A), 5*u, Offset(cx - 29*u, cy - 22*u + bounce))
                        } else {
                            drawCircle(Color(0xFFFF8FB1), 5*u, Offset(cx + 29*u, cy - 22*u + bounce))
                        }
                    }
                    8 -> { // Frog: raised eye bumps.
                        drawCircle(Color.White, 10*u, Offset(cx - 17*u, cy - 22*u + bounce))
                        drawCircle(Color.White, 10*u, Offset(cx + 17*u, cy - 22*u + bounce))
                    }
                    9 -> { // Gamepad buttons and D-pad.
                        drawCircle(Color(0xFFFF8DAB), 4*u, Offset(cx + 20*u, cy - 10*u + bounce))
                        drawCircle(Color(0xFF83E6FF), 4*u, Offset(cx + 29*u, cy + 1*u + bounce))
                        drawRoundRect(ink, Offset(cx - 27*u, cy - 5*u + bounce), Size(18*u, 5*u), CornerRadius(2*u))
                        drawRoundRect(ink, Offset(cx - 20.5f*u, cy - 11*u + bounce), Size(5*u, 17*u), CornerRadius(2*u))
                    }
                }

                // Faces have genuinely different expressions instead of the same two-dot face.
                val eyeY = cy - 2*u + bounce
                val eyeGap = if (safeIndex % 2 == 0) 12f else 15f
                if (safeIndex % 5 == 0) {
                    drawCircle(ink, 3.4f*u, Offset(cx - eyeGap*u, eyeY))
                    drawCircle(ink, 3.4f*u, Offset(cx + eyeGap*u, eyeY))
                } else if (safeIndex % 5 == 1) {
                    drawLine(ink, Offset(cx - (eyeGap+4)*u, eyeY), Offset(cx - (eyeGap-3)*u, eyeY - 2*u), 2.8f*u)
                    drawCircle(ink, 3.2f*u, Offset(cx + eyeGap*u, eyeY))
                } else if (safeIndex % 5 == 2) {
                    drawCircle(ink, 3.2f*u, Offset(cx - eyeGap*u, eyeY))
                    drawCircle(ink, 3.2f*u, Offset(cx + eyeGap*u, eyeY))
                    drawCircle(Color.White, 1.2f*u, Offset(cx - (eyeGap-1)*u, eyeY - 1.2f*u))
                    drawCircle(Color.White, 1.2f*u, Offset(cx + (eyeGap-1)*u, eyeY - 1.2f*u))
                } else if (safeIndex % 5 == 3) {
                    drawCircle(ink, 3.4f*u, Offset(cx - eyeGap*u, eyeY))
                    drawCircle(ink, 3.4f*u, Offset(cx + eyeGap*u, eyeY))
                    drawLine(ink, Offset(cx - 5*u, cy - 13*u + bounce), Offset(cx + 5*u, cy - 13*u + bounce), 2*u)
                } else {
                    drawCircle(ink, 3.5f*u, Offset(cx - eyeGap*u, eyeY))
                    drawCircle(ink, 3.5f*u, Offset(cx + eyeGap*u, eyeY))
                }

                // Mouth and cheek marks vary across all ten designs.
                val mouth = Path().apply {
                    when (safeIndex % 4) {
                        0 -> {
                            moveTo(cx - 6*u, cy + 13*u + bounce)
                            quadraticTo(cx, cy + 23*u + bounce, cx + 6*u, cy + 13*u + bounce)
                        }
                        1 -> {
                            moveTo(cx - 6*u, cy + 17*u + bounce)
                            lineTo(cx + 6*u, cy + 17*u + bounce)
                        }
                        2 -> {
                            moveTo(cx - 5*u, cy + 13*u + bounce)
                            quadraticTo(cx, cy + 18*u + bounce, cx + 5*u, cy + 13*u + bounce)
                        }
                        else -> {
                            moveTo(cx - 4*u, cy + 13*u + bounce)
                            quadraticTo(cx, cy + 24*u + bounce, cx + 7*u, cy + 12*u + bounce)
                        }
                    }
                }
                drawPath(mouth, ink, style = Stroke(width = 2.6f*u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                if (safeCategory != 7 && safeCategory != 9) {
                    drawCircle(Color(0xFFFF789C).copy(alpha = .72f), 4*u, Offset(cx - 22*u, cy + 9*u + bounce))
                    drawCircle(Color(0xFFFF789C).copy(alpha = .72f), 4*u, Offset(cx + 22*u, cy + 9*u + bounce))
                }

                // Individual animated detail: tongue, sweat, star or pulse.
                when (safeIndex % 4) {
                    0 -> drawCircle(Color(0xFFFFE58A), 3.5f*u, Offset(cx + 37*u, cy - 29*u - wave*3*u))
                    1 -> {
                        drawCircle(Color(0xFF78DFFF), 3*u, Offset(cx - 37*u, cy - 23*u + wave*3*u))
                    }
                    2 -> {
                        drawLine(Color.White, Offset(cx + 34*u, cy + 20*u), Offset(cx + 39*u, cy + 14*u - wave*3*u), 2*u)
                        drawLine(Color.White, Offset(cx + 39*u, cy + 14*u - wave*3*u), Offset(cx + 44*u, cy + 20*u), 2*u)
                    }
                    else -> drawCircle(accent, 3*u, Offset(cx - 38*u, cy + 25*u - wave*2*u))
                }
            }
        }
    }
}
