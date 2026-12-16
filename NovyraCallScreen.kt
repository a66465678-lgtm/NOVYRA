package com.example.novyra

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
    onEnd: () -> Unit,
    onToggleMicrophone: (Boolean) -> Unit = {},
    onToggleSpeaker: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val tone = remember { ToneGenerator(AudioManager.STREAM_RING, 55) }
    var seconds by remember { mutableIntStateOf(0) }

    // На стороне получателя используем системную мелодию звонка устройства.
    // Она зациклена и прекращается при ответе, отклонении или отмене вызова.
    DisposableEffect(status, context) {
        var ringtonePlayer: MediaPlayer? = null

        if (status == "incoming") {
            val ringtoneUri =
                RingtoneManager.getActualDefaultRingtoneUri(
                    context,
                    RingtoneManager.TYPE_RINGTONE
                ) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

            if (ringtoneUri != null) {
                try {
                    ringtonePlayer = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        setDataSource(context, ringtoneUri)
                        isLooping = true
                        setOnPreparedListener { player ->
                            try {
                                player.start()
                            } catch (_: IllegalStateException) {
                            }
                        }
                        setOnErrorListener { player, _, _ ->
                            try {
                                player.release()
                            } catch (_: Exception) {
                            }
                            true
                        }
                        prepareAsync()
                    }
                } catch (_: Exception) {
                    ringtonePlayer?.release()
                    ringtonePlayer = null
                }
            }
        }

        onDispose {
            ringtonePlayer?.let { player ->
                try {
                    player.setOnPreparedListener(null)
                    player.setOnErrorListener(null)
                    player.release()
                } catch (_: Exception) {
                }
            }
        }
    }
    var microphoneEnabled by remember { mutableStateOf(true) }
    var speakerEnabled by remember { mutableStateOf(false) }

    DisposableEffect(tone) {
        onDispose { tone.stopTone(); tone.release() }
    }

    LaunchedEffect(status) {
        seconds = 0
        tone.stopTone()
        when (status) {
            // Для входящего вызова играет системная мелодия через MediaPlayer.
            "incoming" -> Unit
            // Вызывающий слышит сигнал ожидания ответа.
            "ringing", "calling" -> while (true) {
                tone.startTone(ToneGenerator.TONE_SUP_RINGTONE, 1150)
                delay(2600)
            }
            "connected" -> tone.startTone(ToneGenerator.TONE_PROP_ACK, 220)
            "ended", "error", "connection_lost" ->
                tone.startTone(ToneGenerator.TONE_PROP_NACK, 350)
        }
    }

    LaunchedEffect(status) {
        if (status == "connected") while (true) {
            delay(1000)
            seconds++
        }
    }

    val incoming = status == "incoming"
    val connected = status == "connected"
    val terminal = status == "ended" || status == "error" || status == "connection_lost"
    val subtitle = when (status) {
        "incoming" -> "Входящий аудиозвонок"
        "calling" -> "Подготовка звонка…"
        "ringing" -> "Вызов • ожидание ответа"
        "connecting" -> "Соединяем…"
        "connected" -> "%02d:%02d".format(seconds / 60, seconds % 60)
        "connection_lost" -> "Соединение прервано"
        "ended" -> "Звонок завершён"
        "error" -> "Не удалось выполнить звонок"
        else -> "NOVYRA"
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF211332), Color(0xFF100B19), Color(0xFF08060D)))
            ).padding(horizontal = 28.dp, vertical = 28.dp)
        ) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(36.dp))
                Text("NOVYRA", color = Color(0xFFCAA0FF), fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
                Spacer(Modifier.weight(1f))

                Box(
                    Modifier.size(142.dp).clip(CircleShape).background(
                        Brush.linearGradient(listOf(Color(0xFFB978FF), Color(0xFF7135C8), Color(0xFF38205B)))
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
                        Text(displayName.take(1).uppercase().ifBlank { "N" },
                            color = Color.White, fontSize = 58.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(26.dp))
                Text(displayName, color = Color.White, fontSize = 26.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Text(subtitle,
                    color = if (connected) Color(0xFF78E3A4) else Color(0xFFC6B8D5),
                    fontSize = if (connected) 22.sp else 13.sp,
                    fontWeight = if (connected) FontWeight.Medium else FontWeight.SemiBold,
                    textAlign = TextAlign.Center)
                if (error.isNotBlank() && terminal) {
                    Spacer(Modifier.height(12.dp))
                    Text(error, color = Color(0xFFFFA0AA), fontSize = 13.sp, textAlign = TextAlign.Center)
                }

                Spacer(Modifier.weight(1f))
                when {
                    incoming -> Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CallActionButton("Отклонить", Color(0xFFE84C5B), onReject) {
                            HandsetIcon(Modifier.size(30.dp), Color.White, true)
                        }
                        CallActionButton("Ответить", Color(0xFF25B96A), onAccept) {
                            HandsetIcon(Modifier.size(30.dp), Color.White)
                        }
                    }
                    connected -> Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(62.dp).clip(CircleShape)
                                    .background(if (microphoneEnabled) Color(0xFF30263D) else Color(0xFF5A3540))
                                    .clickable {
                                        microphoneEnabled = !microphoneEnabled
                                        onToggleMicrophone(microphoneEnabled)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                MicrophoneIcon(Modifier.size(24.dp), Color.White, !microphoneEnabled)
                            }
                            Spacer(Modifier.height(9.dp))
                            Text(if (microphoneEnabled) "Микрофон" else "Выключен",
                                color = Color.White, fontSize = 11.sp)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(62.dp).clip(CircleShape)
                                    .background(if (speakerEnabled) Color(0xFF65418A) else Color(0xFF30263D))
                                    .clickable {
                                        speakerEnabled = !speakerEnabled
                                        onToggleSpeaker(speakerEnabled)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                SpeakerIcon(Modifier.size(25.dp), Color.White, speakerEnabled)
                            }
                            Spacer(Modifier.height(9.dp))
                            Text(if (speakerEnabled) "Громкая" else "Динамик",
                                color = if (speakerEnabled) Color(0xFFD8B5FF) else Color.White,
                                fontSize = 11.sp)
                        }

                        CallActionButton("Завершить", Color(0xFFE84C5B), onEnd) {
                            HandsetIcon(Modifier.size(30.dp), Color.White, true)
                        }
                    }
                    else -> CallActionButton(if (terminal) "В чат" else "Завершить",
                        Color(0xFFE84C5B), onEnd) {
                        HandsetIcon(Modifier.size(32.dp), Color.White, true)
                    }
                }
                Spacer(Modifier.height(42.dp))
            }
        }
    }
}

