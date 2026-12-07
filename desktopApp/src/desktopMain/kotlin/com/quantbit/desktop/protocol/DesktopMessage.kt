package com.quantbit.desktop.protocol

import java.util.UUID

data class DesktopMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: String,
    val content: String,
    val timestamp: Long,
    val isPrivate: Boolean = false,
    val isEncrypted: Boolean = false,
    val isRelay: Boolean = false,
    val deliveryStatus: DesktopDeliveryStatus? = null,
    val senderPublicKey: String = "",
    val outgoing: Boolean = true,
    val localRead: Boolean = false,
)

sealed class DesktopDeliveryStatus {
    data object Sending : DesktopDeliveryStatus()
    data object Sent : DesktopDeliveryStatus()
    data class Delivered(val to: String, val at: Long) : DesktopDeliveryStatus()
    data class Read(val by: String, val at: Long) : DesktopDeliveryStatus()
    data class Failed(val reason: String) : DesktopDeliveryStatus()
    data class PartiallyDelivered(val reached: Int, val total: Int) : DesktopDeliveryStatus()
}
