package com.rhf.store

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.util.LruCache
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ADMIN_PIN = "0580"
private const val PREFS_NAME = "rhf_store_prefs"
private const val APP_VERSION = "1.1.1"
private const val WHATSAPP_PHONE_INTL = "966580001577"
private const val DEFAULT_SYNC_URL =
    "https://raw.githubusercontent.com/Abdulmajed1/rhf-kotlin-store/refs/heads/main/products.json"

private val bitmapCache = object : LruCache<Int, ImageBitmap>(64) {}

enum class AccentPreset(val id: String, val color: Color, val arName: String, val enName: String) {
    GOLD("gold", Color(0xFFD97706), "ذهبي / برتقالي", "Gold / Amber"),
    BLUE("blue", Color(0xFF2563EB), "أزرق ملكي", "Royal Blue"),
    GREEN("green", Color(0xFF059669), "أخضر زمردي", "Emerald"),
    PURPLE("purple", Color(0xFF7C3AED), "بنفسجي", "Purple"),
    CYAN("cyan", Color(0xFF0891B2), "سماوي", "Cyan"),
    RED("red", Color(0xFFDC2626), "أحمر", "Crimson"),
    NAVY("navy", Color(0xFF1E3A8A), "كحلي", "Navy")
}

enum class LayoutMode(val id: String, val columns: Int, val arLabel: String, val enLabel: String) {
    LIST("list", 1, "عمودي", "List"),
    GRID_2("grid_2", 2, "مربعين (2)", "2 Grid"),
    GRID_3("grid_3", 3, "3 مربعات", "3 Grid"),
    GRID_4("grid_4", 4, "4 مربعات", "4 Grid"),
    GRID_5("grid_5", 5, "5 مربعات", "5 Grid")
}

enum class FontScalePreset(val id: String, val factor: Float, val arLabel: String, val enLabel: String) {
    SMALL("small", 0.90f, "صغير", "Small"),
    MEDIUM("medium", 1.0f, "متوسط", "Medium"),
    LARGE("large", 1.15f, "كبير", "Large"),
    XLARGE("xlarge", 1.30f, "كبير جداً", "X-Large")
}

enum class AppScreen {
    HOME, CATEGORY, SETTINGS, ADMIN
}

data class CategoryItem(
    val id: String,
    val name: String,
    val subcategories: List<String> = listOf("عام")
)

data class ProductItem(
    val id: String,
    val categoryId: String,
    val subcategory: String,
    val name: String,
    val price: Double,
    val unit: String,
    val imageBase64: String = "",
    val imageUrl: String = ""
)

data class StoreData(
    val version: String = APP_VERSION,
    val syncUrl: String = DEFAULT_SYNC_URL,
    val lastSync: String = "",
    val categories: List<CategoryItem> = emptyList(),
    val products: List<ProductItem> = emptyList()
)

