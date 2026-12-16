package com.example.novyra

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

@Composable
fun NovyraCallScreen(
    displayName: String,
    avatarUrl: String,
    status: String,
    error: String = "",
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onEnd: () -> Unit
) {
    val tone = remember { ToneGenerator(AudioManager.STREAM_RING, 65) }
    var seconds by remember { mutableIntStateOf(0) }

    DisposableEffect(tone) {
        onDispose {
            tone.stopTone()
            tone.release()
        }
    }

    LaunchedEffect(status) {
        seconds = 0
        tone.stopTone()
        when (status) {
            "incoming", "ringing", "calling" -> {
                while (true) {
                    tone.startTone(ToneGenerator.TONE_SUP_RINGTONE, 1150)
                    delay(2600)
                }
            }
            "connected" -> tone.startTone(ToneGenerator.TONE_PROP_ACK, 260)
            "ended", "error", "connection_lost" ->
                tone.startTone(ToneGenerator.TONE_PROP_NACK, 420)
        }
    }

    LaunchedEffect(status) {
        if (status == "connected") {
            while (true) {
                delay(1000)
                seconds++
            }
        }
    }

    val isIncoming = status == "incoming"
    val isTerminal = status == "ended" || status == "error" || status == "connection_lost"
    val subtitle = when (status) {
        "incoming" -> "ВХОДЯЩИЙ ЗВОНOК"
        "calling" -> "ПОДГОТОВКА ЗВОНКА"
        "ringing" -> "ВЫЗОВ • ОЖИДАНИЕ ОТВЕТА"
        "connecting" -> "СОЕДИНЯЕМ..."
        "connected" -> "На связи • ${formatCallDuration(seconds)}"
        "connection_lost" -> "СОЕДИНЕНИЕ ПРЕРВАНО"
        "ended" -> "ЗВОНОК ЗАВЕРШЁН"
        "error" -> "НЕ УДАЛОСЬ ПОЗВОНИТЬ"
        else -> "NOVYRA"
    }

    Dialog(
        onDismissRequest = { },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF211332), Color(0xFF100B19), Color(0xFF08060D))
                    )
                )
                .padding(horizontal = 28.dp, vertical = 34.dp)
        ) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(38.dp))
                Text(
                    "NOVYRA",
                    color = Color(0xFFCAA0FF),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 5.sp
                )
                Spacer(Modifier.weight(1f))

                Box(
                    Modifier
                        .size(154.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFB978FF), Color(0xFF7135C8), Color(0xFF38205B))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = "Аватар собеседника",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            displayName.take(1).uppercase().ifBlank { "N" },
                            color = Color.White,
                            fontSize = 62.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))
                Text(
                    displayName,
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    subtitle,
                    color = if (status == "connected") Color(0xFF78E3A4) else Color(0xFFC6B8D5),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.5.sp,
                    textAlign = TextAlign.Center
                )
                if (error.isNotBlank() && isTerminal) {
                    Spacer(Modifier.height(12.dp))
                    Text(error, color = Color(0xFFFFA0AA), fontSize = 13.sp, textAlign = TextAlign.Center)
                }

                Spacer(Modifier.weight(1f))

                if (isIncoming) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CallRoundButton(
                            symbol = "✕",
                            label = "Отклонить",
                            color = Color(0xFFE84C5B),
                            onClick = onReject
                        )
                        CallRoundButton(
                            symbol = "☎",
                            label = "Ответить",
                            color = Color(0xFF25B96A),
                            onClick = onAccept
                        )
                    }
                } else {
                    CallRoundButton(
                        symbol = if (isTerminal) "✓" else "☎",
                        label = if (isTerminal) "Закрыть" else "Завершить",
                        color = if (isTerminal) Color(0xFF686071) else Color(0xFFE84C5B),
                        onClick = onEnd
                    )
                }
                Spacer(Modifier.height(34.dp))
            }
        }
    }
}

@Composable
private fun CallRoundButton(
    symbol: String,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.layout.Box(
            Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Text(
                symbol,
                modifier = Modifier
                    .fillMaxSize()
                    .wrapContentSize()
                    .then(Modifier),
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold
            )
            androidx.compose.foundation.layout.Box(
                Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .background(Color.Transparent)
                    .noRippleClickable(onClick),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}

private fun Modifier.noRippleClickable(onClick: () -> Unit): Modifier =
    this.then(
        Modifier.clickableWithoutIndication(onClick)
    )

private fun Modifier.clickableWithoutIndication(onClick: () -> Unit): Modifier =
    androidx.compose.foundation.clickable(
        interactionSource = androidx.compose.foundation.interaction.MutableInteractionSource(),
        indication = null,
        onClick = onClick
    )

private fun formatCallDuration(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
