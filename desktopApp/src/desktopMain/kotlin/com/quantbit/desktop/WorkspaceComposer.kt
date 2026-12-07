package com.quantbit.desktop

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
import org.jetbrains.compose.resources.stringResource

@Composable
fun WorkspaceComposer(
    draft: String,
    label: String,
    sendLabel: String,
    sending: Boolean,
    enabled: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canSend = draft.isNotBlank() && !sending && enabled
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { if (it.length <= 2_000) onDraftChange(it) },
            modifier = Modifier.weight(1f).heightIn(min = 56.dp).onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.key == Key.Enter && it.isCtrlPressed && canSend) {
                    onSend()
                    true
                } else {
                    false
                }
            },
            label = { Text(label, style = PrismTypography.meta) },
            placeholder = { Text(label, style = PrismTypography.meta) },
            textStyle = PrismTypography.body,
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
        PrismButton(
            label = "↑",
            accessibleLabel = sendLabel,
            onClick = onSend,
            enabled = canSend,
            modifier = Modifier.padding(start = 12.dp),
        )
        if (draft.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.character_count, draft.length),
                style = PrismTypography.meta,
                color = PrismPalette.Ink50,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}
