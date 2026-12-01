package com.saidtudio.laporfasilitas.data.location

data class Coordinates(val latitude: Double, val longitude: Double)

/** Where the device is right now. An interface so the list logic can be tested without a phone. */
interface LocationSource {
    /** The current position, or null when it cannot be read (location off, no fix in time, no Play services). */
    suspend fun currentLocation(): Coordinates?
}
