package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.local.UserEntity
import com.example.data.repository.TopTenRow
import com.example.data.security.SecurityUtils
import com.example.ui.components.GlassCard
import com.example.ui.components.LuxoraAreaChart
import com.example.ui.components.SandboxBadge
import com.example.ui.components.StatusPill
import com.example.ui.localization.LuxoraStrings
import com.example.ui.theme.GlassBorderGlow
import com.example.ui.theme.LuxoraCyan
import com.example.ui.theme.LuxoraElectricBlue
import com.example.ui.theme.LuxoraMidnight
import com.example.ui.theme.LuxoraObsidian
import com.example.ui.theme.LuxoraTextSecondary
import com.example.ui.theme.LuxoraViolet
import com.example.ui.theme.LuxoraWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@Composable
fun DashboardScreen(
    user: UserEntity,
    transactions: List<TransactionEntity>,
    leaderboard: List<TopTenRow>,
    leaderboardSource: String,
    leaderboardUpdatedAtMs: Long,
    isRefreshingLeaderboard: Boolean,
    unreadNotifications: Int,
    strings: LuxoraStrings,
    onOpenNotifications: () -> Unit,
    onRefreshLeaderboard: () -> Unit,
    onVerifyEmailSandbox: () -> Unit,
    onQuickDeposit: () -> Unit,
    onQuickWithdraw: () -> Unit,
    onNavigateRewards: () -> Unit,
    onNavigateLedger: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit
) {
    val context = LocalContext.current
    val animatedBalancePaise by animateIntAsState(
        targetValue = user.balancePaise.toInt(),
        animationSpec = tween(durationMillis = 550),
        label = "balance_anim"
    )
    val animatedRewardPaise by animateIntAsState(
        targetValue = user.rewardBalancePaise.toInt(),
        animationSpec = tween(durationMillis = 550),
        label = "reward_anim"
    )

    val chartPoints = remember(transactions) {
        if (transactions.isEmpty()) listOf(0f, 150f, 200f, 250f)
        else {
            var running = 0L
            val series = mutableListOf(0f)
            transactions.sortedBy { it.createdAtMs }.forEach { tx ->
                when (tx.type) {
                    TransactionType.DEPOSIT, TransactionType.REWARD, TransactionType.REFERRAL_BONUS ->
                        running += tx.amountPaise
                    TransactionType.WITHDRAWAL ->
                        running = (running - tx.amountPaise).coerceAtLeast(0L)
                }
                series.add(running / 100f)
            }
            series.takeLast(8)
        }
    }

    val auraPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_card_aura_1798340734855)
    } else null

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Greeting & Notifications Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.greetingWelcome,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LuxoraTextSecondary
                        )
                        Text(
                            text = user.fullName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = LuxoraWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("dashboard_notifications_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = LuxoraMidnight.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, GlassBorderGlow.copy(alpha = 0.45f)),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = strings.notificationsTitle,
                                        tint = LuxoraWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        if (unreadNotifications > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(LuxoraCyan),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = unreadNotifications.coerceAtMost(9).toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LuxoraObsidian
                                )
                            }
                        }
                    }
                }
            }

            // Hero Balance Card with Generated Aura Texture
            item {
                val shape = RoundedCornerShape(24.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .border(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                listOf(LuxoraCyan.copy(alpha = 0.7f), LuxoraElectricBlue.copy(alpha = 0.4f), LuxoraViolet.copy(alpha = 0.65f))
                            ),
                            shape = shape
                        )
                ) {
                    AsyncImage(
                        model = R.drawable.img_card_aura_1798340734855,
                        contentDescription = null,
                        placeholder = auraPreview,
                        error = auraPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(LuxoraObsidian.copy(alpha = 0.72f), LuxoraObsidian.copy(alpha = 0.25f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SandboxBadge(text = strings.sandboxBadge)
                            StatusPill(status = user.accountStatus)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = strings.sandboxBalanceTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LuxoraTextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = SecurityUtils.formatInr(animatedBalancePaise.toLong()),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = LuxoraWhite
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.1f))
                                    .clickable {
                                        copyToClipboard(context, "Luxora UID", user.uid, strings.copiedToast)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("copy_uid_chip")
                            ) {
                                Text(
                                    text = "${strings.uniqueUidLabel}: ${user.uid}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = LuxoraCyan
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = strings.copiedToast,
                                    tint = LuxoraCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = strings.availableRewardsLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LuxoraTextSecondary
                                )
                                Text(
                                    text = SecurityUtils.formatInr(animatedRewardPaise.toLong()),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = LuxoraCyan
                                )
                            }
                        }
                    }
                }
            }

            // Email Verification Pending Banner
            if (!user.emailVerified) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StatusWarningBg,
                        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MarkEmailRead,
                                contentDescription = null,
                                tint = StatusWarning,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.verifyEmailPending,
                                style = MaterialTheme.typography.bodyMedium,
                                color = LuxoraWhite,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onVerifyEmailSandbox,
                                modifier = Modifier.testTag("verify_email_sandbox_btn")
                            ) {
                                Text(
                                    text = strings.markVerifiedDev,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = StatusWarning
                                )
                            }
                        }
                    }
                }
            }

            // Quick Actions Grid
            item {
                Text(
                    text = strings.quickActions,
                    style = MaterialTheme.typography.titleMedium,
                    color = LuxoraWhite,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = strings.actionDeposit,
                        icon = Icons.Rounded.Add,
                        accent = LuxoraCyan,
                        onClick = onQuickDeposit,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_deposit_btn"
                    )
                    QuickActionTile(
                        label = strings.actionWithdraw,
                        icon = Icons.Rounded.ArrowUpward,
                        accent = LuxoraViolet,
                        onClick = onQuickWithdraw,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_withdraw_btn"
                    )
                    QuickActionTile(
                        label = strings.actionRewards,
                        icon = Icons.Rounded.CardGiftcard,
                        accent = StatusSuccess,
                        onClick = onNavigateRewards,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_rewards_btn"
                    )
                    QuickActionTile(
                        label = strings.actionRefer,
                        icon = Icons.Rounded.GroupAdd,
                        accent = LuxoraElectricBlue,
                        onClick = onNavigateRewards,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_refer_btn"
                    )
                }
            }

            // Balance Activity Area Chart
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.activityOverview,
                            style = MaterialTheme.typography.titleMedium,
                            color = LuxoraWhite
                        )
                        Text(
                            text = "${transactions.size} TXN",
                            style = MaterialTheme.typography.labelMedium,
                            color = LuxoraCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LuxoraAreaChart(points = chartPoints)
                }
            }

            // Live Hourly Top 10 Leaderboard (Sandbox)
            item {
                TopTenLeaderboardCard(
                    entries = leaderboard,
                    sourceLabel = leaderboardSource,
                    updatedAtMs = leaderboardUpdatedAtMs,
                    isRefreshing = isRefreshingLeaderboard,
                    onRefresh = onRefreshLeaderboard
                )
            }

            // Recent Transactions Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.recentTransactions,
                        style = MaterialTheme.typography.titleMedium,
                        color = LuxoraWhite
                    )
                    TextButton(
                        onClick = onNavigateLedger,
                        modifier = Modifier.testTag("dashboard_view_all_tx_btn")
                    ) {
                        Text(strings.viewAll, color = LuxoraCyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = LuxoraCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (transactions.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = LuxoraTextSecondary,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(strings.noTransactionsTitle, style = MaterialTheme.typography.titleMedium, color = LuxoraWhite)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(strings.noTransactionsTip, style = MaterialTheme.typography.bodyMedium, color = LuxoraTextSecondary)
                        }
                    }
                }
            } else {
                items(transactions.take(5), key = { it.transactionId }) { tx ->
                    TransactionRowCard(tx = tx, onClick = { onTransactionClick(tx) })
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    GlassCard(
        cornerRadius = 16.dp,
        padding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = LuxoraWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TransactionRowCard(
    tx: TransactionEntity,
    onClick: () -> Unit
) {
    val isCredit = tx.type != TransactionType.WITHDRAWAL
    val accent = when (tx.type) {
        TransactionType.DEPOSIT -> StatusSuccess
        TransactionType.WITHDRAWAL -> StatusError
        TransactionType.REWARD, TransactionType.REFERRAL_BONUS -> LuxoraCyan
        else -> LuxoraElectricBlue
    }
    val icon = when (tx.type) {
        TransactionType.DEPOSIT -> Icons.Rounded.ArrowDownward
        TransactionType.WITHDRAWAL -> Icons.Rounded.ArrowUpward
        TransactionType.REWARD, TransactionType.REFERRAL_BONUS -> Icons.Rounded.CardGiftcard
        else -> Icons.Rounded.AccountBalanceWallet
    }

    GlassCard(
        cornerRadius = 16.dp,
        padding = PaddingValues(14.dp),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tx_row_${tx.transactionId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.15f))
                    .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = tx.type, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.description,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = LuxoraWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${tx.paymentRail} • ${SecurityUtils.formatShortDate(tx.createdAtMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = LuxoraTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isCredit) "+" else "-"}${SecurityUtils.formatInr(tx.amountPaise)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = if (isCredit) StatusSuccess else LuxoraWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                StatusPill(status = tx.status)
            }
        }
    }
}

fun copyToClipboard(context: Context, label: String, text: String, toastMessage: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

@Composable
private fun TopTenLeaderboardCard(
    entries: List<TopTenRow>,
    sourceLabel: String,
    updatedAtMs: Long,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    GlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth().testTag("top10_leaderboard_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(StatusWarning.copy(alpha = 0.18f))
                        .border(1.dp, StatusWarning.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Top 10 Leaderboard", style = MaterialTheme.typography.titleMedium, color = LuxoraWhite)
                    Text(
                        text = "Auto-updates every 1 hr • $sourceLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = LuxoraCyan
                    )
                }
            }
            IconButton(onClick = onRefresh, enabled = !isRefreshing, modifier = Modifier.testTag("leaderboard_refresh_btn")) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh leaderboard", tint = LuxoraCyan)
            }
        }
        if (updatedAtMs > 0L) {
            Text(
                text = "Last updated: ${SecurityUtils.formatTimestamp(updatedAtMs)} (Test INR)",
                style = MaterialTheme.typography.labelSmall,
                color = LuxoraTextSecondary,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (entries.isEmpty()) {
            Text(
                text = "No ranked entries yet. Register or connect Render PostgreSQL to populate live Top 10 totals.",
                style = MaterialTheme.typography.bodyMedium,
                color = LuxoraTextSecondary
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.take(10).forEach { row ->
                    val medalColor = when (row.rank) {
                        1 -> Color(0xFFFFD54F)
                        2 -> Color(0xFFCBD5E1)
                        3 -> Color(0xFFFB923C)
                        else -> LuxoraCyan
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, if (row.rank <= 3) medalColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(medalColor.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "#${row.rank}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = medalColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = row.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LuxoraWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "UID ${row.uidMasked}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LuxoraTextSecondary
                                    )
                                }
                            }
                            Text(
                                text = SecurityUtils.formatInr(row.totalPaise),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                                color = StatusSuccess
                            )
                        }
                    }
                }
            }
        }
    }
}

