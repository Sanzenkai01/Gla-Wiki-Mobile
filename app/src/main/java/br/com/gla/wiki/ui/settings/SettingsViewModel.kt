package br.com.gla.wiki.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.gla.wiki.update.AppUpdate
import br.com.gla.wiki.update.AppUpdateCheckResult
import br.com.gla.wiki.update.AppUpdateDownloadProgress
import br.com.gla.wiki.update.AppUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONException
import java.io.IOException

data class SettingsUiState(
    val appUpdate: AppUpdate? = null,
    val isAppUpdateChecking: Boolean = false,
    val isAppUpdateDownloading: Boolean = false,
    val isAppUpdatePromptDismissed: Boolean = false,
    val isStartupAppUpdateFlow: Boolean = false,
    val appUpdateDownloadProgress: AppUpdateDownloadProgress =
        AppUpdateDownloadProgress(0L, 0L, 0L),
    val appUpdateDownloadedFile: java.io.File? = null,
    val appUpdateMessage: String? = null,
    val isAppUpdateError: Boolean = false,
)

val SettingsUiState.shouldShowStartupAppUpdateFlow: Boolean
    get() = isStartupAppUpdateFlow &&
        !isAppUpdatePromptDismissed &&
        (isAppUpdateChecking || isAppUpdateDownloading || appUpdate != null)

class SettingsViewModel(
    private val appUpdater: AppUpdater,
    private val appVersionName: String,
) : ViewModel() {
    private val state = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = state.asStateFlow()

    init {
        checkForAppUpdate(isStartupCheck = true)
    }

    fun checkForAppUpdate(isStartupCheck: Boolean = false) {
        if (state.value.isAppUpdateChecking || state.value.isAppUpdateDownloading) return
        state.value = SettingsUiState(isAppUpdateChecking = true, isStartupAppUpdateFlow = isStartupCheck)
        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            val nextState = try {
                when (val result = appUpdater.check()) {
                    is AppUpdateCheckResult.Available -> SettingsUiState(
                        appUpdate = result.update,
                        isStartupAppUpdateFlow = isStartupCheck,
                    )
                    AppUpdateCheckResult.UpToDate -> SettingsUiState(
                        isStartupAppUpdateFlow = isStartupCheck,
                    )
                    AppUpdateCheckResult.RateLimited -> SettingsUiState(
                        appUpdateMessage = "As verificações no GitHub estão temporariamente limitadas.",
                        isAppUpdateError = true,
                        isStartupAppUpdateFlow = isStartupCheck,
                    )
                    is AppUpdateCheckResult.Error -> SettingsUiState(
                        appUpdateMessage = result.message,
                        isAppUpdateError = true,
                        isStartupAppUpdateFlow = isStartupCheck,
                    )
                }
            } catch (_: IOException) {
                SettingsUiState(
                    appUpdateMessage = "Não foi possível verificar a atualização.",
                    isAppUpdateError = true,
                    isStartupAppUpdateFlow = isStartupCheck,
                )
            } catch (_: JSONException) {
                SettingsUiState(
                    appUpdateMessage = "O GitHub retornou uma resposta inválida.",
                    isAppUpdateError = true,
                    isStartupAppUpdateFlow = isStartupCheck,
                )
            }
            val elapsed = System.currentTimeMillis() - startedAt
            delay((MIN_APP_UPDATE_CHECK_DISPLAY_MILLIS - elapsed).coerceAtLeast(0L))
            state.value = nextState
        }
    }

    fun downloadAppUpdate(update: AppUpdate) {
        val current = state.value
        if (current.isAppUpdateDownloading || current.appUpdateDownloadedFile != null) return
        state.value = current.copy(
            appUpdate = update,
            isAppUpdateDownloading = true,
            appUpdateDownloadProgress = AppUpdateDownloadProgress(0L, 0L, 0L),
            appUpdateMessage = null,
            isAppUpdateError = false,
        )
        viewModelScope.launch {
            try {
                val file = appUpdater.download(update) { progress ->
                    state.value = state.value.copy(appUpdateDownloadProgress = progress)
                }
                state.value = state.value.copy(
                    isAppUpdateDownloading = false,
                    appUpdateDownloadedFile = file,
                )
            } catch (error: IOException) {
                state.value = state.value.copy(
                    isAppUpdateDownloading = false,
                    appUpdateMessage = error.message ?: "Não foi possível baixar a atualização.",
                    isAppUpdateError = true,
                )
            }
        }
    }

    fun dismissAppUpdatePrompt() {
        if (state.value.appUpdate != null) {
            state.value = state.value.copy(isAppUpdatePromptDismissed = true)
        }
    }

    private companion object {
        const val MIN_APP_UPDATE_CHECK_DISPLAY_MILLIS = 800L
    }
}
