package com.example.taptalk.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 10가지 디자인 시안 중 주요 테마 선택 옵션
 */
enum class AppTheme(
    val title: String,
    val subtitle: String,
    val badge: String,
    val accentColor: Color
) {
    MONOCHROME_DARK(
        title = "심플 모노크롬",
        subtitle = "단색 기반의 깔끔한 미니멀 다크",
        badge = "단색",
        accentColor = MonoPrimary
    ),
    VEGAS_GOLD(
        title = "라스베가스 골드",
        subtitle = "이전 영어 스터디 앱 계승 (3D 골드 & 딥 퍼플)",
        badge = "골드",
        accentColor = VegasGold
    ),
    MINIMAL_SLATE(
        title = "모던 슬레이트 미니멀",
        subtitle = "고대비 슬레이트 & 스카이블루",
        badge = "슬레이트",
        accentColor = MinimalSkyBlue
    ),
    CYBERPUNK(
        title = "사이버펑크 2077 HUD",
        subtitle = "휴대용 게임기 전용 네온 시안 & 핑크",
        badge = "사이버",
        accentColor = CyberCyan
    ),
    GLASSMORPHISM(
        title = "프로스트 글래스",
        subtitle = "반투명 아크릴 바이올렛",
        badge = "글래스",
        accentColor = GlassViolet
    ),
    NETFLIX_BLACK(
        title = "시네마틱 블랙",
        subtitle = "OLED 퓨어 블랙 & 시네마 레드",
        badge = "시네마",
        accentColor = CinemaRed
    )
}

object ThemeManager {
    private const val PREFS_NAME = "taptalk_theme_prefs"
    private const val KEY_THEME = "selected_app_theme_v2"
    private const val KEY_FONT_SCALE = "subtitle_font_scale"
    private const val KEY_BOTTOM_WORD_FONT_SCALE = "bottom_word_font_scale"

    // 기본 테마: 심플 모노크롬 (단색 미니멀)
    private val _currentTheme = MutableStateFlow(AppTheme.MONOCHROME_DARK)
    val currentTheme: StateFlow<AppTheme> = _currentTheme.asStateFlow()

    // 자막 폰트 크기 배율 (0.80f ~ 1.35f, 기본 1.0f = 100%)
    private val _fontScale = MutableStateFlow(1.0f)
    val fontScale: StateFlow<Float> = _fontScale.asStateFlow()

    // 하단 단어장 폰트 크기 배율 (0.65f ~ 1.25f, 기본 1.0f = 100%)
    private val _bottomWordFontScale = MutableStateFlow(1.0f)
    val bottomWordFontScale: StateFlow<Float> = _bottomWordFontScale.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedName = prefs.getString(KEY_THEME, AppTheme.MONOCHROME_DARK.name)
        val theme = runCatching { AppTheme.valueOf(savedName!!) }.getOrDefault(AppTheme.MONOCHROME_DARK)
        _currentTheme.value = theme

