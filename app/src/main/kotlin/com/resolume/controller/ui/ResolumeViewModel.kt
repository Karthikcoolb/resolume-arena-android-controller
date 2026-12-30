package com.resolume.controller.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.resolume.controller.data.local.HostProfileStore
import com.resolume.controller.data.model.AppSettings
import com.resolume.controller.data.model.ClipPlayState
import com.resolume.controller.data.model.ConnectionState
import com.resolume.controller.data.model.HostProfile
import com.resolume.controller.data.model.ResolumeComposition
import com.resolume.controller.data.network.ResolumeApiClient
import com.resolume.controller.data.network.ResolumeJsonParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import java.util.UUID

data class ResolumeUiState(
    val profiles: List<HostProfile> = emptyList(),
    val activeProfile: HostProfile? = null,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val errorMessage: String? = null,
    val composition: ResolumeComposition = ResolumeComposition(),
    val isRefreshing: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val settingsLoaded: Boolean = false
) {
    val showThumbnails: Boolean get() = settings.showThumbnails
}

class ResolumeViewModel(application: Application) : AndroidViewModel(application) {
    private val profileStore = HostProfileStore(application.applicationContext)
    val apiClient = ResolumeApiClient()

    private val _uiState = MutableStateFlow(ResolumeUiState())
    val uiState: StateFlow<ResolumeUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            val profiles = profileStore.profilesFlow.first()
            val activeId = profileStore.activeProfileIdFlow.first()
            val settings = profileStore.appSettingsFlow.first()
            val active = profiles.firstOrNull { it.id == activeId } ?: profiles.firstOrNull()
            _uiState.update {
                it.copy(
                    profiles = profiles,
                    activeProfile = active,
                    settings = settings,
                    settingsLoaded = true
                )
            }
            if (settings.autoConnectOnLaunch && active != null) {
                connect()
            }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = updated) }
        viewModelScope.launch {
            profileStore.saveAppSettings(updated)
        }
    }

    fun selectProfile(profile: HostProfile) {
        _uiState.update { it.copy(activeProfile = profile, errorMessage = null) }
        viewModelScope.launch {
            profileStore.setActiveProfileId(profile.id)
        }
    }

    fun saveProfile(
        existingId: String?,
        name: String,
        host: String,
        port: Int,
        useHttps: Boolean,
        authToken: String
    ) {
        val newProfile = HostProfile(
            id = existingId ?: UUID.randomUUID().toString(),
            name = name.ifBlank { host },
            host = host.trim(),
            port = port,
            useHttps = useHttps,
            authToken = authToken.trim()
        )
        val current = _uiState.value.profiles.toMutableList()
        val idx = current.indexOfFirst { it.id == newProfile.id }
        if (idx >= 0) {
            current[idx] = newProfile
        } else {
            current.add(newProfile)
        }
        _uiState.update { it.copy(profiles = current, activeProfile = newProfile) }
        viewModelScope.launch {
            profileStore.saveProfiles(current)
            profileStore.setActiveProfileId(newProfile.id)
        }
    }

    fun deleteProfile(profileId: String) {
        val current = _uiState.value.profiles.filterNot { it.id == profileId }
        if (current.isEmpty()) return
        val nextActive = if (_uiState.value.activeProfile?.id == profileId) {
            current.first()
        } else {
            _uiState.value.activeProfile ?: current.first()
        }
        _uiState.update { it.copy(profiles = current, activeProfile = nextActive) }
        viewModelScope.launch {
            profileStore.saveProfiles(current)
            profileStore.setActiveProfileId(nextActive.id)
        }
    }

    fun connect() {
        val profile = _uiState.value.activeProfile ?: return
        _uiState.update {
            it.copy(
                connectionState = ConnectionState.CONNECTING,
                errorMessage = null,
                isRefreshing = true
            )
        }

        viewModelScope.launch {
            val compResult = apiClient.fetchComposition(profile)
            compResult.onSuccess { comp ->
                _uiState.update {
                    it.copy(
                        composition = comp,
                        isRefreshing = false,
                        errorMessage = null
                    )
                }
                apiClient.connectWebSocket(
                    profile = profile,
                    onEvent = { event -> handleWsEvent(event) },
                    onStateChanged = { state, error ->
                        _uiState.update {
                            it.copy(
                                connectionState = state,
                                errorMessage = error ?: it.errorMessage
                            )
                        }
                    }
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        connectionState = ConnectionState.ERROR,
                        isRefreshing = false,
                        errorMessage = err.localizedMessage ?: "Failed to connect to ${profile.host}:${profile.port}"
                    )
                }
            }
        }
    }

    fun disconnect() {
        apiClient.disconnectWebSocket()
        _uiState.update {
            it.copy(
                connectionState = ConnectionState.DISCONNECTED,
                errorMessage = null
            )
        }
    }

    fun refreshComposition() {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            apiClient.fetchComposition(profile)
                .onSuccess { comp ->
                    _uiState.update {
                        it.copy(
                            composition = comp,
                            isRefreshing = false,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            errorMessage = err.localizedMessage ?: "Refresh failed"
                        )
                    }
                }
        }
    }

    fun triggerClip(clipId: Long, layerIndex: Int) {
        val stateSnapshot = _uiState.value
        val profile = stateSnapshot.activeProfile ?: return
        val targetLayer = stateSnapshot.composition.layers.firstOrNull { it.index == layerIndex }
        val targetClip = targetLayer?.clips?.firstOrNull { it.id == clipId }

        if (stateSnapshot.settings.clipTapBehavior == com.resolume.controller.data.model.ClipTapBehavior.TOGGLE &&
            targetClip?.playState == ClipPlayState.CONNECTED &&
            targetLayer != null
        ) {
            clearLayer(targetLayer.id, layerIndex)
            return
        }

        // Optimistic update for snappy VJ feedback
        _uiState.update { state ->
            val updatedLayers = state.composition.layers.map { layer ->
                if (layer.index == layerIndex) {
                    layer.copy(
                        clips = layer.clips.map { clip ->
                            when {
                                clip.id == clipId -> clip.copy(playState = ClipPlayState.CONNECTED)
                                clip.playState == ClipPlayState.CONNECTED -> clip.copy(playState = ClipPlayState.DISCONNECTED)
                                else -> clip
                            }
                        }
                    )
                } else {
                    layer
                }
            }
            state.copy(composition = state.composition.copy(layers = updatedLayers))
        }

        viewModelScope.launch {
            apiClient.connectClip(profile, clipId).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
            scheduleSoftRefresh()
        }
    }

    fun triggerColumn(columnId: Long, columnIndex: Int) {
        val profile = _uiState.value.activeProfile ?: return
        _uiState.update { state ->
            val updatedLayers = state.composition.layers.map { layer ->
                layer.copy(
                    clips = layer.clips.map { clip ->
                        when {
                            clip.columnIndex == columnIndex && clip.playState != ClipPlayState.EMPTY ->
                                clip.copy(playState = ClipPlayState.CONNECTED)
                            clip.playState == ClipPlayState.CONNECTED ->
                                clip.copy(playState = ClipPlayState.DISCONNECTED)
                            else -> clip
                        }
                    }
                )
            }
            val updatedCols = state.composition.columns.map {
                it.copy(isConnected = it.index == columnIndex)
            }
            state.copy(composition = state.composition.copy(layers = updatedLayers, columns = updatedCols))
        }

        viewModelScope.launch {
            apiClient.connectColumn(profile, columnId).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
            scheduleSoftRefresh()
        }
    }

    fun clearLayer(layerId: Long, layerIndex: Int) {
        val profile = _uiState.value.activeProfile ?: return
        _uiState.update { state ->
            val updatedLayers = state.composition.layers.map { layer ->
                if (layer.index == layerIndex) {
                    layer.copy(
                        clips = layer.clips.map { clip ->
                            if (clip.playState == ClipPlayState.CONNECTED) {
                                clip.copy(playState = ClipPlayState.DISCONNECTED)
                            } else {
                                clip
                            }
                        }
                    )
                } else {
                    layer
                }
            }
            state.copy(composition = state.composition.copy(layers = updatedLayers))
        }

        viewModelScope.launch {
            apiClient.clearLayer(profile, layerId).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    fun disconnectAll() {
        val profile = _uiState.value.activeProfile ?: return
        _uiState.update { state ->
            val updatedLayers = state.composition.layers.map { layer ->
                layer.copy(
                    clips = layer.clips.map { clip ->
                        if (clip.playState == ClipPlayState.CONNECTED) {
                            clip.copy(playState = ClipPlayState.DISCONNECTED)
                        } else {
                            clip
                        }
                    }
                )
            }
            state.copy(composition = state.composition.copy(layers = updatedLayers))
        }

        viewModelScope.launch {
            apiClient.disconnectAll(profile).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
        }
    }

    fun setMasterOpacity(value: Double) {
        val profile = _uiState.value.activeProfile ?: return
        val param = _uiState.value.composition.masterOpacityParam ?: return
        val clamped = value.coerceIn(0.0, 1.0)
        _uiState.update { state ->
            state.copy(
                composition = state.composition.copy(
                    masterOpacityParam = param.copy(value = clamped)
                )
            )
        }
        viewModelScope.launch {
            apiClient.setNumberParameter(profile, param.id, clamped)
        }
    }

    fun setCrossfader(value: Double) {
        val profile = _uiState.value.activeProfile ?: return
        val param = _uiState.value.composition.crossfaderParam ?: return
        val clamped = value.coerceIn(0.0, 1.0)
        _uiState.update { state ->
            state.copy(
                composition = state.composition.copy(
                    crossfaderParam = param.copy(value = clamped)
                )
            )
        }
        viewModelScope.launch {
            apiClient.setNumberParameter(profile, param.id, clamped)
        }
    }

    fun setLayerOpacity(layerId: Long, value: Double) {
        val profile = _uiState.value.activeProfile ?: return
        val layer = _uiState.value.composition.layers.firstOrNull { it.id == layerId } ?: return
        val param = layer.opacityParam ?: return
        val clamped = value.coerceIn(0.0, 1.0)

        _uiState.update { state ->
            val updatedLayers = state.composition.layers.map { l ->
                if (l.id == layerId) l.copy(opacityParam = param.copy(value = clamped)) else l
            }
            state.copy(composition = state.composition.copy(layers = updatedLayers))
        }
        viewModelScope.launch {
            apiClient.setNumberParameter(profile, param.id, clamped)
        }
    }

    fun toggleLayerBypass(layerId: Long) {
        val profile = _uiState.value.activeProfile ?: return
        val layer = _uiState.value.composition.layers.firstOrNull { it.id == layerId } ?: return
        val param = layer.bypassedParam ?: return
        val newVal = !param.value

        _uiState.update { state ->
            val updatedLayers = state.composition.layers.map { l ->
                if (l.id == layerId) l.copy(bypassedParam = param.copy(value = newVal)) else l
            }
            state.copy(composition = state.composition.copy(layers = updatedLayers))
        }
        viewModelScope.launch {
            apiClient.setBoolParameter(profile, param.id, newVal)
        }
    }

    fun toggleLayerSolo(layerId: Long) {
        val profile = _uiState.value.activeProfile ?: return
        val layer = _uiState.value.composition.layers.firstOrNull { it.id == layerId } ?: return
        val param = layer.soloParam ?: return
        val newVal = !param.value

        _uiState.update { state ->
            val updatedLayers = state.composition.layers.map { l ->
                if (l.id == layerId) l.copy(soloParam = param.copy(value = newVal)) else l
            }
            state.copy(composition = state.composition.copy(layers = updatedLayers))
        }
        viewModelScope.launch {
            apiClient.setBoolParameter(profile, param.id, newVal)
        }
    }

    fun toggleThumbnails() {
        updateSettings { it.copy(showThumbnails = !it.showThumbnails) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun scheduleSoftRefresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            delay(250)
            val profile = _uiState.value.activeProfile ?: return@launch
            apiClient.fetchComposition(profile).onSuccess { comp ->
                _uiState.update { it.copy(composition = comp) }
            }
        }
    }

    private fun handleWsEvent(event: ResolumeJsonParser.WsEvent) {
        when (event) {
            is ResolumeJsonParser.WsEvent.CompositionSnapshot -> {
                _uiState.update { it.copy(composition = event.composition) }
            }
            is ResolumeJsonParser.WsEvent.ParameterUpdate -> {
                val prim = event.value as? JsonPrimitive ?: return
                val numVal = prim.doubleOrNull
                val boolVal = prim.booleanOrNull

                _uiState.update { state ->
                    val comp = state.composition
                    val updatedMaster = if (comp.masterOpacityParam?.id == event.paramId && numVal != null) {
                        comp.masterOpacityParam.copy(value = numVal)
                    } else comp.masterOpacityParam

                    val updatedCrossfader = if (comp.crossfaderParam?.id == event.paramId && numVal != null) {
                        comp.crossfaderParam.copy(value = numVal)
                    } else comp.crossfaderParam

                    val updatedTempo = if (comp.tempoParam?.id == event.paramId && numVal != null) {
                        comp.tempoParam.copy(value = numVal)
                    } else comp.tempoParam

                    val updatedLayers = comp.layers.map { layer ->
                        var l = layer
                        if (l.opacityParam?.id == event.paramId && numVal != null) {
                            l = l.copy(opacityParam = l.opacityParam.copy(value = numVal))
                        }
                        if (l.bypassedParam?.id == event.paramId && boolVal != null) {
                            l = l.copy(bypassedParam = l.bypassedParam.copy(value = boolVal))
                        }
                        if (l.soloParam?.id == event.paramId && boolVal != null) {
                            l = l.copy(soloParam = l.soloParam.copy(value = boolVal))
                        }
                        l
                    }

                    state.copy(
                        composition = comp.copy(
                            masterOpacityParam = updatedMaster,
                            crossfaderParam = updatedCrossfader,
                            tempoParam = updatedTempo,
                            layers = updatedLayers
                        )
                    )
                }
            }
            ResolumeJsonParser.WsEvent.Unknown -> Unit
        }
    }

    override fun onCleared() {
        super.onCleared()
        apiClient.disconnectWebSocket()
    }
}
