package io.github.mariozaizar.email.lsp

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.ProjectWideLspServerDescriptor
import io.github.mariozaizar.email.EmailConstants

class EmailLspServerDescriptor(
    project: Project,
    private val resolver: EmailLanguageServerResolver = EmailLanguageServerResolver(),
) : ProjectWideLspServerDescriptor(project, "Email") {

    override fun isSupportedFile(file: VirtualFile): Boolean = EmailConstants.isEmailFile(file)

    override fun createCommandLine(): GeneralCommandLine = resolver.resolveCommandLine()
}
