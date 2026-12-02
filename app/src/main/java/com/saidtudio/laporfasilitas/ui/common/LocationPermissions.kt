package com.saidtudio.laporfasilitas.ui.common

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

/** True when the user granted precise or approximate location (Android 12+ lets them pick either). */
fun Context.hasLocationPermission(): Boolean = LOCATION_PERMISSIONS.any {
    ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
}

/** Asks for the location permission and answers whether it is held, for screens that need a position. */
@Stable
class LocationAccess internal constructor(
    private val context: Context,
    private val launcher: ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>,
) {
    /** Read when needed, not observed: the answer can change while the user is in Settings. */
    val isGranted: Boolean get() = context.hasLocationPermission()

    fun request() = launcher.launch(LOCATION_PERMISSIONS)
}

/** [onResult] receives the outcome of every [LocationAccess.request]. */
@Composable
fun rememberLocationAccess(onResult: (granted: Boolean) -> Unit): LocationAccess {
    val context = LocalContext.current
    val latestOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants -> latestOnResult(grants.values.any { it }) }
    return remember(context, launcher) { LocationAccess(context, launcher) }
}
