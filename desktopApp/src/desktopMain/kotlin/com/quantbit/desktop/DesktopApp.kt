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
import com.quantbit.desktop.generated.resources.channel_local
import com.quantbit.desktop.generated.resources.public_subtitle
import com.quantbit.desktop.protocol.DesktopMessage
import com.quantbit.desktop.relay.DesktopConnection
import com.quantbit.desktop.relay.DesktopConversation
import com.quantbit.desktop.relay.DesktopConversationState
import com.quantbit.desktop.relay.PrivateChatController
import com.quantbit.desktop.identity.DpapiIdentityStore
import com.quantbit.desktop.identity.IdentityStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.quantbit.desktop.vault.VaultConfig
import com.quantbit.desktop.vault.VaultController
import com.quantbit.desktop.vault.VaultScreen
import org.jetbrains.compose.resources.stringResource

@Composable
fun DesktopApp(
    state: DesktopConversationState,
    identity: String,
    routeFor: (String) -> com.quantbit.desktop.protocol.DesktopRoute,
    mode: DesktopConversationMode = DesktopConversationMode.PUBLIC,
    onModeSelected: (DesktopConversationMode) -> Unit = {},
    privateContent: (@Composable (onAnatomy: (DesktopMessage) -> Unit) -> Unit)? = null,
    vaultContent: (@Composable () -> Unit)? = null,
    privateRouteFor: ((DesktopMessage) -> com.quantbit.desktop.protocol.DesktopRoute)? = null,
    privateConnection: DesktopConnection? = null,
    privateIdentity: String? = null,
    onPrivateConnect: (() -> Unit)? = null,
    onChannelSelected: (String) -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onConnect: () -> Unit,
) {
    var reducedMotion by remember { mutableStateOf(false) }
    var selectedMessage by remember { mutableStateOf<DesktopMessage?>(null) }
    val activeConnection = if (mode == DesktopConversationMode.PRIVATE) {
        privateConnection ?: DesktopConnection.DISCONNECTED
    } else {
        state.connection
    }
    CompositionLocalProvider(LocalPrismReducedMotion provides reducedMotion) {
        PrismSurface(modifier = Modifier.fillMaxSize()) {
            androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val railWidth = if (maxWidth < 720.dp) 176.dp else 220.dp
                val showNetwork = maxWidth >= 960.dp
                Row(modifier = Modifier.fillMaxSize()) {
                    ChannelRail(
                        channel = state.channel,
                        mode = mode,
                        onModeSelected = onModeSelected,
                        identity = if (mode == DesktopConversationMode.PRIVATE) privateIdentity.orEmpty() else identity,
                        connection = activeConnection,
                        reducedMotion = reducedMotion,
                        onChannelSelected = onChannelSelected,
                        onReducedMotionChange = { reducedMotion = it },
                        onConnect = if (mode == DesktopConversationMode.PRIVATE) onPrivateConnect ?: onConnect else onConnect,
                        modifier = Modifier.width(railWidth),
                    )
                    VerticalDivider(color = PrismPalette.Ink18)
                    Column(modifier = Modifier.weight(1f)) {
                        if (mode == DesktopConversationMode.VAULT && vaultContent != null) {
                            vaultContent()
                        } else if (mode == DesktopConversationMode.PRIVATE && privateContent != null) {
                            androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                privateContent { selectedMessage = it }
                            }
                        } else {
                            ConversationHeader(
                                title = stringResource(Res.string.channel_local),
                                subtitle = stringResource(Res.string.public_subtitle),
                            )
                            HorizontalDivider(color = PrismPalette.Ink18)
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
                    if (showNetwork && mode != DesktopConversationMode.VAULT) {
                        VerticalDivider(color = PrismPalette.Ink18)
                        WorkspaceNetwork(
                            connection = activeConnection,
                            private = mode == DesktopConversationMode.PRIVATE,
                            onConnect = if (mode == DesktopConversationMode.PRIVATE) onPrivateConnect ?: onConnect else onConnect,
                            modifier = Modifier.width(280.dp),
                        )
                    }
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
    val vaultConfig = remember { VaultConfig.fromSystemProperties() }
    val vaultController = remember { VaultController(vaultConfig) }
    val vaultState by vaultController.state.collectAsState()
    val vaultTx by vaultController.tx.collectAsState()
    val vaultHistory by vaultController.history.collectAsState()
    val vaultAddress = remember { runCatching { vaultController.walletAddress() }.getOrNull() }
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
        vaultContent = {
            VaultScreen(
                state = vaultState,
                onUnlock = { path, passphrase ->
                    scope.launch(Dispatchers.IO) { vaultController.unlock(path, passphrase) }
                },
                onLock = vaultController::lock,
                walletAddress = vaultAddress,
                onCreate = { path, passphrase ->
                    scope.launch(Dispatchers.IO) { vaultController.createSafe(path, passphrase) }
                },
                onConfirm = { passphrase ->
                    scope.launch(Dispatchers.IO) { vaultController.confirmBackup(passphrase) }
                },
                tokens = vaultConfig.tokens,
                tx = vaultTx,
                onDeposit = { token, amount ->
                    scope.launch(Dispatchers.IO) { vaultController.deposit(token, amount) }
                },
                onTransfer = { token, recipient, amount ->
                    scope.launch(Dispatchers.IO) { vaultController.transfer(token, recipient, amount) }
                },
                onWithdraw = { token, amount ->
                    scope.launch(Dispatchers.IO) { vaultController.withdraw(token, amount) }
                },
                onRecharge = { path, passphrase ->
                    scope.launch(Dispatchers.IO) { vaultController.recharge(path, passphrase) }
                },
                history = vaultHistory,
                historyEnabled = vaultConfig.deployBlock != null,
                modifier = Modifier.fillMaxSize(),
            )
        },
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
        privateConnection = privateState.conversation?.connection,
        privateIdentity = privateState.identity?.getShortNpub(),
        onPrivateConnect = { scope.launch { controller.connectPeer(privateState.peerDraft) } },
        onChannelSelected = conversation::selectChannel,
        onDraftChange = conversation::updateDraft,
        onSend = { scope.launch { conversation.send() } },
        onConnect = { scope.launch { conversation.connect() } },
    )
}
