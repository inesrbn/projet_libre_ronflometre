package com.example.ronflometre.audio

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.ronflometre.MainActivity
import com.example.ronflometre.R
import com.example.ronflometre.analyse.ClassifieurYamnet
import com.example.ronflometre.analyse.DetecteurRonflement
import com.example.ronflometre.analyse.TypeSonDetecte
import com.example.ronflometre.data.Evenement
import com.example.ronflometre.data.NuitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class EcouteService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var repository: NuitRepository
    private lateinit var audioRecorder: AudioRecorder

    private var classifieurYamnet: ClassifieurYamnet? = null
    private val detecteurRonflement = DetecteurRonflement(
        frequenceEchantillonnage = AudioRecorder.SAMPLE_RATE,
        seuilVolumeRms = 25.0
    )

    private var wakeLock: PowerManager.WakeLock? = null
    private var nuitId: Long? = null

    private var seuilDynamiqueDb: Float = 20f

    private var debutSonFort: Long? = null
    private var dernierMomentBruit: Long = 0L
    private var maxVolumeSonFort: Float = 0f
    private var dernierEnregistrementMs: Long = 0L
    private var estEnFinalisation: Boolean = false
    private val tamponAudioRonflement = ArrayList<Short>()

    companion object {
        const val CHANNEL_ID = "ronflometre_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.example.ronflometre.ACTION_START"
        const val ACTION_STOP = "com.example.ronflometre.ACTION_STOP"

        private const val DELAI_SILENCE_FIN_MS = 1500L
        private const val DUREE_MIN_SON_MS = 350L
        private const val DUREE_MAX_SON_MS = 20_000L
        private const val COOLDOWN_APRES_CAPTURE_MS = 1500L

        private val _volumeDb = MutableStateFlow(0f)
        val volumeDb: StateFlow<Float> = _volumeDb.asStateFlow()

        private val _estEnService = MutableStateFlow(false)
        val estEnService: StateFlow<Boolean> = _estEnService.asStateFlow()

        fun demarrer(context: Context) {
            val intent = Intent(context, EcouteService::class.java).apply { action = ACTION_START }
            ContextCompat.startForegroundService(context, intent)
        }

        fun arreter(context: Context) {
            _estEnService.value = false
            _volumeDb.value = 0f
            val intent = Intent(context, EcouteService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = NuitRepository(applicationContext)
        audioRecorder = AudioRecorder(applicationContext)
        try {
            classifieurYamnet = ClassifieurYamnet(applicationContext)
            Log.d("RONFLO_DEBUG", "YAMNet chargé")
        } catch (e: Exception) {
            Log.e("RONFLO_DEBUG", "YAMNet absent, repli FFT : ${e.message}")
        }
        creerCanalNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> demarrerEcouteForeground()
            ACTION_STOP -> arreterService()
        }
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        arreterService()
    }

    @SuppressLint("WakelockTimeout")
    private fun demarrerEcouteForeground() {
        if (_estEnService.value) return

        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Ronflometre::EcouteWakeLock").apply {
            acquire(10 * 60 * 60 * 1000L)
        }

        val notification = creerNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        _estEnService.value = true
        reinitialiserTampon()

        serviceScope.launch {
            val idCree = repository.commencerNuit()
            nuitId = idCree
            Log.d("RONFLO_DEBUG", "Nuit démarrée id=$idCree | seuil=${seuilDynamiqueDb}dB")

            audioRecorder.demarrer(serviceScope) { buffer, readCount, db ->
                _volumeDb.value = db
                val copieBuffer = buffer.copyOf(readCount)
                serviceScope.launch {
                    analyserVolumeEtTampon(copieBuffer, readCount, db)
                }
            }
        }
    }

    private suspend fun analyserVolumeEtTampon(buffer: ShortArray, readCount: Int, volumeDb: Float) {
        if (estEnFinalisation) return
        val maintenant = System.currentTimeMillis()

        if (volumeDb > seuilDynamiqueDb) {
            if (debutSonFort == null) {
                if ((maintenant - dernierEnregistrementMs) < COOLDOWN_APRES_CAPTURE_MS) {
                    return
                }
                debutSonFort = maintenant
                maxVolumeSonFort = volumeDb
                tamponAudioRonflement.clear()
                Log.d("RONFLO_DEBUG", "Capture démarrée à ${"%.1f".format(volumeDb)} dB (seuil=$seuilDynamiqueDb)")
            } else if (volumeDb > maxVolumeSonFort) {
                maxVolumeSonFort = volumeDb
            }

            dernierMomentBruit = maintenant

            for (i in 0 until readCount) {
                tamponAudioRonflement.add(buffer[i])
            }

            val debut = debutSonFort
            if (debut != null && (maintenant - debut) >= DUREE_MAX_SON_MS) {
                finaliserSonEnCours(maintenant)
            }
        } else if (debutSonFort != null) {
            for (i in 0 until readCount) {
                tamponAudioRonflement.add(buffer[i])
            }

            if ((maintenant - dernierMomentBruit) >= DELAI_SILENCE_FIN_MS) {
                finaliserSonEnCours(dernierMomentBruit)
            }
        }
    }

    private suspend fun finaliserSonEnCours(finReelleMs: Long = System.currentTimeMillis()) {
        if (estEnFinalisation) return
        estEnFinalisation = true

        try {
            val idNuit = nuitId ?: return
            val debut = debutSonFort ?: return
            val echantillonsSnapshot = tamponAudioRonflement.toShortArray()
            val volumeMaxSnapshot = maxVolumeSonFort

            reinitialiserTampon()
            dernierEnregistrementMs = System.currentTimeMillis()

            val dureeMs = (finReelleMs - debut).coerceAtLeast(0L)
            if (dureeMs >= DUREE_MIN_SON_MS && echantillonsSnapshot.isNotEmpty()) {
                val echantillonsSilenceFin = (((System.currentTimeMillis() - finReelleMs) * AudioRecorder.SAMPLE_RATE) / 1000L)
                    .toInt()
                    .coerceAtLeast(0)
                val tailleUtile = (echantillonsSnapshot.size - echantillonsSilenceFin).coerceAtLeast(1)
                val pcmArray = echantillonsSnapshot.copyOfRange(0, tailleUtile)

                val tailleAnalyse = minOf(pcmArray.size, (AudioRecorder.SAMPLE_RATE * 3).toInt())
                val extraitAnalyse = pcmArray.copyOfRange(
                    pcmArray.size - tailleAnalyse,
                    pcmArray.size
                )
                val resultatYamnet = classifieurYamnet?.classifierAudio(extraitAnalyse)
                val typeYamnet = resultatYamnet?.typeSon
                val labelBrut = resultatYamnet?.labelBrut?.lowercase().orEmpty()

                val estParasiteClair = ("speech" in labelBrut || "music" in labelBrut ||
                        "vehicle" in labelBrut || "car" in labelBrut || "traffic" in labelBrut ||
                        "door" in labelBrut || "knock" in labelBrut || "television" in labelBrut) &&
                        (resultatYamnet?.confiance ?: 0f) >= 0.25f

                if (estParasiteClair) {
                    Log.d("RONFLO_DEBUG", "Bruit parasite rejeté : $labelBrut (${dureeMs}ms)")
                    return
                }

                val analyseFft = detecteurRonflement.analyserFenetre(extraitAnalyse)
                val typeFinal = when {
                    typeYamnet == TypeSonDetecte.TOUX -> TypeSonDetecte.TOUX
                    typeYamnet == TypeSonDetecte.RONFLEMENT -> TypeSonDetecte.RONFLEMENT
                    else -> analyseFft.typeSon
                }

                Log.d(
                    "RONFLO_DEBUG",
                    "Analyse (${dureeMs}ms, max=${"%.1f".format(volumeMaxSnapshot)}dB) -> typeFinal=$typeFinal | " +
                            "rms=${"%.1f".format(analyseFft.volumeRms)} graves=${"%.2f".format(analyseFft.ratioInfraGraves + analyseFft.ratioGravesGorge)} " +
                            "med=${"%.2f".format(analyseFft.ratioMediums)} cent=${"%.0f".format(analyseFft.centroideSpectralHz)}Hz " +
                            "zcr=${"%.3f".format(analyseFft.zcr)} mod=${"%.2f".format(analyseFft.indiceModulation)}"
                )

                // On ne garde que les ronflements et les toux : bruits et voitures sont ignorés
                if (typeFinal != TypeSonDetecte.RONFLEMENT && typeFinal != TypeSonDetecte.TOUX) {
                    Log.d("RONFLO_DEBUG", "Son ignoré : $typeFinal (${dureeMs}ms)")
                    return
                }

                val etiquetteType = if (typeFinal == TypeSonDetecte.TOUX) {
                    Evenement.TOUX
                } else {
                    Evenement.RONFLEMENT
                }

                val dossierSons = File(filesDir, "sons").apply { mkdirs() }
                val prefixe = etiquetteType.lowercase()
                val fichierWav = File(dossierSons, "${prefixe}_${debut}_${System.currentTimeMillis()}.wav")

                val cheminFichierWav = if (AudioWavWriter.sauvegarderExtraitWav(fichierWav, pcmArray, pcmArray.size)) {
                    fichierWav.absolutePath
                } else {
                    null
                }

                Log.d("RONFLO_DEBUG", "Sauvegardé : $etiquetteType (${dureeMs}ms) | YAMNet='$labelBrut'")
                repository.ajouterEvenement(idNuit, dureeMs, volumeMaxSnapshot, etiquetteType, cheminFichierWav)
            }
        } finally {
            estEnFinalisation = false
        }
    }

    private fun reinitialiserTampon() {
        debutSonFort = null
        dernierMomentBruit = 0L
        maxVolumeSonFort = 0f
        tamponAudioRonflement.clear()
    }

    private fun arreterService() {
        audioRecorder.arreter()
        _volumeDb.value = 0f
        _estEnService.value = false

        wakeLock?.let {
            if (it.isHeld) it.release()
        }
        wakeLock = null

        serviceScope.launch {
            withContext(NonCancellable) {
                if (debutSonFort != null) {
                    val fin = if (dernierMomentBruit > 0L) dernierMomentBruit else System.currentTimeMillis()
                    finaliserSonEnCours(fin)
                }
                nuitId?.let {
                    repository.terminerNuit(it)
                    Log.d("RONFLO_DEBUG", "Nuit id=$it terminée")
                }
                nuitId = null
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun creerCanalNotification() {
        val canal = NotificationChannel(
            CHANNEL_ID,
            "Écoute de la nuit",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(canal)
    }

    private fun creerNotification(): Notification {
        val intentAccueil = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntentAccueil = PendingIntent.getActivity(
            this, 0, intentAccueil, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val intentArreter = Intent(this, EcouteService::class.java).apply { action = ACTION_STOP }
        val pendingIntentArreter = PendingIntent.getService(
            this, 1, intentArreter, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🌙 Écoute de la nuit en cours...")
            .setContentText("Le Ronflomètre analyse votre sommeil.")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntentAccueil)
            .addAction(android.R.drawable.ic_media_pause, "Arrêter", pendingIntentArreter)
            .setOngoing(true)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        audioRecorder.arreter()
        classifieurYamnet?.fermer()
        wakeLock?.let {
            if (it.isHeld) it.release()
        }
        wakeLock = null
        _estEnService.value = false
        serviceScope.cancel()
    }
}