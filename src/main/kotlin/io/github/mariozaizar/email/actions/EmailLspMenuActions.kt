package io.github.mariozaizar.email.actions

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.text.StringUtil
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.LspClient
import com.intellij.platform.lsp.api.LspClientManager
import io.github.mariozaizar.email.EmailConstants
import io.github.mariozaizar.email.lsp.EmailLspServerSupportProvider
import io.github.mariozaizar.email.settings.EmailSettingsState
import org.eclipse.lsp4j.CodeAction
import org.eclipse.lsp4j.CodeActionContext
import org.eclipse.lsp4j.CodeActionParams
import org.eclipse.lsp4j.ExecuteCommandParams
import org.eclipse.lsp4j.Position
import org.eclipse.lsp4j.Range
import org.eclipse.lsp4j.TextEdit
import java.nio.file.Path

private object EmailLspMenuSupport {
    private const val NOTIFICATION_GROUP_ID = "Email"

    fun isApplicable(e: AnActionEvent): Boolean {
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE)
        val editor = e.getData(CommonDataKeys.EDITOR)
        return e.project != null &&
            editor != null &&
            file != null &&
            !file.isDirectory &&
            EmailConstants.isEmailFile(file) &&
            EmailSettingsState.getInstance().state.lspEnabled
    }

    fun currentLspRange(editor: Editor): Range {
        val selection = editor.selectionModel
        val document = editor.document
        val startOffset = if (selection.hasSelection()) selection.selectionStart else editor.caretModel.offset
        val endOffset = if (selection.hasSelection()) selection.selectionEnd else editor.caretModel.offset
        return Range(offsetToPosition(document, startOffset), offsetToPosition(document, endOffset))
    }

    private fun offsetToPosition(document: Document, offset: Int): Position {
        val safeOffset = offset.coerceIn(0, document.textLength)
        val line = document.getLineNumber(safeOffset)
        val column = safeOffset - document.getLineStartOffset(line)
        return Position(line, column)
    }

    private fun positionToOffset(document: Document, position: Position): Int {
        if (document.lineCount == 0) return 0
        val line = position.line.coerceIn(0, document.lineCount - 1)
        val lineStart = document.getLineStartOffset(line)
        val lineEnd = document.getLineEndOffset(line)
        return (lineStart + position.character).coerceIn(lineStart, lineEnd)
    }

    private fun findRunningClient(project: Project): LspClient? =
        LspClientManager.getInstance(project)
            .getClients(EmailLspServerSupportProvider::class.java)
            .firstOrNull()

    fun executeCommand(
        project: Project,
        file: VirtualFile,
        editor: Editor,
        command: String,
        includeRange: Boolean,
    ) {
        FileDocumentManager.getInstance().saveDocument(editor.document)
        val range = currentLspRange(editor)
        ApplicationManager.getApplication().executeOnPooledThread {
            val client = findRunningClient(project)
            if (client == null) {
                notify(project, "Email Language Server is not running yet. Try again in a moment.", NotificationType.WARNING)
                return@executeOnPooledThread
            }
            val uri = client.descriptor.getFileUri(file)
            val args: List<Any> = if (includeRange) listOf(uri, range) else listOf(uri)
            val result = client.sendRequestSync(15_000) { server ->
                server.workspaceService.executeCommand(ExecuteCommandParams(command, args))
            }
            handleCommandResult(project, result)
        }
    }

    private fun handleCommandResult(project: Project, result: Any?) {
        val map = result as? Map<*, *> ?: return
        val ok = map["ok"] as? Boolean ?: false
        val reportPath = map["reportPath"] as? String
        if (ok && !reportPath.isNullOrBlank()) {
            ApplicationManager.getApplication().invokeLater {
                if (project.isDisposed) return@invokeLater
                val vFile = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(Path.of(reportPath))
                if (vFile != null) {
                    OpenFileDescriptor(project, vFile).navigate(true)
                }
            }
        }
    }

    fun executeCodeActionByTitle(
        project: Project,
        file: VirtualFile,
        editor: Editor,
        actionTitle: String,
    ) {
        val range = currentLspRange(editor)
        ApplicationManager.getApplication().executeOnPooledThread {
            val client = findRunningClient(project)
            if (client == null) {
                notify(project, "Email Language Server is not running yet. Try again in a moment.", NotificationType.WARNING)
                return@executeOnPooledThread
            }
            val docId = client.getDocumentIdentifier(file)
            val params = CodeActionParams(docId, range, CodeActionContext(emptyList()))
            val actions = client.sendRequestSync(10_000) { server ->
                server.textDocumentService.codeAction(params)
            }.orEmpty()

            val match: CodeAction? = actions
                .mapNotNull { it.right }
                .firstOrNull { it.title == actionTitle }

            if (match == null) {
                notify(project, "$actionTitle is not applicable at the current selection or cursor.", NotificationType.INFORMATION)
                return@executeOnPooledThread
            }

            val edits: List<TextEdit> = match.edit?.changes?.values?.flatten().orEmpty()
            if (edits.isEmpty()) {
                notify(project, "$actionTitle produced no changes.", NotificationType.INFORMATION)
                return@executeOnPooledThread
            }

            ApplicationManager.getApplication().invokeLater {
                if (project.isDisposed) return@invokeLater
                val document = editor.document
                WriteCommandAction.runWriteCommandAction(project, actionTitle, null, {
                    val sorted = edits.sortedByDescending { positionToOffset(document, it.range.start) }
                    for (edit in sorted) {
                        val start = positionToOffset(document, edit.range.start)
                        val end = positionToOffset(document, edit.range.end)
                        document.replaceString(start, end, StringUtil.convertLineSeparators(edit.newText))
                    }
                })
            }
        }
    }

    private fun notify(project: Project, content: String, type: NotificationType) {
        ApplicationManager.getApplication().invokeLater {
            if (project.isDisposed) return@invokeLater
            NotificationGroupManager.getInstance()
                .getNotificationGroup(NOTIFICATION_GROUP_ID)
                ?.createNotification(content, type)
                ?.notify(project)
        }
    }
}

abstract class EmailLspCommandAction(
    private val command: String,
    private val includeRange: Boolean = false,
) : DumbAwareAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = EmailLspMenuSupport.isApplicable(e)
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        EmailLspMenuSupport.executeCommand(project, file, editor, command, includeRange)
    }
}

abstract class EmailLspTransformAction(
    private val codeActionTitle: String,
) : DumbAwareAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = EmailLspMenuSupport.isApplicable(e)
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        EmailLspMenuSupport.executeCodeActionByTitle(project, file, editor, codeActionTitle)
    }
}

class SaveAttachmentAction : EmailLspCommandAction("email.saveAttachment", includeRange = true)

class SeeDeliveryReportAction : EmailLspCommandAction("email.generateDeliveryReport", includeRange = false)

class AnonymizeEmailAddressesAction : EmailLspTransformAction("Email: Anonymize Email Addresses")

class DecodeBase64Action : EmailLspTransformAction("Email: Decode Base64")

class EncodeBase64Action : EmailLspTransformAction("Email: Encode Base64")

class DecodeQuotedPrintableAction : EmailLspTransformAction("Email: Decode Quoted-Printable")

class EncodeQuotedPrintableAction : EmailLspTransformAction("Email: Encode Quoted-Printable")

class DecodeEncodedWordsAction : EmailLspTransformAction("Email: Decode Encoded-Words")
