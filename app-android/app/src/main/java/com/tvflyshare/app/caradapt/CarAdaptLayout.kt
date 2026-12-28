package com.tvflyshare.app.caradapt

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import com.tvflyshare.app.uiconfig.global.TvTheme
import com.tvflyshare.app.uiconfig.global.rememberWindowAdaptiveInfo

/**
 * 首页信息（顶部 Logo/WiFi/时间、磁贴区、右下角版本号）相对首页内容区的外边距。
 * 首页真实布局的唯一口径（参考线叠层已按用户要求移除）。
 */
@Composable
fun carAdaptHomePadding(): PaddingValues {
    val wide = rememberWindowAdaptiveInfo().isWideLayout
    return if (wide) {
        PaddingValues(
            horizontal = TvTheme.dimens.spacing3Xl,
            vertical = TvTheme.dimens.spacing2Xl
        )
    } else {
        PaddingValues(
            horizontal = TvTheme.dimens.spacingXl,
            vertical = TvTheme.dimens.spacingXl
        )
    }
}
