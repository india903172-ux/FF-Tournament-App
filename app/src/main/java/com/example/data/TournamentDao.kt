package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TournamentDao {

    // Users
    @Query("SELECT * FROM users WHERE phoneNumber = :phone LIMIT 1")
    suspend fun getUserByPhone(phone: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUserById(userId: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: Long): UserEntity?

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query("UPDATE users SET walletCoins = walletCoins + :delta WHERE id = :userId")
    suspend fun adjustUserCoins(userId: Long, delta: Int)

    @Query("UPDATE users SET walletCoins = walletCoins + :coins, totalAddedCoins = totalAddedCoins + :coins WHERE id = :userId")
    suspend fun creditAddedCoins(userId: Long, coins: Int)

    @Query("UPDATE users SET walletCoins = walletCoins + :coins, totalWinningsCoins = totalWinningsCoins + :coins WHERE id = :userId")
    suspend fun creditWinningCoins(userId: Long, coins: Int)

    @Query("UPDATE users SET walletCoins = :newCoins WHERE id = :userId")
    suspend fun setUserCoins(userId: Long, newCoins: Int)

    // Tournaments
    @Query("SELECT * FROM tournaments ORDER BY sortOrder ASC")
    fun observeAllTournaments(): Flow<List<TournamentEntity>>

    @Query("SELECT * FROM tournaments WHERE id = :tournamentId LIMIT 1")
    suspend fun getTournamentById(tournamentId: String): TournamentEntity?

    @Query("SELECT COUNT(*) FROM tournaments")
    suspend fun getTournamentCount(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM tournaments")
    suspend fun getMaxTournamentSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTournaments(tournaments: List<TournamentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTournament(tournament: TournamentEntity)

    @Update
    suspend fun updateTournament(tournament: TournamentEntity)

    @Query("DELETE FROM tournaments WHERE id = :tournamentId")
    suspend fun deleteTournamentById(tournamentId: String)

    @Query("DELETE FROM registrations WHERE tournamentId = :tournamentId")
    suspend fun deleteRegistrationsForTournament(tournamentId: String)

    @Transaction
    suspend fun deleteTournamentAndRegistrations(tournamentId: String) {
        deleteRegistrationsForTournament(tournamentId)
        deleteTournamentById(tournamentId)
    }

    // Registrations
    @Query("SELECT * FROM registrations ORDER BY joinedAt DESC")
    fun observeAllRegistrations(): Flow<List<RegistrationEntity>>

    @Query("SELECT * FROM registrations WHERE tournamentId = :tournamentId ORDER BY joinedAt ASC")
    suspend fun getRegistrationsForTournament(tournamentId: String): List<RegistrationEntity>

    @Query("SELECT COUNT(*) FROM registrations WHERE tournamentId = :tournamentId")
    suspend fun getRegistrationCount(tournamentId: String): Int

    @Query("SELECT EXISTS(SELECT 1 FROM registrations WHERE tournamentId = :tournamentId AND userId = :userId)")
    suspend fun isUserRegistered(tournamentId: String, userId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRegistration(registration: RegistrationEntity): Long

    // Wallet Transactions
    @Query("SELECT * FROM wallet_transactions WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserTransactions(userId: Long): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM wallet_transactions ORDER BY createdAt DESC")
    fun observeAllTransactions(): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM wallet_transactions WHERE id = :txId LIMIT 1")
    suspend fun getTransactionById(txId: Long): WalletTransactionEntity?

    @Insert
    suspend fun insertTransaction(tx: WalletTransactionEntity): Long

    @Update
    suspend fun updateTransaction(tx: WalletTransactionEntity)

    // Notifications
    @Query("SELECT * FROM notifications WHERE userId IS NULL OR userId = :userId ORDER BY createdAt DESC")
    fun observeNotificationsForUser(userId: Long): Flow<List<AppNotificationEntity>>

    @Query("UPDATE notifications SET isRead = 1 WHERE (userId IS NULL OR userId = :userId) AND isRead = 0")
    suspend fun markAllNotificationsRead(userId: Long)

    @Insert
    suspend fun insertNotification(notification: AppNotificationEntity): Long

    // Owner Config
    @Query("SELECT * FROM owner_config WHERE id = 1 LIMIT 1")
    fun observeOwnerConfig(): Flow<OwnerConfigEntity?>

    @Query("SELECT * FROM owner_config WHERE id = 1 LIMIT 1")
    suspend fun getOwnerConfig(): OwnerConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOwnerConfig(config: OwnerConfigEntity)

    @Transaction
    suspend fun joinTournamentAtomically(
        tournamentId: String,
        userId: Long
    ): Result<String> {
        val tournament = getTournamentById(tournamentId)
            ?: return Result.failure(IllegalStateException("Tournament not found"))
        if (tournament.status == TournamentStatus.COMPLETED) {
            return Result.failure(IllegalStateException("This tournament has already completed"))
        }
        val user = getUserById(userId)
            ?: return Result.failure(IllegalStateException("Please log in first"))
        if (isUserRegistered(tournamentId, userId)) {
            return Result.failure(IllegalStateException("You have already joined this match"))
        }
        val currentCount = getRegistrationCount(tournamentId)
        if (currentCount >= tournament.maxPlayers) {
            return Result.failure(IllegalStateException("Match is full (Max 30 players)"))
        }
        if (user.walletCoins < tournament.entryCoins) {
            return Result.failure(
                IllegalStateException("Insufficient coins! Need ${tournament.entryCoins} Coins (1 Coin = ₹1). Tap Add Coins.")
            )
        }

        adjustUserCoins(userId, -tournament.entryCoins)
        insertRegistration(
            RegistrationEntity(
                tournamentId = tournamentId,
                userId = userId,
                playerName = user.ffName,
                playerFfUid = user.ffUid,
                playerPhone = user.phoneNumber
            )
        )
        insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                userPhone = user.phoneNumber,
                userName = user.ffName,
                type = TransactionType.ENTRY_FEE,
                amountCoins = tournament.entryCoins,
                status = RequestStatus.COMPLETED,
                method = tournament.category.displayName,
                details = "Joined ${tournament.title} (Solo • Max 30)"
            )
        )
        return Result.success("Joined ${tournament.title}! Room ID & Password will arrive via push notification.")
    }

    @Transaction
    suspend fun submitWithdrawalAtomically(
        userId: Long,
        amountCoins: Int,
        method: String,
        destinationDetails: String
    ): Result<String> {
        val user = getUserById(userId)
            ?: return Result.failure(IllegalStateException("User not found"))
        if (amountCoins < 50) {
            return Result.failure(IllegalArgumentException("Minimum withdraw is 50 Coins"))
        }
        if (user.walletCoins < amountCoins) {
            return Result.failure(IllegalStateException("Insufficient balance (${user.walletCoins} Coins available)"))
        }

        adjustUserCoins(userId, -amountCoins)
        insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                userPhone = user.phoneNumber,
                userName = user.ffName,
                type = TransactionType.WITHDRAW,
                amountCoins = amountCoins,
                status = RequestStatus.PENDING,
                method = method,
                details = destinationDetails,
                adminNote = "Approval within 24 hours"
            )
        )
        return Result.success("Withdrawal request for $amountCoins Coins submitted! Approval within 24 hours.")
    }

    @Transaction
    suspend fun approveAddCoinsTransaction(txId: Long): Result<WalletTransactionEntity> {
        val tx = getTransactionById(txId)
            ?: return Result.failure(IllegalStateException("Request not found"))
        if (tx.type != TransactionType.ADD_COINS || tx.status != RequestStatus.PENDING) {
            return Result.failure(IllegalStateException("Request is already processed"))
        }
        creditAddedCoins(tx.userId, tx.amountCoins)
        val updated = tx.copy(
            status = RequestStatus.APPROVED,
            adminNote = "Coins credited by Admin",
            updatedAt = System.currentTimeMillis()
        )
        updateTransaction(updated)
        insertNotification(
            AppNotificationEntity(
                userId = tx.userId,
                title = "Coins Credited!",
                message = "${tx.amountCoins} Coins (₹${tx.amountCoins}) added to your wallet."
            )
        )
        return Result.success(updated)
    }

    @Transaction
    suspend fun rejectAddCoinsTransaction(txId: Long, reason: String): Result<WalletTransactionEntity> {
        val tx = getTransactionById(txId)
            ?: return Result.failure(IllegalStateException("Request not found"))
        if (tx.type != TransactionType.ADD_COINS || tx.status != RequestStatus.PENDING) {
            return Result.failure(IllegalStateException("Request is already processed"))
        }
        val updated = tx.copy(
            status = RequestStatus.REJECTED,
            adminNote = reason.ifBlank { "Payment reference could not be verified" },
            updatedAt = System.currentTimeMillis()
        )
        updateTransaction(updated)
        insertNotification(
            AppNotificationEntity(
                userId = tx.userId,
                title = "Add Coins Request Rejected",
                message = "Your ${tx.amountCoins} Coins request was declined: ${updated.adminNote}"
            )
        )
        return Result.success(updated)
    }

    @Transaction
    suspend fun approveWithdrawTransaction(txId: Long, payoutNote: String): Result<WalletTransactionEntity> {
        val tx = getTransactionById(txId)
            ?: return Result.failure(IllegalStateException("Request not found"))
        if (tx.type != TransactionType.WITHDRAW || tx.status != RequestStatus.PENDING) {
            return Result.failure(IllegalStateException("Request is already processed"))
        }
        val note = payoutNote.ifBlank { "Approved & Sent within 24h" }
        val updated = tx.copy(
            status = RequestStatus.APPROVED,
            adminNote = note,
            updatedAt = System.currentTimeMillis()
        )
        updateTransaction(updated)
        insertNotification(
            AppNotificationEntity(
                userId = tx.userId,
                title = "Withdrawal Approved!",
                message = "${tx.amountCoins} Coins (${tx.method}) approved: $note"
            )
        )
        return Result.success(updated)
    }

    @Transaction
    suspend fun rejectWithdrawTransaction(txId: Long, reason: String): Result<WalletTransactionEntity> {
        val tx = getTransactionById(txId)
            ?: return Result.failure(IllegalStateException("Request not found"))
        if (tx.type != TransactionType.WITHDRAW || tx.status != RequestStatus.PENDING) {
            return Result.failure(IllegalStateException("Request is already processed"))
        }
        adjustUserCoins(tx.userId, tx.amountCoins)
        val note = reason.ifBlank { "Refunded to wallet" }
        val updated = tx.copy(
            status = RequestStatus.REJECTED,
            adminNote = note,
            updatedAt = System.currentTimeMillis()
        )
        updateTransaction(updated)
        insertTransaction(
            WalletTransactionEntity(
                userId = tx.userId,
                userPhone = tx.userPhone,
                userName = tx.userName,
                type = TransactionType.REFUND,
                amountCoins = tx.amountCoins,
                status = RequestStatus.COMPLETED,
                method = "Wallet Refund",
                details = "Refund for rejected ${tx.method} withdrawal"
            )
        )
        insertNotification(
            AppNotificationEntity(
                userId = tx.userId,
                title = "Withdrawal Refunded",
                message = "${tx.amountCoins} Coins returned to your wallet: $note"
            )
        )
        return Result.success(updated)
    }
}
