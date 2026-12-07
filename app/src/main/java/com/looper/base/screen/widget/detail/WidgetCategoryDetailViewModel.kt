package com.looper.base.screen.widget.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.looper.base.base.navigation.WidgetCategoryDetailInput
import com.looper.base.widget.core.PinWidgetResult
import com.looper.base.widget.core.WidgetCategory
import com.looper.base.widget.core.WidgetPinner
import com.looper.base.widget.core.WidgetRegistry
import com.looper.base.widget.core.WidgetSize
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WidgetSizeOption(
    val size: WidgetSize,
    val isAvailable: Boolean,
)

data class WidgetCategoryDetailUiState(
    val category: WidgetCategory,
    val sizeOptions: List<WidgetSizeOption>,
    val isPinning: Boolean = false,
)

sealed interface WidgetCategoryDetailEffect {
    /** The launcher can't pin widgets from apps: explain how to add it from the Home screen. */
    data object ShowManualAddGuide : WidgetCategoryDetailEffect

    data object ComingSoon : WidgetCategoryDetailEffect
}

class WidgetCategoryDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val widgetPinner: WidgetPinner,
) : ViewModel() {

    private val category: WidgetCategory = requireNotNull(
        WidgetCategory.fromKey(savedStateHandle.toRoute<WidgetCategoryDetailInput>().categoryKey),
    ) { "Unknown widget category" }

    val uiState: StateFlow<WidgetCategoryDetailUiState>
        field = MutableStateFlow(
            WidgetCategoryDetailUiState(
                category = category,
                // Only the sizes this category offers (e.g. Schedule has no 2x2).
                sizeOptions = WidgetSize.entries
                    .filter { size -> WidgetRegistry.providerFor(category, size) != null }
                    .map { size -> WidgetSizeOption(size = size, isAvailable = true) },
            ),
        )

    val effects: SharedFlow<WidgetCategoryDetailEffect>
        field = MutableSharedFlow(extraBufferCapacity = 1)

    fun onSizeSelected(size: WidgetSize) {
        if (uiState.value.isPinning) return
        uiState.update { it.copy(isPinning = true) }

        viewModelScope.launch {
            val result = try {
                widgetPinner.requestPin(category, size)
            } finally {
                uiState.update { it.copy(isPinning = false) }
            }

            when (result) {
                // The launcher shows its own confirmation dialog; WidgetPinnedReceiver confirms success.
                PinWidgetResult.Requested -> Unit
                PinWidgetResult.NotSupported -> effects.emit(WidgetCategoryDetailEffect.ShowManualAddGuide)
                PinWidgetResult.Unavailable -> effects.emit(WidgetCategoryDetailEffect.ComingSoon)
            }
        }
    }
}
