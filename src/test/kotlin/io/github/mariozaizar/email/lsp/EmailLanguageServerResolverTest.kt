package io.github.mariozaizar.email.lsp

import io.github.mariozaizar.email.EmailConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.nio.file.Files

class EmailLanguageServerResolverTest {
    @Test
    fun `resolves EMAIL_LANGUAGE_SERVER_PATH script via node`() {
        val tempDir = Files.createTempDirectory("email-ls-test")
        try {
            val script = tempDir.resolve("custom-server.cjs")
            Files.writeString(script, "console.log('ok');")

            val resolver = EmailLanguageServerResolver(
                env = mapOf("EMAIL_LANGUAGE_SERVER_PATH" to script.toString()),
                cacheRoot = tempDir.resolve("cache"),
                pathFinder = { null },
                nodeResolver = { "/usr/local/bin/node" },
            )

            val cmd = resolver.resolveCommandLine()
            assertEquals("/usr/local/bin/node", cmd.exePath)
            assertEquals(listOf(script.toString(), "--stdio"), cmd.parametersList.list)
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `resolves email-language-server executable from PATH`() {
        val tempDir = Files.createTempDirectory("email-ls-path-test")
        try {
            val binary = tempDir.resolve("email-language-server")
            Files.writeString(binary, "#!/bin/sh\n")

            val resolver = EmailLanguageServerResolver(
                env = emptyMap(),
                cacheRoot = tempDir.resolve("cache"),
                pathFinder = { name -> if (name == EmailConstants.SERVER_BINARY_NAME) binary else null },
                nodeResolver = { "node" },
            )

            val cmd = resolver.resolveCommandLine()
            assertEquals(binary.toString(), cmd.exePath)
            assertEquals(listOf("--stdio"), cmd.parametersList.list)
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `downloads and verifies pinned SHA-256 for default release`() {
        val tempDir = Files.createTempDirectory("email-ls-pinned-test")
        try {
            val payload = "// email-language-server pinned bundle\n".toByteArray()
            val expectedSha = EmailLanguageServerResolver.sha256Hex(payload)
            var downloads = 0

            val resolver = EmailLanguageServerResolver(
                env = emptyMap(),
                cacheRoot = tempDir.resolve("cache"),
                downloader = {
                    downloads++
                    payload
                },
                pathFinder = { null },
                pinnedSha256 = expectedSha,
                nodeResolver = { "/opt/homebrew/bin/node" },
            )

            val first = resolver.resolveCommandLine()
            assertEquals("/opt/homebrew/bin/node", first.exePath)
            assertTrue(first.parametersList.list.first().endsWith("email-language-server.cjs"))
            assertEquals("--stdio", first.parametersList.list.last())
            assertEquals(1, downloads)

            // Second call uses cached bundle without re-downloading
            resolver.resolveCommandLine()
            assertEquals(1, downloads)
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `downloads and verifies remote SHA-256 for custom version`() {
        val tempDir = Files.createTempDirectory("email-ls-download-test")
        try {
            val payload = "// email-language-server bundle\n".toByteArray()
            val checksum = "${EmailLanguageServerResolver.sha256Hex(payload)}  email-language-server.cjs\n"
            var downloads = 0

            val resolver = EmailLanguageServerResolver(
                env = emptyMap(),
                cacheRoot = tempDir.resolve("cache"),
                downloader = { url ->
                    downloads++
                    if (url.endsWith(".sha256")) checksum.toByteArray() else payload
                },
                pathFinder = { null },
                configuredVersion = "v9.9.9",
                nodeResolver = { "/opt/homebrew/bin/node" },
            )

            val first = resolver.resolveCommandLine()
            assertEquals("/opt/homebrew/bin/node", first.exePath)
            assertTrue(first.parametersList.list.first().endsWith("email-language-server.cjs"))
            assertEquals("--stdio", first.parametersList.list.last())
            assertEquals(2, downloads)

            // Second call uses cached bundle without re-downloading
            resolver.resolveCommandLine()
            assertEquals(2, downloads)
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `rejects bundle on SHA-256 mismatch`() {
        val tempDir = Files.createTempDirectory("email-ls-mismatch-test")
        try {
            val payload = "// tampered bundle\n".toByteArray()
            val badChecksum = "${"0".repeat(64)}  email-language-server.cjs\n"

            val resolver = EmailLanguageServerResolver(
                env = emptyMap(),
                cacheRoot = tempDir.resolve("cache"),
                downloader = { url ->
                    if (url.endsWith(".sha256")) badChecksum.toByteArray() else payload
                },
                pathFinder = { null },
                configuredVersion = "v9.9.9",
                nodeResolver = { "node" },
            )

            try {
                resolver.resolveCommandLine()
                fail("Expected SHA-256 mismatch exception")
            } catch (e: IllegalStateException) {
                assertTrue(e.message.orEmpty().contains("SHA-256 mismatch"))
            }
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }
}
