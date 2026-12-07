package com.quantbit.desktop.protocol

enum class DesktopTransport {
    MESH,
    NOSTR,
    QUEUED,
    DROPPED,
    UNKNOWN,
}

data class DesktopRoute(
    val transport: DesktopTransport = DesktopTransport.UNKNOWN,
    val initialTtl: Int? = null,
    val observedHops: Int? = null,
)

enum class AnatomyLayerId {
    PAYLOAD,
    HANDSHAKE,
    CIPHER,
    FRAME,
    HOP,
    RELAY,
}

enum class LayerUsage {
    USED,
    UNUSED,
    UNKNOWN,
}

enum class AnatomyDetail {
    PAYLOAD,
    NOISE_XX,
    NOISE_NOT_REQUIRED,
    NOISE_CIPHER,
    NIP44_CIPHER,
    NIP44_ECDH,
    CHANNEL_CIPHER,
    PUBLIC_PLAINTEXT,
    BLE_PACKET,
    MESH_TTL,
    NIP17_GIFT_WRAP,
    GEOHASH_EPHEMERAL,
    NOT_USED,
    UNKNOWN,
}

data class AnatomyLayer(
    val id: AnatomyLayerId,
    val usage: LayerUsage,
    val detail: AnatomyDetail,
)

data class DesktopAnatomy(
    val layers: List<AnatomyLayer>,
    val payloadBytes: Int,
    val initialTtl: Int?,
    val observedHops: Int?,
)

fun desktopAnatomy(message: DesktopMessage, route: DesktopRoute): DesktopAnatomy {
    val pathKnown = route.transport == DesktopTransport.MESH || route.transport == DesktopTransport.NOSTR
    val usesMesh = route.transport == DesktopTransport.MESH
    val usesRelay = route.transport == DesktopTransport.NOSTR
    val protectedContent = message.isPrivate || message.isEncrypted

    fun usage(used: Boolean) = when {
        !pathKnown -> LayerUsage.UNKNOWN
        used -> LayerUsage.USED
        else -> LayerUsage.UNUSED
    }

    fun detail(used: Boolean, usedDetail: AnatomyDetail, unusedDetail: AnatomyDetail = AnatomyDetail.NOT_USED) = when {
        !pathKnown -> AnatomyDetail.UNKNOWN
        used -> usedDetail
        else -> unusedDetail
    }

    return DesktopAnatomy(
        layers = listOf(
            AnatomyLayer(AnatomyLayerId.PAYLOAD, LayerUsage.USED, AnatomyDetail.PAYLOAD),
            AnatomyLayer(
                AnatomyLayerId.HANDSHAKE,
                usage(message.isPrivate && usesMesh),
                detail(
                    message.isPrivate && usesMesh,
                    AnatomyDetail.NOISE_XX,
                    if (message.isPrivate && usesRelay) AnatomyDetail.NIP44_ECDH else AnatomyDetail.NOISE_NOT_REQUIRED,
                ),
            ),
            AnatomyLayer(
                AnatomyLayerId.CIPHER,
                usage(protectedContent),
                detail(
                    protectedContent,
                    when {
                        usesRelay && message.isPrivate -> AnatomyDetail.NIP44_CIPHER
                        message.isPrivate -> AnatomyDetail.NOISE_CIPHER
                        else -> AnatomyDetail.CHANNEL_CIPHER
                    },
                    AnatomyDetail.PUBLIC_PLAINTEXT,
                ),
            ),
            AnatomyLayer(AnatomyLayerId.FRAME, usage(usesMesh), detail(usesMesh, AnatomyDetail.BLE_PACKET)),
            AnatomyLayer(AnatomyLayerId.HOP, usage(usesMesh), detail(usesMesh, AnatomyDetail.MESH_TTL)),
            AnatomyLayer(
                AnatomyLayerId.RELAY,
                usage(usesRelay),
                detail(
                    usesRelay,
                    if (message.isPrivate) AnatomyDetail.NIP17_GIFT_WRAP else AnatomyDetail.GEOHASH_EPHEMERAL,
                ),
            ),
        ),
        payloadBytes = message.content.toByteArray(Charsets.UTF_8).size,
        initialTtl = route.initialTtl.takeIf { usesMesh },
        observedHops = route.observedHops.takeIf { usesMesh },
    )
}

enum class PilotDeliveryState {
    NOT_OBSERVED,
    SENDING,
    SENT,
    DELIVERED,
    READ,
    PARTIAL,
    FAILED,
}

fun DesktopDeliveryStatus?.toPilotDeliveryState(): PilotDeliveryState = when (this) {
    null -> PilotDeliveryState.NOT_OBSERVED
    DesktopDeliveryStatus.Sending -> PilotDeliveryState.SENDING
    DesktopDeliveryStatus.Sent -> PilotDeliveryState.SENT
    is DesktopDeliveryStatus.Delivered -> PilotDeliveryState.DELIVERED
    is DesktopDeliveryStatus.Read -> PilotDeliveryState.READ
    is DesktopDeliveryStatus.PartiallyDelivered -> PilotDeliveryState.PARTIAL
    is DesktopDeliveryStatus.Failed -> PilotDeliveryState.FAILED
}
