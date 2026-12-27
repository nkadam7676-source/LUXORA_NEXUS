package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.LedgerReconciliation
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionStatus
import com.example.data.local.TransactionType
import com.example.data.security.SecurityUtils
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassOutlineButton
import com.example.ui.components.GlowButton
import com.example.ui.components.LuxoraTextField
import com.example.ui.components.SandboxBadge
import com.example.ui.components.StatusPill
import com.example.ui.localization.LuxoraStrings
import com.example.ui.theme.LuxoraCyan
import com.example.ui.theme.LuxoraMidnight
import com.example.ui.theme.LuxoraTextSecondary
import com.example.ui.theme.LuxoraViolet
import com.example.ui.theme.LuxoraWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.viewmodel.SelectedTransactionDetail

enum class LedgerFilter { ALL, DEPOSIT, WITHDRAWAL, REWARD, PENDING }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    transactions: List<TransactionEntity>,
    reconciliation: LedgerReconciliation?,
    selectedDetail: SelectedTransactionDetail?,
    strings: LuxoraStrings,
    onOpenDeposit: () -> Unit,
    onOpenWithdraw: () -> Unit,
    onReconcile: () -> Unit,
    onSelectTransaction: (TransactionEntity) -> Unit,
    onDismissDetail: () -> Unit
) {
    var filter by rememberSaveable { mutableStateOf(LedgerFilter.ALL) }

    val filtered = remember(transactions, filter) {
        when (filter) {
            LedgerFilter.ALL -> transactions
            LedgerFilter.DEPOSIT -> transactions.filter { it.type == TransactionType.DEPOSIT }
            LedgerFilter.WITHDRAWAL -> transactions.filter { it.type == TransactionType.WITHDRAWAL }
            LedgerFilter.REWARD -> transactions.filter {
                it.type == TransactionType.REWARD || it.type == TransactionType.REFERRAL_BONUS
            }
            LedgerFilter.PENDING -> transactions.filter {
                it.status == TransactionStatus.PENDING || it.status == TransactionStatus.PROCESSING
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.ledgerTitle, style = MaterialTheme.typography.headlineMedium, color = LuxoraWhite)
                        Text(strings.ledgerSubtitle, style = MaterialTheme.typography.bodyMedium, color = LuxoraTextSecondary)
                    }
                    SandboxBadge(text = strings.sandboxBadge)
                }
            }

            // Double-entry reconciliation integrity strip
            item {
                val balanced = reconciliation?.isBalanced ?: true
                GlassCard(
                    highlightBorder = balanced,
                    padding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (balanced) Icons.Rounded.VerifiedUser else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (balanced) StatusSuccess else StatusError,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (balanced) strings.ledgerBalanced else strings.ledgerVariance,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (balanced) StatusSuccess else StatusError
                                )
                                if (reconciliation != null) {
                                    Text(
                                        text = "DR ${SecurityUtils.formatInr(reconciliation.totalDebitsPaise)} • CR ${SecurityUtils.formatInr(reconciliation.totalCreditsPaise)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LuxoraTextSecondary
                                    )
                                }
                            }
                        }
                        TextButton(
                            onClick = onReconcile,
                            modifier = Modifier.testTag("reconcile_ledger_btn")
                        ) {
                            Text(strings.reconcileBtn, color = LuxoraCyan)
                        }
                    }
                }
            }

            // Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlowButton(
                        text = strings.actionDeposit,
                        icon = Icons.Rounded.Add,
                        onClick = onOpenDeposit,
                        modifier = Modifier.weight(1f),
                        testTag = "ledger_deposit_btn"
                    )
                    GlassOutlineButton(
                        text = strings.actionWithdraw,
                        icon = Icons.Rounded.ArrowUpward,
                        onClick = onOpenWithdraw,
                        modifier = Modifier.weight(1f),
                        testTag = "ledger_withdraw_btn"
                    )
                }
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        LedgerFilter.ALL to strings.filterAll,
                        LedgerFilter.DEPOSIT to strings.filterDeposits,
                        LedgerFilter.WITHDRAWAL to strings.filterWithdrawals,
                        LedgerFilter.REWARD to strings.filterRewards,
                        LedgerFilter.PENDING to strings.filterPending
                    ).forEach { (item, label) ->
                        FilterChip(
                            selected = filter == item,
                            onClick = { filter = item },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LuxoraCyan.copy(alpha = 0.22f),
                                selectedLabelColor = LuxoraCyan,
                                labelColor = LuxoraTextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = filter == item,
                                borderColor = Color.White.copy(alpha = 0.16f),
                                selectedBorderColor = LuxoraCyan
                            ),
                            modifier = Modifier.testTag("ledger_filter_${item.name.lowercase()}")
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = LuxoraTextSecondary, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(strings.noTransactionsTitle, style = MaterialTheme.typography.titleMedium, color = LuxoraWhite)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(strings.noTransactionsTip, style = MaterialTheme.typography.bodyMedium, color = LuxoraTextSecondary)
                        }
                    }
                }
            } else {
                items(filtered, key = { it.transactionId }) { tx ->
                    TransactionRowCard(tx = tx, onClick = { onSelectTransaction(tx) })
                }
            }
        }
    }

    // Transaction Double-Entry Receipt Sheet
    if (selectedDetail != null) {
        val tx = selectedDetail.transaction
        ModalBottomSheet(
            onDismissRequest = onDismissDetail,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = LuxoraMidnight,
            contentColor = LuxoraWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.txnDetailTitle, style = MaterialTheme.typography.titleLarge, color = LuxoraWhite)
                    StatusPill(status = tx.status)
                }
                Text(
                    text = SecurityUtils.formatInr(tx.amountPaise),
                    style = MaterialTheme.typography.displaySmall,
                    color = LuxoraCyan
                )
                DetailRow(strings.transactionIdLabel, tx.transactionId)
                DetailRow(strings.idempotencyKeyLabel, tx.idempotencyKey)
                DetailRow(strings.referenceLabel, tx.referenceCode)
                DetailRow(strings.paymentRailLabel, tx.paymentRail)
                DetailRow("Timestamp", SecurityUtils.formatTimestamp(tx.createdAtMs))

                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Balance, contentDescription = null, tint = LuxoraViolet, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.doubleEntryLegsTitle, style = MaterialTheme.typography.titleMedium, color = LuxoraWhite)
                }

                selectedDetail.entries.forEach { leg ->
                    val isDr = leg.direction == "DEBIT"
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDr) StatusErrorBg.copy(alpha = 0.25f) else StatusSuccessBg.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, (if (isDr) StatusError else StatusSuccess).copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isDr) strings.debitLabel else strings.creditLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDr) StatusError else StatusSuccess
                                )
                                Text(
                                    text = leg.accountCode,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LuxoraWhite
                                )
                            }
                            Text(
                                text = SecurityUtils.formatInr(leg.amountPaise),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = LuxoraWhite
                            )
                        }
                    }
                }

                GlassOutlineButton(
                    text = strings.close,
                    onClick = onDismissDetail,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandboxTransactionSheet(
    isDeposit: Boolean,
    availableBalancePaise: Long,
    strings: LuxoraStrings,
    onDismiss: () -> Unit,
    onSubmit: (amount: String, rail: String, idempotencyKey: String, note: String, onError: (String) -> Unit) -> Unit
) {
    var amount by rememberSaveable { mutableStateOf(if (isDeposit) "1000" else "250") }
    var note by rememberSaveable { mutableStateOf("") }
    var selectedRail by rememberSaveable {
        mutableStateOf(if (isDeposit) "SANDBOX_UPI_TEST" else "SANDBOX_IMPS_TEST")
    }
    val idempKey = remember { SecurityUtils.generateIdempotencyKey(if (isDeposit) "DEP" else "WDR") }
    var errText by rememberSaveable { mutableStateOf<String?>(null) }
    val rails = if (isDeposit) {
        listOf("SANDBOX_UPI_TEST", "SANDBOX_NEFT_TEST", "SANDBOX_CARD_TEST")
    } else {
        listOf("SANDBOX_IMPS_TEST", "SANDBOX_BANK_TEST")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LuxoraMidnight,
        contentColor = LuxoraWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isDeposit) strings.testDepositTitle else strings.testWithdrawTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = LuxoraWhite
                )
                SandboxBadge(text = "TEST")
            }

            if (!isDeposit) {
                Text(
                    text = "Available: ${SecurityUtils.formatInr(availableBalancePaise)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = LuxoraCyan
                )
            }

            LuxoraTextField(
                value = amount,
                onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' }; errText = null },
                label = strings.amountInrLabel,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                testTag = "sandbox_amount_input"
            )

            // Quick amount preset pills
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("500", "1000", "2500", "5000").forEach { preset ->
                    Surface(
                        onClick = { amount = preset; errText = null },
                        shape = CircleShape,
                        color = if (amount == preset) LuxoraCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, if (amount == preset) LuxoraCyan else Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text("₹$preset", style = MaterialTheme.typography.labelMedium, color = LuxoraWhite)
                        }
                    }
                }
            }

            Text(strings.paymentRailLabel, style = MaterialTheme.typography.labelMedium, color = LuxoraTextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rails.forEach { rail ->
                    FilterChip(
                        selected = selectedRail == rail,
                        onClick = { selectedRail = rail },
                        label = { Text(rail) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LuxoraViolet.copy(alpha = 0.25f),
                            selectedLabelColor = LuxoraWhite
                        )
                    )
                }
            }

            LuxoraTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note (Optional)",
                testTag = "sandbox_note_input"
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = 0.05f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(strings.idempotencyKeyLabel, style = MaterialTheme.typography.labelSmall, color = LuxoraTextSecondary)
                    Text(idempKey, style = MaterialTheme.typography.labelMedium, color = LuxoraCyan)
                }
            }

            if (!errText.isNullOrBlank()) {
                Text(errText!!, style = MaterialTheme.typography.bodyMedium, color = StatusError)
            }

            GlowButton(
                text = if (isDeposit) strings.submitDepositBtn else strings.submitWithdrawBtn,
                icon = Icons.Rounded.CheckCircle,
                onClick = {
                    onSubmit(amount, selectedRail, idempKey, note) { errKey ->
                        errText = when (errKey) {
                            "INVALID_AMOUNT" -> strings.invalidAmountErr
                            "INSUFFICIENT_BALANCE" -> strings.insufficientBalanceErr
                            "DUPLICATE_PREVENTED" -> "Duplicate transaction prevented by idempotency key."
                            else -> "Transaction could not be recorded."
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "sandbox_submit_btn"
            )
            GlassOutlineButton(
                text = strings.cancel,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = LuxoraTextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = LuxoraWhite)
    }
}
