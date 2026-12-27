package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LuxoraDao {
    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    fun observeUser(uid: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    suspend fun getUserByUid(uid: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE referralCode = :code LIMIT 1")
    suspend fun getUserByReferralCode(code: String): UserEntity?

    @Query("SELECT * FROM users WHERE accountStatus != 'SUSPENDED' ORDER BY (balancePaise + rewardBalancePaise) DESC, createdAtMs ASC LIMIT 10")
    fun observeTopTenUsers(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET balancePaise = :newBalancePaise WHERE uid = :uid")
    suspend fun updateUserBalance(uid: String, newBalancePaise: Long)

    @Query("UPDATE users SET rewardBalancePaise = :newRewardPaise WHERE uid = :uid")
    suspend fun updateUserRewardBalance(uid: String, newRewardPaise: Long)

    @Query("UPDATE users SET emailVerified = 1, accountStatus = :status WHERE uid = :uid")
    suspend fun markEmailVerified(uid: String, status: String = AccountStatus.ACTIVE)

    @Query("SELECT * FROM transactions WHERE userUid = :uid ORDER BY createdAtMs DESC")
    fun observeTransactions(uid: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE idempotencyKey = :key LIMIT 1")
    suspend fun getTransactionByIdempotencyKey(key: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(tx: TransactionEntity)

    @Query("SELECT * FROM ledger_entries WHERE transactionId = :transactionId ORDER BY direction ASC")
    suspend fun getLedgerEntriesForTransaction(transactionId: String): List<LedgerEntryEntity>

    @Query("SELECT * FROM ledger_entries WHERE userUid = :uid ORDER BY createdAtMs DESC")
    fun observeLedgerEntries(uid: String): Flow<List<LedgerEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLedgerEntries(entries: List<LedgerEntryEntity>)

    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM ledger_entries WHERE userUid = :uid AND direction = 'DEBIT'")
    suspend fun sumDebitsForUser(uid: String): Long

    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM ledger_entries WHERE userUid = :uid AND direction = 'CREDIT'")
    suspend fun sumCreditsForUser(uid: String): Long

    @Query("SELECT COUNT(*) FROM ledger_entries WHERE userUid = :uid")
    suspend fun countEntriesForUser(uid: String): Int

    @Query("SELECT * FROM referrals WHERE referrerUid = :uid ORDER BY createdAtMs DESC")
    fun observeReferrals(uid: String): Flow<List<ReferralEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReferral(referral: ReferralEntity)

    @Query("SELECT * FROM notifications WHERE userUid = :uid ORDER BY createdAtMs DESC")
    fun observeNotifications(uid: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE userUid = :uid")
    suspend fun markAllNotificationsRead(uid: String)

    @Query("SELECT * FROM audit_logs ORDER BY createdAtMs DESC LIMIT 50")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("SELECT * FROM support_tickets WHERE userUid = :uid ORDER BY createdAtMs DESC")
    fun observeSupportTickets(uid: String): Flow<List<SupportTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSupportTicket(ticket: SupportTicketEntity)
}
