package com.escaner3d.feature.device

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.escaner3d.core.model.CapabilityAdvisor
import com.escaner3d.core.model.DeviceCapabilities
import com.escaner3d.core.model.ModeRecommendation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface DeviceUiState {
    data object Loading : DeviceUiState
    data class Ready(val caps: DeviceCapabilities, val recommendation: ModeRecommendation) : DeviceUiState
    data class Error(val message: String) : DeviceUiState
}

class DeviceViewModel(app: Application) : AndroidViewModel(app) {
    private val inspector = DeviceInspector(app)
    private val _state = MutableStateFlow<DeviceUiState>(DeviceUiState.Loading)
    val state: StateFlow<DeviceUiState> = _state

    init { refresh() }

    fun refresh() {
        _state.value = DeviceUiState.Loading
        viewModelScope.launch {
            _state.value = runCatching { inspector.inspect() }
                .fold(
                    onSuccess = { DeviceUiState.Ready(it, CapabilityAdvisor.recommend(it)) },
                    onFailure = { DeviceUiState.Error(it.message ?: "Error desconocido") },
                )
        }
    }
}
