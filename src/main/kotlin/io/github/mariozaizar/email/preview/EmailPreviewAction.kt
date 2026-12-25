package io.github.mariozaizar.email.preview

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.fileEditor.impl.HTMLEditorProvider
import com.intellij.openapi.project.DumbAwareAction
import io.github.mariozaizar.email.EmailConstants
import io.github.mariozaizar.email.settings.EmailSettingsState
import java.nio.charset.StandardCharsets

class EmailPreviewAction : DumbAwareAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE)
        val enabled = e.project != null && file != null && !file.isDirectory && EmailConstants.isEmailFile(file)
        e.presentation.isEnabledAndVisible = enabled
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return
        if (file.isDirectory || !EmailConstants.isEmailFile(file)) return

        val editor = e.getData(CommonDataKeys.EDITOR)
        val rawContent = editor?.document?.text
            ?: String(file.contentsToByteArray(), StandardCharsets.UTF_8)

        val allowRemoteImages = EmailSettingsState.getInstance().state.previewAllowRemoteImages
        val rendered = EmailPreviewRenderer.render(
            rawEmail = rawContent,
            fallbackTitle = file.name,
            allowRemoteImages = allowRemoteImages,
        )

        HTMLEditorProvider.openEditor(
            project,
            "Preview: ${file.name}",
            rendered.html,
        )
    }
}
