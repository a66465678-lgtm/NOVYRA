package com.example.novyra
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.content.Context
import android.net.Uri
import android.content.Intent
import android.provider.OpenableColumns
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.novyra.ui.theme.NOVYRATheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.storage.FirebaseStorage
import coil.compose.AsyncImage

private var Purple by mutableStateOf(Color(0xFFC58BFF))
private var DeepPurple by mutableStateOf(Color(0xFF7B3FE4))
private var DarkBackground by mutableStateOf(Color(0xFF080611))
private var Panel by mutableStateOf(Color(0xFF1B1428))
private var MutedText by mutableStateOf(Color(0xFFC2B6D2))
private var SoftWhite by mutableStateOf(Color(0xFFFFF9FF))

private data class NovyraThemeOption(
    val name: String,
    val background: Color,
    val panel: Color,
    val accent: Color,
    val deepAccent: Color,
    val muted: Color,
    val text: Color = Color(0xFFFFFAFF),
    val description: String,
    val exclusive: Boolean = false
)

private val novyraThemes = listOf(
    NovyraThemeOption("NOVYRA Purple", Color(0xFF080611), Color(0xFF1B1428), Color(0xFFC58BFF), Color(0xFF7B3FE4), Color(0xFFC2B6D2), description = "Фирменная фиолетовая тема."),
    NovyraThemeOption("Midnight Blue", Color(0xFF07101F), Color(0xFF111E32), Color(0xFF75B8FF), Color(0xFF2864B8), Color(0xFFAFBED2), description = "Спокойные полуночные оттенки."),
    NovyraThemeOption("Ocean", Color(0xFF061517), Color(0xFF102629), Color(0xFF5DE0D0), Color(0xFF087F83), Color(0xFFA9C9C7), description = "Глубокий цвет океана."),
    NovyraThemeOption("Emerald", Color(0xFF07150F), Color(0xFF14271D), Color(0xFF72E6A1), Color(0xFF23834D), Color(0xFFB1C9B9), description = "Изумрудные оттенки."),
    NovyraThemeOption("Ruby", Color(0xFF19090F), Color(0xFF2A141D), Color(0xFFFF7899), Color(0xFFAA294F), Color(0xFFD0B1BB), description = "Глубокий рубиновый стиль."),
    NovyraThemeOption("Rose", Color(0xFF1A0C17), Color(0xFF2B1728), Color(0xFFFF9BCB), Color(0xFFB64E88), Color(0xFFD5B9CC), description = "Мягкие розовые оттенки."),
    NovyraThemeOption("Sunset", Color(0xFF1C0E0A), Color(0xFF302017), Color(0xFFFFA36E), Color(0xFFC65332), Color(0xFFD8BBAA), description = "Тёплые краски заката."),
    NovyraThemeOption("Amber", Color(0xFF191306), Color(0xFF2B2412), Color(0xFFFFD166), Color(0xFFB77B20), Color(0xFFD2C5A5), description = "Янтарное свечение."),
    NovyraThemeOption("Arctic", Color(0xFF0B151B), Color(0xFF172832), Color(0xFF9DEBFF), Color(0xFF438CA8), Color(0xFFB9CDD4), description = "Холодная арктическая палитра."),
    NovyraThemeOption("Graphite", Color(0xFF101114), Color(0xFF202226), Color(0xFFD1D5DF), Color(0xFF697386), Color(0xFFB5BAC5), description = "Сдержанный графит."),
    NovyraThemeOption("Lavender", Color(0xFF120E1C), Color(0xFF241B34), Color(0xFFC4A7FF), Color(0xFF8060C8), Color(0xFFC2B8D5), description = "Нежная лавандовая тема."),
    NovyraThemeOption("Neon", Color(0xFF080D12), Color(0xFF141E25), Color(0xFF6DFFDA), Color(0xFF00A88A), Color(0xFFB1C9C5), description = "Яркие неоновые акценты."),
    NovyraThemeOption("Sakura", Color(0xFF190F15), Color(0xFF2B1B25), Color(0xFFFFB6C9), Color(0xFFC56B8C), Color(0xFFD4BCC5), description = "Светлая сакура на тёмном фоне."),
    NovyraThemeOption("Crimson", Color(0xFF17090A), Color(0xFF2A1517), Color(0xFFFF7777), Color(0xFFB52D37), Color(0xFFD2B4B5), description = "Насыщенный алый стиль."),
    NovyraThemeOption("Gold", Color(0xFF171207), Color(0xFF2A2312), Color(0xFFFFD978), Color(0xFF9F7728), Color(0xFFD0C3A4), description = "Элегантные золотые акценты."),
    NovyraThemeOption("GTA 6", Color(0xFF190B1B), Color(0xFF2B1529), Color(0xFFFF75C8), Color(0xFFE36A43), Color(0xFFD7B6CF), description = "Неоновый розовый и тёплый закат.", exclusive = true),
    NovyraThemeOption("Call of Duty", Color(0xFF11140F), Color(0xFF22291C), Color(0xFFC4D18A), Color(0xFF687B35), Color(0xFFBEC5AE), description = "Тактическая графитово-оливковая палитра.", exclusive = true),
    NovyraThemeOption("Roblox", Color(0xFF170B0B), Color(0xFF2A1717), Color(0xFFFF6969), Color(0xFFB82E35), Color(0xFFD3B8B8), description = "Контрастные красные акценты.", exclusive = true),
    NovyraThemeOption("Minecraft", Color(0xFF10170D), Color(0xFF202B19), Color(0xFF9BD66B), Color(0xFF527D35), Color(0xFFC0CBAF), description = "Зелёные и земляные оттенки.", exclusive = true)
)

private fun applyNovyraTheme(theme: NovyraThemeOption) {
    DarkBackground = theme.background
    Panel = theme.panel
    Purple = theme.accent
    DeepPurple = theme.deepAccent
    MutedText = theme.muted
    SoftWhite = theme.text
}

private data class UserPreview(
    val name: String = "",
    val surname: String = "",
    val about: String = "",
    val avatarUrl: String = ""
)

// ==================== АНИМИРОВАННЫЕ СТИКЕРЫ NOVYRA ====================

private enum class StickerMotion {
    BOUNCE, WOBBLE, PULSE, FLOAT, SPIN_WIGGLE
}

private data class NovyraSticker(
    val id: String,
    val emoji: String,
    val title: String,
    val glowStart: Color,
    val glowEnd: Color,
    val motion: StickerMotion
)

private data class StickerPack(
    val id: String,
    val icon: String,
    val name: String,
    val stickers: List<NovyraSticker>
)

private const val STICKER_PREFIX = "[[NOVYRA_STICKER:"
private const val STICKER_SUFFIX = "]]"

