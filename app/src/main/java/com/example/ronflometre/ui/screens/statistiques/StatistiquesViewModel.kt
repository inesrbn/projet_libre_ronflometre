package com.example.ronflometre.ui.screens.statistiques

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ronflometre.data.Evenement
import com.example.ronflometre.data.Nuit
import com.example.ronflometre.data.NuitRepository
import com.example.ronflometre.data.calculerQualite
import com.example.ronflometre.data.calculerTaux
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

// Le résumé d'une nuit, calculé à partir de la nuit et de ses sons
data class ResumeNuit(
    val debut: Long,           // pour la date sous la barre du graphique
    val dureeMs: Long,         // temps au lit
    val ronflementMs: Long,    // temps total de ronflement
    val qualite: Int,          // en %
    val taux: Double,          // ronflements par heure
    val coucherMinutes: Int,   // heure de coucher, en minutes depuis minuit
    val reveilMinutes: Int     // heure de réveil, en minutes depuis minuit
)

// Tout ce que les écrans Statistiques et Profil affichent
data class StatistiquesUiState(
    val chargement: Boolean = true,
    val nuits: List<ResumeNuit> = emptyList()   // de la plus ancienne à la plus récente
) {
    val nombreNuits: Int get() = nuits.size

    // les moyennes sur toutes les nuits (0 s'il n'y a aucune nuit, pour éviter la division par 0)
    val qualiteMoyenne: Int get() = moyenne { it.qualite.toDouble() }.roundToInt()
    val dureeMoyenneMs: Long get() = moyenne { it.dureeMs.toDouble() }.toLong()
    val ronflementMoyenMs: Long get() = moyenne { it.ronflementMs.toDouble() }.toLong()
    val tauxMoyen: Double get() = moyenne { it.taux }
    val reveilMoyenMinutes: Int get() = moyenne { it.reveilMinutes.toDouble() }.roundToInt()

    // piège : la moyenne de 23:00 et 01:00 doit donner 00:00, pas 12:00
    // donc une heure de coucher avant midi (après minuit) compte +24 h : 01:00 -> 25:00
    val coucherMoyenMinutes: Int
        get() {
            val m = moyenne {
                if (it.coucherMinutes < 12 * 60) it.coucherMinutes + 24 * 60.0
                else it.coucherMinutes.toDouble()
            }
            return m.roundToInt() % (24 * 60)    // 25:00 -> 01:00
        }

    // moyenne d'une valeur sur toutes les nuits
    private fun moyenne(valeur: (ResumeNuit) -> Double): Double =
        if (nuits.isEmpty()) 0.0 else nuits.map(valeur).average()
}

class StatistiquesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = NuitRepository(application)

    // combine : dès que les nuits ou
    // les sons changent dans Room, on recalcule tout
    val uiState: StateFlow<StatistiquesUiState> =
        combine(repository.toutesLesNuits(), repository.tousLesEvenements()) { nuits, evenements ->
            // on range les sons par nuit : nuitId -> ses sons
            val sonsParNuit = evenements.groupBy { it.nuitId }
            val resumes = nuits
                .map { nuit -> resumer(nuit, sonsParNuit[nuit.id] ?: emptyList()) }
                .sortedBy { it.debut }          // la plus ancienne à gauche du graphique
            StatistiquesUiState(chargement = false, nuits = resumes)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatistiquesUiState())

    // bouton du Profil : supprime les nuits (et leurs sons, grâce au cascade)
    fun effacerNuits() {
        viewModelScope.launch { repository.supprimerToutesLesNuits() }
    }

    // calcule le résumé d'une nuit, avec les mêmes formules que le Journal
    private fun resumer(nuit: Nuit, evenements: List<Evenement>): ResumeNuit {
        val fin = nuit.fin ?: nuit.debut
        val duree = fin - nuit.debut
        val ronflements = evenements.filter { it.type == Evenement.RONFLEMENT }
        val ronflementMs = ronflements.sumOf { it.dureeMs }
        return ResumeNuit(
            debut = nuit.debut,
            dureeMs = duree,
            ronflementMs = ronflementMs,
            qualite = calculerQualite(duree, ronflementMs),
            taux = calculerTaux(duree, ronflements.size),
            coucherMinutes = minutesDepuisMinuit(nuit.debut),
            reveilMinutes = minutesDepuisMinuit(fin)
        )
    }

    private fun minutesDepuisMinuit(millis: Long): Int {
        val moment = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        return moment.hour * 60 + moment.minute
    }
}