        val savedScale = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.80f, 1.35f)
        _fontScale.value = savedScale

        val savedBottomScale = prefs.getFloat(KEY_BOTTOM_WORD_FONT_SCALE, 1.0f).coerceIn(0.65f, 1.25f)
        _bottomWordFontScale.value = savedBottomScale
    }

    fun setTheme(context: Context, theme: AppTheme) {
        _currentTheme.value = theme
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, theme.name)
            .apply()
    }

    fun setFontScale(context: Context, scale: Float) {
        val clamped = scale.coerceIn(0.80f, 1.35f)
        _fontScale.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_FONT_SCALE, clamped)
            .apply()
    }

    fun setBottomWordFontScale(context: Context, scale: Float) {
        val clamped = scale.coerceIn(0.65f, 1.25f)
        _bottomWordFontScale.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_BOTTOM_WORD_FONT_SCALE, clamped)
            .apply()
    }

    fun getColorScheme(theme: AppTheme): ColorScheme {
        return when (theme) {
            AppTheme.MONOCHROME_DARK -> darkColorScheme(
                primary = MonoPrimary,
                onPrimary = MonoBackground,
                primaryContainer = Color(0xFF27272E),
                onPrimaryContainer = MonoPrimary,
                secondary = MonoSecondary,
                onSecondary = MonoBackground,
                secondaryContainer = Color(0xFF222228),
                onSecondaryContainer = MonoTertiary,
                tertiary = MonoTertiary,
                onTertiary = MonoBackground,
                tertiaryContainer = Color(0xFF27272E),
                onTertiaryContainer = MonoPrimary,
                background = MonoBackground,
                onBackground = MonoPrimary,
                surface = MonoSurface,
                onSurface = MonoPrimary,
                surfaceVariant = MonoCard,
                onSurfaceVariant = MonoSecondary,
                outline = Color(0xFF71717A),
                outlineVariant = MonoBorder
            )

            AppTheme.VEGAS_GOLD -> darkColorScheme(
                primary = VegasGold,
                onPrimary = VegasDarkBackground,
                primaryContainer = VegasGoldDark.copy(alpha = 0.35f),
                onPrimaryContainer = VegasGoldLight,
                secondary = VegasPurple,
                onSecondary = Color.White,
                secondaryContainer = VegasPurpleDark.copy(alpha = 0.4f),
                onSecondaryContainer = VegasPurpleLight,
                tertiary = NeonGreen,
                onTertiary = VegasDarkBackground,
                background = VegasDarkBackground,
                onBackground = Color.White,
                surface = VegasDarkSurface,
                onSurface = Color.White,
                surfaceVariant = VegasDarkCardSurface,
                onSurfaceVariant = Color(0xFFC0C0D4),
                outline = VegasGoldOutline,
                outlineVariant = Color(0xFF2E2E46)
            )

            AppTheme.MINIMAL_SLATE -> darkColorScheme(
                primary = MinimalSkyBlue,
                onPrimary = MinimalBackground,
                primaryContainer = Color(0xFF0F324D),
                onPrimaryContainer = Color(0xFFBAE6FD),
                secondary = MinimalMint,
                onSecondary = MinimalBackground,
                secondaryContainer = Color(0xFF0E3D2D),
                onSecondaryContainer = Color(0xFFA7F3D0),
                tertiary = MinimalAmber,
                onTertiary = MinimalBackground,
                background = MinimalBackground,
                onBackground = Color(0xFFF8FAFC),
                surface = MinimalSurface,
                onSurface = Color(0xFFF8FAFC),
                surfaceVariant = MinimalCard,
                onSurfaceVariant = Color(0xFF94A3B8),
                outline = MinimalBorder,
                outlineVariant = Color(0xFF1E2433)
            )

            AppTheme.CYBERPUNK -> darkColorScheme(
                primary = CyberCyan,
                onPrimary = CyberBackground,
                primaryContainer = Color(0xFF003844),
                onPrimaryContainer = Color(0xFFB3FBFF),
                secondary = CyberMagenta,
                onSecondary = Color.White,
                secondaryContainer = Color(0xFF4A0025),
                onSecondaryContainer = Color(0xFFFFB3D9),
                tertiary = CyberYellow,
                onTertiary = CyberBackground,
                background = CyberBackground,
                onBackground = Color.White,
                surface = CyberSurface,
                onSurface = Color.White,
                surfaceVariant = CyberCard,
                onSurfaceVariant = Color(0xFF9AB0D0),
                outline = Color(0xFF00838F),
                outlineVariant = Color(0xFF222B42)
            )

            AppTheme.GLASSMORPHISM -> darkColorScheme(
                primary = GlassViolet,
                onPrimary = GlassBackground,
                primaryContainer = Color(0xFF381564),
                onPrimaryContainer = Color(0xFFE9D5FF),
                secondary = GlassIndigo,
                onSecondary = Color.White,
                secondaryContainer = Color(0xFF1E1B4B),
                onSecondaryContainer = Color(0xFFC7D2FE),
                tertiary = GlassPink,
                onTertiary = Color.White,
                background = GlassBackground,
                onBackground = Color.White,
                surface = GlassSurface,
                onSurface = Color.White,
                surfaceVariant = GlassCard,
                onSurfaceVariant = Color(0xFFB8B3D9),
                outline = Color(0xFF4C4478),
                outlineVariant = Color(0xFF2D2750)
            )

            AppTheme.NETFLIX_BLACK -> darkColorScheme(
                primary = CinemaRed,
                onPrimary = Color.White,
                primaryContainer = Color(0xFF400508),
                onPrimaryContainer = Color(0xFFFFB3B8),
                secondary = CinemaSilver,
                onSecondary = CinemaBlack,
                secondaryContainer = Color(0xFF2B2B2B),
                onSecondaryContainer = Color.White,
                tertiary = Color(0xFFE50914),
                onTertiary = Color.White,
                background = CinemaBlack,
                onBackground = Color.White,
                surface = CinemaSurface,
                onSurface = Color.White,
                surfaceVariant = CinemaCard,
                onSurfaceVariant = Color(0xFFA0A0A0),
                outline = Color(0xFF333333),
                outlineVariant = Color(0xFF222222)
            )
        }
    }
}