private val novyraStickerPacks = listOf(
    StickerPack(
        id = "emotions",
        icon = "😍",
        name = "Эмоции",
        stickers = listOf(
            NovyraSticker("emo_love", "😍", "Влюблён", Color(0xFFFF5E9C), Color(0xFFB978FF), StickerMotion.PULSE),
            NovyraSticker("emo_laugh", "🤣", "Ржунимагу", Color(0xFFFFB74D), Color(0xFFFF7043), StickerMotion.WOBBLE),
            NovyraSticker("emo_cool", "😎", "На стиле", Color(0xFF4FC3F7), Color(0xFF7135C8), StickerMotion.FLOAT),
            NovyraSticker("emo_party", "🥳", "Праздник", Color(0xFFFF80AB), Color(0xFFFFD54F), StickerMotion.BOUNCE),
            NovyraSticker("emo_plead", "🥺", "Ну пожалста", Color(0xFF90CAF9), Color(0xFFCE93D8), StickerMotion.WOBBLE),
            NovyraSticker("emo_mindblown", "🤯", "Взрыв мозга", Color(0xFFFF7043), Color(0xFFE040FB), StickerMotion.PULSE),
            NovyraSticker("emo_angel", "😇", "Ангелочек", Color(0xFF80DEEA), Color(0xFFFFF59D), StickerMotion.FLOAT),
            NovyraSticker("emo_devil", "😈", "Чертенок", Color(0xFFE040FB), Color(0xFF651FFF), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("emo_kiss", "😘", "Чмок", Color(0xFFFF4081), Color(0xFFFF80AB), StickerMotion.PULSE),
            NovyraSticker("emo_cry", "😭", "Рыдаю", Color(0xFF40C4FF), Color(0xFF536DFE), StickerMotion.WOBBLE),
            NovyraSticker("emo_sleep", "😴", "Сплю", Color(0xFF7986CB), Color(0xFF4DD0E1), StickerMotion.FLOAT),
            NovyraSticker("emo_star", "🤩", "Восторг", Color(0xFFFFD740), Color(0xFFFF6E40), StickerMotion.BOUNCE),
            NovyraSticker("emo_melting", "🫠", "Таю", Color(0xFFFFCA28), Color(0xFFFF8A65), StickerMotion.FLOAT),
            NovyraSticker("emo_salute", "🫡", "Так точно", Color(0xFF69F0AE), Color(0xFF00B0FF), StickerMotion.BOUNCE),
            NovyraSticker("emo_peek", "🫣", "Подглядываю", Color(0xFFF48FB1), Color(0xFFB39DDB), StickerMotion.WOBBLE),
            NovyraSticker("emo_clown", "🤡", "Клоун", Color(0xFFFF5252), Color(0xFFFFD740), StickerMotion.SPIN_WIGGLE)
        )
    ),
    StickerPack(
        id = "animals",
        icon = "🦊",
        name = "Зверята",
        stickers = listOf(
            NovyraSticker("ani_cat_love", "😻", "Кот влюблён", Color(0xFFFF80AB), Color(0xFFFFD54F), StickerMotion.PULSE),
            NovyraSticker("ani_cat_laugh", "😹", "Кот смеётся", Color(0xFFFFB74D), Color(0xFF4FC3F7), StickerMotion.WOBBLE),
            NovyraSticker("ani_fox", "🦊", "Лисичка", Color(0xFFFF7043), Color(0xFFFFCA28), StickerMotion.BOUNCE),
            NovyraSticker("ani_panda", "🐼", "Панда", Color(0xFF80CBC4), Color(0xFFB39DDB), StickerMotion.WOBBLE),
            NovyraSticker("ani_unicorn", "🦄", "Единорог", Color(0xFFEA80FC), Color(0xFF80D8FF), StickerMotion.FLOAT),
            NovyraSticker("ani_dino", "🦖", "Дино", Color(0xFF69F0AE), Color(0xFF00E676), StickerMotion.BOUNCE),
            NovyraSticker("ani_bunny", "🐰", "Зайка", Color(0xFFF8BBD0), Color(0xFFE1BEE7), StickerMotion.BOUNCE),
            NovyraSticker("ani_bear", "🧸", "Мишка", Color(0xFFD7CCC8), Color(0xFFFFAB91), StickerMotion.WOBBLE),
            NovyraSticker("ani_frog", "🐸", "Лягуш", Color(0xFFAEEA00), Color(0xFF00E676), StickerMotion.BOUNCE),
            NovyraSticker("ani_penguin", "🐧", "Пингвин", Color(0xFF81D4FA), Color(0xFFB0BEC5), StickerMotion.WOBBLE),
            NovyraSticker("ani_dragon", "🐉", "Дракон", Color(0xFFFF5252), Color(0xFFFFAB40), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("ani_butterfly", "🦋", "Бабочка", Color(0xFF40C4FF), Color(0xFFE040FB), StickerMotion.FLOAT),
            NovyraSticker("ani_dog", "🐶", "Пёсель", Color(0xFFFFCC80), Color(0xFFFF8A65), StickerMotion.BOUNCE),
            NovyraSticker("ani_owl", "🦉", "Сова", Color(0xFFB39DDB), Color(0xFF7986CB), StickerMotion.FLOAT)
        )
    ),
    StickerPack(
        id = "reactions",
        icon = "🔥",
        name = "Реакции",
        stickers = listOf(
            NovyraSticker("rea_fire", "🔥", "Огонь!", Color(0xFFFF3D00), Color(0xFFFFD600), StickerMotion.PULSE),
            NovyraSticker("rea_heart", "💖", "Сердечко", Color(0xFFFF1744), Color(0xFFFF80AB), StickerMotion.PULSE),
            NovyraSticker("rea_100", "💯", "Сотка", Color(0xFFFF5252), Color(0xFFFF4081), StickerMotion.BOUNCE),
            NovyraSticker("rea_crown", "👑", "Король", Color(0xFFFFD700), Color(0xFFFFA000), StickerMotion.FLOAT),
            NovyraSticker("rea_clap", "👏", "Браво", Color(0xFFFFD54F), Color(0xFFFF8A65), StickerMotion.WOBBLE),
            NovyraSticker("rea_boom", "💥", "Бум!", Color(0xFFFF6D00), Color(0xFFFFEA00), StickerMotion.PULSE),
            NovyraSticker("rea_bolt", "⚡", "Молния", Color(0xFFFFEA00), Color(0xFF00E5FF), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("rea_sparkle", "✨", "Магия", Color(0xFFE040FB), Color(0xFFFFD740), StickerMotion.PULSE),
            NovyraSticker("rea_like", "👍", "Супер", Color(0xFF448AFF), Color(0xFF00E5FF), StickerMotion.BOUNCE),
            NovyraSticker("rea_broken", "💔", "Разбито", Color(0xFFFF1744), Color(0xFF880E4F), StickerMotion.WOBBLE),
            NovyraSticker("rea_confetti", "🎉", "Ура!", Color(0xFFFF4081), Color(0xFF00E676), StickerMotion.BOUNCE),
            NovyraSticker("rea_skull", "💀", "Умер со смеху", Color(0xFFB0BEC5), Color(0xFF7C4DFF), StickerMotion.WOBBLE),
            NovyraSticker("rea_eyes", "👀", "Смотрю", Color(0xFF80D8FF), Color(0xFFB388FF), StickerMotion.WOBBLE),
            NovyraSticker("rea_ok", "👌", "Идеально", Color(0xFF69F0AE), Color(0xFF40C4FF), StickerMotion.FLOAT)
        )
    ),
    StickerPack(
        id = "gaming",
        icon = "🎮",
        name = "Гейминг",
        stickers = listOf(
            NovyraSticker("gam_pad", "🎮", "Погнали!", Color(0xFF7C4DFF), Color(0xFF00E5FF), StickerMotion.WOBBLE),
            NovyraSticker("gam_rocket", "🚀", "На взлёт", Color(0xFFFF5252), Color(0xFFFFAB40), StickerMotion.FLOAT),
            NovyraSticker("gam_trophy", "🏆", "Победа", Color(0xFFFFD700), Color(0xFFFF6D00), StickerMotion.BOUNCE),
            NovyraSticker("gam_gem", "💎", "Алмаз", Color(0xFF00E5FF), Color(0xFF2979FF), StickerMotion.PULSE),
            NovyraSticker("gam_ghost", "👾", "Ретро", Color(0xFFE040FB), Color(0xFF651FFF), StickerMotion.BOUNCE),
            NovyraSticker("gam_swords", "⚔️", "В бой", Color(0xFF90A4AE), Color(0xFFFF5252), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("gam_target", "🎯", "В яблочко", Color(0xFFFF1744), Color(0xFFFFD740), StickerMotion.PULSE),
            NovyraSticker("gam_robot", "🤖", "Киборг", Color(0xFF40C4FF), Color(0xFF69F0AE), StickerMotion.WOBBLE),
            NovyraSticker("gam_dice", "🎲", "Удача", Color(0xFFFF80AB), Color(0xFF7C4DFF), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("gam_headphones", "🎧", "На вайбе", Color(0xFFB388FF), Color(0xFF00B0FF), StickerMotion.FLOAT),
            NovyraSticker("gam_bomb", "💣", "Бомба", Color(0xFFFF3D00), Color(0xFF455A64), StickerMotion.PULSE),
            NovyraSticker("gam_shield", "🛡️", "Защита", Color(0xFF448AFF), Color(0xFF80D8FF), StickerMotion.FLOAT)
        )
    ),
    StickerPack(
        id = "food",
        icon = "🍕",
        name = "Еда",
        stickers = listOf(
            NovyraSticker("food_pizza", "🍕", "Пицца", Color(0xFFFF7043), Color(0xFFFFCA28), StickerMotion.WOBBLE),
            NovyraSticker("food_burger", "🍔", "Бургер", Color(0xFFFFA726), Color(0xFF8D6E63), StickerMotion.BOUNCE),
            NovyraSticker("food_boba", "🧋", "Бабл-ти", Color(0xFFCE93D8), Color(0xFFFFAB91), StickerMotion.WOBBLE),
            NovyraSticker("food_donut", "🍩", "Пончик", Color(0xFFFF80AB), Color(0xFFFFCC80), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("food_ramen", "🍜", "Рамен", Color(0xFFFF8A65), Color(0xFFFFD54F), StickerMotion.FLOAT),
            NovyraSticker("food_ice", "🍦", "Мороженое", Color(0xFF80DEEA), Color(0xFFF48FB1), StickerMotion.WOBBLE),
            NovyraSticker("food_coffee", "☕", "Кофеёк", Color(0xFFA1887F), Color(0xFFFFCC80), StickerMotion.FLOAT),
            NovyraSticker("food_cake", "🎂", "Тортик", Color(0xFFFF4081), Color(0xFFFFD740), StickerMotion.BOUNCE),
            NovyraSticker("food_sushi", "🍣", "Суши", Color(0xFFFF7043), Color(0xFF80CBC4), StickerMotion.WOBBLE),
            NovyraSticker("food_strawberry", "🍓", "Клубничка", Color(0xFFFF1744), Color(0xFF69F0AE), StickerMotion.PULSE),
            NovyraSticker("food_fries", "🍟", "Картошка", Color(0xFFFFD600), Color(0xFFFF3D00), StickerMotion.BOUNCE),
            NovyraSticker("food_popcorn", "🍿", "Попкорн", Color(0xFFFFEA00), Color(0xFFFF5252), StickerMotion.BOUNCE)
        )
    ),
    StickerPack(
        id = "cosmos",
        icon = "🌌",
        name = "Космос",
        stickers = listOf(
            NovyraSticker("cos_saturn", "🪐", "Сатурн", Color(0xFFB388FF), Color(0xFFFFAB40), StickerMotion.FLOAT),
            NovyraSticker("cos_moon", "🌙", "Луна", Color(0xFFFFF59D), Color(0xFF7986CB), StickerMotion.FLOAT),
            NovyraSticker("cos_ufo", "🛸", "НЛО", Color(0xFF69F0AE), Color(0xFF00E5FF), StickerMotion.WOBBLE),
            NovyraSticker("cos_rainbow", "🌈", "Радуга", Color(0xFFFF4081), Color(0xFF00E5FF), StickerMotion.PULSE),
            NovyraSticker("cos_comet", "☄️", "Комета", Color(0xFFFF6D00), Color(0xFF40C4FF), StickerMotion.FLOAT),
            NovyraSticker("cos_crystal", "🔮", "Шар судьбы", Color(0xFFE040FB), Color(0xFF651FFF), StickerMotion.PULSE),
            NovyraSticker("cos_flower", "🌸", "Сакура", Color(0xFFFF80AB), Color(0xFFF8BBD0), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("cos_wave", "🌊", "Волна", Color(0xFF00B0FF), Color(0xFF64FFDA), StickerMotion.WOBBLE),
            NovyraSticker("cos_sun", "☀️", "Солнышко", Color(0xFFFFD600), Color(0xFFFF9100), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("cos_star", "🌟", "Звезда", Color(0xFFFFEA00), Color(0xFFE040FB), StickerMotion.PULSE),
            NovyraSticker("cos_alien", "👽", "Пришелец", Color(0xFF76FF03), Color(0xFF00E5FF), StickerMotion.FLOAT),
            NovyraSticker("cos_galaxy", "🌌", "Галактика", Color(0xFF7C4DFF), Color(0xFFFF4081), StickerMotion.PULSE)
        )
    )
)

private val allNovyraStickersById: Map<String, NovyraSticker> =
    novyraStickerPacks.flatMap { it.stickers }.associateBy { it.id }

private fun encodeStickerMessage(sticker: NovyraSticker): String =
    "$STICKER_PREFIX${sticker.id}$STICKER_SUFFIX"

private fun decodeStickerMessage(text: String): NovyraSticker? {
    val trimmed = text.trim()
    if (!trimmed.startsWith(STICKER_PREFIX) || !trimmed.endsWith(STICKER_SUFFIX)) return null
    val id = trimmed.removePrefix(STICKER_PREFIX).removeSuffix(STICKER_SUFFIX)
    return allNovyraStickersById[id]
}

@Composable
private fun StickerFaceIcon(isActive: Boolean) {
    Canvas(Modifier.size(25.dp)) {
        val strokeWidth = size.minDimension * 0.085f
        val color = if (isActive) SoftWhite else Purple
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.42f

        // Контур смайлика
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // Глаза
        val eyeRadius = size.minDimension * 0.055f
        drawCircle(
            color = color,
            radius = eyeRadius,
            center = Offset(size.width * 0.37f, size.height * 0.41f)
        )
        drawCircle(
            color = color,
            radius = eyeRadius,
            center = Offset(size.width * 0.63f, size.height * 0.41f)
        )

        // Улыбка
        val smilePath = Path().apply {
            moveTo(size.width * 0.33f, size.height * 0.56f)
            cubicTo(
                size.width * 0.40f, size.height * 0.70f,
                size.width * 0.60f, size.height * 0.70f,
                size.width * 0.67f, size.height * 0.56f
            )
        }
        drawPath(
            path = smilePath,
            color = color,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round
            )
        )
    }
}

@Composable
private fun AnimatedStickerVisual(
    sticker: NovyraSticker,
    size: Dp,
    phaseOffset: Int = 0,
    interactivePop: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    var popTrigger by remember { mutableIntStateOf(0) }

    val popScale by animateFloatAsState(
        targetValue = if (popTrigger % 2 == 1) 1.24f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        finishedListener = {
            if (popTrigger % 2 == 1) popTrigger++
        },
        label = "sticker_pop"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "sticker_idle_${sticker.id}")
    val duration = 1350 + (phaseOffset % 5) * 140

    val wave by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sticker_wave"
    )

    val scaleMod = when (sticker.motion) {
        StickerMotion.PULSE -> 1f + 0.08f * wave
        StickerMotion.BOUNCE -> 1f + 0.05f * kotlin.math.abs(wave)
        else -> 1f + 0.03f * wave
    }

    val rotationMod = when (sticker.motion) {
        StickerMotion.WOBBLE -> 9f * wave
        StickerMotion.SPIN_WIGGLE -> 15f * wave
        StickerMotion.FLOAT -> 4f * wave
        else -> 0f
    }

    val translateYMod = when (sticker.motion) {
        StickerMotion.BOUNCE -> -6f * kotlin.math.abs(wave)
        StickerMotion.FLOAT -> -5f * wave
        else -> 0f
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scaleMod * popScale
                scaleY = scaleMod * popScale
                rotationZ = rotationMod
                translationY = translateYMod
            }
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.radialGradient(
                    listOf(
                        sticker.glowStart.copy(alpha = 0.28f),
                        sticker.glowEnd.copy(alpha = 0.12f),
                        Color.Transparent
                    )
                )
            )
            .then(
                if (onClick != null || interactivePop || onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = {
                            if (interactivePop) popTrigger++
                            onClick?.invoke()
                        },
                        onLongClick = { onLongClick?.invoke() }
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = sticker.emoji,
            fontSize = (size.value * 0.64f).sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ChatStickerBubble(
    sticker: NovyraSticker,
    onLongPress: () -> Unit,
    onClick: () -> Unit = {}
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val entranceScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.35f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sticker_entrance"
    )

    Box(
        modifier = Modifier
            .scale(entranceScale)
            .padding(vertical = 2.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress),
        contentAlignment = Alignment.Center
    ) {
        AnimatedStickerVisual(
            sticker = sticker,
            size = 118.dp,
            phaseOffset = sticker.id.hashCode(),
            interactivePop = true,
            onLongClick = onLongPress
        )
    }
}

@Composable
private fun NovyraStickerPicker(
    visible: Boolean,
    enabled: Boolean,
    onSelectSticker: (NovyraSticker) -> Unit
) {
    var selectedPackIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentPack = novyraStickerPacks.getOrElse(selectedPackIndex) { novyraStickerPacks.first() }

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
        exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(140))
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 4.dp),
            shape = RoundedCornerShape(24.dp),
            color = Panel,
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.28f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(275.dp)
                    .padding(top = 10.dp, start = 10.dp, end = 10.dp, bottom = 6.dp)
            ) {
                // Вкладки категорий стикеров
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(novyraStickerPacks.size) { index ->
                        val pack = novyraStickerPacks[index]
                        val isSelected = index == selectedPackIndex
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) DeepPurple.copy(alpha = 0.85f)
                                    else DarkBackground.copy(alpha = 0.65f)
                                )
                                .border(
                                    width = if (isSelected) 1.dp else 0.dp,
                                    color = if (isSelected) Purple else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedPackIndex = index }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(pack.icon, fontSize = 15.sp)
                            Text(
                                pack.name,
                                color = if (isSelected) Color.White else MutedText,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Сетка анимированных стикеров
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 6.dp)
                ) {
                    itemsIndexed(
                        items = currentPack.stickers,
                        key = { _, item -> item.id }
                    ) { index, sticker ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(DarkBackground.copy(alpha = 0.55f))
                                .clickable(enabled = enabled) {
                                    onSelectSticker(sticker)
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AnimatedStickerVisual(
                                sticker = sticker,
                                size = 56.dp,
                                phaseOffset = index
                            )
                            Text(
                                text = sticker.title,
                                color = MutedText,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================

class MainActivity : ComponentActivity() {
    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        // Прозрачная нижняя системная панель без чёрной контрастной подложки.
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_FULLSCREEN
                    )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NOVYRATheme {
                Surface(
                    Modifier.fillMaxSize(),
                    color = DarkBackground
                ) {
                    NovyraApp()
                }
            }
        }
        window.decorView.post {
            hideSystemBars()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }
}

@Composable
fun NovyraApp() {
    val context = LocalContext.current
    val auth = remember { FirebaseAuth.getInstance() }
    val repository = remember { FriendsRepository() }
    val chatRepository = remember { ChatRepository() }
    val groupChatRepository = remember { GroupChatRepository() }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val storage = remember { FirebaseStorage.getInstance() }

    val prefs = remember {
        context.getSharedPreferences("novyra_profile", Context.MODE_PRIVATE)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val alreadyGranted = context.checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            val alreadyRequested = prefs.getBoolean(
                "notification_permission_requested",
                false
            )

            if (alreadyGranted) {
                prefs.edit()
                    .putBoolean("notification_permission_requested", true)
                    .apply()
            } else if (!alreadyRequested) {
                prefs.edit()
                    .putBoolean("notification_permission_requested", true)
                    .apply()

                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    var selectedThemeName by remember {
        mutableStateOf(prefs.getString("theme_name", "NOVYRA Purple") ?: "NOVYRA Purple")
    }

    var incomingRingtoneUri by rememberSaveable {
        mutableStateOf(prefs.getString("incoming_ringtone_uri", null))
    }
    var incomingRingtoneName by rememberSaveable {
        mutableStateOf(prefs.getString("incoming_ringtone_name", null))
    }
    var snowEnabled by rememberSaveable {
        mutableStateOf(prefs.getBoolean("snow_animation_enabled", true))
    }

    val ringtonePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }

            val displayName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                        } else null
                    }
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Моя мелодия"

            incomingRingtoneUri = uri.toString()
            incomingRingtoneName = displayName
            prefs.edit()
                .putString("incoming_ringtone_uri", uri.toString())
                .putString("incoming_ringtone_name", displayName)
                .apply()
        }
    }

    LaunchedEffect(selectedThemeName) {
        val selectedTheme = novyraThemes.firstOrNull { it.name == selectedThemeName }
            ?: novyraThemes.first()
        applyNovyraTheme(selectedTheme)
        prefs.edit().putString("theme_name", selectedTheme.name).apply()
    }

    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var repeatPassword by rememberSaveable { mutableStateOf("") }
    var isLogin by rememberSaveable { mutableStateOf(true) }

    var verificationScreen by rememberSaveable {
        mutableStateOf(
            auth.currentUser != null &&
                    auth.currentUser?.isEmailVerified != true
        )
    }

    var signedIn by rememberSaveable {
        mutableStateOf(auth.currentUser?.isEmailVerified == true)
    }

    var profileComplete by remember {
        mutableStateOf(prefs.getBoolean("profile_done", false))
    }

    val currentUid = auth.currentUser?.uid.orEmpty()

    LaunchedEffect(signedIn, currentUid) {
        if (signedIn && currentUid.isNotBlank()) {
            NovyraPresence.start()
            PushTokenManager.syncCurrentToken()
        } else {
            NovyraPresence.stopListening()
        }
    }

    var isEditingProfile by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableStateOf("Главная") }

    var profileName by rememberSaveable {
        mutableStateOf(prefs.getString("name", "") ?: "")
    }

    var profileSurname by rememberSaveable {
        mutableStateOf(prefs.getString("surname", "") ?: "")
    }

    var profileAbout by rememberSaveable {
        mutableStateOf(prefs.getString("about", "") ?: "")
    }

    var avatarUriString by rememberSaveable {
        mutableStateOf(prefs.getString("avatar", null))
    }
    val avatarUri = avatarUriString?.let(Uri::parse)
    var avatarUrl by rememberSaveable {
        mutableStateOf(prefs.getString("avatar_url", "").orEmpty())
    }

    var message by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    var friendCode by remember { mutableStateOf("") }
    var codeInput by rememberSaveable { mutableStateOf("") }
    var socialMessage by rememberSaveable { mutableStateOf("") }
    var socialLoading by remember { mutableStateOf(false) }

    var incomingRequests by remember {
        mutableStateOf<List<FriendRequest>>(emptyList())
    }

    var friends by remember {
        mutableStateOf<List<Friend>>(emptyList())
    }

    val requestProfiles = remember {
        mutableStateMapOf<String, UserPreview>()
    }
    val loadingRequestProfiles = remember {
        mutableSetOf<String>()
    }

    fun syncCloudProfile() {
        val uid = auth.currentUser?.uid ?: return

        repository.ensureFriendCode(
            uid = uid,
            name = profileName.trim(),
            surname = profileSurname.trim(),
            about = profileAbout.trim()
        ) { result ->
            result.onSuccess { code ->
                friendCode = code

                repository.updateProfile(
                    uid = uid,
                    name = profileName.trim(),
                    surname = profileSurname.trim(),
                    about = profileAbout.trim(),
                    avatarUrl = avatarUrl
                ) { updateResult ->
                    updateResult.onFailure {
                        socialMessage = "Не удалось обновить профиль в облаке."
                    }
                }
            }.onFailure {
                socialMessage = it.localizedMessage
                    ?: "Не удалось создать код дружбы."
            }
        }
    }

    LaunchedEffect(signedIn, profileComplete) {
        if (signedIn && profileComplete) {
            syncCloudProfile()
        }
    }

    DisposableEffect(signedIn, currentUid) {
        if (!signedIn || currentUid.isBlank()) {
            onDispose { }
        } else {
            val requestListener = repository.listenIncomingRequests(
                uid = currentUid,
                onChanged = { requests ->
                    incomingRequests = requests

                    requests.forEach { request ->
                        val profileUid = request.fromUid
                        if (!requestProfiles.containsKey(profileUid) &&
                            loadingRequestProfiles.add(profileUid)
                        ) {
                            firestore.collection("users")
                                .document(profileUid)
                                .get()
                                .addOnSuccessListener { document ->
                                    requestProfiles[profileUid] = UserPreview(
                                        name = document.getString("name").orEmpty(),
                                        surname = document.getString("surname").orEmpty(),
                                        about = document.getString("about").orEmpty()
                                    )
                                    loadingRequestProfiles.remove(profileUid)
                                }
                                .addOnFailureListener {
                                    loadingRequestProfiles.remove(profileUid)
                                }
                        }
                    }
                },
                onError = {
                    socialMessage = "Не удалось загрузить заявки: ${it.localizedMessage}"
                }
            )

            val friendsListener = repository.listenFriends(
                uid = currentUid,
                onChanged = { friends = it },
                onError = {
                    socialMessage = "Не удалось загрузить друзей: ${it.localizedMessage}"
                }
            )

            onDispose {
                requestListener.remove()
                friendsListener.remove()
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            avatarUriString = uri.toString()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF171026),
                        0.42f to DarkBackground,
                        1.0f to Color(0xFF090713)
                    )
                )
            )
    ) {
        // Мягкие фоновые свечения: декоративный слой, не перехватывает нажатия.
        Canvas(Modifier.fillMaxSize()) {
            val upperGlowCenter = Offset(size.width * 0.94f, size.height * 0.10f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Purple.copy(alpha = 0.19f), Color.Transparent),
                    center = upperGlowCenter,
                    radius = size.width * 0.82f
                ),
                radius = size.width * 0.82f,
                center = upperGlowCenter
            )
            val lowerGlowCenter = Offset(size.width * 0.02f, size.height * 0.88f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(DeepPurple.copy(alpha = 0.13f), Color.Transparent),
                    center = lowerGlowCenter,
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = lowerGlowCenter
            )
        }
        when {
            !signedIn && verificationScreen -> {
                VerificationScreen(
                    email = auth.currentUser?.email ?: email,
                    message = message,
                    loading = loading,
                    onResend = {
                        val user = auth.currentUser
                        if (user == null) {
                            message = "Сначала войдите в аккаунт."
                        } else {
                            loading = true
                            user.sendEmailVerification()
                                .addOnCompleteListener { task ->
                                    loading = false
                                    message = if (task.isSuccessful) {
                                        "Письмо отправлено. Проверьте почту."
                                    } else {
                                        task.exception?.localizedMessage
                                            ?: "Не удалось отправить письмо."
                                    }
                                }
                        }
                    },
                    onCheck = {
                        val user = auth.currentUser
                        if (user == null) {
                            verificationScreen = false
                        } else {
                            loading = true
                            user.reload().addOnCompleteListener { task ->
                                loading = false
                                if (task.isSuccessful && user.isEmailVerified) {
                                    signedIn = true
                                    verificationScreen = false
                                    message = ""
                                } else {
                                    message = "Подтверждение пока не найдено. Откройте ссылку из письма и попробуйте снова."
                                }
                            }
                        }
                    },
                    onBack = {
                        auth.signOut()
                        verificationScreen = false
                        signedIn = false
                        message = ""
                    }
                )
            }

            !signedIn -> {
                AuthScreen(
                    isLogin = isLogin,
                    email = email,
                    password = password,
                    repeatPassword = repeatPassword,
                    showPassword = showPassword,
                    message = message,
                    loading = loading,
                    onEmailChange = { email = it },
                    onPasswordChange = { password = it },
                    onRepeatPasswordChange = { repeatPassword = it },
                    onTogglePassword = { showPassword = !showPassword },
                    onToggleMode = {
                        isLogin = !isLogin
                        message = ""
                    },
                    onSubmit = {
                        val cleanEmail = email.trim()

                        when {
                            cleanEmail.isBlank() || password.isBlank() -> {
                                message = "Заполните почту и пароль."
                            }

                            !isLogin && password.length < 6 -> {
                                message = "Пароль должен содержать минимум 6 символов."
                            }

                            !isLogin && password != repeatPassword -> {
                                message = "Пароли не совпадают."
                            }

                            else -> {
                                loading = true
                                message = ""

                                val task = if (isLogin) {
                                    auth.signInWithEmailAndPassword(cleanEmail, password)
                                } else {
                                    auth.createUserWithEmailAndPassword(cleanEmail, password)
                                }

                                task.addOnCompleteListener { result ->
                                    loading = false

                                    if (result.isSuccessful) {
                                        val user = auth.currentUser

                                        if (user?.isEmailVerified == true) {
                                            signedIn = true
                                            verificationScreen = false
                                        } else {
                                            user?.sendEmailVerification()
                                                ?.addOnCompleteListener { mailTask ->
                                                    verificationScreen = true
                                                    message = if (mailTask.isSuccessful) {
                                                        "Ссылка для подтверждения отправлена на $cleanEmail."
                                                    } else {
                                                        "Аккаунт создан. Нажмите «Отправить письмо ещё раз»."
                                                    }
                                                } ?: run {
                                                verificationScreen = true
                                            }
                                        }
                                    } else {
                                        message = result.exception?.localizedMessage
                                            ?: "Не удалось выполнить действие."
                                    }
                                }
                            }
                        }
                    }
                )
            }

            !profileComplete || isEditingProfile -> {
                ProfileEditorScreen(
                    name = profileName,
                    surname = profileSurname,
                    about = profileAbout,
                    avatarUri = avatarUri,
                    message = message,
                    onNameChange = { profileName = it },
                    onSurnameChange = { profileSurname = it },
                    onAboutChange = { profileAbout = it.take(500) },
                    onChooseAvatar = {
                        imagePicker.launch(arrayOf("image/*"))
                    },
                    onSave = {
                        if (profileName.isBlank()) {
                            message = "Пожалуйста, укажите своё имя."
                        } else if (loading) {
                        } else {
                            val uid = auth.currentUser?.uid
                            val selectedUri = avatarUri
                            val uploadSelectedAvatar = selectedUri != null &&
                                    selectedUri.scheme == "content" && uid != null

                            fun finishProfileSave(newAvatarUrl: String) {
                                val profileWasAlreadyComplete = profileComplete
                                avatarUrl = newAvatarUrl
                                prefs.edit()
                                    .putString("name", profileName.trim())
                                    .putString("surname", profileSurname.trim())
                                    .putString("about", profileAbout.trim())
                                    .putString("avatar", avatarUri?.toString())
                                    .putString("avatar_url", newAvatarUrl)
                                    .putBoolean("profile_done", true)
                                    .apply()
                                profileComplete = true
                                isEditingProfile = false
                                message = ""
                                if (signedIn && uid != null && profileWasAlreadyComplete) {
                                    syncCloudProfile()
                                }
                            }

                            if (uploadSelectedAvatar) {
                                loading = true
                                message = "Загружаем аватарку…"
                                val avatarRef = storage.reference.child("avatars/$uid/profile.jpg")
                                avatarRef.putFile(selectedUri!!)
                                    .continueWithTask { task ->
                                        if (!task.isSuccessful) throw (task.exception ?: Exception("Не удалось загрузить аватарку."))
                                        avatarRef.downloadUrl
                                    }
                                    .addOnSuccessListener { downloadUri ->
                                        loading = false
                                        finishProfileSave(downloadUri.toString())
                                    }
                                    .addOnFailureListener { error ->
                                        loading = false
                                        message = "Не удалось загрузить аватарку: ${error.localizedMessage ?: "проверь Firebase Storage"}"
                                    }
                            } else {
                                finishProfileSave(avatarUrl)
                            }
                        }
                    }
                )
            }

            else -> {
                MainScreen(
                    selectedTab = selectedTab,
                    currentUid = currentUid,
                    chatRepository = chatRepository,
                    groupChatRepository = groupChatRepository,
                    selectedThemeName = selectedThemeName,
                    onThemeSelected = { selectedThemeName = it },
                    incomingRingtoneUri = incomingRingtoneUri,
                    incomingRingtoneName = incomingRingtoneName,
                    snowEnabled = snowEnabled,
                    onSnowEnabledChange = { enabled ->
                        snowEnabled = enabled
                        prefs.edit().putBoolean("snow_animation_enabled", enabled).apply()
                    },
                    onSelectDefaultRingtone = {
                        incomingRingtoneUri = null
                        incomingRingtoneName = null
                        prefs.edit()
                            .remove("incoming_ringtone_uri")
                            .remove("incoming_ringtone_name")
                            .apply()
                    },
                    onAddRingtone = { ringtonePicker.launch(arrayOf("audio/*")) },
                    name = profileName,
                    surname = profileSurname,
                    about = profileAbout,
                    avatarUri = avatarUri,
                    avatarUrl = avatarUrl,
                    friendCode = friendCode,
                    codeInput = codeInput,
                    socialMessage = socialMessage,
                    socialLoading = socialLoading,
                    friends = friends,
                    incomingRequests = incomingRequests,
                    requestProfiles = requestProfiles,
                    onCodeInputChange = {
                        codeInput = it.filter(Char::isDigit).take(8)
                    },
                    onSendRequest = {
                        val uid = auth.currentUser?.uid

                        if (uid == null) {
                            socialMessage = "Войдите в аккаунт."
                        } else {
                            socialLoading = true
                            socialMessage = ""

                            repository.sendRequest(
                                myUid = uid,
                                code = codeInput.trim()
                            ) { result ->
                                socialLoading = false

                                result.onSuccess {
                                    socialMessage = "Заявка успешно отправлена!"
                                    codeInput = ""
                                }.onFailure {
                                    socialMessage = it.localizedMessage
                                        ?: "Не удалось отправить заявку."
                                }
                            }
                        }
                    },
                    onAcceptRequest = { request ->
                        val uid = auth.currentUser?.uid

                        if (uid != null) {
                            socialLoading = true

                            repository.acceptRequest(
                                requestId = request.id,
                                myUid = uid
                            ) { result ->
                                socialLoading = false

                                result.onSuccess {
                                    socialMessage = "Теперь вы друзья!"
                                }.onFailure {
                                    socialMessage = it.localizedMessage
                                        ?: "Не удалось принять заявку."
                                }
                            }
                        }
                    },
                    onRejectRequest = { request ->
                        val uid = auth.currentUser?.uid

                        if (uid != null) {
                            socialLoading = true

                            repository.rejectRequest(
                                requestId = request.id,
                                myUid = uid
                            ) { result ->
                                socialLoading = false

                                result.onSuccess {
                                    socialMessage = "Заявка отклонена."
                                }.onFailure {
                                    socialMessage = it.localizedMessage
                                        ?: "Не удалось отклонить заявку."
                                }
                            }
                        }
                    },
                    onTabSelected = { selectedTab = it },
                    onEditProfile = {
                        isEditingProfile = true
                        message = ""
                    },
                    onSignOut = {
                        auth.signOut()
                        signedIn = false
                        verificationScreen = false
                        isLogin = true
                        email = ""
                        password = ""
                        friendCode = ""
                        codeInput = ""
                        friends = emptyList()
                        incomingRequests = emptyList()
                        requestProfiles.clear()
                        socialMessage = ""
                        message = ""
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthScreen(
    isLogin: Boolean,
    email: String,
    password: String,
    repeatPassword: String,
    showPassword: Boolean,
    message: String,
    loading: Boolean,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRepeatPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onToggleMode: () -> Unit,
    onSubmit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 25.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(126.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color(0x887D35D8),
                                Color(0x33702BC4),
                                Color.Transparent
                            )
                        )
                    )
            )

            Box(
                Modifier
                    .size(82.dp)
                    .clip(RoundedCornerShape(29.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFFE0B7FF),
                                Color(0xFF9A4DE8),
                                Color(0xFF54219B)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "N",
                    color = Color.White,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.Serif
                )
            }

            Text(
                "✦",
                color = Color(0xFFE7C9FF),
                fontSize = 23.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 58.dp, top = 23.dp)
            )

            Text(
                "✧",
                color = Purple,
                fontSize = 27.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 54.dp, bottom = 25.dp)
            )
        }

        Text(
            text = "NOVYRA",
            color = SoftWhite,
            fontSize = 34.sp,
            fontFamily = FontFamily.Cursive,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.5.sp
        )

        Spacer(Modifier.height(5.dp))

        Text(
            text = "ТВОЁ ПРОСТРАНСТВО",
            color = Color(0xFFC9A7E9),
            fontSize = 9.sp,
            letterSpacing = 4.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(Modifier.height(17.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(
                containerColor = Panel.copy(alpha = 0.88f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 21.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (isLogin) "С возвращением" else "Добро пожаловать",
                    color = SoftWhite,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Serif
                )

                Spacer(Modifier.height(7.dp))

                Text(
                    if (isLogin) "Продолжим общение?"
                    else "Создай свой аккаунт NOVYRA",
                    color = MutedText,
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(24.dp))

                DarkTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = "Электронная почта"
                )

                Spacer(Modifier.height(13.dp))

                DarkTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = "Пароль",
                    visualTransformation = if (showPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailing = {
                        Text(
                            if (showPassword) "Скрыть" else "Показать",
                            color = Purple,
                            fontSize = 11.sp,
                            modifier = Modifier.clickable {
                                onTogglePassword()
                            }
                        )
                    }
                )

                if (!isLogin) {
                    Spacer(Modifier.height(13.dp))

                    DarkTextField(
                        value = repeatPassword,
                        onValueChange = onRepeatPasswordChange,
                        label = "Повторите пароль",
                        visualTransformation = PasswordVisualTransformation()
                    )
                }

                if (message.isNotBlank()) {
                    Spacer(Modifier.height(13.dp))
                    Text(message, color = Color(0xFFFFB8C2), fontSize = 12.sp)
                }

                Spacer(Modifier.height(22.dp))

                PrimaryButton(
                    text = if (loading) "Подождите..."
                    else if (isLogin) "Войти в NOVYRA"
                    else "Создать аккаунт",
                    enabled = !loading,
                    onClick = onSubmit
                )

                Spacer(Modifier.height(15.dp))

                TextButton(onClick = onToggleMode) {
                    Text(
                        if (isLogin) "Нет аккаунта? Зарегистрироваться"
                        else "Уже есть аккаунт? Войти",
                        color = Color(0xFFD4A9FF),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "ОБЩАЙСЯ. ДЕЛИСЬ. БУДЬ НА СВЯЗИ.",
            color = Color(0xFF756A82),
            fontSize = 9.sp,
            letterSpacing = 1.7.sp
        )
    }
}

@Composable
private fun VerificationScreen(
    email: String,
    message: String,
    loading: Boolean,
    onResend: () -> Unit,
    onCheck: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BrandHeader()

        Spacer(Modifier.height(34.dp))

        Text(
            "Проверьте почту",
            color = SoftWhite,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "Мы отправили ссылку для подтверждения на:",
            color = MutedText,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(6.dp))

        Text(email, color = Purple, fontWeight = FontWeight.SemiBold)

        Spacer(Modifier.height(18.dp))

        Text(
            "Откройте письмо от Firebase и перейдите по ссылке. Затем вернитесь сюда.",
            color = MutedText,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        if (message.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(message, color = SoftWhite, fontSize = 13.sp)
        }

        Spacer(Modifier.height(24.dp))

        PrimaryButton(
            text = if (loading) "Проверяем..." else "Я подтвердил почту",
            enabled = !loading,
            onClick = onCheck
        )

        Spacer(Modifier.height(10.dp))

        TextButton(onClick = onResend, enabled = !loading) {
            Text("Отправить письмо ещё раз", color = Purple)
        }

        TextButton(onClick = onBack) {
            Text("Вернуться ко входу", color = MutedText)
        }
    }
}

@Composable
private fun ProfileEditorScreen(
    name: String,
    surname: String,
    about: String,
    avatarUri: Uri?,
    message: String,
    onNameChange: (String) -> Unit,
    onSurnameChange: (String) -> Unit,
    onAboutChange: (String) -> Unit,
    onChooseAvatar: () -> Unit,
    onSave: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(26.dp))

        Text(
            "Твой профиль",
            color = SoftWhite,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))
        Text("Расскажи немного о себе", color = MutedText, fontSize = 14.sp)

        Spacer(Modifier.height(24.dp))
        AvatarView(uri = avatarUri, size = 112.dp)

        Spacer(Modifier.height(10.dp))

        TextButton(onClick = onChooseAvatar) {
            Text("Добавить фотографию", color = Purple)
        }

        Spacer(Modifier.height(18.dp))

        DarkTextField(value = name, onValueChange = onNameChange, label = "Имя *")

        Spacer(Modifier.height(12.dp))

        DarkTextField(
            value = surname,
            onValueChange = onSurnameChange,
            label = "Фамилия (необязательно)"
        )

        Spacer(Modifier.height(12.dp))

        DarkTextField(
            value = about,
            onValueChange = onAboutChange,
            label = "О себе",
            singleLine = false,
            minLines = 4
        )

        Spacer(Modifier.height(6.dp))

        Text(
            "${about.length}/500",
            color = MutedText,
            fontSize = 11.sp,
            modifier = Modifier.align(Alignment.End)
        )

        if (message.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(message, color = Color(0xFFFFB8C2), fontSize = 13.sp)
        }

        Spacer(Modifier.height(22.dp))

        PrimaryButton(text = "Сохранить профиль", onClick = onSave)
    }
}

