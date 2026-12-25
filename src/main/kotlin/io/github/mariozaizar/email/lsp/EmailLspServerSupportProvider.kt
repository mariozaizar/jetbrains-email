package io.github.mariozaizar.email.lsp

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.LspIntegrationProvider
import io.github.mariozaizar.email.EmailConstants
import io.github.mariozaizar.email.settings.EmailSettingsState

class EmailLspServerSupportProvider : LspIntegrationProvider {
    override fun fileOpened(
        project: Project,
        file: VirtualFile,
        clientStarter: LspIntegrationProvider.LspClientStarter,
    ) {
        if (!EmailSettingsState.getInstance().state.lspEnabled) {
            return
        }
        if (EmailConstants.isEmailFile(file)) {
            clientStarter.ensureClientStarted(EmailLspServerDescriptor(project))
        }
    }
}
