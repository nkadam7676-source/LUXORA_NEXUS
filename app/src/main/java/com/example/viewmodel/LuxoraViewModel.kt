package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AuditLogEntity
import com.example.data.local.LedgerEntryEntity
import com.example.data.local.LedgerReconciliation
import com.example.data.local.LuxoraDatabase
import com.example.data.local.NotificationEntity
import com.example.data.local.ReferralEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserEntity
import com.example.data.preferences.SessionPreferences
import com.example.data.repository.AuthErrorReason
import com.example.data.repository.AuthResult
import com.example.data.repository.HealthCheckResult
import com.example.data.repository.LedgerResult
import com.example.data.repository.LuxoraRepository
import com.example.data.repository.TopTenRow
import com.example.ui.localization.AppLanguage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab { HOME, LEDGER, REWARDS, SETTINGS }
enum class AuthMode { LOGIN, REGISTER, FORGOT_PASSWORD }

data class SelectedTransactionDetail(
    val transaction: TransactionEntity,
    val entries: List<LedgerEntryEntity>
)

data class LuxoraUiState(
    val showSplash: Boolean = true,
    val isInitialized: Boolean = false,
    val language: AppLanguage = AppLanguage.EN,
    val backendBaseUrl: String = SessionPreferences.DEFAULT_BACKEND_URL,
    val currentTab: AppTab = AppTab.HOME,
    val authMode: AuthMode = AuthMode.LOGIN,
    val isBusy: Boolean = false,
    val user: UserEntity? = null,
    val transactions: List<TransactionEntity> = emptyList(),
    val referrals: List<ReferralEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val supportTickets: List<SupportTicketEntity> = emptyList(),
    val reconciliation: LedgerReconciliation? = null,
    val selectedTxDetail: SelectedTransactionDetail? = null,
    val healthCheck: HealthCheckResult? = null,
    val isCheckingHealth: Boolean = false,
    val authError: AuthErrorReason? = null,
    val bannerMessage: String? = null,
    val showGoogleOAuthDialog: Boolean = false,
    val leaderboard: List<TopTenRow> = emptyList(),
    val leaderboardSource: String = "LOCAL SANDBOX",
    val leaderboardUpdatedAtMs: Long = 0L,
    val isRefreshingLeaderboard: Boolean = false
) {
    val unreadNotificationCount: Int get() = notifications.count { !it.isRead }
    val isAuthenticated: Boolean get() = user != null
}

