package com.saidtudio.laporfasilitas.data.model

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val passwordConfirmation: String,
    val deviceName: String,
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
    val deviceName: String,
)

/** Fields left null are not sent. */
@Serializable
data class UpdateProfileRequest(
    val name: String? = null,
    val phone: String? = null,
)

@Serializable
data class User(
    val id: String,
    val name: String,
    val email: String,
    val phone: String? = null,
    val avatarUrl: String? = null,
    val roles: List<String> = emptyList(),
    val createdAt: String,
)

@Serializable
data class AuthPayload(
    val user: User,
    val token: String,
    val tokenType: String,
)
