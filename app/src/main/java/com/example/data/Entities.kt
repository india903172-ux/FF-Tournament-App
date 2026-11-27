package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TournamentCategory(val displayName: String, val ruleSubtitle: String) {
    BATTLE_ROYALE("Battle Royale", "Solo Only • Per Kill + Booyah"),
    LONE_WOLF("Lone Wolf", "Solo Only • Only Booyah"),
    CRAFTLAND("Craftland", "Solo Only • Only Booyah")
}

enum class TournamentStatus(val label: String) {
    UPCOMING("Upcoming 8 PM"),
    LIVE("Room Live"),
    COMPLETED("Completed")
}

enum class TransactionType(val label: String) {
    ADD_COINS("Add Coins"),
    WITHDRAW("Withdraw"),
    ENTRY_FEE("Match Entry"),
    PRIZE_WON("Prize Won"),
    REFUND("Refund")
}

enum class RequestStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    COMPLETED("Completed")
}

@Entity(
    tableName = "users",
    indices = [Index(value = ["phoneNumber"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val phoneNumber: String,
    val passwordHash: String,
    val passwordSalt: String,
    val ffUid: String,
    val ffName: String,
    val walletCoins: Int = 0,
    val totalAddedCoins: Int = 0,
    val totalWinningsCoins: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tournaments")
data class TournamentEntity(
    @PrimaryKey val id: String,
    val category: TournamentCategory,
    val title: String,
    val entryCoins: Int,
    val perKillCoins: Int,
    val booyahCoins: Int,
    val maxPlayers: Int = 30,
    val scheduleText: String = "Upcoming 8 PM",
    val status: TournamentStatus = TournamentStatus.UPCOMING,
    val roomId: String = "",
    val roomPassword: String = "",
    val roomUpdatedAt: Long? = null,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "registrations",
    indices = [Index(value = ["tournamentId", "userId"], unique = true)]
)
data class RegistrationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tournamentId: String,
    val userId: Long,
    val playerName: String,
    val playerFfUid: String,
    val playerPhone: String,
    val joinedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: Long,
    val userPhone: String,
    val userName: String,
    val type: TransactionType,
    val amountCoins: Int,
    val status: RequestStatus,
    val method: String,
    val details: String,
    val adminNote: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class AppNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: Long? = null,
    val tournamentId: String? = null,
    val title: String,
    val message: String,
    val roomId: String = "",
    val roomPassword: String = "",
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "owner_config")
data class OwnerConfigEntity(
    @PrimaryKey val id: Int = 1,
    val upiId: String = "ffarena.owner@okaxis",
    val merchantName: String = "Free Fire Tournament",
    val qrSeed: String = "TIGER-ARENA-QR-001",
    val qrImagePath: String = "",
    val adminKeySalt: String,
    val adminKeyHash: String
)

data class TournamentUiModel(
    val tournament: TournamentEntity,
    val joinedCount: Int,
    val isJoined: Boolean
)
