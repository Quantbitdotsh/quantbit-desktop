package com.quantbit.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.quantbit.desktop.protocol.DesktopRoute
import com.quantbit.desktop.relay.DesktopConnection
import com.quantbit.desktop.relay.DesktopConversationState
import org.junit.Rule
import org.junit.Test

class DesktopCompactUiTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `compact layout keeps channel and reduced motion controls reachable`() {
        rule.setContent {
            Box(modifier = androidx.compose.ui.Modifier.size(860.dp, 700.dp)) {
                DesktopApp(
                    state = DesktopConversationState(connection = DesktopConnection.CONNECTED),
                    identity = "fixture-npub",
                    routeFor = { DesktopRoute() },
                    onChannelSelected = {},
                    onDraftChange = {},
                    onSend = {},
                    onConnect = {},
                )
            }
        }

        rule.onNodeWithContentDescription("Channel selection").assertExists()
        rule.onNodeWithContentDescription("Reduced motion").assertExists().performClick().assertIsOn()
    }
}
