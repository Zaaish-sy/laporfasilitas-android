package com.saidtudio.laporfasilitas.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.saidtudio.laporfasilitas.AppContainer
import com.saidtudio.laporfasilitas.ui.auth.LoginRoute
import com.saidtudio.laporfasilitas.ui.auth.LoginViewModel
import com.saidtudio.laporfasilitas.ui.auth.RegisterRoute
import com.saidtudio.laporfasilitas.ui.auth.RegisterViewModel
import com.saidtudio.laporfasilitas.ui.map.MapRoute
import com.saidtudio.laporfasilitas.ui.map.MapViewModel
import com.saidtudio.laporfasilitas.ui.profile.ProfileRoute
import com.saidtudio.laporfasilitas.ui.profile.ProfileViewModel
import com.saidtudio.laporfasilitas.ui.report.CreateReportRoute
import com.saidtudio.laporfasilitas.ui.report.CreateReportViewModel
import com.saidtudio.laporfasilitas.ui.report.MyReportsRoute
import com.saidtudio.laporfasilitas.ui.report.MyReportsViewModel
import com.saidtudio.laporfasilitas.ui.report.ReportDetailRoute
import com.saidtudio.laporfasilitas.ui.report.ReportDetailViewModel
import com.saidtudio.laporfasilitas.ui.report.ReportListRoute
import com.saidtudio.laporfasilitas.ui.report.ReportListViewModel
import com.saidtudio.laporfasilitas.ui.report.ResubmitReportRoute
import com.saidtudio.laporfasilitas.ui.report.ResubmitReportViewModel

/**
 * Picks the signed-out or signed-in screens from the stored token. Logging in, logging out, and the
 * server revoking the token all change that token, so none of them needs to navigate by hand.
 */
@Composable
fun AppRoot(container: AppContainer, modifier: Modifier = Modifier) {
    val isLoggedIn: Boolean? by container.authRepository.isLoggedIn
        .collectAsStateWithLifecycle(initialValue = null)

    when (isLoggedIn) {
        null -> Unit // The token is still being read from storage.
        false -> AuthNavigation(container, modifier)
        true -> MainNavigation(container, modifier)
    }
}

@Composable
private fun AuthNavigation(container: AppContainer, modifier: Modifier) {
    val backStack = rememberNavBackStack(AuthScreen.Login)
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.padding(innerPadding),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<AuthScreen.Login> {
                    LoginRoute(
                        viewModel = viewModel(factory = LoginViewModel.factory(container.authRepository)),
                        onNavigateToRegister = { backStack.add(AuthScreen.Register) },
                    )
                }
                entry<AuthScreen.Register> {
                    RegisterRoute(
                        viewModel = viewModel(factory = RegisterViewModel.factory(container.authRepository)),
                        onNavigateToLogin = { backStack.removeLastOrNull() },
                    )
                }
            },
        )
    }
}

@Composable
private fun MainNavigation(container: AppContainer, modifier: Modifier) {
    val backStack = rememberNavBackStack(MainScreen.ReportList)
    // Moves on when a report is created or resubmitted, so the screens that list it load it again.
    var reportRefresh by remember { mutableIntStateOf(0) }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        // Only a tab shows the bar; a detail or a form takes the whole screen.
        bottomBar = {
            if (backStack.isShowingTab()) {
                MainBottomBar(selected = backStack.currentTab(), onSelect = backStack::switchToTab)
            }
        },
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.padding(innerPadding),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<MainScreen.ReportList> {
                    ReportListRoute(
                        viewModel = viewModel(
                            factory = ReportListViewModel.factory(container.reportFeed, container.locationSource),
                        ),
                        onCreateReport = { backStack.add(MainScreen.CreateReport) },
                        onOpenReport = { id -> backStack.add(MainScreen.ReportDetail(id)) },
                    )
                }
                entry<MainScreen.ReportMap> {
                    MapRoute(
                        viewModel = viewModel(
                            factory = MapViewModel.factory(container.reportFeed, container.locationSource),
                        ),
                        onOpenReport = { id -> backStack.add(MainScreen.ReportDetail(id)) },
                    )
                }
                entry<MainScreen.MyReports> {
                    MyReportsRoute(
                        viewModel = viewModel(factory = MyReportsViewModel.factory(container.myReportsSource)),
                        onOpenReport = { id -> backStack.add(MainScreen.ReportDetail(id)) },
                        refreshKey = reportRefresh,
                    )
                }
                entry<MainScreen.Profile> {
                    ProfileRoute(viewModel = viewModel(factory = ProfileViewModel.factory(container.profileSource)))
                }
                entry<MainScreen.CreateReport> {
                    CreateReportRoute(
                        viewModel = viewModel(
                            factory = CreateReportViewModel.factory(
                                container.reportRepository,
                                container.locationSource,
                                container.cameraPhotoStore,
                            ),
                        ),
                        onClose = { backStack.removeLastOrNull() },
                        onSubmitted = { reportRefresh++ },
                    )
                }
                entry<MainScreen.ReportDetail> { key ->
                    ReportDetailRoute(
                        viewModel = viewModel(
                            factory = ReportDetailViewModel.factory(key.reportId, container.reportDetailSource),
                        ),
                        onClose = { backStack.removeLastOrNull() },
                        onResubmit = { backStack.add(MainScreen.ResubmitReport(key.reportId)) },
                        refreshKey = reportRefresh,
                    )
                }
                entry<MainScreen.ResubmitReport> { key ->
                    ResubmitReportRoute(
                        viewModel = viewModel(
                            factory = ResubmitReportViewModel.factory(
                                key.reportId,
                                container.resubmitSource,
                                container.cameraPhotoStore,
                            ),
                        ),
                        onClose = { backStack.removeLastOrNull() },
                        onSubmitted = { reportRefresh++ },
                    )
                }
            },
        )
    }
}
