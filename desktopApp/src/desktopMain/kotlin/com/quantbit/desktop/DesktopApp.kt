package com.quantbit.desktop

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.footer_local
import com.quantbit.desktop.generated.resources.pilot_label
import com.quantbit.desktop.generated.resources.status_connected
import com.quantbit.desktop.generated.resources.status_connecting
import com.quantbit.desktop.generated.resources.status_disconnected
import com.quantbit.desktop.generated.resources.status_failed
import com.quantbit.desktop.protocol.DesktopMessage
import com.quantbit.desktop.relay.DesktopConnection
import com.quantbit.desktop.relay.DesktopConversation
import com.quantbit.desktop.relay.DesktopConversationState
import com.quantbit.desktop.relay.PrivateChatController
import com.quantbit.desktop.identity.DpapiIdentityStore
import com.quantbit.desktop.identity.IdentityStore
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun DesktopApp(
    state: DesktopConversationState,
    identity: String,
    routeFor: (String) -> com.quantbit.desktop.protocol.DesktopRoute,
    mode: DesktopConversationMode = DesktopConversationMode.PUBLIC,
    onModeSelected: (DesktopConversationMode) -> Unit = {},
    privateContent: (@Composable (onAnatomy: (DesktopMessage) -> Unit) -> Unit)? = null,
    privateRouteFor: ((DesktopMessage) -> com.quantbit.desktop.protocol.DesktopRoute)? = null,
    onChannelSelected: (String) -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onConnect: () -> Unit,
) {
    var reducedMotion by remember { mutableStateOf(false) }
    var selectedMessage by remember { mutableStateOf<DesktopMessage?>(null) }
    CompositionLocalProvider(LocalPrismReducedMotion provides reducedMotion) {
        PrismSurface(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                DesktopTopBar(state.connection)
                HorizontalDivider(color = PrismPalette.Ink18)
                androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val compact = maxWidth < 920.dp
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (!compact) {
                            ChannelRail(
                                channel = state.channel,
                                mode = mode,
                                onModeSelected = onModeSelected,
                                identity = identity,
                                connection = state.connection,
                                reducedMotion = reducedMotion,
                                onChannelSelected = onChannelSelected,
                                onReducedMotionChange = { reducedMotion = it },
                                onConnect = onConnect,
                                modifier = Modifier.width(248.dp),
                            )
                            VerticalDivider(color = PrismPalette.Ink18)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            if (compact) {
                                ChannelStrip(
                                    channel = state.channel,
                                    mode = mode,
                                    onModeSelected = onModeSelected,
                                    connection = state.connection,
                                    reducedMotion = reducedMotion,
                                    onReducedMotionChange = { reducedMotion = it },
                                    onChannelSelected = onChannelSelected,
                                    onConnect = onConnect,
                                )
                                HorizontalDivider(color = PrismPalette.Ink18)
                            }
                            if (mode == DesktopConversationMode.PRIVATE && privateContent != null) {
                                androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    privateContent { selectedMessage = it }
                                }
                            } else {
                                MessageTimeline(
                                    messages = state.messages,
                                    onAnatomy = { selectedMessage = it },
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                )
                                HorizontalDivider(color = PrismPalette.Ink18)
                                MessageComposer(
                                    draft = state.drafts[state.channel].orEmpty(),
                                    sending = state.sending,
                                    connection = state.connection,
                                    onDraftChange = onDraftChange,
                                    onSend = onSend,
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = PrismPalette.Ink18)
                Row(modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                    SectionLabel(stringResource(Res.string.footer_local))
                }
            }
            selectedMessage?.let { message ->
                AnatomyDialog(
                    message = message,
                    route = if (mode == DesktopConversationMode.PRIVATE && privateRouteFor != null) {
                        privateRouteFor(message)
                    } else {
                        routeFor(message.id)
                    },
                    onDismiss = { selectedMessage = null },
                )
            }
        }
    }
}

@Composable
private fun DesktopTopBar(connection: DesktopConnection) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrismBrand()
        SectionLabel(
            text = stringResource(Res.string.pilot_label),
            modifier = Modifier.padding(start = 24.dp),
        )
        Row(
            modifier = Modifier.weight(1f).padding(start = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
        ) {
            SpectrumMark(if (connection == DesktopConnection.CONNECTED) PrismPalette.Cipher else PrismPalette.Frame)
            SectionLabel(
                text = stringResource(
                    when (connection) {
                        DesktopConnection.CONNECTED -> Res.string.status_connected
                        DesktopConnection.CONNECTING -> Res.string.status_connecting
                        DesktopConnection.DISCONNECTED -> Res.string.status_disconnected
                        DesktopConnection.FAILED -> Res.string.status_failed
                    },
                ),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
fun LiveDesktopApp(
    endpoint: String,
    onRelayReady: suspend () -> Unit = {},
    initialMode: DesktopConversationMode = DesktopConversationMode.PUBLIC,
    initialPeer: String? = null,
    initialPrivateMessage: String? = null,
    identityStore: IdentityStore = DpapiIdentityStore(LocalDataDirectory.identityFile),
) {
    val identity = remember { NostrIdentity.generate() }
    val conversation = remember { DesktopConversation(endpoint, identity) }
    val state by conversation.state.collectAsState()
    val scope = rememberCoroutineScope()
    val controller = remember(endpoint, identityStore, initialPeer) {
        PrivateChatController(endpoint, identityStore, scope, initialPeer)
    }
    val privateState by controller.state.collectAsState()
    var mode by remember { mutableStateOf(initialMode) }
    DisposableEffect(conversation, controller) {
        onDispose {
            conversation.close()
            controller.close()
        }
    }
    LaunchedEffect(conversation) {
        if (conversation.connect()) onRelayReady()
    }
    LaunchedEffect(initialPeer, initialMode) {
        if (initialMode == DesktopConversationMode.PRIVATE && initialPeer != null) {
            val connected = controller.connectPeer(initialPeer)
            if (connected && initialPrivateMessage != null) {
                controller.updateDraft(initialPrivateMessage)
                controller.send()
            }
            if (connected) onRelayReady()
        }
    }
    DesktopApp(
        state = state,
        identity = identity.getShortNpub(),
        routeFor = conversation::routeFor,
        mode = mode,
        onModeSelected = { mode = it },
        privateContent = { onAnatomy ->
            PrivateChatScreen(
                state = privateState,
                onPeerChange = controller::updatePeerDraft,
                onPeerConnect = { scope.launch { controller.connectPeer(privateState.peerDraft) } },
                onDraftChange = controller::updateDraft,
                onSend = { scope.launch { controller.send() } },
                onMarkRead = { scope.launch { controller.markRead(it) } },
                onAnatomy = onAnatomy,
                toDesktopMessage = controller::toDesktopMessage,
                modifier = Modifier.fillMaxSize(),
            )
        },
        privateRouteFor = controller::routeFor,
        onChannelSelected = conversation::selectChannel,
        onDraftChange = conversation::updateDraft,
        onSend = { scope.launch { conversation.send() } },
        onConnect = { scope.launch { conversation.connect() } },
    )
}