@Composable
private fun MainScreen(
    selectedTab: String,
    currentUid: String,
    chatRepository: ChatRepository,
    groupChatRepository: GroupChatRepository,
    selectedThemeName: String,
    onThemeSelected: (String) -> Unit,
    incomingRingtoneUri: String?,
    incomingRingtoneName: String?,
    snowEnabled: Boolean,
    onSnowEnabledChange: (Boolean) -> Unit,
    onSelectDefaultRingtone: () -> Unit,
    onAddRingtone: () -> Unit,
    name: String,
    surname: String,
    about: String,
    avatarUri: Uri?,
    avatarUrl: String,
    friendCode: String,
    codeInput: String,
    socialMessage: String,
    socialLoading: Boolean,
    friends: List<Friend>,
    incomingRequests: List<FriendRequest>,
    requestProfiles: SnapshotStateMap<String, UserPreview>,
    onCodeInputChange: (String) -> Unit,
    onSendRequest: () -> Unit,
    onAcceptRequest: (FriendRequest) -> Unit,
    onRejectRequest: (FriendRequest) -> Unit,
    onTabSelected: (String) -> Unit,
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit
) {
    var showThemePicker by remember { mutableStateOf(false) }
    var showRingtonePicker by remember { mutableStateOf(false) }
    var showSnowSettings by remember { mutableStateOf(false) }
    var showSecuritySettings by remember { mutableStateOf(false) }
    var showFriendProfile by remember { mutableStateOf(false) }
    var selectedFriend by remember { mutableStateOf<Friend?>(null) }
    var selectedGroup by remember { mutableStateOf<GroupChat?>(null) }
    val isChatOpen = selectedFriend != null || selectedGroup != null
    var groups by remember { mutableStateOf<List<GroupChat>>(emptyList()) }
    var groupsError by remember { mutableStateOf("") }
    var callState by remember { mutableStateOf(NovyraCallState()) }
    var incomingCall by remember { mutableStateOf<DocumentSnapshot?>(null) }
    val context = LocalContext.current
    val callRepository = remember { CallRepository() }
    val callController = remember(context, currentUid) {
        NovyraCallController(context, currentUid, callRepository) { callState = it }
    }

    val incomingCallPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                incomingCall?.let { call ->
                    incomingCall = null
                    callController.acceptIncoming(call)
                }
            } else {
                android.widget.Toast.makeText(
                    context,
                    "Для ответа на звонок нужен доступ к микрофону.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }

    DisposableEffect(callController) {
        onDispose { callController.dispose() }
    }

    DisposableEffect(currentUid) {
        if (currentUid.isBlank()) return@DisposableEffect onDispose { }
        val listener = callRepository.observeIncomingCalls(currentUid) { calls ->
            incomingCall = calls.firstOrNull()
        }
        onDispose { listener.remove() }
    }

    DisposableEffect(currentUid) {
        if (currentUid.isBlank()) return@DisposableEffect onDispose { }
        val registration = groupChatRepository.listenMyGroups(
            currentUid,
            onChanged = { groups = it; groupsError = "" },
            onError = { groupsError = it.localizedMessage ?: "Не удалось загрузить группы." }
        )
        onDispose { registration.remove() }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .weight(1f)
                .fillMaxWidth()
        ) {
            val openedGroup = selectedGroup
            val openedFriend = selectedFriend
            if (openedGroup != null) {
                GroupChatScreen(
                    group = openedGroup,
                    myUid = currentUid,
                    repository = groupChatRepository,
                    onBack = { selectedGroup = null }
                )
            } else if (openedFriend != null && showFriendProfile) {
                FriendProfileContent(
                    friend = openedFriend,
                    onBack = { showFriendProfile = false }
                )
            } else if (openedFriend != null) {
                ChatScreen(
                    friend = openedFriend,
                    myUid = currentUid,
                    repository = chatRepository,
                    onBack = { selectedFriend = null; showFriendProfile = false },
                    onOpenFriendProfile = { showFriendProfile = true },
                    onStartCall = { friend ->
                        callController.startOutgoing(
                            calleeUid = friend.uid,
                            chatId = chatRepository.getChatId(currentUid, friend.uid)
                        )
                    }
                )
            } else {
                when (selectedTab) {
                    "Главная" -> HomeContent(name)

                    "Чаты" -> ChatsContent(
                        friends = friends,
                        groups = groups,
                        currentUid = currentUid,
                        repository = groupChatRepository,
                        groupsError = groupsError,
                        onOpenChat = { selectedFriend = it },
                        onOpenGroup = { selectedGroup = it }
                    )

                    "Друзья" -> FriendsContent(
                        codeInput = codeInput,
                        friendCode = friendCode,
                        socialMessage = socialMessage,
                        loading = socialLoading,
                        friends = friends,
                        requests = incomingRequests,
                        profiles = requestProfiles,
                        onCodeInputChange = onCodeInputChange,
                        onSendRequest = onSendRequest,
                        onAcceptRequest = onAcceptRequest,
                        onRejectRequest = onRejectRequest
                    )

                    "Профиль" -> ProfileContent(
                        name = name,
                        surname = surname,
                        about = about,
                        avatarUri = avatarUri,
                        avatarUrl = avatarUrl,
                        friendCode = friendCode,
                        onEdit = onEditProfile,
                        onSignOut = onSignOut
                    )

                    "Настройки" -> {
                        if (showSecuritySettings) {
                            SecuritySettingsContent(
                                currentUid = currentUid,
                                onBack = { showSecuritySettings = false }
                            )
                        } else if (showRingtonePicker) {
                            RingtonePickerContent(
                                selectedUri = incomingRingtoneUri,
                                selectedName = incomingRingtoneName,
                                onSelectDefault = onSelectDefaultRingtone,
                                onAddOwn = onAddRingtone,
                                onBack = { showRingtonePicker = false }
                            )
                        } else if (showSnowSettings) {
                            SnowSettingsContent(
                                enabled = snowEnabled,
                                onEnabledChange = onSnowEnabledChange,
                                onBack = { showSnowSettings = false }
                            )
                        } else if (showThemePicker) {
                            ThemePickerContent(
                                selectedThemeName = selectedThemeName,
                                onSelectTheme = onThemeSelected,
                                onBack = { showThemePicker = false }
                            )
                        } else {
                            SettingsContent(
                                onOpenThemes = { showThemePicker = true },
                                onOpenRingtones = { showRingtonePicker = true },
                                onOpenSnow = { showSnowSettings = true },
                                onOpenSecurity = { showSecuritySettings = true }
                            )
                        }
                    }
                }
            }
        }

        if (!isChatOpen) {
            NavigationBar(
                modifier = Modifier.border(
                    width = 1.dp,
                    color = Purple.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                ),
                containerColor = Panel.copy(alpha = 0.97f),
                tonalElevation = 8.dp
            ) {
                val items = listOf(
                    Triple("Главная", "⌂", "Главная"),
                    Triple("Чаты", "✉", "Чаты"),
                    Triple("Друзья", "♧", "Друзья"),
                    Triple("Профиль", "●", "Профиль"),
                    Triple("Настройки", "⚙", "Настройки")
                )

                items.forEach { item ->
                    NavigationBarItem(
                        selected = selectedTab == item.first,
                        onClick = {
                            selectedFriend = null
                            selectedGroup = null
                            showFriendProfile = false
                            onTabSelected(item.first)
                        },
                        icon = {
                            NavigationBarAnimatedIcon(
                                symbol = item.second,
                                selected = selectedTab == item.first
                            )
                        },
                        label = {
                            Text(
                                item.third,
                                color = if (selectedTab == item.first) Purple else MutedText,
                                fontSize = 9.sp,
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }
    }

    val pendingCall = incomingCall
    val incomingCaller = pendingCall?.let { snapshot ->
        friends.firstOrNull { it.uid == snapshot.getString("callerUid").orEmpty() }
    }
    val activeFriend = friends.firstOrNull { it.uid == callState.remoteUid }
    val shownFriend = if (callState.status == "idle") incomingCaller else activeFriend
    val shownName = shownFriend?.let {
        listOf(it.name, it.surname).filter { part -> part.isNotBlank() }.joinToString(" ")
    }.orEmpty().ifBlank { "Пользователь NOVYRA" }
    val shownAvatar = shownFriend?.avatarUrl.orEmpty()

    if (pendingCall != null && callState.status == "idle") {
        NovyraCallScreen(
            displayName = shownName,
            avatarUrl = shownAvatar,
            status = "incoming",
            ringtoneUri = incomingRingtoneUri,
            onAccept = {
                val hasMicrophonePermission =
                    context.checkSelfPermission(
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED

                if (hasMicrophonePermission) {
                    incomingCall = null
                    callController.acceptIncoming(pendingCall)
                } else {
                    incomingCallPermissionLauncher.launch(
                        Manifest.permission.RECORD_AUDIO
                    )
                }
            },
            onReject = {
                callController.rejectIncoming(pendingCall)
                incomingCall = null
            },
            onEnd = { }
        )
    }

    if (callState.status != "idle") {
        NovyraCallScreen(
            displayName = shownName,
            avatarUrl = shownAvatar,
            status = callState.status,
            ringtoneUri = incomingRingtoneUri,
            error = callState.error,
            onAccept = { },
            onReject = { callController.endCall() },
            onEnd = {
                if (callState.status == "ended" || callState.status == "error" || callState.status == "connection_lost") {
                    callState = NovyraCallState()
                } else {
                    callController.endCall()
                }
            },
            onToggleMicrophone = { enabled ->
                callController.setMicrophoneEnabled(enabled)
            },
            onToggleSpeaker = { enabled ->
                callController.setSpeakerphoneEnabled(enabled)
            }
        )
    }

        if (snowEnabled) {
            SnowfallOverlay()
        }
    }
}

@Composable
private fun NavigationBarAnimatedIcon(
    symbol: String,
    selected: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "navigation_icon_scale"
    )

    Text(
        symbol,
        modifier = Modifier.scale(scale),
        color = if (selected) Purple else MutedText,
        fontSize = 21.sp
    )
}

@Composable
private fun SettingsContent(
    onOpenThemes: () -> Unit,
    onOpenRingtones: () -> Unit,
    onOpenSnow: () -> Unit,
    onOpenSecurity: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(22.dp)
    ) {
        Text("Настройки", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text("Настрой NOVYRA под себя.", color = MutedText, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenSecurity),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(19.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)).background(
                        Brush.linearGradient(listOf(Color(0xFF35C979), Color(0xFF168A55)))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("盾", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(15.dp))
                Column(Modifier.weight(1f)) {
                    Text("Безопасность", color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Управляй видимостью своего статуса.", color = MutedText, fontSize = 12.sp)
                }
                Text("›", color = Purple, fontSize = 30.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenThemes),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(19.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)).background(
                        Brush.linearGradient(listOf(Purple, DeepPurple))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✦", color = Color.White, fontSize = 27.sp)
                }
                Spacer(Modifier.width(15.dp))
                Column(Modifier.weight(1f)) {
                    Text("Своя тема", color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Выбери цвета и стиль всего приложения.", color = MutedText, fontSize = 12.sp)
                }
                Text("›", color = Purple, fontSize = 30.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenRingtones),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(19.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)).background(
                        Brush.linearGradient(listOf(Purple, DeepPurple))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("♫", color = Color.White, fontSize = 27.sp)
                }
                Spacer(Modifier.width(15.dp))
                Column(Modifier.weight(1f)) {
                    Text("Своя мелодия", color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Выбери звук для входящих звонков.", color = MutedText, fontSize = 12.sp)
                }
                Text("›", color = Purple, fontSize = 30.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenSnow),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(19.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)).background(
                        Brush.linearGradient(listOf(Color(0xFFB7E8FF), Color(0xFF668EDB)))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("❄", color = Color.White, fontSize = 27.sp)
                }
                Spacer(Modifier.width(15.dp))
                Column(Modifier.weight(1f)) {
                    Text("Анимация снега", color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Добавь падающие снежинки в NOVYRA.", color = MutedText, fontSize = 12.sp)
                }
                Text("›", color = Purple, fontSize = 30.sp)
            }
        }
    }
}

@Composable
private fun SnowSettingsContent(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        TextButton(
            onClick = onBack,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
        ) {
            Text("‹  Настройки", color = Purple, fontSize = 14.sp)
        }

        Text("Анимация снега", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Снег",
                        color = SoftWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        if (enabled) "Снежинки падают поверх экранов NOVYRA."
                        else "Анимация снега отключена.",
                        color = MutedText,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF20B96B),
                        checkedBorderColor = Color(0xFF20B96B),
                        uncheckedThumbColor = Color(0xFFB8B8B8),
                        uncheckedTrackColor = Color(0xFF55515C),
                        uncheckedBorderColor = Color(0xFF77717F)
                    )
                )
            }
        }
    }
}

@Composable
private fun SnowfallOverlay() {
    val transition = rememberInfiniteTransition()
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000),
            repeatMode = RepeatMode.Restart
        ),
        label = "novyra_snowfall"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val density = this
        val tau = 6.283185f

        repeat(34) { index ->
            val phase = (index * 0.6180339f) % 1f
            val speed = 0.55f + (index % 5) * 0.13f
            val travel = (progress * speed + phase) % 1f
            val y = travel * height
            val drift = kotlin.math.sin((progress * tau + phase * tau).toDouble()).toFloat()
            val xBase = ((index * 0.173205f) % 1f) * width
            val x = (xBase + drift * (7f + (index % 4) * 3f) * density.density)
                .coerceIn(2f, width - 2f)
            val radius = (1.0f + (index % 3) * 0.55f) * density.density
            val alpha = 0.32f + (index % 4) * 0.12f

            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = radius,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun FriendProfileContent(
    friend: Friend,
    onBack: () -> Unit
) {
    var email by remember(friend.uid) { mutableStateOf("") }

    DisposableEffect(friend.uid) {
        val listener = NovyraPresence.listenPublicEmail(friend.uid) { visibleEmail ->
            email = visibleEmail
        }
        onDispose {
            NovyraPresence.removePublicEmailListener(friend.uid, listener)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        TextButton(
            onClick = onBack,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
        ) {
            Text("‹  Назад к чату", color = Purple, fontSize = 14.sp)
        }

        Spacer(Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.97f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.20f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 7.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(DeepPurple, Purple)))
                        .border(2.dp, Purple.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (friend.avatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = friend.avatarUrl,
                            contentDescription = "Аватар пользователя",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            friend.name.firstOrNull()?.uppercase() ?: "N",
                            color = Color.White,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    listOf(friend.name, friend.surname)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { "Пользователь NOVYRA" },
                    color = SoftWhite,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (friend.about.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.94f)),
                border = BorderStroke(1.dp, Purple.copy(alpha = 0.14f))
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text(
                        "О СЕБЕ",
                        color = Purple,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.height(9.dp))
                    Text(friend.about, color = SoftWhite, fontSize = 14.sp, lineHeight = 21.sp)
                }
            }
        }

        if (email.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.94f)),
                border = BorderStroke(1.dp, Purple.copy(alpha = 0.14f))
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text(
                        "ЭЛЕКТРОННАЯ ПОЧТА",
                        color = Purple,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.height(9.dp))
                    Text(email, color = SoftWhite, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun SecuritySettingsContent(
    currentUid: String,
    onBack: () -> Unit
) {
    var showOnlineStatus by remember(currentUid) { mutableStateOf(true) }
    var showMyEmail by remember(currentUid) { mutableStateOf(true) }

    DisposableEffect(currentUid) {
        val listener = NovyraPresence.listenShowOnlineStatus { enabled ->
            showOnlineStatus = enabled
        }
        onDispose {
            NovyraPresence.removeShowOnlineStatusListener(listener)
        }
    }

    DisposableEffect(currentUid) {
        val listener = NovyraPresence.listenShowMyEmail { enabled ->
            showMyEmail = enabled
        }
        onDispose {
            NovyraPresence.removeShowMyEmailListener(listener)
        }
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)) {
            Text("‹  Настройки", color = Purple, fontSize = 14.sp)
        }
        Text("Безопасность", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Показывать мой статус в сети",
                        color = SoftWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (showOnlineStatus) "Другие пользователи видят, когда ты в сети."
                        else "Другие пользователи видят «Был недавно».",
                        color = MutedText,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = showOnlineStatus,
                    onCheckedChange = { enabled ->
                        showOnlineStatus = enabled
                        NovyraPresence.setShowOnlineStatus(enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF20B96B),
                        checkedBorderColor = Color(0xFF20B96B),
                        uncheckedThumbColor = Color(0xFFB8B8B8),
                        uncheckedTrackColor = Color(0xFF55515C),
                        uncheckedBorderColor = Color(0xFF77717F)
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Показывать мою почту",
                        color = SoftWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (showMyEmail) "Другие пользователи могут видеть почту аккаунта."
                        else "Твоя почта скрыта от других пользователей.",
                        color = MutedText,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = showMyEmail,
                    onCheckedChange = { enabled ->
                        showMyEmail = enabled
                        NovyraPresence.setShowMyEmail(enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF20B96B),
                        checkedBorderColor = Color(0xFF20B96B),
                        uncheckedThumbColor = Color(0xFFB8B8B8),
                        uncheckedTrackColor = Color(0xFF55515C),
                        uncheckedBorderColor = Color(0xFF77717F)
                    )
                )
            }
        }
    }
}

