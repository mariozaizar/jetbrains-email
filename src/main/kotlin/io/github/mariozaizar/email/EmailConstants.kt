package io.github.mariozaizar.email

import com.intellij.openapi.vfs.VirtualFile

object EmailConstants {
    const val PLUGIN_ID = "io.github.mariozaizar.email"
    const val DEFAULT_SERVER_VERSION = "v0.4.1"
    const val DEFAULT_SERVER_SHA256 = "1e7462dd3bd6bdfb6c4723431be005b0d69f6f198f4b8e0ba81ad6f4a12cb43d"
    const val SERVER_ASSET_NAME = "email-language-server.cjs"
    const val SERVER_CHECKSUM_ASSET_NAME = "email-language-server.cjs.sha256"
    const val SERVER_BINARY_NAME = "email-language-server"
    const val RELEASE_BASE_URL = "https://github.com/mariozaizar/email-language-server/releases/download"

    val SUPPORTED_EXTENSIONS: Set<String> = setOf("eml", "mbox", "mbx", "mboxz", "msg")

    fun isEmailFile(file: VirtualFile): Boolean {
        val ext = file.extension?.lowercase() ?: return false
        return ext in SUPPORTED_EXTENSIONS
    }

    fun isEmailFileName(fileName: String): Boolean {
        val dotIndex = fileName.lastIndexOf('.')
        if (dotIndex < 0 || dotIndex == fileName.lastIndex) return false
        return fileName.substring(dotIndex + 1).lowercase() in SUPPORTED_EXTENSIONS
    }
}
