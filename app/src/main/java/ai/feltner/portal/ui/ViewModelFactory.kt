package ai.feltner.portal.ui

import ai.feltner.portal.PortalApplication
import ai.feltner.portal.data.PortalRepository
import ai.feltner.portal.ui.admin.AdminViewModel
import ai.feltner.portal.ui.chat.ChatViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/** Builds view models with the shared [PortalRepository]. */
object PortalViewModelFactory {
    val factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { AppViewModel(repository(this)) }
        initializer { ChatViewModel(repository(this)) }
        initializer { AdminViewModel(repository(this)) }
        initializer { SettingsViewModel(repository(this)) }
    }

    private fun repository(extras: CreationExtras): PortalRepository =
        (extras[APPLICATION_KEY] as PortalApplication).container.repository
}
