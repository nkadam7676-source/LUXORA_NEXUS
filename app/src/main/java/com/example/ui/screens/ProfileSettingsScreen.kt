package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AuditLogEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.UserEntity
import com.example.data.repository.HealthCheckResult
import com.example.data.security.SecurityUtils
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassOutlineButton
import com.example.ui.components.GlowButton
import com.example.ui.components.LuxoraTextField
import com.example.ui.components.StatusPill
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LuxoraStrings
import com.example.ui.theme.LuxoraCyan
import com.example.ui.theme.LuxoraElectricBlue
import com.example.ui.theme.LuxoraMidnight
import com.example.ui.theme.LuxoraTextSecondary
import com.example.ui.theme.LuxoraViolet
import com.example.ui.theme.LuxoraWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    user: UserEntity,
    language: AppLanguage,
    backendBaseUrl: String,
    healthCheck: HealthCheckResult?,
    isCheckingHealth: Boolean,
    notifications: List<NotificationEntity>,
    supportTickets: List<SupportTicketEntity>,
    auditLogs: List<AuditLogEntity>,
    strings: LuxoraStrings,
    onLanguageChange: (AppLanguage) -> Unit,
    onSaveBackendUrl: (String) -> Unit,
    onTestHealth: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onSubmitTicket: (String, String) -> Unit,
    onSignOut: () -> Unit
) {
    var urlInput by rememberSaveable(backendBaseUrl) { mutableStateOf(backendBaseUrl) }
    var showSupportSheet by rememberSaveable { mutableStateOf(false) }
    var showAuditSheet by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(strings.profileTitle, style = MaterialTheme.typography.headlineMedium, color = LuxoraWhite)
            }

            // Profile Identity Card
            item {
                GlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(LuxoraElectricBlue, LuxoraCyan, LuxoraViolet)))
                                .border(2.dp, LuxoraWhite.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = user.fullName.trim().take(2).uppercase(),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = LuxoraMidnight
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.fullName, style = MaterialTheme.typography.titleLarge, color = LuxoraWhite)
                            Text(user.email, style = MaterialTheme.typography.bodyMedium, color = LuxoraTextSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(status = user.accountStatus)
                                Text(
                                    text = "UID ${user.uid}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LuxoraCyan
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${strings.memberSinceLabel}: ${SecurityUtils.formatShortDate(user.createdAtMs)} • Role: ${user.role}",
                        style = MaterialTheme.typography.labelMedium,
                        color = LuxoraTextSecondary
                    )
                }
            }

            // Language Selector (EN / HI / BN)
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = LuxoraCyan, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = LuxoraWhite)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = lang == language
                            Surface(
                                onClick = { onLanguageChange(lang) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) LuxoraCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, if (selected) LuxoraCyan else Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_lang_${lang.code}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = lang.nativeName,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) LuxoraCyan else LuxoraWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Centralized Backend & Render Health Monitor
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudQueue, contentDescription = null, tint = LuxoraViolet, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.backendConnectionTitle, style = MaterialTheme.typography.titleMedium, color = LuxoraWhite)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${strings.modeLabel}: ${strings.localSandboxMode}",
                        style = MaterialTheme.typography.labelMedium,
                        color = LuxoraCyan
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LuxoraTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = strings.backendUrlLabel,
                        testTag = "backend_url_input"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassOutlineButton(
                            text = strings.saveUrlBtn,
                            onClick = { onSaveBackendUrl(urlInput) },
                            modifier = Modifier.weight(1f),
                            testTag = "save_backend_url_btn"
                        )
                        GlowButton(
                            text = strings.testHealthBtn,
                            onClick = { onTestHealth(urlInput) },
                            enabled = !isCheckingHealth,
                            modifier = Modifier.weight(1f),
                            testTag = "test_health_btn"
                        )
                    }
                    if (isCheckingHealth) {
                        Row(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(color = LuxoraCyan, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking GET /health ...", style = MaterialTheme.typography.bodyMedium, color = LuxoraTextSecondary)
                        }
                    } else if (healthCheck != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (healthCheck.reachable) StatusSuccessBg else StatusErrorBg,
                            border = BorderStroke(
                                1.dp,
                                (if (healthCheck.reachable) StatusSuccess else StatusError).copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (healthCheck.reachable) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = if (healthCheck.reachable) StatusSuccess else StatusError,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = healthCheck.detail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (healthCheck.reachable) StatusSuccess else StatusError
                                )
                            }
                        }
                    }
                }
            }

            // Utilities Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsMenuRow(
                        icon = Icons.Rounded.Notifications,
                        title = strings.notificationsTitle,
                        subtitle = "${notifications.count { !it.isRead }} unread",
                        onClick = onOpenNotifications,
                        testTag = "settings_notifications_row"
                    )
                    SettingsMenuRow(
                        icon = Icons.Rounded.SupportAgent,
                        title = strings.supportTitle,
                        subtitle = "${supportTickets.size} logged tickets",
                        onClick = { showSupportSheet = true },
                        testTag = "settings_support_row"
                    )
                    SettingsMenuRow(
                        icon = Icons.Rounded.Security,
                        title = strings.securityInfoTitle,
                        subtitle = "Zero-OTP • Double-Entry Audit (${auditLogs.size})",
                        onClick = { showAuditSheet = true },
                        testTag = "settings_security_row"
                    )
                }
            }

            item {
                Surface(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(16.dp),
                    color = StatusErrorBg,
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = StatusError, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.signOut, style = MaterialTheme.typography.labelLarge, color = StatusError)
                    }
                }
            }
        }
    }

    if (showSupportSheet) {
        var subject by rememberSaveable { mutableStateOf("") }
        var message by rememberSaveable { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { showSupportSheet = false },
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
                Text(strings.supportTitle, style = MaterialTheme.typography.titleLarge, color = LuxoraWhite)
                LuxoraTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = strings.supportSubject,
                    testTag = "support_subject_input"
                )
                LuxoraTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = strings.supportMessage,
                    singleLine = false,
                    testTag = "support_message_input"
                )
                GlowButton(
                    text = strings.submitTicketBtn,
                    icon = Icons.Rounded.CheckCircle,
                    enabled = subject.isNotBlank() && message.isNotBlank(),
                    onClick = {
                        onSubmitTicket(subject, message)
                        showSupportSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "support_submit_btn"
                )
            }
        }
    }

    if (showAuditSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAuditSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = LuxoraMidnight,
            contentColor = LuxoraWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.securityInfoTitle, style = MaterialTheme.typography.titleLarge, color = LuxoraWhite)
                Text(
                    text = strings.sandboxBannerDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LuxoraTextSecondary
                )
                Text("Recent Immutable Audit Logs", style = MaterialTheme.typography.titleMedium, color = LuxoraCyan)
                LazyColumn(modifier = Modifier.height(240.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(auditLogs.take(20), key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.05f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(log.action, style = MaterialTheme.typography.labelLarge, color = LuxoraWhite)
                                Text(
                                    "${log.targetEntity} • ${SecurityUtils.formatShortDate(log.createdAtMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LuxoraTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    GlassCard(
        cornerRadius = 16.dp,
        padding = PaddingValues(14.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = LuxoraCyan, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = LuxoraWhite)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = LuxoraTextSecondary)
            }
            Text("›", style = MaterialTheme.typography.headlineMedium, color = LuxoraTextSecondary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    notifications: List<NotificationEntity>,
    strings: LuxoraStrings,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.notificationsTitle, style = MaterialTheme.typography.titleLarge, color = LuxoraWhite)
                if (notifications.any { !it.isRead }) {
                    TextButton(onClick = onMarkAllRead) {
                        Text(strings.markAllRead, color = LuxoraCyan)
                    }
                }
            }
            if (notifications.isEmpty()) {
                Text(strings.noNotifications, style = MaterialTheme.typography.bodyMedium, color = LuxoraTextSecondary)
            } else {
                LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(notifications, key = { it.id }) { ntf ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (ntf.isRead) Color.White.copy(alpha = 0.04f) else LuxoraCyan.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, if (ntf.isRead) Color.White.copy(alpha = 0.08f) else LuxoraCyan.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(ntf.title, style = MaterialTheme.typography.titleMedium, color = LuxoraWhite)
                                    Text(SecurityUtils.formatShortDate(ntf.createdAtMs), style = MaterialTheme.typography.labelSmall, color = LuxoraTextSecondary)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(ntf.body, style = MaterialTheme.typography.bodyMedium, color = LuxoraTextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
