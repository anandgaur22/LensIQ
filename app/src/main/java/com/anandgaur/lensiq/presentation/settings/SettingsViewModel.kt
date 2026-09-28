package com.anandgaur.lensiq.presentation.settings

import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anandgaur.lensiq.data.prefs.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
) : ViewModel() {

    val settings: StateFlow<SettingsRepository.Settings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsRepository.Settings())

    fun setHaptics(v: Boolean) = viewModelScope.launch { repository.setHaptics(v) }
    fun setNarration(v: Boolean) = viewModelScope.launch { repository.setNarration(v) }
    fun setSceneAi(v: Boolean) = viewModelScope.launch { repository.setSceneAi(v) }
    fun setAutoTagging(v: Boolean) = viewModelScope.launch { repository.setAutoTagging(v) }
    fun setDistance(v: Boolean) = viewModelScope.launch { repository.setDistance(v) }
}
