package com.example.ronflometre.ui.screens.nuit

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.ronflometre.audio.EcouteService
import kotlinx.coroutines.flow.StateFlow

class NuitViewModel(application: Application) : AndroidViewModel(application) {

    val volumeDb: StateFlow<Float> = EcouteService.volumeDb
    val estEnEcoute: StateFlow<Boolean> = EcouteService.estEnService

    fun demarrerEcoute() {
        EcouteService.demarrer(getApplication())
    }

    // termine la nuit, arrête le Foreground Service puis prévient l'écran (pour aller au Journal)
    fun arreter(onTermine: () -> Unit) {
        EcouteService.arreter(getApplication())
        onTermine()
    }
}
