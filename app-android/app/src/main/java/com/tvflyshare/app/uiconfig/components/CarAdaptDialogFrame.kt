package com.tvflyshare.app.uiconfig.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.DpSize
import com.tvflyshare.app.TVTransferApp
import com.tvflyshare.app.settings.CarAdaptConfig

/** 弹窗主内容区尺寸（已按车机四边留白内缩），供通用弹窗约束自身宽高，避免溢出到侧栏。 */
internal val LocalDialogContentSize = compositionLocalOf<DpSize?> { null }

/**
 * 读取车机显示适配配置（弹窗等独立窗口不在 MainActivity 的留白 Box 里，
 * 需要自己读配置来套用同样的四边留白）。
 */
@Composable
fun rememberCarAdaptConfig(): CarAdaptConfig {
    val app = LocalContext.current.applicationContext as TVTransferApp
    return app.settingsRepository.carAdaptFlow.collectAsState().value
}

/**
 * 弹窗内容容器：让独立窗口（Dialog）里的弹窗也遵守「车机显示适配」的四边留白。
 *
 * Dialog 有独立窗口，不经过 MainActivity 的内容区 padding，之前所有弹窗都按整屏居中/铺满，
 * 留白调大后会压到车机自带栏上。这里按与 MainActivity 相同的百分比公式把内容放进主内容区：
 * - 居中弹窗：在主内容区内居中；
 * - 全屏弹窗：内容铺满主内容区。
 * 留白关闭时只是个全屏 Box，行为与原来一致。
 *
 * @param onOutsideClick 点弹窗外空白处时的回调（居中弹窗用来替代 Dialog 自带的外部点击关闭：
 * 本容器铺满整窗后，Compose 的「点外部关闭」判定会失效，需要自己接住空白区点击；
 * 内容本身会拦截点击，不会误关）。传 null 表示不允许点外部关闭。
 */
@Composable
fun CarAdaptDialogFrame(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    onOutsideClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val config = rememberCarAdaptConfig()
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val insetsModifier = if (config.enabled) {
            Modifier.padding(
                start = maxWidth * (config.leftPercent / 100f),
                top = maxHeight * (config.topPercent / 100f),
                end = maxWidth * (config.rightPercent / 100f),
                bottom = maxHeight * (config.bottomPercent / 100f)
            )
        } else {
            Modifier
        }
        Box(
            modifier = modifier
                .fillMaxSize()
                .then(
                    if (onOutsideClick != null) {
                        Modifier.pointerInput(onOutsideClick) {
                            detectTapGestures(onTap = { onOutsideClick() })
                        }
                    } else {
                        Modifier
                    }
                )
                .then(insetsModifier),
            contentAlignment = contentAlignment
        ) {
            BoxWithConstraints(
                modifier = Modifier.pointerInput(Unit) {
                    detectTapGestures(onTap = {})
                },
                contentAlignment = contentAlignment
            ) {
                CompositionLocalProvider(
                    LocalDialogContentSize provides DpSize(maxWidth, maxHeight)
                ) {
                    content()
                }
            }
        }
    }
}
