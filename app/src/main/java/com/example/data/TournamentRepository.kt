package com.example.data

import android.content.Context
import android.net.Uri
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class UserProfileSnapshot(
    val isLoaded: Boolean = false,
    val user: FirestoreUser? = null
)

class TournamentRepository(
    private val context: Context,
    private val sessionPreferences: SessionPreferences,
    private val notificationHelper: NotificationHelper
) {
    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "india903172@gmail.com"
        private const val COL_USERS = "users"
        private const val COL_TOURNAMENTS = "tournaments"
        private const val COL_REGISTRATIONS = "registrations"
        private const val COL_TRANSACTIONS = "wallet_transactions"
        private const val COL_NOTIFICATIONS = "notifications"
        private const val COL_APP_CONFIG = "app_config"
        private const val COL_ADMINS = "admins"
        private const val DOC_PAYMENT = "payment"
        private const val DOC_ADMIN_SECRET = "admin_secret"
    }

    private val auth: FirebaseAuth = Firebase.auth
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )
    private val authRefreshTrigger = MutableStateFlow(0)

    val authUserFlow: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.combine(authRefreshTrigger) { user, _ -> user }

    fun refreshAuth() {
        authRefreshTrigger.value += 1
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val isAdminFlow: Flow<Boolean> = authUserFlow.flatMapLatest { user ->
        if (user == null) {
            flowOf(false)
        } else if (user.isEmailVerified && user.email == BOOTSTRAP_ADMIN_EMAIL) {
            flowOf(true)
        } else {
            callbackFlow {
                val reg = db.collection(COL_ADMINS).document(user.uid)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            handleFirestoreError(error, OperationType.GET, "$COL_ADMINS/${user.uid}")
                            trySend(false)
                        } else {
                            trySend(snap?.exists() == true)
                        }
                    }
                awaitClose { reg.remove() }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserSnapshotFlow: Flow<UserProfileSnapshot> = authUserFlow.flatMapLatest { user ->
        if (user == null) {
            flowOf(UserProfileSnapshot(isLoaded = true, user = null))
        } else {
            callbackFlow {
                val reg = db.collection(COL_USERS).document(user.uid)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            handleFirestoreError(error, OperationType.GET, "$COL_USERS/${user.uid}")
                            trySend(UserProfileSnapshot(isLoaded = true, user = null))
                        } else {
                            val parsed = snap?.takeIf { it.exists() }?.toObject(
                                FirestoreUser::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                            trySend(UserProfileSnapshot(isLoaded = true, user = parsed))
                        }
                    }
                awaitClose { reg.remove() }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rawTournamentsFlow: Flow<List<FirestoreTournament>> = authUserFlow.flatMapLatest { user ->
        if (user == null) {
            flowOf(emptyList())
        } else {
            callbackFlow {
                val reg = db.collection(COL_TOURNAMENTS)
                    .orderBy("sortOrder", Query.Direction.ASCENDING)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            handleFirestoreError(error, OperationType.LIST, COL_TOURNAMENTS)
                            trySend(emptyList())
                        } else {
                            val list = snap?.documents?.mapNotNull { doc ->
                                doc.toObject(
                                    FirestoreTournament::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                )
                            }.orEmpty()
                            trySend(list)
                        }
                    }
                awaitClose { reg.remove() }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val allRegistrationsFlow: Flow<List<FirestoreRegistration>> = combine(authUserFlow, isAdminFlow) { user, isAdmin ->
        user?.uid to isAdmin
    }.flatMapLatest { (uid, isAdmin) ->
        if (uid == null) {
            flowOf(emptyList())
        } else {
            callbackFlow {
                val query = if (isAdmin) {
                    db.collection(COL_REGISTRATIONS)
                } else {
                    db.collection(COL_REGISTRATIONS).whereEqualTo("userId", uid)
                }
                val reg = query.addSnapshotListener { snap, error ->
                    if (error != null) {
                        handleFirestoreError(error, OperationType.LIST, COL_REGISTRATIONS)
                        trySend(emptyList())
                    } else {
                        val list = snap?.documents?.mapNotNull { doc ->
                            doc.toObject(
                                FirestoreRegistration::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }.orEmpty()
                        trySend(list)
                    }
                }
                awaitClose { reg.remove() }
            }
        }
    }

    val tournamentsFlow: Flow<List<TournamentUiModel>> = combine(
        rawTournamentsFlow,
        allRegistrationsFlow,
        authUserFlow
    ) { tournaments, registrations, authUser ->
        val uid = authUser?.uid
        val regByTournament = registrations.groupBy { it.tournamentId }
        tournaments.map { t ->
            val regs = regByTournament[t.id].orEmpty()
            val joined = uid != null && regs.any { it.userId == uid }
            TournamentUiModel(
                tournament = t,
                joinedCount = maxOf(t.joinedCountInt, regs.size),
                isJoined = joined
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val userTransactionsFlow: Flow<List<FirestoreTransaction>> = authUserFlow.flatMapLatest { user ->
        if (user == null) {
            flowOf(emptyList())
        } else {
            callbackFlow {
                val reg = db.collection(COL_TRANSACTIONS)
                    .whereEqualTo("userId", user.uid)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            handleFirestoreError(error, OperationType.LIST, COL_TRANSACTIONS)
                            trySend(emptyList())
                        } else {
                            val list = snap?.documents?.mapNotNull { doc ->
                                doc.toObject(
                                    FirestoreTransaction::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                )
                            }.orEmpty()
                                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                            trySend(list)
                        }
                    }
                awaitClose { reg.remove() }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rawNotificationsFlow: Flow<List<FirestoreNotification>> = authUserFlow.flatMapLatest { user ->
        if (user == null) {
            flowOf(emptyList())
        } else {
            val broadcastFlow = callbackFlow {
                val reg = db.collection(COL_NOTIFICATIONS)
                    .whereEqualTo("broadcast", true)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            handleFirestoreError(error, OperationType.LIST, COL_NOTIFICATIONS)
                            trySend(emptyList())
                        } else {
                            val list = snap?.documents?.mapNotNull { doc ->
                                doc.toObject(
                                    FirestoreNotification::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                )
                            }.orEmpty()
                            trySend(list)
                        }
                    }
                awaitClose { reg.remove() }
            }
            val personalFlow = callbackFlow {
                val reg = db.collection(COL_NOTIFICATIONS)
                    .whereEqualTo("userId", user.uid)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            handleFirestoreError(error, OperationType.LIST, COL_NOTIFICATIONS)
                            trySend(emptyList())
                        } else {
                            val list = snap?.documents?.mapNotNull { doc ->
                                doc.toObject(
                                    FirestoreNotification::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                )
                            }.orEmpty()
                            trySend(list)
                        }
                    }
                awaitClose { reg.remove() }
            }
            combine(broadcastFlow, personalFlow) { broadcasts, personal ->
                (broadcasts + personal)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAtMs }
            }
        }
    }

    val notificationsFlow: Flow<List<NotificationUiModel>> = combine(
        rawNotificationsFlow,
        sessionPreferences.lastNotifReadAtMs
    ) { items, lastReadMs ->
        items.map { notif ->
            NotificationUiModel(
                notification = notif,
                isRead = notif.createdAtMs <= lastReadMs
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val paymentConfigFlow: Flow<FirestorePaymentConfig?> = authUserFlow.flatMapLatest { user ->
        if (user == null) {
            flowOf(null)
        } else {
            callbackFlow {
                val reg = db.collection(COL_APP_CONFIG).document(DOC_PAYMENT)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            handleFirestoreError(error, OperationType.GET, "$COL_APP_CONFIG/$DOC_PAYMENT")
                            trySend(null)
                        } else {
                            val parsed = snap?.takeIf { it.exists() }?.toObject(
                                FirestorePaymentConfig::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                            trySend(parsed)
                        }
                    }
                awaitClose { reg.remove() }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val allUsersFlow: Flow<List<FirestoreUser>> = isAdminFlow.flatMapLatest { isAdmin ->
        if (!isAdmin) {
            flowOf(emptyList())
        } else {
            callbackFlow {
                val reg = db.collection(COL_USERS)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            handleFirestoreError(error, OperationType.LIST, COL_USERS)
                            trySend(emptyList())
                        } else {
                            val list = snap?.documents?.mapNotNull { doc ->
                                doc.toObject(
                                    FirestoreUser::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                )
                            }.orEmpty()
                                .sortedBy { it.ffName.lowercase() }
                            trySend(list)
                        }
                    }
                awaitClose { reg.remove() }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val allTransactionsFlow: Flow<List<FirestoreTransaction>> = isAdminFlow.flatMapLatest { isAdmin ->
        if (!isAdmin) {
            flowOf(emptyList())
        } else {
            callbackFlow {
                val reg = db.collection(COL_TRANSACTIONS)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            handleFirestoreError(error, OperationType.LIST, COL_TRANSACTIONS)
                            trySend(emptyList())
                        } else {
                            val list = snap?.documents?.mapNotNull { doc ->
                                doc.toObject(
                                    FirestoreTransaction::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                )
                            }.orEmpty()
                                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                            trySend(list)
                        }
                    }
                awaitClose { reg.remove() }
            }
        }
    }

    suspend fun seedDefaultsIfAdmin() {
        val user = auth.currentUser ?: return
        try {
            val paymentRef = db.collection(COL_APP_CONFIG).document(DOC_PAYMENT)
            val paymentSnap = paymentRef.get().await()
            if (!paymentSnap.exists()) {
                val paymentMap = mapOf(
                    "upiId" to "ffarena.owner@okaxis",
                    "merchantName" to "Free Fire Tournament",
                    "qrSeed" to "TIGER-ARENA-QR-001",
                    "qrImageBase64" to "",
                    "globalJoiningEnabled" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                paymentRef.set(paymentMap).await()
            }

            val tournamentsSnap = db.collection(COL_TOURNAMENTS).limit(1).get().await()
            if (tournamentsSnap.isEmpty) {
                val batch = db.batch()
                defaultTournamentSeedSpecs().forEach { spec ->
                    val docRef = db.collection(COL_TOURNAMENTS).document(spec.id)
                    batch.set(docRef, spec.toCreateMap())
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COL_TOURNAMENTS (seed by ${user.uid})")
        }
    }

    suspend fun saveUserProfile(
        phoneRaw: String,
        ffUidRaw: String,
        ffNameRaw: String
    ): Result<FirestoreUser> {
        val firebaseUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in with Google first"))
        val phone = normalizePhone(phoneRaw)
        val ffUid = ffUidRaw.trim()
        val ffName = ffNameRaw.trim()

        if (phone.length != 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit phone number"))
        }
        if (ffUid.length !in 5..30 || !ffUid.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Enter a valid numeric Free Fire UID"))
        }
        if (ffName.length !in 2..50) {
            return Result.failure(IllegalArgumentException("Enter your Free Fire in-game name"))
        }

        val uid = firebaseUser.uid
        val email = firebaseUser.email.orEmpty()
        val userRef = db.collection(COL_USERS).document(uid)

        return try {
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val createMap = mapOf(
                    "userId" to uid,
                    "email" to email,
                    "phoneNumber" to phone,
                    "ffUid" to ffUid,
                    "ffName" to ffName,
                    "walletCoins" to 0L,
                    "totalAddedCoins" to 0L,
                    "totalWinningsCoins" to 0L,
                    "profileCompleted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(createMap).await()
            } else {
                val updateMap = mapOf(
                    "email" to email,
                    "phoneNumber" to phone,
                    "ffUid" to ffUid,
                    "ffName" to ffName,
                    "profileCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.update(updateMap).await()
            }
            val updated = userRef.get().await().toObject(
                FirestoreUser::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: FirestoreUser(
                id = uid,
                userId = uid,
                email = email,
                phoneNumber = phone,
                ffUid = ffUid,
                ffName = ffName,
                profileCompleted = true
            )
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COL_USERS/$uid")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to save profile"))
        }
    }

    suspend fun joinTournament(tournamentId: String): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in first"))
        val tRef = db.collection(COL_TOURNAMENTS).document(tournamentId)
        val uRef = db.collection(COL_USERS).document(uid)
        val regId = "${tournamentId}_$uid"
        val rRef = db.collection(COL_REGISTRATIONS).document(regId)
        val payRef = db.collection(COL_APP_CONFIG).document(DOC_PAYMENT)
        val txRef = db.collection(COL_TRANSACTIONS).document()

        return try {
            val joinedTitle = db.runTransaction { transaction ->
                val tSnap = transaction.get(tRef)
                val uSnap = transaction.get(uRef)
                val rSnap = transaction.get(rRef)
                val paySnap = transaction.get(payRef)

                val tournament = tSnap.toObject(FirestoreTournament::class.java)
                    ?: throw IllegalStateException("Tournament not found")
                val user = uSnap.toObject(FirestoreUser::class.java)
                    ?: throw IllegalStateException("Complete your profile first")
                val paymentCfg = paySnap.takeIf { it.exists() }?.toObject(FirestorePaymentConfig::class.java)

                if (paymentCfg?.globalJoiningEnabled == false || !tournament.joiningEnabled) {
                    throw IllegalStateException("Joining is currently paused by Admin")
                }
                if (tournament.statusEnum == TournamentStatus.COMPLETED) {
                    throw IllegalStateException("This match is already completed")
                }
                if (rSnap.exists()) {
                    throw IllegalStateException("You have already joined ${tournament.title}")
                }
                if (tournament.joinedCount >= tournament.maxPlayers) {
                    throw IllegalStateException("Match slots are full (${tournament.maxPlayers}/${tournament.maxPlayers})")
                }
                if (user.walletCoins < tournament.entryCoins) {
                    throw IllegalStateException("Insufficient coins! Need ${tournament.entryCoins} Coins (Available: ${user.walletCoins}).")
                }

                val regMap = mapOf(
                    "tournamentId" to tournamentId,
                    "userId" to uid,
                    "playerName" to user.ffName,
                    "playerFfUid" to user.ffUid,
                    "playerPhone" to user.phoneNumber,
                    "paymentMethod" to "WALLET",
                    "utrRef" to "",
                    "joinedAt" to FieldValue.serverTimestamp()
                )
                transaction.set(rRef, regMap)

                transaction.update(
                    tRef,
                    mapOf(
                        "joinedCount" to tournament.joinedCount + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (tournament.entryCoins > 0L) {
                    transaction.update(
                        uRef,
                        mapOf(
                            "walletCoins" to user.walletCoins - tournament.entryCoins,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val txMap = mapOf(
                        "userId" to uid,
                        "userPhone" to user.phoneNumber,
                        "userName" to user.ffName,
                        "type" to TransactionType.ENTRY_FEE.name,
                        "amountCoins" to tournament.entryCoins,
                        "status" to RequestStatus.COMPLETED.name,
                        "method" to tournament.categoryEnum.displayName,
                        "details" to "Joined ${tournament.title}",
                        "adminNote" to "",
                        "tournamentId" to tournamentId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    transaction.set(txRef, txMap)
                }

                tournament.title
            }.await()

            Result.success("Joined $joinedTitle! Room ID & Password will arrive in Alerts.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COL_REGISTRATIONS/$regId")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Could not join tournament"))
        }
    }

    suspend fun submitAddCoinsRequest(
        user: FirestoreUser,
        amountCoins: Int,
        utrRef: String,
        ownerUpiId: String
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in first"))
        if (amountCoins < 10) {
            return Result.failure(IllegalArgumentException("Minimum add is 10 Coins (₹10)"))
        }
        val cleanRef = utrRef.trim()
        if (cleanRef.length < 4) {
            return Result.failure(IllegalArgumentException("Enter your UPI Transaction / UTR Reference ID"))
        }
        val txRef = db.collection(COL_TRANSACTIONS).document()
        val txMap = mapOf(
            "userId" to uid,
            "userPhone" to user.phoneNumber,
            "userName" to user.ffName,
            "type" to TransactionType.ADD_COINS.name,
            "amountCoins" to amountCoins.toLong(),
            "status" to RequestStatus.PENDING.name,
            "method" to "UPI / QR",
            "details" to "UTR: $cleanRef (To ${ownerUpiId.ifBlank { "Owner UPI" }})".take(250),
            "adminNote" to "Waiting for Admin verification",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            txRef.set(txMap).await()
            Result.success("Add Coins request ($amountCoins Coins) sent! Owner will approve shortly.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "$COL_TRANSACTIONS/${txRef.id}")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to submit Add Coins request"))
        }
    }

    suspend fun submitWithdrawRequest(
        amountCoins: Int,
        method: String,
        destination: String
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in first"))
        if (amountCoins < 50) {
            return Result.failure(IllegalArgumentException("Minimum withdraw is 50 Coins (₹50)"))
        }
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

        val uRef = db.collection(COL_USERS).document(uid)
        val txRef = db.collection(COL_TRANSACTIONS).document()

        return try {
            db.runTransaction { transaction ->
                val userSnap = transaction.get(uRef)
                val user = userSnap.toObject(FirestoreUser::class.java)
                    ?: throw IllegalStateException("Profile not found")
                if (user.walletCoins < amountCoins) {
                    throw IllegalStateException("Insufficient wallet balance (${user.walletCoins} Coins)")
                }
                transaction.update(
                    uRef,
                    mapOf(
                        "walletCoins" to user.walletCoins - amountCoins.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val txMap = mapOf(
                    "userId" to uid,
                    "userPhone" to user.phoneNumber,
                    "userName" to user.ffName,
                    "type" to TransactionType.WITHDRAW.name,
                    "amountCoins" to amountCoins.toLong(),
                    "status" to RequestStatus.PENDING.name,
                    "method" to method.take(60),
                    "details" to cleanDest.take(250),
                    "adminNote" to "Approval within 24 hours",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                transaction.set(txRef, txMap)
            }.await()
            Result.success("Withdraw request ($amountCoins Coins) submitted! Approval within 24 hours.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COL_TRANSACTIONS/${txRef.id}")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Withdrawal request failed"))
        }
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
        val tRef = db.collection(COL_TOURNAMENTS).document(tournamentId)
        val notifRef = db.collection(COL_NOTIFICATIONS).document()

        return try {
            val titleAndCat = db.runTransaction { transaction ->
                val snap = transaction.get(tRef)
                val existing = snap.toObject(FirestoreTournament::class.java)
                    ?: throw IllegalStateException("Tournament not found")

                transaction.update(
                    tRef,
                    mapOf(
                        "roomId" to cleanRoomId.take(40),
                        "roomPassword" to cleanPass.take(40),
                        "status" to status.name,
                        "scheduleText" to (if (status == TournamentStatus.UPCOMING) "Upcoming 8 PM" else status.label).take(60),
                        "roomUpdatedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val notifMap = mapOf(
                    "tournamentId" to tournamentId,
                    "title" to "Room ID & Password Live: ${existing.title}".take(120),
                    "message" to "Mode: ${existing.categoryEnum.displayName} (Solo) • Map: ${existing.mapName}. Join before match starts!".take(500),
                    "roomId" to cleanRoomId.take(40),
                    "roomPassword" to cleanPass.take(40),
                    "broadcast" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                transaction.set(notifRef, notifMap)
                existing.title to existing.categoryEnum.displayName
            }.await()

            val pushed = notificationHelper.sendRoomPushNotification(
                tournamentTitle = "${titleAndCat.second} • ${titleAndCat.first}",
                roomId = cleanRoomId,
                roomPassword = cleanPass
            )
            val pushNote = if (pushed) "Push alert sent!" else "Saved to Firestore inbox!"
            Result.success("Room published for ${titleAndCat.first}. $pushNote")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COL_TOURNAMENTS/$tournamentId")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to publish room"))
        }
    }

    suspend fun adminResetRoomToUpcoming(tournamentId: String): Result<String> {
        val tRef = db.collection(COL_TOURNAMENTS).document(tournamentId)
        return try {
            val snap = tRef.get().await()
            val existing = snap.toObject(FirestoreTournament::class.java)
                ?: return Result.failure(IllegalStateException("Tournament not found"))
            tRef.update(
                mapOf(
                    "roomId" to "",
                    "roomPassword" to "",
                    "status" to TournamentStatus.UPCOMING.name,
                    "scheduleText" to "Upcoming 8 PM",
                    "roomUpdatedAt" to null,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("${existing.title} reset to Upcoming 8 PM")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_TOURNAMENTS/$tournamentId")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to reset room"))
        }
    }

    suspend fun adminCreateTournament(
        category: TournamentCategory,
        title: String,
        mapName: String,
        entryCoins: Int,
        perKillCoins: Int,
        booyahCoins: Int,
        maxPlayers: Int,
        scheduleText: String,
        status: TournamentStatus,
        joiningEnabled: Boolean,
        roomId: String = "",
        roomPassword: String = ""
    ): Result<String> {
        val cleanTitle = title.trim()
        val cleanMap = mapName.trim().ifBlank { "Bermuda" }
        if (cleanTitle.length < 2) {
            return Result.failure(IllegalArgumentException("Match title must be at least 2 characters"))
        }
        if (entryCoins < 0 || perKillCoins < 0 || booyahCoins < 0) {
            return Result.failure(IllegalArgumentException("Check entry fee and prize coin amounts"))
        }
        if (maxPlayers !in 2..100) {
            return Result.failure(IllegalArgumentException("Max players must be between 2 and 100"))
        }

        val docRef = db.collection(COL_TOURNAMENTS).document("t_${System.currentTimeMillis()}")
        val cleanSchedule = scheduleText.trim().ifBlank { status.label }.take(60)
        val cleanRoomId = roomId.trim().take(40)
        val cleanRoomPass = roomPassword.trim().take(40)
        val hasRoom = cleanRoomId.isNotBlank() && cleanRoomPass.isNotBlank()

        val data = mutableMapOf<String, Any>(
            "category" to category.name,
            "title" to cleanTitle.take(80),
            "mapName" to cleanMap.take(40),
            "entryCoins" to entryCoins.toLong(),
            "perKillCoins" to perKillCoins.toLong(),
            "booyahCoins" to booyahCoins.toLong(),
            "maxPlayers" to maxPlayers.toLong(),
            "joinedCount" to 0L,
            "scheduleText" to cleanSchedule,
            "status" to status.name,
            "joiningEnabled" to joiningEnabled,
            "roomId" to cleanRoomId,
            "roomPassword" to cleanRoomPass,
            "sortOrder" to ((System.currentTimeMillis() / 1000L) % 9000L + 100L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (hasRoom) {
            data["roomUpdatedAt"] = FieldValue.serverTimestamp()
        }

        return try {
            docRef.set(data).await()
            Result.success("Created tournament: $cleanTitle")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "$COL_TOURNAMENTS/${docRef.id}")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to create tournament"))
        }
    }

    suspend fun adminUpdateTournament(
        tournamentId: String,
        category: TournamentCategory,
        title: String,
        mapName: String,
        entryCoins: Int,
        perKillCoins: Int,
        booyahCoins: Int,
        maxPlayers: Int,
        scheduleText: String,
        status: TournamentStatus,
        joiningEnabled: Boolean,
        roomId: String,
        roomPassword: String
    ): Result<String> {
        val cleanTitle = title.trim()
        val cleanMap = mapName.trim().ifBlank { "Bermuda" }
        if (cleanTitle.length < 2) {
            return Result.failure(IllegalArgumentException("Match title must be at least 2 characters"))
        }
        if (entryCoins < 0 || perKillCoins < 0 || booyahCoins < 0) {
            return Result.failure(IllegalArgumentException("Check entry fee and prize coin amounts"))
        }
        if (maxPlayers !in 2..100) {
            return Result.failure(IllegalArgumentException("Max players must be between 2 and 100"))
        }

        val tRef = db.collection(COL_TOURNAMENTS).document(tournamentId)
        return try {
            val snap = tRef.get().await()
            val existing = snap.toObject(FirestoreTournament::class.java)
                ?: return Result.failure(IllegalStateException("Tournament not found"))
            val safeMaxPlayers = maxOf(maxPlayers.toLong(), existing.joinedCount)
            val cleanRoomId = roomId.trim().take(40)
            val cleanRoomPass = roomPassword.trim().take(40)
            val roomChanged = cleanRoomId != existing.roomId || cleanRoomPass != existing.roomPassword

            val updateMap = mutableMapOf<String, Any>(
                "category" to category.name,
                "title" to cleanTitle.take(80),
                "mapName" to cleanMap.take(40),
                "entryCoins" to entryCoins.toLong(),
                "perKillCoins" to perKillCoins.toLong(),
                "booyahCoins" to booyahCoins.toLong(),
                "maxPlayers" to safeMaxPlayers,
                "scheduleText" to scheduleText.trim().ifBlank { status.label }.take(60),
                "status" to status.name,
                "joiningEnabled" to joiningEnabled,
                "roomId" to cleanRoomId,
                "roomPassword" to cleanRoomPass,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (roomChanged && cleanRoomId.isNotBlank() && cleanRoomPass.isNotBlank()) {
                updateMap["roomUpdatedAt"] = FieldValue.serverTimestamp()
            }

            tRef.update(updateMap).await()
            Result.success("Updated $cleanTitle")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_TOURNAMENTS/$tournamentId")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to update tournament"))
        }
    }

    suspend fun adminToggleTournamentJoining(tournamentId: String, enabled: Boolean): Result<String> {
        val tRef = db.collection(COL_TOURNAMENTS).document(tournamentId)
        return try {
            tRef.update(
                mapOf(
                    "joiningEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(if (enabled) "Match joining enabled" else "Match joining paused")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_TOURNAMENTS/$tournamentId")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to toggle joining"))
        }
    }

    suspend fun adminDeleteTournament(tournamentId: String): Result<String> {
        val tRef = db.collection(COL_TOURNAMENTS).document(tournamentId)
        return try {
            val snap = tRef.get().await()
            val existing = snap.toObject(FirestoreTournament::class.java)
                ?: return Result.failure(IllegalStateException("Tournament not found"))
            val regsSnap = db.collection(COL_REGISTRATIONS)
                .whereEqualTo("tournamentId", tournamentId)
                .get()
                .await()

            val batch = db.batch()
            batch.delete(tRef)
            regsSnap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success("Deleted ${existing.title}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "$COL_TOURNAMENTS/$tournamentId")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to delete tournament"))
        }
    }

    suspend fun adminApproveAddCoins(txId: String): Result<String> {
        val txRef = db.collection(COL_TRANSACTIONS).document(txId)
        val notifRef = db.collection(COL_NOTIFICATIONS).document()
        return try {
            val info = db.runTransaction { transaction ->
                val txSnap = transaction.get(txRef)
                val tx = txSnap.toObject(FirestoreTransaction::class.java)
                    ?: throw IllegalStateException("Transaction not found")
                if (tx.statusEnum != RequestStatus.PENDING) {
                    throw IllegalStateException("Transaction already processed")
                }
                val uRef = db.collection(COL_USERS).document(tx.userId)
                val uSnap = transaction.get(uRef)
                val user = uSnap.toObject(FirestoreUser::class.java)
                    ?: throw IllegalStateException("User not found")

                transaction.update(
                    txRef,
                    mapOf(
                        "status" to RequestStatus.APPROVED.name,
                        "adminNote" to "Approved & Credited by Admin",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    uRef,
                    mapOf(
                        "walletCoins" to user.walletCoins + tx.amountCoins,
                        "totalAddedCoins" to user.totalAddedCoins + tx.amountCoins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to tx.userId,
                        "title" to "Coins Credited (+${tx.amountCoins})",
                        "message" to "${tx.amountCoins} Coins (₹${tx.amountCoins}) added to your wallet.",
                        "roomId" to "",
                        "roomPassword" to "",
                        "broadcast" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.amountCoinsInt to tx.userName
            }.await()
            Result.success("Approved ${info.first} Coins for ${info.second}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_TRANSACTIONS/$txId")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to approve Add Coins"))
        }
    }

    suspend fun adminRejectAddCoins(txId: String, reason: String): Result<String> {
        val txRef = db.collection(COL_TRANSACTIONS).document(txId)
        return try {
            txRef.update(
                mapOf(
                    "status" to RequestStatus.REJECTED.name,
                    "adminNote" to reason.trim().ifBlank { "Rejected by Admin" }.take(250),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Add Coins request rejected")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_TRANSACTIONS/$txId")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to reject request"))
        }
    }

    suspend fun adminApproveWithdraw(txId: String, payoutNote: String): Result<String> {
        val txRef = db.collection(COL_TRANSACTIONS).document(txId)
        val notifRef = db.collection(COL_NOTIFICATIONS).document()
        return try {
            val tx = db.runTransaction { transaction ->
                val txSnap = transaction.get(txRef)
                val parsed = txSnap.toObject(FirestoreTransaction::class.java)
                    ?: throw IllegalStateException("Withdrawal not found")
                if (parsed.statusEnum != RequestStatus.PENDING) {
                    throw IllegalStateException("Already processed")
                }
                val cleanNote = payoutNote.trim().ifBlank { "Paid by Admin" }.take(250)
                transaction.update(
                    txRef,
                    mapOf(
                        "status" to RequestStatus.APPROVED.name,
                        "adminNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to parsed.userId,
                        "title" to "Withdrawal Approved (${parsed.amountCoins} Coins)",
                        "message" to "${parsed.method}: $cleanNote".take(500),
                        "roomId" to "",
                        "roomPassword" to "",
                        "broadcast" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                parsed
            }.await()
            Result.success("Withdrawal approved for ${tx.userName}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_TRANSACTIONS/$txId")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to approve withdrawal"))
        }
    }

    suspend fun adminRejectWithdraw(txId: String, reason: String): Result<String> {
        val txRef = db.collection(COL_TRANSACTIONS).document(txId)
        return try {
            db.runTransaction { transaction ->
                val txSnap = transaction.get(txRef)
                val tx = txSnap.toObject(FirestoreTransaction::class.java)
                    ?: throw IllegalStateException("Withdrawal not found")
                if (tx.statusEnum != RequestStatus.PENDING) {
                    throw IllegalStateException("Already processed")
                }
                val uRef = db.collection(COL_USERS).document(tx.userId)
                val uSnap = transaction.get(uRef)
                val user = uSnap.toObject(FirestoreUser::class.java)
                    ?: throw IllegalStateException("User not found")

                transaction.update(
                    txRef,
                    mapOf(
                        "status" to RequestStatus.REJECTED.name,
                        "adminNote" to reason.trim().ifBlank { "Rejected & Refunded" }.take(250),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    uRef,
                    mapOf(
                        "walletCoins" to user.walletCoins + tx.amountCoins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success("Withdrawal rejected and coins refunded")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_TRANSACTIONS/$txId")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to reject withdrawal"))
        }
    }

    suspend fun adminAwardPrizeByPhone(
        phoneRaw: String,
        coins: Int,
        tournamentTitle: String,
        reason: String
    ): Result<String> {
        val phone = normalizePhone(phoneRaw)
        if (phone.length != 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit player phone number"))
        }
        if (coins <= 0) {
            return Result.failure(IllegalArgumentException("Prize coins must be greater than 0"))
        }

        return try {
            val usersSnap = db.collection(COL_USERS)
                .whereEqualTo("phoneNumber", phone)
                .limit(1)
                .get()
                .await()
            val userDoc = usersSnap.documents.firstOrNull()
                ?: return Result.failure(IllegalStateException("No player found with phone $phone"))

            val uRef = userDoc.reference
            val txRef = db.collection(COL_TRANSACTIONS).document()
            val notifRef = db.collection(COL_NOTIFICATIONS).document()
            val cleanTitle = tournamentTitle.trim().ifBlank { "Tournament Match" }
            val details = "$cleanTitle — ${reason.trim().ifBlank { "Kill / Booyah Prize" }}".take(250)

            val playerName = db.runTransaction { transaction ->
                val snap = transaction.get(uRef)
                val user = snap.toObject(FirestoreUser::class.java)
                    ?: throw IllegalStateException("Player not found")

                transaction.update(
                    uRef,
                    mapOf(
                        "walletCoins" to user.walletCoins + coins.toLong(),
                        "totalWinningsCoins" to user.totalWinningsCoins + coins.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    txRef,
                    mapOf(
                        "userId" to user.userId,
                        "userPhone" to user.phoneNumber,
                        "userName" to user.ffName,
                        "type" to TransactionType.PRIZE_WON.name,
                        "amountCoins" to coins.toLong(),
                        "status" to RequestStatus.COMPLETED.name,
                        "method" to "Tournament Prize",
                        "details" to details,
                        "adminNote" to "Prize credited by Admin",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to user.userId,
                        "title" to "Prize Won: +$coins Coins!".take(120),
                        "message" to "Congrats ${user.ffName}! You won $coins Coins in $details.".take(500),
                        "roomId" to "",
                        "roomPassword" to "",
                        "broadcast" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                user.ffName
            }.await()

            Result.success("Credited $coins Prize Coins to $playerName ($phone)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, COL_USERS)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to award prize"))
        }
    }

    suspend fun adminAdjustUserCoins(userId: String, newCoins: Int, reason: String): Result<String> {
        if (newCoins < 0) {
            return Result.failure(IllegalArgumentException("Wallet coins cannot be negative"))
        }
        val uRef = db.collection(COL_USERS).document(userId)
        val txRef = db.collection(COL_TRANSACTIONS).document()
        return try {
            val playerName = db.runTransaction { transaction ->
                val snap = transaction.get(uRef)
                val user = snap.toObject(FirestoreUser::class.java)
                    ?: throw IllegalStateException("Player not found")
                val delta = newCoins.toLong() - user.walletCoins
                transaction.update(
                    uRef,
                    mapOf(
                        "walletCoins" to newCoins.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (delta != 0L) {
                    val cleanReason = reason.trim().ifBlank { "Admin balance adjustment" }.take(250)
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to user.userId,
                            "userPhone" to user.phoneNumber,
                            "userName" to user.ffName,
                            "type" to if (delta > 0L) TransactionType.PRIZE_WON.name else TransactionType.ENTRY_FEE.name,
                            "amountCoins" to kotlin.math.abs(delta),
                            "status" to RequestStatus.COMPLETED.name,
                            "method" to "Admin Adjustment",
                            "details" to cleanReason,
                            "adminNote" to "Adjusted by Admin ($newCoins Coins)",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                user.ffName
            }.await()
            Result.success("Updated $playerName's wallet to $newCoins Coins")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_USERS/$userId")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to update wallet coins"))
        }
    }

    suspend fun adminUpdateOwnerPaymentConfig(
        upiId: String,
        merchantName: String,
        qrSeed: String,
        globalJoiningEnabled: Boolean
    ): Result<String> {
        val cleanUpi = upiId.trim()
        if (cleanUpi.length < 3 || !cleanUpi.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. name@upi)"))
        }
        val payRef = db.collection(COL_APP_CONFIG).document(DOC_PAYMENT)
        return try {
            val snap = payRef.get().await()
            val current = snap.takeIf { it.exists() }?.toObject(FirestorePaymentConfig::class.java)
            val data = mapOf(
                "upiId" to cleanUpi.take(100),
                "merchantName" to merchantName.trim().ifBlank { "Free Fire Tournament" }.take(80),
                "qrSeed" to qrSeed.trim().ifBlank { current?.qrSeed ?: "TIGER-ARENA-QR-001" }.take(100),
                "qrImageBase64" to (current?.qrImageBase64 ?: ""),
                "globalJoiningEnabled" to globalJoiningEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            payRef.set(data).await()
            Result.success("Owner UPI, QR & joining settings saved to Firestore!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COL_APP_CONFIG/$DOC_PAYMENT")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to save UPI settings"))
        }
    }

    suspend fun adminSaveQrPhotoFromUri(uri: Uri): Result<String> {
        val encodedResult = withContext(Dispatchers.IO) {
            QrImageUtils.encodeUriToBase64(context, uri)
        }
        val encoded = encodedResult.getOrElse { return Result.failure(it) }
        val payRef = db.collection(COL_APP_CONFIG).document(DOC_PAYMENT)
        return try {
            val snap = payRef.get().await()
            val current = snap.takeIf { it.exists() }?.toObject(FirestorePaymentConfig::class.java)
                ?: FirestorePaymentConfig()
            val data = mapOf(
                "upiId" to current.upiId.ifBlank { "ffarena.owner@okaxis" }.take(100),
                "merchantName" to current.merchantName.ifBlank { "Free Fire Tournament" }.take(80),
                "qrSeed" to current.qrSeed.take(100),
                "qrImageBase64" to encoded,
                "globalJoiningEnabled" to current.globalJoiningEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            payRef.set(data).await()
            Result.success("QR Code photo uploaded & synced live to all players!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COL_APP_CONFIG/$DOC_PAYMENT")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to upload QR photo"))
        }
    }

    suspend fun adminClearQrPhoto(): Result<String> {
        val payRef = db.collection(COL_APP_CONFIG).document(DOC_PAYMENT)
        return try {
            val snap = payRef.get().await()
            val current = snap.takeIf { it.exists() }?.toObject(FirestorePaymentConfig::class.java)
                ?: FirestorePaymentConfig()
            val data = mapOf(
                "upiId" to current.upiId.ifBlank { "ffarena.owner@okaxis" }.take(100),
                "merchantName" to current.merchantName.ifBlank { "Free Fire Tournament" }.take(80),
                "qrSeed" to current.qrSeed.take(100),
                "qrImageBase64" to "",
                "globalJoiningEnabled" to current.globalJoiningEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            payRef.set(data).await()
            Result.success("Custom QR photo removed. Using auto-generated UPI QR.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COL_APP_CONFIG/$DOC_PAYMENT")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to reset QR photo"))
        }
    }

    suspend fun adminSendBroadcastNotification(title: String, message: String): Result<String> {
        val cleanTitle = title.trim()
        val cleanMessage = message.trim()
        if (cleanTitle.length < 2 || cleanMessage.length < 2) {
            return Result.failure(IllegalArgumentException("Enter both alert title and message"))
        }
        val notifRef = db.collection(COL_NOTIFICATIONS).document()
        return try {
            notifRef.set(
                mapOf(
                    "title" to cleanTitle.take(120),
                    "message" to cleanMessage.take(500),
                    "roomId" to "",
                    "roomPassword" to "",
                    "broadcast" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            notificationHelper.sendGeneralPushNotification(cleanTitle, cleanMessage)
            Result.success("Broadcast alert sent to all players!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "$COL_NOTIFICATIONS/${notifRef.id}")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to send broadcast"))
        }
    }

    suspend fun markNotificationsRead(notifications: List<NotificationUiModel>) {
        val latest = notifications.maxOfOrNull { it.notification.createdAtMs } ?: System.currentTimeMillis()
        if (latest > 0L) {
            sessionPreferences.setLastNotifReadAtMs(latest)
        }
    }

    suspend fun notifyLocalForNewAlerts(notifications: List<NotificationUiModel>) {
        if (notifications.isEmpty() || !notificationHelper.hasNotificationPermission()) return
        val latest = notifications.maxByOrNull { it.notification.createdAtMs } ?: return
        val notif = latest.notification
        if (notif.createdAtMs <= 0L) return
        val lastShown = sessionPreferences.lastPushShownAtMs.first()
        if (notif.createdAtMs > lastShown) {
            sessionPreferences.setLastPushShownAtMs(notif.createdAtMs)
            if (notif.roomId.isNotBlank() && notif.roomPassword.isNotBlank()) {
                notificationHelper.sendRoomPushNotification(notif.title, notif.roomId, notif.roomPassword)
            } else {
                notificationHelper.sendGeneralPushNotification(notif.title, notif.message)
            }
        }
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

    private data class TournamentSeedSpec(
        val id: String,
        val category: TournamentCategory,
        val title: String,
        val mapName: String,
        val entryCoins: Int,
        val perKillCoins: Int,
        val booyahCoins: Int,
        val sortOrder: Int
    ) {
        fun toCreateMap(): Map<String, Any> = mapOf(
            "category" to category.name,
            "title" to title,
            "mapName" to mapName,
            "entryCoins" to entryCoins.toLong(),
            "perKillCoins" to perKillCoins.toLong(),
            "booyahCoins" to booyahCoins.toLong(),
            "maxPlayers" to 30L,
            "joinedCount" to 0L,
            "scheduleText" to "Upcoming 8 PM",
            "status" to TournamentStatus.UPCOMING.name,
            "joiningEnabled" to true,
            "roomId" to "",
            "roomPassword" to "",
            "sortOrder" to sortOrder.toLong(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun defaultTournamentSeedSpecs(): List<TournamentSeedSpec> = listOf(
        TournamentSeedSpec("br_10", TournamentCategory.BATTLE_ROYALE, "BR Solo Match #1", "Bermuda", 10, 5, 50, 1),
        TournamentSeedSpec("br_12", TournamentCategory.BATTLE_ROYALE, "BR Solo Match #2", "Purgatory", 12, 6, 60, 2),
        TournamentSeedSpec("br_16", TournamentCategory.BATTLE_ROYALE, "BR Solo Match #3", "Kalahari", 16, 8, 80, 3),
        TournamentSeedSpec("br_20", TournamentCategory.BATTLE_ROYALE, "BR Solo Match #4", "Bermuda", 20, 10, 100, 4),
        TournamentSeedSpec("lw_10", TournamentCategory.LONE_WOLF, "Lone Wolf #1", "Iron Cage", 10, 0, 15, 5),
        TournamentSeedSpec("lw_8", TournamentCategory.LONE_WOLF, "Lone Wolf #2", "Iron Cage", 8, 0, 12, 6),
        TournamentSeedSpec("lw_14", TournamentCategory.LONE_WOLF, "Lone Wolf #3", "Iron Cage", 14, 0, 21, 7),
        TournamentSeedSpec("lw_20", TournamentCategory.LONE_WOLF, "Lone Wolf #4", "Iron Cage", 20, 0, 30, 8),
        TournamentSeedSpec("cl_10", TournamentCategory.CRAFTLAND, "Craftland #1", "1v1 Custom", 10, 0, 15, 9),
        TournamentSeedSpec("cl_8", TournamentCategory.CRAFTLAND, "Craftland #2", "1v1 Custom", 8, 0, 12, 10),
        TournamentSeedSpec("cl_14", TournamentCategory.CRAFTLAND, "Craftland #3", "1v1 Custom", 14, 0, 21, 11),
        TournamentSeedSpec("cl_20", TournamentCategory.CRAFTLAND, "Craftland #4", "1v1 Custom", 20, 0, 30, 12)
    )
}
