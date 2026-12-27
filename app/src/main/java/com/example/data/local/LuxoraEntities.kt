package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object TransactionType {
    const val DEPOSIT = "DEPOSIT"
    const val WITHDRAWAL = "WITHDRAWAL"
    const val REWARD = "REWARD"
    const val REFERRAL_BONUS = "REFERRAL_BONUS"
}

object TransactionStatus {
    const val CREATED = "CREATED"
    const val PENDING = "PENDING"
    const val PROCESSING = "PROCESSING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val COMPLETED = "COMPLETED"
    const val FAILED = "FAILED"
    const val CANCELLED = "CANCELLED"
}

object AccountStatus {
    const val ACTIVE = "ACTIVE"
    const val SUSPENDED = "SUSPENDED"
    const val PENDING_VERIFICATION = "PENDING_VERIFICATION"
}

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["referralCode"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey val uid: String,
    val email: String,
    val fullName: String,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String = "PUBLIC_USER",
    val accountStatus: String = AccountStatus.PENDING_VERIFICATION,
    val emailVerified: Boolean = false,
    val referralCode: String,
    val referredByCode: String? = null,
    val balancePaise: Long = 0L,
    val rewardBalancePaise: Long = 0L,
    val failedLoginAttempts: Int = 0,
    val lockedUntilMs: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["idempotencyKey"], unique = true),
        Index(value = ["userUid"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val transactionId: String,
    val userUid: String,
    val idempotencyKey: String,
    val type: String,
    val amountPaise: Long,
    val status: String,
    val description: String,
    val paymentRail: String,
    val referenceCode: String,
    val isSandbox: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ledger_entries",
    indices = [Index(value = ["transactionId"]), Index(value = ["userUid"])]
)
data class LedgerEntryEntity(
    @PrimaryKey val entryId: String,
    val transactionId: String,
    val userUid: String,
    val accountCode: String,
    val direction: String, // DEBIT or CREDIT
    val amountPaise: Long,
    val balanceAfterPaise: Long,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "referrals",
    indices = [Index(value = ["referrerUid"])]
)
data class ReferralEntity(
    @PrimaryKey val id: String,
    val referrerUid: String,
    val referredUid: String,
    val referredEmailMasked: String,
    val status: String, // PENDING, QUALIFIED, REWARDED
    val rewardPaise: Long,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["userUid"])]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userUid: String,
    val title: String,
    val body: String,
    val category: String, // SECURITY, TRANSACTION, REWARD, SYSTEM
    val isRead: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val actorUid: String,
    val action: String,
    val targetEntity: String,
    val metadataJson: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "support_tickets")
data class SupportTicketEntity(
    @PrimaryKey val id: String,
    val userUid: String,
    val subject: String,
    val message: String,
    val status: String = "OPEN",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class LedgerReconciliation(
    val totalDebitsPaise: Long,
    val totalCreditsPaise: Long,
    val entryCount: Int,
    val isBalanced: Boolean,
    val checkedAtMs: Long
)
