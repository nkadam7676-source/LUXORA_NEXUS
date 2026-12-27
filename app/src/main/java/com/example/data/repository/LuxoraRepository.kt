package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AccountStatus
import com.example.data.local.AuditLogEntity
import com.example.data.local.LedgerEntryEntity
import com.example.data.local.LedgerReconciliation
import com.example.data.local.LuxoraDatabase
import com.example.data.local.NotificationEntity
import com.example.data.local.ReferralEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionStatus
import com.example.data.local.TransactionType
import com.example.data.local.UserEntity
import com.example.data.remote.LuxoraApiClient
import com.example.data.security.PasswordStrength
import com.example.data.security.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

sealed class AuthResult {
    data class Success(val user: UserEntity, val sessionToken: String) : AuthResult()
    data class Error(val reason: AuthErrorReason) : AuthResult()
}

enum class AuthErrorReason {
    INVALID_NAME,
    INVALID_EMAIL,
    WEAK_PASSWORD,
    EMAIL_EXISTS,
    WRONG_CREDENTIALS,
    ACCOUNT_LOCKED
}

sealed class LedgerResult {
    data class Success(val transaction: TransactionEntity) : LedgerResult()
    data class DuplicatePrevented(val existing: TransactionEntity) : LedgerResult()
    data class Error(val messageKey: String) : LedgerResult()
}

data class HealthCheckResult(
    val reachable: Boolean,
    val statusCode: Int?,
    val serviceName: String?,
    val databaseState: String?,
    val latencyMs: Long,
    val detail: String
)

class LuxoraRepository(private val database: LuxoraDatabase) {
    private val dao = database.dao()

    fun observeUser(uid: String): Flow<UserEntity?> = dao.observeUser(uid)
    fun observeTransactions(uid: String): Flow<List<TransactionEntity>> = dao.observeTransactions(uid)
    fun observeLedgerEntries(uid: String): Flow<List<LedgerEntryEntity>> = dao.observeLedgerEntries(uid)
    fun observeReferrals(uid: String): Flow<List<ReferralEntity>> = dao.observeReferrals(uid)
    fun observeNotifications(uid: String): Flow<List<NotificationEntity>> = dao.observeNotifications(uid)
    fun observeAuditLogs(): Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
    fun observeSupportTickets(uid: String): Flow<List<SupportTicketEntity>> = dao.observeSupportTickets(uid)

    suspend fun getEntriesForTransaction(txId: String): List<LedgerEntryEntity> =
        withContext(Dispatchers.IO) { dao.getLedgerEntriesForTransaction(txId) }