@Composable
private fun RingtonePickerContent(
    selectedUri: String?,
    selectedName: String?,
    onSelectDefault: () -> Unit,
    onAddOwn: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)) {
            Text("‹  Настройки", color = Purple, fontSize = 14.sp)
        }
        Text("Своя мелодия", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Выбери мелодию, которую будут слышать при входящем звонке.", color = MutedText, fontSize = 12.sp)
        Spacer(Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onSelectDefault),
            shape = RoundedCornerShape(19.dp),
            colors = CardDefaults.cardColors(containerColor = Panel),
            border = if (selectedUri == null) BorderStroke(1.5.dp, Purple) else null
        ) {
            Row(
                Modifier.fillMaxWidth().padding(17.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("♫", color = Purple, fontSize = 25.sp)
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text("Тихая мелодия NOVYRA (по умолчанию)", color = SoftWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Встроенная мелодия NOVYRA", color = MutedText, fontSize = 12.sp)
                }
                if (selectedUri == null) Text("✓", color = Purple, fontSize = 22.sp)
            }
        }

        if (!selectedUri.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(19.dp),
                colors = CardDefaults.cardColors(containerColor = Panel),
                border = BorderStroke(1.5.dp, Purple)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(17.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("♫", color = Purple, fontSize = 25.sp)
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(selectedName ?: "Моя мелодия", color = SoftWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Выбрана для входящих звонков", color = MutedText, fontSize = 12.sp)
                    }
                    Text("✓", color = Purple, fontSize = 22.sp)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onAddOwn),
            shape = RoundedCornerShape(19.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(17.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(Purple.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", color = Purple, fontSize = 27.sp)
                }
                Spacer(Modifier.width(13.dp))
                Column {
                    Text("Добавить свою", color = SoftWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Выбрать аудиофайл на телефоне", color = MutedText, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ThemePickerContent(
    selectedThemeName: String,
    onSelectTheme: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)) {
            Text("‹  Настройки", color = Purple, fontSize = 14.sp)
        }
        Text("Своя тема", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Выбранная палитра меняет оформление NOVYRA.", color = MutedText, fontSize = 12.sp)
        Spacer(Modifier.height(22.dp))

        Text("15 ОБЫЧНЫХ ТЕМ", color = MutedText, fontSize = 10.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        novyraThemes.filter { !it.exclusive }.forEach { theme ->
            ThemeOptionCard(theme, selectedThemeName == theme.name) { onSelectTheme(theme.name) }
            Spacer(Modifier.height(9.dp))
        }

        Spacer(Modifier.height(12.dp))
        Text("ЭКСКЛЮЗИВНЫЕ ТЕМЫ", color = Purple, fontSize = 10.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        novyraThemes.filter { it.exclusive }.forEach { theme ->
            ThemeOptionCard(theme, selectedThemeName == theme.name) { onSelectTheme(theme.name) }
            Spacer(Modifier.height(9.dp))
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun ThemeOptionCard(
    theme: NovyraThemeOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = theme.panel),
        border = if (selected) androidx.compose.foundation.BorderStroke(1.5.dp, theme.accent) else null
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier.width(58.dp).height(48.dp).clip(RoundedCornerShape(12.dp))
                    .background(theme.background).padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(5.dp)).background(theme.panel))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.weight(1f).height(9.dp).clip(CircleShape).background(theme.accent))
                    Box(Modifier.weight(1f).height(9.dp).clip(CircleShape).background(theme.deepAccent))
                }
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(theme.name, color = theme.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    if (theme.exclusive) {
                        Spacer(Modifier.width(7.dp))
                        Text("EXCLUSIVE", color = theme.accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(theme.description, color = theme.muted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Text("✓", color = theme.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FriendsContent(
    codeInput: String,
    friendCode: String,
    socialMessage: String,
    loading: Boolean,
    friends: List<Friend>,
    requests: List<FriendRequest>,
    profiles: SnapshotStateMap<String, UserPreview>,
    onCodeInputChange: (String) -> Unit,
    onSendRequest: () -> Unit,
    onAcceptRequest: (FriendRequest) -> Unit,
    onRejectRequest: (FriendRequest) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(22.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item(key = "friends_header") {
            Column {
                Text("Друзья", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(7.dp))
                Text("Находи знакомых и добавляй их в NOVYRA.", color = MutedText, fontSize = 13.sp)
                Spacer(Modifier.height(23.dp))
            }
        }

        item(key = "friend_code_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
            ) {
                Column(Modifier.padding(19.dp)) {
                    Text("Твой код дружбы", color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Поделись этим кодом, чтобы тебя могли найти.", color = MutedText, fontSize = 12.sp)
                    Spacer(Modifier.height(17.dp))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (friendCode.isBlank()) "Создаём код..." else friendCode,
                            color = Purple, fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = 5.sp
                        )
                    }
                }
            }
        }

        item(key = "add_friend_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
            ) {
                Column(Modifier.padding(19.dp)) {
                    Text("Добавить друга", color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Введи восьмизначный код пользователя.", color = MutedText, fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    DarkTextField(value = codeInput, onValueChange = onCodeInputChange, label = "Код дружбы")
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        text = if (loading) "Отправляем..." else "Отправить заявку",
                        enabled = !loading && codeInput.length == 8,
                        onClick = onSendRequest
                    )
                    if (socialMessage.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(socialMessage, color = Purple, fontSize = 12.sp)
                    }
                }
            }
        }

        item(key = "friends_section_title") {
            Column {
                Spacer(Modifier.height(16.dp))
                Text(
                    "МОИ ДРУЗЬЯ · ${friends.size}",
                    color = MutedText, fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (friends.isEmpty()) {
            item(key = "friends_empty") {
                Text("Пока здесь никого нет. Отправь первую заявку!", color = MutedText, fontSize = 13.sp)
            }
        } else {
            items(friends, key = { "friend_${it.uid}" }) { friend ->
                FriendRow(
                    name = listOf(friend.name, friend.surname).filter { it.isNotBlank() }.joinToString(" "),
                    subtitle = friend.about,
                    avatarUrl = friend.avatarUrl
                )
            }
        }

        item(key = "requests_section_title") {
            Column {
                Spacer(Modifier.height(18.dp))
                HorizontalDivider(color = Color(0xFF493A58))
                Spacer(Modifier.height(13.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("ЗАЯВКИ В ДРУЗЬЯ", color = MutedText, fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(requests.size.toString(), color = Purple, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(3.dp))
            }
        }

        if (requests.isEmpty()) {
            item(key = "requests_empty") {
                EmptyContent(
                    symbol = "♧",
                    title = "Пока нет заявок",
                    subtitle = "Когда кто-нибудь захочет добавить тебя в друзья, заявка появится здесь."
                )
            }
        } else {
            items(requests, key = { "request_${it.fromUid}" }) { request ->
                val profile = profiles[request.fromUid]
                val displayName = listOf(profile?.name.orEmpty(), profile?.surname.orEmpty())
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                RequestCard(
                    name = displayName.ifBlank { "Пользователь NOVYRA" },
                    code = request.friendCode,
                    loading = loading,
                    onAccept = { onAcceptRequest(request) },
                    onReject = { onRejectRequest(request) }
                )
            }
        }

        item(key = "friends_bottom_space") { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun RequestCard(
    name: String,
    code: String,
    loading: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(DeepPurple, Purple))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        name.firstOrNull()?.uppercase() ?: "N",
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.width(13.dp))

                Column(Modifier.weight(1f)) {
                    Text(
                        name,
                        color = SoftWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text("Код: $code", color = MutedText, fontSize = 11.sp)
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Button(
                    onClick = onReject,
                    enabled = !loading,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF38202E)
                    )
                ) {
                    Text("Отклонить", color = Color(0xFFFFA9BA), fontSize = 12.sp)
                }

                Button(
                    onClick = onAccept,
                    enabled = !loading,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepPurple
                    )
                ) {
                    Text("Принять", color = Color.White, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ChatsContent(
    friends: List<Friend>,
    groups: List<GroupChat>,
    currentUid: String,
    repository: GroupChatRepository,
    groupsError: String,
    onOpenChat: (Friend) -> Unit,
    onOpenGroup: (GroupChat) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showCreateGroup by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var groupToLeave by remember { mutableStateOf<GroupChat?>(null) }
    var leavingGroup by remember { mutableStateOf(false) }
    var leaveError by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Чаты", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Твои личные и групповые переписки.", color = MutedText, fontSize = 13.sp)
            }
            Box {
                TextButton(onClick = { menuExpanded = true }) {
                    Text("+", color = Purple, fontSize = 32.sp, fontWeight = FontWeight.Light)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Создать группу") },
                        onClick = { menuExpanded = false; createError = ""; showCreateGroup = true }
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        if (groupsError.isNotBlank()) {
            Text(groupsError, color = Color(0xFFFF9EAE), fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
        }

        if (friends.isEmpty() && groups.isEmpty()) {
            EmptyContent(symbol = "✉", title = "Пока нет чатов", subtitle = "Добавь друзей или создай группу.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                if (groups.isNotEmpty()) {
                    item(key = "groups_title") {
                        Text("ГРУППЫ", color = MutedText, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    }
                    items(groups, key = { "group_${it.id}" }) { group ->
                        FriendRow(
                            name = group.name,
                            subtitle = group.lastMessage.ifBlank { "Групповая переписка · ${group.memberUids.size} участников" },
                            onClick = { onOpenGroup(group) },
                            onLongClick = { leaveError = ""; groupToLeave = group }
                        )
                    }
                    item(key = "personal_chats_title") {
                        Spacer(Modifier.height(5.dp))
                        Text("ЛИЧНЫЕ ЧАТЫ", color = MutedText, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    }
                } else {
                    item(key = "personal_chats_title") {
                        Text("ЛИЧНЫЕ ЧАТЫ", color = MutedText, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    }
                }

                items(friends, key = { "personal_${it.uid}" }) { friend ->
                    FriendRow(
                        name = listOf(friend.name, friend.surname).filter { it.isNotBlank() }.joinToString(" "),
                        subtitle = friend.about.ifBlank { "Нажми, чтобы открыть чат" },
                        avatarUrl = friend.avatarUrl,
                        presenceUid = friend.uid,
                        onClick = { onOpenChat(friend) }
                    )
                }
            }
        }
    }

    groupToLeave?.let { group ->
        AlertDialog(
            onDismissRequest = { if (!leavingGroup) groupToLeave = null },
            containerColor = Panel,
            title = { Text("Выйти из группы?", color = SoftWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Ты действительно хочешь выйти из группы «${group.name}»? Она исчезнет из твоего списка чатов.", color = MutedText)
                    if (leaveError.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(leaveError, color = Color(0xFFFF9EAE), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !leavingGroup,
                    onClick = {
                        leavingGroup = true
                        repository.leaveGroup(group, currentUid) { result ->
                            leavingGroup = false
                            result.onSuccess { groupToLeave = null; leaveError = "" }
                                .onFailure { leaveError = it.localizedMessage ?: "Не удалось выйти из группы." }
                        }
                    }
                ) {
                    Text(if (leavingGroup) "Выходим…" else "Выйти", color = Color(0xFFFF7B86))
                }
            },
            dismissButton = {
                TextButton(enabled = !leavingGroup, onClick = { groupToLeave = null }) {
                    Text("Отмена", color = MutedText)
                }
            }
        )
    }

    if (showCreateGroup) {
        CreateGroupDialog(
            friends = friends,
            creating = creating,
            error = createError,
            onDismiss = { if (!creating) showCreateGroup = false },
            onCreate = { groupName, selectedUids ->
                creating = true
                repository.createGroup(groupName, currentUid, selectedUids) { result ->
                    creating = false
                    result.onSuccess { showCreateGroup = false; createError = "" }
                        .onFailure { createError = it.localizedMessage ?: "Не удалось создать группу." }
                }
            }
        )
    }
}

@Composable
private fun CreateGroupDialog(
    friends: List<Friend>,
    creating: Boolean,
    error: String,
    onDismiss: () -> Unit,
    onCreate: (String, List<String>) -> Unit
) {
    var groupName by remember { mutableStateOf("") }
    var selectingFriends by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("Создать группу", color = SoftWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it.take(40) },
                    label = { Text("Название группы") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = SoftWhite, unfocusedTextColor = SoftWhite, focusedBorderColor = Purple, unfocusedBorderColor = MutedText, focusedLabelColor = Purple, unfocusedLabelColor = MutedText)
                )
                Spacer(Modifier.height(14.dp))
                Button(onClick = { selectingFriends = !selectingFriends }, colors = ButtonDefaults.buttonColors(containerColor = DeepPurple), modifier = Modifier.fillMaxWidth()) {
                    Text(if (selectingFriends) "Скрыть список друзей" else "Добавить друзей")
                }
                if (selectingFriends) {
                    if (friends.isEmpty()) Text("Сначала добавь друзей.", color = MutedText, modifier = Modifier.padding(top = 10.dp))
                    friends.forEach { friend ->
                        val checked = friend.uid in selected
                        Row(Modifier.fillMaxWidth().clickable { if (checked) selected.remove(friend.uid) else selected.add(friend.uid) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = { value -> if (value) selected.add(friend.uid) else selected.remove(friend.uid) }, colors = CheckboxDefaults.colors(checkedColor = Color(0xFF3987FF), uncheckedColor = MutedText))
                            Spacer(Modifier.width(6.dp))
                            Text(listOf(friend.name, friend.surname).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Пользователь NOVYRA" }, color = SoftWhite)
                        }
                    }
                }
                Text("Выбрано друзей: ${selected.size}", color = MutedText, fontSize = 12.sp)
                if (error.isNotBlank()) Text(error, color = Color(0xFFFF9EAE), fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(groupName, selected.toList()) }, enabled = !creating && groupName.isNotBlank() && selected.isNotEmpty()) {
                Text(if (creating) "Создаём…" else "Создать", color = Purple)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !creating) { Text("Отмена", color = MutedText) } }
    )
}

@Composable
private fun FriendRow(
    name: String,
    subtitle: String,
    avatarUrl: String = "",
    presenceUid: String = "",
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { onLongClick?.invoke() }
            ),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(47.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(DeepPurple, Purple))),
                contentAlignment = Alignment.Center
            ) {
                if (avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Аватар $name",
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        name.firstOrNull()?.uppercase() ?: "N",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.width(13.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    name.ifBlank { "Пользователь NOVYRA" },
                    color = SoftWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (presenceUid.isNotBlank()) {
                    PresenceText(uid = presenceUid)
                } else {
                    Text(
                        subtitle.ifBlank { "Друг в NOVYRA" },
                        color = MutedText,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text("›", color = Purple, fontSize = 26.sp)
        }
    }
}

@Composable
private fun MessageSelectionToolbar(
    selectedCount: Int,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Panel.copy(alpha = 0.88f))
            .border(1.dp, Purple.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$selectedCount выбрано",
            modifier = Modifier.weight(1f),
            color = SoftWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(DeepPurple.copy(alpha = 0.32f))
                .clickable(onClick = onCopy),
            contentAlignment = Alignment.Center
        ) {
            Text("▤", color = Purple, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(Color(0xFFB3263D).copy(alpha = 0.22f))
                .border(1.dp, Color(0xFFFF596B).copy(alpha = 0.55f), CircleShape)
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Text("▣", color = Color(0xFFFF596B), fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(Panel)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Text("×", color = MutedText, fontSize = 27.sp)
        }
    }
}

@Composable
private fun MessageSelectionDot(
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .padding(horizontal = 3.dp)
            .size(23.dp)
            .clip(CircleShape)
            .background(if (selected) Purple else Panel)
            .border(1.7.dp, if (selected) Purple else MutedText.copy(alpha = 0.65f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Text("✓", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MessageBulkDeleteMenu(
    canDeleteForEveryone: Boolean,
    deleting: Boolean,
    onDeleteForEveryone: () -> Unit,
    onDeleteForMe: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
        shape = RoundedCornerShape(23.dp),
        color = Panel,
        border = BorderStroke(1.dp, Purple.copy(alpha = 0.32f)),
        shadowElevation = 12.dp
    ) {
        Column(Modifier.fillMaxWidth().padding(15.dp)) {
            Text("Удалить выбранные сообщения", color = SoftWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (canDeleteForEveryone) {
                TextButton(
                    onClick = onDeleteForEveryone,
                    enabled = !deleting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Удалить у всех", color = Color(0xFFFF7B86), fontWeight = FontWeight.SemiBold)
                }
            }
            TextButton(
                onClick = onDeleteForMe,
                enabled = !deleting,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Удалить у меня", color = Purple, fontWeight = FontWeight.SemiBold)
            }
            TextButton(
                onClick = onCancel,
                enabled = !deleting,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Отмена", color = MutedText)
            }
            if (deleting) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Purple,
                    trackColor = MutedText.copy(alpha = 0.18f)
                )
            }
        }
    }
}

@Composable
private fun MessageDeleteDialog(
    isMine: Boolean,
    canDeleteForEveryone: Boolean,
    onDeleteForMe: () -> Unit,
    onDeleteForEveryone: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Удалить сообщение?", color = SoftWhite) },
        text = {
            Text(
                if (isMine) "Выберите, у кого удалить это сообщение."
                else "Сообщение будет скрыто только у вас.",
                color = MutedText
            )
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                if (isMine && canDeleteForEveryone) {
                    TextButton(onClick = onDeleteForEveryone) {
                        Text("Удалить у всех", color = Color(0xFFFF7B86))
                    }
                }
                TextButton(onClick = onDeleteForMe) {
                    Text("Удалить у меня", color = Purple)
                }
                TextButton(onClick = onDismiss) {
                    Text("Отмена", color = MutedText)
                }
            }
        },
        containerColor = Panel,
        titleContentColor = SoftWhite,
        textContentColor = MutedText
    )
}

@Composable
private fun CallActionIcon(isVideo: Boolean) {
    Canvas(Modifier.size(23.dp)) {
        val strokeWidth = size.minDimension * 0.095f
        if (!isVideo) {
            val handset = Path().apply {
                moveTo(size.width * 0.23f, size.height * 0.15f)
                cubicTo(
                    size.width * 0.16f, size.height * 0.15f,
                    size.width * 0.12f, size.height * 0.22f,
                    size.width * 0.15f, size.height * 0.30f
                )
                cubicTo(
                    size.width * 0.25f, size.height * 0.57f,
                    size.width * 0.43f, size.height * 0.75f,
                    size.width * 0.70f, size.height * 0.85f
                )
                cubicTo(
                    size.width * 0.78f, size.height * 0.88f,
                    size.width * 0.85f, size.height * 0.83f,
                    size.width * 0.85f, size.height * 0.76f
                )
                lineTo(size.width * 0.85f, size.height * 0.65f)
                cubicTo(
                    size.width * 0.85f, size.height * 0.61f,
                    size.width * 0.82f, size.height * 0.58f,
                    size.width * 0.78f, size.height * 0.57f
                )
                lineTo(size.width * 0.64f, size.height * 0.53f)
                cubicTo(
                    size.width * 0.60f, size.height * 0.52f,
                    size.width * 0.57f, size.height * 0.54f,
                    size.width * 0.54f, size.height * 0.58f
                )
                lineTo(size.width * 0.49f, size.height * 0.64f)
                cubicTo(
                    size.width * 0.39f, size.height * 0.58f,
                    size.width * 0.32f, size.height * 0.50f,
                    size.width * 0.27f, size.height * 0.40f
                )
                lineTo(size.width * 0.33f, size.height * 0.35f)
                cubicTo(
                    size.width * 0.36f, size.height * 0.32f,
                    size.width * 0.37f, size.height * 0.28f,
                    size.width * 0.35f, size.height * 0.24f
                )
                lineTo(size.width * 0.30f, size.height * 0.17f)
                close()
            }
            drawPath(
                path = handset,
                color = Purple,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        } else {
            drawRoundRect(
                color = Purple,
                topLeft = Offset(size.width * 0.10f, size.height * 0.25f),
                size = Size(size.width * 0.56f, size.height * 0.50f),
                cornerRadius = CornerRadius(size.width * 0.08f),
                style = Stroke(width = strokeWidth)
            )
            val lens = Path().apply {
                moveTo(size.width * 0.69f, size.height * 0.39f)
                lineTo(size.width * 0.91f, size.height * 0.27f)
                lineTo(size.width * 0.91f, size.height * 0.73f)
                lineTo(size.width * 0.69f, size.height * 0.61f)
                close()
            }
            drawPath(
                path = lens,
                color = Purple,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}


@Composable
private fun PresenceText(uid: String) {
    var presence by remember(uid) {
        mutableStateOf(PresenceStatus())
    }

    DisposableEffect(uid) {
        val listener = NovyraPresence.listenUserStatus(uid) { newStatus ->
            presence = newStatus
        }

        onDispose {
            NovyraPresence.removeUserStatusListener(uid, listener)
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        if (presence.isOnline) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF35D07F))
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "В сети",
                color = Color(0xFF35D07F),
                fontSize = 11.sp
            )
        } else {
            Text(
                "Был недавно",
                color = MutedText,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun ChatScreen(
    friend: Friend,
    myUid: String,
    repository: ChatRepository,
    onBack: () -> Unit,
    onOpenFriendProfile: () -> Unit,
    onStartCall: (Friend) -> Unit
) {
    val chatId = remember(myUid, friend.uid) {
        repository.getChatId(myUid, friend.uid)
    }

    var messages by remember(chatId) {
        mutableStateOf<List<ChatMessage>>(emptyList())
    }
    var messageText by remember(chatId) { mutableStateOf("") }
    var errorMessage by remember(chatId) { mutableStateOf("") }
    var sending by remember(chatId) { mutableStateOf(false) }
    var selectedMessageIds by remember(chatId) { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteMenu by remember(chatId) { mutableStateOf(false) }
    var bulkDeleting by remember(chatId) { mutableStateOf(false) }
    var showStickerPicker by remember(chatId) { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var hasInitiallyPositioned by remember(chatId) { mutableStateOf(false) }
    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            repository.ensureChat(myUid, friend.uid) { result ->
                result.onSuccess { onStartCall(friend) }
                    .onFailure {
                        errorMessage = it.localizedMessage
                            ?: "Не удалось подготовить личный чат для звонка."
                    }
            }
        } else {
            errorMessage = "Для голосового звонка нужен доступ к микрофону."
        }
    }

    fun requestVoiceCall() {
        callPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    DisposableEffect(chatId) {
        val listener = repository.listenMessages(
            chatId = chatId,
            onChanged = { updatedMessages ->
                messages = updatedMessages
                errorMessage = ""
            },
            onError = { exception ->
                errorMessage = exception.localizedMessage
                    ?: "Не удалось загрузить сообщения."
            }
        )
        onDispose { listener.remove() }
    }

    val visibleMessages = remember(messages, myUid) {
        messages.filterNot { myUid in it.deletedFor }
    }
    val selectionMode = selectedMessageIds.isNotEmpty()
    val selectedMessages = visibleMessages.filter { it.id in selectedMessageIds }
    val canDeleteSelectedForEveryone = selectedMessages.isNotEmpty() && selectedMessages.all {
        it.senderUid == myUid && it.createdAt > 0L &&
            System.currentTimeMillis() - it.createdAt <= 24L * 60L * 60L * 1000L
    }
    val clipboardContext = LocalContext.current
    val toggleMessageSelection: (String) -> Unit = { messageId ->
        selectedMessageIds = if (messageId in selectedMessageIds) {
            selectedMessageIds - messageId
        } else {
            selectedMessageIds + messageId
        }
        showBulkDeleteMenu = false
    }
    val copySelectedMessages: () -> Unit = {
        val copiedText = selectedMessages.sortedBy { it.createdAt }.joinToString("\n") { message ->
            decodeStickerMessage(message.text)?.emoji ?: message.text
        }
        if (copiedText.isNotBlank()) {
            val clipboard = clipboardContext.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("NOVYRA", copiedText))
        }
        selectedMessageIds = emptySet()
        showBulkDeleteMenu = false
    }

    val isNearBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            info.totalItemsCount == 0 ||
                    (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 2
        }
    }

    LaunchedEffect(chatId, visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            if (!hasInitiallyPositioned) {
                listState.scrollToItem(visibleMessages.lastIndex)
                hasInitiallyPositioned = true
            } else if (isNearBottom) {
                listState.animateScrollToItem(visibleMessages.lastIndex)
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .imePadding()
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 2.dp)
    ) {
        if (selectionMode) {
            MessageSelectionToolbar(
                selectedCount = selectedMessageIds.size,
                onCopy = copySelectedMessages,
                onDelete = { showBulkDeleteMenu = true },
                onClose = { selectedMessageIds = emptySet(); showBulkDeleteMenu = false }
            )
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Panel.copy(alpha = 0.72f))
                    .border(1.dp, Purple.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "‹",
                    color = Purple,
                    fontSize = 35.sp,
                    modifier = Modifier.clickable(onClick = onBack)
                )
                Spacer(Modifier.width(14.dp))
    
                Box(
                    Modifier
                        .size(45.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(DeepPurple, Purple)))
                        .clickable(onClick = onOpenFriendProfile),
                    contentAlignment = Alignment.Center
                ) {
                    if (friend.avatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = friend.avatarUrl,
                            contentDescription = "Аватар друга",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            friend.name.firstOrNull()?.uppercase() ?: "N",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
    
                Column(
                    Modifier.weight(1f).clickable(onClick = onOpenFriendProfile)
                ) {
                    Text(
                        listOf(friend.name, friend.surname)
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                            .ifBlank { "Пользователь NOVYRA" },
                        color = SoftWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    PresenceText(uid = friend.uid)
                }
    
                TextButton(
                    onClick = { requestVoiceCall() },
                    contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp)
                ) {
                    CallActionIcon(isVideo = false)
                }
                TextButton(
                    onClick = { errorMessage = "Видеозвонки подключим следующим этапом. Сейчас доступен голосовой звонок." },
                    contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp)
                ) {
                    CallActionIcon(isVideo = true)
                }
            }
    
    
        }
        HorizontalDivider(color = Panel)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            items(visibleMessages, key = { it.id }) { chatMessage ->
                val isMine = chatMessage.senderUid == myUid
                val sticker = remember(chatMessage.text) {
                    decodeStickerMessage(chatMessage.text)
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectionMode) {
                        MessageSelectionDot(selected = chatMessage.id in selectedMessageIds) {
                            toggleMessageSelection(chatMessage.id)
                        }
                    }
                    if (sticker != null) {
                        ChatStickerBubble(
                            sticker = sticker,
                            onLongPress = { toggleMessageSelection(chatMessage.id) },
                            onClick = { if (selectionMode) toggleMessageSelection(chatMessage.id) }
                        )
                    } else {
                        Card(
                            modifier = Modifier
                                .widthIn(max = 285.dp)
                                .combinedClickable(
                                    onClick = { if (selectionMode) toggleMessageSelection(chatMessage.id) },
                                    onLongClick = { toggleMessageSelection(chatMessage.id) }
                                ),
                            shape = RoundedCornerShape(
                                topStart = 19.dp,
                                topEnd = 19.dp,
                                bottomStart = if (isMine) 19.dp else 5.dp,
                                bottomEnd = if (isMine) 5.dp else 19.dp
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isMine) DeepPurple else Panel
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isMine) Purple.copy(alpha = 0.42f)
                                else Purple.copy(alpha = 0.14f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Text(
                                chatMessage.text,
                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp),
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        if (showBulkDeleteMenu) {
            MessageBulkDeleteMenu(
                canDeleteForEveryone = canDeleteSelectedForEveryone,
                deleting = bulkDeleting,
                onDeleteForEveryone = {
                    bulkDeleting = true
                    repository.deleteManyForEveryone(chatId, selectedMessages, myUid) { result ->
                        bulkDeleting = false
                        result.onSuccess {
                            selectedMessageIds = emptySet()
                            showBulkDeleteMenu = false
                        }.onFailure { errorMessage = it.localizedMessage ?: "Не удалось удалить выбранные сообщения у всех." }
                    }
                },
                onDeleteForMe = {
                    bulkDeleting = true
                    repository.deleteManyForMe(chatId, selectedMessages, myUid) { result ->
                        bulkDeleting = false
                        result.onSuccess {
                            selectedMessageIds = emptySet()
                            showBulkDeleteMenu = false
                        }.onFailure { errorMessage = it.localizedMessage ?: "Не удалось удалить выбранные сообщения." }
                    }
                },
                onCancel = { showBulkDeleteMenu = false }
            )
        }

        if (showBulkDeleteMenu) {
            MessageBulkDeleteMenu(
                canDeleteForEveryone = canDeleteSelectedForEveryone,
                deleting = bulkDeleting,
                onDeleteForEveryone = {
                    bulkDeleting = true
                    repository.deleteManyForEveryone(group.id, selectedMessages, myUid) { result ->
                        bulkDeleting = false
                        result.onSuccess {
                            selectedMessageIds = emptySet()
                            showBulkDeleteMenu = false
                        }.onFailure { error = it.localizedMessage ?: "Не удалось удалить выбранные сообщения у всех." }
                    }
                },
                onDeleteForMe = {
                    bulkDeleting = true
                    repository.deleteManyForMe(group.id, selectedMessages, myUid) { result ->
                        bulkDeleting = false
                        result.onSuccess {
                            selectedMessageIds = emptySet()
                            showBulkDeleteMenu = false
                        }.onFailure { error = it.localizedMessage ?: "Не удалось удалить выбранные сообщения." }
                    }
                },
                onCancel = { showBulkDeleteMenu = false }
            )
        }

        if (visibleMessages.isNotEmpty() && !isNearBottom) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 5.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Panel)
                        .border(1.dp, Purple.copy(alpha = 0.65f), CircleShape)
                        .clickable {
                            coroutineScope.launch {
                                listState.animateScrollToItem(visibleMessages.lastIndex)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("↓", color = Purple, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (errorMessage.isNotBlank()) {
            Text(errorMessage, color = Color(0xFFFF9EAE), fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Кнопка стикеров (улыбка) слева от строки ввода
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (showStickerPicker) DeepPurple else Panel)
                    .border(
                        width = 1.dp,
                        color = if (showStickerPicker) Purple else MutedText.copy(alpha = 0.30f),
                        shape = CircleShape
                    )
                    .clickable {
                        showStickerPicker = !showStickerPicker
                        if (showStickerPicker) {
                            keyboardController?.hide()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                StickerFaceIcon(isActive = showStickerPicker)
            }

            Spacer(Modifier.width(8.dp))

            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it.take(4000) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Сообщение...", color = MutedText) },
                shape = RoundedCornerShape(22.dp),
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SoftWhite,
                    unfocusedTextColor = SoftWhite,
                    focusedBorderColor = Purple,
                    unfocusedBorderColor = MutedText.copy(alpha = 0.35f),
                    cursorColor = Purple,
                    focusedContainerColor = Panel,
                    unfocusedContainerColor = Panel
                )
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    val textToSend = messageText.trim()
                    if (textToSend.isNotBlank() && !sending) {
                        sending = true
                        repository.sendMessage(
                            myUid = myUid,
                            friendUid = friend.uid,
                            text = textToSend
                        ) { result ->
                            sending = false
                            result.onSuccess {
                                messageText = ""
                                errorMessage = ""
                            }.onFailure { exception ->
                                errorMessage = exception.localizedMessage
                                    ?: "Не удалось отправить сообщение."
                            }
                        }
                    }
                },
                enabled = messageText.isNotBlank() && !sending && myUid.isNotBlank(),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(49.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
            ) {
                Text("➤", color = Color.White, fontSize = 20.sp)
            }
        }

        NovyraStickerPicker(
            visible = showStickerPicker,
            enabled = !sending && myUid.isNotBlank(),
            onSelectSticker = { sticker ->
                if (!sending && myUid.isNotBlank()) {
                    sending = true
                    repository.sendMessage(
                        myUid = myUid,
                        friendUid = friend.uid,
                        text = encodeStickerMessage(sticker)
                    ) { result ->
                        sending = false
                        result.onSuccess {
                            errorMessage = ""
                        }.onFailure { exception ->
                            errorMessage = exception.localizedMessage
                                ?: "Не удалось отправить стикер."
                        }
                    }
                }
            }
        )
    }

}

@Composable
private fun GroupChatScreen(
    group: GroupChat,
    myUid: String,
    repository: GroupChatRepository,
    onBack: () -> Unit
) {
    var messages by remember(group.id) {
        mutableStateOf<List<GroupChatMessage>>(emptyList())
    }
    var input by remember(group.id) { mutableStateOf("") }
    var error by remember(group.id) { mutableStateOf("") }
    var sending by remember(group.id) { mutableStateOf(false) }
    var selectedMessageIds by remember(group.id) { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteMenu by remember(group.id) { mutableStateOf(false) }
    var bulkDeleting by remember(group.id) { mutableStateOf(false) }
    var showStickerPicker by remember(group.id) { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var hasInitiallyPositioned by remember(group.id) { mutableStateOf(false) }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val senderProfiles = remember(group.id) {
        mutableStateMapOf<String, UserPreview>()
    }
    val loadingSenderProfiles = remember(group.id) {
        mutableSetOf<String>()
    }

    DisposableEffect(group.id) {
        val registration = repository.listenMessages(
            group.id,
            { messages = it; error = "" },
            { error = it.localizedMessage ?: "Не удалось загрузить сообщения." }
        )
        onDispose { registration.remove() }
    }

package com.example.novyra
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.content.Context
import android.net.Uri
import android.content.Intent
import android.provider.OpenableColumns
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.novyra.ui.theme.NOVYRATheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.storage.FirebaseStorage
import coil.compose.AsyncImage

private var Purple by mutableStateOf(Color(0xFFC58BFF))
private var DeepPurple by mutableStateOf(Color(0xFF7B3FE4))
private var DarkBackground by mutableStateOf(Color(0xFF080611))
private var Panel by mutableStateOf(Color(0xFF1B1428))
private var MutedText by mutableStateOf(Color(0xFFC2B6D2))
private var SoftWhite by mutableStateOf(Color(0xFFFFF9FF))

private data class NovyraThemeOption(
    val name: String,
    val background: Color,
    val panel: Color,
    val accent: Color,
    val deepAccent: Color,
    val muted: Color,
    val text: Color = Color(0xFFFFFAFF),
    val description: String,
    val exclusive: Boolean = false
)

private val novyraThemes = listOf(
    NovyraThemeOption("NOVYRA Purple", Color(0xFF080611), Color(0xFF1B1428), Color(0xFFC58BFF), Color(0xFF7B3FE4), Color(0xFFC2B6D2), description = "Фирменная фиолетовая тема."),
    NovyraThemeOption("Midnight Blue", Color(0xFF07101F), Color(0xFF111E32), Color(0xFF75B8FF), Color(0xFF2864B8), Color(0xFFAFBED2), description = "Спокойные полуночные оттенки."),
    NovyraThemeOption("Ocean", Color(0xFF061517), Color(0xFF102629), Color(0xFF5DE0D0), Color(0xFF087F83), Color(0xFFA9C9C7), description = "Глубокий цвет океана."),
    NovyraThemeOption("Emerald", Color(0xFF07150F), Color(0xFF14271D), Color(0xFF72E6A1), Color(0xFF23834D), Color(0xFFB1C9B9), description = "Изумрудные оттенки."),
    NovyraThemeOption("Ruby", Color(0xFF19090F), Color(0xFF2A141D), Color(0xFFFF7899), Color(0xFFAA294F), Color(0xFFD0B1BB), description = "Глубокий рубиновый стиль."),
    NovyraThemeOption("Rose", Color(0xFF1A0C17), Color(0xFF2B1728), Color(0xFFFF9BCB), Color(0xFFB64E88), Color(0xFFD5B9CC), description = "Мягкие розовые оттенки."),
    NovyraThemeOption("Sunset", Color(0xFF1C0E0A), Color(0xFF302017), Color(0xFFFFA36E), Color(0xFFC65332), Color(0xFFD8BBAA), description = "Тёплые краски заката."),
    NovyraThemeOption("Amber", Color(0xFF191306), Color(0xFF2B2412), Color(0xFFFFD166), Color(0xFFB77B20), Color(0xFFD2C5A5), description = "Янтарное свечение."),
    NovyraThemeOption("Arctic", Color(0xFF0B151B), Color(0xFF172832), Color(0xFF9DEBFF), Color(0xFF438CA8), Color(0xFFB9CDD4), description = "Холодная арктическая палитра."),
    NovyraThemeOption("Graphite", Color(0xFF101114), Color(0xFF202226), Color(0xFFD1D5DF), Color(0xFF697386), Color(0xFFB5BAC5), description = "Сдержанный графит."),
    NovyraThemeOption("Lavender", Color(0xFF120E1C), Color(0xFF241B34), Color(0xFFC4A7FF), Color(0xFF8060C8), Color(0xFFC2B8D5), description = "Нежная лавандовая тема."),
    NovyraThemeOption("Neon", Color(0xFF080D12), Color(0xFF141E25), Color(0xFF6DFFDA), Color(0xFF00A88A), Color(0xFFB1C9C5), description = "Яркие неоновые акценты."),
    NovyraThemeOption("Sakura", Color(0xFF190F15), Color(0xFF2B1B25), Color(0xFFFFB6C9), Color(0xFFC56B8C), Color(0xFFD4BCC5), description = "Светлая сакура на тёмном фоне."),
    NovyraThemeOption("Crimson", Color(0xFF17090A), Color(0xFF2A1517), Color(0xFFFF7777), Color(0xFFB52D37), Color(0xFFD2B4B5), description = "Насыщенный алый стиль."),
    NovyraThemeOption("Gold", Color(0xFF171207), Color(0xFF2A2312), Color(0xFFFFD978), Color(0xFF9F7728), Color(0xFFD0C3A4), description = "Элегантные золотые акценты."),
    NovyraThemeOption("GTA 6", Color(0xFF190B1B), Color(0xFF2B1529), Color(0xFFFF75C8), Color(0xFFE36A43), Color(0xFFD7B6CF), description = "Неоновый розовый и тёплый закат.", exclusive = true),
    NovyraThemeOption("Call of Duty", Color(0xFF11140F), Color(0xFF22291C), Color(0xFFC4D18A), Color(0xFF687B35), Color(0xFFBEC5AE), description = "Тактическая графитово-оливковая палитра.", exclusive = true),
    NovyraThemeOption("Roblox", Color(0xFF170B0B), Color(0xFF2A1717), Color(0xFFFF6969), Color(0xFFB82E35), Color(0xFFD3B8B8), description = "Контрастные красные акценты.", exclusive = true),
    NovyraThemeOption("Minecraft", Color(0xFF10170D), Color(0xFF202B19), Color(0xFF9BD66B), Color(0xFF527D35), Color(0xFFC0CBAF), description = "Зелёные и земляные оттенки.", exclusive = true)
)

private fun applyNovyraTheme(theme: NovyraThemeOption) {
    DarkBackground = theme.background
    Panel = theme.panel
    Purple = theme.accent
    DeepPurple = theme.deepAccent
    MutedText = theme.muted
    SoftWhite = theme.text
}

private data class UserPreview(
    val name: String = "",
    val surname: String = "",
    val about: String = "",
    val avatarUrl: String = ""
)

// ==================== АНИМИРОВАННЫЕ СТИКЕРЫ NOVYRA ====================

private enum class StickerMotion {
    BOUNCE, WOBBLE, PULSE, FLOAT, SPIN_WIGGLE
}

private data class NovyraSticker(
    val id: String,
    val emoji: String,
    val title: String,
    val glowStart: Color,
    val glowEnd: Color,
    val motion: StickerMotion
)

private data class StickerPack(
    val id: String,
    val icon: String,
    val name: String,
    val stickers: List<NovyraSticker>
)

private const val STICKER_PREFIX = "[[NOVYRA_STICKER:"
private const val STICKER_SUFFIX = "]]"

private val novyraStickerPacks = listOf(
    StickerPack(
        id = "emotions",
        icon = "😍",
        name = "Эмоции",
        stickers = listOf(
            NovyraSticker("emo_love", "😍", "Влюблён", Color(0xFFFF5E9C), Color(0xFFB978FF), StickerMotion.PULSE),
            NovyraSticker("emo_laugh", "🤣", "Ржунимагу", Color(0xFFFFB74D), Color(0xFFFF7043), StickerMotion.WOBBLE),
            NovyraSticker("emo_cool", "😎", "На стиле", Color(0xFF4FC3F7), Color(0xFF7135C8), StickerMotion.FLOAT),
            NovyraSticker("emo_party", "🥳", "Праздник", Color(0xFFFF80AB), Color(0xFFFFD54F), StickerMotion.BOUNCE),
            NovyraSticker("emo_plead", "🥺", "Ну пожалста", Color(0xFF90CAF9), Color(0xFFCE93D8), StickerMotion.WOBBLE),
            NovyraSticker("emo_mindblown", "🤯", "Взрыв мозга", Color(0xFFFF7043), Color(0xFFE040FB), StickerMotion.PULSE),
            NovyraSticker("emo_angel", "😇", "Ангелочек", Color(0xFF80DEEA), Color(0xFFFFF59D), StickerMotion.FLOAT),
            NovyraSticker("emo_devil", "😈", "Чертенок", Color(0xFFE040FB), Color(0xFF651FFF), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("emo_kiss", "😘", "Чмок", Color(0xFFFF4081), Color(0xFFFF80AB), StickerMotion.PULSE),
            NovyraSticker("emo_cry", "😭", "Рыдаю", Color(0xFF40C4FF), Color(0xFF536DFE), StickerMotion.WOBBLE),
            NovyraSticker("emo_sleep", "😴", "Сплю", Color(0xFF7986CB), Color(0xFF4DD0E1), StickerMotion.FLOAT),
            NovyraSticker("emo_star", "🤩", "Восторг", Color(0xFFFFD740), Color(0xFFFF6E40), StickerMotion.BOUNCE),
            NovyraSticker("emo_melting", "🫠", "Таю", Color(0xFFFFCA28), Color(0xFFFF8A65), StickerMotion.FLOAT),
            NovyraSticker("emo_salute", "🫡", "Так точно", Color(0xFF69F0AE), Color(0xFF00B0FF), StickerMotion.BOUNCE),
            NovyraSticker("emo_peek", "🫣", "Подглядываю", Color(0xFFF48FB1), Color(0xFFB39DDB), StickerMotion.WOBBLE),
            NovyraSticker("emo_clown", "🤡", "Клоун", Color(0xFFFF5252), Color(0xFFFFD740), StickerMotion.SPIN_WIGGLE)
        )
    ),
    StickerPack(
        id = "animals",
        icon = "🦊",
        name = "Зверята",
        stickers = listOf(
            NovyraSticker("ani_cat_love", "😻", "Кот влюблён", Color(0xFFFF80AB), Color(0xFFFFD54F), StickerMotion.PULSE),
            NovyraSticker("ani_cat_laugh", "😹", "Кот смеётся", Color(0xFFFFB74D), Color(0xFF4FC3F7), StickerMotion.WOBBLE),
            NovyraSticker("ani_fox", "🦊", "Лисичка", Color(0xFFFF7043), Color(0xFFFFCA28), StickerMotion.BOUNCE),
            NovyraSticker("ani_panda", "🐼", "Панда", Color(0xFF80CBC4), Color(0xFFB39DDB), StickerMotion.WOBBLE),
            NovyraSticker("ani_unicorn", "🦄", "Единорог", Color(0xFFEA80FC), Color(0xFF80D8FF), StickerMotion.FLOAT),
            NovyraSticker("ani_dino", "🦖", "Дино", Color(0xFF69F0AE), Color(0xFF00E676), StickerMotion.BOUNCE),
            NovyraSticker("ani_bunny", "🐰", "Зайка", Color(0xFFF8BBD0), Color(0xFFE1BEE7), StickerMotion.BOUNCE),
            NovyraSticker("ani_bear", "🧸", "Мишка", Color(0xFFD7CCC8), Color(0xFFFFAB91), StickerMotion.WOBBLE),
            NovyraSticker("ani_frog", "🐸", "Лягуш", Color(0xFFAEEA00), Color(0xFF00E676), StickerMotion.BOUNCE),
            NovyraSticker("ani_penguin", "🐧", "Пингвин", Color(0xFF81D4FA), Color(0xFFB0BEC5), StickerMotion.WOBBLE),
            NovyraSticker("ani_dragon", "🐉", "Дракон", Color(0xFFFF5252), Color(0xFFFFAB40), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("ani_butterfly", "🦋", "Бабочка", Color(0xFF40C4FF), Color(0xFFE040FB), StickerMotion.FLOAT),
            NovyraSticker("ani_dog", "🐶", "Пёсель", Color(0xFFFFCC80), Color(0xFFFF8A65), StickerMotion.BOUNCE),
            NovyraSticker("ani_owl", "🦉", "Сова", Color(0xFFB39DDB), Color(0xFF7986CB), StickerMotion.FLOAT)
        )
    ),
    StickerPack(
        id = "reactions",
        icon = "🔥",
        name = "Реакции",
        stickers = listOf(
            NovyraSticker("rea_fire", "🔥", "Огонь!", Color(0xFFFF3D00), Color(0xFFFFD600), StickerMotion.PULSE),
            NovyraSticker("rea_heart", "💖", "Сердечко", Color(0xFFFF1744), Color(0xFFFF80AB), StickerMotion.PULSE),
            NovyraSticker("rea_100", "💯", "Сотка", Color(0xFFFF5252), Color(0xFFFF4081), StickerMotion.BOUNCE),
            NovyraSticker("rea_crown", "👑", "Король", Color(0xFFFFD700), Color(0xFFFFA000), StickerMotion.FLOAT),
            NovyraSticker("rea_clap", "👏", "Браво", Color(0xFFFFD54F), Color(0xFFFF8A65), StickerMotion.WOBBLE),
            NovyraSticker("rea_boom", "💥", "Бум!", Color(0xFFFF6D00), Color(0xFFFFEA00), StickerMotion.PULSE),
            NovyraSticker("rea_bolt", "⚡", "Молния", Color(0xFFFFEA00), Color(0xFF00E5FF), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("rea_sparkle", "✨", "Магия", Color(0xFFE040FB), Color(0xFFFFD740), StickerMotion.PULSE),
            NovyraSticker("rea_like", "👍", "Супер", Color(0xFF448AFF), Color(0xFF00E5FF), StickerMotion.BOUNCE),
            NovyraSticker("rea_broken", "💔", "Разбито", Color(0xFFFF1744), Color(0xFF880E4F), StickerMotion.WOBBLE),
            NovyraSticker("rea_confetti", "🎉", "Ура!", Color(0xFFFF4081), Color(0xFF00E676), StickerMotion.BOUNCE),
            NovyraSticker("rea_skull", "💀", "Умер со смеху", Color(0xFFB0BEC5), Color(0xFF7C4DFF), StickerMotion.WOBBLE),
            NovyraSticker("rea_eyes", "👀", "Смотрю", Color(0xFF80D8FF), Color(0xFFB388FF), StickerMotion.WOBBLE),
            NovyraSticker("rea_ok", "👌", "Идеально", Color(0xFF69F0AE), Color(0xFF40C4FF), StickerMotion.FLOAT)
        )
    ),
    StickerPack(
        id = "gaming",
        icon = "🎮",
        name = "Гейминг",
        stickers = listOf(
            NovyraSticker("gam_pad", "🎮", "Погнали!", Color(0xFF7C4DFF), Color(0xFF00E5FF), StickerMotion.WOBBLE),
            NovyraSticker("gam_rocket", "🚀", "На взлёт", Color(0xFFFF5252), Color(0xFFFFAB40), StickerMotion.FLOAT),
            NovyraSticker("gam_trophy", "🏆", "Победа", Color(0xFFFFD700), Color(0xFFFF6D00), StickerMotion.BOUNCE),
            NovyraSticker("gam_gem", "💎", "Алмаз", Color(0xFF00E5FF), Color(0xFF2979FF), StickerMotion.PULSE),
            NovyraSticker("gam_ghost", "👾", "Ретро", Color(0xFFE040FB), Color(0xFF651FFF), StickerMotion.BOUNCE),
            NovyraSticker("gam_swords", "⚔️", "В бой", Color(0xFF90A4AE), Color(0xFFFF5252), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("gam_target", "🎯", "В яблочко", Color(0xFFFF1744), Color(0xFFFFD740), StickerMotion.PULSE),
            NovyraSticker("gam_robot", "🤖", "Киборг", Color(0xFF40C4FF), Color(0xFF69F0AE), StickerMotion.WOBBLE),
            NovyraSticker("gam_dice", "🎲", "Удача", Color(0xFFFF80AB), Color(0xFF7C4DFF), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("gam_headphones", "🎧", "На вайбе", Color(0xFFB388FF), Color(0xFF00B0FF), StickerMotion.FLOAT),
            NovyraSticker("gam_bomb", "💣", "Бомба", Color(0xFFFF3D00), Color(0xFF455A64), StickerMotion.PULSE),
            NovyraSticker("gam_shield", "🛡️", "Защита", Color(0xFF448AFF), Color(0xFF80D8FF), StickerMotion.FLOAT)
        )
    ),
    StickerPack(
        id = "food",
        icon = "🍕",
        name = "Еда",
        stickers = listOf(
            NovyraSticker("food_pizza", "🍕", "Пицца", Color(0xFFFF7043), Color(0xFFFFCA28), StickerMotion.WOBBLE),
            NovyraSticker("food_burger", "🍔", "Бургер", Color(0xFFFFA726), Color(0xFF8D6E63), StickerMotion.BOUNCE),
            NovyraSticker("food_boba", "🧋", "Бабл-ти", Color(0xFFCE93D8), Color(0xFFFFAB91), StickerMotion.WOBBLE),
            NovyraSticker("food_donut", "🍩", "Пончик", Color(0xFFFF80AB), Color(0xFFFFCC80), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("food_ramen", "🍜", "Рамен", Color(0xFFFF8A65), Color(0xFFFFD54F), StickerMotion.FLOAT),
            NovyraSticker("food_ice", "🍦", "Мороженое", Color(0xFF80DEEA), Color(0xFFF48FB1), StickerMotion.WOBBLE),
            NovyraSticker("food_coffee", "☕", "Кофеёк", Color(0xFFA1887F), Color(0xFFFFCC80), StickerMotion.FLOAT),
            NovyraSticker("food_cake", "🎂", "Тортик", Color(0xFFFF4081), Color(0xFFFFD740), StickerMotion.BOUNCE),
            NovyraSticker("food_sushi", "🍣", "Суши", Color(0xFFFF7043), Color(0xFF80CBC4), StickerMotion.WOBBLE),
            NovyraSticker("food_strawberry", "🍓", "Клубничка", Color(0xFFFF1744), Color(0xFF69F0AE), StickerMotion.PULSE),
            NovyraSticker("food_fries", "🍟", "Картошка", Color(0xFFFFD600), Color(0xFFFF3D00), StickerMotion.BOUNCE),
            NovyraSticker("food_popcorn", "🍿", "Попкорн", Color(0xFFFFEA00), Color(0xFFFF5252), StickerMotion.BOUNCE)
        )
    ),
    StickerPack(
        id = "cosmos",
        icon = "🌌",
        name = "Космос",
        stickers = listOf(
            NovyraSticker("cos_saturn", "🪐", "Сатурн", Color(0xFFB388FF), Color(0xFFFFAB40), StickerMotion.FLOAT),
            NovyraSticker("cos_moon", "🌙", "Луна", Color(0xFFFFF59D), Color(0xFF7986CB), StickerMotion.FLOAT),
            NovyraSticker("cos_ufo", "🛸", "НЛО", Color(0xFF69F0AE), Color(0xFF00E5FF), StickerMotion.WOBBLE),
            NovyraSticker("cos_rainbow", "🌈", "Радуга", Color(0xFFFF4081), Color(0xFF00E5FF), StickerMotion.PULSE),
            NovyraSticker("cos_comet", "☄️", "Комета", Color(0xFFFF6D00), Color(0xFF40C4FF), StickerMotion.FLOAT),
            NovyraSticker("cos_crystal", "🔮", "Шар судьбы", Color(0xFFE040FB), Color(0xFF651FFF), StickerMotion.PULSE),
            NovyraSticker("cos_flower", "🌸", "Сакура", Color(0xFFFF80AB), Color(0xFFF8BBD0), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("cos_wave", "🌊", "Волна", Color(0xFF00B0FF), Color(0xFF64FFDA), StickerMotion.WOBBLE),
            NovyraSticker("cos_sun", "☀️", "Солнышко", Color(0xFFFFD600), Color(0xFFFF9100), StickerMotion.SPIN_WIGGLE),
            NovyraSticker("cos_star", "🌟", "Звезда", Color(0xFFFFEA00), Color(0xFFE040FB), StickerMotion.PULSE),
            NovyraSticker("cos_alien", "👽", "Пришелец", Color(0xFF76FF03), Color(0xFF00E5FF), StickerMotion.FLOAT),
            NovyraSticker("cos_galaxy", "🌌", "Галактика", Color(0xFF7C4DFF), Color(0xFFFF4081), StickerMotion.PULSE)
        )
    )
)

private val allNovyraStickersById: Map<String, NovyraSticker> =
    novyraStickerPacks.flatMap { it.stickers }.associateBy { it.id }

private fun encodeStickerMessage(sticker: NovyraSticker): String =
    "$STICKER_PREFIX${sticker.id}$STICKER_SUFFIX"

private fun decodeStickerMessage(text: String): NovyraSticker? {
    val trimmed = text.trim()
    if (!trimmed.startsWith(STICKER_PREFIX) || !trimmed.endsWith(STICKER_SUFFIX)) return null
    val id = trimmed.removePrefix(STICKER_PREFIX).removeSuffix(STICKER_SUFFIX)
    return allNovyraStickersById[id]
}

@Composable
private fun StickerFaceIcon(isActive: Boolean) {
    Canvas(Modifier.size(25.dp)) {
        val strokeWidth = size.minDimension * 0.085f
        val color = if (isActive) SoftWhite else Purple
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.42f

        // Контур смайлика
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // Глаза
        val eyeRadius = size.minDimension * 0.055f
        drawCircle(
            color = color,
            radius = eyeRadius,
            center = Offset(size.width * 0.37f, size.height * 0.41f)
        )
        drawCircle(
            color = color,
            radius = eyeRadius,
            center = Offset(size.width * 0.63f, size.height * 0.41f)
        )

        // Улыбка
        val smilePath = Path().apply {
            moveTo(size.width * 0.33f, size.height * 0.56f)
            cubicTo(
                size.width * 0.40f, size.height * 0.70f,
                size.width * 0.60f, size.height * 0.70f,
                size.width * 0.67f, size.height * 0.56f
            )
        }
        drawPath(
            path = smilePath,
            color = color,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round
            )
        )
    }
}

@Composable
private fun AnimatedStickerVisual(
    sticker: NovyraSticker,
    size: Dp,
    phaseOffset: Int = 0,
    interactivePop: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    var popTrigger by remember { mutableIntStateOf(0) }

    val popScale by animateFloatAsState(
        targetValue = if (popTrigger % 2 == 1) 1.24f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        finishedListener = {
            if (popTrigger % 2 == 1) popTrigger++
        },
        label = "sticker_pop"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "sticker_idle_${sticker.id}")
    val duration = 1350 + (phaseOffset % 5) * 140

    val wave by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sticker_wave"
    )

    val scaleMod = when (sticker.motion) {
        StickerMotion.PULSE -> 1f + 0.08f * wave
        StickerMotion.BOUNCE -> 1f + 0.05f * kotlin.math.abs(wave)
        else -> 1f + 0.03f * wave
    }

    val rotationMod = when (sticker.motion) {
        StickerMotion.WOBBLE -> 9f * wave
        StickerMotion.SPIN_WIGGLE -> 15f * wave
        StickerMotion.FLOAT -> 4f * wave
        else -> 0f
    }

    val translateYMod = when (sticker.motion) {
        StickerMotion.BOUNCE -> -6f * kotlin.math.abs(wave)
        StickerMotion.FLOAT -> -5f * wave
        else -> 0f
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scaleMod * popScale
                scaleY = scaleMod * popScale
                rotationZ = rotationMod
                translationY = translateYMod
            }
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.radialGradient(
                    listOf(
                        sticker.glowStart.copy(alpha = 0.28f),
                        sticker.glowEnd.copy(alpha = 0.12f),
                        Color.Transparent
                    )
                )
            )
            .then(
                if (onClick != null || interactivePop || onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = {
                            if (interactivePop) popTrigger++
                            onClick?.invoke()
                        },
                        onLongClick = { onLongClick?.invoke() }
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = sticker.emoji,
            fontSize = (size.value * 0.64f).sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ChatStickerBubble(
    sticker: NovyraSticker,
    onLongPress: () -> Unit,
    onClick: () -> Unit = {}
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val entranceScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.35f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sticker_entrance"
    )

    Box(
        modifier = Modifier
            .scale(entranceScale)
            .padding(vertical = 2.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress),
        contentAlignment = Alignment.Center
    ) {
        AnimatedStickerVisual(
            sticker = sticker,
            size = 118.dp,
            phaseOffset = sticker.id.hashCode(),
            interactivePop = true,
            onLongClick = onLongPress
        )
    }
}

@Composable
private fun NovyraStickerPicker(
    visible: Boolean,
    enabled: Boolean,
    onSelectSticker: (NovyraSticker) -> Unit
) {
    var selectedPackIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentPack = novyraStickerPacks.getOrElse(selectedPackIndex) { novyraStickerPacks.first() }

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
        exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(140))
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 4.dp),
            shape = RoundedCornerShape(24.dp),
            color = Panel,
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.28f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(275.dp)
                    .padding(top = 10.dp, start = 10.dp, end = 10.dp, bottom = 6.dp)
            ) {
                // Вкладки категорий стикеров
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(novyraStickerPacks.size) { index ->
                        val pack = novyraStickerPacks[index]
                        val isSelected = index == selectedPackIndex
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) DeepPurple.copy(alpha = 0.85f)
                                    else DarkBackground.copy(alpha = 0.65f)
                                )
                                .border(
                                    width = if (isSelected) 1.dp else 0.dp,
                                    color = if (isSelected) Purple else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedPackIndex = index }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(pack.icon, fontSize = 15.sp)
                            Text(
                                pack.name,
                                color = if (isSelected) Color.White else MutedText,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Сетка анимированных стикеров
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 6.dp)
                ) {
                    itemsIndexed(
                        items = currentPack.stickers,
                        key = { _, item -> item.id }
                    ) { index, sticker ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(DarkBackground.copy(alpha = 0.55f))
                                .clickable(enabled = enabled) {
                                    onSelectSticker(sticker)
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AnimatedStickerVisual(
                                sticker = sticker,
                                size = 56.dp,
                                phaseOffset = index
                            )
                            Text(
                                text = sticker.title,
                                color = MutedText,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================

class MainActivity : ComponentActivity() {
    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        // Прозрачная нижняя системная панель без чёрной контрастной подложки.
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_FULLSCREEN
                    )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NOVYRATheme {
                Surface(
                    Modifier.fillMaxSize(),
                    color = DarkBackground
                ) {
                    NovyraApp()
                }
            }
        }
        window.decorView.post {
            hideSystemBars()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }
}

@Composable
fun NovyraApp() {
    val context = LocalContext.current
    val auth = remember { FirebaseAuth.getInstance() }
    val repository = remember { FriendsRepository() }
    val chatRepository = remember { ChatRepository() }
    val groupChatRepository = remember { GroupChatRepository() }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val storage = remember { FirebaseStorage.getInstance() }

    val prefs = remember {
        context.getSharedPreferences("novyra_profile", Context.MODE_PRIVATE)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val alreadyGranted = context.checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            val alreadyRequested = prefs.getBoolean(
                "notification_permission_requested",
                false
            )

            if (alreadyGranted) {
                prefs.edit()
                    .putBoolean("notification_permission_requested", true)
                    .apply()
            } else if (!alreadyRequested) {
                prefs.edit()
                    .putBoolean("notification_permission_requested", true)
                    .apply()

                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    var selectedThemeName by remember {
        mutableStateOf(prefs.getString("theme_name", "NOVYRA Purple") ?: "NOVYRA Purple")
    }

    var incomingRingtoneUri by rememberSaveable {
        mutableStateOf(prefs.getString("incoming_ringtone_uri", null))
    }
    var incomingRingtoneName by rememberSaveable {
        mutableStateOf(prefs.getString("incoming_ringtone_name", null))
    }
    var snowEnabled by rememberSaveable {
        mutableStateOf(prefs.getBoolean("snow_animation_enabled", true))
    }

    val ringtonePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }

            val displayName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                        } else null
                    }
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Моя мелодия"

            incomingRingtoneUri = uri.toString()
            incomingRingtoneName = displayName
            prefs.edit()
                .putString("incoming_ringtone_uri", uri.toString())
                .putString("incoming_ringtone_name", displayName)
                .apply()
        }
    }

    LaunchedEffect(selectedThemeName) {
        val selectedTheme = novyraThemes.firstOrNull { it.name == selectedThemeName }
            ?: novyraThemes.first()
        applyNovyraTheme(selectedTheme)
        prefs.edit().putString("theme_name", selectedTheme.name).apply()
    }

    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var repeatPassword by rememberSaveable { mutableStateOf("") }
    var isLogin by rememberSaveable { mutableStateOf(true) }

    var verificationScreen by rememberSaveable {
        mutableStateOf(
            auth.currentUser != null &&
                    auth.currentUser?.isEmailVerified != true
        )
    }

    var signedIn by rememberSaveable {
        mutableStateOf(auth.currentUser?.isEmailVerified == true)
    }

    var profileComplete by remember {
        mutableStateOf(prefs.getBoolean("profile_done", false))
    }

    val currentUid = auth.currentUser?.uid.orEmpty()

    LaunchedEffect(signedIn, currentUid) {
        if (signedIn && currentUid.isNotBlank()) {
            NovyraPresence.start()
            PushTokenManager.syncCurrentToken()
        } else {
            NovyraPresence.stopListening()
        }
    }

    var isEditingProfile by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableStateOf("Главная") }

    var profileName by rememberSaveable {
        mutableStateOf(prefs.getString("name", "") ?: "")
    }

    var profileSurname by rememberSaveable {
        mutableStateOf(prefs.getString("surname", "") ?: "")
    }

    var profileAbout by rememberSaveable {
        mutableStateOf(prefs.getString("about", "") ?: "")
    }

    var avatarUriString by rememberSaveable {
        mutableStateOf(prefs.getString("avatar", null))
    }
    val avatarUri = avatarUriString?.let(Uri::parse)
    var avatarUrl by rememberSaveable {
        mutableStateOf(prefs.getString("avatar_url", "").orEmpty())
    }

    var message by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    var friendCode by remember { mutableStateOf("") }
    var codeInput by rememberSaveable { mutableStateOf("") }
    var socialMessage by rememberSaveable { mutableStateOf("") }
    var socialLoading by remember { mutableStateOf(false) }

    var incomingRequests by remember {
        mutableStateOf<List<FriendRequest>>(emptyList())
    }

    var friends by remember {
        mutableStateOf<List<Friend>>(emptyList())
    }

    val requestProfiles = remember {
        mutableStateMapOf<String, UserPreview>()
    }
    val loadingRequestProfiles = remember {
        mutableSetOf<String>()
    }

    fun syncCloudProfile() {
        val uid = auth.currentUser?.uid ?: return

        repository.ensureFriendCode(
            uid = uid,
            name = profileName.trim(),
            surname = profileSurname.trim(),
            about = profileAbout.trim()
        ) { result ->
            result.onSuccess { code ->
                friendCode = code

                repository.updateProfile(
                    uid = uid,
                    name = profileName.trim(),
                    surname = profileSurname.trim(),
                    about = profileAbout.trim(),
                    avatarUrl = avatarUrl
                ) { updateResult ->
                    updateResult.onFailure {
                        socialMessage = "Не удалось обновить профиль в облаке."
                    }
                }
            }.onFailure {
                socialMessage = it.localizedMessage
                    ?: "Не удалось создать код дружбы."
            }
        }
    }

    LaunchedEffect(signedIn, profileComplete) {
        if (signedIn && profileComplete) {
            syncCloudProfile()
        }
    }

    DisposableEffect(signedIn, currentUid) {
        if (!signedIn || currentUid.isBlank()) {
            onDispose { }
        } else {
            val requestListener = repository.listenIncomingRequests(
                uid = currentUid,
                onChanged = { requests ->
                    incomingRequests = requests

                    requests.forEach { request ->
                        val profileUid = request.fromUid
                        if (!requestProfiles.containsKey(profileUid) &&
                            loadingRequestProfiles.add(profileUid)
                        ) {
                            firestore.collection("users")
                                .document(profileUid)
                                .get()
                                .addOnSuccessListener { document ->
                                    requestProfiles[profileUid] = UserPreview(
                                        name = document.getString("name").orEmpty(),
                                        surname = document.getString("surname").orEmpty(),
                                        about = document.getString("about").orEmpty()
                                    )
                                    loadingRequestProfiles.remove(profileUid)
                                }
                                .addOnFailureListener {
                                    loadingRequestProfiles.remove(profileUid)
                                }
                        }
                    }
                },
                onError = {
                    socialMessage = "Не удалось загрузить заявки: ${it.localizedMessage}"
                }
            )

            val friendsListener = repository.listenFriends(
                uid = currentUid,
                onChanged = { friends = it },
                onError = {
                    socialMessage = "Не удалось загрузить друзей: ${it.localizedMessage}"
                }
            )

            onDispose {
                requestListener.remove()
                friendsListener.remove()
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            avatarUriString = uri.toString()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF171026),
                        0.42f to DarkBackground,
                        1.0f to Color(0xFF090713)
                    )
                )
            )
    ) {
        // Мягкие фоновые свечения: декоративный слой, не перехватывает нажатия.
        Canvas(Modifier.fillMaxSize()) {
            val upperGlowCenter = Offset(size.width * 0.94f, size.height * 0.10f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Purple.copy(alpha = 0.19f), Color.Transparent),
                    center = upperGlowCenter,
                    radius = size.width * 0.82f
                ),
                radius = size.width * 0.82f,
                center = upperGlowCenter
            )
            val lowerGlowCenter = Offset(size.width * 0.02f, size.height * 0.88f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(DeepPurple.copy(alpha = 0.13f), Color.Transparent),
                    center = lowerGlowCenter,
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = lowerGlowCenter
            )
        }
        when {
            !signedIn && verificationScreen -> {
                VerificationScreen(
                    email = auth.currentUser?.email ?: email,
                    message = message,
                    loading = loading,
                    onResend = {
                        val user = auth.currentUser
                        if (user == null) {
                            message = "Сначала войдите в аккаунт."
                        } else {
                            loading = true
                            user.sendEmailVerification()
                                .addOnCompleteListener { task ->
                                    loading = false
                                    message = if (task.isSuccessful) {
                                        "Письмо отправлено. Проверьте почту."
                                    } else {
                                        task.exception?.localizedMessage
                                            ?: "Не удалось отправить письмо."
                                    }
                                }
                        }
                    },
                    onCheck = {
                        val user = auth.currentUser
                        if (user == null) {
                            verificationScreen = false
                        } else {
                            loading = true
                            user.reload().addOnCompleteListener { task ->
                                loading = false
                                if (task.isSuccessful && user.isEmailVerified) {
                                    signedIn = true
                                    verificationScreen = false
                                    message = ""
                                } else {
                                    message = "Подтверждение пока не найдено. Откройте ссылку из письма и попробуйте снова."
                                }
                            }
                        }
                    },
                    onBack = {
                        auth.signOut()
                        verificationScreen = false
                        signedIn = false
                        message = ""
                    }
                )
            }

            !signedIn -> {
                AuthScreen(
                    isLogin = isLogin,
                    email = email,
                    password = password,
                    repeatPassword = repeatPassword,
                    showPassword = showPassword,
                    message = message,
                    loading = loading,
                    onEmailChange = { email = it },
                    onPasswordChange = { password = it },
                    onRepeatPasswordChange = { repeatPassword = it },
                    onTogglePassword = { showPassword = !showPassword },
                    onToggleMode = {
                        isLogin = !isLogin
                        message = ""
                    },
                    onSubmit = {
                        val cleanEmail = email.trim()

                        when {
                            cleanEmail.isBlank() || password.isBlank() -> {
                                message = "Заполните почту и пароль."
                            }

                            !isLogin && password.length < 6 -> {
                                message = "Пароль должен содержать минимум 6 символов."
                            }

                            !isLogin && password != repeatPassword -> {
                                message = "Пароли не совпадают."
                            }

                            else -> {
                                loading = true
                                message = ""

                                val task = if (isLogin) {
                                    auth.signInWithEmailAndPassword(cleanEmail, password)
                                } else {
                                    auth.createUserWithEmailAndPassword(cleanEmail, password)
                                }

                                task.addOnCompleteListener { result ->
                                    loading = false

                                    if (result.isSuccessful) {
                                        val user = auth.currentUser

                                        if (user?.isEmailVerified == true) {
                                            signedIn = true
                                            verificationScreen = false
                                        } else {
                                            user?.sendEmailVerification()
                                                ?.addOnCompleteListener { mailTask ->
                                                    verificationScreen = true
                                                    message = if (mailTask.isSuccessful) {
                                                        "Ссылка для подтверждения отправлена на $cleanEmail."
                                                    } else {
                                                        "Аккаунт создан. Нажмите «Отправить письмо ещё раз»."
                                                    }
                                                } ?: run {
                                                verificationScreen = true
                                            }
                                        }
                                    } else {
                                        message = result.exception?.localizedMessage
                                            ?: "Не удалось выполнить действие."
                                    }
                                }
                            }
                        }
                    }
                )
            }

            !profileComplete || isEditingProfile -> {
                ProfileEditorScreen(
                    name = profileName,
                    surname = profileSurname,
                    about = profileAbout,
                    avatarUri = avatarUri,
                    message = message,
                    onNameChange = { profileName = it },
                    onSurnameChange = { profileSurname = it },
                    onAboutChange = { profileAbout = it.take(500) },
                    onChooseAvatar = {
                        imagePicker.launch(arrayOf("image/*"))
                    },
                    onSave = {
                        if (profileName.isBlank()) {
                            message = "Пожалуйста, укажите своё имя."
                        } else if (loading) {
                        } else {
                            val uid = auth.currentUser?.uid
                            val selectedUri = avatarUri
                            val uploadSelectedAvatar = selectedUri != null &&
                                    selectedUri.scheme == "content" && uid != null

                            fun finishProfileSave(newAvatarUrl: String) {
                                val profileWasAlreadyComplete = profileComplete
                                avatarUrl = newAvatarUrl
                                prefs.edit()
                                    .putString("name", profileName.trim())
                                    .putString("surname", profileSurname.trim())
                                    .putString("about", profileAbout.trim())
                                    .putString("avatar", avatarUri?.toString())
                                    .putString("avatar_url", newAvatarUrl)
                                    .putBoolean("profile_done", true)
                                    .apply()
                                profileComplete = true
                                isEditingProfile = false
                                message = ""
                                if (signedIn && uid != null && profileWasAlreadyComplete) {
                                    syncCloudProfile()
                                }
                            }

                            if (uploadSelectedAvatar) {
                                loading = true
                                message = "Загружаем аватарку…"
                                val avatarRef = storage.reference.child("avatars/$uid/profile.jpg")
                                avatarRef.putFile(selectedUri!!)
                                    .continueWithTask { task ->
                                        if (!task.isSuccessful) throw (task.exception ?: Exception("Не удалось загрузить аватарку."))
                                        avatarRef.downloadUrl
                                    }
                                    .addOnSuccessListener { downloadUri ->
                                        loading = false
                                        finishProfileSave(downloadUri.toString())
                                    }
                                    .addOnFailureListener { error ->
                                        loading = false
                                        message = "Не удалось загрузить аватарку: ${error.localizedMessage ?: "проверь Firebase Storage"}"
                                    }
                            } else {
                                finishProfileSave(avatarUrl)
                            }
                        }
                    }
                )
            }

            else -> {
                MainScreen(
                    selectedTab = selectedTab,
                    currentUid = currentUid,
                    chatRepository = chatRepository,
                    groupChatRepository = groupChatRepository,
                    selectedThemeName = selectedThemeName,
                    onThemeSelected = { selectedThemeName = it },
                    incomingRingtoneUri = incomingRingtoneUri,
                    incomingRingtoneName = incomingRingtoneName,
                    snowEnabled = snowEnabled,
                    onSnowEnabledChange = { enabled ->
                        snowEnabled = enabled
                        prefs.edit().putBoolean("snow_animation_enabled", enabled).apply()
                    },
                    onSelectDefaultRingtone = {
                        incomingRingtoneUri = null
                        incomingRingtoneName = null
                        prefs.edit()
                            .remove("incoming_ringtone_uri")
                            .remove("incoming_ringtone_name")
                            .apply()
                    },
                    onAddRingtone = { ringtonePicker.launch(arrayOf("audio/*")) },
                    name = profileName,
                    surname = profileSurname,
                    about = profileAbout,
                    avatarUri = avatarUri,
                    avatarUrl = avatarUrl,
                    friendCode = friendCode,
                    codeInput = codeInput,
                    socialMessage = socialMessage,
                    socialLoading = socialLoading,
                    friends = friends,
                    incomingRequests = incomingRequests,
                    requestProfiles = requestProfiles,
                    onCodeInputChange = {
                        codeInput = it.filter(Char::isDigit).take(8)
                    },
                    onSendRequest = {
                        val uid = auth.currentUser?.uid

                        if (uid == null) {
                            socialMessage = "Войдите в аккаунт."
                        } else {
                            socialLoading = true
                            socialMessage = ""

                            repository.sendRequest(
                                myUid = uid,
                                code = codeInput.trim()
                            ) { result ->
                                socialLoading = false

                                result.onSuccess {
                                    socialMessage = "Заявка успешно отправлена!"
                                    codeInput = ""
                                }.onFailure {
                                    socialMessage = it.localizedMessage
                                        ?: "Не удалось отправить заявку."
                                }
                            }
                        }
                    },
                    onAcceptRequest = { request ->
                        val uid = auth.currentUser?.uid

                        if (uid != null) {
                            socialLoading = true

                            repository.acceptRequest(
                                requestId = request.id,
                                myUid = uid
                            ) { result ->
                                socialLoading = false

                                result.onSuccess {
                                    socialMessage = "Теперь вы друзья!"
                                }.onFailure {
                                    socialMessage = it.localizedMessage
                                        ?: "Не удалось принять заявку."
                                }
                            }
                        }
                    },
                    onRejectRequest = { request ->
                        val uid = auth.currentUser?.uid

                        if (uid != null) {
                            socialLoading = true

                            repository.rejectRequest(
                                requestId = request.id,
                                myUid = uid
                            ) { result ->
                                socialLoading = false

                                result.onSuccess {
                                    socialMessage = "Заявка отклонена."
                                }.onFailure {
                                    socialMessage = it.localizedMessage
                                        ?: "Не удалось отклонить заявку."
                                }
                            }
                        }
                    },
                    onTabSelected = { selectedTab = it },
                    onEditProfile = {
                        isEditingProfile = true
                        message = ""
                    },
                    onSignOut = {
                        auth.signOut()
                        signedIn = false
                        verificationScreen = false
                        isLogin = true
                        email = ""
                        password = ""
                        friendCode = ""
                        codeInput = ""
                        friends = emptyList()
                        incomingRequests = emptyList()
                        requestProfiles.clear()
                        socialMessage = ""
                        message = ""
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthScreen(
    isLogin: Boolean,
    email: String,
    password: String,
    repeatPassword: String,
    showPassword: Boolean,
    message: String,
    loading: Boolean,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRepeatPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onToggleMode: () -> Unit,
    onSubmit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 25.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(126.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color(0x887D35D8),
                                Color(0x33702BC4),
                                Color.Transparent
                            )
                        )
                    )
            )

            Box(
                Modifier
                    .size(82.dp)
                    .clip(RoundedCornerShape(29.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFFE0B7FF),
                                Color(0xFF9A4DE8),
                                Color(0xFF54219B)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "N",
                    color = Color.White,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.Serif
                )
            }

            Text(
                "✦",
                color = Color(0xFFE7C9FF),
                fontSize = 23.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 58.dp, top = 23.dp)
            )

            Text(
                "✧",
                color = Purple,
                fontSize = 27.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 54.dp, bottom = 25.dp)
            )
        }

        Text(
            text = "NOVYRA",
            color = SoftWhite,
            fontSize = 34.sp,
            fontFamily = FontFamily.Cursive,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.5.sp
        )

        Spacer(Modifier.height(5.dp))

        Text(
            text = "ТВОЁ ПРОСТРАНСТВО",
            color = Color(0xFFC9A7E9),
            fontSize = 9.sp,
            letterSpacing = 4.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(Modifier.height(17.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(
                containerColor = Panel.copy(alpha = 0.88f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 21.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (isLogin) "С возвращением" else "Добро пожаловать",
                    color = SoftWhite,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Serif
                )

                Spacer(Modifier.height(7.dp))

                Text(
                    if (isLogin) "Продолжим общение?"
                    else "Создай свой аккаунт NOVYRA",
                    color = MutedText,
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(24.dp))

                DarkTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = "Электронная почта"
                )

                Spacer(Modifier.height(13.dp))

                DarkTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = "Пароль",
                    visualTransformation = if (showPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailing = {
                        Text(
                            if (showPassword) "Скрыть" else "Показать",
                            color = Purple,
                            fontSize = 11.sp,
                            modifier = Modifier.clickable {
                                onTogglePassword()
                            }
                        )
                    }
                )

                if (!isLogin) {
                    Spacer(Modifier.height(13.dp))

                    DarkTextField(
                        value = repeatPassword,
                        onValueChange = onRepeatPasswordChange,
                        label = "Повторите пароль",
                        visualTransformation = PasswordVisualTransformation()
                    )
                }

                if (message.isNotBlank()) {
                    Spacer(Modifier.height(13.dp))
                    Text(message, color = Color(0xFFFFB8C2), fontSize = 12.sp)
                }

                Spacer(Modifier.height(22.dp))

                PrimaryButton(
                    text = if (loading) "Подождите..."
                    else if (isLogin) "Войти в NOVYRA"
                    else "Создать аккаунт",
                    enabled = !loading,
                    onClick = onSubmit
                )

                Spacer(Modifier.height(15.dp))

                TextButton(onClick = onToggleMode) {
                    Text(
                        if (isLogin) "Нет аккаунта? Зарегистрироваться"
                        else "Уже есть аккаунт? Войти",
                        color = Color(0xFFD4A9FF),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "ОБЩАЙСЯ. ДЕЛИСЬ. БУДЬ НА СВЯЗИ.",
            color = Color(0xFF756A82),
            fontSize = 9.sp,
            letterSpacing = 1.7.sp
        )
    }
}

@Composable
private fun VerificationScreen(
    email: String,
    message: String,
    loading: Boolean,
    onResend: () -> Unit,
    onCheck: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BrandHeader()

        Spacer(Modifier.height(34.dp))

        Text(
            "Проверьте почту",
            color = SoftWhite,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "Мы отправили ссылку для подтверждения на:",
            color = MutedText,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(6.dp))

        Text(email, color = Purple, fontWeight = FontWeight.SemiBold)

        Spacer(Modifier.height(18.dp))

        Text(
            "Откройте письмо от Firebase и перейдите по ссылке. Затем вернитесь сюда.",
            color = MutedText,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        if (message.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(message, color = SoftWhite, fontSize = 13.sp)
        }

        Spacer(Modifier.height(24.dp))

        PrimaryButton(
            text = if (loading) "Проверяем..." else "Я подтвердил почту",
            enabled = !loading,
            onClick = onCheck
        )

        Spacer(Modifier.height(10.dp))

        TextButton(onClick = onResend, enabled = !loading) {
            Text("Отправить письмо ещё раз", color = Purple)
        }

        TextButton(onClick = onBack) {
            Text("Вернуться ко входу", color = MutedText)
        }
    }
}

@Composable
private fun ProfileEditorScreen(
    name: String,
    surname: String,
    about: String,
    avatarUri: Uri?,
    message: String,
    onNameChange: (String) -> Unit,
    onSurnameChange: (String) -> Unit,
    onAboutChange: (String) -> Unit,
    onChooseAvatar: () -> Unit,
    onSave: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(26.dp))

        Text(
            "Твой профиль",
            color = SoftWhite,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))
        Text("Расскажи немного о себе", color = MutedText, fontSize = 14.sp)

        Spacer(Modifier.height(24.dp))
        AvatarView(uri = avatarUri, size = 112.dp)

        Spacer(Modifier.height(10.dp))

        TextButton(onClick = onChooseAvatar) {
            Text("Добавить фотографию", color = Purple)
        }

        Spacer(Modifier.height(18.dp))

        DarkTextField(value = name, onValueChange = onNameChange, label = "Имя *")

        Spacer(Modifier.height(12.dp))

        DarkTextField(
            value = surname,
            onValueChange = onSurnameChange,
            label = "Фамилия (необязательно)"
        )

        Spacer(Modifier.height(12.dp))

        DarkTextField(
            value = about,
            onValueChange = onAboutChange,
            label = "О себе",
            singleLine = false,
            minLines = 4
        )

        Spacer(Modifier.height(6.dp))

        Text(
            "${about.length}/500",
            color = MutedText,
            fontSize = 11.sp,
            modifier = Modifier.align(Alignment.End)
        )

        if (message.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(message, color = Color(0xFFFFB8C2), fontSize = 13.sp)
        }

        Spacer(Modifier.height(22.dp))

        PrimaryButton(text = "Сохранить профиль", onClick = onSave)
    }
}

@Composable
private fun MainScreen(
    selectedTab: String,
    currentUid: String,
    chatRepository: ChatRepository,
    groupChatRepository: GroupChatRepository,
    selectedThemeName: String,
    onThemeSelected: (String) -> Unit,
    incomingRingtoneUri: String?,
    incomingRingtoneName: String?,
    snowEnabled: Boolean,
    onSnowEnabledChange: (Boolean) -> Unit,
    onSelectDefaultRingtone: () -> Unit,
    onAddRingtone: () -> Unit,
    name: String,
    surname: String,
    about: String,
    avatarUri: Uri?,
    avatarUrl: String,
    friendCode: String,
    codeInput: String,
    socialMessage: String,
    socialLoading: Boolean,
    friends: List<Friend>,
    incomingRequests: List<FriendRequest>,
    requestProfiles: SnapshotStateMap<String, UserPreview>,
    onCodeInputChange: (String) -> Unit,
    onSendRequest: () -> Unit,
    onAcceptRequest: (FriendRequest) -> Unit,
    onRejectRequest: (FriendRequest) -> Unit,
    onTabSelected: (String) -> Unit,
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit
) {
    var showThemePicker by remember { mutableStateOf(false) }
    var showRingtonePicker by remember { mutableStateOf(false) }
    var showSnowSettings by remember { mutableStateOf(false) }
    var showSecuritySettings by remember { mutableStateOf(false) }
    var showFriendProfile by remember { mutableStateOf(false) }
    var selectedFriend by remember { mutableStateOf<Friend?>(null) }
    var selectedGroup by remember { mutableStateOf<GroupChat?>(null) }
    val isChatOpen = selectedFriend != null || selectedGroup != null
    var groups by remember { mutableStateOf<List<GroupChat>>(emptyList()) }
    var groupsError by remember { mutableStateOf("") }
    var callState by remember { mutableStateOf(NovyraCallState()) }
    var incomingCall by remember { mutableStateOf<DocumentSnapshot?>(null) }
    val context = LocalContext.current
    val callRepository = remember { CallRepository() }
    val callController = remember(context, currentUid) {
        NovyraCallController(context, currentUid, callRepository) { callState = it }
    }

    val incomingCallPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                incomingCall?.let { call ->
                    incomingCall = null
                    callController.acceptIncoming(call)
                }
            } else {
                android.widget.Toast.makeText(
                    context,
                    "Для ответа на звонок нужен доступ к микрофону.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }

    DisposableEffect(callController) {
        onDispose { callController.dispose() }
    }

    DisposableEffect(currentUid) {
        if (currentUid.isBlank()) return@DisposableEffect onDispose { }
        val listener = callRepository.observeIncomingCalls(currentUid) { calls ->
            incomingCall = calls.firstOrNull()
        }
        onDispose { listener.remove() }
    }

    DisposableEffect(currentUid) {
        if (currentUid.isBlank()) return@DisposableEffect onDispose { }
        val registration = groupChatRepository.listenMyGroups(
            currentUid,
            onChanged = { groups = it; groupsError = "" },
            onError = { groupsError = it.localizedMessage ?: "Не удалось загрузить группы." }
        )
        onDispose { registration.remove() }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .weight(1f)
                .fillMaxWidth()
        ) {
            val openedGroup = selectedGroup
            val openedFriend = selectedFriend
            if (openedGroup != null) {
                GroupChatScreen(
                    group = openedGroup,
                    myUid = currentUid,
                    repository = groupChatRepository,
                    onBack = { selectedGroup = null }
                )
            } else if (openedFriend != null && showFriendProfile) {
                FriendProfileContent(
                    friend = openedFriend,
                    onBack = { showFriendProfile = false }
                )
            } else if (openedFriend != null) {
                ChatScreen(
                    friend = openedFriend,
                    myUid = currentUid,
                    repository = chatRepository,
                    onBack = { selectedFriend = null; showFriendProfile = false },
                    onOpenFriendProfile = { showFriendProfile = true },
                    onStartCall = { friend ->
                        callController.startOutgoing(
                            calleeUid = friend.uid,
                            chatId = chatRepository.getChatId(currentUid, friend.uid)
                        )
                    }
                )
            } else {
                when (selectedTab) {
                    "Главная" -> HomeContent(name)

                    "Чаты" -> ChatsContent(
                        friends = friends,
                        groups = groups,
                        currentUid = currentUid,
                        repository = groupChatRepository,
                        groupsError = groupsError,
                        onOpenChat = { selectedFriend = it },
                        onOpenGroup = { selectedGroup = it }
                    )

                    "Друзья" -> FriendsContent(
                        codeInput = codeInput,
                        friendCode = friendCode,
                        socialMessage = socialMessage,
                        loading = socialLoading,
                        friends = friends,
                        requests = incomingRequests,
                        profiles = requestProfiles,
                        onCodeInputChange = onCodeInputChange,
                        onSendRequest = onSendRequest,
                        onAcceptRequest = onAcceptRequest,
                        onRejectRequest = onRejectRequest
                    )

                    "Профиль" -> ProfileContent(
                        name = name,
                        surname = surname,
                        about = about,
                        avatarUri = avatarUri,
                        avatarUrl = avatarUrl,
                        friendCode = friendCode,
                        onEdit = onEditProfile,
                        onSignOut = onSignOut
                    )

                    "Настройки" -> {
                        if (showSecuritySettings) {
                            SecuritySettingsContent(
                                currentUid = currentUid,
                                onBack = { showSecuritySettings = false }
                            )
                        } else if (showRingtonePicker) {
                            RingtonePickerContent(
                                selectedUri = incomingRingtoneUri,
                                selectedName = incomingRingtoneName,
                                onSelectDefault = onSelectDefaultRingtone,
                                onAddOwn = onAddRingtone,
                                onBack = { showRingtonePicker = false }
                            )
                        } else if (showSnowSettings) {
                            SnowSettingsContent(
                                enabled = snowEnabled,
                                onEnabledChange = onSnowEnabledChange,
                                onBack = { showSnowSettings = false }
                            )
                        } else if (showThemePicker) {
                            ThemePickerContent(
                                selectedThemeName = selectedThemeName,
                                onSelectTheme = onThemeSelected,
                                onBack = { showThemePicker = false }
                            )
                        } else {
                            SettingsContent(
                                onOpenThemes = { showThemePicker = true },
                                onOpenRingtones = { showRingtonePicker = true },
                                onOpenSnow = { showSnowSettings = true },
                                onOpenSecurity = { showSecuritySettings = true }
                            )
                        }
                    }
                }
            }
        }

        if (!isChatOpen) {
            NavigationBar(
                modifier = Modifier.border(
                    width = 1.dp,
                    color = Purple.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                ),
                containerColor = Panel.copy(alpha = 0.97f),
                tonalElevation = 8.dp
            ) {
                val items = listOf(
                    Triple("Главная", "⌂", "Главная"),
                    Triple("Чаты", "✉", "Чаты"),
                    Triple("Друзья", "♧", "Друзья"),
                    Triple("Профиль", "●", "Профиль"),
                    Triple("Настройки", "⚙", "Настройки")
                )

                items.forEach { item ->
                    NavigationBarItem(
                        selected = selectedTab == item.first,
                        onClick = {
                            selectedFriend = null
                            selectedGroup = null
                            showFriendProfile = false
                            onTabSelected(item.first)
                        },
                        icon = {
                            NavigationBarAnimatedIcon(
                                symbol = item.second,
                                selected = selectedTab == item.first
                            )
                        },
                        label = {
                            Text(
                                item.third,
                                color = if (selectedTab == item.first) Purple else MutedText,
                                fontSize = 9.sp,
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }
    }

    val pendingCall = incomingCall
    val incomingCaller = pendingCall?.let { snapshot ->
        friends.firstOrNull { it.uid == snapshot.getString("callerUid").orEmpty() }
    }
    val activeFriend = friends.firstOrNull { it.uid == callState.remoteUid }
    val shownFriend = if (callState.status == "idle") incomingCaller else activeFriend
    val shownName = shownFriend?.let {
        listOf(it.name, it.surname).filter { part -> part.isNotBlank() }.joinToString(" ")
    }.orEmpty().ifBlank { "Пользователь NOVYRA" }
    val shownAvatar = shownFriend?.avatarUrl.orEmpty()

    if (pendingCall != null && callState.status == "idle") {
        NovyraCallScreen(
            displayName = shownName,
            avatarUrl = shownAvatar,
            status = "incoming",
            ringtoneUri = incomingRingtoneUri,
            onAccept = {
                val hasMicrophonePermission =
                    context.checkSelfPermission(
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED

                if (hasMicrophonePermission) {
                    incomingCall = null
                    callController.acceptIncoming(pendingCall)
                } else {
                    incomingCallPermissionLauncher.launch(
                        Manifest.permission.RECORD_AUDIO
                    )
                }
            },
            onReject = {
                callController.rejectIncoming(pendingCall)
                incomingCall = null
            },
            onEnd = { }
        )
    }

    if (callState.status != "idle") {
        NovyraCallScreen(
            displayName = shownName,
            avatarUrl = shownAvatar,
            status = callState.status,
            ringtoneUri = incomingRingtoneUri,
            error = callState.error,
            onAccept = { },
            onReject = { callController.endCall() },
            onEnd = {
                if (callState.status == "ended" || callState.status == "error" || callState.status == "connection_lost") {
                    callState = NovyraCallState()
                } else {
                    callController.endCall()
                }
            },
            onToggleMicrophone = { enabled ->
                callController.setMicrophoneEnabled(enabled)
            },
            onToggleSpeaker = { enabled ->
                callController.setSpeakerphoneEnabled(enabled)
            }
        )
    }

        if (snowEnabled) {
            SnowfallOverlay()
        }
    }
}

@Composable
private fun NavigationBarAnimatedIcon(
    symbol: String,
    selected: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "navigation_icon_scale"
    )

    Text(
        symbol,
        modifier = Modifier.scale(scale),
        color = if (selected) Purple else MutedText,
        fontSize = 21.sp
    )
}

@Composable
private fun SettingsContent(
    onOpenThemes: () -> Unit,
    onOpenRingtones: () -> Unit,
    onOpenSnow: () -> Unit,
    onOpenSecurity: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(22.dp)
    ) {
        Text("Настройки", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text("Настрой NOVYRA под себя.", color = MutedText, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenSecurity),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(19.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)).background(
                        Brush.linearGradient(listOf(Color(0xFF35C979), Color(0xFF168A55)))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("盾", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(15.dp))
                Column(Modifier.weight(1f)) {
                    Text("Безопасность", color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Управляй видимостью своего статуса.", color = MutedText, fontSize = 12.sp)
                }
                Text("›", color = Purple, fontSize = 30.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenThemes),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(19.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)).background(
                        Brush.linearGradient(listOf(Purple, DeepPurple))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✦", color = Color.White, fontSize = 27.sp)
                }
                Spacer(Modifier.width(15.dp))
                Column(Modifier.weight(1f)) {
                    Text("Своя тема", color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Выбери цвета и стиль всего приложения.", color = MutedText, fontSize = 12.sp)
                }
                Text("›", color = Purple, fontSize = 30.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenRingtones),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(19.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)).background(
                        Brush.linearGradient(listOf(Purple, DeepPurple))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("♫", color = Color.White, fontSize = 27.sp)
                }
                Spacer(Modifier.width(15.dp))
                Column(Modifier.weight(1f)) {
                    Text("Своя мелодия", color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Выбери звук для входящих звонков.", color = MutedText, fontSize = 12.sp)
                }
                Text("›", color = Purple, fontSize = 30.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenSnow),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(19.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)).background(
                        Brush.linearGradient(listOf(Color(0xFFB7E8FF), Color(0xFF668EDB)))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("❄", color = Color.White, fontSize = 27.sp)
                }
                Spacer(Modifier.width(15.dp))
                Column(Modifier.weight(1f)) {
                    Text("Анимация снега", color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Добавь падающие снежинки в NOVYRA.", color = MutedText, fontSize = 12.sp)
                }
                Text("›", color = Purple, fontSize = 30.sp)
            }
        }
    }
}

@Composable
private fun SnowSettingsContent(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        TextButton(
            onClick = onBack,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
        ) {
            Text("‹  Настройки", color = Purple, fontSize = 14.sp)
        }

        Text("Анимация снега", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Снег",
                        color = SoftWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        if (enabled) "Снежинки падают поверх экранов NOVYRA."
                        else "Анимация снега отключена.",
                        color = MutedText,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF20B96B),
                        checkedBorderColor = Color(0xFF20B96B),
                        uncheckedThumbColor = Color(0xFFB8B8B8),
                        uncheckedTrackColor = Color(0xFF55515C),
                        uncheckedBorderColor = Color(0xFF77717F)
                    )
                )
            }
        }
    }
}

@Composable
private fun SnowfallOverlay() {
    val transition = rememberInfiniteTransition()
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000),
            repeatMode = RepeatMode.Restart
        ),
        label = "novyra_snowfall"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val density = this
        val tau = 6.283185f

        repeat(34) { index ->
            val phase = (index * 0.6180339f) % 1f
            val speed = 0.55f + (index % 5) * 0.13f
            val travel = (progress * speed + phase) % 1f
            val y = travel * height
            val drift = kotlin.math.sin((progress * tau + phase * tau).toDouble()).toFloat()
            val xBase = ((index * 0.173205f) % 1f) * width
            val x = (xBase + drift * (7f + (index % 4) * 3f) * density.density)
                .coerceIn(2f, width - 2f)
            val radius = (1.0f + (index % 3) * 0.55f) * density.density
            val alpha = 0.32f + (index % 4) * 0.12f

            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = radius,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun FriendProfileContent(
    friend: Friend,
    onBack: () -> Unit
) {
    var email by remember(friend.uid) { mutableStateOf("") }

    DisposableEffect(friend.uid) {
        val listener = NovyraPresence.listenPublicEmail(friend.uid) { visibleEmail ->
            email = visibleEmail
        }
        onDispose {
            NovyraPresence.removePublicEmailListener(friend.uid, listener)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        TextButton(
            onClick = onBack,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
        ) {
            Text("‹  Назад к чату", color = Purple, fontSize = 14.sp)
        }

        Spacer(Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.97f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.20f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 7.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(DeepPurple, Purple)))
                        .border(2.dp, Purple.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (friend.avatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = friend.avatarUrl,
                            contentDescription = "Аватар пользователя",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            friend.name.firstOrNull()?.uppercase() ?: "N",
                            color = Color.White,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    listOf(friend.name, friend.surname)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { "Пользователь NOVYRA" },
                    color = SoftWhite,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (friend.about.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.94f)),
                border = BorderStroke(1.dp, Purple.copy(alpha = 0.14f))
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text(
                        "О СЕБЕ",
                        color = Purple,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.height(9.dp))
                    Text(friend.about, color = SoftWhite, fontSize = 14.sp, lineHeight = 21.sp)
                }
            }
        }

        if (email.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.94f)),
                border = BorderStroke(1.dp, Purple.copy(alpha = 0.14f))
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text(
                        "ЭЛЕКТРОННАЯ ПОЧТА",
                        color = Purple,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.height(9.dp))
                    Text(email, color = SoftWhite, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun SecuritySettingsContent(
    currentUid: String,
    onBack: () -> Unit
) {
    var showOnlineStatus by remember(currentUid) { mutableStateOf(true) }
    var showMyEmail by remember(currentUid) { mutableStateOf(true) }

    DisposableEffect(currentUid) {
        val listener = NovyraPresence.listenShowOnlineStatus { enabled ->
            showOnlineStatus = enabled
        }
        onDispose {
            NovyraPresence.removeShowOnlineStatusListener(listener)
        }
    }

    DisposableEffect(currentUid) {
        val listener = NovyraPresence.listenShowMyEmail { enabled ->
            showMyEmail = enabled
        }
        onDispose {
            NovyraPresence.removeShowMyEmailListener(listener)
        }
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)) {
            Text("‹  Настройки", color = Purple, fontSize = 14.sp)
        }
        Text("Безопасность", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Показывать мой статус в сети",
                        color = SoftWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (showOnlineStatus) "Другие пользователи видят, когда ты в сети."
                        else "Другие пользователи видят «Был недавно».",
                        color = MutedText,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = showOnlineStatus,
                    onCheckedChange = { enabled ->
                        showOnlineStatus = enabled
                        NovyraPresence.setShowOnlineStatus(enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF20B96B),
                        checkedBorderColor = Color(0xFF20B96B),
                        uncheckedThumbColor = Color(0xFFB8B8B8),
                        uncheckedTrackColor = Color(0xFF55515C),
                        uncheckedBorderColor = Color(0xFF77717F)
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Показывать мою почту",
                        color = SoftWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (showMyEmail) "Другие пользователи могут видеть почту аккаунта."
                        else "Твоя почта скрыта от других пользователей.",
                        color = MutedText,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = showMyEmail,
                    onCheckedChange = { enabled ->
                        showMyEmail = enabled
                        NovyraPresence.setShowMyEmail(enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF20B96B),
                        checkedBorderColor = Color(0xFF20B96B),
                        uncheckedThumbColor = Color(0xFFB8B8B8),
                        uncheckedTrackColor = Color(0xFF55515C),
                        uncheckedBorderColor = Color(0xFF77717F)
                    )
                )
            }
        }
    }
}

@Composable
private fun RingtonePickerContent(
    selectedUri: String?,
    selectedName: String?,
    onSelectDefault: () -> Unit,
    onAddOwn: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)) {
            Text("‹  Настройки", color = Purple, fontSize = 14.sp)
        }
        Text("Своя мелодия", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Выбери мелодию, которую будут слышать при входящем звонке.", color = MutedText, fontSize = 12.sp)
        Spacer(Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onSelectDefault),
            shape = RoundedCornerShape(19.dp),
            colors = CardDefaults.cardColors(containerColor = Panel),
            border = if (selectedUri == null) BorderStroke(1.5.dp, Purple) else null
        ) {
            Row(
                Modifier.fillMaxWidth().padding(17.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("♫", color = Purple, fontSize = 25.sp)
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text("Тихая мелодия NOVYRA (по умолчанию)", color = SoftWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Встроенная мелодия NOVYRA", color = MutedText, fontSize = 12.sp)
                }
                if (selectedUri == null) Text("✓", color = Purple, fontSize = 22.sp)
            }
        }

        if (!selectedUri.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(19.dp),
                colors = CardDefaults.cardColors(containerColor = Panel),
                border = BorderStroke(1.5.dp, Purple)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(17.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("♫", color = Purple, fontSize = 25.sp)
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(selectedName ?: "Моя мелодия", color = SoftWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Выбрана для входящих звонков", color = MutedText, fontSize = 12.sp)
                    }
                    Text("✓", color = Purple, fontSize = 22.sp)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onAddOwn),
            shape = RoundedCornerShape(19.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(17.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(Purple.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", color = Purple, fontSize = 27.sp)
                }
                Spacer(Modifier.width(13.dp))
                Column {
                    Text("Добавить свою", color = SoftWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Выбрать аудиофайл на телефоне", color = MutedText, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ThemePickerContent(
    selectedThemeName: String,
    onSelectTheme: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)) {
            Text("‹  Настройки", color = Purple, fontSize = 14.sp)
        }
        Text("Своя тема", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Выбранная палитра меняет оформление NOVYRA.", color = MutedText, fontSize = 12.sp)
        Spacer(Modifier.height(22.dp))

        Text("15 ОБЫЧНЫХ ТЕМ", color = MutedText, fontSize = 10.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        novyraThemes.filter { !it.exclusive }.forEach { theme ->
            ThemeOptionCard(theme, selectedThemeName == theme.name) { onSelectTheme(theme.name) }
            Spacer(Modifier.height(9.dp))
        }

        Spacer(Modifier.height(12.dp))
        Text("ЭКСКЛЮЗИВНЫЕ ТЕМЫ", color = Purple, fontSize = 10.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        novyraThemes.filter { it.exclusive }.forEach { theme ->
            ThemeOptionCard(theme, selectedThemeName == theme.name) { onSelectTheme(theme.name) }
            Spacer(Modifier.height(9.dp))
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun ThemeOptionCard(
    theme: NovyraThemeOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = theme.panel),
        border = if (selected) androidx.compose.foundation.BorderStroke(1.5.dp, theme.accent) else null
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier.width(58.dp).height(48.dp).clip(RoundedCornerShape(12.dp))
                    .background(theme.background).padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(5.dp)).background(theme.panel))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.weight(1f).height(9.dp).clip(CircleShape).background(theme.accent))
                    Box(Modifier.weight(1f).height(9.dp).clip(CircleShape).background(theme.deepAccent))
                }
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(theme.name, color = theme.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    if (theme.exclusive) {
                        Spacer(Modifier.width(7.dp))
                        Text("EXCLUSIVE", color = theme.accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(theme.description, color = theme.muted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Text("✓", color = theme.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FriendsContent(
    codeInput: String,
    friendCode: String,
    socialMessage: String,
    loading: Boolean,
    friends: List<Friend>,
    requests: List<FriendRequest>,
    profiles: SnapshotStateMap<String, UserPreview>,
    onCodeInputChange: (String) -> Unit,
    onSendRequest: () -> Unit,
    onAcceptRequest: (FriendRequest) -> Unit,
    onRejectRequest: (FriendRequest) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(22.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item(key = "friends_header") {
            Column {
                Text("Друзья", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(7.dp))
                Text("Находи знакомых и добавляй их в NOVYRA.", color = MutedText, fontSize = 13.sp)
                Spacer(Modifier.height(23.dp))
            }
        }

        item(key = "friend_code_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
            ) {
                Column(Modifier.padding(19.dp)) {
                    Text("Твой код дружбы", color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Поделись этим кодом, чтобы тебя могли найти.", color = MutedText, fontSize = 12.sp)
                    Spacer(Modifier.height(17.dp))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (friendCode.isBlank()) "Создаём код..." else friendCode,
                            color = Purple, fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = 5.sp
                        )
                    }
                }
            }
        }

        item(key = "add_friend_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
            ) {
                Column(Modifier.padding(19.dp)) {
                    Text("Добавить друга", color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Введи восьмизначный код пользователя.", color = MutedText, fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    DarkTextField(value = codeInput, onValueChange = onCodeInputChange, label = "Код дружбы")
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        text = if (loading) "Отправляем..." else "Отправить заявку",
                        enabled = !loading && codeInput.length == 8,
                        onClick = onSendRequest
                    )
                    if (socialMessage.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(socialMessage, color = Purple, fontSize = 12.sp)
                    }
                }
            }
        }

        item(key = "friends_section_title") {
            Column {
                Spacer(Modifier.height(16.dp))
                Text(
                    "МОИ ДРУЗЬЯ · ${friends.size}",
                    color = MutedText, fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (friends.isEmpty()) {
            item(key = "friends_empty") {
                Text("Пока здесь никого нет. Отправь первую заявку!", color = MutedText, fontSize = 13.sp)
            }
        } else {
            items(friends, key = { "friend_${it.uid}" }) { friend ->
                FriendRow(
                    name = listOf(friend.name, friend.surname).filter { it.isNotBlank() }.joinToString(" "),
                    subtitle = friend.about,
                    avatarUrl = friend.avatarUrl
                )
            }
        }

        item(key = "requests_section_title") {
            Column {
                Spacer(Modifier.height(18.dp))
                HorizontalDivider(color = Color(0xFF493A58))
                Spacer(Modifier.height(13.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("ЗАЯВКИ В ДРУЗЬЯ", color = MutedText, fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(requests.size.toString(), color = Purple, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(3.dp))
            }
        }

        if (requests.isEmpty()) {
            item(key = "requests_empty") {
                EmptyContent(
                    symbol = "♧",
                    title = "Пока нет заявок",
                    subtitle = "Когда кто-нибудь захочет добавить тебя в друзья, заявка появится здесь."
                )
            }
        } else {
            items(requests, key = { "request_${it.fromUid}" }) { request ->
                val profile = profiles[request.fromUid]
                val displayName = listOf(profile?.name.orEmpty(), profile?.surname.orEmpty())
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                RequestCard(
                    name = displayName.ifBlank { "Пользователь NOVYRA" },
                    code = request.friendCode,
                    loading = loading,
                    onAccept = { onAcceptRequest(request) },
                    onReject = { onRejectRequest(request) }
                )
            }
        }

        item(key = "friends_bottom_space") { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun RequestCard(
    name: String,
    code: String,
    loading: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(DeepPurple, Purple))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        name.firstOrNull()?.uppercase() ?: "N",
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.width(13.dp))

                Column(Modifier.weight(1f)) {
                    Text(
                        name,
                        color = SoftWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text("Код: $code", color = MutedText, fontSize = 11.sp)
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Button(
                    onClick = onReject,
                    enabled = !loading,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF38202E)
                    )
                ) {
                    Text("Отклонить", color = Color(0xFFFFA9BA), fontSize = 12.sp)
                }

                Button(
                    onClick = onAccept,
                    enabled = !loading,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepPurple
                    )
                ) {
                    Text("Принять", color = Color.White, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ChatsContent(
    friends: List<Friend>,
    groups: List<GroupChat>,
    currentUid: String,
    repository: GroupChatRepository,
    groupsError: String,
    onOpenChat: (Friend) -> Unit,
    onOpenGroup: (GroupChat) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showCreateGroup by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var groupToLeave by remember { mutableStateOf<GroupChat?>(null) }
    var leavingGroup by remember { mutableStateOf(false) }
    var leaveError by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Чаты", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Твои личные и групповые переписки.", color = MutedText, fontSize = 13.sp)
            }
            Box {
                TextButton(onClick = { menuExpanded = true }) {
                    Text("+", color = Purple, fontSize = 32.sp, fontWeight = FontWeight.Light)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Создать группу") },
                        onClick = { menuExpanded = false; createError = ""; showCreateGroup = true }
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        if (groupsError.isNotBlank()) {
            Text(groupsError, color = Color(0xFFFF9EAE), fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
        }

        if (friends.isEmpty() && groups.isEmpty()) {
            EmptyContent(symbol = "✉", title = "Пока нет чатов", subtitle = "Добавь друзей или создай группу.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                if (groups.isNotEmpty()) {
                    item(key = "groups_title") {
                        Text("ГРУППЫ", color = MutedText, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    }
                    items(groups, key = { "group_${it.id}" }) { group ->
                        FriendRow(
                            name = group.name,
                            subtitle = group.lastMessage.ifBlank { "Групповая переписка · ${group.memberUids.size} участников" },
                            onClick = { onOpenGroup(group) },
                            onLongClick = { leaveError = ""; groupToLeave = group }
                        )
                    }
                    item(key = "personal_chats_title") {
                        Spacer(Modifier.height(5.dp))
                        Text("ЛИЧНЫЕ ЧАТЫ", color = MutedText, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    }
                } else {
                    item(key = "personal_chats_title") {
                        Text("ЛИЧНЫЕ ЧАТЫ", color = MutedText, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    }
                }

                items(friends, key = { "personal_${it.uid}" }) { friend ->
                    FriendRow(
                        name = listOf(friend.name, friend.surname).filter { it.isNotBlank() }.joinToString(" "),
                        subtitle = friend.about.ifBlank { "Нажми, чтобы открыть чат" },
                        avatarUrl = friend.avatarUrl,
                        presenceUid = friend.uid,
                        onClick = { onOpenChat(friend) }
                    )
                }
            }
        }
    }

    groupToLeave?.let { group ->
        AlertDialog(
            onDismissRequest = { if (!leavingGroup) groupToLeave = null },
            containerColor = Panel,
            title = { Text("Выйти из группы?", color = SoftWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Ты действительно хочешь выйти из группы «${group.name}»? Она исчезнет из твоего списка чатов.", color = MutedText)
                    if (leaveError.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(leaveError, color = Color(0xFFFF9EAE), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !leavingGroup,
                    onClick = {
                        leavingGroup = true
                        repository.leaveGroup(group, currentUid) { result ->
                            leavingGroup = false
                            result.onSuccess { groupToLeave = null; leaveError = "" }
                                .onFailure { leaveError = it.localizedMessage ?: "Не удалось выйти из группы." }
                        }
                    }
                ) {
                    Text(if (leavingGroup) "Выходим…" else "Выйти", color = Color(0xFFFF7B86))
                }
            },
            dismissButton = {
                TextButton(enabled = !leavingGroup, onClick = { groupToLeave = null }) {
                    Text("Отмена", color = MutedText)
                }
            }
        )
    }

    if (showCreateGroup) {
        CreateGroupDialog(
            friends = friends,
            creating = creating,
            error = createError,
            onDismiss = { if (!creating) showCreateGroup = false },
            onCreate = { groupName, selectedUids ->
                creating = true
                repository.createGroup(groupName, currentUid, selectedUids) { result ->
                    creating = false
                    result.onSuccess { showCreateGroup = false; createError = "" }
                        .onFailure { createError = it.localizedMessage ?: "Не удалось создать группу." }
                }
            }
        )
    }
}

@Composable
private fun CreateGroupDialog(
    friends: List<Friend>,
    creating: Boolean,
    error: String,
    onDismiss: () -> Unit,
    onCreate: (String, List<String>) -> Unit
) {
    var groupName by remember { mutableStateOf("") }
    var selectingFriends by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("Создать группу", color = SoftWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it.take(40) },
                    label = { Text("Название группы") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = SoftWhite, unfocusedTextColor = SoftWhite, focusedBorderColor = Purple, unfocusedBorderColor = MutedText, focusedLabelColor = Purple, unfocusedLabelColor = MutedText)
                )
                Spacer(Modifier.height(14.dp))
                Button(onClick = { selectingFriends = !selectingFriends }, colors = ButtonDefaults.buttonColors(containerColor = DeepPurple), modifier = Modifier.fillMaxWidth()) {
                    Text(if (selectingFriends) "Скрыть список друзей" else "Добавить друзей")
                }
                if (selectingFriends) {
                    if (friends.isEmpty()) Text("Сначала добавь друзей.", color = MutedText, modifier = Modifier.padding(top = 10.dp))
                    friends.forEach { friend ->
                        val checked = friend.uid in selected
                        Row(Modifier.fillMaxWidth().clickable { if (checked) selected.remove(friend.uid) else selected.add(friend.uid) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = { value -> if (value) selected.add(friend.uid) else selected.remove(friend.uid) }, colors = CheckboxDefaults.colors(checkedColor = Color(0xFF3987FF), uncheckedColor = MutedText))
                            Spacer(Modifier.width(6.dp))
                            Text(listOf(friend.name, friend.surname).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Пользователь NOVYRA" }, color = SoftWhite)
                        }
                    }
                }
                Text("Выбрано друзей: ${selected.size}", color = MutedText, fontSize = 12.sp)
                if (error.isNotBlank()) Text(error, color = Color(0xFFFF9EAE), fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(groupName, selected.toList()) }, enabled = !creating && groupName.isNotBlank() && selected.isNotEmpty()) {
                Text(if (creating) "Создаём…" else "Создать", color = Purple)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !creating) { Text("Отмена", color = MutedText) } }
    )
}

@Composable
private fun FriendRow(
    name: String,
    subtitle: String,
    avatarUrl: String = "",
    presenceUid: String = "",
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { onLongClick?.invoke() }
            ),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(47.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(DeepPurple, Purple))),
                contentAlignment = Alignment.Center
            ) {
                if (avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Аватар $name",
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        name.firstOrNull()?.uppercase() ?: "N",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.width(13.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    name.ifBlank { "Пользователь NOVYRA" },
                    color = SoftWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (presenceUid.isNotBlank()) {
                    PresenceText(uid = presenceUid)
                } else {
                    Text(
                        subtitle.ifBlank { "Друг в NOVYRA" },
                        color = MutedText,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text("›", color = Purple, fontSize = 26.sp)
        }
    }
}

@Composable
private fun MessageSelectionToolbar(
    selectedCount: Int,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Panel.copy(alpha = 0.88f))
            .border(1.dp, Purple.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$selectedCount выбрано",
            modifier = Modifier.weight(1f),
            color = SoftWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(DeepPurple.copy(alpha = 0.32f))
                .clickable(onClick = onCopy),
            contentAlignment = Alignment.Center
        ) {
            Text("▤", color = Purple, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(Color(0xFFB3263D).copy(alpha = 0.22f))
                .border(1.dp, Color(0xFFFF596B).copy(alpha = 0.55f), CircleShape)
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Text("▣", color = Color(0xFFFF596B), fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(Panel)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Text("×", color = MutedText, fontSize = 27.sp)
        }
    }
}

@Composable
private fun MessageSelectionDot(
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .padding(horizontal = 3.dp)
            .size(23.dp)
            .clip(CircleShape)
            .background(if (selected) Purple else Panel)
            .border(1.7.dp, if (selected) Purple else MutedText.copy(alpha = 0.65f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Text("✓", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MessageBulkDeleteMenu(
    canDeleteForEveryone: Boolean,
    deleting: Boolean,
    onDeleteForEveryone: () -> Unit,
    onDeleteForMe: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
        shape = RoundedCornerShape(23.dp),
        color = Panel,
        border = BorderStroke(1.dp, Purple.copy(alpha = 0.32f)),
        shadowElevation = 12.dp
    ) {
        Column(Modifier.fillMaxWidth().padding(15.dp)) {
            Text("Удалить выбранные сообщения", color = SoftWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (canDeleteForEveryone) {
                TextButton(
                    onClick = onDeleteForEveryone,
                    enabled = !deleting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Удалить у всех", color = Color(0xFFFF7B86), fontWeight = FontWeight.SemiBold)
                }
            }
            TextButton(
                onClick = onDeleteForMe,
                enabled = !deleting,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Удалить у меня", color = Purple, fontWeight = FontWeight.SemiBold)
            }
            TextButton(
                onClick = onCancel,
                enabled = !deleting,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Отмена", color = MutedText)
            }
            if (deleting) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Purple,
                    trackColor = MutedText.copy(alpha = 0.18f)
                )
            }
        }
    }
}

@Composable
private fun MessageDeleteDialog(
    isMine: Boolean,
    canDeleteForEveryone: Boolean,
    onDeleteForMe: () -> Unit,
    onDeleteForEveryone: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Удалить сообщение?", color = SoftWhite) },
        text = {
            Text(
                if (isMine) "Выберите, у кого удалить это сообщение."
                else "Сообщение будет скрыто только у вас.",
                color = MutedText
            )
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                if (isMine && canDeleteForEveryone) {
                    TextButton(onClick = onDeleteForEveryone) {
                        Text("Удалить у всех", color = Color(0xFFFF7B86))
                    }
                }
                TextButton(onClick = onDeleteForMe) {
                    Text("Удалить у меня", color = Purple)
                }
                TextButton(onClick = onDismiss) {
                    Text("Отмена", color = MutedText)
                }
            }
        },
        containerColor = Panel,
        titleContentColor = SoftWhite,
        textContentColor = MutedText
    )
}

@Composable
private fun CallActionIcon(isVideo: Boolean) {
    Canvas(Modifier.size(23.dp)) {
        val strokeWidth = size.minDimension * 0.095f
        if (!isVideo) {
            val handset = Path().apply {
                moveTo(size.width * 0.23f, size.height * 0.15f)
                cubicTo(
                    size.width * 0.16f, size.height * 0.15f,
                    size.width * 0.12f, size.height * 0.22f,
                    size.width * 0.15f, size.height * 0.30f
                )
                cubicTo(
                    size.width * 0.25f, size.height * 0.57f,
                    size.width * 0.43f, size.height * 0.75f,
                    size.width * 0.70f, size.height * 0.85f
                )
                cubicTo(
                    size.width * 0.78f, size.height * 0.88f,
                    size.width * 0.85f, size.height * 0.83f,
                    size.width * 0.85f, size.height * 0.76f
                )
                lineTo(size.width * 0.85f, size.height * 0.65f)
                cubicTo(
                    size.width * 0.85f, size.height * 0.61f,
                    size.width * 0.82f, size.height * 0.58f,
                    size.width * 0.78f, size.height * 0.57f
                )
                lineTo(size.width * 0.64f, size.height * 0.53f)
                cubicTo(
                    size.width * 0.60f, size.height * 0.52f,
                    size.width * 0.57f, size.height * 0.54f,
                    size.width * 0.54f, size.height * 0.58f
                )
                lineTo(size.width * 0.49f, size.height * 0.64f)
                cubicTo(
                    size.width * 0.39f, size.height * 0.58f,
                    size.width * 0.32f, size.height * 0.50f,
                    size.width * 0.27f, size.height * 0.40f
                )
                lineTo(size.width * 0.33f, size.height * 0.35f)
                cubicTo(
                    size.width * 0.36f, size.height * 0.32f,
                    size.width * 0.37f, size.height * 0.28f,
                    size.width * 0.35f, size.height * 0.24f
                )
                lineTo(size.width * 0.30f, size.height * 0.17f)
                close()
            }
            drawPath(
                path = handset,
                color = Purple,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        } else {
            drawRoundRect(
                color = Purple,
                topLeft = Offset(size.width * 0.10f, size.height * 0.25f),
                size = Size(size.width * 0.56f, size.height * 0.50f),
                cornerRadius = CornerRadius(size.width * 0.08f),
                style = Stroke(width = strokeWidth)
            )
            val lens = Path().apply {
                moveTo(size.width * 0.69f, size.height * 0.39f)
                lineTo(size.width * 0.91f, size.height * 0.27f)
                lineTo(size.width * 0.91f, size.height * 0.73f)
                lineTo(size.width * 0.69f, size.height * 0.61f)
                close()
            }
            drawPath(
                path = lens,
                color = Purple,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}


@Composable
private fun PresenceText(uid: String) {
    var presence by remember(uid) {
        mutableStateOf(PresenceStatus())
    }

    DisposableEffect(uid) {
        val listener = NovyraPresence.listenUserStatus(uid) { newStatus ->
            presence = newStatus
        }

        onDispose {
            NovyraPresence.removeUserStatusListener(uid, listener)
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        if (presence.isOnline) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF35D07F))
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "В сети",
                color = Color(0xFF35D07F),
                fontSize = 11.sp
            )
        } else {
            Text(
                "Был недавно",
                color = MutedText,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun ChatScreen(
    friend: Friend,
    myUid: String,
    repository: ChatRepository,
    onBack: () -> Unit,
    onOpenFriendProfile: () -> Unit,
    onStartCall: (Friend) -> Unit
) {
    val chatId = remember(myUid, friend.uid) {
        repository.getChatId(myUid, friend.uid)
    }

    var messages by remember(chatId) {
        mutableStateOf<List<ChatMessage>>(emptyList())
    }
    var messageText by remember(chatId) { mutableStateOf("") }
    var errorMessage by remember(chatId) { mutableStateOf("") }
    var sending by remember(chatId) { mutableStateOf(false) }
    var selectedMessageIds by remember(chatId) { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteMenu by remember(chatId) { mutableStateOf(false) }
    var bulkDeleting by remember(chatId) { mutableStateOf(false) }
    var showStickerPicker by remember(chatId) { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var hasInitiallyPositioned by remember(chatId) { mutableStateOf(false) }
    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            repository.ensureChat(myUid, friend.uid) { result ->
                result.onSuccess { onStartCall(friend) }
                    .onFailure {
                        errorMessage = it.localizedMessage
                            ?: "Не удалось подготовить личный чат для звонка."
                    }
            }
        } else {
            errorMessage = "Для голосового звонка нужен доступ к микрофону."
        }
    }

    fun requestVoiceCall() {
        callPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    DisposableEffect(chatId) {
        val listener = repository.listenMessages(
            chatId = chatId,
            onChanged = { updatedMessages ->
                messages = updatedMessages
                errorMessage = ""
            },
            onError = { exception ->
                errorMessage = exception.localizedMessage
                    ?: "Не удалось загрузить сообщения."
            }
        )
        onDispose { listener.remove() }
    }

    val visibleMessages = remember(messages, myUid) {
        messages.filterNot { myUid in it.deletedFor }
    }
    val selectionMode = selectedMessageIds.isNotEmpty()
    val selectedMessages = visibleMessages.filter { it.id in selectedMessageIds }
    val canDeleteSelectedForEveryone = selectedMessages.isNotEmpty() && selectedMessages.all {
        it.senderUid == myUid && it.createdAt > 0L &&
            System.currentTimeMillis() - it.createdAt <= 24L * 60L * 60L * 1000L
    }
    val clipboardContext = LocalContext.current
    val toggleMessageSelection: (String) -> Unit = { messageId ->
        selectedMessageIds = if (messageId in selectedMessageIds) {
            selectedMessageIds - messageId
        } else {
            selectedMessageIds + messageId
        }
        showBulkDeleteMenu = false
    }
    val copySelectedMessages: () -> Unit = {
        val copiedText = selectedMessages.sortedBy { it.createdAt }.joinToString("\n") { message ->
            decodeStickerMessage(message.text)?.emoji ?: message.text
        }
        if (copiedText.isNotBlank()) {
            val clipboard = clipboardContext.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("NOVYRA", copiedText))
        }
        selectedMessageIds = emptySet()
        showBulkDeleteMenu = false
    }

    val isNearBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            info.totalItemsCount == 0 ||
                    (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 2
        }
    }

    LaunchedEffect(chatId, visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            if (!hasInitiallyPositioned) {
                listState.scrollToItem(visibleMessages.lastIndex)
                hasInitiallyPositioned = true
            } else if (isNearBottom) {
                listState.animateScrollToItem(visibleMessages.lastIndex)
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .imePadding()
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 2.dp)
    ) {
        if (selectionMode) {
            MessageSelectionToolbar(
                selectedCount = selectedMessageIds.size,
                onCopy = copySelectedMessages,
                onDelete = { showBulkDeleteMenu = true },
                onClose = { selectedMessageIds = emptySet(); showBulkDeleteMenu = false }
            )
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Panel.copy(alpha = 0.72f))
                    .border(1.dp, Purple.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "‹",
                    color = Purple,
                    fontSize = 35.sp,
                    modifier = Modifier.clickable(onClick = onBack)
                )
                Spacer(Modifier.width(14.dp))
    
                Box(
                    Modifier
                        .size(45.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(DeepPurple, Purple)))
                        .clickable(onClick = onOpenFriendProfile),
                    contentAlignment = Alignment.Center
                ) {
                    if (friend.avatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = friend.avatarUrl,
                            contentDescription = "Аватар друга",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            friend.name.firstOrNull()?.uppercase() ?: "N",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
    
                Column(
                    Modifier.weight(1f).clickable(onClick = onOpenFriendProfile)
                ) {
                    Text(
                        listOf(friend.name, friend.surname)
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                            .ifBlank { "Пользователь NOVYRA" },
                        color = SoftWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    PresenceText(uid = friend.uid)
                }
    
                TextButton(
                    onClick = { requestVoiceCall() },
                    contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp)
                ) {
                    CallActionIcon(isVideo = false)
                }
                TextButton(
                    onClick = { errorMessage = "Видеозвонки подключим следующим этапом. Сейчас доступен голосовой звонок." },
                    contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp)
                ) {
                    CallActionIcon(isVideo = true)
                }
            }
    
    
        }
        HorizontalDivider(color = Panel)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            items(visibleMessages, key = { it.id }) { chatMessage ->
                val isMine = chatMessage.senderUid == myUid
                val sticker = remember(chatMessage.text) {
                    decodeStickerMessage(chatMessage.text)
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                ) {
                    if (sticker != null) {
                        ChatStickerBubble(
                            sticker = sticker,
                            onLongPress = { selectedMessage = chatMessage }
                        )
                    } else {
                        Card(
                            modifier = Modifier
                                .widthIn(max = 285.dp)
                                .pointerInput(chatMessage.id) {
                                    detectTapGestures(onLongPress = { selectedMessage = chatMessage })
                                },
                            shape = RoundedCornerShape(
                                topStart = 19.dp,
                                topEnd = 19.dp,
                                bottomStart = if (isMine) 19.dp else 5.dp,
                                bottomEnd = if (isMine) 5.dp else 19.dp
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isMine) DeepPurple else Panel
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isMine) Purple.copy(alpha = 0.42f)
                                else Purple.copy(alpha = 0.14f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Text(
                                chatMessage.text,
                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp),
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        if (visibleMessages.isNotEmpty() && !isNearBottom) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 5.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Panel)
                        .border(1.dp, Purple.copy(alpha = 0.65f), CircleShape)
                        .clickable {
                            coroutineScope.launch {
                                listState.animateScrollToItem(visibleMessages.lastIndex)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("↓", color = Purple, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (errorMessage.isNotBlank()) {
            Text(errorMessage, color = Color(0xFFFF9EAE), fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Кнопка стикеров (улыбка) слева от строки ввода
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (showStickerPicker) DeepPurple else Panel)
                    .border(
                        width = 1.dp,
                        color = if (showStickerPicker) Purple else MutedText.copy(alpha = 0.30f),
                        shape = CircleShape
                    )
                    .clickable {
                        showStickerPicker = !showStickerPicker
                        if (showStickerPicker) {
                            keyboardController?.hide()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                StickerFaceIcon(isActive = showStickerPicker)
            }

            Spacer(Modifier.width(8.dp))

            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it.take(4000) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Сообщение...", color = MutedText) },
                shape = RoundedCornerShape(22.dp),
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SoftWhite,
                    unfocusedTextColor = SoftWhite,
                    focusedBorderColor = Purple,
                    unfocusedBorderColor = MutedText.copy(alpha = 0.35f),
                    cursorColor = Purple,
                    focusedContainerColor = Panel,
                    unfocusedContainerColor = Panel
                )
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    val textToSend = messageText.trim()
                    if (textToSend.isNotBlank() && !sending) {
                        sending = true
                        repository.sendMessage(
                            myUid = myUid,
                            friendUid = friend.uid,
                            text = textToSend
                        ) { result ->
                            sending = false
                            result.onSuccess {
                                messageText = ""
                                errorMessage = ""
                            }.onFailure { exception ->
                                errorMessage = exception.localizedMessage
                                    ?: "Не удалось отправить сообщение."
                            }
                        }
                    }
                },
                enabled = messageText.isNotBlank() && !sending && myUid.isNotBlank(),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(49.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
            ) {
                Text("➤", color = Color.White, fontSize = 20.sp)
            }
        }

        NovyraStickerPicker(
            visible = showStickerPicker,
            enabled = !sending && myUid.isNotBlank(),
            onSelectSticker = { sticker ->
                if (!sending && myUid.isNotBlank()) {
                    sending = true
                    repository.sendMessage(
                        myUid = myUid,
                        friendUid = friend.uid,
                        text = encodeStickerMessage(sticker)
                    ) { result ->
                        sending = false
                        result.onSuccess {
                            errorMessage = ""
                        }.onFailure { exception ->
                            errorMessage = exception.localizedMessage
                                ?: "Не удалось отправить стикер."
                        }
                    }
                }
            }
        )
    }

    selectedMessage?.let { message ->
        val canDeleteForEveryone = message.createdAt > 0L &&
                System.currentTimeMillis() - message.createdAt <= 24L * 60L * 60L * 1000L
        MessageDeleteDialog(
            isMine = message.senderUid == myUid,
            canDeleteForEveryone = canDeleteForEveryone,
            onDeleteForMe = {
                repository.deleteForMe(chatId, message, myUid) { result ->
                    result.onSuccess { selectedMessage = null }
                        .onFailure { errorMessage = it.localizedMessage ?: "Не удалось удалить сообщение." }
                }
            },
            onDeleteForEveryone = {
                repository.deleteForEveryone(chatId, message, myUid) { result ->
                    result.onSuccess { selectedMessage = null }
                        .onFailure { errorMessage = it.localizedMessage ?: "Не удалось удалить сообщение у всех." }
                }
            },
            onDismiss = { selectedMessage = null }
        )
    }
}

@Composable
private fun GroupChatScreen(
    group: GroupChat,
    myUid: String,
    repository: GroupChatRepository,
    onBack: () -> Unit
) {
    var messages by remember(group.id) {
        mutableStateOf<List<GroupChatMessage>>(emptyList())
    }
    var input by remember(group.id) { mutableStateOf("") }
    var error by remember(group.id) { mutableStateOf("") }
    var sending by remember(group.id) { mutableStateOf(false) }
    var selectedMessageIds by remember(group.id) { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteMenu by remember(group.id) { mutableStateOf(false) }
    var bulkDeleting by remember(group.id) { mutableStateOf(false) }
    var showStickerPicker by remember(group.id) { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var hasInitiallyPositioned by remember(group.id) { mutableStateOf(false) }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val senderProfiles = remember(group.id) {
        mutableStateMapOf<String, UserPreview>()
    }
    val loadingSenderProfiles = remember(group.id) {
        mutableSetOf<String>()
    }

    DisposableEffect(group.id) {
        val registration = repository.listenMessages(
            group.id,
            { messages = it; error = "" },
            { error = it.localizedMessage ?: "Не удалось загрузить сообщения." }
        )
        onDispose { registration.remove() }
    }

    val visibleMessages = remember(messages, myUid) {
        messages.filterNot { myUid in it.deletedFor }
    }
    val selectionMode = selectedMessageIds.isNotEmpty()
    val selectedMessages = visibleMessages.filter { it.id in selectedMessageIds }
    val canDeleteSelectedForEveryone = selectedMessages.isNotEmpty() && selectedMessages.all {
        it.senderUid == myUid && it.createdAt > 0L &&
            System.currentTimeMillis() - it.createdAt <= 24L * 60L * 60L * 1000L
    }
    val clipboardContext = LocalContext.current
    val toggleMessageSelection: (String) -> Unit = { messageId ->
        selectedMessageIds = if (messageId in selectedMessageIds) {
            selectedMessageIds - messageId
        } else {
            selectedMessageIds + messageId
        }
        showBulkDeleteMenu = false
    }
    val copySelectedMessages: () -> Unit = {
        val copiedText = selectedMessages.sortedBy { it.createdAt }.joinToString("\n") { message ->
            decodeStickerMessage(message.text)?.emoji ?: message.text
        }
        if (copiedText.isNotBlank()) {
            val clipboard = clipboardContext.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("NOVYRA", copiedText))
        }
        selectedMessageIds = emptySet()
        showBulkDeleteMenu = false
    }

    LaunchedEffect(visibleMessages) {
        visibleMessages.asSequence()
            .map { it.senderUid }
            .filter { it.isNotBlank() && it != myUid }
            .distinct()
            .forEach { senderUid ->
                if (!senderProfiles.containsKey(senderUid) &&
                    loadingSenderProfiles.add(senderUid)
                ) {
                    firestore.collection("users")
                        .document(senderUid)
                        .get()
                        .addOnSuccessListener { document ->
                            senderProfiles[senderUid] = UserPreview(
                                name = document.getString("name").orEmpty(),
                                surname = document.getString("surname").orEmpty(),
                                about = document.getString("about").orEmpty(),
                                avatarUrl = document.getString("avatarUrl").orEmpty()
                            )
                            loadingSenderProfiles.remove(senderUid)
                        }
                        .addOnFailureListener {
                            loadingSenderProfiles.remove(senderUid)
                        }
                }
            }
    }

    val isNearBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            info.totalItemsCount == 0 ||
                    (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 2
        }
    }

    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            if (!hasInitiallyPositioned) {
                listState.scrollToItem(visibleMessages.lastIndex)
                hasInitiallyPositioned = true
            } else if (isNearBottom) {
                listState.animateScrollToItem(visibleMessages.lastIndex)
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .imePadding()
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 2.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Panel.copy(alpha = 0.72f))
                .border(1.dp, Purple.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "‹",
                color = Purple,
                fontSize = 35.sp,
                modifier = Modifier.clickable(onClick = onBack)
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(group.name, color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Группа · ${group.memberUids.size} участников", color = MutedText, fontSize = 11.sp)
            }
        }

        HorizontalDivider(color = Panel)

        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            items(visibleMessages, key = { it.id }) { message ->
                if (message.type == "member_left") {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(29.dp).clip(CircleShape)
                                .background(Brush.linearGradient(listOf(DeepPurple, Purple))),
                            contentAlignment = Alignment.Center
                        ) {
                            if (message.senderAvatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = message.senderAvatarUrl,
                                    contentDescription = "Аватар ${message.senderName}",
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(
                                    message.senderName.firstOrNull()?.uppercase() ?: "N",
                                    color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                listOf(message.senderName, message.senderSurname).filter { it.isNotBlank() }
                                    .joinToString(" ").ifBlank { "Участник" },
                                color = MutedText, fontSize = 10.sp, fontWeight = FontWeight.Medium
                            )
                            Text(
                                "вышел(а) из группы", color = Color(0xFFFF7B86),
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    val mine = message.senderUid == myUid
                    val sticker = remember(message.text) {
                        decodeStickerMessage(message.text)
                    }
                    val messageIndex = visibleMessages.indexOf(message)
                    val isFirstFromSender = messageIndex == 0 ||
                            visibleMessages[messageIndex - 1].senderUid != message.senderUid
                    val senderProfile = senderProfiles[message.senderUid]
                    val senderName = listOf(
                        senderProfile?.name.orEmpty(),
                        senderProfile?.surname.orEmpty()
                    ).filter { it.isNotBlank() }.joinToString(" ")
                        .ifBlank { "Участник" }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Top
                    ) {
                        if (selectionMode) {
                            MessageSelectionDot(selected = message.id in selectedMessageIds) {
                                toggleMessageSelection(message.id)
                            }
                        }
                        if (!mine) {
                            if (isFirstFromSender) {
                                Box(
                                    Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(DeepPurple, Purple))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!senderProfile?.avatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = senderProfile?.avatarUrl,
                                            contentDescription = "Аватар $senderName",
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Text(
                                            senderProfile?.name?.firstOrNull()?.uppercase() ?: "N",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                Spacer(Modifier.width(30.dp))
                            }
                            Spacer(Modifier.width(7.dp))
                        }

                        Column(
                            modifier = Modifier.widthIn(max = 285.dp),
                            horizontalAlignment = if (mine) Alignment.End else Alignment.Start
                        ) {
                            if (!mine && isFirstFromSender) {
                                Text(
                                    senderName,
                                    color = MutedText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(start = 4.dp, bottom = 3.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (sticker != null) {
                                ChatStickerBubble(
                                    sticker = sticker,
                                    onLongPress = { toggleMessageSelection(message.id) },
                                    onClick = { if (selectionMode) toggleMessageSelection(message.id) }
                                )
                            } else {
                                Card(
                                    Modifier
                                        .widthIn(max = 285.dp)
                                        .combinedClickable(
                                            onClick = { if (selectionMode) toggleMessageSelection(message.id) },
                                            onLongClick = { toggleMessageSelection(message.id) }
                                        ),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (mine) DeepPurple else Panel
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (mine) Purple.copy(alpha = 0.42f)
                                        else Purple.copy(alpha = 0.14f)
                                    ),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                                ) {
                                    Text(
                                        message.text,
                                        Modifier.padding(horizontal = 15.dp, vertical = 11.dp),
                                        color = Color.White,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (visibleMessages.isNotEmpty() && !isNearBottom) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 5.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Panel)
                        .border(1.dp, Purple.copy(alpha = 0.65f), CircleShape)
                        .clickable {
                            coroutineScope.launch {
                                listState.animateScrollToItem(visibleMessages.lastIndex)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("↓", color = Purple, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (error.isNotBlank()) {
            Text(error, color = Color(0xFFFF9EAE), fontSize = 12.sp)
        }

        Row(
            Modifier.fillMaxWidth().padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Кнопка стикеров (улыбка) слева от строки ввода
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (showStickerPicker) DeepPurple else Panel)
                    .border(
                        width = 1.dp,
                        color = if (showStickerPicker) Purple else MutedText.copy(alpha = 0.30f),
                        shape = CircleShape
                    )
                    .clickable {
                        showStickerPicker = !showStickerPicker
                        if (showStickerPicker) {
                            keyboardController?.hide()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                StickerFaceIcon(isActive = showStickerPicker)
            }

            Spacer(Modifier.width(8.dp))

            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(4000) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Сообщение…", color = MutedText) },
                shape = RoundedCornerShape(22.dp),
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SoftWhite,
                    unfocusedTextColor = SoftWhite,
                    focusedBorderColor = Purple,
                    unfocusedBorderColor = MutedText,
                    cursorColor = Purple,
                    focusedContainerColor = Panel,
                    unfocusedContainerColor = Panel
                )
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    sending = true
                    repository.sendMessage(group, myUid, input) { result ->
                        sending = false
                        result.onSuccess {
                            input = ""
                            error = ""
                        }.onFailure {
                            error = it.localizedMessage ?: "Не удалось отправить сообщение."
                        }
                    }
                },
                enabled = input.isNotBlank() && !sending,
                shape = CircleShape,
                modifier = Modifier.size(49.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
            ) {
                Text("➤", color = Color.White, fontSize = 20.sp)
            }
        }

        NovyraStickerPicker(
            visible = showStickerPicker,
            enabled = !sending,
            onSelectSticker = { sticker ->
                if (!sending) {
                    sending = true
                    repository.sendMessage(group, myUid, encodeStickerMessage(sticker)) { result ->
                        sending = false
                        result.onSuccess {
                            error = ""
                        }.onFailure {
                            error = it.localizedMessage ?: "Не удалось отправить стикер."
                        }
                    }
                }
            }
        )
    }

}

@Composable
private fun HomeContent(name: String) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(Purple, DeepPurple)))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "N",
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Serif
                )
            }

            Spacer(Modifier.width(12.dp))

            Column {
                Text(
                    "NOVYRA",
                    color = SoftWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.4.sp
                )
                Text(
                    "ТВОЁ ПРОСТРАНСТВО",
                    color = MutedText,
                    fontSize = 8.sp,
                    letterSpacing = 1.7.sp
                )
            }
        }

        Spacer(Modifier.height(30.dp))

        Text(
            if (name.isBlank()) "Добро пожаловать" else "Привет, $name",
            color = SoftWhite,
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp
        )

        Spacer(Modifier.height(7.dp))
        Text("Рады видеть тебя снова.", color = MutedText, fontSize = 14.sp)

        Spacer(Modifier.height(23.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.34f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF44216E),
                                Color(0xFF26163F),
                                Color(0xFF171126)
                            )
                        )
                    )
            ) {
                Canvas(Modifier.matchParentSize()) {
                    val center = Offset(size.width * 0.91f, size.height * 0.16f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x66D9B2FF), Color.Transparent),
                            center = center,
                            radius = size.width * 0.56f
                        ),
                        radius = size.width * 0.56f,
                        center = center
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f),
                        radius = 3.dp.toPx(),
                        center = Offset(size.width * 0.78f, size.height * 0.72f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.16f),
                        radius = 2.dp.toPx(),
                        center = Offset(size.width * 0.88f, size.height * 0.52f)
                    )
                }

                Column(Modifier.padding(22.dp)) {
                    Text(
                        "ТВОЁ ПРОСТРАНСТВО",
                        color = Color(0xFFE5CCFF),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "Больше общения.\nБольше возможностей.",
                        color = Color.White,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(9.dp))

                    Text(
                        "Общайся, находи друзей и оставайся на связи.",
                        color = Color.White.copy(alpha = 0.76f),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )

                    Spacer(Modifier.height(20.dp))

                    Box(
                        Modifier
                            .width(74.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFE4C8FF), Purple, Color(0xFF8A55E8))
                                )
                            )
                    )
                }
            }
        }

        Spacer(Modifier.height(25.dp))

        Text(
            "БЫСТРЫЙ ДОСТУП",
            color = MutedText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.8.sp
        )

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile("✉", "Сообщения", Modifier.weight(1f))
            QuickTile("♧", "Друзья", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun QuickTile(
    symbol: String,
    title: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Panel, DeepPurple.copy(alpha = 0.20f))
                    )
                )
                .padding(17.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(symbol, color = Purple, fontSize = 23.sp)

            Spacer(Modifier.height(10.dp))

            Text(
                title,
                color = SoftWhite,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun EmptyContent(
    symbol: String,
    title: String,
    subtitle: String
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            symbol,
            color = Purple,
            fontSize = 54.sp,
            fontWeight = FontWeight.Light
        )

        Spacer(Modifier.height(16.dp))

        Text(
            title,
            color = SoftWhite,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            subtitle,
            color = MutedText,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ProfileContent(
    name: String,
    surname: String,
    about: String,
    avatarUri: Uri?,
    avatarUrl: String,
    friendCode: String,
    onEdit: () -> Unit,
    onSignOut: () -> Unit
) {
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = Panel,
            title = {
                Text(
                    "Выйти из аккаунта?",
                    color = SoftWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "Ты действительно хочешь выйти из своего аккаунта NOVYRA?",
                    color = MutedText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    }
                ) {
                    Text("Выйти", color = Color(0xFFFF9EAE))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Отмена", color = Purple)
                }
            }
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(26.dp))

        Text(
            "Профиль",
            color = SoftWhite,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f)),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.16f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (avatarUri != null) {
                    AvatarView(uri = avatarUri, size = 104.dp)
                } else if (avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Моя аватарка",
                        modifier = Modifier.size(104.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    AvatarView(uri = null, size = 104.dp)
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    listOf(name, surname)
                        .filter { it.isNotBlank() }
                        .joinToString(" "),
                    color = SoftWhite,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )

                if (about.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        about,
                        color = MutedText,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Добавь немного информации о себе",
                        color = MutedText,
                        fontSize = 12.sp
                    )
                }

                Spacer(Modifier.height(22.dp))
                HorizontalDivider(color = Color(0xFF493A58))
                Spacer(Modifier.height(16.dp))

                Text(
                    "ТВОЙ КОД ДРУЖБЫ",
                    color = MutedText,
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    if (friendCode.isBlank()) "Создаём код..." else friendCode,
                    color = Purple,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        PrimaryButton(text = "Изменить профиль", onClick = onEdit)

        Spacer(Modifier.height(8.dp))

        TextButton(onClick = { showSignOutDialog = true }) {
            Text("Выйти из аккаунта", color = Color(0xFFFF9EAE))
        }
    }
}

@Composable
private fun AvatarView(
    uri: Uri?,
    size: Dp
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(DeepPurple, Purple))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "N",
            color = Color.White,
            fontSize = 42.sp,
            fontWeight = FontWeight.Bold
        )

        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = "Аватар",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun BrandHeader() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(66.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Purple, DeepPurple))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "N",
                color = Color.White,
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            "NOVYRA",
            color = SoftWhite,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 4.sp
        )
    }
}

@Composable
private fun DarkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    minLines: Int = 1,
    trailing: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = {
            Text(label, color = MutedText)
        },
        singleLine = singleLine,
        minLines = minLines,
        visualTransformation = visualTransformation,
        trailingIcon = trailing,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = SoftWhite,
            unfocusedTextColor = SoftWhite,
            focusedBorderColor = Purple,
            unfocusedBorderColor = MutedText.copy(alpha = 0.35f),
            cursorColor = Purple,
            focusedContainerColor = Panel,
            unfocusedContainerColor = Panel,
            focusedLabelColor = Purple,
            unfocusedLabelColor = MutedText
        )
    )
}

@Composable
private fun PrimaryButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .border(
                width = 1.dp,
                color = Purple.copy(alpha = 0.38f),
                shape = RoundedCornerShape(17.dp)
            )
            .graphicsLayer {
                shadowElevation = 9.dp.toPx()
                shape = RoundedCornerShape(17.dp)
                clip = true
            },
        shape = RoundedCornerShape(17.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DeepPurple,
            contentColor = Color.White,
            disabledContainerColor = Panel,
            disabledContentColor = MutedText
        )
    ) {
        Text(
            text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}