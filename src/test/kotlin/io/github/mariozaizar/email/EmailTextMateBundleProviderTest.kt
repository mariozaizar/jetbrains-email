package io.github.mariozaizar.email

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class EmailTextMateBundleProviderTest {
    @Test
    fun `defines all supported email extensions`() {
        assertEquals(setOf("eml", "mbox", "mbx", "mboxz", "msg"), EmailConstants.SUPPORTED_EXTENSIONS)
    }

    @Test
    fun `extracts bundled TextMate grammar files to target directory`() {
        val tempDir = Files.createTempDirectory("email-tm-test")
        try {
            val provider = EmailTextMateBundleProvider()
            val extracted = provider.extractBundledGrammar(baseDir = tempDir, version = "0.1.0")

            for (relative in EmailTextMateBundleProvider.BUNDLE_FILES) {
                assertTrue("Expected $relative to exist", Files.isRegularFile(extracted.resolve(relative)))
            }
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }
}
