package com.quantbit.desktop

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ConversationHeader(title: String, subtitle: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = PrismTypography.display.copy(fontSize = 24.sp), color = PrismPalette.Ink100)
            Text(
                text = subtitle,
                style = PrismTypography.meta,
                color = PrismPalette.Ink50,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        trailing?.let { SectionLabel(it, modifier = Modifier.padding(start = 16.dp)) }
    }
}
