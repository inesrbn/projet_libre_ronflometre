package com.example.ronflometre.analyse

import android.content.Context

data class ResultatYamnet(
    val typeSon: TypeSonDetecte,
    val labelBrut: String,
    val confiance: Float
)

class ClassifieurYamnet(
    @Suppress("UNUSED_PARAMETER") context: Context
) {
    fun classifierAudio(pcmShort: ShortArray): ResultatYamnet {
        if (pcmShort.isEmpty()) {
            return ResultatYamnet(TypeSonDetecte.BRUIT, "Silence", 0f)
        }
        return ResultatYamnet(TypeSonDetecte.BRUIT, "Indisponible", 0f)
    }

    fun fermer() {
        // Rien à libérer sans AudioClassifier
    }
}