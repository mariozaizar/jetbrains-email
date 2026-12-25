package io.github.mariozaizar.email.settings

import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.ui.DialogPanel
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.bindSelected
import com.intellij.ui.dsl.builder.bindText
import com.intellij.ui.dsl.builder.panel
import io.github.mariozaizar.email.EmailConstants
import io.github.mariozaizar.email.lsp.EmailLspRestartHelper

class EmailSettingsConfigurable : BoundConfigurable("Email") {
    private val settings: EmailSettingsState.State
        get() = EmailSettingsState.getInstance().state

    override fun createPanel(): DialogPanel = panel {
        group("Hover & Preview") {
            row {
                checkBox("Enable hover previews")
                    .bindSelected(settings::hoverEnabled)
                    .comment("Show hover previews for timestamps (local and relative time) and Base64 blocks (decoded text and inline images).")
            }
            row {
                checkBox("Allow remote images in preview")
                    .bindSelected(settings::previewAllowRemoteImages)
                    .comment("Allow loading external (HTTP/HTTPS) images in the Email preview tab. Disabled by default to block tracking pixels and preserve privacy.")
            }
        }

        group("Language Server (email-language-server)") {
            row {
                checkBox("Enable Language Server")
                    .bindSelected(settings::lspEnabled)
                    .comment("Enables hover previews, Structure view, code folding, context actions, delivery reports, and anonymization via Node.js.")
            }
            row("Language server path:") {
                textFieldWithBrowseButton(
                    FileChooserDescriptorFactory.singleFile()
                        .withTitle("Select email-language-server Executable or Bundle"),
                )
                    .bindText(settings::serverPath)
                    .align(AlignX.FILL)
                    .comment("Optional path to a local email-language-server binary or .cjs bundle. Leave blank to auto-resolve.")
            }
            row("Node.js executable:") {
                textFieldWithBrowseButton(
                    FileChooserDescriptorFactory.singleFile()
                        .withTitle("Select Node.js Executable"),
                )
                    .bindText(settings::nodePath)
                    .align(AlignX.FILL)
                    .comment("Optional path to the node binary. Leave blank to auto-detect from PATH.")
            }
            row("Release version:") {
                textField()
                    .bindText(settings::serverVersion)
                    .align(AlignX.FILL)
                    .comment("GitHub Release tag for auto-download (default: ${EmailConstants.DEFAULT_SERVER_VERSION}).")
            }
        }
    }

    override fun apply() {
        super.apply()
        EmailLspRestartHelper.applySettingsToOpenProjects(settings.lspEnabled)
    }
}
