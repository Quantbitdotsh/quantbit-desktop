package com.quantbit.desktop

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.anatomy_accessible
import com.quantbit.desktop.generated.resources.anatomy_action
import com.quantbit.desktop.generated.resources.conversation_hint
import com.quantbit.desktop.generated.resources.empty_body
import com.quantbit.desktop.generated.resources.empty_title
import com.quantbit.desktop.generated.resources.local_sender
import com.quantbit.desktop.generated.resources.private_delivery
import com.quantbit.desktop.generated.resources.private_local_read
import com.quantbit.desktop.generated.resources.private_mark_read
import com.quantbit.desktop.generated.resources.private_mark_read_accessible
import com.quantbit.desktop.generated.resources.private_outbox_status
import com.quantbit.desktop.generated.resources.private_read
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
    onMarkRead: ((DesktopMessage) -> Unit)? = null,
) {
    if (messages.isEmpty()) {
        Box(modifier = modifier.padding(32.dp), contentAlignment = Alignment.Center) {
            Column(modifier = Modifier.widthIn(max = 420.dp)) {
                Text(text = stringResource(Res.string.empty_title), style = PrismTypography.display, color = PrismPalette.Ink100)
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
    Column(modifier = modifier) {
        Text(
            text = stringResource(Res.string.conversation_hint),
            style = PrismTypography.meta,
            color = PrismPalette.Ink50,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
        ) {
            items(messages, key = { it.id }) { message ->
                MessageRow(message = message, onAnatomy = { onAnatomy(message) }, onMarkRead = onMarkRead)
            }
        }
    }
}

@Composable
private fun MessageRow(message: DesktopMessage, onAnatomy: () -> Unit, onMarkRead: ((DesktopMessage) -> Unit)?) {
    val accepted = message.deliveryStatus is DesktopDeliveryStatus.Sent ||
        message.deliveryStatus is DesktopDeliveryStatus.Delivered ||
        message.deliveryStatus is DesktopDeliveryStatus.Read
    val edge = if (accepted) PrismPalette.Relay else PrismPalette.Ink18
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = if (message.outgoing) Arrangement.End else Arrangement.Start) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp)
                .border(1.dp, edge, RoundedCornerShape(PrismShape.Corner))
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (message.outgoing) stringResource(Res.string.local_sender)
                    else stringResource(Res.string.remote_sender, message.senderPublicKey.take(8)),
                    style = PrismTypography.meta,
                    color = PrismPalette.Ink50,
                    modifier = Modifier.weight(1f),
                )
                Text(text = formatDesktopTimestamp(message.timestamp), style = PrismTypography.meta, color = PrismPalette.Ink50)
            }
            Text(
                text = message.content,
                style = PrismTypography.body,
                color = PrismPalette.Ink100,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = deliveryLabel(message),
                    style = PrismTypography.meta,
                    color = if (message.deliveryStatus is DesktopDeliveryStatus.Failed) PrismPalette.Frame else PrismPalette.Ink50,
                    modifier = Modifier.weight(1f),
                )
                if (message.isPrivate && !message.outgoing && onMarkRead != null) {
                    PrismButton(
                        label = stringResource(Res.string.private_mark_read),
                        accessibleLabel = stringResource(Res.string.private_mark_read_accessible),
                        onClick = { onMarkRead(message) },
                        enabled = !message.localRead,
                    )
                }
                if (accepted || (message.isPrivate && message.deliveryStatus == null)) {
                    PrismButton(
                        label = stringResource(Res.string.anatomy_action),
                        accessibleLabel = stringResource(Res.string.anatomy_accessible),
                        onClick = onAnatomy,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun deliveryLabel(message: DesktopMessage): String = when {
    message.localRead -> stringResource(Res.string.private_local_read)
    message.deliveryStatus is DesktopDeliveryStatus.Sending && message.isPrivate -> stringResource(Res.string.private_outbox_status)
    message.deliveryStatus is DesktopDeliveryStatus.Sending -> stringResource(Res.string.status_sending)
    message.deliveryStatus is DesktopDeliveryStatus.Sent -> stringResource(Res.string.status_accepted)
    message.deliveryStatus is DesktopDeliveryStatus.Delivered -> stringResource(Res.string.private_delivery)
    message.deliveryStatus is DesktopDeliveryStatus.Read -> stringResource(Res.string.private_read)
    message.deliveryStatus is DesktopDeliveryStatus.Failed -> stringResource(Res.string.status_failed_message)
    message.deliveryStatus == null && message.outgoing -> stringResource(Res.string.status_unobserved)
    message.deliveryStatus == null -> stringResource(Res.string.status_received)
    else -> stringResource(Res.string.status_unobserved)
}

private val timestampFormatter = DateTimeFormatter.ofPattern("HH:mm 'UTC'").withZone(ZoneOffset.UTC)

private fun formatDesktopTimestamp(timestamp: Long): String = timestampFormatter.format(Instant.ofEpochMilli(timestamp))
