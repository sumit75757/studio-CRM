package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CrmRepository
import com.example.data.model.Accessory
import com.example.data.model.ConvertInquiryPayload
import com.example.data.model.Inquiry
import com.example.data.model.Order
import com.example.data.model.Studio
import com.example.data.unwrapFirestoreMessage
import com.example.util.Calculations
import com.example.util.DashboardMetrics
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class CrmUiState(
    val isBootstrapping: Boolean = true,
    val studios: List<Studio> = emptyList(),
    val activeStudioId: String? = null,
    val pendingInvites: List<Studio> = emptyList(),
    val dismissedInviteIds: Set<String> = emptySet(),
    val inquiries: List<Inquiry> = emptyList(),
    val orders: List<Order> = emptyList(),
    val accessories: List<Accessory> = emptyList(),
    val isSyncingData: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val pendingConvertInquiry: ConvertInquiryPayload? = null,
    val isBusy: Boolean = false
) {
    val activeStudio: Studio?
        get() = studios.firstOrNull { it.id == activeStudioId } ?: studios.firstOrNull()

    val visibleInvites: List<Studio>
        get() = pendingInvites.filterNot { it.id in dismissedInviteIds }

    val dashboardMetrics: DashboardMetrics
        get() = Calculations.computeDashboardMetrics(inquiries, orders, accessories)
}

