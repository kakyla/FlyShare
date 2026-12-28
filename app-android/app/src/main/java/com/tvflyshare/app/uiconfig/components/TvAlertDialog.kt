package com.tvflyshare.app.uiconfig.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.tvflyshare.app.uiconfig.global.rememberWindowHeightDp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.tvflyshare.app.R
import com.tvflyshare.app.uiconfig.global.TvTheme
import com.tvflyshare.app.uiconfig.global.applyTvDialogBlurEffect

@Composable
fun TvAlertDialog(
    title: String,
    text: String? = null,
    content: @Composable (() -> Unit)? = null,
    confirmText: String = stringResource(id = R.string.btn_confirm),
    dismissText: String? = stringResource(id = R.string.btn_cancel),
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmEnabled: Boolean = true,
    isDanger: Boolean = false,
    defaultFocusCancel: Boolean = false,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            window?.applyTvDialogBlurEffect()
        }

        // 用 CarAdaptDialogFrame 把居中的弹窗放进车机适配后的主内容区，点空白处关闭由它接管。
        CarAdaptDialogFrame(
            contentAlignment = Alignment.Center,
            onOutsideClick = onDismiss
        ) {
            // 对话框整体最大高度：不超过主内容区高度（CarAdaptDialogFrame 已按四边留白收窄）。
            // 常态内容远低于上限、不滚动；车机留白拉大导致内容区变矮时，挂 verticalScroll 兜底，
            // 保证底部按钮仍可滚动到，不会被高度上限裁掉。
            // 弹窗宽度：常态仍固定 dialogWidthLg（480dp），电视/平板上为居中定宽小窗；
            // 车机留白拉大时按主内容区宽高收窄，避免溢出到侧栏。
            val dialogContentSize = LocalDialogContentSize.current
            // 无条件取屏高兜底值：Composable 不能放在 ?: 的条件分支里；
            // 当前 CarAdaptDialogFrame 必提供 dialogContentSize，此值仅作未来移除包装时的防御。
            val fallbackHeightDp = rememberWindowHeightDp()
            val maxDialogHeight = dialogContentSize?.height ?: fallbackHeightDp.dp
            val dialogWidth = if (dialogContentSize != null) {
                TvTheme.dimens.dialogWidthLg.coerceAtMost(dialogContentSize.width)
            } else {
                TvTheme.dimens.dialogWidthLg
            }
            Column(
                modifier = Modifier
                    .width(dialogWidth)
                    .heightIn(max = maxDialogHeight)
                    .verticalScroll(rememberScrollState())
                    .border(TvTheme.dimens.borderNormal, TvTheme.colors.borderNormal, RoundedCornerShape(TvTheme.dimens.radiusLg))
                    .clip(RoundedCornerShape(TvTheme.dimens.radiusLg))
                    .background(TvTheme.colors.dialogBg)
                    .padding(TvTheme.dimens.spacingXl),
                horizontalAlignment = Alignment.Start
            ) {
            Text(
                text = title,
                color = if (isDanger) TvTheme.colors.brandError else TvTheme.colors.textPrimary,
                fontSize = TvTheme.dimens.fontTitle,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(TvTheme.dimens.spacingLg))

            // 常态内容远低于主内容区高度，固定完整显示、不滚动；
            // 车机留白过大时由外层 verticalScroll 兜底，按钮不会被裁掉。
            if (text != null) {
                Text(text, color = TvTheme.colors.textPrimary.copy(alpha = 0.9f), fontSize = TvTheme.dimens.fontCaption)
                Spacer(modifier = Modifier.height(TvTheme.dimens.spacingMd))
            }
            content?.invoke()

            Spacer(modifier = Modifier.height(TvTheme.dimens.spacingXl))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TvTheme.dimens.spacingMd, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (dismissText != null) {
                    val cancelInteraction = remember { MutableInteractionSource() }
                    val cancelFocusRequester = remember { FocusRequester() }
                    val cancelFocused by cancelInteraction.collectIsFocusedAsState()
                    // 高危确认默认聚焦「取消」（安全侧）：API22 焦点节点可能未挂载，包 try/catch 兜底
                    LaunchedEffect(defaultFocusCancel) {
                        if (defaultFocusCancel) {
                            try { cancelFocusRequester.requestFocus() } catch (e: IllegalStateException) {
                                // API22 焦点节点可能尚未挂载，忽略
                            }
                        }
                    }
                    val cancelBgColor = if (cancelFocused) TvTheme.colors.brandPrimary else TvTheme.colors.textPrimary.copy(alpha = 0.03f)
                    val cancelBorderColor = if (cancelFocused) TvTheme.colors.focusBorder else TvTheme.colors.borderNormal

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(TvTheme.dimens.radiusMd))
                            .background(cancelBgColor)
                            .border(TvTheme.dimens.borderFocused, cancelBorderColor, RoundedCornerShape(TvTheme.dimens.radiusMd))
                            .focusRequester(cancelFocusRequester)
                            .clickable(
                                interactionSource = cancelInteraction,
                                indication = null,
                                onClick = onDismiss
                            )
                            .tvFocusStyle(
                                interactionSource = cancelInteraction,
                                shape = RoundedCornerShape(TvTheme.dimens.radiusMd),
                                focusedBgColor = TvTheme.colors.brandPrimary,
                                normalBgColor = TvTheme.colors.surfaceVariant,
                                focusedBorderColor = TvTheme.colors.focusBorder,
                                normalBorderColor = TvTheme.colors.borderNormal
                            )
                            .padding(horizontal = TvTheme.dimens.spacingLg, vertical = TvTheme.dimens.paddingBtnVertical),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(dismissText, color = TvTheme.colors.textPrimary.copy(alpha = 0.9f), fontSize = TvTheme.dimens.fontBody)
                    }
                }

                val confirmInteraction = remember { MutableInteractionSource() }
                val confirmFocused by confirmInteraction.collectIsFocusedAsState()
                val dangerBg = TvTheme.colors.brandError
                val bgColor = if (confirmEnabled) {
                    if (confirmFocused) (if (isDanger) dangerBg else TvTheme.colors.brandPrimary)
                    else (if (isDanger) dangerBg.copy(alpha = 0.2f) else TvTheme.colors.brandPrimary.copy(alpha = 0.2f))
                } else {
                    TvTheme.colors.textPrimary.copy(alpha = 0.1f)
                }
                val borderColor = if (confirmFocused && confirmEnabled) TvTheme.colors.focusBorder else TvTheme.colors.borderNormal

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(TvTheme.dimens.radiusMd))
                        .background(bgColor)
                        .border(TvTheme.dimens.borderFocused, borderColor, RoundedCornerShape(TvTheme.dimens.radiusMd))
                        .clickable(
                            interactionSource = confirmInteraction,
                            indication = null,
                            enabled = confirmEnabled,
                            onClick = onConfirm
                        )
                        .tvFocusStyle(
                            interactionSource = confirmInteraction,
                            shape = RoundedCornerShape(TvTheme.dimens.radiusMd),
                            focusedBgColor = if (isDanger) dangerBg else TvTheme.colors.brandPrimary,
                            normalBgColor = TvTheme.colors.surfaceVariant,
                            focusedBorderColor = TvTheme.colors.focusBorder,
                            normalBorderColor = TvTheme.colors.borderNormal
                        )
                        .padding(horizontal = TvTheme.dimens.spacingLg, vertical = TvTheme.dimens.paddingBtnVertical),
                    contentAlignment = Alignment.Center
                ) {
                    Text(confirmText, color = if (confirmEnabled) TvTheme.colors.textPrimary else TvTheme.colors.textSecondary, fontSize = TvTheme.dimens.fontBody, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
}


