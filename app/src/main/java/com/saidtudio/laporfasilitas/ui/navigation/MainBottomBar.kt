package com.saidtudio.laporfasilitas.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.saidtudio.laporfasilitas.R

private data class TabItem(val tab: TabScreen, @StringRes val label: Int, val icon: ImageVector)

private val TabItems = listOf(
    TabItem(MainScreen.ReportList, R.string.nav_home, Icons.Filled.Home),
    TabItem(MainScreen.ReportMap, R.string.nav_map, Icons.Filled.Place),
    TabItem(MainScreen.MyReports, R.string.nav_reports, Icons.AutoMirrored.Filled.List),
    TabItem(MainScreen.Profile, R.string.nav_profile, Icons.Filled.Person),
)

@Composable
fun MainBottomBar(selected: TabScreen?, onSelect: (TabScreen) -> Unit, modifier: Modifier = Modifier) {
    NavigationBar(modifier = modifier, containerColor = MaterialTheme.colorScheme.surface) {
        TabItems.forEach { item ->
            NavigationBarItem(
                selected = item.tab == selected,
                onClick = { onSelect(item.tab) },
                // The label already says what the icon means.
                icon = { Icon(imageVector = item.icon, contentDescription = null) },
                label = { Text(stringResource(item.label)) },
            )
        }
    }
}
