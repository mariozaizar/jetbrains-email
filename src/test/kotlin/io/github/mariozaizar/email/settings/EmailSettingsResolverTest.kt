package io.github.mariozaizar.email.settings

import io.github.mariozaizar.email.lsp.EmailLanguageServerResolver
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.file.Files

class EmailSettingsResolverTest {
    @Test
    fun `prefers configured server and node paths over environment variables`() {
        val tempDir = Files.createTempDirectory("email-settings-test")
        try {
            val configuredServer = Files.writeString(tempDir.resolve("custom-server.cjs"), "// custom")
            val envServer = Files.writeString(tempDir.resolve("env-server.cjs"), "// env")
            val configuredNode = Files.writeString(tempDir.resolve("custom-node"), "#!/bin/sh")
            val envNode = Files.writeString(tempDir.resolve("env-node"), "#!/bin/sh")

            val resolver = EmailLanguageServerResolver(
                env = mapOf(
                    "EMAIL_LANGUAGE_SERVER_PATH" to envServer.toString(),
                    "NODE_BINARY" to envNode.toString(),
                ),
                cacheRoot = tempDir.resolve("cache"),
                pathFinder = { null },
                configuredServerPath = configuredServer.toString(),
                configuredNodePath = configuredNode.toString(),
            )

            val cmd = resolver.resolveCommandLine()
            assertEquals(configuredNode.toString(), cmd.exePath)
            assertEquals(listOf(configuredServer.toString(), "--stdio"), cmd.parametersList.list)
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `prefers configured release version over EMAIL_LS_VERSION`() {
        val tempDir = Files.createTempDirectory("email-version-test")
        try {
            val cacheRoot = tempDir.resolve("cache")
            val versionDir = cacheRoot.resolve("v9.9.9")
            Files.createDirectories(versionDir)
            val cachedBundle = Files.writeString(versionDir.resolve("email-language-server.cjs"), "// cached")

            val resolver = EmailLanguageServerResolver(
                env = mapOf("EMAIL_LS_VERSION" to "v0.1.0"),
                cacheRoot = cacheRoot,
                pathFinder = { null },
                configuredVersion = "v9.9.9",
                nodeResolver = { "/usr/bin/node" },
            )

            val cmd = resolver.resolveCommandLine()
            assertEquals("/usr/bin/node", cmd.exePath)
            assertEquals(listOf(cachedBundle.toString(), "--stdio"), cmd.parametersList.list)
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }
}
