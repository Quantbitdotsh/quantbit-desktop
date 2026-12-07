package com.quantbit.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.connect_relay
import com.quantbit.desktop.generated.resources.hops_label
import com.quantbit.desktop.generated.resources.hops_not_observed
import com.quantbit.desktop.generated.resources.network_caption
import com.quantbit.desktop.generated.resources.network_empty
import com.quantbit.desktop.generated.resources.network_heading
import com.quantbit.desktop.generated.resources.network_offline
import com.quantbit.desktop.generated.resources.network_peer
import com.quantbit.desktop.generated.resources.network_private_boundary
import com.quantbit.desktop.generated.resources.network_public_boundary
import com.quantbit.desktop.generated.resources.network_relay
import com.quantbit.desktop.generated.resources.network_staging
import com.quantbit.desktop.generated.resources.network_status
import com.quantbit.desktop.generated.resources.network_you
import com.quantbit.desktop.generated.resources.ttl_label
import com.quantbit.desktop.generated.resources.ttl_not_applicable
import com.quantbit.desktop.relay.DesktopConnection
import org.jetbrains.compose.resources.stringResource

@Composable
fun WorkspaceNetwork(
    connection: DesktopConnection,
    private: Boolean,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accessible = stringResource(Res.string.network_status)
    Column(modifier = modifier.semantics { contentDescription = accessible }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel(stringResource(Res.string.network_heading))
            SectionLabel(
                text = stringResource(if (connection == DesktopConnection.CONNECTED) Res.string.network_staging else Res.string.network_offline),
                color = if (connection == DesktopConnection.CONNECTED) PrismPalette.Cipher else PrismPalette.Frame,
            )
        }
        HorizontalDivider(color = PrismPalette.Ink18)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (connection == DesktopConnection.CONNECTED) {
                Column(modifier = Modifier.align(Alignment.Center).padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RouteNode(stringResource(Res.string.network_you), PrismPalette.Handshake)
                        HorizontalDivider(modifier = Modifier.weight(1f), color = PrismPalette.Relay)
                        RouteNode(stringResource(Res.string.network_relay), PrismPalette.Relay)
                        HorizontalDivider(modifier = Modifier.weight(1f), color = PrismPalette.Relay)
                        RouteNode(stringResource(Res.string.network_peer), PrismPalette.Hop)
                    }
                    Text(
                        text = stringResource(Res.string.network_caption),
                        style = PrismTypography.meta,
                        color = PrismPalette.Ink62,
                        modifier = Modifier.padding(top = 32.dp),
                    )
                    Text(
                        text = stringResource(if (private) Res.string.network_private_boundary else Res.string.network_public_boundary),
                        style = PrismTypography.meta,
                        color = PrismPalette.Ink50,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            } else {
                Column(modifier = Modifier.align(Alignment.Center).padding(24.dp)) {
                    Text(
                        text = stringResource(Res.string.network_empty),
                        style = PrismTypography.body,
                        color = PrismPalette.Ink62,
                    )
                    PrismButton(
                        label = stringResource(Res.string.connect_relay),
                        onClick = onConnect,
                        enabled = connection != DesktopConnection.CONNECTING,
                        modifier = Modifier.padding(top = 20.dp),
                    )
                }
            }
        }
        HorizontalDivider(color = PrismPalette.Ink18)
        Row(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                SectionLabel(stringResource(Res.string.hops_label))
                Text(text = "—", style = PrismTypography.display, color = PrismPalette.Ink100)
                SectionLabel(stringResource(Res.string.hops_not_observed))
            }
            Column(horizontalAlignment = Alignment.End) {
                SectionLabel(stringResource(Res.string.ttl_label))
                Text(text = "—", style = PrismTypography.display, color = PrismPalette.Ink100)
                SectionLabel(stringResource(Res.string.ttl_not_applicable))
            }
        }
    }
}

@Composable
private fun RouteNode(label: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        SpectrumMark(color)
        Text(
            text = label,
            style = PrismTypography.meta,
            color = PrismPalette.Ink100,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}
