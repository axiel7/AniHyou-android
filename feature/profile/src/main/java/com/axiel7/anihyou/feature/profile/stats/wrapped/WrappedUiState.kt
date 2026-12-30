package com.axiel7.anihyou.feature.profile.stats.wrapped

import androidx.compose.runtime.Immutable
import com.axiel7.anihyou.core.base.state.UiState
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedResult

@Immutable
data class WrappedUiState(
    val result: WrappedResult? = null,
    override val error: String? = null,
    override val isLoading: Boolean = true,
) : UiState() {
    override fun setError(value: String?) = copy(error = value)
    override fun setLoading(value: Boolean) = copy(isLoading = value)
}