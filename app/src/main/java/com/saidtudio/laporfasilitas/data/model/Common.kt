package com.saidtudio.laporfasilitas.data.model

import kotlinx.serialization.Serializable

/** Every successful single-object response is wrapped as {"data": ...}. */
@Serializable
data class Envelope<T>(val data: T)

@Serializable
data class MessageResponse(val message: String)

@Serializable
data class Page<T>(val data: List<T>, val links: PageLinks, val meta: PageMeta) {
    val hasNext: Boolean get() = meta.currentPage < meta.lastPage
}

@Serializable
data class PageLinks(
    val first: String? = null,
    val last: String? = null,
    val prev: String? = null,
    val next: String? = null,
)

@Serializable
data class PageMeta(
    val currentPage: Int,
    val lastPage: Int,
    val perPage: Int,
    val total: Int,
)
