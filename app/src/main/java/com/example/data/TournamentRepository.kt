package com.example.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class TournamentRepository(
    private val dao: TournamentDao,
    private val sessionPreferences: SessionPreferences,
    private val notificationHelper: NotificationHelper
) {
    val loggedInUserIdFlow: Flow<Long?> = sessionPreferences.loggedInUserId

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserFlow: Flow<UserEntity?> = loggedInUserIdFlow.flatMapLatest { userId ->
        if (userId == null) flowOf(null) else dao.observeUserById(userId)
    }

    val tournamentsFlow: Flow<List<TournamentUiModel>> = combine(
        dao.observeAllTournaments(),
        dao.observeAllRegistrations(),
        loggedInUserIdFlow
    ) { tournaments, registrations, currentUserId ->
        val regByTournament = registrations.groupBy { it.tournamentId }
        tournaments.map { t ->
            val regs = regByTournament[t.id].orEmpty()
            TournamentUiModel(
                tournament = t,
                joinedCount = regs.size,
                isJoined = currentUserId != null && regs.any { it.userId == currentUserId }
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val userTransactionsFlow: Flow<List<WalletTransactionEntity>> = loggedInUserIdFlow.flatMapLatest { userId ->
        if (userId == null) flowOf(emptyList()) else dao.observeUserTransactions(userId)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val userNotificationsFlow: Flow<List<AppNotificationEntity>> = loggedInUserIdFlow.flatMapLatest { userId ->
        if (userId == null) flowOf(emptyList()) else dao.observeNotificationsForUser(userId)
    }

    val ownerConfigFlow: Flow<OwnerConfigEntity?> = dao.observeOwnerConfig()
    val allUsersFlow: Flow<List<UserEntity>> = dao.observeAllUsers()
    val allTransactionsFlow: Flow<List<WalletTransactionEntity>> = dao.observeAllTransactions()
    val allRegistrationsFlow: Flow<List<RegistrationEntity>> = dao.observeAllRegistrations()

    suspend fun ensureSeeded() {
        if (dao.getTournamentCount() == 0) {
            dao.insertTournaments(defaultTournaments())
        }
        if (dao.getOwnerConfig() == null) {
            dao.upsertOwnerConfig(
                OwnerConfigEntity(
                    id = 1,
                    upiId = "ffarena.owner@okaxis",
                    merchantName = "Free Fire Tournament",
                    qrSeed = "TIGER-ARENA-QR-001",
                    adminKeySalt = SecurityUtils.DEFAULT_ADMIN_KEY_SALT,
                    adminKeyHash = SecurityUtils.DEFAULT_ADMIN_KEY_HASH
                )
            )
        }
    }

    suspend fun signUp(
        phoneRaw: String,
        password: String,
        ffUidRaw: String,
        ffNameRaw: String
    ): Result<UserEntity> {
        val phone = normalizePhone(phoneRaw)
        val ffUid = ffUidRaw.trim()
        val ffName = ffNameRaw.trim()

        if (phone.length < 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit phone number"))
        }
        if (password.length < 4) {
            return Result.failure(IllegalArgumentException("Password must be at least 4 characters"))
        }
        if (ffUid.length < 5 || !ffUid.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Enter a valid numeric Free Fire UID"))
        }
        if (ffName.length < 2) {
            return Result.failure(IllegalArgumentException("Enter your Free Fire in-game name"))
        }

        // Rule: Same Number se 2nd Account nahi
        val existing = dao.getUserByPhone(phone)
        if (existing != null) {
            return Result.failure(IllegalStateException("An account with this phone number already exists. Please log in."))
        }

        val salt = SecurityUtils.generateSaltHex()
        val hash = SecurityUtils.hashPassword(password, salt)
        val newUser = UserEntity(
            phoneNumber = phone,
            passwordHash = hash,
            passwordSalt = salt,
            ffUid = ffUid,
            ffName = ffName,
            walletCoins = 0 // Start: 0 Coins
        )
        return try {
            val newId = dao.insertUser(newUser)
            val savedUser = newUser.copy(id = newId)
            sessionPreferences.setLoggedInUserId(newId)
            Result.success(savedUser)
        } catch (_: Exception) {
            Result.failure(IllegalStateException("An account with this phone number already exists."))
        }
    }

    suspend fun login(phoneRaw: String, password: String): Result<UserEntity> {
        val phone = normalizePhone(phoneRaw)
        if (phone.length < 10) {
            return Result.failure(IllegalArgumentException("Enter your 10-digit phone number"))
        }
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your password"))
        }

        val user = dao.getUserByPhone(phone)
            ?: return Result.failure(IllegalStateException("No account found for this phone number"))

        if (!SecurityUtils.verifyPassword(password, user.passwordSalt, user.passwordHash)) {
            return Result.failure(IllegalStateException("Incorrect password"))
        }

        sessionPreferences.setLoggedInUserId(user.id)
        return Result.success(user)
    }

    suspend fun logout() {
        sessionPreferences.clearSession()
    }

    suspend fun joinTournament(tournamentId: String, userId: Long): Result<String> {
        return dao.joinTournamentAtomically(tournamentId, userId)
    }

    suspend fun submitAddCoinsRequest(
        user: UserEntity,
        amountCoins: Int,
        utrRef: String
    ): Result<String> {
        if (amountCoins < 10) {
            return Result.failure(IllegalArgumentException("Minimum add is 10 Coins (₹10)"))
        }
        val cleanRef = utrRef.trim()
        if (cleanRef.length < 4) {
            return Result.failure(IllegalArgumentException("Enter your UPI Transaction / UTR Reference ID"))
        }
        val config = dao.getOwnerConfig()
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                userPhone = user.phoneNumber,
                userName = user.ffName,
                type = TransactionType.ADD_COINS,
                amountCoins = amountCoins,
                status = RequestStatus.PENDING,
                method = "UPI / QR",
                details = "UTR: $cleanRef (To ${config?.upiId ?: "Owner UPI"})",
                adminNote = "Waiting for Owner verification"
            )
        )
        return Result.success("Add Coins request ($amountCoins Coins) sent! Owner will approve shortly.")
    }

    suspend fun submitWithdrawRequest(
        userId: Long,
        amountCoins: Int,
        method: String,
        destination: String
    ): Result<String> {
        val cleanDest = destination.trim()
        if (cleanDest.length < 4) {
            return Result.failure(
                IllegalArgumentException(
                    if (method.contains("Redeem", ignoreCase = true)) {
                        "Enter phone number or confirmation note for your Redeem Code"
                    } else {
                        "Enter a valid Paytm number or UPI ID"
                    }
                )
            )
        }
        return dao.submitWithdrawalAtomically(userId, amountCoins, method, cleanDest)
    }

    suspend fun verifyAdminKey(inputKey: String): Boolean {
        val config = dao.getOwnerConfig()
        val salt = config?.adminKeySalt ?: SecurityUtils.DEFAULT_ADMIN_KEY_SALT
        val hash = config?.adminKeyHash ?: SecurityUtils.DEFAULT_ADMIN_KEY_HASH
        return SecurityUtils.verifyAdminKey(inputKey, salt, hash)
    }

    suspend fun adminPublishRoom(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        status: TournamentStatus
    ): Result<String> {
        val cleanRoomId = roomId.trim()
        val cleanPass = roomPassword.trim()
        if (cleanRoomId.isBlank() || cleanPass.isBlank()) {
            return Result.failure(IllegalArgumentException("Both Room ID and Password are required"))
        }
        val existing = dao.getTournamentById(tournamentId)
            ?: return Result.failure(IllegalStateException("Tournament not found"))

        val updated = existing.copy(
            roomId = cleanRoomId,
            roomPassword = cleanPass,
            status = status,
            scheduleText = if (status == TournamentStatus.UPCOMING) "Upcoming 8 PM" else status.label,
            roomUpdatedAt = System.currentTimeMillis()
        )
        dao.updateTournament(updated)

        dao.insertNotification(
            AppNotificationEntity(
                userId = null,
                tournamentId = updated.id,
                title = "Room ID & Password Live: ${updated.title}",
                message = "Mode: ${updated.category.displayName} (Solo). Join before match starts!",
                roomId = cleanRoomId,
                roomPassword = cleanPass
            )
        )

        val pushed = notificationHelper.sendRoomPushNotification(
            tournamentTitle = "${updated.category.displayName} • ${updated.title}",
            roomId = cleanRoomId,
            roomPassword = cleanPass
        )

        val pushStatus = if (pushed) {
            "Offline push notification sent to phone notification panel!"
        } else {
            "Saved in-app! Enable notification permission on device to show system tray alerts."
        }
        return Result.success("Room published for ${updated.title}. $pushStatus")
    }

    suspend fun adminResetRoomToUpcoming(tournamentId: String): Result<String> {
        val existing = dao.getTournamentById(tournamentId)
            ?: return Result.failure(IllegalStateException("Tournament not found"))
        dao.updateTournament(
            existing.copy(
                roomId = "",
                roomPassword = "",
                status = TournamentStatus.UPCOMING,
                scheduleText = "Upcoming 8 PM",
                roomUpdatedAt = null
            )
        )
        return Result.success("${existing.title} reset to Upcoming 8 PM")
    }

    suspend fun adminApproveAddCoins(txId: Long): Result<String> {
        return dao.approveAddCoinsTransaction(txId).map { tx ->
            notificationHelper.sendGeneralPushNotification(
                title = "Coins Credited (+${tx.amountCoins})",
                message = "${tx.amountCoins} Coins (₹${tx.amountCoins}) added to ${tx.userName}'s wallet."
            )
            "Approved ${tx.amountCoins} Coins for ${tx.userName}"
        }
    }

    suspend fun adminRejectAddCoins(txId: Long, reason: String): Result<String> {
        return dao.rejectAddCoinsTransaction(txId, reason).map {
            "Add Coins request rejected"
        }
    }

    suspend fun adminApproveWithdraw(txId: Long, payoutNote: String): Result<String> {
        return dao.approveWithdrawTransaction(txId, payoutNote).map { tx ->
            notificationHelper.sendGeneralPushNotification(
                title = "Withdrawal Approved (${tx.amountCoins} Coins)",
                message = "${tx.method}: ${tx.adminNote}"
            )
            "Withdrawal approved for ${tx.userName}"
        }
    }

    suspend fun adminRejectWithdraw(txId: Long, reason: String): Result<String> {
        return dao.rejectWithdrawTransaction(txId, reason).map {
            "Withdrawal rejected and coins refunded"
        }
    }

    suspend fun adminAwardPrizeByPhone(
        phoneRaw: String,
        coins: Int,
        tournamentTitle: String,
        reason: String
    ): Result<String> {
        val phone = normalizePhone(phoneRaw)
        if (coins <= 0) {
            return Result.failure(IllegalArgumentException("Prize coins must be greater than 0"))
        }
        val user = dao.getUserByPhone(phone)
            ?: return Result.failure(IllegalStateException("No player found with phone $phone"))

        dao.creditWinningCoins(user.id, coins)
        val details = "$tournamentTitle — ${reason.ifBlank { "Kill / Booyah Prize" }}"
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                userPhone = user.phoneNumber,
                userName = user.ffName,
                type = TransactionType.PRIZE_WON,
                amountCoins = coins,
                status = RequestStatus.COMPLETED,
                method = "Tournament Prize",
                details = details
            )
        )
        dao.insertNotification(
            AppNotificationEntity(
                userId = user.id,
                title = "Prize Won: +$coins Coins!",
                message = "Congrats ${user.ffName}! You won $coins Coins in $details."
            )
        )
        notificationHelper.sendGeneralPushNotification(
            title = "Winner Prize: +$coins Coins!",
            message = "${user.ffName} won $coins Coins in $tournamentTitle"
        )
        return Result.success("Credited $coins Prize Coins to ${user.ffName} ($phone)")
    }

    suspend fun adminUpdateOwnerPaymentConfig(
        upiId: String,
        merchantName: String,
        qrSeed: String
    ): Result<String> {
        val cleanUpi = upiId.trim()
        if (!cleanUpi.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. name@upi)"))
        }
        val current = dao.getOwnerConfig() ?: OwnerConfigEntity(
            adminKeySalt = SecurityUtils.DEFAULT_ADMIN_KEY_SALT,
            adminKeyHash = SecurityUtils.DEFAULT_ADMIN_KEY_HASH
        )
        dao.upsertOwnerConfig(
            current.copy(
                upiId = cleanUpi,
                merchantName = merchantName.trim().ifBlank { "Free Fire Tournament" },
                qrSeed = qrSeed.trim().ifBlank { current.qrSeed }
            )
        )
        return Result.success("Owner UPI & QR details updated!")
    }

    suspend fun adminChangeControlKey(newKey: String): Result<String> {
        val trimmed = newKey.trim()
        if (trimmed.length < 6) {
            return Result.failure(IllegalArgumentException("New Admin Key must be at least 6 characters"))
        }
        val current = dao.getOwnerConfig() ?: OwnerConfigEntity(
            adminKeySalt = SecurityUtils.DEFAULT_ADMIN_KEY_SALT,
            adminKeyHash = SecurityUtils.DEFAULT_ADMIN_KEY_HASH
        )
        val newSalt = SecurityUtils.generateSaltHex(8)
        val newHash = SecurityUtils.hashAdminKey(trimmed, newSalt)
        dao.upsertOwnerConfig(
            current.copy(
                adminKeySalt = newSalt,
                adminKeyHash = newHash
            )
        )
        return Result.success("Admin Panel Control Key updated!")
    }

    suspend fun markNotificationsRead(userId: Long) {
        dao.markAllNotificationsRead(userId)
    }

    fun hasNotificationPermission(): Boolean = notificationHelper.hasNotificationPermission()

    private fun normalizePhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 10 && digits.startsWith("91")) {
            digits.takeLast(10)
        } else {
            digits
        }
    }

    private fun defaultTournaments(): List<TournamentEntity> = listOf(
        // A) BATTLE ROYALE (Per Kill + Booyah)
        TournamentEntity(
            id = "br_10",
            category = TournamentCategory.BATTLE_ROYALE,
            title = "BR Solo Match #1",
            entryCoins = 10,
            perKillCoins = 5,
            booyahCoins = 50,
            sortOrder = 1
        ),
        TournamentEntity(
            id = "br_12",
            category = TournamentCategory.BATTLE_ROYALE,
            title = "BR Solo Match #2",
            entryCoins = 12,
            perKillCoins = 6,
            booyahCoins = 60,
            sortOrder = 2
        ),
        TournamentEntity(
            id = "br_16",
            category = TournamentCategory.BATTLE_ROYALE,
            title = "BR Solo Match #3",
            entryCoins = 16,
            perKillCoins = 8,
            booyahCoins = 80,
            sortOrder = 3
        ),
        TournamentEntity(
            id = "br_20",
            category = TournamentCategory.BATTLE_ROYALE,
            title = "BR Solo Match #4",
            entryCoins = 20,
            perKillCoins = 10,
            booyahCoins = 100,
            sortOrder = 4
        ),

        // B) LONE WOLF (Only Booyah)
        TournamentEntity(
            id = "lw_10",
            category = TournamentCategory.LONE_WOLF,
            title = "Lone Wolf #1",
            entryCoins = 10,
            perKillCoins = 0,
            booyahCoins = 15,
            sortOrder = 5
        ),
        TournamentEntity(
            id = "lw_8",
            category = TournamentCategory.LONE_WOLF,
            title = "Lone Wolf #2",
            entryCoins = 8,
            perKillCoins = 0,
            booyahCoins = 12,
            sortOrder = 6
        ),
        TournamentEntity(
            id = "lw_14",
            category = TournamentCategory.LONE_WOLF,
            title = "Lone Wolf #3",
            entryCoins = 14,
            perKillCoins = 0,
            booyahCoins = 21,
            sortOrder = 7
        ),
        TournamentEntity(
            id = "lw_20",
            category = TournamentCategory.LONE_WOLF,
            title = "Lone Wolf #4",
            entryCoins = 20,
            perKillCoins = 0,
            booyahCoins = 30,
            sortOrder = 8
        ),

        // C) CRAFTLAND (Only Booyah)
        TournamentEntity(
            id = "cl_10",
            category = TournamentCategory.CRAFTLAND,
            title = "Craftland #1",
            entryCoins = 10,
            perKillCoins = 0,
            booyahCoins = 15,
            sortOrder = 9
        ),
        TournamentEntity(
            id = "cl_8",
            category = TournamentCategory.CRAFTLAND,
            title = "Craftland #2",
            entryCoins = 8,
            perKillCoins = 0,
            booyahCoins = 12,
            sortOrder = 10
        ),
        TournamentEntity(
            id = "cl_14",
            category = TournamentCategory.CRAFTLAND,
            title = "Craftland #3",
            entryCoins = 14,
            perKillCoins = 0,
            booyahCoins = 21,
            sortOrder = 11
        ),
        TournamentEntity(
            id = "cl_20",
            category = TournamentCategory.CRAFTLAND,
            title = "Craftland #4",
            entryCoins = 20,
            perKillCoins = 0,
            booyahCoins = 30,
            sortOrder = 12
        )
    )
}
