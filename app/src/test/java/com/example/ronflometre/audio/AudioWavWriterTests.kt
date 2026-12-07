package com.example.ronflometre.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

// Tests unitaires pour AudioWavWriter (structure du fichier WAV)
class AudioWavWriterTests {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun sauvegarderExtraitWav_creeEnTete44Octets_commenceParRIFF_etContientWAVEEt16000Hz() {
        // Arrange
        val fichier = File(tempFolder.root, "test.wav")
        val bufferPcm = ShortArray(1600) { 500 } // 0,1s de son

        // Act
        val succes = AudioWavWriter.sauvegarderExtraitWav(fichier, bufferPcm, bufferPcm.size)

        // Assert
        assertTrue(succes)
        assertTrue(fichier.exists())

        val bytes = fichier.readBytes()
        // 1. En-tête de 44 octets
        assertTrue(bytes.size >= 44)

        // 2. Commence par "RIFF"
        val riffHeader = String(bytes, 0, 4)
        assertEquals("RIFF", riffHeader)

        // 3. Contient "WAVE"
        val waveHeader = String(bytes, 8, 4)
        assertEquals("WAVE", waveHeader)

        // 4. Fréquence de 16 000 Hz
        val sampleRate = ByteBuffer.wrap(bytes, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int
        assertEquals(16000, sampleRate)
    }
}
