package com.example.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ModelDownloaderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `verifySha256 matches known digest and rejects mismatch`() {
        val file = tempFolder.newFile("sample.bin")
        file.writeText("superwhisper-offline-test")

        val actual = ModelDownloader.computeSha256(file)
        assertTrue(ModelDownloader.verifySha256(file, actual))
        assertTrue(ModelDownloader.verifySha256(file, actual.uppercase()))
        assertFalse(ModelDownloader.verifySha256(file, "0".repeat(64)))
    }

    @Test
    fun `hasAllModelFiles returns false when directory is empty`() {
        val dir = tempFolder.newFolder("empty-model")
        assertFalse(ModelDownloader.hasAllModelFiles(dir))
        assertEquals(0L, ModelDownloader.computeDownloadedBytes(dir))
    }

    @Test
    fun `computeDownloadedBytes sums partial files capped at expected size`() {
        val dir = tempFolder.newFolder("partial-model")
        val part = File(dir, "${ModelDownloader.MODEL_FILES.first().fileName}.part")
        part.writeBytes(ByteArray(1024))

        assertEquals(1024L, ModelDownloader.computeDownloadedBytes(dir))
    }

    @Test
    fun `formatMb renders expected megabyte label`() {
        assertEquals("153.2 MB", ModelDownloader.formatMb(ModelDownloader.TOTAL_BYTES))
    }
}
