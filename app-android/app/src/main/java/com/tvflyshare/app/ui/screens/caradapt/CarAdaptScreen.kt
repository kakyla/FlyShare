package com.tvflyshare.app.ui.screens.caradapt

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvflyshare.app.R
import com.tvflyshare.app.TVTransferApp
import com.tvflyshare.app.settings.CarAdaptConfig
import com.tvflyshare.app.settings.CarAdaptPresets
import com.tvflyshare.app.settings.formatCarAdaptPercent
import com.tvflyshare.app.ui.screens.settings.SettingToggleItem
import com.tvflyshare.app.uiconfig.components.ScreenScaffold
import com.tvflyshare.app.uiconfig.components.TVBackground
import com.tvflyshare.app.uiconfig.components.TvButton
import com.tvflyshare.app.uiconfig.global.TvTheme
import com.tvflyshare.app.uiconfig.global.WindowWidthClass

/**
 * 车机显示适配校准页。
 *
 * 与其它设置页同一套普通版式：顶栏在屏幕最上方，内容从顶部自上而下依次排列（整页可滚动），
 * 不再用贴底的半屏面板。
 *
 * 与其它页面一样参与车机留白和「背景跟着一起收」：进入本页不会整页跳到全屏；
 * 调大/调小某一边留白时，页面本身跟着内容区实时变化，直接对照车机屏幕看有没有被挡住。
 * 已按用户要求去掉橙色参考线叠层，页面就是纯设置页。
 */
@Composable
fun CarAdaptScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember { (context.applicationContext as TVTransferApp).settingsRepository }
    val config by repository.carAdaptFlow.collectAsStateWithLifecycle()

    // 按仓库当前值做增量（而不是用本次重组捕获的旧 config），
    // 长按连发时即便多次回调挤在同一帧里也不会丢步或回跳。
    val onStep = { side: AdaptSide, delta: Float ->
        val current = repository.carAdaptFlow.value
        val max = CarAdaptPresets.MAX_PERCENT
        val adjust = { value: Float -> (value + delta).coerceIn(0f, max) }
        repository.updateCarAdaptInsets(
            leftPercent = if (side == AdaptSide.LEFT) adjust(current.leftPercent) else current.leftPercent,
            topPercent = if (side == AdaptSide.TOP) adjust(current.topPercent) else current.topPercent,
            rightPercent = if (side == AdaptSide.RIGHT) adjust(current.rightPercent) else current.rightPercent,
            bottomPercent = if (side == AdaptSide.BOTTOM) adjust(current.bottomPercent) else current.bottomPercent
        )
    }

    TVBackground {
        ScreenScaffold(
            title = stringResource(id = R.string.car_adapt_title),
            showBack = true,
            onBack = onBack,
            bodyTopPadding = TvTheme.dimens.spacingMd,
        ) { windowInfo ->
            val compact = windowInfo.widthClass == WindowWidthClass.COMPACT
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(TvTheme.dimens.listItemSpacing)
            ) {
                SettingToggleItem(
                    title = stringResource(id = R.string.car_adapt_switch_title),
                    desc = stringResource(
                        id = if (config.enabled) R.string.car_adapt_switch_desc_on
                        else R.string.car_adapt_switch_desc_off
                    ),
                    checked = config.enabled,
                    compact = compact,
                    onCheckedChange = { repository.setCarAdaptEnabled(it) }
                )
                if (config.enabled) {
                    SettingToggleItem(
                        title = stringResource(id = R.string.car_adapt_bg_shrink_title),
                        desc = stringResource(id = R.string.car_adapt_bg_shrink_desc),
                        checked = config.shrinkBackground,
                        compact = compact,
                        onCheckedChange = { repository.setCarAdaptShrinkBackground(it) }
                    )
                    SettingToggleItem(
                        title = stringResource(id = R.string.car_adapt_hide_home_info_title),
                        desc = stringResource(id = R.string.car_adapt_hide_home_info_desc),
                        checked = config.hideHomeInfo,
                        compact = compact,
                        onCheckedChange = { repository.setCarAdaptHideHomeInfo(it) }
                    )
                    InsetsAdjustPanel(
                        config = config,
                        twoColumns = windowInfo.widthClass != WindowWidthClass.COMPACT &&
                            windowInfo.widthDp >= TvTheme.carAdaptTwoColumnMinWidthDp,
                        onStep = onStep
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(TvTheme.dimens.spacingMd)
                    ) {
                        TvButton(
                            text = stringResource(id = R.string.car_adapt_reset),
                            onClick = { repository.resetCarAdaptInsets() }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(TvTheme.dimens.spacingMd))
            }
        }
    }
}

