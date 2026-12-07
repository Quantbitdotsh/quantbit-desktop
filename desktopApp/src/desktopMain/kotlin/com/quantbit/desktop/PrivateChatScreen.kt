package com.quantbit.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.character_count
import com.quantbit.desktop.generated.resources.identity_label
import com.quantbit.desktop.generated.resources.private_channel_detail
import com.quantbit.desktop.generated.resources.private_composer_label
import com.quantbit.desktop.generated.resources.private_composer_placeholder
import com.quantbit.desktop.generated.resources.private_connect
import com.quantbit.desktop.generated.resources.private_empty_body
import com.quantbit.desktop.generated.resources.private_empty_title
import com.quantbit.desktop.generated.resources.private_hint
import com.quantbit.desktop.generated.resources.private_identity
import com.quantbit.desktop.generated.resources.private_identity_error
import com.quantbit.desktop.generated.resources.private_identity_unavailable
import com.quantbit.desktop.generated.resources.private_invalid_peer
import com.quantbit.desktop.generated.resources.private_outbox
import com.quantbit.desktop.generated.resources.private_peer_hint
import com.quantbit.desktop.generated.resources.private_peer_label
import com.quantbit.desktop.generated.resources.private_queue_full
import com.quantbit.desktop.generated.resources.private_relay_unavailable
import com.quantbit.desktop.generated.resources.private_send
import com.quantbit.desktop.generated.resources.private_send_offline
import com.quantbit.desktop.generated.resources.private_staging_connected
import com.quantbit.desktop.generated.resources.private_staging_connecting
import com.quantbit.desktop.generated.resources.private_staging_disconnected
import com.quantbit.desktop.generated.resources.private_staging_failed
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
    BoxWithConstraints(modifier = modifier) {
        val timelineHeight = (maxHeight * 0.45f).coerceAtLeast(180.dp)
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(stringResource(Res.string.private_peer_label), color = PrismPalette.Handshake)
                SectionLabel(
                    text = stringResource(Res.string.private_outbox, conversation?.outboxCount ?: 0),
                    modifier = Modifier.padding(start = 16.dp),
                )
                SectionLabel(
                    text = connection.privateLabel(),
                    modifier = Modifier.padding(start = 16.dp),
                    color = if (connection == DesktopConnection.CONNECTED) PrismPalette.Cipher else PrismPalette.Frame,
                )
            }
            OutlinedTextField(
                value = state.peerDraft,
                onValueChange = onPeerChange,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).onPreviewKeyEvent {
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
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = PrismPalette.Ink100,
                    unfocusedTextColor = PrismPalette.Ink100,
                    focusedBorderColor = PrismPalette.Handshake,
                    unfocusedBorderColor = PrismPalette.Ink18,
                    focusedLabelColor = PrismPalette.Handshake,
                    unfocusedLabelColor = PrismPalette.Ink50,
                    cursorColor = PrismPalette.Handshake,
                ),
            )
            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrismButton(
                    label = stringResource(Res.string.private_connect),
                    onClick = onPeerConnect,
                    enabled = state.peerDraft.isNotBlank() && connection != DesktopConnection.CONNECTING,
                )
                Text(
                    text = stringResource(Res.string.identity_label, state.identity?.getShortNpub().orEmpty()),
                    style = PrismTypography.meta,
                    color = PrismPalette.Ink50,
                    modifier = Modifier.padding(start = 16.dp),
                )
            }
            Text(
                text = stringResource(
                    if (state.identity == null) Res.string.private_identity_unavailable else Res.string.private_identity,
                ),
                style = PrismTypography.meta,
                color = PrismPalette.Ink50,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = stringResource(Res.string.private_channel_detail),
                style = PrismTypography.meta,
                color = PrismPalette.Ink50,
                modifier = Modifier.padding(top = 4.dp),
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
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        HorizontalDivider(color = PrismPalette.Ink18)
        if (messages.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().height(timelineHeight).padding(32.dp), contentAlignment = Alignment.Center) {
                Column {
                    Text(
                        text = stringResource(Res.string.private_empty_title),
                        style = PrismTypography.display,
                        color = PrismPalette.Ink100,
                    )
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
                modifier = Modifier.fillMaxWidth().height(timelineHeight),
            )
        }
        HorizontalDivider(color = PrismPalette.Ink18)
        PrivateComposer(
            draft = conversation?.draft.orEmpty(),
            sending = conversation?.sending == true,
            hasPeer = state.peerPublicKey.isNotBlank(),
            connected = connection == DesktopConnection.CONNECTED,
            onDraftChange = onDraftChange,
            onSend = onSend,
        )
        }
    }
}

@Composable
private fun PrivateComposer(
    draft: String,
    sending: Boolean,
    hasPeer: Boolean,
    connected: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    val canSend = draft.isNotBlank() && !sending && hasPeer
    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        OutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp).onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.key == Key.Enter && it.isCtrlPressed && canSend) {
                    onSend()
                    true
                } else {
                    false
                }
            },
            label = { Text(stringResource(Res.string.private_composer_label), style = PrismTypography.meta) },
            placeholder = { Text(stringResource(Res.string.private_composer_placeholder), style = PrismTypography.meta) },
            textStyle = PrismTypography.body,
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(PrismShape.Corner),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = PrismPalette.Ink100,
                unfocusedTextColor = PrismPalette.Ink100,
                focusedBorderColor = PrismPalette.Handshake,
                unfocusedBorderColor = PrismPalette.Ink18,
                focusedLabelColor = PrismPalette.Handshake,
                unfocusedLabelColor = PrismPalette.Ink50,
                cursorColor = PrismPalette.Handshake,
                focusedPlaceholderColor = PrismPalette.Ink50,
                unfocusedPlaceholderColor = PrismPalette.Ink50,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.private_hint),
                    style = PrismTypography.meta,
                    color = PrismPalette.Handshake,
                )
                Text(
                    text = stringResource(Res.string.character_count, draft.length),
                    style = PrismTypography.meta,
                    color = PrismPalette.Ink50,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            PrismButton(
                label = stringResource(if (connected) Res.string.private_send else Res.string.private_send_offline),
                onClick = onSend,
                enabled = canSend,
            )
        }
    }
}

@Composable
private fun DesktopConnection.privateLabel(): String = when (this) {
    DesktopConnection.CONNECTED -> stringResource(Res.string.private_staging_connected)
    DesktopConnection.CONNECTING -> stringResource(Res.string.private_staging_connecting)
    DesktopConnection.DISCONNECTED -> stringResource(Res.string.private_staging_disconnected)
    DesktopConnection.FAILED -> stringResource(Res.string.private_staging_failed)
}
