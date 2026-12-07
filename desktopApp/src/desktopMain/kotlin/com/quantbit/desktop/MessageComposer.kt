package com.quantbit.desktop

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.composer_label
import com.quantbit.desktop.generated.resources.send_relay
import com.quantbit.desktop.generated.resources.sending
import com.quantbit.desktop.relay.DesktopConnection
import org.jetbrains.compose.resources.stringResource

@Composable
fun MessageComposer(
    draft: String,
    sending: Boolean,
    connection: DesktopConnection,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WorkspaceComposer(
        draft = draft,
        label = stringResource(Res.string.composer_label),
        sendLabel = stringResource(if (sending) Res.string.sending else Res.string.send_relay),
        sending = sending,
        enabled = connection == DesktopConnection.CONNECTED,
        onDraftChange = onDraftChange,
        onSend = onSend,
        modifier = modifier,
    )
}
