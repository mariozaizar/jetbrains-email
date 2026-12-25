package io.github.mariozaizar.email

import com.intellij.codeInsight.template.TemplateActionContext
import com.intellij.codeInsight.template.TemplateContextType

class EmailTemplateContextType : TemplateContextType("Email") {
    override fun isInContext(templateActionContext: TemplateActionContext): Boolean =
        EmailConstants.isEmailFileName(templateActionContext.file.name)
}