@OptIn(ExperimentalCoroutinesApi::class)
class CrmViewModel(
    private val repository: CrmRepository,
    private val currentUserId: String,
    private val currentUserEmail: String,
    private val isEmailVerified: Boolean
) : ViewModel() {

    private val _selectedStudioId = MutableStateFlow<String?>(null)
    private val _dismissedInviteIds = MutableStateFlow<Set<String>>(emptySet())
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    private val _pendingConvertInquiry = MutableStateFlow<ConvertInquiryPayload?>(null)
    private val _isBusy = MutableStateFlow(false)
    private val _isBootstrapping = MutableStateFlow(true)

    val studiosFlow: StateFlow<List<Studio>> = repository.observeMemberStudios(currentUserId)
        .catch { error ->
            if (handleStreamError("studios", error, "Failed to load studio workspaces.")) {
                emit(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val pendingInvitesFlow: StateFlow<List<Studio>> =
        if (isEmailVerified && currentUserEmail.isNotBlank()) {
            repository.observePendingStudioInvites(currentUserEmail.trim().lowercase(Locale.US))
                .catch { error ->
                    if (handleStreamError("invites", error, "Failed to check invitations.")) {
                        emit(emptyList())
                    }
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = emptyList()
                )
        } else {
            MutableStateFlow(emptyList<Studio>()).asStateFlow()
        }

    private val activeStudioIdFlow: StateFlow<String?> = combine(
        studiosFlow,
        _selectedStudioId
    ) { studios, selectedId ->
        studios.firstOrNull { it.id == selectedId }?.id ?: studios.firstOrNull()?.id
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = null
    )

    private val inquiriesFlow: StateFlow<List<Inquiry>> = activeStudioIdFlow
        .flatMapLatest { studioId ->
            if (studioId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeInquiries(studioId)
                .catch { error ->
                    if (handleStreamError("inquiries", error, "Failed to sync inquiries.")) {
                        emit(emptyList())
                    }
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val ordersFlow: StateFlow<List<Order>> = activeStudioIdFlow
        .flatMapLatest { studioId ->
            if (studioId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeOrders(studioId)
                .catch { error ->
                    if (handleStreamError("orders", error, "Failed to sync orders.")) {
                        emit(emptyList())
                    }
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val accessoriesFlow: StateFlow<List<Accessory>> = activeStudioIdFlow
        .flatMapLatest { studioId ->
            if (studioId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeAccessories(studioId)
                .catch { error ->
                    if (handleStreamError("accessories", error, "Failed to sync accessories.")) {
                        emit(emptyList())
                    }
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val collectionsState = combine(
        inquiriesFlow,
        ordersFlow,
        accessoriesFlow
    ) { inquiries, orders, accessories ->
        Triple(inquiries, orders, accessories)
    }

    private val metaState = combine(
        _errorMessage,
        _snackbarMessage,
        _pendingConvertInquiry,
        _isBusy,
        _dismissedInviteIds
    ) { err, snack, convert, busy, dismissed ->
        MetaBundle(err, snack, convert, busy, dismissed)
    }

    val uiState: StateFlow<CrmUiState> = combine(
        studiosFlow,
        activeStudioIdFlow,
        pendingInvitesFlow,
        collectionsState,
        combine(_isBootstrapping, metaState) { boot, meta -> boot to meta }
    ) { studios, activeStudioId, invites, cols, bootMeta ->
        val (bootstrapping, meta) = bootMeta
        CrmUiState(
            isBootstrapping = bootstrapping && studios.isEmpty(),
            studios = studios,
            activeStudioId = activeStudioId,
            pendingInvites = invites,
            dismissedInviteIds = meta.dismissed,
            inquiries = cols.first,
            orders = cols.second,
            accessories = cols.third,
            errorMessage = meta.errorMessage,
            snackbarMessage = meta.snackbarMessage,
            pendingConvertInquiry = meta.convertInquiry,
            isBusy = meta.isBusy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = CrmUiState()
    )

    init {
        bootstrapStudio()
    }

    fun bootstrapStudio() {
        viewModelScope.launch {
            _isBootstrapping.value = true
            _errorMessage.value = null
            repository.ensureDefaultStudio()
                .onSuccess { studio ->
                    if (_selectedStudioId.value == null) {
                        _selectedStudioId.value = studio.id
                    }
                }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Could not initialize studio workspace.")
                }
            _isBootstrapping.value = false
        }
    }

    fun selectStudio(studioId: String) {
        _selectedStudioId.value = studioId
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun dismissInvite(studioId: String) {
        _dismissedInviteIds.update { it + studioId }
    }

    fun queueConvertInquiry(payload: ConvertInquiryPayload) {
        _pendingConvertInquiry.value = payload
    }

    fun consumeConvertInquiry(): ConvertInquiryPayload? {
        val current = _pendingConvertInquiry.value
        _pendingConvertInquiry.value = null
        return current
    }

    // --- Team & Permissions ---

    fun inviteMember(email: String, onSuccess: () -> Unit = {}) {
        val studio = uiState.value.activeStudio ?: return
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            repository.inviteMemberByEmail(studio, email)
                .onSuccess {
                    _snackbarMessage.value = "Full-access invite sent to ${email.trim().lowercase(Locale.US)}"
                    onSuccess()
                }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Failed to send invite.")
                }
            _isBusy.value = false
        }
    }

    fun revokeInvite(email: String) {
        val studio = uiState.value.activeStudio ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.revokeInvite(studio, email)
                .onSuccess { _snackbarMessage.value = "Invite revoked for $email" }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Failed to revoke invite.")
                }
            _isBusy.value = false
        }
    }

    fun acceptInvite(studio: Studio) {
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            repository.acceptStudioInvite(studio)
                .onSuccess {
                    _selectedStudioId.value = studio.id
                    _snackbarMessage.value = "Joined ${studio.name} with full access!"
                }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Failed to join studio.")
                }
            _isBusy.value = false
        }
    }

    fun removeMember(index: Int) {
        val studio = uiState.value.activeStudio ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.removeMember(studio, index)
                .onSuccess { _snackbarMessage.value = "Team member removed." }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Failed to remove member.")
                }
            _isBusy.value = false
        }
    }

    fun renameStudio(newName: String, onSuccess: () -> Unit = {}) {
        val studioId = uiState.value.activeStudio?.id ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateStudioName(studioId, newName)
                .onSuccess {
                    _snackbarMessage.value = "Studio name updated."
                    onSuccess()
                }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Failed to rename studio.")
                }
            _isBusy.value = false
        }
    }

    // --- Inquiries ---

    fun saveInquiry(inquiry: Inquiry, onDone: () -> Unit) {
        val studioId = uiState.value.activeStudio?.id ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (inquiry.id.isBlank()) {
                repository.addInquiry(studioId, inquiry).map { Unit }
            } else {
                repository.updateInquiry(studioId, inquiry)
            }
            result
                .onSuccess {
                    _snackbarMessage.value = if (inquiry.id.isBlank()) "Inquiry added" else "Inquiry updated"
                    onDone()
                }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Failed to save inquiry.")
                }
            _isBusy.value = false
        }
    }

    fun deleteInquiry(inquiryId: String) {
        val studioId = uiState.value.activeStudio?.id ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteInquiry(studioId, inquiryId)
                .onSuccess { _snackbarMessage.value = "Inquiry deleted" }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Failed to delete inquiry.")
                }
            _isBusy.value = false
        }
    }

    // --- Orders ---

    fun saveOrder(order: Order, onDone: () -> Unit) {
        val studioId = uiState.value.activeStudio?.id ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (order.id.isBlank()) {
                repository.addOrder(studioId, order).map { Unit }
            } else {
                repository.updateOrder(studioId, order)
            }
            result
                .onSuccess {
                    _snackbarMessage.value = if (order.id.isBlank()) "Order created" else "Order updated"
                    onDone()
                }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Failed to save order.")
                }
            _isBusy.value = false
        }
    }

    fun toggleExpenseStatus(order: Order, expenseIndex: Int, onUpdated: (Order) -> Unit = {}) {
        val studioId = uiState.value.activeStudio?.id ?: return
        viewModelScope.launch {
            repository.toggleExpensePaymentStatus(studioId, order, expenseIndex)
                .onSuccess {
                    val updatedExpenses = order.expenses.mapIndexed { idx, exp ->
                        if (idx == expenseIndex) {
                            exp.copy(paymentStatus = if (exp.paymentStatus == "paid") "pending" else "paid")
                        } else exp
                    }
                    onUpdated(order.copy(expenses = updatedExpenses))
                }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Failed to update payout status.")
                }
        }
    }

    fun deleteOrder(orderId: String) {
        val studioId = uiState.value.activeStudio?.id ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteOrder(studioId, orderId)
                .onSuccess { _snackbarMessage.value = "Order deleted" }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Failed to delete order.")
                }
            _isBusy.value = false
        }
    }

    // --- Accessories ---

    fun saveAccessory(accessory: Accessory, onDone: () -> Unit) {
        val studioId = uiState.value.activeStudio?.id ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (accessory.id.isBlank()) {
                repository.addAccessory(studioId, accessory).map { Unit }
            } else {
                repository.updateAccessory(studioId, accessory)
            }
            result
                .onSuccess {
                    _snackbarMessage.value = if (accessory.id.isBlank()) "Accessory added" else "Accessory updated"
                    onDone()
                }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Failed to save accessory.")
                }
            _isBusy.value = false
        }
    }

    fun deleteAccessory(accessoryId: String) {
        val studioId = uiState.value.activeStudio?.id ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteAccessory(studioId, accessoryId)
                .onSuccess { _snackbarMessage.value = "Accessory deleted" }
                .onFailure { err ->
                    _errorMessage.value = unwrapFirestoreMessage(err, "Failed to delete accessory.")
                }
            _isBusy.value = false
        }
    }

    private fun handleStreamError(tag: String, error: Throwable, fallback: String): Boolean {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing $tag", fsErr ?: error)
        _errorMessage.value = unwrapFirestoreMessage(fsErr ?: error, fallback)
        return true
    }

    private data class MetaBundle(
        val errorMessage: String?,
        val snackbarMessage: String?,
        val convertInquiry: ConvertInquiryPayload?,
        val isBusy: Boolean,
        val dismissed: Set<String>
    )

    companion object {
        private const val TAG = "CrmViewModel"
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
