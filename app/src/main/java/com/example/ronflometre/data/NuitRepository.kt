package com.example.ronflometre.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlin.random.Random
import androidx.glance.appwidget.updateAll
import com.example.ronflometre.widget.RonflometreWidget

class NuitRepository(private val context: Context) {

    private val dao = RonflometreDatabase.getInstance(context).nuitDao()

    // Démarrer : crée la nuit et renvoie son id
    suspend fun commencerNuit(): Long =
        dao.insererNuit(Nuit(debut = System.currentTimeMillis()))

    // Arrêter : enregistre l'heure de fin
    suspend fun terminerNuit(nuitId: Long) {
        dao.terminerNuit(nuitId, System.currentTimeMillis())
        mettreAJourWidget()
    }

    // un son détecté pendant la nuit
    suspend fun ajouterEvenement(nuitId: Long, dureeMs: Long, volumeDb: Float, type: String, fichierAudio: String? = null) =
        dao.insererEvenement(
            Evenement(nuitId = nuitId, heure = System.currentTimeMillis(), dureeMs = dureeMs, volumeDb = volumeDb, type = type, fichierAudio = fichierAudio)
        )

    fun derniereNuit(): Flow<Nuit?> = dao.derniereNuit()
    fun toutesLesNuits(): Flow<List<Nuit>> = dao.toutesLesNuits()
    fun evenements(nuitId: Long): Flow<List<Evenement>> = dao.evenementsDeLaNuit(nuitId)

    fun tousLesEvenements(): Flow<List<Evenement>> = dao.tousLesEvenements()

    suspend fun supprimerToutesLesNuits() {
        dao.supprimerToutesLesNuits()
        mettreAJourWidget()
    }
    // Pour tester le Journal sans micro : une fausse nuit de 23 h 30 à 7 h 00 avec des sons inventés
    suspend fun creerNuitDeDemo() {
        val maintenant = System.currentTimeMillis()
        val fin = maintenant - 60_000L
        val debut = fin - (7.5 * 60 * 60 * 1000).toLong()
        val nuitId = dao.insererNuit(Nuit(debut = debut))
        val evenements = List(25) {
            val estRonflement = Random.nextInt(100) < 70
            Evenement(
                nuitId = nuitId,
                heure = debut + Random.nextLong(fin - debut),
                dureeMs = if (estRonflement) Random.nextLong(2_000, 15_000) else Random.nextLong(500, 3_000),
                volumeDb = Random.nextInt(40, 70).toFloat(),
                type = if (estRonflement) Evenement.RONFLEMENT else Evenement.BRUIT
            )
        }
        dao.insererEvenements(evenements)
        dao.terminerNuit(nuitId, fin)
        mettreAJourWidget()
    }

    // redessine le widget de l'écran d'accueil avec les nouvelles données
    private suspend fun mettreAJourWidget() {
        RonflometreWidget().updateAll(context.applicationContext)
    }
}
