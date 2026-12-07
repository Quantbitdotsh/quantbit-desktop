package com.quantbit.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.anatomy_route
import com.quantbit.desktop.generated.resources.anatomy_subtitle
import com.quantbit.desktop.generated.resources.anatomy_title
import com.quantbit.desktop.generated.resources.close_anatomy
import com.quantbit.desktop.generated.resources.frame_detail
import com.quantbit.desktop.generated.resources.handshake_detail
import com.quantbit.desktop.generated.resources.hop_detail
import com.quantbit.desktop.generated.resources.hops_unknown
import com.quantbit.desktop.generated.resources.layer_cipher
import com.quantbit.desktop.generated.resources.layer_frame
import com.quantbit.desktop.generated.resources.layer_handshake
import com.quantbit.desktop.generated.resources.layer_hop
import com.quantbit.desktop.generated.resources.layer_payload
import com.quantbit.desktop.generated.resources.layer_relay
import com.quantbit.desktop.generated.resources.layer_unknown
import com.quantbit.desktop.generated.resources.layer_unused
import com.quantbit.desktop.generated.resources.layer_used
import com.quantbit.desktop.generated.resources.payload_bytes
import com.quantbit.desktop.generated.resources.payload_detail
import com.quantbit.desktop.generated.resources.private_anatomy_cipher
import com.quantbit.desktop.generated.resources.private_anatomy_wrap
import com.quantbit.desktop.generated.resources.private_anatomy_handshake
import com.quantbit.desktop.generated.resources.private_payload_bytes
import com.quantbit.desktop.generated.resources.plaintext_detail
import com.quantbit.desktop.generated.resources.receipt_boundary
import com.quantbit.desktop.generated.resources.relay_detail
import com.quantbit.desktop.generated.resources.ttl_unused
import com.quantbit.desktop.protocol.AnatomyDetail
import com.quantbit.desktop.protocol.AnatomyLayer
import com.quantbit.desktop.protocol.AnatomyLayerId
import com.quantbit.desktop.protocol.DesktopMessage
import com.quantbit.desktop.protocol.DesktopRoute
import com.quantbit.desktop.protocol.DesktopTransport
import com.quantbit.desktop.protocol.LayerUsage
import com.quantbit.desktop.protocol.desktopAnatomy
import org.jetbrains.compose.resources.stringResource

@Composable
fun AnatomyDialog(message: DesktopMessage, route: DesktopRoute, onDismiss: () -> Unit) {
    val anatomy = desktopAnatomy(message, route)
    val reducedMotion = LocalPrismReducedMotion.current
    val title = stringResource(Res.string.anatomy_title)
    val focusRequester = remember { FocusRequester() }
    var visible by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(reducedMotion) { visible = true }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .width(720.dp)
                .fillMaxHeight(0.9f)
                .background(PrismPalette.Ground)
                .border(1.dp, PrismPalette.Ink18)
                .semantics { contentDescription = title }
                .onPreviewKeyEvent {
                    if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) {
                        onDismiss()
                        true
                    } else {
                        false
                    }
                }
                .focusRequester(focusRequester)
                .focusable()
                .padding(24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = PrismTypography.display, color = PrismPalette.Ink100)
                    Text(
                        text = stringResource(Res.string.anatomy_subtitle),
                        style = PrismTypography.meta,
                        color = PrismPalette.Ink62,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                PrismButton(
                    label = "×",
                    accessibleLabel = stringResource(Res.string.close_anatomy),
                    onClick = onDismiss,
                )
            }
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 16.dp)) {
                anatomy.layers.forEachIndexed { index, layer ->
                    AnimatedVisibility(visible = visible, enter = prismLayerEnter(reducedMotion, index)) {
                        AnatomyLayerRow(layer)
                    }
                }
                Column(modifier = Modifier.padding(vertical = 16.dp)) {
                    SectionLabel(
                        text = stringResource(
                            if (route.transport == DesktopTransport.NOSTR) Res.string.anatomy_route
                            else Res.string.layer_unknown,
                        ),
                        color = PrismPalette.Ink62,
                    )
                    Row(modifier = Modifier.padding(top = 12.dp)) {
                        Text(
                            text = stringResource(
                            if (message.isPrivate) Res.string.private_payload_bytes else Res.string.payload_bytes,
                            anatomy.payloadBytes,
                        ),
                            style = PrismTypography.meta,
                            color = PrismPalette.Ink50,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(Res.string.hops_unknown),
                            style = PrismTypography.meta,
                            color = PrismPalette.Ink50,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(Res.string.ttl_unused),
                            style = PrismTypography.meta,
                            color = PrismPalette.Ink50,
                        )
                    }
                }
            }
            HorizontalDivider(color = PrismPalette.Ink18)
            Text(
                text = stringResource(Res.string.receipt_boundary),
                style = PrismTypography.meta,
                color = PrismPalette.Ink62,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun AnatomyLayerRow(layer: AnatomyLayer) {
    val color = PrismPalette.Spectrum[layer.id.ordinal]
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.width(12.dp).height(40.dp)) {
            drawLine(color, center, center.copy(y = size.height), strokeWidth = 1.dp.toPx())
        }
        Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
            Text(text = layerName(layer.id), style = PrismTypography.meta, color = PrismPalette.Ink100)
            Text(
                text = layerDetail(layer),
                style = PrismTypography.meta,
                color = PrismPalette.Ink62,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Text(
            text = stringResource(
                when (layer.usage) {
                    LayerUsage.USED -> Res.string.layer_used
                    LayerUsage.UNUSED -> Res.string.layer_unused
                    LayerUsage.UNKNOWN -> Res.string.layer_unknown
                },
            ),
            style = PrismTypography.meta,
            color = PrismPalette.Ink50,
        )
    }
    HorizontalDivider(color = PrismPalette.Ink18)
}

@Composable
private fun layerName(id: AnatomyLayerId): String = stringResource(
    when (id) {
        AnatomyLayerId.PAYLOAD -> Res.string.layer_payload
        AnatomyLayerId.HANDSHAKE -> Res.string.layer_handshake
        AnatomyLayerId.CIPHER -> Res.string.layer_cipher
        AnatomyLayerId.FRAME -> Res.string.layer_frame
        AnatomyLayerId.HOP -> Res.string.layer_hop
        AnatomyLayerId.RELAY -> Res.string.layer_relay
    },
)

@Composable
private fun layerDetail(layer: AnatomyLayer): String = stringResource(
    when (layer.detail) {
        AnatomyDetail.PAYLOAD -> Res.string.payload_detail
        AnatomyDetail.NOISE_NOT_REQUIRED -> Res.string.handshake_detail
        AnatomyDetail.PUBLIC_PLAINTEXT -> Res.string.plaintext_detail
        AnatomyDetail.NIP44_CIPHER -> Res.string.private_anatomy_cipher
        AnatomyDetail.NIP44_ECDH -> Res.string.private_anatomy_handshake
        AnatomyDetail.NIP17_GIFT_WRAP -> Res.string.private_anatomy_wrap
        AnatomyDetail.BLE_PACKET -> Res.string.frame_detail
        AnatomyDetail.MESH_TTL -> Res.string.hop_detail
        AnatomyDetail.GEOHASH_EPHEMERAL -> Res.string.relay_detail
        AnatomyDetail.NOT_USED -> Res.string.frame_detail
        else -> Res.string.layer_unknown
    },
)
