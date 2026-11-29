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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.ronflometre.MainActivity
import com.example.ronflometre.R
import com.example.ronflometre.data.Evenement
import com.example.ronflometre.data.NuitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

// Service d'arrière-plan (Foreground Service) pour l'écoute continue du micro
class EcouteService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var repository: NuitRepository
    private lateinit var audioRecorder: AudioRecorder

    private var wakeLock: PowerManager.WakeLock? = null
    private var nuitId: Long? = null
    private var debutSonFort: Long? = null
    private var maxVolumeSonFort: Float = 0f
    private val tamponAudioRonflement = ArrayList<Short>()

    companion object {
        const val CHANNEL_ID = "ronflometre_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.example.ronflometre.ACTION_START"
        const val ACTION_STOP = "com.example.ronflometre.ACTION_STOP"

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

        // Maintien du processeur en éveil partiel pendant toute la nuit (Doze Mode)
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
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

        serviceScope.launch {
            nuitId = repository.commencerNuit()
            audioRecorder.demarrer(serviceScope) { buffer, readCount, db ->
                _volumeDb.value = db
                serviceScope.launch {
                    analyserVolumeEtTampon(buffer, readCount, db)
                }
            }
        }
    }

    private suspend fun analyserVolumeEtTampon(buffer: ShortArray, readCount: Int, volumeDb: Float) {
        val idNuit = nuitId ?: return
        val maintenant = System.currentTimeMillis()

        if (volumeDb > 45f) {
            if (debutSonFort == null) {
                debutSonFort = maintenant
                maxVolumeSonFort = volumeDb
                tamponAudioRonflement.clear()
            } else if (volumeDb > maxVolumeSonFort) {
                maxVolumeSonFort = volumeDb
            }

            // Accumuler les échantillons PCM réels du son
            for (i in 0 until readCount) {
                tamponAudioRonflement.add(buffer[i])
            }
        } else {
            debutSonFort?.let { debut ->
                val dureeMs = maintenant - debut
                if (dureeMs >= 1000L) {
                    val estRonflement = maxVolumeSonFort > 55f
                    val type = if (estRonflement) Evenement.RONFLEMENT else Evenement.BRUIT

                    var cheminFichierWav: String? = null
                    if (estRonflement && tamponAudioRonflement.isNotEmpty()) {
                        val dossierSons = File(filesDir, "sons").apply { mkdirs() }
                        val fichierWav = File(dossierSons, "ronflement_${maintenant}.wav")

                        val pcmArray = ShortArray(tamponAudioRonflement.size)
                        for (i in tamponAudioRonflement.indices) {
                            pcmArray[i] = tamponAudioRonflement[i]
                        }

                        if (AudioWavWriter.sauvegarderExtraitWav(fichierWav, pcmArray, pcmArray.size)) {
                            cheminFichierWav = fichierWav.absolutePath
                        }
                    }

                    repository.ajouterEvenement(idNuit, dureeMs, maxVolumeSonFort, type, cheminFichierWav)
                }
                debutSonFort = null
                maxVolumeSonFort = 0f
                tamponAudioRonflement.clear()
            }
        }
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
            nuitId?.let { repository.terminerNuit(it) }
            nuitId = null
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun creerCanalNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CHANNEL_ID,
                "Écoute de la nuit",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(canal)
        }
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
        wakeLock?.let {
            if (it.isHeld) it.release()
        }
        wakeLock = null
        _estEnService.value = false
        serviceScope.cancel()
    }
}
