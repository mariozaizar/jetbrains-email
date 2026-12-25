package io.github.mariozaizar.email.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

@Service(Service.Level.APP)
@State(
    name = "EmailSettings",
    storages = [Storage("jetbrains-email.xml")],
)
class EmailSettingsState : PersistentStateComponent<EmailSettingsState.State> {
    data class State(
        var hoverEnabled: Boolean = true,
        var previewAllowRemoteImages: Boolean = false,
        var lspEnabled: Boolean = true,
        var serverPath: String = "",
        var nodePath: String = "",
        var serverVersion: String = "",
    )

    private var myState = State()

    override fun getState(): State = myState

    override fun loadState(state: State) {
        myState = state
    }

    companion object {
        fun getInstance(): EmailSettingsState =
            ApplicationManager.getApplication().getService(EmailSettingsState::class.java)
    }
}
