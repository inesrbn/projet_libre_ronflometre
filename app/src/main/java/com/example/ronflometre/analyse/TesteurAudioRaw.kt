package com.example.ronflometre.analyse

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import java.nio.ByteOrder

object TesteurAudioRaw {

    private const val TAG = "TEST_RONFLEMENT"

    fun testerFichierAudio(context: Context, resId: Int, nomTest: String) {
        Thread {
            try {
                val pcm16k = decoderEnPcm16kMono(context, resId)
                if (pcm16k.isEmpty()) {
                    Log.e(TAG, "[$nomTest] Impossible de décoder le fichier audio.")
                    return@Thread
                }

                val detecteur = DetecteurRonflement(
                    frequenceEchantillonnage = 16000,
                    seuilVolumeRms = 250.0
                )

                val tailleFenetre = 16000 // Fenêtres de 1 seconde
                var index = 0
                var seconde = 1

                Log.i(TAG, "=== Début du test : $nomTest (${pcm16k.size / 16000}s) ===")

                while (index + tailleFenetre <= pcm16k.size) {
                    val fenetre = pcm16k.copyOfRange(index, index + tailleFenetre)
                    val res = detecteur.analyserFenetre(fenetre)
                    val ratioGravesTotal = res.ratioInfraGraves + res.ratioGravesGorge

                    Log.d(
                        TAG,
                        "[$nomTest] Sec $seconde -> Type=${res.typeSon.libelleJournal} | " +
                                "RMS=${"%.1f".format(res.volumeRms)} | " +
                                "Graves=${"%.0f".format(ratioGravesTotal * 100)}% " +
                                "(Infra=${"%.0f".format(res.ratioInfraGraves * 100)}%, Gorge=${"%.0f".format(res.ratioGravesGorge * 100)}%) | " +
                                "Mediums=${"%.0f".format(res.ratioMediums * 100)}% | " +
                                "Crete=${"%.1f".format(res.facteurCrete)}"
                    )

                    index += tailleFenetre
                    seconde++
                }

                Log.i(TAG, "=== Fin du test : $nomTest ===")
            } catch (e: Exception) {
                Log.e(TAG, "[$nomTest] Erreur lors du test : ${e.message}", e)
            }
        }.start()
    }

    private fun decoderEnPcm16kMono(context: Context, resId: Int): ShortArray {
        val extractor = MediaExtractor()
        val afd = context.resources.openRawResourceFd(resId)
        extractor.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
        afd.close()

        var trackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith("audio/")) {
                trackIndex = i
                format = f
                break
            }
        }

        if (trackIndex < 0 || format == null) {
            extractor.release()
            return ShortArray(0)
        }

        extractor.selectTrack(trackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME)!!
        val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val echantillonsBruts = ArrayList<Short>()
        val bufferInfo = MediaCodec.BufferInfo()
        var finEntree = false
        var finSortie = false

        while (!finSortie) {
            if (!finEntree) {
                val inputIndex = codec.dequeueInputBuffer(10000)
                if (inputIndex >= 0) {
                    val inputBuffer = codec.getInputBuffer(inputIndex)!!
                    val sampleSize = extractor.readSampleData(inputBuffer, 0)
                    if (sampleSize < 0) {
                        codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        finEntree = true
                    } else {
                        codec.queueInputBuffer(inputIndex, 0, sampleSize, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }

            val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 10000)
            if (outputIndex >= 0) {
                val outputBuffer = codec.getOutputBuffer(outputIndex)!!
                val shortBuffer = outputBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                val nbShorts = shortBuffer.remaining()

                if (channelCount == 1) {
                    for (i in 0 until nbShorts) {
                        echantillonsBruts.add(shortBuffer.get(i))
                    }
                } else {
                    var i = 0
                    while (i + channelCount <= nbShorts) {
                        var somme = 0
                        for (c in 0 until channelCount) {
                            somme += shortBuffer.get(i + c)
                        }
                        echantillonsBruts.add((somme / channelCount).toShort())
                        i += channelCount
                    }
                }

                codec.releaseOutputBuffer(outputIndex, false)
                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    finSortie = true
                }
            }
        }

        codec.stop()
        codec.release()
        extractor.release()

        if (sampleRate == 16000) {
            return ShortArray(echantillonsBruts.size) { echantillonsBruts[it] }
        }

        val ratio = sampleRate.toDouble() / 16000.0
        val nouvelleTaille = (echantillonsBruts.size / ratio).toInt()
        return ShortArray(nouvelleTaille) { i ->
            val indexSource = (i * ratio).toInt().coerceIn(0, echantillonsBruts.size - 1)
            echantillonsBruts[indexSource]
        }
    }
}