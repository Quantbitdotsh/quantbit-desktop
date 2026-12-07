package com.quantbit.desktop

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import com.quantbit.desktop.generated.resources.composer_hint
import com.quantbit.desktop.generated.resources.composer_label
import com.quantbit.desktop.generated.resources.composer_placeholder
import com.quantbit.desktop.generated.resources.public_channel_warning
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
    val canSend = draft.isNotBlank() && !sending && connection == DesktopConnection.CONNECTED
    Column(modifier = modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SpectrumMark(PrismPalette.Frame)
            Text(
                text = stringResource(Res.string.public_channel_warning),
                style = PrismTypography.meta,
                color = PrismPalette.Frame,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
        OutlinedTextField(
            value = draft,
            onValueChange = { if (it.length <= 2_000) onDraftChange(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .heightIn(min = 84.dp)
                .onPreviewKeyEvent {
                    if (it.type == KeyEventType.KeyDown && it.key == Key.Enter && it.isCtrlPressed && canSend) {
                        onSend()
                        true
                    } else {
                        false
                    }
                },
            label = { Text(stringResource(Res.string.composer_label), style = PrismTypography.meta) },
            placeholder = { Text(stringResource(Res.string.composer_placeholder), style = PrismTypography.meta) },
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
                    text = stringResource(Res.string.composer_hint),
                    style = PrismTypography.meta,
                    color = PrismPalette.Ink50,
                )
                Text(
                    text = stringResource(Res.string.character_count, draft.length),
                    style = PrismTypography.meta,
                    color = PrismPalette.Ink50,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            PrismButton(
                label = stringResource(if (sending) Res.string.sending else Res.string.send_relay),
                onClick = onSend,
                enabled = canSend,
            )
        }
    }
}