private fun formatCleanPrice(price: Double): String {
    val df = DecimalFormat("0.##", DecimalFormatSymbols(Locale.US))
    return df.format(price)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)

        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

            var isDark by rememberSaveable { mutableStateOf(prefs.getBoolean("dark_mode", true)) }
            var accentId by rememberSaveable {
                mutableStateOf(prefs.getString("accent", AccentPreset.GOLD.id) ?: AccentPreset.GOLD.id)
            }
            var layoutId by rememberSaveable {
                mutableStateOf(prefs.getString("layout_mode", LayoutMode.GRID_2.id) ?: LayoutMode.GRID_2.id)
            }
            var fontScaleId by rememberSaveable {
                mutableStateOf(prefs.getString("font_scale", FontScalePreset.MEDIUM.id) ?: FontScalePreset.MEDIUM.id)
            }
            var isArabic by rememberSaveable { mutableStateOf(prefs.getBoolean("is_arabic", true)) }
            var autoSyncOnLaunch by rememberSaveable {
                mutableStateOf(prefs.getBoolean("auto_sync_on_launch", true))
            }
            var syncUrl by rememberSaveable {
                mutableStateOf(prefs.getString("sync_url", DEFAULT_SYNC_URL) ?: DEFAULT_SYNC_URL)
            }
            var showSplash by rememberSaveable { mutableStateOf(true) }

            val accent = remember(accentId) {
                AccentPreset.entries.firstOrNull { it.id == accentId } ?: AccentPreset.GOLD
            }
            val layoutMode = remember(layoutId) {
                LayoutMode.entries.firstOrNull { it.id == layoutId } ?: LayoutMode.GRID_2
            }
            val fontScale = remember(fontScaleId) {
                FontScalePreset.entries.firstOrNull { it.id == fontScaleId } ?: FontScalePreset.MEDIUM
            }

            val colorScheme = remember(isDark, accent) {
                if (isDark) {
                    darkColorScheme(
                        primary = accent.color,
                        onPrimary = Color.White,
                        background = Color(0xFF0B0F17),
                        onBackground = Color(0xFFF1F5F9),
                        surface = Color(0xFF131A26),
                        onSurface = Color(0xFFF1F5F9),
                        surfaceVariant = Color(0xFF1E293B),
                        onSurfaceVariant = Color(0xFFCBD5E1),
                        outline = Color(0xFF334155)
                    )
                } else {
                    lightColorScheme(
                        primary = accent.color,
                        onPrimary = Color.White,
                        background = Color(0xFFF1F5F9),
                        onBackground = Color(0xFF0F172A),
                        surface = Color.White,
                        onSurface = Color(0xFF0F172A),
                        surfaceVariant = Color(0xFFE2E8F0),
                        onSurfaceVariant = Color(0xFF475569),
                        outline = Color(0xFFCBD5E1)
                    )
                }
            }

            SideEffect {
                val barColor = if (isDark) Color(0xFF0F172A) else Color(0xFF112233)
                window.statusBarColor = barColor.toArgb()
                window.navigationBarColor = if (isDark) Color(0xFF0B0F17).toArgb() else Color.White.toArgb()
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = !isDark
            }

            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                MaterialTheme(colorScheme = colorScheme) {
                    if (showSplash) {
                        SplashOverlay(
                            accent = accent,
                            isArabic = isArabic,
                            onFinished = { showSplash = false }
                        )
                    } else {
                        RhfCatalogApp(
                            isDark = isDark,
                            onToggleDark = {
                                isDark = it
                                prefs.edit().putBoolean("dark_mode", it).apply()
                            },
                            accent = accent,
                            onSelectAccent = {
                                accentId = it.id
                                prefs.edit().putString("accent", it.id).apply()
                            },
                            layoutMode = layoutMode,
                            onSelectLayout = {
                                layoutId = it.id
                                prefs.edit().putString("layout_mode", it.id).apply()
                            },
                            fontScale = fontScale,
                            onSelectFontScale = {
                                fontScaleId = it.id
                                prefs.edit().putString("font_scale", it.id).apply()
                            },
                            isArabic = isArabic,
                            onToggleLanguage = {
                                isArabic = it
                                prefs.edit().putBoolean("is_arabic", it).apply()
                            },
                            autoSyncOnLaunch = autoSyncOnLaunch,
                            onToggleAutoSync = {
                                autoSyncOnLaunch = it
                                prefs.edit().putBoolean("auto_sync_on_launch", it).apply()
                            },
                            syncUrl = syncUrl,
                            onSaveSyncUrl = { url ->
                                val clean = url.trim().replaceFirst(Regex("^Https://", RegexOption.IGNORE_CASE), "https://")
                                syncUrl = clean
                                prefs.edit().putString("sync_url", clean).apply()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplashOverlay(
    accent: AccentPreset,
    isArabic: Boolean,
    onFinished: () -> Unit
) {
    val fullTitle = if (isArabic)
        "أسعار منتجات آر إتش إف للهدايا والخردوات"
    else
        "RHF Prices"
    val subtitle = if (isArabic) "تعديل وتطوير أبو عبدالله" else "Modified & Developed by Abu Abdullah"

    var visibleChars by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        val typingDurationMs = if (isArabic) 2500L else 2000L
        val charDelayMs = (typingDurationMs / fullTitle.length.coerceAtLeast(1)).coerceAtLeast(30L)
        for (i in 1..fullTitle.length) {
            visibleChars = i
            delay(charDelayMs)
        }
        delay(1000L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0F17))
            .clickable(onClick = onFinished)
            .padding(horizontal = 16.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.rhf_splash_logo),
                contentDescription = "RHF Splash Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .aspectRatio(0.95f)
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.radialGradient(
                                0.0f to Color.Black,
                                0.62f to Color.Black,
                                0.92f to Color.Black.copy(alpha = 0.25f),
                                1.0f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            )

            Text(
                text = fullTitle.take(visibleChars),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                softWrap = true
            )

            Text(
                text = subtitle,
                color = accent.color,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WhatsAppGlyph(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = size.minDimension * 0.085f

        val bubblePath = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            cubicTo(w * 0.72f, h * 0.12f, w * 0.88f, h * 0.28f, w * 0.88f, h * 0.49f)
            cubicTo(w * 0.88f, h * 0.70f, w * 0.72f, h * 0.86f, w * 0.50f, h * 0.86f)
            cubicTo(w * 0.43f, h * 0.86f, w * 0.36f, h * 0.84f, w * 0.30f, h * 0.81f)
            lineTo(w * 0.14f, h * 0.88f)
            lineTo(w * 0.20f, h * 0.70f)
            cubicTo(w * 0.15f, h * 0.64f, w * 0.12f, h * 0.57f, w * 0.12f, h * 0.49f)
            cubicTo(w * 0.12f, h * 0.28f, w * 0.28f, h * 0.12f, w * 0.50f, h * 0.12f)
            close()
        }

        val handsetPath = Path().apply {
            moveTo(w * 0.34f, h * 0.35f)
            lineTo(w * 0.41f, h * 0.35f)
            lineTo(w * 0.45f, h * 0.45f)
            lineTo(w * 0.40f, h * 0.49f)
            cubicTo(w * 0.43f, h * 0.55f, w * 0.48f, h * 0.60f, w * 0.54f, h * 0.63f)
            lineTo(w * 0.58f, h * 0.58f)
            lineTo(w * 0.68f, h * 0.62f)
            lineTo(w * 0.68f, h * 0.69f)
            cubicTo(w * 0.56f, h * 0.71f, w * 0.42f, h * 0.61f, w * 0.34f, h * 0.35f)
            close()
        }

        drawPath(
            path = bubblePath,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = handsetPath,
            color = tint
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RhfCatalogApp(
    isDark: Boolean,
    onToggleDark: (Boolean) -> Unit,
    accent: AccentPreset,
    onSelectAccent: (AccentPreset) -> Unit,
    layoutMode: LayoutMode,
    onSelectLayout: (LayoutMode) -> Unit,
    fontScale: FontScalePreset,
    onSelectFontScale: (FontScalePreset) -> Unit,
    isArabic: Boolean,
    onToggleLanguage: (Boolean) -> Unit,
    autoSyncOnLaunch: Boolean,
    onToggleAutoSync: (Boolean) -> Unit,
    syncUrl: String,
    onSaveSyncUrl: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var storeData by remember { mutableStateOf(loadLocalStore(context, syncUrl)) }
    var screen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var selectedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isSyncing by remember { mutableStateOf(false) }

    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    var fullScreenProduct by remember { mutableStateOf<ProductItem?>(null) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(2500)
            statusMessage = null
        }
    }

    val syncRotation = if (isSyncing) {
        val syncTransition = rememberInfiniteTransition(label = "sync_spin")
        val rot by syncTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sync_rotation"
        )
        rot
    } else {
        0f
    }

    fun syncFromGitHub(silent: Boolean = false) {
        val urlToFetch = syncUrl.trim()
        if (urlToFetch.isEmpty()) {
            if (!silent) {
                statusMessage = if (isArabic) "أدخل رابط products.json أولاً" else "Enter products.json URL first"
            }
            return
        }
        if (isSyncing) return
        scope.launch {
            isSyncing = true
            try {
                val remoteJson = withContext(Dispatchers.IO) { fetchText(urlToFetch) }
                val parsed = parseStoreJson(remoteJson, urlToFetch).copy(
                    lastSync = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                )
                saveLocalStore(context, parsed)
                storeData = parsed
                if (!silent) {
                    statusMessage = if (isArabic)
                        "تم تحديث الأقسام والمنتجات والصور"
                    else
                        "Catalog synced successfully"
                }
            } catch (e: Exception) {
                if (!silent) {
                    statusMessage = if (isArabic)
                        "تعذر المزامنة: ${e.message ?: "تحقق من الرابط"}"
                    else
                        "Sync failed: ${e.message ?: "Check URL"}"
                }
            } finally {
                isSyncing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (autoSyncOnLaunch) {
            syncFromGitHub(silent = true)
        }
    }

    BackHandler(enabled = fullScreenProduct != null || screen != AppScreen.HOME) {
        when {
            fullScreenProduct != null -> fullScreenProduct = null
            screen == AppScreen.CATEGORY -> {
                selectedCategoryId = null
                screen = AppScreen.HOME
            }
            screen == AppScreen.SETTINGS || screen == AppScreen.ADMIN -> screen = AppScreen.HOME
        }
    }

    val homeInteraction = remember { MutableInteractionSource() }
    val homePressed by homeInteraction.collectIsPressedAsState()
    val homeScale by animateFloatAsState(
        targetValue = if (homePressed) 0.94f else 1f,
        animationSpec = tween(90, easing = FastOutSlowInEasing),
        label = "home_scale"
    )

    val syncInteraction = remember { MutableInteractionSource() }
    val syncPressed by syncInteraction.collectIsPressedAsState()
    val syncScale by animateFloatAsState(
        targetValue = if (syncPressed) 0.95f else 1f,
        animationSpec = tween(90, easing = FastOutSlowInEasing),
        label = "sync_scale"
    )

    val settingsInteraction = remember { MutableInteractionSource() }
    val settingsPressed by settingsInteraction.collectIsPressedAsState()
    val settingsScale by animateFloatAsState(
        targetValue = if (settingsPressed) 0.94f else 1f,
        animationSpec = tween(90, easing = FastOutSlowInEasing),
        label = "settings_scale"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF0F172A), Color(0xFF153448))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = accent.color.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Diamond,
                                    contentDescription = null,
                                    tint = accent.color
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (isArabic)
                                    "أسعار منتجات آر إتش إف للهدايا والخردوات"
                                else
                                    "RHF Prices",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (16f * fontScale.factor).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isArabic) "تعديل وتطوير أبو عبدالله" else "Modified & Developed by Abu Abdullah",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "v$APP_VERSION",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(
                    visible = statusMessage != null,
                    enter = fadeIn(animationSpec = tween(100)) +
                        slideInVertically(animationSpec = tween(120)) { it / 3 },
                    exit = fadeOut(animationSpec = tween(100)) +
                        slideOutVertically(animationSpec = tween(120)) { it / 3 },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = Color(0xFF181A1B),
                            shape = CircleShape,
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                        ) {
                            Text(
                                text = statusMessage.orEmpty(),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .scale(homeScale)
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    interactionSource = homeInteraction,
                                    indication = null,
                                    onClick = {
                                        selectedCategoryId = null
                                        screen = AppScreen.HOME
                                    },
                                    onLongClick = {
                                        pinInput = ""
                                        pinError = false
                                        showPinDialog = true
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = null,
                                tint = if (screen == AppScreen.HOME) accent.color else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (isArabic) "الرئيسية" else "Home",
                                fontSize = 12.sp,
                                fontWeight = if (screen == AppScreen.HOME) FontWeight.Bold else FontWeight.Normal,
                                color = if (screen == AppScreen.HOME) accent.color else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            color = accent.color,
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .scale(syncScale)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = syncInteraction,
                                    indication = null,
                                    enabled = !isSyncing
                                ) { syncFromGitHub(silent = false) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.Sync,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.rotate(syncRotation)
                                )
                                Text(
                                    text = if (isSyncing)
                                        (if (isArabic) "جاري المزامنة..." else "Syncing...")
                                    else
                                        (if (isArabic) "مزامنة" else "Sync"),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .scale(settingsScale)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(
                                    interactionSource = settingsInteraction,
                                    indication = null
                                ) { screen = AppScreen.SETTINGS }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = null,
                                tint = if (screen == AppScreen.SETTINGS) accent.color else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (isArabic) "الإعدادات" else "Settings",
                                fontSize = 12.sp,
                                fontWeight = if (screen == AppScreen.SETTINGS) FontWeight.Bold else FontWeight.Normal,
                                color = if (screen == AppScreen.SETTINGS) accent.color else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp)
        ) {
            when (screen) {
                AppScreen.HOME -> HomeView(
                    data = storeData,
                    accent = accent,
                    layoutMode = layoutMode,
                    fontScale = fontScale,
                    isArabic = isArabic,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    onOpenCategory = { catId ->
                        selectedCategoryId = catId
                        screen = AppScreen.CATEGORY
                    },
                    onOpenImage = { product ->
                        if (hasProductImage(product)) fullScreenProduct = product
                    }
                )

                AppScreen.CATEGORY -> {
                    val cat = storeData.categories.firstOrNull { it.id == selectedCategoryId }
                    val catProducts = remember(storeData.products, selectedCategoryId) {
                        storeData.products.filter { it.categoryId == selectedCategoryId }
                    }
                    CategoryProductsView(
                        category = cat,
                        products = catProducts,
                        accent = accent,
                        layoutMode = layoutMode,
                        fontScale = fontScale,
                        isArabic = isArabic,
                        onOpenImage = { product ->
                            if (hasProductImage(product)) fullScreenProduct = product
                        }
                    )
                }

                AppScreen.SETTINGS -> SettingsView(
                    isDark = isDark,
                    onToggleDark = onToggleDark,
                    accent = accent,
                    onSelectAccent = onSelectAccent,
                    layoutMode = layoutMode,
                    onSelectLayout = onSelectLayout,
                    fontScale = fontScale,
                    onSelectFontScale = onSelectFontScale,
                    isArabic = isArabic,
                    onToggleLanguage = onToggleLanguage,
                    autoSyncOnLaunch = autoSyncOnLaunch,
                    onToggleAutoSync = onToggleAutoSync,
                    lastSync = storeData.lastSync
                )

                AppScreen.ADMIN -> AdminView(
                    context = context,
                    data = storeData,
                    syncUrl = syncUrl,
                    isArabic = isArabic,
                    onSaveSyncUrl = {
                        onSaveSyncUrl(it)
                        val updated = storeData.copy(syncUrl = it.trim())
                        saveLocalStore(context, updated)
                        storeData = updated
                        statusMessage = if (isArabic) "تم حفظ رابط المزامنة" else "Sync URL saved"
                    },
                    onUpdateData = { updated, msg ->
                        saveLocalStore(context, updated)
                        storeData = updated
                        statusMessage = msg
                    }
                )
            }
        }
    }

    if (showPinDialog) {
        val focusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current

        LaunchedEffect(Unit) {
            delay(60)
            focusRequester.requestFocus()
            keyboardController?.show()
        }

        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(if (isArabic) "دخول الإدارة" else "Admin Access") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            pinInput = it
                            pinError = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        label = { Text(if (isArabic) "الرقم السري" else "PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    if (pinError) {
                        Text(
                            text = if (isArabic) "الرقم السري غير صحيح" else "Invalid PIN",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pinInput.trim() == ADMIN_PIN) {
                        keyboardController?.hide()
                        showPinDialog = false
                        screen = AppScreen.ADMIN
                    } else {
                        pinError = true
                    }
                }) {
                    Text(if (isArabic) "دخول" else "Enter")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    keyboardController?.hide()
                    showPinDialog = false
                }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    fullScreenProduct?.let { product ->
        if (hasProductImage(product)) {
            FullScreenImageDialog(
                product = product,
                isArabic = isArabic,
                onDismiss = { fullScreenProduct = null }
            )
        }
    }
}

@Composable
private fun HomeView(
    data: StoreData,
    accent: AccentPreset,
    layoutMode: LayoutMode,
    fontScale: FontScalePreset,
    isArabic: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenImage: (ProductItem) -> Unit
) {
    val filteredProducts = remember(data.products, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else data.products.filter { it.name.contains(q, ignoreCase = true) }
    }

    val productCountsByCat = remember(data.products) {
        data.products.groupingBy { it.categoryId }.eachCount()
    }

    val spacing = when (layoutMode) {
        LayoutMode.LIST -> 10.dp
        LayoutMode.GRID_2 -> 12.dp
        LayoutMode.GRID_3 -> 10.dp
        LayoutMode.GRID_4 -> 8.dp
        LayoutMode.GRID_5 -> 6.dp
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(layoutMode.columns),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = {
                    Text(if (isArabic) "ابحث باسم المنتج أو القسم..." else "Search product or category...")
                },
                singleLine = true
            )
        }

        if (searchQuery.isNotBlank()) {
            items(filteredProducts, key = { it.id }) { product ->
                ProductTile(
                    product = product,
                    accent = accent,
                    layoutMode = layoutMode,
                    fontScale = fontScale,
                    isArabic = isArabic,
                    onClick = { onOpenImage(product) }
                )
            }
        } else {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "الأقسام الرئيسية" else "Categories",
                        fontWeight = FontWeight.Bold,
                        fontSize = (17f * fontScale.factor).sp
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "${data.products.size} ${if (isArabic) "منتجات" else "items"}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            items(data.categories, key = { it.id }) { cat ->
                val count = productCountsByCat[cat.id] ?: 0
                CategoryTile(
                    category = cat,
                    count = count,
                    accent = accent,
                    layoutMode = layoutMode,
                    fontScale = fontScale,
                    isArabic = isArabic,
                    onClick = { onOpenCategory(cat.id) }
                )
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: CategoryItem,
    count: Int,
    accent: AccentPreset,
    layoutMode: LayoutMode,
    fontScale: FontScalePreset,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val tileColor = accent.color

    if (layoutMode == LayoutMode.LIST) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategorySquareBadge(name = category.name, tileColor = tileColor, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(category.name, fontWeight = FontWeight.Bold, fontSize = (16f * fontScale.factor).sp)
                    Text(
                        text = "${category.subcategories.size} ${if (isArabic) "أقسام" else "sub"} • $count ${if (isArabic) "منتجات" else "items"}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = tileColor)
            }
        }
    } else {
        val compact = layoutMode == LayoutMode.GRID_5
        val isTwoGrid = layoutMode == LayoutMode.GRID_2
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            shadowElevation = if (isTwoGrid) 2.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onClick)
        ) {
            Column(
                modifier = Modifier.padding(if (compact) 8.dp else if (isTwoGrid) 18.dp else 12.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(if (isTwoGrid) 14.dp else 8.dp)
            ) {
                CategorySquareBadge(
                    name = category.name,
                    tileColor = tileColor,
                    size = if (compact) 34.dp else if (isTwoGrid) 52.dp else 40.dp
                )
                Text(
                    text = category.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = ((if (compact) 11f else if (isTwoGrid) 16f else 13f) * fontScale.factor).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isTwoGrid)
                        "${category.subcategories.size} ${if (isArabic) "أقسام" else "sub"} • $count ${if (isArabic) "منتجات" else "items"}"
                    else
                        "$count",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = if (compact) 10.sp else 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CategorySquareBadge(
    name: String,
    tileColor: Color,
    size: Dp = 48.dp
) {
    val matchedIcon = remember(name) { categoryIconForNameOrNull(name) }

    Surface(
        color = tileColor,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (matchedIcon != null) {
                Icon(
                    imageVector = matchedIcon,
                    contentDescription = name,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.54f)
                )
            } else {
                val letter = name.trim().firstOrNull()?.toString() ?: "•"
                Text(
                    text = letter,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.40f).sp
                )
            }
        }
    }
}

private fun categoryIconForNameOrNull(name: String): ImageVector? {
    val n = name.lowercase(Locale.getDefault())
    return when {
        listOf("لعب", "ألعاب", "العاب", "اطفال", "أطفال", "دمية", "toy", "game").any { n.contains(it) } ->
            Icons.Outlined.SportsEsports
        n.contains("مخمر") -> Icons.Outlined.WaterDrop
        n.contains("بخاخ") -> Icons.Outlined.Air
        n.contains("زيت") -> Icons.Outlined.Opacity
        listOf("عطر", "عود", "بخور", "مسك", "perfume", "oud").any { n.contains(it) } ->
            Icons.Outlined.Spa
        listOf("سبح", "مسبح", "تسبيح", "rosary").any { n.contains(it) } ->
            Icons.Outlined.AccountTree
        listOf("ساع", "watch").any { n.contains(it) } ->
            Icons.Outlined.Watch
        listOf("خاتم", "مجوهرات", "ذهب", "فضة", "ring", "jewelry").any { n.contains(it) } ->
            Icons.Outlined.Diamond
        listOf("هدي", "هدايا", "تغليف", "gift").any { n.contains(it) } ->
            Icons.Outlined.CardGiftcard
        listOf("شنط", "حقيب", "محفظ", "bag").any { n.contains(it) } ->
            Icons.Outlined.WorkOutline
        listOf("نظار", "glass").any { n.contains(it) } ->
            Icons.Outlined.Visibility
        listOf("جوال", "موبايل", "إلكترون", "شاحن", "phone", "tech").any { n.contains(it) } ->
            Icons.Outlined.Devices
        listOf("ملابس", "ثوب", "عباي", "قماش", "wear").any { n.contains(it) } ->
            Icons.Outlined.Checkroom
        listOf("منزل", "بيت", "مطبخ", "ديكور", "home").any { n.contains(it) } ->
            Icons.Outlined.HomeWork
        else -> null
    }
}

@Composable
private fun CategoryProductsView(
    category: CategoryItem?,
    products: List<ProductItem>,
    accent: AccentPreset,
    layoutMode: LayoutMode,
    fontScale: FontScalePreset,
    isArabic: Boolean,
    onOpenImage: (ProductItem) -> Unit
) {
    val allLabel = if (isArabic) "الكل" else "All"
    val subs = remember(category, allLabel) {
        val list = mutableListOf(allLabel)
        category?.subcategories?.forEach { if (it.isNotBlank() && !list.contains(it)) list.add(it) }
        list
    }
    var selectedSub by remember(category?.id) { mutableStateOf(allLabel) }
    val shown = remember(products, selectedSub, allLabel) {
        if (selectedSub == allLabel) products else products.filter { it.subcategory == selectedSub }
    }

    val spacing = if (layoutMode == LayoutMode.LIST) 10.dp else 8.dp

    LazyVerticalGrid(
        columns = GridCells.Fixed(layoutMode.columns),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(category?.name ?: "", fontWeight = FontWeight.Bold, fontSize = (18f * fontScale.factor).sp)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "${shown.size} ${if (isArabic) "منتجات" else "items"}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(subs) { sub ->
                        val isSelected = sub == selectedSub
                        val autoIcon = if (sub == allLabel) {
                            Icons.Outlined.GridView
                        } else {
                            categoryIconForNameOrNull(sub) ?: categoryIconForNameOrNull(category?.name.orEmpty())
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) accent.color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) accent.color else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedSub = sub }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (autoIcon != null) {
                                    Icon(
                                        imageVector = autoIcon,
                                        contentDescription = null,
                                        tint = if (isSelected) accent.color else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = sub,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) accent.color else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
        items(shown, key = { it.id }) { product ->
            ProductTile(
                product = product,
                accent = accent,
                layoutMode = layoutMode,
                fontScale = fontScale,
                isArabic = isArabic,
                onClick = { onOpenImage(product) }
            )
        }
    }
}

private fun hasProductImage(product: ProductItem): Boolean =
    product.imageBase64.isNotBlank() || product.imageUrl.isNotBlank()

@Composable
private fun NoImagePlaceholder(isArabic: Boolean, compact: Boolean = false) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(6.dp)
    ) {
        Icon(
            Icons.Outlined.HideImage,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(if (compact) 18.dp else 26.dp)
        )
        Text(
            text = if (isArabic) "لا توجد صورة" else "No Image",
            fontSize = if (compact) 9.sp else 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun ProductTile(
    product: ProductItem,
    accent: AccentPreset,
    layoutMode: LayoutMode,
    fontScale: FontScalePreset,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val bitmap = remember(product.id, product.imageBase64) { decodeBase64Bitmap(product.imageBase64) }
    val canOpenImage = bitmap != null || product.imageUrl.isNotBlank()
    val isDozen = product.unit == "درزن"
    val labelText = if (isDozen) {
        if (isArabic) "سعر الدرزن" else "Dozen price"
    } else {
        if (isArabic) "سعر الحبة" else "Piece price"
    }
    val pieceLabelText = if (isArabic) "سعر الحبة" else "Piece price"
    val priceText = formatCleanPrice(product.price)
    val currencyText = if (isArabic) "ريال" else "SAR"
    val piecePriceText = if (isDozen && product.price > 0.0) formatCleanPrice(product.price / 12.0) else null

    val basePriceSp = (if (layoutMode == LayoutMode.LIST) 20f else if (layoutMode == LayoutMode.GRID_5) 13f else 18f) * fontScale.factor
    val piecePriceSp = (basePriceSp - 3f).coerceAtLeast(if (layoutMode == LayoutMode.GRID_5) 10f else 12f)

    val priceAnnotated = buildAnnotatedString {
        withStyle(SpanStyle(fontSize = (basePriceSp * 0.90f).sp, fontWeight = FontWeight.Bold)) {
            append("$labelText ")
        }
        withStyle(SpanStyle(fontSize = basePriceSp.sp, fontWeight = FontWeight.ExtraBold)) {
            append("$priceText $currencyText")
        }
    }

    if (layoutMode == LayoutMode.LIST) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .then(if (canOpenImage) Modifier.clickable(onClick = onClick) else Modifier)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(76.dp)
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = product.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            NoImagePlaceholder(isArabic = isArabic, compact = true)
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(product.name, fontWeight = FontWeight.Bold, fontSize = (18f * fontScale.factor).sp)
                    Spacer(Modifier.height(6.dp))
                    Text(text = priceAnnotated, color = accent.color)
                    if (piecePriceText != null) {
                        Text(
                            text = "$pieceLabelText $piecePriceText $currencyText",
                            fontSize = piecePriceSp.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent.color
                        )
                    }
                }
            }
        }
    } else {
        val compact = layoutMode == LayoutMode.GRID_5
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .then(if (canOpenImage) Modifier.clickable(onClick = onClick) else Modifier)
        ) {
            Column(modifier = Modifier.padding(if (compact) 4.dp else 8.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = product.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            NoImagePlaceholder(isArabic = isArabic, compact = compact)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = product.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = ((if (compact) 12f else 15f) * fontScale.factor).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = priceAnnotated,
                    color = accent.color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (piecePriceText != null) {
                    Text(
                        text = "$pieceLabelText $piecePriceText $currencyText",
                        fontSize = piecePriceSp.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent.color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FullScreenImageDialog(
    product: ProductItem,
    isArabic: Boolean,
    onDismiss: () -> Unit
) {
    val bitmap = remember(product.id, product.imageBase64) { decodeBase64Bitmap(product.imageBase64) }
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    val priceText = formatCleanPrice(product.price)
    val currencyText = if (isArabic) "ريال" else "SAR"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = product.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                if (scale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = "${product.name} • $priceText $currencyText (${product.unit})",
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 14.sp
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun SettingsView(
    isDark: Boolean,
    onToggleDark: (Boolean) -> Unit,
    accent: AccentPreset,
    onSelectAccent: (AccentPreset) -> Unit,
    layoutMode: LayoutMode,
    onSelectLayout: (LayoutMode) -> Unit,
    fontScale: FontScalePreset,
    onSelectFontScale: (FontScalePreset) -> Unit,
    isArabic: Boolean,
    onToggleLanguage: (Boolean) -> Unit,
    autoSyncOnLaunch: Boolean,
    onToggleAutoSync: (Boolean) -> Unit,
    lastSync: String
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onToggleDark(!isDark) }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            tint = accent.color
                        )
                        Text(
                            if (isArabic) "الوضع الداكن" else "Dark Mode",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isDark) (if (isArabic) "مفعّل" else "ON") else (if (isArabic) "فاتح" else "OFF"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onToggleLanguage(!isArabic) }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = accent.color)
                        Text(if (isArabic) "اللغة" else "Language", fontWeight = FontWeight.Bold)
                        Text(
                            if (isArabic) "العربية" else "English",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onToggleAutoSync(!autoSyncOnLaunch) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Sync, contentDescription = null, tint = accent.color)
                        Column {
                            Text(
                                text = if (isArabic) "التحديث التلقائي عند الفتح" else "Auto Sync on Launch",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic)
                                    "تحديث الأسعار في الخلفية عند فتح التطبيق"
                                else
                                    "Sync catalog in background on open",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Switch(
                        checked = autoSyncOnLaunch,
                        onCheckedChange = onToggleAutoSync
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(if (isArabic) "تعديل حجم الخط" else "Font Size", fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FontScalePreset.entries) { preset ->
                            FilterChip(
                                selected = preset == fontScale,
                                onClick = { onSelectFontScale(preset) },
                                label = { Text(if (isArabic) preset.arLabel else preset.enLabel) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(if (isArabic) "شكل العرض" else "Display Layout", fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LayoutMode.entries) { mode ->
                            FilterChip(
                                selected = mode == layoutMode,
                                onClick = { onSelectLayout(mode) },
                                label = { Text(if (isArabic) mode.arLabel else mode.enLabel) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(if (isArabic) "تخصيص الألوان" else "Accent Color", fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(AccentPreset.entries) { preset ->
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(preset.color)
                                    .clickable { onSelectAccent(preset) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (preset == accent) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(if (isArabic) "معلومات التطبيق والحقوق" else "App Info & Credits", fontWeight = FontWeight.Bold)
                    Text("${if (isArabic) "الإصدار" else "Version"}: v$APP_VERSION")
                    if (lastSync.isNotBlank()) {
                        Text("${if (isArabic) "آخر مزامنة" else "Last sync"}: $lastSync", fontSize = 12.sp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isArabic) "تعديل وتطوير أبو عبدالله" else "Modified & Developed by Abu Abdullah",
                            color = accent.color,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val uri = Uri.parse("https://wa.me/$WHATSAPP_PHONE_INTL")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (isArabic) "للتواصل" else "Contact",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                color = accent.color,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    WhatsAppGlyph(tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminView(
    context: Context,
    data: StoreData,
    syncUrl: String,
    isArabic: Boolean,
    onSaveSyncUrl: (String) -> Unit,
    onUpdateData: (StoreData, String) -> Unit
) {
    var urlText by remember(syncUrl) { mutableStateOf(syncUrl) }
    var categoryName by remember { mutableStateOf("") }
    val subInputs = remember { mutableStateListOf("عام") }

    var editingCat by remember { mutableStateOf<CategoryItem?>(null) }
    var editName by remember { mutableStateOf("") }
    var editSubsText by remember { mutableStateOf("") }
    var deletingCat by remember { mutableStateOf<CategoryItem?>(null) }

    var editingProduct by remember { mutableStateOf<ProductItem?>(null) }
    var editProdName by remember { mutableStateOf("") }
    var editProdPrice by remember { mutableStateOf("") }
    var editProdUnit by remember { mutableStateOf("حبة") }
    var editProdCatId by remember { mutableStateOf("") }
    var editProdSub by remember { mutableStateOf("عام") }

    var nameText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var selectedUnit by remember { mutableStateOf("حبة") }
    var selectedCatId by remember(data.categories) {
        mutableStateOf(data.categories.firstOrNull()?.id ?: "")
    }
    val activeCategory = data.categories.firstOrNull { it.id == selectedCatId }
    val activeSubs = remember(activeCategory) {
        val list = activeCategory?.subcategories?.filter { it.isNotBlank() }.orEmpty()
        if (list.isEmpty()) listOf("عام") else list
    }
    var selectedSub by remember(selectedCatId, activeSubs) {
        mutableStateOf(activeSubs.first())
    }
    var pickedBase64 by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            pickedBase64 = encodeUriToBase64Original(context, uri)
        }
    }

    val enteredPrice = priceText.toDoubleOrNull() ?: 0.0
    val previewPiecePrice = if (selectedUnit == "درزن" && enteredPrice > 0.0) {
        formatCleanPrice(enteredPrice / 12.0)
    } else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isArabic) "إعدادات المزامنة (GitHub Raw)" else "Sync URL", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = urlText,
                        onValueChange = { urlText = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(onClick = { onSaveSyncUrl(urlText) }) {
                        Text(if (isArabic) "حفظ الرابط" else "Save URL")
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isArabic) "إضافة قسم أو تصنيف جديد" else "Add Category", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = categoryName,
                        onValueChange = { categoryName = it },
                        label = { Text(if (isArabic) "اسم القسم الرئيسي" else "Category Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    subInputs.forEachIndexed { index, subValue ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = subValue,
                                onValueChange = { subInputs[index] = it },
                                label = {
                                    Text(if (isArabic) "تصنيف فرعي ${index + 1}" else "Subcategory ${index + 1}")
                                },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            if (subInputs.size > 1) {
                                IconButton(onClick = { subInputs.removeAt(index) }) {
                                    Icon(
                                        Icons.Default.RemoveCircleOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(onClick = { subInputs.add("") }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "إضافة تصنيف" else "Add Subcategory")
                    }

                    Button(
                        onClick = {
                            val cleanCat = categoryName.trim()
                            if (cleanCat.isBlank()) return@Button
                            val subs = subInputs.map { it.trim() }.filter { it.isNotEmpty() }.distinct().ifEmpty { listOf("عام") }
                            val existingIdx = data.categories.indexOfFirst { it.name == cleanCat }
                            val updatedCats = if (existingIdx >= 0) {
                                data.categories.toMutableList().apply {
                                    val old = this[existingIdx]
                                    val mergedSubs = (old.subcategories + subs).distinct()
                                    this[existingIdx] = old.copy(subcategories = mergedSubs)
                                }
                            } else {
                                data.categories + CategoryItem(
                                    id = "cat_${System.currentTimeMillis()}",
                                    name = cleanCat,
                                    subcategories = subs
                                )
                            }
                            val targetCat = updatedCats.first { it.name == cleanCat }
                            selectedCatId = targetCat.id
                            selectedSub = subs.first()
                            onUpdateData(
                                data.copy(categories = updatedCats),
                                if (isArabic) "تمت إضافة القسم والتصنيفات بنجاح" else "Category saved"
                            )
                            categoryName = ""
                            subInputs.clear()
                            subInputs.add("عام")
                        }
                    ) {
                        Text(if (isArabic) "إضافة القسم" else "Save Category")
                    }
                }
            }
        }

        if (data.categories.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isArabic) "الأقسام الحالية (${data.categories.size})" else "Categories (${data.categories.size})",
                            fontWeight = FontWeight.Bold
                        )
                        data.categories.forEach { cat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = cat.subcategories.joinToString(" • "),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row {
                                    IconButton(onClick = {
                                        editingCat = cat
                                        editName = cat.name
                                        editSubsText = cat.subcategories.joinToString(", ")
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { deletingCat = cat }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isArabic) "إضافة منتج جديد" else "Add Product", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = { nameText = it },
                        label = { Text(if (isArabic) "اسم المنتج" else "Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text(if (isArabic) "السعر" else "Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("حبة", "درزن").forEach { unit ->
                            FilterChip(
                                selected = selectedUnit == unit,
                                onClick = { selectedUnit = unit },
                                label = { Text(unit) }
                            )
                        }
                    }

                    if (previewPiecePrice != null) {
                        Text(
                            text = if (isArabic)
                                "سعر الحبة تلقائياً (÷12): $previewPiecePrice ريال"
                            else
                                "Auto piece price (÷12): $previewPiecePrice SAR",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = if (isArabic) "اختر القسم الرئيسي:" else "Category:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(data.categories, key = { it.id }) { cat ->
                            val chipIcon = categoryIconForNameOrNull(cat.name) ?: Icons.Outlined.Category
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = {
                                    selectedCatId = cat.id
                                    selectedSub = cat.subcategories.firstOrNull() ?: "عام"
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = chipIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(cat.name) }
                            )
                        }
                    }

                    Text(
                        text = if (isArabic) "اختر التصنيف الفرعي:" else "Subcategory:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(activeSubs) { sub ->
                            FilterChip(
                                selected = selectedSub == sub,
                                onClick = { selectedSub = sub },
                                label = { Text(sub) }
                            )
                        }
                    }

                    OutlinedButton(onClick = { imagePicker.launch("image/*") }) {
                        Icon(Icons.Default.Upload, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (pickedBase64.isNotEmpty())
                                (if (isArabic) "تم اختيار الصورة" else "Image selected")
                            else
                                (if (isArabic) "اختيار صورة (دقة أصلية)" else "Pick image")
                        )
                    }

                    Button(
                        onClick = {
                            val price = priceText.toDoubleOrNull() ?: 0.0
                            val catId = selectedCatId.ifBlank { data.categories.firstOrNull()?.id ?: "cat_default" }
                            if (nameText.isBlank()) return@Button
                            val subToSave = selectedSub.ifBlank {
                                data.categories.firstOrNull { it.id == catId }?.subcategories?.firstOrNull() ?: "عام"
                            }
                            val newProd = ProductItem(
                                id = "p_${System.currentTimeMillis()}",
                                categoryId = catId,
                                subcategory = subToSave,
                                name = nameText.trim(),
                                price = price,
                                unit = selectedUnit,
                                imageBase64 = pickedBase64
                            )
                            val updated = data.copy(products = data.products + newProd)
                            onUpdateData(
                                updated,
                                if (isArabic) "تم حفظ المنتج في ($subToSave)" else "Product saved"
                            )
                            nameText = ""
                            priceText = ""
                            pickedBase64 = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isArabic) "حفظ المنتج وتصدير products.json" else "Save & Export")
                    }
                }
            }
        }

        if (data.products.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (isArabic) "المنتجات الحالية (${data.products.size})" else "Products (${data.products.size})",
                            fontWeight = FontWeight.Bold
                        )
                        data.products.forEach { product ->
                            val catName = data.categories.firstOrNull { it.id == product.categoryId }?.name.orEmpty()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val unitPriceNote = if (product.unit == "درزن" && product.price > 0.0) {
                                        " • سعر الحبة: ${formatCleanPrice(product.price / 12.0)}"
                                    } else ""
                                    val locationText = if (catName.isNotBlank()) "$catName • ${product.subcategory}" else product.subcategory
                                    Text(
                                        "$locationText • ${product.unit} ${formatCleanPrice(product.price)} ${if (isArabic) "ريال" else "SAR"}$unitPriceNote",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingProduct = product
                                            editProdName = product.name
                                            editProdPrice = formatCleanPrice(product.price)
                                            editProdUnit = product.unit
                                            editProdCatId = product.categoryId.ifBlank {
                                                data.categories.firstOrNull()?.id.orEmpty()
                                            }
                                            val subs = data.categories.firstOrNull { it.id == editProdCatId }?.subcategories
                                                ?: listOf("عام")
                                            editProdSub = if (subs.contains(product.subcategory)) product.subcategory else subs.first()
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(
                                        onClick = {
                                            val updated = data.copy(products = data.products.filterNot { it.id == product.id })
                                            onUpdateData(
                                                updated,
                                                if (isArabic) "تم حذف المنتج" else "Product deleted"
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingProduct?.let { target ->
        val editCatSubs = remember(data.categories, editProdCatId) {
            val subs = data.categories.firstOrNull { it.id == editProdCatId }?.subcategories?.filter { it.isNotBlank() }.orEmpty()
            if (subs.isEmpty()) listOf("عام") else subs
        }

        AlertDialog(
            onDismissRequest = { editingProduct = null },
            title = { Text(if (isArabic) "تعديل أو نقل المنتج" else "Edit / Move Product") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editProdName,
                        onValueChange = { editProdName = it },
                        label = { Text(if (isArabic) "اسم المنتج" else "Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editProdPrice,
                        onValueChange = { editProdPrice = it },
                        label = { Text(if (isArabic) "السعر" else "Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("حبة", "درزن").forEach { unit ->
                            FilterChip(
                                selected = editProdUnit == unit,
                                onClick = { editProdUnit = unit },
                                label = { Text(unit) }
                            )
                        }
                    }
                    Text(
                        text = if (isArabic) "نقل إلى قسم:" else "Move to category:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(data.categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = editProdCatId == cat.id,
                                onClick = {
                                    editProdCatId = cat.id
                                    editProdSub = cat.subcategories.firstOrNull() ?: "عام"
                                },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                    Text(
                        text = if (isArabic) "التصنيف الفرعي:" else "Subcategory:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(editCatSubs) { sub ->
                            FilterChip(
                                selected = editProdSub == sub,
                                onClick = { editProdSub = sub },
                                label = { Text(sub) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cleanName = editProdName.trim()
                    if (cleanName.isNotEmpty()) {
                        val newPrice = editProdPrice.toDoubleOrNull() ?: target.price
                        val updatedProds = data.products.map { p ->
                            if (p.id == target.id) {
                                p.copy(
                                    name = cleanName,
                                    price = newPrice,
                                    unit = editProdUnit,
                                    categoryId = editProdCatId.ifBlank { p.categoryId },
                                    subcategory = editProdSub.ifBlank { "عام" }
                                )
                            } else p
                        }
                        onUpdateData(
                            data.copy(products = updatedProds),
                            if (isArabic) "تم تحديث المنتج" else "Product updated"
                        )
                    }
                    editingProduct = null
                }) {
                    Text(if (isArabic) "حفظ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingProduct = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    editingCat?.let { target ->
        AlertDialog(
            onDismissRequest = { editingCat = null },
            title = { Text(if (isArabic) "تعديل القسم" else "Edit Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text(if (isArabic) "اسم القسم" else "Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editSubsText,
                        onValueChange = { editSubsText = it },
                        label = { Text(if (isArabic) "التصنيفات الفرعية (مفصولة بفاصلة)" else "Subcategories") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cleanName = editName.trim()
                    if (cleanName.isNotEmpty()) {
                        val subs = editSubsText.split(",", "،")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinct()
                        val updatedCats = data.categories.map {
                            if (it.id == target.id) {
                                it.copy(name = cleanName, subcategories = subs.ifEmpty { listOf("عام") })
                            } else {
                                it
                            }
                        }
                        onUpdateData(
                            data.copy(categories = updatedCats),
                            if (isArabic) "تم تعديل القسم" else "Category updated"
                        )
                    }
                    editingCat = null
                }) {
                    Text(if (isArabic) "حفظ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCat = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    deletingCat?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingCat = null },
            title = { Text(if (isArabic) "حذف القسم" else "Delete Category") },
            text = {
                Text(
                    if (isArabic)
                        "سيتم حذف القسم «${target.name}» والمنتجات المرتبطة به."
                    else
                        "Delete «${target.name}» and its products?"
                )
            },
            confirmButton = {
                Button(onClick = {
                    val updatedCats = data.categories.filterNot { it.id == target.id }
                    val updatedProds = data.products.filterNot { it.categoryId == target.id }
                    if (selectedCatId == target.id) {
                        selectedCatId = updatedCats.firstOrNull()?.id ?: ""
                    }
                    onUpdateData(
                        data.copy(categories = updatedCats, products = updatedProds),
                        if (isArabic) "تم حذف القسم" else "Category deleted"
                    )
                    deletingCat = null
                }) {
                    Text(if (isArabic) "حذف" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCat = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

private fun encodeUriToBase64Original(context: Context, uri: Uri): String {
    return try {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return ""
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    } catch (_: Exception) {
        ""
    }
}

private fun decodeBase64Bitmap(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    val key = base64.hashCode()
    bitmapCache.get(key)?.let { return it }
    return try {
        val clean = base64.substringAfter("base64,", base64)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        if (decoded != null) {
            bitmapCache.put(key, decoded)
        }
        decoded
    } catch (_: Exception) {
        null
    }
}

private fun fetchText(urlString: String): String {
    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15000
        readTimeout = 15000
    }
    return conn.inputStream.bufferedReader().use { it.readText() }
}

private fun storeFile(context: Context): File =
    File(context.getExternalFilesDir(null), "products.json")

private fun saveLocalStore(context: Context, data: StoreData) {
    val root = JSONObject().apply {
        put("version", data.version)
        put("syncUrl", data.syncUrl)
        put("lastSync", data.lastSync)
        put("categories", JSONArray().apply {
            data.categories.forEach { cat ->
                put(JSONObject().apply {
                    put("id", cat.id)
                    put("name", cat.name)
                    put("subcategories", JSONArray(cat.subcategories))
                })
            }
        })
        put("products", JSONArray().apply {
            data.products.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("categoryId", p.categoryId)
                    put("subcategory", p.subcategory)
                    put("name", p.name)
                    put("price", p.price)
                    put("unit", p.unit)
                    put("imageBase64", p.imageBase64)
                    put("imageUrl", p.imageUrl)
                })
            }
        })
    }
    storeFile(context).writeText(root.toString(2))
}

private fun loadLocalStore(context: Context, defaultUrl: String): StoreData {
    val file = storeFile(context)
    if (!file.exists()) return StoreData(syncUrl = defaultUrl)
    return try {
        parseStoreJson(file.readText(), defaultUrl)
    } catch (_: Exception) {
        StoreData(syncUrl = defaultUrl)
    }
}

private fun parseStoreJson(raw: String, fallbackUrl: String): StoreData {
    val root = JSONObject(raw)
    val cats = mutableListOf<CategoryItem>()
    val catsArr = root.optJSONArray("categories") ?: JSONArray()
    for (i in 0 until catsArr.length()) {
        val o = catsArr.getJSONObject(i)
        val subs = mutableListOf<String>()
        val sArr = o.optJSONArray("subcategories") ?: JSONArray()
        for (j in 0 until sArr.length()) subs.add(sArr.optString(j))
        if (subs.isEmpty()) subs.add("عام")
        cats.add(CategoryItem(o.optString("id"), o.optString("name"), subs))
    }

    val prods = mutableListOf<ProductItem>()
    val prodsArr = root.optJSONArray("products") ?: JSONArray()
    for (i in 0 until prodsArr.length()) {
        val o = prodsArr.getJSONObject(i)
        prods.add(
            ProductItem(
                id = o.optString("id"),
                categoryId = o.optString("categoryId"),
                subcategory = o.optString("subcategory", "عام"),
                name = o.optString("name"),
                price = o.optDouble("price", 0.0),
                unit = o.optString("unit", "حبة"),
                imageBase64 = o.optString("imageBase64"),
                imageUrl = o.optString("imageUrl")
            )
        )
    }

    return StoreData(
        version = root.optString("version", APP_VERSION),
        syncUrl = root.optString("syncUrl").ifBlank { fallbackUrl },
        lastSync = root.optString("lastSync"),
        categories = cats,
        products = prods
    )
}
