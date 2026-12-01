package com.saidtudio.laporfasilitas.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Screens reachable while signed out. */
@Serializable
sealed interface AuthScreen : NavKey {
    @Serializable
    data object Login : AuthScreen
}

/** Screens reachable while signed in. */
@Serializable
sealed interface MainScreen : NavKey {
    @Serializable
    data object ReportList : MainScreen
}
