package com.axiel7.anihyou.feature.editmedia.composables

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiel7.anihyou.core.common.utils.NumberUtils.format
import com.axiel7.anihyou.core.resources.R
import com.axiel7.anihyou.core.ui.theme.AniHyouTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

@Composable
fun EditMediaProgressRow(
    label: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    progress: Int?,
    totalProgress: Int?,
    singleEpisode: Boolean = false,
    onValueChange: (String) -> Unit,
    onMinusClick: () -> Unit,
    onPlusClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val textFieldState = rememberTextFieldState(progress?.format().orEmpty())
    var isProgrammaticUpdate by remember { mutableStateOf(false) }

    val inputTransformation = remember(totalProgress) {
        InputTransformation {
            val newText = toString()
            if (newText.isEmpty()) return@InputTransformation
            if (newText.all { it == '0' }) {
                revertAllChanges()
                return@InputTransformation
            }
            val maxValue = totalProgress ?: return@InputTransformation

            newText.toIntOrNull()?.let { newProgress ->
                if (newProgress > maxValue) revertAllChanges()
                return@InputTransformation
            }
        }
    }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .drop(1)
            .collectLatest {
                if (isProgrammaticUpdate) {
                    isProgrammaticUpdate = false
                    return@collectLatest
                }
                onValueChange(it)
            }
    }

    LaunchedEffect(progress) {
        val text = textFieldState.text.toString()
        val currentInt = text.toIntOrNull()
        if (currentInt != progress) {
            val newText = progress?.format().orEmpty()
            if (text != newText) {
                isProgrammaticUpdate = true
                textFieldState.setTextAndPlaceCursorAtEnd(newText)
            }
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = label,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            BasicTextField(
                state = textFieldState,
                modifier = Modifier.width(IntrinsicSize.Min),
                inputTransformation = inputTransformation,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textIndent = TextIndent(firstLine = 2.sp)
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                lineLimits = TextFieldLineLimits.SingleLine,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorator = { innerTextField ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (progress == null) {
                            Text(
                                text = "0",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                }
            )

            if (totalProgress != null) {
                Text(
                    text = "/${totalProgress.format()}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )
            }

            Text(
                text = label,
                modifier = Modifier.padding(
                    start = if (totalProgress == null) 8.dp else 4.dp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
        }

        val hasProgress = progress != null && progress > 0
        FilledTonalIconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (singleEpisode) {
                    if (hasProgress) onValueChange("0")
                } else {
                    onMinusClick()
                }
            },
            enabled = hasProgress,
            shapes = IconButtonDefaults.shapes()
        ) {
            Icon(
                painter = painterResource(R.drawable.remove_24),
                contentDescription = stringResource(R.string.minus_one)
            )
        }
        FilledTonalIconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (singleEpisode) {
                    if (!hasProgress) onValueChange("1")
                } else {
                    onPlusClick()
                }
            },
            enabled = if (singleEpisode) !hasProgress else true,
            shapes = IconButtonDefaults.shapes()
        ) {
            Icon(
                painter = painterResource(if (singleEpisode) R.drawable.check_24 else R.drawable.add_24),
                contentDescription = stringResource(R.string.plus_one)
            )
        }
    }
}

@Preview
@Composable
private fun EditMediaProgressRowPreview() {
    AniHyouTheme {
        Surface {
            EditMediaProgressRow(
                label = "Episodes",
                icon = R.drawable.book_24,
                progress = 9999,
                totalProgress = 9999,
                onValueChange = {},
                onMinusClick = {},
                onPlusClick = {}
            )
        }
    }
}