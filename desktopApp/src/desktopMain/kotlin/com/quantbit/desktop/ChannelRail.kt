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
import com.quantbit.desktop.generated.resources.ble_unavailable
import com.quantbit.desktop.generated.resources.channel_local
import com.quantbit.desktop.generated.resources.channel_selection
import com.quantbit.desktop.generated.resources.channels_heading
import com.quantbit.desktop.generated.resources.connect_relay
import com.quantbit.desktop.generated.resources.direct_heading
import com.quantbit.desktop.generated.resources.footer_ephemeral
import com.quantbit.desktop.generated.resources.identity_label
import com.quantbit.desktop.generated.resources.pilot_label
import com.quantbit.desktop.generated.resources.private_channel
import com.quantbit.desktop.generated.resources.private_identity
import com.quantbit.desktop.generated.resources.private_peer_accessible
import com.quantbit.desktop.generated.resources.reduced_motion
import com.quantbit.desktop.generated.resources.status_connected
import com.quantbit.desktop.generated.resources.status_connecting
import com.quantbit.desktop.generated.resources.status_disconnected
import com.quantbit.desktop.generated.resources.status_failed
import com.quantbit.desktop.generated.resources.value_heading
import com.quantbit.desktop.generated.resources.vault_accessible
import com.quantbit.desktop.generated.resources.vault_channel
import com.quantbit.desktop.relay.DesktopConnection
import org.jetbrains.compose.resources.stringResource

@Composable
fun ChannelRail(
    channel: String,
    mode: DesktopConversationMode = DesktopConversationMode.PUBLIC,
    onModeSelected: (DesktopConversationMode) -> Unit = {},
    identity: String,
    connection: DesktopConnection,
    reducedMotion: Boolean,
    onChannelSelected: (String) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.selectableGroup()) {
        Column(modifier = Modifier.padding(18.dp)) {
            PrismBrand(iconSize = 26.dp)
            SectionLabel(stringResource(Res.string.pilot_label), modifier = Modifier.padding(top = 10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 18.dp)) {
                SpectrumMark(if (connection == DesktopConnection.CONNECTED) PrismPalette.Cipher else PrismPalette.Frame)
                Text(
                    text = stringResource(
                        when (connection) {
                            DesktopConnection.CONNECTED -> Res.string.status_connected
                            DesktopConnection.CONNECTING -> Res.string.status_connecting
                            DesktopConnection.DISCONNECTED -> Res.string.status_disconnected
                            DesktopConnection.FAILED -> Res.string.status_failed
                        },
                    ),
                    style = PrismTypography.meta,
                    color = PrismPalette.Ink50,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        }
        HorizontalDivider(color = PrismPalette.Ink18)
        Column(modifier = Modifier.padding(vertical = 18.dp)) {
            SectionLabel(stringResource(Res.string.channels_heading), modifier = Modifier.padding(horizontal = 18.dp))
            ChannelOption(
                selected = mode == DesktopConversationMode.PUBLIC && channel == "s",
                onSelected = {
                    onChannelSelected("s")
                    onModeSelected(DesktopConversationMode.PUBLIC)
                },
                modifier = Modifier.padding(top = 10.dp),
            )
            SectionLabel(
                stringResource(Res.string.value_heading),
                modifier = Modifier.padding(start = 18.dp, top = 24.dp, bottom = 10.dp),
            )
            ChannelOption(
                selected = mode == DesktopConversationMode.VAULT,
                title = stringResource(Res.string.vault_channel),
                accessibleName = stringResource(Res.string.vault_accessible),
                onSelected = { onModeSelected(DesktopConversationMode.VAULT) },
            )
            SectionLabel(
                stringResource(Res.string.direct_heading),
                modifier = Modifier.padding(start = 18.dp, top = 24.dp, bottom = 10.dp),
            )
            ChannelOption(
                selected = mode == DesktopConversationMode.PRIVATE,
                title = stringResource(Res.string.private_channel),
                accessibleName = stringResource(Res.string.private_peer_accessible),
                onSelected = { onModeSelected(DesktopConversationMode.PRIVATE) },
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        HorizontalDivider(color = PrismPalette.Ink18)
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(Res.string.ble_unavailable),
                style = PrismTypography.meta,
                color = PrismPalette.Ink50,
            )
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
                text = if (mode == DesktopConversationMode.PRIVATE) stringResource(Res.string.private_identity)
                else stringResource(Res.string.footer_ephemeral),
                style = PrismTypography.meta,
                color = PrismPalette.Ink50,
                modifier = Modifier.padding(top = 8.dp),
            )
            if (connection != DesktopConnection.CONNECTED) {
                PrismButton(
                    label = stringResource(Res.string.connect_relay),
                    onClick = onConnect,
                    enabled = connection != DesktopConnection.CONNECTING,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun ChannelOption(
    selected: Boolean,
    onSelected: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(Res.string.channel_local),
    accessibleName: String = stringResource(Res.string.channel_selection),
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)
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
                    selected -> PrismPalette.Ink100
                    else -> PrismPalette.Ground
                },
            )
            .semantics(mergeDescendants = true) { contentDescription = accessibleName }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SpectrumMark(if (selected) PrismPalette.Handshake else PrismPalette.Ink50)
        Text(
            text = title,
            style = PrismTypography.body,
            color = if (selected) PrismPalette.Ink100 else PrismPalette.Ink62,
            modifier = Modifier.padding(start = 10.dp),
        )
    }
}
