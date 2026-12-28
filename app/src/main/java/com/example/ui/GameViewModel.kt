package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PlayerPrefs
import com.example.data.PreferencesRepository
import com.example.game.CreatureCatalog
import com.example.game.CreatureOrder
import com.example.game.GameHudSnapshot
import com.example.game.GamePhase
import com.example.game.ProceduralAudio
import com.example.game.SpeciesVariant
import com.example.game.WorldSimulation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application.applicationContext)
    val audio = ProceduralAudio()

    val prefs: StateFlow<PlayerPrefs> = prefsRepo.prefs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlayerPrefs(),
    )

    private val _hud = MutableStateFlow(GameHudSnapshot())
    val hud: StateFlow<GameHudSnapshot> = _hud.asStateFlow()

    private val _selectedOrder = MutableStateFlow(CreatureOrder.DRAGON)
    val selectedOrder: StateFlow<CreatureOrder> = _selectedOrder.asStateFlow()

    private val _selectedVariant = MutableStateFlow(CreatureCatalog.variants.first())
    val selectedVariant: StateFlow<SpeciesVariant> = _selectedVariant.asStateFlow()

    private val _showSpeciesSheet = MutableStateFlow(false)
    val showSpeciesSheet: StateFlow<Boolean> = _showSpeciesSheet.asStateFlow()

    private val _showCodex = MutableStateFlow(false)
    val showCodex: StateFlow<Boolean> = _showCodex.asStateFlow()

    private val _haptics = MutableSharedFlow<Boolean>(extraBufferCapacity = 8)
    val haptics: SharedFlow<Boolean> = _haptics.asSharedFlow()

    val simulation = WorldSimulation(
        audio = audio,
        onStatsUpdate = { score, bosses, ended ->
            viewModelScope.launch {
                prefsRepo.recordHuntStats(score, bosses, incrementHunt = ended)
            }
        },
        onHaptic = { strong ->
            _haptics.tryEmit(strong)
        },
    )

    private var hudAccum = 0f

    init {
        viewModelScope.launch {
            val saved = prefsRepo.prefs.first()
            audio.enabled = saved.soundEnabled
            val variant = CreatureCatalog.byId(saved.selectedVariantId)
            _selectedVariant.value = variant
            _selectedOrder.value = variant.order
            simulation.selectVariant(variant)
            _hud.value = simulation.buildHudSnapshot()
        }
    }

    fun selectOrder(order: CreatureOrder) {
        _selectedOrder.value = order
        if (_selectedVariant.value.order != order) {
            val first = CreatureCatalog.byOrder(order).first()
            selectVariant(first)
        }
    }

    fun selectVariant(variant: SpeciesVariant) {
        _selectedVariant.value = variant
        _selectedOrder.value = variant.order
        simulation.selectVariant(variant)
        viewModelScope.launch {
            prefsRepo.setSelectedVariant(variant.id)
        }
    }

    fun openSpeciesSheet(order: CreatureOrder? = null) {
        if (order != null) selectOrder(order)
        _showSpeciesSheet.value = true
    }

    fun closeSpeciesSheet() {
        _showSpeciesSheet.value = false
    }

    fun openCodex() {
        _showCodex.value = true
    }

    fun closeCodex() {
        _showCodex.value = false
    }

    fun toggleSound() {
        val next = !audio.enabled
        audio.enabled = next
        viewModelScope.launch {
            prefsRepo.setSoundEnabled(next)
        }
    }

    fun startHunt() {
        _showSpeciesSheet.value = false
        _showCodex.value = false
        simulation.startNewHunt(_selectedVariant.value)
        _hud.value = simulation.buildHudSnapshot()
    }

    fun togglePause() {
        simulation.togglePause()
        _hud.value = simulation.buildHudSnapshot()
    }

    fun returnToTitle() {
        simulation.setupAttractWorld()
        _hud.value = simulation.buildHudSnapshot()
    }

    fun continueEndless() {
        simulation.continueEndless()
        _hud.value = simulation.buildHudSnapshot()
    }

    fun onFrame(dt: Float) {
        simulation.step(dt)
        hudAccum += dt
        if (hudAccum >= 0.06f) { // ~16Hz smooth HUD updates without recomposing 60x/sec
            hudAccum = 0f
            _hud.value = simulation.buildHudSnapshot()
        }
    }

    fun updateJoystick(x: Float, y: Float) {
        simulation.joystickX = x
        simulation.joystickY = y
    }

    fun setDashHeld(held: Boolean) {
        simulation.dashHeld = held
    }

    fun triggerPrimary() {
        simulation.triggerPrimary()
        _hud.value = simulation.buildHudSnapshot()
    }

    fun triggerSpecial() {
        simulation.triggerSpecial()
        _hud.value = simulation.buildHudSnapshot()
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }
}
