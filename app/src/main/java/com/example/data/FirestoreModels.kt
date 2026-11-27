package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TournamentCategory(val displayName: String, val ruleSubtitle: String) {
    BATTLE_ROYALE("Battle Royale", "Solo Only • Per Kill + Booyah"),
    LONE_WOLF("Lone Wolf", "Solo Only • Only Booyah"),
    CRAFTLAND("Craftland", "Solo Only • Only Booyah");

    companion object {
        fun fromRaw(raw: String?): TournamentCategory =
            entries.firstOrNull { it.name == raw } ?: BATTLE_ROYALE
    }
}

enum class TournamentStatus(val label: String) {
    UPCOMING("Upcoming"),
    LIVE("Room Live"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String?): TournamentStatus =
            entries.firstOrNull { it.name == raw } ?: UPCOMING
    }
}

enum class TransactionType(val label: String) {
    ADD_COINS("Add Coins"),
    WITHDRAW("Withdraw"),
    ENTRY_FEE("Match Entry"),
    PRIZE_WON("Prize Won"),
    REFUND("Refund");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: ADD_COINS
    }
}

enum class RequestStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String?): RequestStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class FirestoreUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val ffUid: String = "",
    val ffName: String = "",
    val walletCoins: Long = 0L,
    val totalAddedCoins: Long = 0L,
    val totalWinningsCoins: Long = 0L,
    val profileCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val walletCoinsInt: Int get() = walletCoins.toInt()
    @get:Exclude
    val totalAddedCoinsInt: Int get() = totalAddedCoins.toInt()
    @get:Exclude
    val totalWinningsCoinsInt: Int get() = totalWinningsCoins.toInt()
}

@Keep
@IgnoreExtraProperties
data class FirestoreTournament(
    @DocumentId val id: String = "",
    val category: String = TournamentCategory.BATTLE_ROYALE.name,
    val title: String = "",
    val mapName: String = "Bermuda",
    val entryCoins: Long = 10L,
    val perKillCoins: Long = 5L,
    val booyahCoins: Long = 50L,
    val maxPlayers: Long = 30L,
    val joinedCount: Long = 0L,
    val scheduleText: String = "Upcoming 8 PM",
    val status: String = TournamentStatus.UPCOMING.name,
    val joiningEnabled: Boolean = true,
    val roomId: String = "",
    val roomPassword: String = "",
    @ServerTimestamp val roomUpdatedAt: Timestamp? = null,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val categoryEnum: TournamentCategory get() = TournamentCategory.fromRaw(category)
    @get:Exclude
    val statusEnum: TournamentStatus get() = TournamentStatus.fromRaw(status)
    @get:Exclude
    val entryCoinsInt: Int get() = entryCoins.toInt()
    @get:Exclude
    val perKillCoinsInt: Int get() = perKillCoins.toInt()
    @get:Exclude
    val booyahCoinsInt: Int get() = booyahCoins.toInt()
    @get:Exclude
    val maxPlayersInt: Int get() = maxPlayers.toInt()
    @get:Exclude
    val joinedCountInt: Int get() = joinedCount.toInt()
}

@Keep
@IgnoreExtraProperties
data class FirestoreRegistration(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val userId: String = "",
    val playerName: String = "",
    val playerFfUid: String = "",
    val playerPhone: String = "",
    val paymentMethod: String = "WALLET",
    val utrRef: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userPhone: String = "",
    val userName: String = "",
    val type: String = TransactionType.ADD_COINS.name,
    val amountCoins: Long = 0L,
    val status: String = RequestStatus.PENDING.name,
    val method: String = "",
    val details: String = "",
    val adminNote: String = "",
    val tournamentId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val typeEnum: TransactionType get() = TransactionType.fromRaw(type)
    @get:Exclude
    val statusEnum: RequestStatus get() = RequestStatus.fromRaw(status)
    @get:Exclude
    val amountCoinsInt: Int get() = amountCoins.toInt()
}

@Keep
@IgnoreExtraProperties
data class FirestoreNotification(
    @DocumentId val id: String = "",
    val userId: String? = null,
    val tournamentId: String? = null,
    val title: String = "",
    val message: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val broadcast: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMs: Long get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class FirestorePaymentConfig(
    @DocumentId val id: String = "",
    val upiId: String = "ffarena.owner@okaxis",
    val merchantName: String = "Free Fire Tournament",
    val qrSeed: String = "TIGER-ARENA-QR-001",
    val qrImageBase64: String = "",
    val globalJoiningEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreAdminSecret(
    @DocumentId val id: String = "",
    val adminKeySalt: String = SecurityUtils.DEFAULT_ADMIN_KEY_SALT,
    val adminKeyHash: String = SecurityUtils.DEFAULT_ADMIN_KEY_HASH,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class TournamentUiModel(
    val tournament: FirestoreTournament,
    val joinedCount: Int,
    val isJoined: Boolean
)

data class NotificationUiModel(
    val notification: FirestoreNotification,
    val isRead: Boolean
)
