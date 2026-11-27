package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirestorePaymentConfig
import com.example.data.FirestoreRegistration
import com.example.data.FirestoreTransaction
import com.example.data.FirestoreUser
import com.example.data.NotificationHelper
import com.example.data.NotificationUiModel
import com.example.data.SessionPreferences
import com.example.data.TournamentCategory
import com.example.data.TournamentRepository
import com.example.data.TournamentStatus
import com.example.data.TournamentUiModel
import com.example.data.UserProfileSnapshot
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiFeedback {
    data class Success(val message: String) : UiFeedback
    data class Error(val message: String) : UiFeedback
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TournamentRepository

    init {
        val prefs = SessionPreferences(application)
        val notifHelper = NotificationHelper(application)
        repository = TournamentRepository(application, prefs, notifHelper)
    }

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableSharedFlow<UiFeedback>(extraBufferCapacity = 4)
    val feedback = _feedback.asSharedFlow()

    val authUser: StateFlow<FirebaseUser?> = repository.authUserFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isAdmin: StateFlow<Boolean> = repository.isAdminFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val userProfileSnapshot: StateFlow<UserProfileSnapshot> = repository.currentUserSnapshotFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfileSnapshot(isLoaded = false, user = null))

    val tournaments: StateFlow<List<TournamentUiModel>> = repository.tournamentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userTransactions: StateFlow<List<FirestoreTransaction>> = repository.userTransactionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationUiModel>> = repository.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentConfig: StateFlow<FirestorePaymentConfig?> = repository.paymentConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allUsers: StateFlow<List<FirestoreUser>> = repository.allUsersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<FirestoreTransaction>> = repository.allTransactionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRegistrations: StateFlow<List<FirestoreRegistration>> = repository.allRegistrationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            isAdmin.collectLatest { admin ->
                if (admin) {
                    repository.seedDefaultsIfAdmin()
                }
            }
        }
        viewModelScope.launch {
            notifications.collectLatest { items ->
                repository.notifyLocalForNewAlerts(items)
            }
        }
    }

    fun refreshAuth() {
        repository.refreshAuth()
    }

    fun hasNotificationPermission(): Boolean = repository.hasNotificationPermission()

    fun saveUserProfile(phone: String, ffUid: String, ffName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveUserProfile(phone, ffUid, ffName)
            _isBusy.value = false
            res.fold(
                onSuccess = { user ->
                    _feedback.tryEmit(UiFeedback.Success("Welcome ${user.ffName}! Cloud profile synced."))
                },
                onFailure = { err ->
                    _feedback.tryEmit(UiFeedback.Error(err.message ?: "Failed to save profile"))
                }
            )
        }
    }

    fun joinTournament(tournamentId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.joinTournament(tournamentId)
            _isBusy.value = false
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Could not join match")) }
            )
        }
    }

    fun submitAddCoins(amountCoins: Int, utrRef: String) {
        val user = userProfileSnapshot.value.user ?: run {
            _feedback.tryEmit(UiFeedback.Error("Please complete your profile first"))
            return
        }
        val upiId = paymentConfig.value?.upiId.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitAddCoinsRequest(user, amountCoins, utrRef, upiId)
            _isBusy.value = false
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Request failed")) }
            )
        }
    }

    fun submitWithdraw(amountCoins: Int, method: String, destination: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitWithdrawRequest(amountCoins, method, destination)
            _isBusy.value = false
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Withdraw failed")) }
            )
        }
    }

    fun markNotificationsRead(items: List<NotificationUiModel>) {
        viewModelScope.launch {
            repository.markNotificationsRead(items)
        }
    }

    fun adminPublishRoom(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        status: TournamentStatus
    ) {
        viewModelScope.launch {
            val res = repository.adminPublishRoom(tournamentId, roomId, roomPassword, status)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Failed to publish room")) }
            )
        }
    }

    fun adminResetRoom(tournamentId: String) {
        viewModelScope.launch {
            val res = repository.adminResetRoomToUpcoming(tournamentId)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Failed to reset room")) }
            )
        }
    }

    fun adminCreateTournament(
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
    ) {
        viewModelScope.launch {
            val res = repository.adminCreateTournament(
                category = category,
                title = title,
                mapName = mapName,
                entryCoins = entryCoins,
                perKillCoins = perKillCoins,
                booyahCoins = booyahCoins,
                maxPlayers = maxPlayers,
                scheduleText = scheduleText,
                status = status,
                joiningEnabled = joiningEnabled,
                roomId = roomId,
                roomPassword = roomPassword
            )
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Create failed")) }
            )
        }
    }

    fun adminUpdateTournament(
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
    ) {
        viewModelScope.launch {
            val res = repository.adminUpdateTournament(
                tournamentId = tournamentId,
                category = category,
                title = title,
                mapName = mapName,
                entryCoins = entryCoins,
                perKillCoins = perKillCoins,
                booyahCoins = booyahCoins,
                maxPlayers = maxPlayers,
                scheduleText = scheduleText,
                status = status,
                joiningEnabled = joiningEnabled,
                roomId = roomId,
                roomPassword = roomPassword
            )
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Update failed")) }
            )
        }
    }

    fun adminToggleTournamentJoining(tournamentId: String, enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.adminToggleTournamentJoining(tournamentId, enabled)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Toggle failed")) }
            )
        }
    }

    fun adminDeleteTournament(tournamentId: String) {
        viewModelScope.launch {
            val res = repository.adminDeleteTournament(tournamentId)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Delete failed")) }
            )
        }
    }

    fun adminApproveAddCoins(txId: String) {
        viewModelScope.launch {
            val res = repository.adminApproveAddCoins(txId)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Action failed")) }
            )
        }
    }

    fun adminRejectAddCoins(txId: String, reason: String) {
        viewModelScope.launch {
            val res = repository.adminRejectAddCoins(txId, reason)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Action failed")) }
            )
        }
    }

    fun adminApproveWithdraw(txId: String, payoutNote: String) {
        viewModelScope.launch {
            val res = repository.adminApproveWithdraw(txId, payoutNote)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Action failed")) }
            )
        }
    }

    fun adminRejectWithdraw(txId: String, reason: String) {
        viewModelScope.launch {
            val res = repository.adminRejectWithdraw(txId, reason)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Action failed")) }
            )
        }
    }

    fun adminAwardPrize(phone: String, coins: Int, tournamentTitle: String, reason: String) {
        viewModelScope.launch {
            val res = repository.adminAwardPrizeByPhone(phone, coins, tournamentTitle, reason)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Award failed")) }
            )
        }
    }

    fun adminAdjustUserCoins(userId: String, newCoins: Int, reason: String) {
        viewModelScope.launch {
            val res = repository.adminAdjustUserCoins(userId, newCoins, reason)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Coin update failed")) }
            )
        }
    }

    fun adminUpdatePaymentConfig(
        upiId: String,
        merchantName: String,
        qrSeed: String,
        globalJoiningEnabled: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.adminUpdateOwnerPaymentConfig(
                upiId = upiId,
                merchantName = merchantName,
                qrSeed = qrSeed,
                globalJoiningEnabled = globalJoiningEnabled
            )
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Update failed")) }
            )
        }
    }

    fun adminUploadQrPhoto(uri: Uri) {
        viewModelScope.launch {
            val res = repository.adminSaveQrPhotoFromUri(uri)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "QR upload failed")) }
            )
        }
    }

    fun adminClearQrPhoto() {
        viewModelScope.launch {
            val res = repository.adminClearQrPhoto()
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Reset failed")) }
            )
        }
    }

    fun adminSendBroadcast(title: String, message: String) {
        viewModelScope.launch {
            val res = repository.adminSendBroadcastNotification(title, message)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Broadcast failed")) }
            )
        }
    }
}