    suspend fun registerUser(
        fullName: String,
        email: String,
        password: String,
        referralCodeInput: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return@withContext AuthResult.Error(AuthErrorReason.INVALID_NAME)
        if (!SecurityUtils.isValidEmail(cleanEmail)) return@withContext AuthResult.Error(AuthErrorReason.INVALID_EMAIL)
        if (SecurityUtils.evaluatePasswordStrength(password) == PasswordStrength.WEAK) {
            return@withContext AuthResult.Error(AuthErrorReason.WEAK_PASSWORD)
        }
        if (dao.getUserByEmail(cleanEmail) != null) {
            return@withContext AuthResult.Error(AuthErrorReason.EMAIL_EXISTS)
        }

        val salt = SecurityUtils.generateSaltHex()
        val hash = SecurityUtils.hashPassword(password, salt)
        var uid = SecurityUtils.generateUniqueUid()
        while (dao.getUserByUid(uid) != null) {
            uid = SecurityUtils.generateUniqueUid()
        }
        val referralCode = SecurityUtils.generateReferralCode(uid)
        val cleanRefInput = referralCodeInput.trim().uppercase().ifBlank { null }
        val token = SecurityUtils.generateSessionToken()
        val now = System.currentTimeMillis()
        val welcomeRewardPaise = 250_00L // ₹250.00 sandbox onboarding promotional credit

        val newUser = UserEntity(
            uid = uid,
            email = cleanEmail,
            fullName = cleanName,
            passwordHash = hash,
            passwordSalt = salt,
            role = "PUBLIC_USER",
            accountStatus = AccountStatus.PENDING_VERIFICATION,
            emailVerified = false,
            referralCode = referralCode,
            referredByCode = cleanRefInput,
            balancePaise = 0L,
            rewardBalancePaise = welcomeRewardPaise,
            createdAtMs = now
        )

        database.withTransaction {
            dao.insertUser(newUser)

            val txId = SecurityUtils.generateTransactionId()
            val idemp = SecurityUtils.generateIdempotencyKey("WELCOME")
            dao.insertTransaction(
                TransactionEntity(
                    transactionId = txId,
                    userUid = uid,
                    idempotencyKey = idemp,
                    type = TransactionType.REWARD,
                    amountPaise = welcomeRewardPaise,
                    status = TransactionStatus.COMPLETED,
                    description = "Sandbox Onboarding Promotional Credit",
                    paymentRail = "PROMO_LEDGER_POOL",
                    referenceCode = "WELCOME-$uid",
                    isSandbox = true,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
            dao.insertLedgerEntries(
                listOf(
                    LedgerEntryEntity(
                        entryId = "LE-${UUID.randomUUID().toString().take(10).uppercase()}",
                        transactionId = txId,
                        userUid = uid,
                        accountCode = "SYSTEM:SANDBOX_PROMO_POOL",
                        direction = "DEBIT",
                        amountPaise = welcomeRewardPaise,
                        balanceAfterPaise = -welcomeRewardPaise,
                        createdAtMs = now
                    ),
                    LedgerEntryEntity(
                        entryId = "LE-${UUID.randomUUID().toString().take(10).uppercase()}",
                        transactionId = txId,
                        userUid = uid,
                        accountCode = "USER_REWARDS:$uid",
                        direction = "CREDIT",
                        amountPaise = welcomeRewardPaise,
                        balanceAfterPaise = welcomeRewardPaise,
                        createdAtMs = now
                    )
                )
            )

            // Credit referrer if valid referral code was supplied
            if (cleanRefInput != null) {
                val referrer = dao.getUserByReferralCode(cleanRefInput)
                if (referrer != null && referrer.uid != uid) {
                    val bonusPaise = 100_00L // ₹100.00 single-tier transparent referral credit
                    dao.insertReferral(
                        ReferralEntity(
                            id = "REF-${UUID.randomUUID().toString().take(8).uppercase()}",
                            referrerUid = referrer.uid,
                            referredUid = uid,
                            referredEmailMasked = SecurityUtils.maskEmail(cleanEmail),
                            status = "REWARDED",
                            rewardPaise = bonusPaise,
                            createdAtMs = now
                        )
                    )
                    val refTxId = SecurityUtils.generateTransactionId()
                    dao.insertTransaction(
                        TransactionEntity(
                            transactionId = refTxId,
                            userUid = referrer.uid,
                            idempotencyKey = SecurityUtils.generateIdempotencyKey("REF"),
                            type = TransactionType.REFERRAL_BONUS,
                            amountPaise = bonusPaise,
                            status = TransactionStatus.COMPLETED,
                            description = "Verified Referral Credit (${SecurityUtils.maskEmail(cleanEmail)})",
                            paymentRail = "REFERRAL_LEDGER_POOL",
                            referenceCode = "REF-$uid",
                            isSandbox = true,
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                    val newRefBal = referrer.rewardBalancePaise + bonusPaise
                    dao.updateUserRewardBalance(referrer.uid, newRefBal)
                    dao.insertLedgerEntries(
                        listOf(
                            LedgerEntryEntity(
                                entryId = "LE-${UUID.randomUUID().toString().take(10).uppercase()}",
                                transactionId = refTxId,
                                userUid = referrer.uid,
                                accountCode = "SYSTEM:REFERRAL_PROMO_POOL",
                                direction = "DEBIT",
                                amountPaise = bonusPaise,
                                balanceAfterPaise = -bonusPaise,
                                createdAtMs = now
                            ),
                            LedgerEntryEntity(
                                entryId = "LE-${UUID.randomUUID().toString().take(10).uppercase()}",
                                transactionId = refTxId,
                                userUid = referrer.uid,
                                accountCode = "USER_REWARDS:${referrer.uid}",
                                direction = "CREDIT",
                                amountPaise = bonusPaise,
                                balanceAfterPaise = newRefBal,
                                createdAtMs = now
                            )
                        )
                    )
                    dao.insertNotification(
                        NotificationEntity(
                            id = "NTF-${UUID.randomUUID().toString().take(8).uppercase()}",
                            userUid = referrer.uid,
                            title = "Referral Credit Recorded",
                            body = "₹100.00 sandbox promotional reward credited to your ledger.",
                            category = "REWARD",
                            createdAtMs = now
                        )
                    )
                }
            }

            dao.insertNotification(
                NotificationEntity(
                    id = "NTF-${UUID.randomUUID().toString().take(8).uppercase()}",
                    userUid = uid,
                    title = "Welcome to Luxora Nexus",
                    body = "Your unique UID is $uid. Confirm your email via secure verification link.",
                    category = "SECURITY",
                    createdAtMs = now
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    id = "NTF-${UUID.randomUUID().toString().take(8).uppercase()}",
                    userUid = uid,
                    title = "Sandbox Onboarding Reward",
                    body = "₹250.00 promotional credit posted to double-entry ledger.",
                    category = "REWARD",
                    createdAtMs = now + 10
                )
            )
            dao.insertAuditLog(
                AuditLogEntity(
                    id = "AUD-${UUID.randomUUID().toString().take(10).uppercase()}",
                    actorUid = uid,
                    action = "USER_REGISTERED_PUBLIC",
                    targetEntity = "users:$uid",
                    metadataJson = """{"role":"PUBLIC_USER","zeroOtp":true,"sandbox":true}""",
                    createdAtMs = now
                )
            )
        }

        AuthResult.Success(newUser, token)
    }

    suspend fun loginUser(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (!SecurityUtils.isValidEmail(cleanEmail)) {
            return@withContext AuthResult.Error(AuthErrorReason.INVALID_EMAIL)
        }
        val user = dao.getUserByEmail(cleanEmail)
            ?: return@withContext AuthResult.Error(AuthErrorReason.WRONG_CREDENTIALS)

        val now = System.currentTimeMillis()
        if (user.lockedUntilMs > now) {
            return@withContext AuthResult.Error(AuthErrorReason.ACCOUNT_LOCKED)
        }

        val ok = SecurityUtils.verifyPassword(password, user.passwordSalt, user.passwordHash)
        if (!ok) {
            val attempts = user.failedLoginAttempts + 1
            val lockUntil = if (attempts >= 5) now + 15 * 60 * 1000L else 0L
            dao.updateUser(user.copy(failedLoginAttempts = attempts, lockedUntilMs = lockUntil))
            dao.insertAuditLog(
                AuditLogEntity(
                    id = "AUD-${UUID.randomUUID().toString().take(10).uppercase()}",
                    actorUid = user.uid,
                    action = if (lockUntil > 0L) "ACCOUNT_LOCKED_RATE_LIMIT" else "LOGIN_FAILED",
                    targetEntity = "users:${user.uid}",
                    metadataJson = """{"attempts":$attempts}""",
                    createdAtMs = now
                )
            )
            return@withContext AuthResult.Error(
                if (lockUntil > 0L) AuthErrorReason.ACCOUNT_LOCKED else AuthErrorReason.WRONG_CREDENTIALS
            )
        }

        val updated = user.copy(failedLoginAttempts = 0, lockedUntilMs = 0L)
        dao.updateUser(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                id = "AUD-${UUID.randomUUID().toString().take(10).uppercase()}",
                actorUid = user.uid,
                action = "LOGIN_SUCCESS",
                targetEntity = "users:${user.uid}",
                metadataJson = """{"method":"PASSWORD_ZERO_OTP"}""",
                createdAtMs = now
            )
        )
        AuthResult.Success(updated, SecurityUtils.generateSessionToken())
    }

    suspend fun confirmEmailSandbox(uid: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            dao.markEmailVerified(uid, AccountStatus.ACTIVE)
            dao.insertNotification(
                NotificationEntity(
                    id = "NTF-${UUID.randomUUID().toString().take(8).uppercase()}",
                    userUid = uid,
                    title = "Email Verified",
                    body = "Your account status is now ACTIVE (Sandbox Verification).",
                    category = "SECURITY",
                    createdAtMs = now
                )
            )
            dao.insertAuditLog(
                AuditLogEntity(
                    id = "AUD-${UUID.randomUUID().toString().take(10).uppercase()}",
                    actorUid = uid,
                    action = "EMAIL_VERIFIED_LINK",
                    targetEntity = "users:$uid",
                    metadataJson = """{"mode":"SANDBOX"}""",
                    createdAtMs = now
                )
            )
        }
    }

    suspend fun recordSandboxDeposit(
        uid: String,
        amountPaise: Long,
        paymentRail: String,
        idempotencyKey: String,
        description: String
    ): LedgerResult = withContext(Dispatchers.IO) {
        if (amountPaise < 10_00L || amountPaise > 100_000_00L) {
            return@withContext LedgerResult.Error("INVALID_AMOUNT")
        }
        val existing = dao.getTransactionByIdempotencyKey(idempotencyKey)
        if (existing != null) return@withContext LedgerResult.DuplicatePrevented(existing)

        val user = dao.getUserByUid(uid) ?: return@withContext LedgerResult.Error("USER_NOT_FOUND")
        val now = System.currentTimeMillis()
        val txId = SecurityUtils.generateTransactionId()
        val newBalance = user.balancePaise + amountPaise

        val tx = TransactionEntity(
            transactionId = txId,
            userUid = uid,
            idempotencyKey = idempotencyKey,
            type = TransactionType.DEPOSIT,
            amountPaise = amountPaise,
            status = TransactionStatus.COMPLETED,
            description = description.ifBlank { "Sandbox Test Deposit" },
            paymentRail = paymentRail,
            referenceCode = "SBD-${txId.takeLast(8)}",
            isSandbox = true,
            createdAtMs = now,
            updatedAtMs = now
        )

        database.withTransaction {
            dao.insertTransaction(tx)
            dao.insertLedgerEntries(
                listOf(
                    LedgerEntryEntity(
                        entryId = "LE-${UUID.randomUUID().toString().take(10).uppercase()}",
                        transactionId = txId,
                        userUid = uid,
                        accountCode = "SYSTEM:SANDBOX_CLEARING",
                        direction = "DEBIT",
                        amountPaise = amountPaise,
                        balanceAfterPaise = -amountPaise,
                        createdAtMs = now
                    ),
                    LedgerEntryEntity(
                        entryId = "LE-${UUID.randomUUID().toString().take(10).uppercase()}",
                        transactionId = txId,
                        userUid = uid,
                        accountCode = "USER_WALLET:$uid",
                        direction = "CREDIT",
                        amountPaise = amountPaise,
                        balanceAfterPaise = newBalance,
                        createdAtMs = now
                    )
                )
            )
            dao.updateUserBalance(uid, newBalance)
            dao.insertNotification(
                NotificationEntity(
                    id = "NTF-${UUID.randomUUID().toString().take(8).uppercase()}",
                    userUid = uid,
                    title = "Test Deposit Recorded",
                    body = "${SecurityUtils.formatInr(amountPaise)} posted via $paymentRail (ID: $txId).",
                    category = "TRANSACTION",
                    createdAtMs = now
                )
            )
            dao.insertAuditLog(
                AuditLogEntity(
                    id = "AUD-${UUID.randomUUID().toString().take(10).uppercase()}",
                    actorUid = uid,
                    action = "LEDGER_SANDBOX_DEPOSIT",
                    targetEntity = "transactions:$txId",
                    metadataJson = """{"amountPaise":$amountPaise,"idempotencyKey":"$idempotencyKey","rail":"$paymentRail"}""",
                    createdAtMs = now
                )
            )
        }
        LedgerResult.Success(tx)
    }

    suspend fun recordSandboxWithdrawal(
        uid: String,
        amountPaise: Long,
        paymentRail: String,
        idempotencyKey: String,
        description: String
    ): LedgerResult = withContext(Dispatchers.IO) {
        if (amountPaise < 10_00L || amountPaise > 100_000_00L) {
            return@withContext LedgerResult.Error("INVALID_AMOUNT")
        }
        val existing = dao.getTransactionByIdempotencyKey(idempotencyKey)
        if (existing != null) return@withContext LedgerResult.DuplicatePrevented(existing)

        val user = dao.getUserByUid(uid) ?: return@withContext LedgerResult.Error("USER_NOT_FOUND")
        if (user.balancePaise < amountPaise) {
            return@withContext LedgerResult.Error("INSUFFICIENT_BALANCE")
        }

        val now = System.currentTimeMillis()
        val txId = SecurityUtils.generateTransactionId()
        val newBalance = user.balancePaise - amountPaise

        val tx = TransactionEntity(
            transactionId = txId,
            userUid = uid,
            idempotencyKey = idempotencyKey,
            type = TransactionType.WITHDRAWAL,
            amountPaise = amountPaise,
            status = TransactionStatus.PENDING,
            description = description.ifBlank { "Sandbox Test Withdrawal Request" },
            paymentRail = paymentRail,
            referenceCode = "SBW-${txId.takeLast(8)}",
            isSandbox = true,
            createdAtMs = now,
            updatedAtMs = now
        )

        database.withTransaction {
            dao.insertTransaction(tx)
            dao.insertLedgerEntries(
                listOf(
                    LedgerEntryEntity(
                        entryId = "LE-${UUID.randomUUID().toString().take(10).uppercase()}",
                        transactionId = txId,
                        userUid = uid,
                        accountCode = "USER_WALLET:$uid",
                        direction = "DEBIT",
                        amountPaise = amountPaise,
                        balanceAfterPaise = newBalance,
                        createdAtMs = now
                    ),
                    LedgerEntryEntity(
                        entryId = "LE-${UUID.randomUUID().toString().take(10).uppercase()}",
                        transactionId = txId,
                        userUid = uid,
                        accountCode = "SYSTEM:WITHDRAWAL_ESCROW",
                        direction = "CREDIT",
                        amountPaise = amountPaise,
                        balanceAfterPaise = amountPaise,
                        createdAtMs = now
                    )
                )
            )
            dao.updateUserBalance(uid, newBalance)
            dao.insertNotification(
                NotificationEntity(
                    id = "NTF-${UUID.randomUUID().toString().take(8).uppercase()}",
                    userUid = uid,
                    title = "Test Withdrawal Queued",
                    body = "${SecurityUtils.formatInr(amountPaise)} reserved in escrow pending review ($txId).",
                    category = "TRANSACTION",
                    createdAtMs = now
                )
            )
            dao.insertAuditLog(
                AuditLogEntity(
                    id = "AUD-${UUID.randomUUID().toString().take(10).uppercase()}",
                    actorUid = uid,
                    action = "LEDGER_SANDBOX_WITHDRAWAL",
                    targetEntity = "transactions:$txId",
                    metadataJson = """{"amountPaise":$amountPaise,"idempotencyKey":"$idempotencyKey"}""",
                    createdAtMs = now
                )
            )
        }
        LedgerResult.Success(tx)
    }

    suspend fun reconcileLedger(uid: String): LedgerReconciliation = withContext(Dispatchers.IO) {
        val debits = dao.sumDebitsForUser(uid)
        val credits = dao.sumCreditsForUser(uid)
        val count = dao.countEntriesForUser(uid)
        LedgerReconciliation(
            totalDebitsPaise = debits,
            totalCreditsPaise = credits,
            entryCount = count,
            isBalanced = debits == credits,
            checkedAtMs = System.currentTimeMillis()
        )
    }

    suspend fun markAllNotificationsRead(uid: String) = withContext(Dispatchers.IO) {
        dao.markAllNotificationsRead(uid)
    }

    suspend fun submitSupportTicket(uid: String, subject: String, message: String) =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val id = "TKT-${UUID.randomUUID().toString().take(8).uppercase()}"
            dao.insertSupportTicket(
                SupportTicketEntity(
                    id = id,
                    userUid = uid,
                    subject = subject.trim(),
                    message = message.trim(),
                    createdAtMs = now
                )
            )
            dao.insertAuditLog(
                AuditLogEntity(
                    id = "AUD-${UUID.randomUUID().toString().take(10).uppercase()}",
                    actorUid = uid,
                    action = "SUPPORT_TICKET_CREATED",
                    targetEntity = "support_tickets:$id",
                    metadataJson = """{"status":"OPEN"}""",
                    createdAtMs = now
                )
            )
        }

    suspend fun checkBackendHealth(baseUrl: String): HealthCheckResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        if (!baseUrl.startsWith("https://") && !baseUrl.startsWith("http://localhost")) {
            return@withContext HealthCheckResult(
                reachable = false,
                statusCode = null,
                serviceName = null,
                databaseState = null,
                latencyMs = 0L,
                detail = "Use an HTTPS backend URL (e.g. https://your-service.onrender.com)."
            )
        }
        try {
            val service = LuxoraApiClient.create(baseUrl)
            val response = service.checkHealth()
            val latency = System.currentTimeMillis() - start
            val body = response.body()
            if (response.isSuccessful && body != null) {
                HealthCheckResult(
                    reachable = true,
                    statusCode = response.code(),
                    serviceName = body.service ?: "luxora-nexus-backend",
                    databaseState = body.database ?: "connected",
                    latencyMs = latency,
                    detail = "HTTP ${response.code()} OK • ${body.mode ?: "sandbox"} (${latency}ms)"
                )
            } else {
                HealthCheckResult(
                    reachable = false,
                    statusCode = response.code(),
                    serviceName = null,
                    databaseState = null,
                    latencyMs = latency,
                    detail = "HTTP ${response.code()} (${response.message().ifBlank { "Error" }})"
                )
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            HealthCheckResult(
                reachable = false,
                statusCode = null,
                serviceName = null,
                databaseState = null,
                latencyMs = latency,
                detail = "Unreachable: ${e.localizedMessage ?: "Connection failed"}"
            )
        }
    }

    suspend fun fetchTopTenLeaderboard(baseUrl: String): TopTenResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        try {
            val service = LuxoraApiClient.create(baseUrl)
            val res = service.getTopTenLeaderboard()
            val body = res.body()
            if (res.isSuccessful && body?.ok == true && body.entries.isNotEmpty()) {
                return@withContext TopTenResult(
                    entries = body.entries.map {
                        TopTenRow(
                            rank = it.rank,
                            displayName = it.displayName,
                            uidMasked = it.uidMasked,
                            totalPaise = it.totalPaise.toLongOrNull() ?: 0L
                        )
                    },
                    sourceLabel = if (body.sandbox) "LIVE • SANDBOX" else "LIVE",
                    updatedAtMs = now
                )
            }
        } catch (_: Exception) {
            // Fall through to local ledger snapshot below
        }
        TopTenResult(
            entries = emptyList(),
            sourceLabel = "LOCAL SANDBOX",
            updatedAtMs = now
        )
    }

    fun observeLocalTopTen(): Flow<List<UserEntity>> = dao.observeTopTenUsers()
}

data class TopTenRow(
    val rank: Int,
    val displayName: String,
    val uidMasked: String,
    val totalPaise: Long
)

data class TopTenResult(
    val entries: List<TopTenRow>,
    val sourceLabel: String,
    val updatedAtMs: Long
)

