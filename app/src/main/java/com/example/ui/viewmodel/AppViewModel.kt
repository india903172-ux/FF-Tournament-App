package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppNotificationEntity
import com.example.data.NotificationHelper
import com.example.data.OwnerConfigEntity
import com.example.data.RegistrationEntity
import com.example.data.SessionPreferences
import com.example.data.TournamentCategory
import com.example.data.TournamentRepository
import com.example.data.TournamentStatus
import com.example.data.TournamentUiModel
import com.example.data.UserEntity
import com.example.data.WalletTransactionEntity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiFeedback {
    data class Success(val message: String) : UiFeedback
    data class Error(val message: String) : UiFeedback
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TournamentRepository

    init {
        val db = AppDatabase.getInstance(application)
        val prefs = SessionPreferences(application)
        val notifHelper = NotificationHelper(application)
        repository = TournamentRepository(db.tournamentDao(), prefs, notifHelper)
        viewModelScope.launch {
            repository.ensureSeeded()
            _isReady.value = true
        }
    }

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _feedback = MutableSharedFlow<UiFeedback>(extraBufferCapacity = 4)
    val feedback = _feedback.asSharedFlow()

    val currentUser: StateFlow<UserEntity?> = repository.currentUserFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val tournaments: StateFlow<List<TournamentUiModel>> = repository.tournamentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userTransactions: StateFlow<List<WalletTransactionEntity>> = repository.userTransactionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<AppNotificationEntity>> = repository.userNotificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ownerConfig: StateFlow<OwnerConfigEntity?> = repository.ownerConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allUsers: StateFlow<List<UserEntity>> = repository.allUsersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<WalletTransactionEntity>> = repository.allTransactionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRegistrations: StateFlow<List<RegistrationEntity>> = repository.allRegistrationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun hasNotificationPermission(): Boolean = repository.hasNotificationPermission()

    fun signUp(phone: String, password: String, ffUid: String, ffName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.signUp(phone, password, ffUid, ffName)
            _isBusy.value = false
            res.fold(
                onSuccess = { user ->
                    _feedback.tryEmit(UiFeedback.Success("Welcome ${user.ffName}! Account created with 0 Coins."))
                },
                onFailure = { err ->
                    _feedback.tryEmit(UiFeedback.Error(err.message ?: "Sign up failed"))
                }
            )
        }
    }

    fun login(phone: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.login(phone, password)
            _isBusy.value = false
            res.fold(
                onSuccess = { user ->
                    _feedback.tryEmit(UiFeedback.Success("Logged in as ${user.ffName}"))
                },
                onFailure = { err ->
                    _feedback.tryEmit(UiFeedback.Error(err.message ?: "Login failed"))
                }
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _feedback.tryEmit(UiFeedback.Success("Logged out"))
        }
    }

    fun joinTournament(tournamentId: String) {
        val user = currentUser.value ?: run {
            _feedback.tryEmit(UiFeedback.Error("Please log in first"))
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.joinTournament(tournamentId, user.id)
            _isBusy.value = false
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Could not join match")) }
            )
        }
    }

    fun submitAddCoins(amountCoins: Int, utrRef: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitAddCoinsRequest(user, amountCoins, utrRef)
            _isBusy.value = false
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Request failed")) }
            )
        }
    }

    fun submitWithdraw(amountCoins: Int, method: String, destination: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitWithdrawRequest(user.id, amountCoins, method, destination)
            _isBusy.value = false
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Withdraw failed")) }
            )
        }
    }

    fun markNotificationsRead() {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.markNotificationsRead(user.id)
        }
    }

    fun unlockAdmin(inputKey: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val valid = repository.verifyAdminKey(inputKey)
            if (valid) {
                _isAdminUnlocked.value = true
                _feedback.tryEmit(UiFeedback.Success("Admin Panel unlocked"))
                onSuccess()
            } else {
                _feedback.tryEmit(UiFeedback.Error("Invalid Admin Panel Control Key"))
            }
        }
    }

    fun lockAdmin() {
        _isAdminUnlocked.value = false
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

    fun adminApproveAddCoins(txId: Long) {
        viewModelScope.launch {
            val res = repository.adminApproveAddCoins(txId)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Action failed")) }
            )
        }
    }

    fun adminRejectAddCoins(txId: Long, reason: String) {
        viewModelScope.launch {
            val res = repository.adminRejectAddCoins(txId, reason)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Action failed")) }
            )
        }
    }

    fun adminApproveWithdraw(txId: Long, payoutNote: String) {
        viewModelScope.launch {
            val res = repository.adminApproveWithdraw(txId, payoutNote)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Action failed")) }
            )
        }
    }

    fun adminRejectWithdraw(txId: Long, reason: String) {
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

    fun adminCreateTournament(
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
    ) {
        viewModelScope.launch {
            val res = repository.adminCreateTournament(
                category = category,
                title = title,
                entryCoins = entryCoins,
                perKillCoins = perKillCoins,
                booyahCoins = booyahCoins,
                maxPlayers = maxPlayers,
                scheduleText = scheduleText,
                status = status,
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
        entryCoins: Int,
        perKillCoins: Int,
        booyahCoins: Int,
        maxPlayers: Int,
        scheduleText: String,
        status: TournamentStatus,
        roomId: String,
        roomPassword: String
    ) {
        viewModelScope.launch {
            val res = repository.adminUpdateTournament(
                tournamentId = tournamentId,
                category = category,
                title = title,
                entryCoins = entryCoins,
                perKillCoins = perKillCoins,
                booyahCoins = booyahCoins,
                maxPlayers = maxPlayers,
                scheduleText = scheduleText,
                status = status,
                roomId = roomId,
                roomPassword = roomPassword
            )
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Update failed")) }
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

    fun adminAdjustUserCoins(userId: Long, newCoins: Int, reason: String) {
        viewModelScope.launch {
            val res = repository.adminAdjustUserCoins(userId, newCoins, reason)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Coin update failed")) }
            )
        }
    }

    fun adminUpdatePaymentConfig(upiId: String, merchantName: String, qrSeed: String) {
        viewModelScope.launch {
            val res = repository.adminUpdateOwnerPaymentConfig(upiId, merchantName, qrSeed)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Update failed")) }
            )
        }
    }

    fun adminUploadQrPhoto(uri: Uri) {
        viewModelScope.launch {
            val res = repository.adminSaveQrPhotoFromUri(getApplication(), uri)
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

    fun adminChangeControlKey(newKey: String) {
        viewModelScope.launch {
            val res = repository.adminChangeControlKey(newKey)
            res.fold(
                onSuccess = { msg -> _feedback.tryEmit(UiFeedback.Success(msg)) },
                onFailure = { err -> _feedback.tryEmit(UiFeedback.Error(err.message ?: "Update failed")) }
            )
        }
    }
}
