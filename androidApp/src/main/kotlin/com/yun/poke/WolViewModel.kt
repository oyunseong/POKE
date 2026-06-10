package com.yun.poke

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface WolUiState {
    data object Idle : WolUiState
    data object Loading : WolUiState
    data object Success : WolUiState
    data class Error(val message: String) : WolUiState
}

class WolViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = SettingsStore(application)
    private val repository = WolRepository()

    private val _uiState = MutableStateFlow<WolUiState>(WolUiState.Idle)
    val uiState: StateFlow<WolUiState> = _uiState.asStateFlow()

    private val _settings = MutableStateFlow(settingsStore.load())
    val settings: StateFlow<WolSettings> = _settings.asStateFlow()

    fun poke() {
        if (_uiState.value is WolUiState.Loading) {
            Log.d(TAG, "콕 버튼 무시 — 이미 요청 진행 중")
            return
        }

        val settings = _settings.value
        if (settings.id.isBlank() || settings.password.isBlank()) {
            Log.w(TAG, "콕 시도 차단 — 아이디/비밀번호 미설정")
            _uiState.value = WolUiState.Error("설정에서 아이디와 비밀번호를 먼저 입력해 주세요")
            return
        }

        Log.i(TAG, "콕 시도 시작")
        _uiState.value = WolUiState.Loading
        viewModelScope.launch {
            repository.pokePc(settings.id, settings.password, settings.baseUrl)
                .onSuccess {
                    Log.i(TAG, "콕 성공 — PC 부팅 요청 완료")
                    _uiState.value = WolUiState.Success
                }
                .onFailure { e ->
                    Log.e(TAG, "콕 실패: ${e.message}")
                    _uiState.value = WolUiState.Error(e.message ?: "알 수 없는 오류")
                }
        }
    }

    fun saveSettings(id: String, password: String, baseUrl: String) {
        val settings = WolSettings(
            id = id.trim(),
            password = password,
            baseUrl = baseUrl.trim().ifBlank { WolRepository.DEFAULT_BASE_URL },
        )
        settingsStore.save(settings)
        _settings.value = settings
        Log.i(TAG, "설정 저장됨 (id=${settings.id}, baseUrl=${settings.baseUrl})")
    }

    fun resetState() {
        _uiState.value = WolUiState.Idle
    }

    private companion object {
        const val TAG = "PokeWol"
    }
}