@Composable
private fun CallActionButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(76.dp).clip(CircleShape).background(color).clickable(onClick = onClick),
            contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.height(10.dp))
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun HandsetIcon(modifier: Modifier, color: Color, hangUp: Boolean = false) {
    Canvas(modifier) {
        val p = Path().apply {
            moveTo(size.width*.19f, size.height*.27f)
            cubicTo(size.width*.12f,size.height*.18f,size.width*.16f,size.height*.10f,size.width*.25f,size.height*.08f)
            lineTo(size.width*.36f,size.height*.06f)
            cubicTo(size.width*.42f,size.height*.05f,size.width*.45f,size.height*.10f,size.width*.45f,size.height*.16f)
            lineTo(size.width*.44f,size.height*.31f)
            cubicTo(size.width*.43f,size.height*.38f,size.width*.38f,size.height*.41f,size.width*.32f,size.height*.39f)
            cubicTo(size.width*.39f,size.height*.57f,size.width*.52f,size.height*.70f,size.width*.69f,size.height*.76f)
            cubicTo(size.width*.68f,size.height*.69f,size.width*.71f,size.height*.64f,size.width*.78f,size.height*.63f)
            lineTo(size.width*.91f,size.height*.65f)
            cubicTo(size.width*.97f,size.height*.66f,size.width*.99f,size.height*.71f,size.width*.97f,size.height*.78f)
            lineTo(size.width*.94f,size.height*.89f)
            cubicTo(size.width*.92f,size.height*.98f,size.width*.84f,size.height*1.01f,size.width*.75f,size.height*.98f)
            cubicTo(size.width*.43f,size.height*.88f,size.width*.13f,size.height*.57f,size.width*.19f,size.height*.27f)
            close()
        }
        if (hangUp) {
            rotate(135f, pivot = center) { drawPath(p, color) }
        } else drawPath(p, color)
    }
}

@Composable
private fun MicrophoneIcon(modifier: Modifier, color: Color, muted: Boolean) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawLine(color, Offset(w*.5f,h*.08f), Offset(w*.5f,h*.57f), w*.16f, cap=StrokeCap.Round)
        drawArc(color, 0f, 180f, false, Offset(w*.22f,h*.24f), Size(w*.56f,h*.52f),
            style=Stroke(width=w*.11f, cap=StrokeCap.Round))
        drawLine(color, Offset(w*.5f,h*.76f), Offset(w*.5f,h*.94f), w*.10f, cap=StrokeCap.Round)
        drawLine(color, Offset(w*.30f,h*.94f), Offset(w*.70f,h*.94f), w*.10f, cap=StrokeCap.Round)
        if (muted) {
            drawCircle(
                color = Color(0xFFFF7180),
                radius = w * 0.48f,
                center = Offset(w * 0.5f, h * 0.5f),
                style = Stroke(width = w * 0.075f)
            )
            drawLine(
                color = Color(0xFFFF7180),
                start = Offset(w * 0.12f, h * 0.12f),
                end = Offset(w * 0.88f, h * 0.88f),
                strokeWidth = w * 0.12f,
                cap = StrokeCap.Round
            )
        }
    }
}


@Composable
private fun SpeakerIcon(modifier: Modifier, color: Color, enabled: Boolean) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val speaker = Path().apply {
            moveTo(w * 0.12f, h * 0.38f)
            lineTo(w * 0.32f, h * 0.38f)
            lineTo(w * 0.58f, h * 0.17f)
            lineTo(w * 0.58f, h * 0.83f)
            lineTo(w * 0.32f, h * 0.62f)
            lineTo(w * 0.12f, h * 0.62f)
            close()
        }
        drawPath(speaker, color)
        if (enabled) {
            drawArc(color, -48f, 96f, false,
                Offset(w * 0.39f, h * 0.24f), Size(w * 0.48f, h * 0.52f),
                style = Stroke(width = w * 0.075f, cap = StrokeCap.Round))
            drawArc(color, -48f, 96f, false,
                Offset(w * 0.30f, h * 0.10f), Size(w * 0.78f, h * 0.80f),
                style = Stroke(width = w * 0.07f, cap = StrokeCap.Round))
        } else {
            drawArc(color.copy(alpha = 0.9f), -48f, 96f, false,
                Offset(w * 0.39f, h * 0.24f), Size(w * 0.48f, h * 0.52f),
                style = Stroke(width = w * 0.075f, cap = StrokeCap.Round))
        }
    }
}
