package io.github.mariozaizar.email.lsp

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.ProjectWideLspClientDescriptor
import io.github.mariozaizar.email.EmailConstants
import io.github.mariozaizar.email.settings.EmailSettingsState

class EmailLspServerDescriptor(
    project: Project,
    private val settingsState: EmailSettingsState.State = EmailSettingsState.getInstance().state,
    private val resolver: EmailLanguageServerResolver = EmailLanguageServerResolver(
        configuredServerPath = settingsState.serverPath,
        configuredNodePath = settingsState.nodePath,
        configuredVersion = settingsState.serverVersion,
    ),
) : ProjectWideLspClientDescriptor(project, "Email") {

    override fun isSupportedFile(file: VirtualFile): Boolean = EmailConstants.isEmailFile(file)

    override fun createCommandLine(): GeneralCommandLine = resolver.resolveCommandLine()

    override fun createInitializationOptions(): Any = mapOf(
        "hover" to mapOf("enabled" to settingsState.hoverEnabled),
        "preview" to mapOf("allowRemoteImages" to settingsState.previewAllowRemoteImages),
    )
}