/** 可调整的四条边。 */
private enum class AdaptSide { TOP, LEFT, RIGHT, BOTTOM }

/**
 * 四边留白调整区：每个方向一组，方向文字与 − 百分比 + 同一行紧挨在一起；
 * 宽屏（宽 ≥ [TvTheme.carAdaptTwoColumnMinWidthDp]）排成两行两列：第一行 上边留白｜下边留白，第二行 左边留白｜右边留白；
 * 窄屏保持一列四组。
 * 每次点按走一个步长（0.1%），按住 − / + 约 350ms 后自动连发并逐步加速。
 */
@Composable
private fun InsetsAdjustPanel(
    config: CarAdaptConfig,
    twoColumns: Boolean,
    onStep: (AdaptSide, Float) -> Unit
) {
    val step = CarAdaptPresets.STEP_PERCENT

    val topCell: @Composable () -> Unit = {
        AdjustCell(
            label = stringResource(id = R.string.car_adapt_side_top),
            percent = config.topPercent,
            onMinus = { onStep(AdaptSide.TOP, -step) },
            onPlus = { onStep(AdaptSide.TOP, step) }
        )
    }
    val leftCell: @Composable () -> Unit = {
        AdjustCell(
            label = stringResource(id = R.string.car_adapt_side_left),
            percent = config.leftPercent,
            onMinus = { onStep(AdaptSide.LEFT, -step) },
            onPlus = { onStep(AdaptSide.LEFT, step) }
        )
    }
    val rightCell: @Composable () -> Unit = {
        AdjustCell(
            label = stringResource(id = R.string.car_adapt_side_right),
            percent = config.rightPercent,
            onMinus = { onStep(AdaptSide.RIGHT, -step) },
            onPlus = { onStep(AdaptSide.RIGHT, step) }
        )
    }
    val bottomCell: @Composable () -> Unit = {
        AdjustCell(
            label = stringResource(id = R.string.car_adapt_side_bottom),
            percent = config.bottomPercent,
            onMinus = { onStep(AdaptSide.BOTTOM, -step) },
            onPlus = { onStep(AdaptSide.BOTTOM, step) }
        )
    }

    if (twoColumns) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(TvTheme.dimens.spacingSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TvTheme.dimens.spacingSm)
            ) {
                Box(modifier = Modifier.weight(1f)) { topCell() }
                Box(modifier = Modifier.weight(1f)) { bottomCell() }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TvTheme.dimens.spacingSm)
            ) {
                Box(modifier = Modifier.weight(1f)) { leftCell() }
                Box(modifier = Modifier.weight(1f)) { rightCell() }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(TvTheme.dimens.spacingSm)
        ) {
            topCell()
            leftCell()
            rightCell()
            bottomCell()
        }
    }
}

/**
 * 单个方向的调整组：方向文字与 − / 百分比 / + 同一行、左对齐紧挨在一起。
 */
@Composable
private fun AdjustCell(
    label: String,
    percent: Float,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stepButtonWidth = TvTheme.dimens.iconSizeXl
    val percentWidth = TvTheme.dimens.headerTimeWidth
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TvTheme.dimens.radiusMd))
            .background(TvTheme.colors.surface)
            .padding(
                horizontal = TvTheme.dimens.spacingMd,
                vertical = TvTheme.dimens.spacingSm
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TvTheme.dimens.spacingSm)
    ) {
        Text(
            text = label,
            color = TvTheme.colors.textPrimary,
            fontSize = TvTheme.dimens.fontCol1Text,
            fontWeight = FontWeight.Medium
        )
        TvButton(
            text = stringResource(id = R.string.car_adapt_btn_minus),
            onClick = onMinus,
            enabled = percent > 0f,
            modifier = Modifier.width(stepButtonWidth),
            horizontalPadding = TvTheme.dimens.spacingSm,
            verticalPadding = TvTheme.dimens.spacingSm,
            repeatOnHold = true
        )
        Text(
            text = formatCarAdaptPercent(percent),
            color = TvTheme.colors.textPrimary,
            fontSize = TvTheme.dimens.fontBody,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.width(percentWidth)
        )
        TvButton(
            text = stringResource(id = R.string.car_adapt_btn_plus),
            onClick = onPlus,
            enabled = percent < CarAdaptPresets.MAX_PERCENT,
            modifier = Modifier.width(stepButtonWidth),
            horizontalPadding = TvTheme.dimens.spacingSm,
            verticalPadding = TvTheme.dimens.spacingSm,
            repeatOnHold = true
        )
    }
}
