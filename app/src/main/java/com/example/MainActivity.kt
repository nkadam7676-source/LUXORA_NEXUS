package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.LuxoraBackdrop
import com.example.ui.localization.stringsFor
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.SandboxTransactionSheet
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.GlassBorderGlow
import com.example.ui.theme.LuxoraCyan
import com.example.ui.theme.LuxoraMidnight
import com.example.ui.theme.LuxoraNexusTheme
import com.example.ui.theme.LuxoraTextSecondary
import com.example.ui.theme.LuxoraWhite
import com.example.viewmodel.AppTab
import com.example.viewmodel.LuxoraViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: LuxoraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            LuxoraNexusTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val strings = remember(state.language) { stringsFor(state.language) }
                val snackbarHostState = remember { SnackbarHostState() }

                var showDepositSheet by rememberSaveable { mutableStateOf(false) }
                var showWithdrawSheet by rememberSaveable { mutableStateOf(false) }
                var showNotificationsSheet by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(state.bannerMessage) {
                    val msg = state.bannerMessage
                    if (!msg.isNullOrBlank() && state.isAuthenticated) {
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearBanner()
                    }
                }

                AnimatedContent(
                    targetState = Triple(state.showSplash, state.isAuthenticated, state.currentTab),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "root_screen_transition"
                ) { (showSplash, isAuth, tab) ->
                    when {
                        showSplash -> SplashScreen(strings = strings)

                        !isAuth -> AuthScreen(
                            authMode = state.authMode,
                            language = state.language,
                            strings = strings,
                            isBusy = state.isBusy,
                            authError = state.authError,
                            bannerMessage = state.bannerMessage,
                            showGoogleOAuthDialog = state.showGoogleOAuthDialog,
                            onModeChange = viewModel::setAuthMode,
                            onLanguageChange = viewModel::changeLanguage,
                            onLogin = viewModel::login,
                            onRegister = viewModel::register,
                            onForgotPassword = { email ->
                                viewModel.requestPasswordReset(
                                    email = email,
                                    msg = strings.resetLinkSentMsg,
                                    invalidEmailMsg = strings.invalidEmailErr
                                )
                            },
                            onOpenGoogleOAuth = { viewModel.setShowGoogleOAuthDialog(true) },
                            onDismissGoogleOAuth = { viewModel.setShowGoogleOAuthDialog(false) }
                        )

                        else -> {
                            val user = state.user!!
                            BackHandler(enabled = tab != AppTab.HOME) {
                                viewModel.setTab(AppTab.HOME)
                            }
                            LuxoraBackdrop {
                                Scaffold(
                                    containerColor = Color.Transparent,
                                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                    snackbarHost = {
                                        SnackbarHost(
                                            hostState = snackbarHostState,
                                            modifier = Modifier.padding(bottom = 86.dp)
                                        ) { data ->
                                            Snackbar(
                                                snackbarData = data,
                                                containerColor = LuxoraMidnight,
                                                contentColor = LuxoraCyan
                                            )
                                        }
                                    },
                                    bottomBar = {
                                        GlassBottomNavBar(
                                            currentTab = tab,
                                            homeLabel = strings.navHome,
                                            ledgerLabel = strings.navLedger,
                                            rewardsLabel = strings.navRewards,
                                            settingsLabel = strings.navSettings,
                                            onSelectTab = viewModel::setTab
                                        )
                                    }
                                ) { innerPadding ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .statusBarsPadding()
                                            .padding(innerPadding)
                                    ) {
                                        when (tab) {
                                            AppTab.HOME -> DashboardScreen(
                                                user = user,
                                                transactions = state.transactions,
                                                leaderboard = state.leaderboard,
                                                leaderboardSource = state.leaderboardSource,
                                                leaderboardUpdatedAtMs = state.leaderboardUpdatedAtMs,
                                                isRefreshingLeaderboard = state.isRefreshingLeaderboard,
                                                unreadNotifications = state.unreadNotificationCount,
                                                strings = strings,
                                                onOpenNotifications = { showNotificationsSheet = true },
                                                onRefreshLeaderboard = viewModel::refreshLeaderboard,
                                                onVerifyEmailSandbox = viewModel::confirmEmailSandbox,
                                                onQuickDeposit = { showDepositSheet = true },
                                                onQuickWithdraw = { showWithdrawSheet = true },
                                                onNavigateRewards = { viewModel.setTab(AppTab.REWARDS) },
                                                onNavigateLedger = { viewModel.setTab(AppTab.LEDGER) },
                                                onTransactionClick = { tx ->
                                                    viewModel.setTab(AppTab.LEDGER)
                                                    viewModel.openTransactionDetail(tx)
                                                }
                                            )
                                            AppTab.LEDGER -> LedgerScreen(
                                                transactions = state.transactions,
                                                reconciliation = state.reconciliation,
                                                selectedDetail = state.selectedTxDetail,
                                                strings = strings,
                                                onOpenDeposit = { showDepositSheet = true },
                                                onOpenWithdraw = { showWithdrawSheet = true },
                                                onReconcile = viewModel::reconcileNow,
                                                onSelectTransaction = viewModel::openTransactionDetail,
                                                onDismissDetail = viewModel::closeTransactionDetail
                                            )
                                            AppTab.REWARDS -> RewardsScreen(
                                                user = user,
                                                referrals = state.referrals,
                                                strings = strings
                                            )
                                            AppTab.SETTINGS -> ProfileSettingsScreen(
                                                user = user,
                                                language = state.language,
                                                backendBaseUrl = state.backendBaseUrl,
                                                healthCheck = state.healthCheck,
                                                isCheckingHealth = state.isCheckingHealth,
                                                notifications = state.notifications,
                                                supportTickets = state.supportTickets,
                                                auditLogs = state.auditLogs,
                                                strings = strings,
                                                onLanguageChange = viewModel::changeLanguage,
                                                onSaveBackendUrl = viewModel::saveBackendUrl,
                                                onTestHealth = viewModel::testBackendHealth,
                                                onOpenNotifications = { showNotificationsSheet = true },
                                                onSubmitTicket = { subj, msg ->
                                                    viewModel.submitSupportTicket(subj, msg, strings.ticketSubmittedMsg)
                                                },
                                                onSignOut = viewModel::signOut
                                            )
                                        }
                                    }
                                }

                                if (showDepositSheet) {
                                    SandboxTransactionSheet(
                                        isDeposit = true,
                                        availableBalancePaise = user.balancePaise,
                                        strings = strings,
                                        onDismiss = { showDepositSheet = false },
                                        onSubmit = { amount, rail, idemp, note, onErr ->
                                            viewModel.submitDeposit(amount, rail, idemp, note) { ok, info ->
                                                if (ok) {
                                                    showDepositSheet = false
                                                    viewModel.showBanner("Deposit recorded ($info)")
                                                } else {
                                                    onErr(info)
                                                }
                                            }
                                        }
                                    )
                                }

                                if (showWithdrawSheet) {
                                    SandboxTransactionSheet(
                                        isDeposit = false,
                                        availableBalancePaise = user.balancePaise,
                                        strings = strings,
                                        onDismiss = { showWithdrawSheet = false },
                                        onSubmit = { amount, rail, idemp, note, onErr ->
                                            viewModel.submitWithdrawal(amount, rail, idemp, note) { ok, info ->
                                                if (ok) {
                                                    showWithdrawSheet = false
                                                    viewModel.showBanner("Withdrawal queued ($info)")
                                                } else {
                                                    onErr(info)
                                                }
                                            }
                                        }
                                    )
                                }

                                if (showNotificationsSheet) {
                                    NotificationsSheet(
                                        notifications = state.notifications,
                                        strings = strings,
                                        onMarkAllRead = viewModel::markAllNotificationsRead,
                                        onDismiss = { showNotificationsSheet = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassBottomNavBar(
    currentTab: AppTab,
    homeLabel: String,
    ledgerLabel: String,
    rewardsLabel: String,
    settingsLabel: String,
    onSelectTab: (AppTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = LuxoraMidnight.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, GlassBorderGlow.copy(alpha = 0.42f)),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val items = listOf(
                    Triple(AppTab.HOME, homeLabel, Icons.Rounded.Home to Icons.Outlined.Home),
                    Triple(AppTab.LEDGER, ledgerLabel, Icons.Rounded.AccountBalanceWallet to Icons.Outlined.AccountBalanceWallet),
                    Triple(AppTab.REWARDS, rewardsLabel, Icons.Rounded.CardGiftcard to Icons.Outlined.CardGiftcard),
                    Triple(AppTab.SETTINGS, settingsLabel, Icons.Rounded.Settings to Icons.Outlined.Settings)
                )
                items.forEach { (tab, label, icons) ->
                    val selected = currentTab == tab
                    Surface(
                        onClick = { onSelectTab(tab) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) LuxoraCyan.copy(alpha = 0.16f) else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("nav_tab_${tab.name.lowercase()}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label,
                                tint = if (selected) LuxoraCyan else LuxoraTextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) LuxoraWhite else LuxoraTextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
