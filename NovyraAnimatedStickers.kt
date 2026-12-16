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
    val transition = rememberInfiniteTransition(label = "novyraSticker")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1450 + (index % 4) * 170), RepeatMode.Reverse),
        label = "stickerMotion"
    )
    val bob = sin(phase * 2f * PI).toFloat()
    val palette = stickerPalettes[category.coerceIn(0, 9)]
    val body = palette[index % palette.size]
    val accent = palette[(index + 1) % palette.size]
    val dark = Color(0xFF30243D)
    Canvas(modifier) {
        val unit = size.minDimension / 100f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val bounce = bob * size.height * 0.035f
        val tilt = bob * 5.5f
        rotate(tilt, pivot = Offset(cx, cy)) {
            scale(0.94f + (0.025f * bob), 0.94f + (0.025f * bob), pivot = Offset(cx, cy)) {
                // Soft sticker shadow and white die-cut border.
                drawRoundRect(
                    Color.Black.copy(alpha = 0.20f),
                    Offset(cx - 36f * unit, cy - 30f * unit + bounce + 5f * unit),
                    Size(72f * unit, 68f * unit),
                    CornerRadius(25f * unit)
                )
                drawRoundRect(
                    Color.White,
                    Offset(cx - 38f * unit, cy - 35f * unit + bounce),
                    Size(76f * unit, 72f * unit),
                    CornerRadius(27f * unit)
                )
                // Ears / top silhouette vary by character family.
                val earY = cy - 25f * unit + bounce
                when (category) {
                    0, 1, 2, 3 -> {
                        val leftEar = Path().apply {
                            moveTo(cx - 25f * unit, earY + 9f * unit)
                            lineTo(cx - 31f * unit, earY - 18f * unit)
                            lineTo(cx - 8f * unit, earY - 5f * unit)
                            close()
                        }
                        val rightEar = Path().apply {
                            moveTo(cx + 25f * unit, earY + 9f * unit)
                            lineTo(cx + 31f * unit, earY - 18f * unit)
                            lineTo(cx + 8f * unit, earY - 5f * unit)
                            close()
                        }
                        drawPath(leftEar, body)
                        drawPath(rightEar, body)
                        drawCircle(accent, 5f * unit, Offset(cx - 24f * unit, earY - 5f * unit))
                        drawCircle(accent, 5f * unit, Offset(cx + 24f * unit, earY - 5f * unit))
                    }
                    else -> {
                        drawCircle(body, 9f * unit, Offset(cx - 22f * unit, earY + 2f * unit))
                        drawCircle(body, 9f * unit, Offset(cx + 22f * unit, earY + 2f * unit))
                    }
                }
                // Main character body.
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(body, accent)),
                    topLeft = Offset(cx - 32f * unit, cy - 27f * unit + bounce),
                    size = Size(64f * unit, 62f * unit),
                    cornerRadius = CornerRadius(if (category == 8) 22f * unit else 25f * unit)
                )
                // Raccoon mask, frog eye bumps, and monkey muzzle.
                if (category == 2) {
                    drawRoundRect(dark.copy(alpha = .82f), Offset(cx - 27f * unit, cy - 5f * unit + bounce), Size(54f * unit, 18f * unit), CornerRadius(9f * unit))
                }
                if (category == 8) {
                    drawCircle(Color.White, 10f * unit, Offset(cx - 16f * unit, cy - 23f * unit + bounce))
                    drawCircle(Color.White, 10f * unit, Offset(cx + 16f * unit, cy - 23f * unit + bounce))
                }
                if (category == 3) {
                    drawRoundRect(accent.copy(alpha = .9f), Offset(cx - 18f * unit, cy + 6f * unit + bounce), Size(36f * unit, 19f * unit), CornerRadius(10f * unit))
                }
                // Eyes with highlights.
                val eyeY = cy - 1f * unit + bounce
                val eyeOffset = if (index % 3 == 0) 12f else 10f
                drawCircle(dark, 3.2f * unit, Offset(cx - eyeOffset * unit, eyeY))
                drawCircle(dark, 3.2f * unit, Offset(cx + eyeOffset * unit, eyeY))
                drawCircle(Color.White, 1.1f * unit, Offset(cx - (eyeOffset + 1f) * unit, eyeY - 1.2f * unit))
                drawCircle(Color.White, 1.1f * unit, Offset(cx + (eyeOffset - 1f) * unit, eyeY - 1.2f * unit))
                // Cheeks.
                drawCircle(Color(0xFFFF789C).copy(alpha = .65f), 5f * unit, Offset(cx - 20f * unit, cy + 9f * unit + bounce))
                drawCircle(Color(0xFFFF789C).copy(alpha = .65f), 5f * unit, Offset(cx + 20f * unit, cy + 9f * unit + bounce))
                // Different mouth moods.
                val mouth = Path().apply {
                    if (index % 4 == 0) {
                        moveTo(cx - 5f * unit, cy + 13f * unit + bounce)
                        quadraticTo(cx, cy + 22f * unit + bounce, cx + 6f * unit, cy + 13f * unit + bounce)
                    } else if (index % 4 == 1) {
                        moveTo(cx - 5f * unit, cy + 17f * unit + bounce)
                        lineTo(cx + 5f * unit, cy + 17f * unit + bounce)
                    } else {
                        moveTo(cx - 6f * unit, cy + 14f * unit + bounce)
                        quadraticTo(cx, cy + 20f * unit + bounce, cx + 6f * unit, cy + 14f * unit + bounce)
                    }
                }
                drawPath(mouth, dark, style = Stroke(width = 2.4f * unit))
                // Floating sparkle accents, moving in a small orbit.
                val sparkleY = cy - (39f + bob * 4f) * unit
                drawCircle(Color(0xFFFFE58A), 4f * unit, Offset(cx + 38f * unit, sparkleY))
                drawCircle(Color.White, 2.5f * unit, Offset(cx - 39f * unit, cy + 28f * unit - bounce))
                drawCircle(accent, 3f * unit, Offset(cx + 36f * unit, cy + 28f * unit - bounce))
                // Tiny category badge / accessory.
                when (category) {
                    4, 5, 6 -> {
                        drawRoundRect(Color(0xFFFFD66E), Offset(cx - 12f * unit, cy - 34f * unit + bounce), Size(24f * unit, 9f * unit), CornerRadius(4f * unit))
                        drawCircle(Color.White, 2f * unit, Offset(cx, cy - 29.5f * unit + bounce))
                    }
                    9 -> {
                        drawRoundRect(Color(0xFF282D55), Offset(cx - 15f * unit, cy + 25f * unit + bounce), Size(30f * unit, 7f * unit), CornerRadius(3f * unit))
                        drawCircle(Color(0xFF78F0FF), 2f * unit, Offset(cx, cy + 28.5f * unit + bounce))
                    }
                }
            }
        }
    }
}
