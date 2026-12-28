package com.tvflyshare.app.uiconfig.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.tvflyshare.app.uiconfig.global.TvTheme

/**
 * 车机留白开启时，MainActivity 已铺唯一一层渐变（铺整屏，或随「背景跟着一起收」只铺内容区）。
 * 各页再铺一层会在内容区顶部重新起算渐变，留白边界出现 2~3/255 的色差细线；
 * 通过这个局部开关让各页跳过内层渐变，由 MainActivity 那一层贯通。
 */
val LocalCarAdaptFullScreenBackground = compositionLocalOf { false }

/**
 * 车机留白开启时，给「叠在原页面之上的整页层」（目录选择器 overlay、全屏弹窗）用的不透明背景笔刷。
 *
 * 坐标以主内容区左上角为原点：
 * - 「背景跟着一起收」关闭时，主窗口渐变铺满整屏、从屏幕顶端起算；叠层从内容区顶端开始画，
 *   必须用带偏移的同一支笔刷才能和周围严丝合缝；
 * - 「背景跟着一起收」打开时，主窗口渐变本来就只在内容区，用默认渐变即可。
 */
val LocalCarAdaptOverlayBrush = compositionLocalOf<Brush?> { null }

/**
 * 全页统一背景 — 从上到下的极淡渐变
 *
 * 为什么渐变幅度必须很小：整屏高度的色差一旦拉大（每通道 > 约 15/255），
 * 8bit 量化会把它切成一个个约 14px 的色阶带，电视面板上会看到横穿屏幕的接缝，
 * 容易被误认为屏幕硬件有问题。颜色取值规则见 TvTheme.bgGradientTop 处注释。
 *
 * 不在此处统一加 statusBarsPadding/navigationBarsPadding：
 * 各页面已有自己的固定 padding 设计（如 HomeScreen top=48dp），硬加系统栏 padding 会导致内容偏下。
 * edge-to-edge 只让背景色延伸到系统栏区域消除黑边，内容 padding 交给各页面自己控制。
 *
 * @param opaqueOverlay 本层是否叠在另一个页面之上（如目录选择器 overlay、全屏弹窗）。
 * 车机留白开启时主背景由 MainActivity 统一铺、各页默认跳过内层渐变；
 * 叠层如果不铺自己的不透明背景，下层页面会透出来形成「两层画面」，
 * 因此叠层需要传 true，用与主内容区衔接的渐变把下层盖住。
 */
@Composable
fun TVBackground(
    modifier: Modifier = Modifier,
    opaqueOverlay: Boolean = false,
    content: @Composable () -> Unit,
) {
    val skipInnerGradient = LocalCarAdaptFullScreenBackground.current
    val defaultBrush = Brush.verticalGradient(
        colors = listOf(TvTheme.colors.bgGradientTop, TvTheme.colors.bgGradientBottom)
    )
    val backgroundModifier = when {
        !skipInnerGradient -> Modifier.background(defaultBrush)
        opaqueOverlay -> Modifier.background(LocalCarAdaptOverlayBrush.current ?: defaultBrush)
        else -> Modifier
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(backgroundModifier)
    ) {
        content()
    }
}
