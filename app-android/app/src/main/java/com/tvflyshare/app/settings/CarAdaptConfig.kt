package com.tvflyshare.app.settings

import java.util.Locale
import kotlin.math.roundToInt

/**
 * 车机/电视 边缘防遮挡参数表。
 *
 * 留白按屏幕宽高的百分比记录，不写死像素：换分辨率、横竖屏切换后按新尺寸自动换算。
 * 默认四边全为 0（不内缩）；用户按实际遮挡情况自己调，不预置任何车型数值。
 */
object CarAdaptPresets {
    /** 单边最大留白百分比，防止手滑把可用区域拖没。 */
    const val MAX_PERCENT = 25f

    /** 每次微调的步长（0.1 个百分点）。 */
    const val STEP_PERCENT = 0.1f

    /** 把任意浮点百分比规整到 0.1 的步点上。 */
    fun snap(value: Float): Float =
        ((value / STEP_PERCENT).roundToInt() * STEP_PERCENT).coerceIn(0f, MAX_PERCENT)
}

/** 界面展示用：整数百分比不带小数点，非整数显示一位小数，例如 0% / 0.1% / 16% / 16.5%。 */
fun formatCarAdaptPercent(value: Float): String {
    val snapped = CarAdaptPresets.snap(value)
    return if (snapped % 1f == 0f) {
        "${snapped.toInt()}%"
    } else {
        String.format(Locale.US, "%.1f%%", snapped)
    }
}

/** 显示信息短码用：整数百分比不带小数点，非整数显示一位小数，例如 0 / 0.1 / 16 / 16.5。 */
fun formatCarAdaptCodePercent(value: Float): String {
    val snapped = CarAdaptPresets.snap(value)
    return if (snapped % 1f == 0f) {
        snapped.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", snapped)
    }
}

/**
 * 车机显示适配配置。
 * 百分比均为 0..[CarAdaptPresets.MAX_PERCENT]、按 0.1 个百分点对齐的浮点数，
 * 表示该边从屏幕边缘向内收多少；默认全 0，步长固定 0.1%。
 */
data class CarAdaptConfig(
    val enabled: Boolean = false,
    val leftPercent: Float = 0f,
    val topPercent: Float = 0f,
    val rightPercent: Float = 0f,
    val bottomPercent: Float = 0f,
    /** 背景是否也跟着留白往里收（默认开：开启总开关时背景只铺内容区；关掉则背景铺满全屏）。 */
    val shrinkBackground: Boolean = true,
    /** 是否隐藏首页 Logo、WiFi、时间、版本号，只留磁贴（默认关）。 */
    val hideHomeInfo: Boolean = false,
    /** 首次运行提示是否已处理（点过"开启并调整"或"不用"；手动开关过车机适配也算）；为 true 后不再提示。 */
    val promptDismissed: Boolean = false
)
