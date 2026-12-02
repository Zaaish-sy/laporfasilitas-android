package com.saidtudio.laporfasilitas.data.location

data class Coordinates(val latitude: Double, val longitude: Double)

/** How precisely the position is needed: a rough one is enough to list reports, a report needs a good one. */
enum class LocationAccuracy { BALANCED, HIGH }

/** Where the device is right now. An interface so the screens' logic can be tested without a phone. */
interface LocationSource {
    /** The current position, or null when it cannot be read (location off, no fix in time, no Play services). */
    suspend fun currentLocation(accuracy: LocationAccuracy = LocationAccuracy.BALANCED): Coordinates?
}
