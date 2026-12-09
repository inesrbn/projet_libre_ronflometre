package com.example.ronflometre.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.ronflometre.MainActivity
import com.example.ronflometre.data.Evenement
import com.example.ronflometre.data.NuitRepository
import com.example.ronflometre.data.calculerQualite
import com.example.ronflometre.ui.duree
import com.example.ronflometre.ui.jour
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import com.example.ronflometre.data.SEUIL_QUALITE_BONNE
import com.example.ronflometre.data.SEUIL_QUALITE_MOYENNE

// Ce que le widget affiche : le résumé de la dernière nuit terminée
data class ResumeWidget(
    val qualite: Int, // en %
    val ronflementMs: Long, // temps total de ronflement
    val fin: Long // date de la nuit (heure de réveil)
)

// Le widget de l'écran d'accueil (Jetpack Glance)
class RonflometreWidget : GlanceAppWidget() {

    // appelé par Android quand le widget doit être dessiné
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // on lit la base avant de dessiner, sur un thread d'arrière-plan
        val resume = withContext(Dispatchers.IO) { chargerDerniereNuit(context) }

        // on dessine
        provideContent {
            GlanceTheme {
                ContenuWidget(resume)
            }
        }
    }

    // même calcul que le Journal : qualité et temps de ronflement de la dernière nuit
    private suspend fun chargerDerniereNuit(context: Context): ResumeWidget? {
        val repository = NuitRepository(context)
        // .first() : on prend une valeur du Flow (le widget n'écoute pas en continu)
        val nuit = repository.derniereNuit().first() ?: return null
        val fin = nuit.fin ?: return null
        val ronflements = repository.evenements(nuit.id).first()
            .filter { it.type == Evenement.RONFLEMENT }
        val ronflementMs = ronflements.sumOf { it.dureeMs }
        return ResumeWidget(
            qualite = calculerQualite(fin - nuit.debut, ronflementMs),
            ronflementMs = ronflementMs,
            fin = fin
        )
    }
}

@Composable
private fun ContenuWidget(resume: ResumeWidget?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(16.dp)
            .padding(12.dp)
            // un appui n'importe où sur le widget ouvre l'appli
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Ronflomètre",
            style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant)
        )
        Spacer(GlanceModifier.height(4.dp))

        if (resume == null) {
            // aucune nuit enregistrée
            Text(
                text = "Aucune nuit",
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface)
            )
            Text(
                text = "Touchez pour commencer",
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant)
            )
        } else {
            // même couleur que le cercle du Journal
            val couleur = when {
                resume.qualite >= SEUIL_QUALITE_BONNE -> GlanceTheme.colors.primary
                resume.qualite >= SEUIL_QUALITE_MOYENNE -> GlanceTheme.colors.tertiary
                else -> GlanceTheme.colors.error
            }
            Text(
                text = "${resume.qualite} %",
                style = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, color = couleur)
            )
            Text(
                text = "qualité · nuit du ${jour(resume.fin)}",
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant)
            )
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = "${duree(resume.ronflementMs)} de ronflement",
                style = TextStyle(fontSize = 13.sp, color = GlanceTheme.colors.onSurface)
            )
        }
    }
}

// le récepteur qu'Android appelle quand on pose le widget ou qu'il faut le mettre à jour
class RonflometreWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RonflometreWidget()
}