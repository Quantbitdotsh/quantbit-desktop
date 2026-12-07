package com.quantbit.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.anatomy_accessible
import com.quantbit.desktop.generated.resources.anatomy_action
import com.quantbit.desktop.generated.resources.empty_body
import com.quantbit.desktop.generated.resources.empty_title
import com.quantbit.desktop.generated.resources.local_sender
import com.quantbit.desktop.generated.resources.remote_sender
import com.quantbit.desktop.generated.resources.status_accepted
import com.quantbit.desktop.generated.resources.status_failed_message
import com.quantbit.desktop.generated.resources.status_received
import com.quantbit.desktop.generated.resources.status_sending
import com.quantbit.desktop.generated.resources.status_unobserved
import com.quantbit.desktop.protocol.DesktopDeliveryStatus
import com.quantbit.desktop.protocol.DesktopMessage
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import org.jetbrains.compose.resources.stringResource

@Composable
fun MessageTimeline(
    messages: List<DesktopMessage>,
    onAnatomy: (DesktopMessage) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (messages.isEmpty()) {
        Box(modifier = modifier.padding(32.dp), contentAlignment = Alignment.Center) {
            Column(modifier = Modifier.widthIn(max = 420.dp)) {
                Text(
                    text = stringResource(Res.string.empty_title),
                    style = PrismTypography.display,
                    color = PrismPalette.Ink100,
                )
                Text(
                    text = stringResource(Res.string.empty_body),
                    style = PrismTypography.body,
                    color = PrismPalette.Ink62,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
        return
    }
    val listState = rememberLazyListState()
    val reducedMotion = LocalPrismReducedMotion.current
    LaunchedEffect(messages.size, reducedMotion) {
        if (reducedMotion) listState.scrollToItem(messages.lastIndex)
        else listState.animateScrollToItem(messages.lastIndex)
    }
    LazyColumn(modifier = modifier, state = listState) {
        items(messages, key = { it.id }) { message ->
            MessageRow(message = message, onAnatomy = { onAnatomy(message) })
            HorizontalDivider(color = PrismPalette.Ink18, modifier = Modifier.padding(horizontal = 24.dp))
        }
    }
}

@Composable
private fun MessageRow(message: DesktopMessage, onAnatomy: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SpectrumMark(if (message.outgoing) PrismPalette.Relay else PrismPalette.Handshake)
            Text(
                text = if (message.outgoing) {
                    stringResource(Res.string.local_sender)
                } else {
                    stringResource(Res.string.remote_sender, message.senderPublicKey.take(8))
                },
                style = PrismTypography.meta,
                color = PrismPalette.Ink100,
                modifier = Modifier.padding(start = 10.dp),
            )
            Text(
                text = formatDesktopTimestamp(message.timestamp),
                style = PrismTypography.meta,
                color = PrismPalette.Ink50,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        Text(
            text = message.content,
            style = PrismTypography.body,
            color = PrismPalette.Ink100,
            modifier = Modifier.padding(top = 10.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = deliveryLabel(message),
                style = PrismTypography.meta,
                color = if (message.deliveryStatus is DesktopDeliveryStatus.Failed) {
                    PrismPalette.Frame
                } else {
                    PrismPalette.Ink50
                },
                modifier = Modifier.weight(1f),
            )
            if (message.deliveryStatus is DesktopDeliveryStatus.Sent) {
                PrismButton(
                    label = stringResource(Res.string.anatomy_action),
                    accessibleLabel = stringResource(Res.string.anatomy_accessible),
                    onClick = onAnatomy,
                )
            }
        }
    }
}

@Composable
private fun deliveryLabel(message: DesktopMessage): String = when (message.deliveryStatus) {
    is DesktopDeliveryStatus.Sending -> stringResource(Res.string.status_sending)
    is DesktopDeliveryStatus.Sent -> stringResource(Res.string.status_accepted)
    is DesktopDeliveryStatus.Failed -> stringResource(Res.string.status_failed_message)
    null -> if (message.outgoing) {
        stringResource(Res.string.status_unobserved)
    } else {
        stringResource(Res.string.status_received)
    }
    else -> stringResource(Res.string.status_unobserved)
}

private val timestampFormatter = DateTimeFormatter.ofPattern("HH:mm 'UTC'").withZone(ZoneOffset.UTC)

private fun formatDesktopTimestamp(timestamp: Long): String = timestampFormatter.format(Instant.ofEpochMilli(timestamp))
