package com.tvflyshare.app.uiconfig.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.tvflyshare.app.uiconfig.global.TvTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** 长按自动重复：按住多久后开始连发、起始间隔、加速倍率、最快间隔。 */
private const val HOLD_REPEAT_DELAY_MS = 350L
private const val HOLD_REPEAT_START_INTERVAL_MS = 120L
private const val HOLD_REPEAT_ACCELERATE = 0.75f
private const val HOLD_REPEAT_MIN_INTERVAL_MS = 20L

/**
 * @param repeatOnHold 为 true 时支持「按住连续触发」：按住约 350ms 后开始按 onClick 连续步进，
 * 间隔从 120ms 逐步加速到最短 20ms（用于 − / + 等需要精细又不想点很多次的小步调整）。
 * 短按仍然只触发一次；长按松手时不会再多触发一次。
 */
@Composable
fun TvButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    horizontalPadding: Dp = TvTheme.dimens.spacingLg,
    verticalPadding: Dp = TvTheme.dimens.spacingSm,
    normalBgColor: Color = TvTheme.colors.surface,
    focusedBgColor: Color = TvTheme.colors.surfaceVariant,
    normalBorderColor: Color = TvTheme.colors.borderNormal,
    focusedBorderColor: Color = TvTheme.colors.focusBorder,
    textColor: Color = TvTheme.colors.textPrimary,
    repeatOnHold: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val currentOnClick by rememberUpdatedState(onClick)
    // 长按已经进入自动连发后，松手时 clickable 还会再触发一次 onClick，用这个标记把它吞掉
    var suppressReleaseClick by remember { mutableStateOf(false) }

    if (repeatOnHold) {
        LaunchedEffect(isPressed, enabled) {
            if (!isPressed || !enabled) return@LaunchedEffect
            suppressReleaseClick = false
            delay(HOLD_REPEAT_DELAY_MS)
            var intervalMs = HOLD_REPEAT_START_INTERVAL_MS
            while (isActive) {
                suppressReleaseClick = true
                currentOnClick()
                delay(intervalMs)
                intervalMs = (intervalMs * HOLD_REPEAT_ACCELERATE).toLong()
                    .coerceAtLeast(HOLD_REPEAT_MIN_INTERVAL_MS)
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(TvTheme.dimens.radiusMd))
            .background(normalBgColor)
            .clickable(
                // enabled=false 时不可点击也不可聚焦，D-pad 自动跳过（2026-10-04 审计新增）
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (repeatOnHold && suppressReleaseClick) {
                        suppressReleaseClick = false
                    } else {
                        onClick()
                    }
                }
            )
            .tvFocusStyle(
                interactionSource = interactionSource,
                shape = RoundedCornerShape(TvTheme.dimens.radiusMd),
                focusedBgColor = focusedBgColor,
                normalBgColor = normalBgColor,
                focusedBorderColor = focusedBorderColor,
                normalBorderColor = normalBorderColor
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding)
    ) {
        Text(
            text = text,
            // 禁用态用次要文字色，与全局 Toast/说明文字的既定层级一致
            color = if (enabled) textColor else TvTheme.colors.textSecondary,
            fontSize = TvTheme.dimens.fontBody
        )
    }
}
