package com.example.ronflometre.analyse

import android.content.Context
import android.util.Log
import org.tensorflow.lite.support.audio.TensorAudio
import org.tensorflow.lite.task.audio.classifier.AudioClassifier
import org.tensorflow.lite.task.core.BaseOptions

data class ResultatYamnet(
    val typeSon: TypeSonDetecte,
    val labelBrut: String,
    val confiance: Float
)

class ClassifieurYamnet(context: Context) {

    private val classifier: AudioClassifier
    private val tensorAudio: TensorAudio

    init {
        val baseOptions = BaseOptions.builder()
            .setNumThreads(2)
            .build()

        val options = AudioClassifier.AudioClassifierOptions.builder()
            .setBaseOptions(baseOptions)
            .setMaxResults(8)
            .setScoreThreshold(0.08f)
            .build()

        classifier = AudioClassifier.createFromFileAndOptions(context, "yamnet.tflite", options)
        tensorAudio = classifier.createInputTensorAudio()
    }

    fun classifierAudio(pcmShort: ShortArray): ResultatYamnet {
        if (pcmShort.isEmpty()) {
            return ResultatYamnet(TypeSonDetecte.BRUIT, "Silence", 0f)
        }

        val floatAudio = FloatArray(pcmShort.size) { i ->
            (pcmShort[i] / 32768.0f).coerceIn(-1.0f, 1.0f)
        }

        tensorAudio.load(floatAudio)
        val resultats = classifier.classify(tensorAudio)

        var scoreRonflement = 0f
        var scoreToux = 0f
        var scoreParasite = 0f
        var meilleurLabel = "Bruit"
        var meilleurScore = 0f

        for (classification in resultats) {
            for (categorie in classification.categories) {
                val label = categorie.label.lowercase()
                val score = categorie.score

                if (score > meilleurScore) {
                    meilleurScore = score
                    meilleurLabel = categorie.label
                }

                when {
                    // Ronflement et respiration nocturne
                    "snoring" in label || "snort" in label || "breathing" in label ||
                            "wheeze" in label || "gasp" in label || "grunt" in label ||
                            "groan" in label || "sigh" in label || "pant" in label -> {
                        if (score > scoreRonflement) scoreRonflement = score
                    }
                    // Toux et raclement de gorge
                    "cough" in label || "throat clearing" in label || "sneeze" in label -> {
                        if (score > scoreToux) scoreToux = score
                    }
                    // Bruits parasites à rejeter (voitures, portes, TV, musique, claquements)
                    "vehicle" in label || "car" in label || "traffic" in label ||
                            "engine" in label || "truck" in label || "bus" in label ||
                            "motorcycle" in label || "door" in label || "knock" in label ||
                            "tap" in label || "clatter" in label || "music" in label ||
                            "television" in label || "siren" in label || "alarm" in label -> {
                        if (score > scoreParasite) scoreParasite = score
                    }
                }
            }
        }

        Log.d(
            "RONFLO_DEBUG",
            "YAMNet top='$meilleurLabel' (${"%.2f".format(meilleurScore)}) | " +
                    "Ronf=${"%.2f".format(scoreRonflement)}, Toux=${"%.2f".format(scoreToux)}, Parasite=${"%.2f".format(scoreParasite)}"
        )

        // Si un bruit parasite domine nettement, on le classe en BRUIT pour le rejeter
        if (scoreParasite > 0.25f && scoreParasite > scoreRonflement && scoreParasite > scoreToux) {
            return ResultatYamnet(TypeSonDetecte.BRUIT, meilleurLabel, scoreParasite)
        }

        val maxCible = maxOf(scoreRonflement, scoreToux)
        return when {
            maxCible < 0.10f -> ResultatYamnet(TypeSonDetecte.BRUIT, meilleurLabel, meilleurScore)
            scoreToux >= 0.15f && scoreToux >= scoreRonflement * 0.75f ->
                ResultatYamnet(TypeSonDetecte.TOUX, meilleurLabel, scoreToux)
            scoreToux >= scoreRonflement ->
                ResultatYamnet(TypeSonDetecte.TOUX, meilleurLabel, scoreToux)
            else ->
                ResultatYamnet(TypeSonDetecte.RONFLEMENT, meilleurLabel, scoreRonflement)
        }
    }

    fun fermer() {
        classifier.close()
    }
}