package com.tvflyshare.app.caradapt

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable

/**
 * 车机显示适配用的"系统占用区"：状态栏/导航栏等系统栏 + 屏幕挖孔，不含输入法。
 *
 * 不用 WindowInsets.safeDrawing：它把输入法高度也算进去，弹出软键盘时会把整个内容区压扁。
 * 仅用于「显示信息」页上报给开发者做诊断参考；页面留白完全按用户校准的
 * 百分比计算（不再用系统占用区兜底，否则某些设备上会卡在状态栏高度调不下去）。
 */
@Composable
fun carAdaptSystemInsets(): WindowInsets =
    WindowInsets.systemBars.union(WindowInsets.displayCutout)
