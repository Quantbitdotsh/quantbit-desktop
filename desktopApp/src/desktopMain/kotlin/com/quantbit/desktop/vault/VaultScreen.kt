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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigInteger
import com.quantbit.desktop.PrismButton
import com.quantbit.desktop.PrismPalette
import com.quantbit.desktop.PrismShape
import com.quantbit.desktop.PrismTypography
import com.quantbit.desktop.SectionLabel
import com.quantbit.desktop.SpectrumMark
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.vault_backup_hint
import com.quantbit.desktop.generated.resources.vault_backup_path
import com.quantbit.desktop.generated.resources.vault_backup_saved
import com.quantbit.desktop.generated.resources.vault_balances
import com.quantbit.desktop.generated.resources.vault_cancel
import com.quantbit.desktop.generated.resources.vault_choose_another
import com.quantbit.desktop.generated.resources.vault_confirm
import com.quantbit.desktop.generated.resources.vault_confirm_button
import com.quantbit.desktop.generated.resources.vault_confirm_passphrase
import com.quantbit.desktop.generated.resources.vault_create
import com.quantbit.desktop.generated.resources.vault_create_button
import com.quantbit.desktop.generated.resources.vault_create_title
import com.quantbit.desktop.generated.resources.vault_create_warning
import com.quantbit.desktop.generated.resources.vault_created
import com.quantbit.desktop.generated.resources.vault_error
import com.quantbit.desktop.generated.resources.vault_eyebrow
import com.quantbit.desktop.generated.resources.vault_fund
import com.quantbit.desktop.generated.resources.vault_history
import com.quantbit.desktop.generated.resources.vault_history_empty
import com.quantbit.desktop.generated.resources.vault_history_unconfigured
import com.quantbit.desktop.generated.resources.vault_event_air_funded
import com.quantbit.desktop.generated.resources.vault_event_air_reclaimed
import com.quantbit.desktop.generated.resources.vault_event_block
import com.quantbit.desktop.generated.resources.vault_event_deposit
import com.quantbit.desktop.generated.resources.vault_event_emergency
import com.quantbit.desktop.generated.resources.vault_event_receipt_token
import com.quantbit.desktop.generated.resources.vault_event_recharge
import com.quantbit.desktop.generated.resources.vault_event_transfer
import com.quantbit.desktop.generated.resources.vault_event_voucher
import com.quantbit.desktop.generated.resources.vault_event_withdraw
import com.quantbit.desktop.generated.resources.vault_intro
import com.quantbit.desktop.generated.resources.vault_lock
import com.quantbit.desktop.generated.resources.vault_no_balances
import com.quantbit.desktop.generated.resources.vault_no_config
import com.quantbit.desktop.generated.resources.vault_owner
import com.quantbit.desktop.generated.resources.vault_passphrase
import com.quantbit.desktop.generated.resources.vault_passphrase_mismatch
import com.quantbit.desktop.generated.resources.vault_passphrase_short
import com.quantbit.desktop.generated.resources.vault_proofs
import com.quantbit.desktop.generated.resources.vault_recharge_button
import com.quantbit.desktop.generated.resources.vault_recharge_hint
import com.quantbit.desktop.generated.resources.vault_recharge_needed
import com.quantbit.desktop.generated.resources.vault_recharge_title
import com.quantbit.desktop.generated.resources.vault_safe
import com.quantbit.desktop.generated.resources.vault_submit
import com.quantbit.desktop.generated.resources.vault_testnet
import com.quantbit.desktop.generated.resources.vault_title
import com.quantbit.desktop.generated.resources.vault_unlock
import com.quantbit.desktop.generated.resources.vault_wallet
import com.quantbit.desktop.generated.resources.vault_actions
import com.quantbit.desktop.generated.resources.vault_amount
import com.quantbit.desktop.generated.resources.vault_deposit
import com.quantbit.desktop.generated.resources.vault_invalid_amount
import com.quantbit.desktop.generated.resources.vault_invalid_recipient
import com.quantbit.desktop.generated.resources.vault_no_tokens
import com.quantbit.desktop.generated.resources.vault_recipient
import com.quantbit.desktop.generated.resources.vault_transfer
import com.quantbit.desktop.generated.resources.vault_tx
import com.quantbit.desktop.generated.resources.vault_waiting
import com.quantbit.desktop.generated.resources.vault_withdraw
import com.quantbit.valuecore.VaultEvent
import com.quantbit.valuecore.VaultEventKind
import java.math.BigDecimal
import org.jetbrains.compose.resources.stringResource

