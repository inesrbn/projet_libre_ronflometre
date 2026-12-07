package com.example.ronflometre.audio

import android.content.ContextWrapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Tests unitaires pour AudioRecorder (calculerVolumeDb)
class AudioRecorderTests {

    private val fakeContext = object : ContextWrapper(null) {}
    private val recorder = AudioRecorder(fakeContext)

    @Test
    fun calculerVolumeDb_silence_retourne0() {
        val bufferSilence = ShortArray(1024) { 0 }
        val db = recorder.calculerVolumeDb(bufferSilence, bufferSilence.size)
        assertEquals(0f, db, 0.01f)
    }

    @Test
    fun calculerVolumeDb_sonFortPlusGrandQueSonFaible() {
        val bufferFaible = ShortArray(1024) { 200 }
        val bufferFort = ShortArray(1024) { 15000 }

        val dbFaible = recorder.calculerVolumeDb(bufferFaible, bufferFaible.size)
        val dbFort = recorder.calculerVolumeDb(bufferFort, bufferFort.size)

        assertTrue(dbFort > dbFaible)
    }

    @Test
    fun calculerVolumeDb_toujoursEntre0et90() {
        val bufferMax = ShortArray(1024) { Short.MAX_VALUE }
        val bufferMin = ShortArray(1024) { 0 }
        val bufferMoyen = ShortArray(1024) { 2000 }

        val dbMax = recorder.calculerVolumeDb(bufferMax, bufferMax.size)
        val dbMin = recorder.calculerVolumeDb(bufferMin, bufferMin.size)
        val dbMoyen = recorder.calculerVolumeDb(bufferMoyen, bufferMoyen.size)

        assertTrue(dbMin in 0f..90f)
        assertTrue(dbMoyen in 0f..90f)
        assertTrue(dbMax in 0f..90f)
    }
}
