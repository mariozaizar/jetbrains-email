package io.github.mariozaizar.email.actions

import com.intellij.codeInsight.template.TemplateManager
import com.intellij.codeInsight.template.impl.TemplateSettings
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.project.DumbAwareAction
import io.github.mariozaizar.email.EmailConstants

abstract class InsertEmailTemplateAction(
    private val templateKey: String,
) : DumbAwareAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE)
        val editor = e.getData(CommonDataKeys.EDITOR)
        e.presentation.isEnabledAndVisible =
            e.project != null && editor != null && file != null && !file.isDirectory && EmailConstants.isEmailFile(file)
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val template = TemplateSettings.getInstance().getTemplate(templateKey, "Email") ?: return
        TemplateManager.getInstance(project).startTemplate(editor, template)
    }
}

class InsertPlainTextEmailAction : InsertEmailTemplateAction("eml-plain")

class InsertHtmlEmailAction : InsertEmailTemplateAction("eml-html")

class InsertMultipartEmailAction : InsertEmailTemplateAction("eml-multipart")