@Composable
fun VaultScreen(
    state: VaultState,
    onUnlock: (path: String, passphrase: String) -> Unit,
    onLock: () -> Unit,
    walletAddress: String? = null,
    onCreate: (path: String, passphrase: String) -> Unit = { _, _ -> },
    onConfirm: (passphrase: String) -> Unit = {},
    tokens: List<VaultToken> = emptyList(),
    tx: VaultTx = VaultTx(),
    onDeposit: (token: String, amount: BigInteger) -> Unit = { _, _ -> },
    onTransfer: (token: String, recipient: String, amount: BigInteger) -> Unit = { _, _, _ -> },
    onWithdraw: (token: String, amount: BigInteger) -> Unit = { _, _ -> },
    onRecharge: (path: String, passphrase: String) -> Unit = { _, _ -> },
    history: List<VaultEvent> = emptyList(),
    historyEnabled: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var creating by remember { mutableStateOf(false) }
    var unlockPath by remember { mutableStateOf("") }
    var unlockPassphrase by remember { mutableStateOf("") }
    var createPath by remember { mutableStateOf("") }
    var createPassphrase by remember { mutableStateOf("") }
    var createConfirm by remember { mutableStateOf("") }
    var reentry by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val shortError = stringResource(Res.string.vault_passphrase_short)
    val mismatchError = stringResource(Res.string.vault_passphrase_mismatch)
    val genericError = stringResource(Res.string.vault_error)

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Row {
            SpectrumMark(PrismPalette.Handshake)
            SectionLabel(stringResource(Res.string.vault_eyebrow), modifier = Modifier.padding(start = 10.dp))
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

            VaultState.Locked -> if (creating) {
                Column {
                    SectionLabel(stringResource(Res.string.vault_create_title))
                    if (walletAddress != null) {
                        SectionLabel(stringResource(Res.string.vault_wallet), modifier = Modifier.padding(top = 18.dp))
                        Text(walletAddress, style = PrismTypography.body, color = PrismPalette.Ink100, modifier = Modifier.padding(top = 6.dp))
                        Text(
                            text = stringResource(Res.string.vault_fund),
                            style = PrismTypography.meta,
                            color = PrismPalette.Ink50,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    VaultField(
                        value = createPath,
                        onValueChange = { createPath = it },
                        label = stringResource(Res.string.vault_backup_path),
                        description = "Create backup path",
                        hint = stringResource(Res.string.vault_backup_hint),
                        modifier = Modifier.padding(top = 14.dp),
                    )
                    VaultField(
                        value = createPassphrase,
                        onValueChange = { createPassphrase = it },
                        label = stringResource(Res.string.vault_passphrase),
                        description = "Create passphrase",
                        password = true,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    VaultField(
                        value = createConfirm,
                        onValueChange = { createConfirm = it },
                        label = stringResource(Res.string.vault_confirm_passphrase),
                        description = "Confirm create passphrase",
                        password = true,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Text(
                        text = stringResource(Res.string.vault_create_warning),
                        style = PrismTypography.meta,
                        color = PrismPalette.Ink50,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    localError?.let {
                        Text(it, style = PrismTypography.meta, color = PrismPalette.Frame, modifier = Modifier.padding(top = 8.dp))
                    }
                    Row(modifier = Modifier.padding(top = 16.dp)) {
                        PrismButton(
                            label = stringResource(Res.string.vault_create_button),
                            onClick = {
                                val validation = when {
                                    createPassphrase.length < 12 -> shortError
                                    createPassphrase != createConfirm -> mismatchError
                                    createPath.isBlank() -> genericError
                                    else -> null
                                }
                                localError = validation
                                if (validation == null) onCreate(createPath, createPassphrase)
                            },
                            enabled = createPath.isNotBlank() && createPassphrase.isNotBlank() && createConfirm.isNotBlank(),
                        )
                        PrismButton(
                            label = stringResource(Res.string.vault_cancel),
                            onClick = {
                                creating = false
                                localError = null
                            },
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            } else {
                Column {
                    VaultField(
                        value = unlockPath,
                        onValueChange = { unlockPath = it },
                        label = stringResource(Res.string.vault_backup_path),
                        description = "Backup file path",
                        hint = stringResource(Res.string.vault_backup_hint),
                    )
                    VaultField(
                        value = unlockPassphrase,
                        onValueChange = { unlockPassphrase = it },
                        label = stringResource(Res.string.vault_passphrase),
                        description = "Backup passphrase",
                        password = true,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    PrismButton(
                        label = stringResource(Res.string.vault_unlock),
                        onClick = { onUnlock(unlockPath, unlockPassphrase) },
                        enabled = unlockPath.isNotBlank() && unlockPassphrase.isNotBlank(),
                        modifier = Modifier.padding(top = 16.dp),
                    )
                    PrismButton(
                        label = stringResource(Res.string.vault_create),
                        onClick = { creating = true },
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }

            VaultState.Error -> Column {
                Text(stringResource(Res.string.vault_error), style = PrismTypography.body, color = PrismPalette.Ink50)
                PrismButton(
                    label = stringResource(Res.string.vault_choose_another),
                    onClick = onLock,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }

            is VaultState.Created -> Column {
                SectionLabel(stringResource(Res.string.vault_created))
                Text(state.safe, style = PrismTypography.body, color = PrismPalette.Ink100, modifier = Modifier.padding(top = 6.dp))
                SectionLabel(stringResource(Res.string.vault_owner), modifier = Modifier.padding(top = 18.dp))
                Text(state.owner, style = PrismTypography.meta, color = PrismPalette.Ink62, modifier = Modifier.padding(top = 6.dp))
                SectionLabel(stringResource(Res.string.vault_backup_saved), modifier = Modifier.padding(top = 18.dp))
                Text(state.backupPath, style = PrismTypography.meta, color = PrismPalette.Ink62, modifier = Modifier.padding(top = 6.dp))
                SectionLabel(stringResource(Res.string.vault_confirm), modifier = Modifier.padding(top = 20.dp))
                VaultField(
                    value = reentry,
                    onValueChange = { reentry = it },
                    label = stringResource(Res.string.vault_passphrase),
                    description = "Confirm backup passphrase",
                    password = true,
                    modifier = Modifier.padding(top = 10.dp),
                )
                PrismButton(
                    label = stringResource(Res.string.vault_confirm_button),
                    onClick = { onConfirm(reentry) },
                    enabled = reentry.isNotBlank(),
                    modifier = Modifier.padding(top = 16.dp),
                )
            }

            is VaultState.Unlocked -> Column {
                SectionLabel(stringResource(Res.string.vault_safe))
                Text(state.safe, style = PrismTypography.body, color = PrismPalette.Ink100, modifier = Modifier.padding(top = 6.dp))
                SectionLabel(stringResource(Res.string.vault_owner), modifier = Modifier.padding(top = 18.dp))
                Text(state.owner, style = PrismTypography.meta, color = PrismPalette.Ink62, modifier = Modifier.padding(top = 6.dp))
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
                SectionLabel(stringResource(Res.string.vault_history), modifier = Modifier.padding(top = 18.dp))
                when {
                    !historyEnabled -> Text(
                        text = stringResource(Res.string.vault_history_unconfigured),
                        style = PrismTypography.meta,
                        color = PrismPalette.Ink50,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    history.isEmpty() -> Text(
                        text = stringResource(Res.string.vault_history_empty),
                        style = PrismTypography.meta,
                        color = PrismPalette.Ink50,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    else -> history.takeLast(10).reversed().forEach { event ->
                        VaultEventRow(event, tokens)
                    }
                }
                if (state.proofsRemaining == 0) {
                    VaultRecharge(onRecharge = onRecharge)
                } else {
                    VaultActions(
                        tokens = tokens,
                        tx = tx,
                        onDeposit = onDeposit,
                        onTransfer = onTransfer,
                        onWithdraw = onWithdraw,
                    )
                }
                Text(
                    text = stringResource(Res.string.vault_testnet),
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

private enum class VaultAction { DEPOSIT, TRANSFER, WITHDRAW }

@Composable
private fun VaultActions(
    tokens: List<VaultToken>,
    tx: VaultTx,
    onDeposit: (String, BigInteger) -> Unit,
    onTransfer: (String, String, BigInteger) -> Unit,
    onWithdraw: (String, BigInteger) -> Unit,
) {
    var action by remember { mutableStateOf(VaultAction.DEPOSIT) }
    var tokenAddress by remember { mutableStateOf(tokens.firstOrNull()?.address.orEmpty()) }
    var amount by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val token = tokens.find { it.address == tokenAddress }
    val invalidAmount = stringResource(Res.string.vault_invalid_amount)
    val invalidRecipient = stringResource(Res.string.vault_invalid_recipient)

    Column(modifier = Modifier.padding(top = 22.dp)) {
        SectionLabel(stringResource(Res.string.vault_actions))
        Row(modifier = Modifier.padding(top = 10.dp)) {
            PrismButton(
                label = stringResource(Res.string.vault_deposit),
                onClick = { action = VaultAction.DEPOSIT; localError = null },
            )
            PrismButton(
                label = stringResource(Res.string.vault_transfer),
                onClick = { action = VaultAction.TRANSFER; localError = null },
                modifier = Modifier.padding(start = 8.dp),
            )
            PrismButton(
                label = stringResource(Res.string.vault_withdraw),
                onClick = { action = VaultAction.WITHDRAW; localError = null },
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        if (tokens.isEmpty()) {
            Text(
                text = stringResource(Res.string.vault_no_tokens),
                style = PrismTypography.meta,
                color = PrismPalette.Ink50,
                modifier = Modifier.padding(top = 10.dp),
            )
        } else {
            if (tokens.size > 1) {
                Row(modifier = Modifier.padding(top = 10.dp)) {
                    tokens.forEachIndexed { index, item ->
                        PrismButton(
                            label = item.symbol,
                            onClick = { tokenAddress = item.address },
                            modifier = if (index == 0) Modifier else Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
            VaultField(
                value = amount,
                onValueChange = { amount = it },
                label = stringResource(Res.string.vault_amount),
                description = "Amount",
                modifier = Modifier.padding(top = 10.dp),
            )
            if (action == VaultAction.TRANSFER) {
                VaultField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = stringResource(Res.string.vault_recipient),
                    description = "Recipient",
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
            localError?.let {
                Text(it, style = PrismTypography.meta, color = PrismPalette.Frame, modifier = Modifier.padding(top = 8.dp))
            }
            PrismButton(
                label = stringResource(Res.string.vault_submit),
                onClick = {
                    val selected = token
                    val value = amount.toBigDecimalOrNull()?.movePointRight(selected?.decimals ?: 0)?.toBigInteger()
                    localError = when {
                        selected == null || value == null || value <= BigInteger.ZERO -> invalidAmount
                        action == VaultAction.TRANSFER && !recipient.matches(Regex("^0x[0-9a-fA-F]{40}$")) -> invalidRecipient
                        else -> null
                    }
                    if (localError == null && selected != null && value != null) {
                        when (action) {
                            VaultAction.DEPOSIT -> onDeposit(selected.address, value)
                            VaultAction.TRANSFER -> onTransfer(selected.address, recipient, value)
                            VaultAction.WITHDRAW -> onWithdraw(selected.address, value)
                        }
                    }
                },
                enabled = token != null && amount.isNotBlank(),
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        if (tx.phase != VaultPhase.IDLE) {
            Text(
                text = stringResource(Res.string.vault_tx, tx.phase.name),
                style = PrismTypography.meta,
                color = if (tx.phase == VaultPhase.ERROR) PrismPalette.Frame else PrismPalette.Ink62,
                modifier = Modifier.padding(top = 14.dp),
            )
            tx.hash?.let {
                Text(
                    text = "${it.take(10)}…${it.takeLast(8)}",
                    style = PrismTypography.meta,
                    color = PrismPalette.Ink50,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            tx.error?.let {
                Text(
                    text = it,
                    style = PrismTypography.meta,
                    color = PrismPalette.Frame,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            tx.waitingSeconds?.let {
                Text(
                    text = stringResource(Res.string.vault_waiting, it),
                    style = PrismTypography.meta,
                    color = PrismPalette.Ink50,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun VaultEventRow(event: VaultEvent, tokens: List<VaultToken>) {
    val label = stringResource(
        when (event.kind) {
            VaultEventKind.DEPOSIT -> Res.string.vault_event_deposit
            VaultEventKind.WITHDRAW -> Res.string.vault_event_withdraw
            VaultEventKind.TRANSFER -> Res.string.vault_event_transfer
            VaultEventKind.RECHARGE -> Res.string.vault_event_recharge
            VaultEventKind.RECEIPT_TOKEN -> Res.string.vault_event_receipt_token
            VaultEventKind.AIR_FUNDED -> Res.string.vault_event_air_funded
            VaultEventKind.AIR_RECLAIMED -> Res.string.vault_event_air_reclaimed
            VaultEventKind.EMERGENCY_EXIT -> Res.string.vault_event_emergency
            VaultEventKind.VOUCHER_CLAIMED -> Res.string.vault_event_voucher
        },
    )
    val token = tokens.find { it.address.equals(event.token, ignoreCase = true) }
    val amount = event.amount?.let { value ->
        val decimals = token?.decimals ?: 0
        BigDecimal(value).movePointLeft(decimals).stripTrailingZeros().toPlainString() +
            (token?.symbol?.let { " $it" }.orEmpty())
    }
    Column(modifier = Modifier.padding(top = 10.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(label, style = PrismTypography.meta, color = PrismPalette.Ink62)
            amount?.let {
                Text(it, style = PrismTypography.meta, color = PrismPalette.Ink100, modifier = Modifier.padding(start = 12.dp))
            }
        }
        Text(
            text = stringResource(Res.string.vault_event_block, event.blockNumber.toString()) +
                " · " + event.transactionHash.take(10) + "…",
            style = PrismTypography.meta,
            color = PrismPalette.Ink50,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun VaultRecharge(onRecharge: (path: String, passphrase: String) -> Unit) {
    var path by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val shortError = stringResource(Res.string.vault_passphrase_short)
    val mismatchError = stringResource(Res.string.vault_passphrase_mismatch)
    val pathError = stringResource(Res.string.vault_error)

    Column(modifier = Modifier.padding(top = 22.dp)) {
        SectionLabel(stringResource(Res.string.vault_recharge_title))
        Text(
            text = stringResource(Res.string.vault_recharge_needed),
            style = PrismTypography.meta,
            color = PrismPalette.Ink50,
            modifier = Modifier.padding(top = 8.dp),
        )
        VaultField(
            value = path,
            onValueChange = { path = it },
            label = stringResource(Res.string.vault_backup_path),
            description = "Recharge backup path",
            hint = stringResource(Res.string.vault_recharge_hint),
            modifier = Modifier.padding(top = 14.dp),
        )
        VaultField(
            value = passphrase,
            onValueChange = { passphrase = it },
            label = stringResource(Res.string.vault_passphrase),
            description = "Recharge passphrase",
            password = true,
            modifier = Modifier.padding(top = 12.dp),
        )
        VaultField(
            value = confirm,
            onValueChange = { confirm = it },
            label = stringResource(Res.string.vault_confirm_passphrase),
            description = "Confirm recharge passphrase",
            password = true,
            modifier = Modifier.padding(top = 12.dp),
        )
        localError?.let {
            Text(it, style = PrismTypography.meta, color = PrismPalette.Frame, modifier = Modifier.padding(top = 8.dp))
        }
        PrismButton(
            label = stringResource(Res.string.vault_recharge_button),
            onClick = {
                val validation = when {
                    passphrase.length < 12 -> shortError
                    passphrase != confirm -> mismatchError
                    path.isBlank() -> pathError
                    else -> null
                }
                localError = validation
                if (validation == null) onRecharge(path, passphrase)
            },
            enabled = path.isNotBlank() && passphrase.isNotBlank() && confirm.isNotBlank(),
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun VaultField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    description: String,
    modifier: Modifier = Modifier,
    password: Boolean = false,
    hint: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = description },
        label = { Text(label, style = PrismTypography.meta) },
        placeholder = hint?.let { hintText -> { Text(hintText, style = PrismTypography.meta) } },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        textStyle = PrismTypography.meta,
        shape = RoundedCornerShape(PrismShape.Corner),
        colors = vaultFieldColors(),
    )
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
