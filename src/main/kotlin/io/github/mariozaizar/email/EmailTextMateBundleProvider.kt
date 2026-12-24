package io.github.mariozaizar.email

import com.intellij.openapi.application.PathManager
import com.intellij.openapi.diagnostic.Logger
import org.jetbrains.plugins.textmate.api.TextMateBundleProvider
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

class EmailTextMateBundleProvider : TextMateBundleProvider {
    private val logger = Logger.getInstance(EmailTextMateBundleProvider::class.java)

    override fun getBundles(): List<TextMateBundleProvider.PluginBundle> {
        return try {
            val bundleDir = extractBundledGrammar()
            listOf(TextMateBundleProvider.PluginBundle("Email", bundleDir))
        } catch (e: Exception) {
            logger.warn("Failed to extract bundled Email TextMate grammar", e)
            emptyList()
        }
    }

    internal fun extractBundledGrammar(
        baseDir: Path = PathManager.getSystemDir().resolve("jetbrains-email").resolve("textmate"),
        version: String = computeBundleFingerprint(),
    ): Path {
        val targetDir = baseDir.resolve(version).resolve("email")
        val markerFile = targetDir.resolve(".extracted")
        if (Files.isRegularFile(markerFile) && BUNDLE_FILES.all { Files.isRegularFile(targetDir.resolve(it)) }) {
            return targetDir
        }

        val classLoader = javaClass.classLoader
        for (relativePath in BUNDLE_FILES) {
            val resourcePath = "$RESOURCE_ROOT/$relativePath"
            val destFile = targetDir.resolve(relativePath)
            Files.createDirectories(destFile.parent)
            classLoader.getResourceAsStream(resourcePath)?.use { input ->
                val tmpFile = Files.createTempFile(destFile.parent, ".tm-", ".tmp")
                try {
                    Files.copy(input, tmpFile, StandardCopyOption.REPLACE_EXISTING)
                    Files.move(tmpFile, destFile, StandardCopyOption.REPLACE_EXISTING)
                } finally {
                    Files.deleteIfExists(tmpFile)
                }
            } ?: error("Missing bundled TextMate resource: $resourcePath")
        }

        Files.writeString(markerFile, version)
        return targetDir
    }

    private fun computeBundleFingerprint(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val classLoader = javaClass.classLoader
        for (relativePath in BUNDLE_FILES) {
            val resourcePath = "$RESOURCE_ROOT/$relativePath"
            val bytes = classLoader.getResourceAsStream(resourcePath)?.use { it.readBytes() }
                ?: error("Missing bundled TextMate resource: $resourcePath")
            digest.update(bytes)
        }
        return digest.digest().take(8).joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val RESOURCE_ROOT = "textmate/email"
        internal val BUNDLE_FILES: List<String> = listOf(
            "package.json",
            "language-configuration.json",
            "syntaxes/email.tmLanguage.json",
        )
    }
}
