package com.quantbit.desktop

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.ble_detail
import com.quantbit.desktop.generated.resources.ble_label
import com.quantbit.desktop.generated.resources.ble_unavailable
import com.quantbit.desktop.generated.resources.channel_detail
import com.quantbit.desktop.generated.resources.channel_index
import com.quantbit.desktop.generated.resources.channel_local
import com.quantbit.desktop.generated.resources.channel_selection
import com.quantbit.desktop.generated.resources.connect_relay
import com.quantbit.desktop.generated.resources.footer_ephemeral
import com.quantbit.desktop.generated.resources.identity_label
import com.quantbit.desktop.generated.resources.reduced_motion
import com.quantbit.desktop.relay.DesktopConnection
import org.jetbrains.compose.resources.stringResource

@Composable
fun ChannelRail(
    channel: String,
    identity: String,
    connection: DesktopConnection,
    reducedMotion: Boolean,
    onChannelSelected: (String) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.selectableGroup().padding(20.dp)) {
        SectionLabel(stringResource(Res.string.channel_index))
        ChannelOption(
            selected = channel == "s",
            onSelected = { onChannelSelected("s") },
            modifier = Modifier.padding(top = 16.dp),
        )
        Column(modifier = Modifier.padding(vertical = 24.dp)) {
            Text(
                text = stringResource(Res.string.ble_label),
                style = PrismTypography.body,
                color = PrismPalette.Ink62,
            )
            Text(
                text = stringResource(Res.string.ble_unavailable),
                style = PrismTypography.meta,
                color = PrismPalette.Ink50,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                text = stringResource(Res.string.ble_detail),
                style = PrismTypography.meta,
                color = PrismPalette.Ink50,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        HorizontalDivider(color = PrismPalette.Ink18)
        Spacer(modifier = Modifier.weight(1f))
        PrismToggle(
            label = stringResource(Res.string.reduced_motion),
            checked = reducedMotion,
            onCheckedChange = onReducedMotionChange,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        Text(
            text = stringResource(Res.string.identity_label, identity),
            style = PrismTypography.meta,
            color = PrismPalette.Ink50,
        )
        Text(
            text = stringResource(Res.string.footer_ephemeral),
            style = PrismTypography.meta,
            color = PrismPalette.Ink50,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (connection != DesktopConnection.CONNECTED) {
            PrismButton(
                label = stringResource(Res.string.connect_relay),
                onClick = onConnect,
                enabled = connection != DesktopConnection.CONNECTING,
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            )
        }
    }
}

@Composable
fun ChannelStrip(
    channel: String,
    connection: DesktopConnection,
    reducedMotion: Boolean,
    onReducedMotionChange: (Boolean) -> Unit,
    onChannelSelected: (String) -> Unit,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.selectableGroup().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChannelOption(
                selected = channel == "s",
                onSelected = { onChannelSelected("s") },
                modifier = Modifier.weight(1f),
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(Res.string.ble_label),
                    style = PrismTypography.meta,
                    color = PrismPalette.Ink62,
                )
                Text(
                    text = stringResource(Res.string.ble_unavailable),
                    style = PrismTypography.meta,
                    color = PrismPalette.Ink50,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            if (connection != DesktopConnection.CONNECTED) {
                PrismButton(
                    label = stringResource(Res.string.connect_relay),
                    onClick = onConnect,
                    enabled = connection != DesktopConnection.CONNECTING,
                )
            }
        }
        PrismToggle(
            label = stringResource(Res.string.reduced_motion),
            checked = reducedMotion,
            onCheckedChange = onReducedMotionChange,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun ChannelOption(selected: Boolean, onSelected: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val accessibleName = stringResource(Res.string.channel_selection)
    Column(
        modifier = modifier
            .heightIn(min = 64.dp)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onSelected,
            )
            .border(
                width = 1.dp,
                color = when {
                    focused -> PrismPalette.Ink50
                    selected -> PrismPalette.Ink18
                    else -> PrismPalette.Ground
                },
            )
            .semantics(mergeDescendants = true) { contentDescription = accessibleName }
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SpectrumMark(if (selected) PrismPalette.Handshake else PrismPalette.Ink50)
            Text(
                text = stringResource(Res.string.channel_local),
                style = PrismTypography.body,
                color = if (selected) PrismPalette.Ink100 else PrismPalette.Ink62,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
        Text(
            text = stringResource(Res.string.channel_detail),
            style = PrismTypography.meta,
            color = PrismPalette.Ink50,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
