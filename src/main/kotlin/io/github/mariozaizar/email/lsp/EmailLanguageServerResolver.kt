package io.github.mariozaizar.email.lsp

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.openapi.diagnostic.Logger
import io.github.mariozaizar.email.EmailConstants
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Duration

/**
 * Resolves how to launch `email-language-server` with zero external dependencies.
 *
 * Resolution order:
 * 1. `EMAIL_LANGUAGE_SERVER_PATH` environment variable (local `.cjs` bundle or executable)
 * 2. `email-language-server` executable on `PATH`
 * 3. Cached GitHub Release bundle (`~/.cache/email-language-server/<tag>/email-language-server.cjs`),
 *    downloaded on first run and verified against its published `.sha256` checksum.
 */
class EmailLanguageServerResolver(
    private val env: Map<String, String> = System.getenv(),
    private val cacheRoot: Path = defaultCacheRoot(),
    private val downloader: (String) -> ByteArray = ::defaultDownload,
    private val pathFinder: (String) -> Path? = ::defaultFindOnPath,
    private val configuredServerPath: String = "",
    private val configuredNodePath: String = "",
    private val configuredVersion: String = "",
    private val pinnedSha256: String = EmailConstants.DEFAULT_SERVER_SHA256,
    private val nodeResolver: () -> String = { resolveNodeExecutable(env, pathFinder, configuredNodePath) },
) {
    private val logger = Logger.getInstance(EmailLanguageServerResolver::class.java)

    fun resolveCommandLine(): GeneralCommandLine {
        val settingOverride = configuredServerPath.trim()
        if (settingOverride.isNotEmpty()) {
            val overridePath = Path.of(settingOverride)
            if (Files.isRegularFile(overridePath)) {
                return buildCommandLineForScriptOrBinary(overridePath)
            }
            logger.warn("Configured email-language-server path does not exist: $settingOverride")
        }

        val envOverride = env["EMAIL_LANGUAGE_SERVER_PATH"]?.trim().orEmpty()
        if (envOverride.isNotEmpty()) {
            val overridePath = Path.of(envOverride)
            if (Files.isRegularFile(overridePath)) {
                return buildCommandLineForScriptOrBinary(overridePath)
            }
            logger.warn("EMAIL_LANGUAGE_SERVER_PATH does not exist: $envOverride")
        }

        val pathBinary = pathFinder(EmailConstants.SERVER_BINARY_NAME)
        if (pathBinary != null && Files.isRegularFile(pathBinary)) {
            return GeneralCommandLine(pathBinary.toString(), "--stdio")
        }

        val version = configuredVersion.trim().takeIf { it.isNotEmpty() }
            ?: env["EMAIL_LS_VERSION"]?.trim()?.takeIf { it.isNotEmpty() }
            ?: EmailConstants.DEFAULT_SERVER_VERSION
        val bundlePath = ensureCachedBundle(version)
        return GeneralCommandLine(nodeResolver(), bundlePath.toString(), "--stdio")
    }

    internal fun ensureCachedBundle(version: String): Path {
        val versionDir = cacheRoot.resolve(version)
        val bundlePath = versionDir.resolve(EmailConstants.SERVER_ASSET_NAME)
        if (Files.isRegularFile(bundlePath)) {
            return bundlePath
        }

        Files.createDirectories(versionDir)
        val releaseBase = "${EmailConstants.RELEASE_BASE_URL}/$version"
        val bundleBytes = downloader("$releaseBase/${EmailConstants.SERVER_ASSET_NAME}")
        val expectedChecksum = if (version == EmailConstants.DEFAULT_SERVER_VERSION && pinnedSha256.isNotEmpty()) {
            pinnedSha256
        } else {
            downloader("$releaseBase/${EmailConstants.SERVER_CHECKSUM_ASSET_NAME}").decodeToString()
        }

        verifySha256(bundleBytes, expectedChecksum)

        val tmpFile = Files.createTempFile(versionDir, ".email-ls-", ".tmp")
        try {
            Files.write(tmpFile, bundleBytes)
            Files.move(tmpFile, bundlePath, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(tmpFile)
        }

        return bundlePath
    }

    private fun buildCommandLineForScriptOrBinary(path: Path): GeneralCommandLine {
        val name = path.fileName.toString().lowercase()
        return if (name.endsWith(".cjs") || name.endsWith(".mjs") || name.endsWith(".js")) {
            GeneralCommandLine(nodeResolver(), path.toString(), "--stdio")
        } else {
            GeneralCommandLine(path.toString(), "--stdio")
        }
    }

    companion object {
        internal fun defaultCacheRoot(): Path =
            Path.of(System.getProperty("user.home"), ".cache", "email-language-server")

        internal fun verifySha256(bundleBytes: ByteArray, checksumContent: String) {
            val expectedHash = checksumContent
                .trim()
                .split(Regex("\\s+"))
                .firstOrNull()
                ?.lowercase()
                ?.takeIf { it.matches(Regex("[0-9a-f]{64}")) }
                ?: error("Invalid SHA-256 checksum format for ${EmailConstants.SERVER_ASSET_NAME}")

            val actualHash = sha256Hex(bundleBytes)
            if (actualHash != expectedHash) {
                error(
                    "SHA-256 mismatch for ${EmailConstants.SERVER_ASSET_NAME}: " +
                        "expected $expectedHash, got $actualHash",
                )
            }
        }

        internal fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return digest.joinToString("") { "%02x".format(it) }
        }

        internal fun resolveNodeExecutable(
            env: Map<String, String> = System.getenv(),
            pathFinder: (String) -> Path? = ::defaultFindOnPath,
            configuredNodePath: String = "",
        ): String {
            val settingNode = configuredNodePath.trim()
            if (settingNode.isNotEmpty() && Files.isRegularFile(Path.of(settingNode))) {
                return settingNode
            }

            val envNode = env["NODE_BINARY"]?.trim().orEmpty()
            if (envNode.isNotEmpty() && Files.isRegularFile(Path.of(envNode))) {
                return envNode
            }

            pathFinder("node")?.let { return it.toString() }

            val commonLocations = listOf(
                "/opt/homebrew/bin/node",
                "/usr/local/bin/node",
                "/usr/bin/node",
            )
            for (candidate in commonLocations) {
                if (Files.isRegularFile(Path.of(candidate))) {
                    return candidate
                }
            }

            return "node"
        }

        private fun defaultFindOnPath(executableName: String): Path? {
            val pathEnv = System.getenv("PATH") ?: return null
            val isWindows = System.getProperty("os.name").orEmpty().lowercase().contains("win")
            val candidates = if (isWindows) {
                listOf("$executableName.cmd", "$executableName.exe", executableName)
            } else {
                listOf(executableName)
            }
            for (dir in pathEnv.split(File.pathSeparatorChar)) {
                if (dir.isBlank()) continue
                for (candidate in candidates) {
                    val file = Path.of(dir, candidate)
                    if (Files.isRegularFile(file) && Files.isExecutable(file)) {
                        return file
                    }
                }
            }
            return null
        }

        private fun defaultDownload(url: String): ByteArray {
            val client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(15))
                .build()
            val request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", "jetbrains-email")
                .GET()
                .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofByteArray())
            if (response.statusCode() !in 200..299) {
                error("Failed to download $url (HTTP ${response.statusCode()})")
            }
            return response.body()
        }
    }
}
