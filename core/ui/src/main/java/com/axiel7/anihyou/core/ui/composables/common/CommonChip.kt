package com.axiel7.anihyou.core.ui.composables.common

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ChipColors
import androidx.compose.material3.ChipElevation
import androidx.compose.material3.ElevatedAssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.axiel7.anihyou.core.common.utils.NumberUtils.format
import com.axiel7.anihyou.core.common.utils.StringUtils.orUnknown
import com.axiel7.anihyou.core.resources.R
import kotlinx.coroutines.launch

@Composable
fun FilterSelectionChip(
    selected: Boolean,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = text) },
        modifier = modifier,
        leadingIcon = {
            Box(modifier = Modifier.animateContentSize()) {
                if (selected) {
                    Icon(
                        painter = painterResource(R.drawable.check_20),
                        contentDescription = "check",
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                }
            }
        }
    )
}

@Composable
fun TriFilterChip(
    text: String,
    value: Boolean?,
    onValueChanged: (Boolean?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    reversed: Boolean = false,
) {
    FilterChip(
        selected = value != null,
        onClick = {
            onValueChanged(
                if (reversed) {
                    when (value) {
                        null -> false
                        false -> true
                        true -> null
                    }
                } else {
                    when (value) {
                        null -> true
                        true -> false
                        false -> null
                    }
                }
            )
        },
        label = { Text(text = text) },
        modifier = modifier,
        enabled = enabled,
        leadingIcon = {
            if (value == true) {
                Icon(
                    painter = painterResource(R.drawable.check_20),
                    contentDescription = "check",
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            } else if (value == false) {
                Icon(
                    painter = painterResource(R.drawable.close_20),
                    contentDescription = "close",
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            }
        },
        colors = if (value == false) {
            FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                labelColor = MaterialTheme.colorScheme.onErrorContainer,
                iconColor = MaterialTheme.colorScheme.onErrorContainer,
                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        } else {
            FilterChipDefaults.filterChipColors()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistChipWithTooltip(
    label: String,
    modifier: Modifier = Modifier,
    tooltipContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = AssistChipDefaults.shape,
    colors: ChipColors = AssistChipDefaults.assistChipColors(),
    elevation: ChipElevation? = AssistChipDefaults.assistChipElevation(),
    border: BorderStroke? = AssistChipDefaults.assistChipBorder(enabled),
) {
    val scope = rememberCoroutineScope()
    val tooltipState = rememberTooltipState(isPersistent = true)

    val showTooltip: () -> Unit = {
        if (tooltipContent != null) scope.launch { tooltipState.show() }
    }

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            positioning = TooltipAnchorPosition.Above
        ),
        tooltip = {
            RichTooltip(text = tooltipContent ?: {})
        },
        state = tooltipState,
        modifier = modifier,
        enableUserInput = tooltipContent != null
    ) {
        AssistChip(
            onClick = onClick ?: showTooltip,
            label = { Text(text = label) },
            enabled = enabled,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = border,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagChip(
    name: String,
    description: String?,
    rank: Int?,
    onClick: () -> Unit
) {
    val tooltipState = rememberTooltipState(isPersistent = true)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            positioning = TooltipAnchorPosition.Above
        ),
        tooltip = {
            RichTooltip {
                Text(text = description ?: stringResource(R.string.no_description))
            }
        },
        state = tooltipState
    ) {
        ElevatedAssistChip(
            onClick = onClick,
            label = { Text(text = name) },
            modifier = Modifier
                .padding(horizontal = 4.dp),
            leadingIcon = { Text(text = "${rank?.format().orUnknown()}%") },
            colors = AssistChipDefaults.elevatedAssistChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpoilerTagChip(
    name: String,
    description: String?,
    rank: Int?,
    visible: Boolean,
    onClick: () -> Unit
) {
    val tooltipState = rememberTooltipState(isPersistent = true)
    AnimatedVisibility(visible = visible) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                positioning = TooltipAnchorPosition.Above
            ),
            tooltip = {
                RichTooltip {
                    Text(text = description ?: stringResource(R.string.no_description))
                }
            },
            state = tooltipState
        ) {
            AssistChip(
                onClick = onClick,
                label = { Text(text = name) },
                modifier = Modifier
                    .padding(horizontal = 4.dp),
                leadingIcon = { Text(text = "${(rank ?: 0).format()}%") }
            )
        }
    }
}

@Composable
fun InputChipError(
    selected: Boolean = false,
    onClick: () -> Unit,
    text: String,
    @DrawableRes icon: Int?,
    iconDescription: String?,
) {
    InputChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = text) },
        trailingIcon = icon?.let {
            {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = iconDescription,
                    modifier = Modifier.size(InputChipDefaults.IconSize),
                )
            }
        },
        colors = InputChipDefaults.inputChipColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            labelColor = MaterialTheme.colorScheme.onErrorContainer,
            trailingIconColor = MaterialTheme.colorScheme.onErrorContainer,
            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
            selectedTrailingIconColor = MaterialTheme.colorScheme.onErrorContainer,
        )
    )
}