package io.github.mariozaizar.email.lsp

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.LspServerSupportProvider
import io.github.mariozaizar.email.EmailConstants

class EmailLspServerSupportProvider : LspServerSupportProvider {
    override fun fileOpened(
        project: Project,
        file: VirtualFile,
        serverStarter: LspServerSupportProvider.LspServerStarter,
    ) {
        if (EmailConstants.isEmailFile(file)) {
            serverStarter.ensureServerStarted(EmailLspServerDescriptor(project))
        }
    }
}
