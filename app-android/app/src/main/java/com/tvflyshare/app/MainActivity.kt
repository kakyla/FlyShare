package com.tvflyshare.app

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.Surface
import com.tvflyshare.app.uiconfig.components.LocalCarAdaptFullScreenBackground
import com.tvflyshare.app.uiconfig.components.LocalCarAdaptOverlayBrush
import com.tvflyshare.app.uiconfig.components.TvConfirmDialog
import com.tvflyshare.app.uiconfig.components.GlobalToastHost
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.tvflyshare.app.service.TransferForegroundService
import com.tvflyshare.app.ui.navigation.TVTransferNavHost
import com.tvflyshare.app.uiconfig.global.AdaptiveContentSize
import com.tvflyshare.app.uiconfig.global.LocalAdaptiveContentSize
import com.tvflyshare.app.uiconfig.global.TVTransferAssistantTheme
import com.tvflyshare.app.util.PermissionManager
import com.tvflyshare.app.util.StoragePermissionUtils

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import com.tvflyshare.app.uiconfig.global.TvTheme

class MainActivity : ComponentActivity() {

    companion object {
        /** 后台传输通知上的「停止后台传输」按钮带此标记。 */
        const val EXTRA_STOP_BACKGROUND = "com.tvflyshare.app.extra.STOP_BACKGROUND"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleStopBackground(intent)

        val isTv = isTvDevice()

        // TV 设备锁横屏：符合 Android TV 官方清单（TV 屏固定横屏，需显式声明），且永远不读用户设置。
        // 非 TV 设备（手机/平板/车机）按「屏幕方向」设置锁定/跟随：
        //   LANDSCAPE 锁横屏 / PORTRAIT 锁竖屏 / AUTO 跟随传感器（即原默认行为）。
        // 启动时即应用一次（避免首帧闪一下），之后由下面的 LaunchedEffect 在设置变更时即时生效。
        applyScreenOrientation(isTv, (application as TVTransferApp).settingsRepository.getScreenOrientation())

        // 启用 edge-to-edge：让内容延伸到状态栏和导航栏区域，消除手机黑边。
        // 电视无系统栏，调用无副作用；但为语义清晰，仅非 TV 设备启用。
        if (!isTv) {
            enableEdgeToEdge()
        }

        // 初始化统一权限管理器（必须在 setContent 之前）
        PermissionManager.init(this)

        // 已经不需要在这里提前申请了，交给 Compose Navigation 的 Splash 路由去处理
        // StoragePermissionUtils.getStorageDir(this) 等操作会在授权完成后再进行

        setContent {
            val app = application as TVTransferApp
            val currentTheme by app.settingsRepository.themeFlow.collectAsStateWithLifecycle()
            val screenOrientation by app.settingsRepository.screenOrientationFlow.collectAsStateWithLifecycle()
            val carAdapt by app.settingsRepository.carAdaptFlow.collectAsStateWithLifecycle()
            var showCarPrompt by remember { mutableStateOf(false) }

            // 屏幕方向：用户在设置页改「屏幕方向」后即时生效（无需重启 App）。
            // TV 设备始终走横屏，此分支直接跳过（applyScreenOrientation 内部已判 isTv）。
            LaunchedEffect(screenOrientation) {
                applyScreenOrientation(isTv, screenOrientation)
            }

            TVTransferAssistantTheme(themeName = currentTheme) {
                // 屏幕等比缩放（唯一公式见 TvTheme.uiDensityScale）
                // 电视短边 600dp ≥ BASE_WIDTH_DP → scale=1.0，不缩放（零变化）。
                // 手机短边约 480dp → scale≈1.0，基本不缩放（字体保持原始大小）。
                // 超宽低密度车机（如 2880×1080 被按 160dpi 上报 → 逻辑短边 1080dp）：
                // 按比例放大密度把逻辑短边压回 540dp（等效 320dpi、1440×540dp），
                // 否则字号/图标仍是固定 dp 值，在超大逻辑画布上只占一点，磁贴被拉得巨大。
                // 用 smallestScreenWidthDp（短边）：不管横屏竖屏都取最小值，
                // 避免手机横屏时 screenWidthDp 变大导致不缩放的问题。
                //
                // 只缩 density（控制 dp→px），不缩 fontScale：
                // original.fontScale 已包含用户系统字号设置（如"大字号"1.3），
                // 若再乘 scale 会导致字号叠加放大，可能撑爆布局。保留用户字号偏好即可。
                val configuration = LocalConfiguration.current
                val smallestWidthDp = configuration.smallestScreenWidthDp.toFloat()
                // 【顶部安全区仅在竖屏生效】横屏时状态栏在侧边、内容不从顶部被遮挡，
                // 再压一段顶部内缩只会白掉一条，且横屏本就靠窗口宽度分档布局。
                // 电视无系统栏、且未启用 edge-to-edge，保持原样（零变化）。
                val isPortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT
                val applyTopInset = !isTv && isPortrait
                val displayMetrics = androidx.compose.ui.platform.LocalContext.current.resources.displayMetrics
                val scale = TvTheme.uiDensityScale(
                    smallestWidthDp = smallestWidthDp,
                    widthPx = displayMetrics.widthPixels,
                    heightPx = displayMetrics.heightPixels
                )

                val original = LocalDensity.current
                val scaledDensity = Density(
                    density = original.density * scale,
                    fontScale = original.fontScale,
                )
                CompositionLocalProvider(LocalDensity provides scaledDensity) {
                    // 车机留白生效后，渐变统一由 MainActivity 铺唯一一层：
                    // - 默认铺整屏，外圈也是同一条渐变，不留黑边；
                    // - 打开「背景跟着一起收」时只铺留白后的内容区，外圈露出车机自己的底色。
                    // 各页 TVBackground 通过 LocalCarAdaptFullScreenBackground 跳过内层渐变，
                    // 保证任何情况下都不会在留白边界出现两层渐变相错的色差细线。
                    // 校准页与其它页面完全一致：同样按留白内缩、同样受「背景跟着一起收」控制，
                    // 不会因为进入校准页就整页跳到全屏（已去掉参考线叠层）。
                    val shrinkBackground = carAdapt.enabled && carAdapt.shrinkBackground
                    val gradientBackground = Modifier.background(
                        brush = Brush.verticalGradient(
                            colors = listOf(TvTheme.colors.bgGradientTop, TvTheme.colors.bgGradientBottom)
                        )
                    )
                    CompositionLocalProvider(LocalCarAdaptFullScreenBackground provides carAdapt.enabled) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = Color.Transparent,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (shrinkBackground) Modifier else gradientBackground)
                            ) {
                                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                    // 【车机显示适配】按屏幕宽高的百分比留白（0~25%），完全由用户校准值决定；
                                    // 系统上报占用区只用于「显示信息」页诊断，不再参与留白兜底
                                    // （否则上边会被状态栏高度卡住调不下去）。
                                    // 字体/图标大小不变，布局按原有弹性规则重排；背景是否一起收由上方开关决定。
                                    val contentModifier = if (carAdapt.enabled) {
                                        // 留白完全由用户校准的百分比决定（0~25%），不再被系统上报的占用区兜底：
                                        // 系统占用区在 MuMu/手机上会把上边卡在状态栏高度（约 3.5%），
                                        // 导致再往下调没有反应、顶部总留一条边。
                                        val left = maxWidth * (carAdapt.leftPercent / 100f)
                                        val top = maxHeight * (carAdapt.topPercent / 100f)
                                        val right = maxWidth * (carAdapt.rightPercent / 100f)
                                        val bottom = maxHeight * (carAdapt.bottomPercent / 100f)
                                        Modifier
                                            .fillMaxSize()
                                            .padding(start = left, top = top, end = right, bottom = bottom)
                                    } else if (!carAdapt.enabled && applyTopInset) {
                                        // 【竖屏顶部安全区】edge-to-edge 下内容默认从 y=0 起画，
                                        // 手机竖屏会被刘海/挖孔或状态栏遮住顶部标题文字。
                                        // 竖屏时把全部页面（含 TopBar 与各页自绘顶栏）统一压到状态栏/刘海下方，
                                        // 背景渐变仍由各页 TVBackground 全屏铺满，只下移内容不下移背景。
                                        // 只取 Top，不侵入底部（底部导航/手势条不在本次范围）。
                                        Modifier
                                            .fillMaxSize()
                                            .windowInsetsPadding(
                                                WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
                                            )
                                    } else {
                                        Modifier.fillMaxSize()
                                    }
                                    // 叠在原页面上的整页层（目录选择器 overlay、全屏弹窗）需要自己铺不透明背景，
                                    // 否则车机留白开启时各页跳过内层渐变，下层页面会透出来形成「两层画面」。
                                    // 这支笔刷按主内容区左上角为原点取到与 MainActivity 主背景完全一致的
                                    // 渐变（铺满整屏时做纵向偏移衔接，背景跟着一起收时用默认渐变）。
                                    val overlayBrush: Brush? = if (carAdapt.enabled) {
                                        val gradientColors = listOf(TvTheme.colors.bgGradientTop, TvTheme.colors.bgGradientBottom)
                                        if (shrinkBackground) {
                                            Brush.verticalGradient(colors = gradientColors)
                                        } else {
                                            val topPx = with(LocalDensity.current) {
                                                (maxHeight * (carAdapt.topPercent / 100f)).toPx()
                                            }
                                            val screenHeightPx = constraints.maxHeight.toFloat()
                                            Brush.verticalGradient(
                                                colors = gradientColors,
                                                startY = -topPx,
                                                endY = (screenHeightPx - topPx).coerceAtLeast(1f)
                                            )
                                        }
                                    } else {
                                        null
                                    }
                                    // 车机留白后主内容区的实际可用尺寸：交给各页面做自适应分档，
                                    // 否则留白调大后页面仍按整屏宽度挑四列网格/两栏布局，内容会被挤坏。
                                    val adaptiveContentSize: AdaptiveContentSize? = if (carAdapt.enabled) {
                                        AdaptiveContentSize(
                                            widthDp = (maxWidth * (1f - (carAdapt.leftPercent + carAdapt.rightPercent) / 100f))
                                                .coerceAtLeast(0.dp).value,
                                            heightDp = (maxHeight * (1f - (carAdapt.topPercent + carAdapt.bottomPercent) / 100f))
                                                .coerceAtLeast(0.dp).value
                                        )
                                    } else {
                                        null
                                    }
                                    Box(
                                        modifier = contentModifier
                                            .then(if (shrinkBackground) gradientBackground else Modifier)
                                    ) {
                                        CompositionLocalProvider(
                                            LocalCarAdaptOverlayBrush provides overlayBrush,
                                            LocalAdaptiveContentSize provides adaptiveContentSize
                                        ) {
                                            TVTransferNavHost()
                                            // Toast 作为浮层，与内容一起内缩，避免被车机栏盖住
                                            GlobalToastHost()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 首次进入近似车机的超宽屏（横屏、大屏、长宽比 2.5~2.8）时问一句，不默默改界面。
                // 只在第一次运行时提示：用户点"开启并调整"或"不用"都记为已处理（promptDismissed），
                // 之后启动/旋转不再弹出；已开启或手动开关过的设备也不会弹。
                // 以 configuration 为 key：本 Activity 声明了 configChanges，旋转不会重建，必须随配置变化重判。
                LaunchedEffect(configuration) {
                    if (!showCarPrompt &&
                        !carAdapt.enabled && !carAdapt.promptDismissed &&
                        isLikelyCarWideScreen(configuration, isTv)
                    ) {
                        showCarPrompt = true
                    }
                }
                if (showCarPrompt) {
                    TvConfirmDialog(
                        title = stringResource(id = R.string.car_adapt_prompt_title),
                        message = stringResource(id = R.string.car_adapt_prompt_message),
                        confirmText = stringResource(id = R.string.car_adapt_prompt_confirm),
                        cancelText = stringResource(id = R.string.car_adapt_prompt_cancel),
                        onConfirm = {
                            app.settingsRepository.setCarAdaptEnabled(true)
                            app.settingsRepository.setCarAdaptPromptDismissed(true)
                            showCarPrompt = false
                        },
                        onDismiss = {
                            app.settingsRepository.setCarAdaptPromptDismissed(true)
                            showCarPrompt = false
                        }
                    )
                }
            }
        }
    }

    /**
     * 是否像"带系统悬浮栏的宽屏车机"：只看屏幕形态，不认车型。
     * 同时满足：非电视、横屏、系统密度下短边 ≥480dp、长宽比 2.5~2.8（坦克 400 老款为 8:3≈2.67）。
     * 不再用 Configuration.screenWidthDp/screenHeightDp：它们扣掉了系统栏，
     * 有栏的设备会把 8:3 算成 2.9+ 而漏判；这里取整块屏幕的物理宽高。
     * 命中后只弹一次确认卡，用户点"不用"即永久不再提示。
     */
    private fun isLikelyCarWideScreen(configuration: Configuration, isTv: Boolean): Boolean {
        if (isTv) return false
        if (configuration.orientation != Configuration.ORIENTATION_LANDSCAPE) return false
        val dm = resources.displayMetrics
        val w = dm.widthPixels
        val h = dm.heightPixels
        if (w <= 0 || h <= 0) return false
        val shortSide = minOf(w, h)
        val longSide = maxOf(w, h)
        if (shortSide / dm.density < 480f) return false
        return longSide.toFloat() / shortSide.toFloat() in 2.5f..2.8f
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleStopBackground(intent)
    }

    /**
     * 通知上的「停止后台传输」：关掉设置开关并撤回前台状态。
     * 走 Activity 而不是后台 startService，避开 Android 8+ 后台服务限制；
     * 网页服务本身保留（页面还开着时本来就该在），退出页面后仍由 30 秒规则自动收掉。
     */
    private fun handleStopBackground(source: Intent?) {
        if (source?.getBooleanExtra(EXTRA_STOP_BACKGROUND, false) != true) return
        source.removeExtra(EXTRA_STOP_BACKGROUND)
        (application as? TVTransferApp)?.settingsRepository?.setNotificationEnabled(false)
        TransferForegroundService.setNotificationEnabled(this, false)
    }

    /** 判断当前设备是否为电视（用于决定是否启用 edge-to-edge 等） */
    private fun isTvDevice(): Boolean {
        return resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK ==
            Configuration.UI_MODE_TYPE_TELEVISION
    }

    /**
     * 按设备类型与设置应用屏幕方向。
     * - TV：永远横屏（Android TV 官方清单要求，且电视无法转竖屏）。
     * - 非 TV：LANDSCAPE 锁横屏 / PORTRAIT 锁竖屏 / 其余（含 AUTO）跟随传感器（即原默认行为）。
     */
    private fun applyScreenOrientation(isTv: Boolean, orientation: String) {
        if (isTv) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            return
        }
        requestedOrientation = when (orientation) {
            "LANDSCAPE" -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            "PORTRAIT" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}
