package com.saidtudio.laporfasilitas.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Screens reachable while signed out. */
@Serializable
sealed interface AuthScreen : NavKey {
    @Serializable
    data object Login : AuthScreen

    @Serializable
    data object Register : AuthScreen
}

/** Screens reachable while signed in. */
@Serializable
sealed interface MainScreen : NavKey {
    @Serializable
    data object ReportList : TabScreen

    @Serializable
    data object CreateReport : MainScreen

    @Serializable
    data object MyReports : TabScreen

    @Serializable
    data object ReportMap : TabScreen

    @Serializable
    data object Profile : TabScreen

    @Serializable
    data class ReportDetail(val reportId: String) : MainScreen

    @Serializable
    data class ResubmitReport(val reportId: String) : MainScreen
}

/** The four screens the bottom navigation switches between. Every other screen is opened from one of them. */
@Serializable
sealed interface TabScreen : MainScreen
