package com.quantbit.desktop.vault

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantbit.desktop.PrismButton
import com.quantbit.desktop.PrismPalette
import com.quantbit.desktop.PrismShape
import com.quantbit.desktop.PrismTypography
import com.quantbit.desktop.SectionLabel
import com.quantbit.desktop.SpectrumMark
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.vault_backup_hint
import com.quantbit.desktop.generated.resources.vault_backup_path
import com.quantbit.desktop.generated.resources.vault_balances
import com.quantbit.desktop.generated.resources.vault_choose_another
import com.quantbit.desktop.generated.resources.vault_error
import com.quantbit.desktop.generated.resources.vault_eyebrow
import com.quantbit.desktop.generated.resources.vault_intro
import com.quantbit.desktop.generated.resources.vault_lock
import com.quantbit.desktop.generated.resources.vault_no_balances
import com.quantbit.desktop.generated.resources.vault_no_config
import com.quantbit.desktop.generated.resources.vault_owner
import com.quantbit.desktop.generated.resources.vault_passphrase
import com.quantbit.desktop.generated.resources.vault_proofs
import com.quantbit.desktop.generated.resources.vault_read_only
import com.quantbit.desktop.generated.resources.vault_safe
import com.quantbit.desktop.generated.resources.vault_title
import com.quantbit.desktop.generated.resources.vault_unlock
import org.jetbrains.compose.resources.stringResource

@Composable
fun VaultScreen(
    state: VaultState,
    onUnlock: (path: String, passphrase: String) -> Unit,
    onLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var path by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
    ) {
        Row {
            SpectrumMark(PrismPalette.Handshake)
            SectionLabel(
                text = stringResource(Res.string.vault_eyebrow),
                modifier = Modifier.padding(start = 10.dp),
            )
        }
        Text(
            text = stringResource(Res.string.vault_title),
            style = PrismTypography.display.copy(fontSize = 34.sp, lineHeight = 38.sp),
            color = PrismPalette.Ink100,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            text = stringResource(Res.string.vault_intro),
            style = PrismTypography.body,
            color = PrismPalette.Ink62,
            modifier = Modifier.padding(top = 10.dp),
        )
        HorizontalDivider(color = PrismPalette.Ink18, modifier = Modifier.padding(vertical = 22.dp))

        when (state) {
            VaultState.NoConfig -> Text(
                text = stringResource(Res.string.vault_no_config),
                style = PrismTypography.body,
                color = PrismPalette.Ink50,
            )

            VaultState.Locked -> Column {
                OutlinedTextField(
                    value = path,
                    onValueChange = { path = it },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Backup file path" },
                    label = { Text(stringResource(Res.string.vault_backup_path), style = PrismTypography.meta) },
                    placeholder = { Text(stringResource(Res.string.vault_backup_hint), style = PrismTypography.meta) },
                    singleLine = true,
                    textStyle = PrismTypography.meta,
                    shape = RoundedCornerShape(PrismShape.Corner),
                    colors = vaultFieldColors(),
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                        .semantics { contentDescription = "Backup passphrase" },
                    label = { Text(stringResource(Res.string.vault_passphrase), style = PrismTypography.meta) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    textStyle = PrismTypography.meta,
                    shape = RoundedCornerShape(PrismShape.Corner),
                    colors = vaultFieldColors(),
                )
                PrismButton(
                    label = stringResource(Res.string.vault_unlock),
                    onClick = { onUnlock(path, passphrase) },
                    enabled = path.isNotBlank() && passphrase.isNotBlank(),
                    modifier = Modifier.padding(top = 16.dp),
                )
            }

            VaultState.Error -> Column {
                Text(stringResource(Res.string.vault_error), style = PrismTypography.body, color = PrismPalette.Ink50)
                PrismButton(
                    label = stringResource(Res.string.vault_choose_another),
                    onClick = onLock,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }

            is VaultState.Unlocked -> Column {
                SectionLabel(stringResource(Res.string.vault_safe))
                Text(
                    text = state.safe,
                    style = PrismTypography.body,
                    color = PrismPalette.Ink100,
                    modifier = Modifier.padding(top = 6.dp),
                )
                SectionLabel(stringResource(Res.string.vault_owner), modifier = Modifier.padding(top = 18.dp))
                Text(
                    text = state.owner,
                    style = PrismTypography.meta,
                    color = PrismPalette.Ink62,
                    modifier = Modifier.padding(top = 6.dp),
                )
                SectionLabel(stringResource(Res.string.vault_proofs), modifier = Modifier.padding(top = 18.dp))
                Text(
                    text = state.proofsRemaining.toString(),
                    style = PrismTypography.display.copy(fontSize = 28.sp),
                    color = PrismPalette.Ink100,
                    modifier = Modifier.padding(top = 6.dp),
                )
                SectionLabel(stringResource(Res.string.vault_balances), modifier = Modifier.padding(top = 18.dp))
                if (state.balances.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.vault_no_balances),
                        style = PrismTypography.meta,
                        color = PrismPalette.Ink50,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                } else {
                    state.balances.forEach { balance ->
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                            Text(balance.symbol, style = PrismTypography.meta, color = PrismPalette.Ink62)
                            Text(
                                text = balance.amount.toString(),
                                style = PrismTypography.meta,
                                color = PrismPalette.Ink100,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(Res.string.vault_read_only),
                    style = PrismTypography.meta,
                    color = PrismPalette.Ink50,
                    modifier = Modifier.padding(top = 20.dp),
                )
                PrismButton(
                    label = stringResource(Res.string.vault_lock),
                    onClick = onLock,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun vaultFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PrismPalette.Ink100,
    unfocusedTextColor = PrismPalette.Ink100,
    focusedBorderColor = PrismPalette.Handshake,
    unfocusedBorderColor = PrismPalette.Ink18,
    focusedLabelColor = PrismPalette.Handshake,
    unfocusedLabelColor = PrismPalette.Ink50,
    cursorColor = PrismPalette.Handshake,
)
