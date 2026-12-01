package com.saidtudio.laporfasilitas.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/** Reads the position from Google Play services. The caller must already hold a location permission. */
class FusedLocationSource(context: Context) : LocationSource {

    private val client = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    override suspend fun currentLocation(): Coordinates? {
        val cancellation = CancellationTokenSource()
        val location: Location? = try {
            withTimeoutOrNull(LocationConfig.LOCATION_TIMEOUT_MS) {
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
                    .await(cancellation)
            }
        } catch (ignored: SecurityException) {
            null
        } catch (ignored: ApiException) {
            null
        }
        return location?.let { Coordinates(it.latitude, it.longitude) }
    }
}
