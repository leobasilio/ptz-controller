package br.com.leobasilio.ptzapp.data

import java.util.UUID

data class Camera(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val ip: String,
)
