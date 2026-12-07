package com.quantbit.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.private_channel
import com.quantbit.desktop.generated.resources.private_composer_label
import com.quantbit.desktop.generated.resources.private_connect
import com.quantbit.desktop.generated.resources.private_empty_body
import com.quantbit.desktop.generated.resources.private_empty_title
import com.quantbit.desktop.generated.resources.private_identity_error
import com.quantbit.desktop.generated.resources.private_invalid_peer
import com.quantbit.desktop.generated.resources.private_outbox
import com.quantbit.desktop.generated.resources.private_peer_hint
import com.quantbit.desktop.generated.resources.private_queue_full
import com.quantbit.desktop.generated.resources.private_relay_unavailable
import com.quantbit.desktop.generated.resources.private_send
import com.quantbit.desktop.generated.resources.private_send_offline
import com.quantbit.desktop.generated.resources.private_staging_connected
import com.quantbit.desktop.generated.resources.private_staging_connecting
import com.quantbit.desktop.generated.resources.private_staging_disconnected
import com.quantbit.desktop.generated.resources.private_staging_failed
import com.quantbit.desktop.generated.resources.private_subtitle
import com.quantbit.desktop.protocol.DesktopMessage
import com.quantbit.desktop.relay.DesktopConnection
import com.quantbit.desktop.relay.PrivateChatError
import com.quantbit.desktop.relay.PrivateChatMessage
import com.quantbit.desktop.relay.PrivateChatUiState
import org.jetbrains.compose.resources.stringResource

@Composable
fun PrivateChatScreen(
    state: PrivateChatUiState,
    onPeerChange: (String) -> Unit,
    onPeerConnect: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onMarkRead: (String) -> Unit,
    onAnatomy: (DesktopMessage) -> Unit,
    toDesktopMessage: (PrivateChatMessage) -> DesktopMessage,
    modifier: Modifier = Modifier,
) {
    val conversation = state.conversation
    val connection = conversation?.connection ?: DesktopConnection.DISCONNECTED
    val messages = conversation?.messages.orEmpty()
    Column(modifier = modifier) {
        ConversationHeader(
            title = if (state.peerPublicKey.isBlank()) stringResource(Res.string.private_channel)
            else "@${state.peerPublicKey.take(8)}…${state.peerPublicKey.takeLast(4)}",
            subtitle = stringResource(Res.string.private_subtitle),
            trailing = stringResource(Res.string.private_outbox, conversation?.outboxCount ?: 0),
        )
        HorizontalDivider(color = PrismPalette.Ink18)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = state.peerDraft,
                onValueChange = onPeerChange,
                modifier = Modifier.weight(1f).onPreviewKeyEvent {
                    if (it.type == KeyEventType.KeyDown && it.key == Key.Enter) {
                        onPeerConnect()
                        true
                    } else {
                        false
                    }
                },
                label = { Text(stringResource(Res.string.private_peer_hint), style = PrismTypography.meta) },
                singleLine = true,
                textStyle = PrismTypography.meta,
                shape = RoundedCornerShape(PrismShape.Corner),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onPeerConnect() }),
                colors = peerFieldColors(),
            )
            PrismButton(
                label = stringResource(Res.string.private_connect),
                onClick = onPeerConnect,
                enabled = state.peerDraft.isNotBlank() && connection != DesktopConnection.CONNECTING,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        Row(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = connection.privateLabel(),
                style = PrismTypography.meta,
                color = if (connection == DesktopConnection.CONNECTED) PrismPalette.Cipher else PrismPalette.Frame,
            )
            state.error?.let { error ->
                Text(
                    text = stringResource(
                        when (error) {
                            PrivateChatError.INVALID_PEER -> Res.string.private_invalid_peer
                            PrivateChatError.RELAY_UNAVAILABLE -> Res.string.private_relay_unavailable
                            PrivateChatError.QUEUE_FULL -> Res.string.private_queue_full
                            PrivateChatError.IDENTITY_STORE -> Res.string.private_identity_error
                        },
                    ),
                    style = PrismTypography.meta,
                    color = PrismPalette.Frame,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
        if (messages.isEmpty()) {
            Box(modifier = Modifier.weight(1f).padding(32.dp), contentAlignment = Alignment.Center) {
                Column {
                    Text(text = stringResource(Res.string.private_empty_title), style = PrismTypography.display, color = PrismPalette.Ink100)
                    Text(
                        text = stringResource(Res.string.private_empty_body),
                        style = PrismTypography.body,
                        color = PrismPalette.Ink62,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
        } else {
            MessageTimeline(
                messages = messages.map(toDesktopMessage),
                onAnatomy = onAnatomy,
                onMarkRead = { onMarkRead(it.id) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
        HorizontalDivider(color = PrismPalette.Ink18)
        WorkspaceComposer(
            draft = conversation?.draft.orEmpty(),
            label = stringResource(Res.string.private_composer_label),
            sendLabel = stringResource(if (connection == DesktopConnection.CONNECTED) Res.string.private_send else Res.string.private_send_offline),
            sending = conversation?.sending == true,
            enabled = state.peerPublicKey.isNotBlank(),
            onDraftChange = onDraftChange,
            onSend = onSend,
        )
    }
}

@Composable
private fun peerFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PrismPalette.Ink100,
    unfocusedTextColor = PrismPalette.Ink100,
    focusedBorderColor = PrismPalette.Handshake,
    unfocusedBorderColor = PrismPalette.Ink18,
    focusedLabelColor = PrismPalette.Handshake,
    unfocusedLabelColor = PrismPalette.Ink50,
    cursorColor = PrismPalette.Handshake,
)

@Composable
private fun DesktopConnection.privateLabel(): String = when (this) {
    DesktopConnection.CONNECTED -> stringResource(Res.string.private_staging_connected)
    DesktopConnection.CONNECTING -> stringResource(Res.string.private_staging_connecting)
    DesktopConnection.DISCONNECTED -> stringResource(Res.string.private_staging_disconnected)
    DesktopConnection.FAILED -> stringResource(Res.string.private_staging_failed)
}
