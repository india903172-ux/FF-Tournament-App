package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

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

    suspend fun adminCreateTournament(
        category: TournamentCategory,
        title: String,
        entryCoins: Int,
        perKillCoins: Int,
        booyahCoins: Int,
        maxPlayers: Int,
        scheduleText: String,
        status: TournamentStatus,
        roomId: String = "",
        roomPassword: String = ""
    ): Result<String> {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 3) {
            return Result.failure(IllegalArgumentException("Match title must be at least 3 characters"))
        }
        if (entryCoins < 0 || perKillCoins < 0 || booyahCoins <= 0) {
            return Result.failure(IllegalArgumentException("Check entry fee and prize coin amounts"))
        }
        if (maxPlayers !in 2..100) {
            return Result.failure(IllegalArgumentException("Max players must be between 2 and 100"))
        }
        val nextSortOrder = dao.getMaxTournamentSortOrder() + 1
        val cleanSchedule = scheduleText.trim().ifBlank { status.label }
        val newTournament = TournamentEntity(
            id = "t_${System.currentTimeMillis()}",
            category = category,
            title = cleanTitle,
            entryCoins = entryCoins,
            perKillCoins = perKillCoins,
            booyahCoins = booyahCoins,
            maxPlayers = maxPlayers,
            scheduleText = cleanSchedule,
            status = status,
            roomId = roomId.trim(),
            roomPassword = roomPassword.trim(),
            roomUpdatedAt = if (roomId.isNotBlank() && roomPassword.isNotBlank()) System.currentTimeMillis() else null,
            sortOrder = nextSortOrder
        )
        dao.upsertTournament(newTournament)
        return Result.success("Created tournament: $cleanTitle")
    }

    suspend fun adminUpdateTournament(
        tournamentId: String,
        category: TournamentCategory,
        title: String,
        entryCoins: Int,
        perKillCoins: Int,
        booyahCoins: Int,
        maxPlayers: Int,
        scheduleText: String,
        status: TournamentStatus,
        roomId: String,
        roomPassword: String
    ): Result<String> {
        val existing = dao.getTournamentById(tournamentId)
            ?: return Result.failure(IllegalStateException("Tournament not found"))
        val cleanTitle = title.trim()
        if (cleanTitle.length < 3) {
            return Result.failure(IllegalArgumentException("Match title must be at least 3 characters"))
        }
        if (entryCoins < 0 || perKillCoins < 0 || booyahCoins <= 0) {
            return Result.failure(IllegalArgumentException("Check entry fee and prize coin amounts"))
        }
        if (maxPlayers !in 2..100) {
            return Result.failure(IllegalArgumentException("Max players must be between 2 and 100"))
        }
        val cleanRoomId = roomId.trim()
        val cleanRoomPass = roomPassword.trim()
        val roomChanged = cleanRoomId != existing.roomId || cleanRoomPass != existing.roomPassword
        val updated = existing.copy(
            category = category,
            title = cleanTitle,
            entryCoins = entryCoins,
            perKillCoins = perKillCoins,
            booyahCoins = booyahCoins,
            maxPlayers = maxPlayers,
            scheduleText = scheduleText.trim().ifBlank { status.label },
            status = status,
            roomId = cleanRoomId,
            roomPassword = cleanRoomPass,
            roomUpdatedAt = if (roomChanged && cleanRoomId.isNotBlank() && cleanRoomPass.isNotBlank()) {
                System.currentTimeMillis()
            } else {
                existing.roomUpdatedAt
            }
        )
        dao.updateTournament(updated)
        return Result.success("Updated $cleanTitle")
    }

    suspend fun adminDeleteTournament(tournamentId: String): Result<String> {
        val existing = dao.getTournamentById(tournamentId)
            ?: return Result.failure(IllegalStateException("Tournament not found"))
        dao.deleteTournamentAndRegistrations(tournamentId)
        return Result.success("Deleted ${existing.title}")
    }

    suspend fun adminAdjustUserCoins(userId: Long, newCoins: Int, reason: String): Result<String> {
        if (newCoins < 0) {
            return Result.failure(IllegalArgumentException("Wallet coins cannot be negative"))
        }
        val user = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("Player not found"))
        val delta = newCoins - user.walletCoins
        dao.setUserCoins(userId, newCoins)
        if (delta != 0) {
            val cleanReason = reason.trim().ifBlank { "Admin balance adjustment" }
            dao.insertTransaction(
                WalletTransactionEntity(
                    userId = user.id,
                    userPhone = user.phoneNumber,
                    userName = user.ffName,
                    type = if (delta > 0) TransactionType.PRIZE_WON else TransactionType.ENTRY_FEE,
                    amountCoins = kotlin.math.abs(delta),
                    status = RequestStatus.COMPLETED,
                    method = "Admin Adjustment",
                    details = cleanReason,
                    adminNote = "Adjusted by Admin ($newCoins Coins)"
                )
            )
        }
        return Result.success("Updated ${user.ffName}'s wallet to $newCoins Coins")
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

    suspend fun adminSaveQrPhotoFromUri(context: Context, uri: Uri): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: return@withContext Result.failure(IllegalStateException("Could not open selected image"))
                val decoded = inputStream.use { BitmapFactory.decodeStream(it) }
                    ?: return@withContext Result.failure(IllegalArgumentException("Selected file is not a valid image"))

                val maxDim = 900
                val scaled = if (decoded.width > maxDim || decoded.height > maxDim) {
                    val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height)
                    val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                // Clean up older QR images in filesDir
                context.filesDir.listFiles { file ->
                    file.name.startsWith("owner_qr_") && file.name.endsWith(".jpg")
                }?.forEach { it.delete() }

                val outFile = File(context.filesDir, "owner_qr_${System.currentTimeMillis()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                }
                scaled.recycle()

                val current = dao.getOwnerConfig() ?: OwnerConfigEntity(
                    adminKeySalt = SecurityUtils.DEFAULT_ADMIN_KEY_SALT,
                    adminKeyHash = SecurityUtils.DEFAULT_ADMIN_KEY_HASH
                )
                dao.upsertOwnerConfig(current.copy(qrImagePath = outFile.absolutePath))
                Result.success("QR Code photo uploaded & saved!")
            } catch (e: Exception) {
                Result.failure(IllegalStateException(e.message ?: "Failed to save QR photo"))
            }
        }
    }

    suspend fun adminClearQrPhoto(): Result<String> {
        val current = dao.getOwnerConfig() ?: return Result.success("Reset to auto-generated QR")
        if (current.qrImagePath.isNotBlank()) {
            runCatching { File(current.qrImagePath).delete() }
        }
        dao.upsertOwnerConfig(current.copy(qrImagePath = ""))
        return Result.success("Custom QR photo removed. Using auto-generated UPI QR.")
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
