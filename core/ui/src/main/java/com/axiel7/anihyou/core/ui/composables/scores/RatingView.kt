package com.axiel7.anihyou.core.ui.composables.scores

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import com.axiel7.anihyou.core.base.UNKNOWN_CHAR
import com.axiel7.anihyou.core.common.utils.NumberUtils.format
import com.axiel7.anihyou.core.common.utils.NumberUtils.toDoubleLocaleInvariant
import com.axiel7.anihyou.core.resources.R
import com.axiel7.anihyou.core.ui.theme.AniHyouTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

@Composable
fun RatingView(
    maxValue: Double,
    modifier: Modifier = Modifier,
    label: String = "",
    showIcon: Boolean = false,
    rating: Double? = null,
    showAsDecimal: Boolean = false,
    decimalLength: Int = if (showAsDecimal) 1 else 0,
    increments: Double = 1.0,
    onRatingChanged: (Double?) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val textFieldState = rememberTextFieldState(rating?.format(decimalLength).orEmpty())
    var isProgrammaticUpdate by remember { mutableStateOf(false) }

    val inputTransformation = remember(maxValue, showAsDecimal, decimalLength) {
        InputTransformation {
            val newText = toString()
            if (newText.isEmpty()) return@InputTransformation

            val allowedSeparators =
                if (showAsDecimal || decimalLength > 0) listOf('.', ',') else emptyList()
            val isValidChars = newText.all { char ->
                char.isDigit() || char in allowedSeparators
            }
            if (!isValidChars) {
                revertAllChanges()
                return@InputTransformation
            }

            if (allowedSeparators.isNotEmpty()) {
                val separatorCount = newText.count { it in allowedSeparators }
                if (separatorCount > 1) {
                    revertAllChanges()
                    return@InputTransformation
                }

                val separatorIndex = newText.indexOfFirst { it in allowedSeparators }
                if (separatorIndex != -1) {
                    val decimalPlaces = newText.length - 1 - separatorIndex
                    if (decimalPlaces > decimalLength) {
                        revertAllChanges()
                        return@InputTransformation
                    }
                }
            }

            if (newText.endsWith('.') || newText.endsWith(',')) {
                val integerPart = newText.dropLast(1)
                if (integerPart.isNotEmpty()) {
                    val intVal = integerPart.replace(',', '.').toDoubleOrNull()
                        ?: integerPart.toDoubleLocaleInvariant()
                    if (intVal == null || intVal > maxValue || intVal < 0) {
                        revertAllChanges()
                    }
                }
                return@InputTransformation
            }

            val doubleValue = newText.replace(',', '.').toDoubleOrNull()
                ?: newText.toDoubleLocaleInvariant()
            if (doubleValue == null || doubleValue > maxValue || doubleValue < 0) {
                revertAllChanges()
            }
        }
    }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .drop(1)
            .collectLatest { value ->
                if (isProgrammaticUpdate) {
                    isProgrammaticUpdate = false
                    return@collectLatest
                }
                if (value.isEmpty()) {
                    onRatingChanged(null)
                } else if (!value.endsWith('.') && !value.endsWith(',')) {
                    val doubleValue = value.replace(',', '.').toDoubleOrNull()
                        ?: value.toDoubleLocaleInvariant()
                    if (doubleValue != null) {
                        val doubleValueRoundedString = doubleValue.format(decimalLength)
                        val doubleValueRounded = doubleValueRoundedString?.replace(',', '.')?.toDoubleOrNull()
                            ?: doubleValueRoundedString?.toDoubleLocaleInvariant()
                        onRatingChanged(doubleValueRounded ?: doubleValue)
                    } else {
                        onRatingChanged(null)
                    }
                }
            }
    }

    LaunchedEffect(rating) {
        val text = textFieldState.text.toString()
        val currentDouble = text.replace(',', '.').toDoubleOrNull()
            ?: text.toDoubleLocaleInvariant()
        if (currentDouble != rating) {
            val newText = rating?.format(decimalLength).orEmpty()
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
        if (showIcon) {
            Icon(
                painter = painterResource(R.drawable.star_24),
                contentDescription = stringResource(R.string.score),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        } else {
            Spacer(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .width(24.dp)
            )
        }
        BasicTextField(
            state = textFieldState,
            inputTransformation = inputTransformation,
            modifier = Modifier.width(IntrinsicSize.Min),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                textIndent = TextIndent(firstLine = 2.sp)
            ),
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorator = { innerTextField ->
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (textFieldState.text.isEmpty()) {
                        Text(
                            text = UNKNOWN_CHAR,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    innerTextField()
                }
            }
        )
        Text(
            text = "/${maxValue.format(decimalLength = 0)} $label",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
        )

        Spacer(modifier = Modifier.weight(1f))
        FilledTonalIconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val newValue = (rating ?: 0.0) - increments
                if (newValue >= 0) onRatingChanged(newValue)
            },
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
                val newValue = (rating ?: 0.0) + increments
                if (newValue <= maxValue) onRatingChanged(newValue)
            },
            shapes = IconButtonDefaults.shapes()
        ) {
            Icon(
                painter = painterResource(R.drawable.add_24),
                contentDescription = stringResource(R.string.plus_one)
            )
        }
    }
}

@Preview
@Composable
private fun SliderRatingViewPreview() {
    AniHyouTheme {
        Surface {
            RatingView(
                maxValue = 100.0,
                label = "Score",
                showIcon = true,
                showAsDecimal = false,
                onRatingChanged = {}
            )
        }
    }
}