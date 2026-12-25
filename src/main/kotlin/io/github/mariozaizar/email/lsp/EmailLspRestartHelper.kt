package io.github.mariozaizar.email.lsp

import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.ProjectManager
import com.intellij.platform.lsp.api.LspClientManager

object EmailLspRestartHelper {
    private val logger = Logger.getInstance(EmailLspRestartHelper::class.java)

    fun applySettingsToOpenProjects(lspEnabled: Boolean) {
        try {
            val projects = ProjectManager.getInstance().openProjects
            for (project in projects) {
                if (project.isDisposed) continue
                val manager = LspClientManager.getInstance(project)
                if (lspEnabled) {
                    manager.stopAndRestartClientsIfNeeded(EmailLspServerSupportProvider::class.java)
                } else {
                    manager.stopClients(EmailLspServerSupportProvider::class.java)
                }
            }
        } catch (e: Throwable) {
            // Optional LSP module may not be available in all IDEs.
            logger.debug("Skipping Email LSP restart (LSP module unavailable)", e)
        }
    }
}