@OptIn(ExperimentalCoroutinesApi::class)
class LuxoraViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = SessionPreferences(application)
    private val repository = LuxoraRepository(LuxoraDatabase.getInstance(application))

    private val _transient = MutableStateFlow(LuxoraUiState())

    private val sessionFlow = prefs.sessionFlow

    private val userDataFlow = sessionFlow.flatMapLatest { session ->
        val uid = session.activeUid
        if (uid.isNullOrBlank()) {
            flowOf(UserBundle())
        } else {
            combine(
                repository.observeUser(uid),
                repository.observeTransactions(uid),
                repository.observeReferrals(uid),
                repository.observeNotifications(uid),
                repository.observeSupportTickets(uid)
            ) { user, txs, refs, notifs, tickets ->
                UserBundle(user, txs, refs, notifs, tickets)
            }
        }
    }

    val uiState: StateFlow<LuxoraUiState> = combine(
        _transient,
        sessionFlow,
        userDataFlow,
        repository.observeAuditLogs(),
        repository.observeLocalTopTen()
    ) { transient, session, bundle, audits, localTop ->
        val fallbackRows = localTop.mapIndexed { idx, u ->
            val masked = if (u.uid.length >= 4) "${u.uid.take(2)}****${u.uid.takeLast(2)}" else "****"
            val first = u.fullName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "Member" }
            TopTenRow(
                rank = idx + 1,
                displayName = if (first.length > 10) "${first.take(10)}." else first,
                uidMasked = masked,
                totalPaise = u.balancePaise + u.rewardBalancePaise
            )
        }
        val activeLeaderboard = if (transient.leaderboard.isNotEmpty()) transient.leaderboard else fallbackRows
        transient.copy(
            isInitialized = true,
            language = AppLanguage.fromCode(session.languageCode),
            backendBaseUrl = session.backendBaseUrl,
            user = bundle.user,
            transactions = bundle.transactions,
            referrals = bundle.referrals,
            notifications = bundle.notifications,
            supportTickets = bundle.tickets,
            auditLogs = audits,
            leaderboard = activeLeaderboard
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LuxoraUiState()
    )

    init {
        viewModelScope.launch {
            delay(1650L)
            _transient.update { it.copy(showSplash = false) }
        }
        viewModelScope.launch {
            sessionFlow.collect { session ->
                val uid = session.activeUid
                if (!uid.isNullOrBlank()) {
                    val rec = repository.reconcileLedger(uid)
                    _transient.update { it.copy(reconciliation = rec) }
                }
            }
        }
        // Automatic 1-hour live leaderboard refresh loop
        viewModelScope.launch {
            while (true) {
                refreshLeaderboard()
                delay(60L * 60L * 1000L) // 1 hour
            }
        }
    }

    fun refreshLeaderboard() {
        val url = uiState.value.backendBaseUrl
        viewModelScope.launch {
            _transient.update { it.copy(isRefreshingLeaderboard = true) }
            val result = repository.fetchTopTenLeaderboard(url)
            _transient.update {
                it.copy(
                    isRefreshingLeaderboard = false,
                    leaderboard = result.entries,
                    leaderboardSource = result.sourceLabel,
                    leaderboardUpdatedAtMs = result.updatedAtMs
                )
            }
        }
    }

    fun setTab(tab: AppTab) {
        _transient.update { it.copy(currentTab = tab) }
    }

    fun setAuthMode(mode: AuthMode) {
        _transient.update { it.copy(authMode = mode, authError = null, bannerMessage = null) }
    }

    fun setShowGoogleOAuthDialog(show: Boolean) {
        _transient.update { it.copy(showGoogleOAuthDialog = show) }
    }

    fun clearBanner() {
        _transient.update { it.copy(bannerMessage = null, authError = null) }
    }

    fun showBanner(message: String) {
        _transient.update { it.copy(bannerMessage = message) }
    }

    fun changeLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefs.saveLanguage(language.code)
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _transient.update { it.copy(isBusy = true, authError = null) }
            when (val res = repository.loginUser(email, password)) {
                is AuthResult.Success -> {
                    prefs.saveSession(res.user.uid, res.sessionToken)
                    val rec = repository.reconcileLedger(res.user.uid)
                    _transient.update {
                        it.copy(
                            isBusy = false,
                            authError = null,
                            currentTab = AppTab.HOME,
                            reconciliation = rec
                        )
                    }
                }
                is AuthResult.Error -> {
                    _transient.update { it.copy(isBusy = false, authError = res.reason) }
                }
            }
        }
    }

    fun register(fullName: String, email: String, password: String, referralCode: String) {
        viewModelScope.launch {
            _transient.update { it.copy(isBusy = true, authError = null) }
            when (val res = repository.registerUser(fullName, email, password, referralCode)) {
                is AuthResult.Success -> {
                    prefs.saveSession(res.user.uid, res.sessionToken)
                    val rec = repository.reconcileLedger(res.user.uid)
                    _transient.update {
                        it.copy(
                            isBusy = false,
                            authError = null,
                            currentTab = AppTab.HOME,
                            reconciliation = rec
                        )
                    }
                }
                is AuthResult.Error -> {
                    _transient.update { it.copy(isBusy = false, authError = res.reason) }
                }
            }
        }
    }

    fun requestPasswordReset(email: String, msg: String, invalidEmailMsg: String) {
        val clean = email.trim()
        if (!clean.contains("@") || !clean.contains(".")) {
            _transient.update { it.copy(authError = AuthErrorReason.INVALID_EMAIL) }
            return
        }
        _transient.update { it.copy(authError = null, bannerMessage = msg) }
    }

    fun confirmEmailSandbox() {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.confirmEmailSandbox(uid)
            _transient.update { it.copy(bannerMessage = "Email verified — Account is now ACTIVE.") }
        }
    }

    fun submitDeposit(
        amountRupeesStr: String,
        paymentRail: String,
        idempotencyKey: String,
        description: String,
        onComplete: (Boolean, String) -> Unit
    ) {
        val uid = uiState.value.user?.uid ?: return
        val amountPaise = parseRupeesToPaise(amountRupeesStr)
        if (amountPaise == null || amountPaise < 10_00L || amountPaise > 100_000_00L) {
            onComplete(false, "INVALID_AMOUNT")
            return
        }
        viewModelScope.launch {
            _transient.update { it.copy(isBusy = true) }
            when (val res = repository.recordSandboxDeposit(uid, amountPaise, paymentRail, idempotencyKey, description)) {
                is LedgerResult.Success -> {
                    val rec = repository.reconcileLedger(uid)
                    _transient.update { it.copy(isBusy = false, reconciliation = rec) }
                    onComplete(true, res.transaction.transactionId)
                }
                is LedgerResult.DuplicatePrevented -> {
                    _transient.update { it.copy(isBusy = false) }
                    onComplete(false, "DUPLICATE_PREVENTED")
                }
                is LedgerResult.Error -> {
                    _transient.update { it.copy(isBusy = false) }
                    onComplete(false, res.messageKey)
                }
            }
        }
    }

    fun submitWithdrawal(
        amountRupeesStr: String,
        paymentRail: String,
        idempotencyKey: String,
        description: String,
        onComplete: (Boolean, String) -> Unit
    ) {
        val uid = uiState.value.user?.uid ?: return
        val amountPaise = parseRupeesToPaise(amountRupeesStr)
        if (amountPaise == null || amountPaise < 10_00L || amountPaise > 100_000_00L) {
            onComplete(false, "INVALID_AMOUNT")
            return
        }
        viewModelScope.launch {
            _transient.update { it.copy(isBusy = true) }
            when (val res = repository.recordSandboxWithdrawal(uid, amountPaise, paymentRail, idempotencyKey, description)) {
                is LedgerResult.Success -> {
                    val rec = repository.reconcileLedger(uid)
                    _transient.update { it.copy(isBusy = false, reconciliation = rec) }
                    onComplete(true, res.transaction.transactionId)
                }
                is LedgerResult.DuplicatePrevented -> {
                    _transient.update { it.copy(isBusy = false) }
                    onComplete(false, "DUPLICATE_PREVENTED")
                }
                is LedgerResult.Error -> {
                    _transient.update { it.copy(isBusy = false) }
                    onComplete(false, res.messageKey)
                }
            }
        }
    }

    fun openTransactionDetail(tx: TransactionEntity) {
        viewModelScope.launch {
            val entries = repository.getEntriesForTransaction(tx.transactionId)
            _transient.update { it.copy(selectedTxDetail = SelectedTransactionDetail(tx, entries)) }
        }
    }

    fun closeTransactionDetail() {
        _transient.update { it.copy(selectedTxDetail = null) }
    }

    fun reconcileNow() {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            val rec = repository.reconcileLedger(uid)
            _transient.update {
                it.copy(
                    reconciliation = rec,
                    bannerMessage = if (rec.isBalanced) {
                        "Ledger verified: ${rec.entryCount} entries balanced."
                    } else {
                        "Reconciliation mismatch detected!"
                    }
                )
            }
        }
    }

    fun markAllNotificationsRead() {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.markAllNotificationsRead(uid)
        }
    }

    fun submitSupportTicket(subject: String, message: String, confirmationMsg: String) {
        val uid = uiState.value.user?.uid ?: return
        if (subject.isBlank() || message.isBlank()) return
        viewModelScope.launch {
            repository.submitSupportTicket(uid, subject, message)
            _transient.update { it.copy(bannerMessage = confirmationMsg) }
        }
    }

    fun saveBackendUrl(url: String) {
        viewModelScope.launch {
            prefs.saveBackendUrl(url)
            _transient.update { it.copy(bannerMessage = "Backend URL updated.") }
        }
    }

    fun testBackendHealth(url: String) {
        viewModelScope.launch {
            _transient.update { it.copy(isCheckingHealth = true, healthCheck = null) }
            val result = repository.checkBackendHealth(url)
            _transient.update { it.copy(isCheckingHealth = false, healthCheck = result) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            prefs.clearSession()
            _transient.update {
                LuxoraUiState(
                    showSplash = false,
                    authMode = AuthMode.LOGIN,
                    currentTab = AppTab.HOME
                )
            }
        }
    }

    private fun parseRupeesToPaise(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "").replace("₹", "")
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value <= 0.0 || value > 10_000_000.0) return null
        return Math.round(value * 100.0)
    }

    private data class UserBundle(
        val user: UserEntity? = null,
        val transactions: List<TransactionEntity> = emptyList(),
        val referrals: List<ReferralEntity> = emptyList(),
        val notifications: List<NotificationEntity> = emptyList(),
        val tickets: List<SupportTicketEntity> = emptyList()
    )
}
