package com.example.data

import com.example.data.model.Accessory
import com.example.data.model.ExpenseItem
import com.example.data.model.Inquiry
import com.example.data.model.Order
import com.example.data.model.Studio
import com.example.util.Calculations
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class CrmRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Please sign in with Google to access studio data." }
        return uid
    }

    private fun currentVerifiedEmail(): String? {
        val user = auth.currentUser ?: return null
        val email = user.email?.trim()?.lowercase(Locale.US) ?: return null
        return if (user.isEmailVerified && email.isNotEmpty()) email else null
    }

    // --- Studios & Team Invites (Full Access) ---

    fun observeMemberStudios(userId: String): Flow<List<Studio>> = flow {
        require(userId.isNotBlank()) { "User ID required" }
        val path = "studios"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Studio::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePendingStudioInvites(verifiedEmail: String): Flow<List<Studio>> = flow {
        val normalized = verifiedEmail.trim().lowercase(Locale.US)
        if (normalized.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val uid = auth.currentUser?.uid ?: run {
            emit(emptyList())
            return@flow
        }
        val path = "studios"
        emitAll(
            db.collection(path)
                .whereArrayContains("pendingInviteEmails", normalized)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Studio::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { uid !in it.memberUids }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDefaultStudio(): Result<Studio> {
        val path = "studios"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email?.trim()?.lowercase(Locale.US).orEmpty()
            val existingSnap = db.collection(path)
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val existing = existingSnap.toObjects(
                Studio::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).minByOrNull { it.createdAt ?: Timestamp(0, 0) }
            if (existing != null) {
                return Result.success(existing)
            }

            // Use deterministic studio doc id so repeated cold starts never duplicate
            val studioId = "studio_${uid.take(24)}"
            val docRef = db.collection(path).document(studioId)
            val payload = mapOf(
                "name" to "Apt Aura Studio",
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "memberEmails" to if (email.isNotEmpty()) listOf(email) else emptyList(),
                "pendingInviteEmails" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val created = docRef.get().await()
                .toObject(Studio::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: Studio(
                    id = studioId,
                    name = "Apt Aura Studio",
                    ownerId = uid,
                    memberUids = listOf(uid),
                    memberEmails = if (email.isNotEmpty()) listOf(email) else emptyList(),
                    pendingInviteEmails = emptyList()
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun inviteMemberByEmail(studio: Studio, rawEmail: String): Result<Unit> {
        val path = "studios/${studio.id}"
        return try {
            requireUserId()
            val email = rawEmail.trim().lowercase(Locale.US)
            require(email.isNotBlank() && email.contains("@") && email.contains(".")) {
                "Enter a valid Google email address."
            }
            require(email !in studio.memberEmails.map { it.lowercase(Locale.US) }) {
                "$email already has full access to this studio."
            }
            require(email !in studio.pendingInviteEmails.map { it.lowercase(Locale.US) }) {
                "$email has already been invited."
            }
            require(studio.pendingInviteEmails.size < 25) {
                "Maximum of 25 pending invites reached."
            }

            val updatedInvites = (studio.pendingInviteEmails + email).distinct()
            db.collection("studios").document(studio.id).update(
                mapOf(
                    "pendingInviteEmails" to updatedInvites,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeInvite(studio: Studio, email: String): Result<Unit> {
        val path = "studios/${studio.id}"
        return try {
            requireUserId()
            val target = email.trim().lowercase(Locale.US)
            val updatedInvites = studio.pendingInviteEmails.filterNot { it.lowercase(Locale.US) == target }
            db.collection("studios").document(studio.id).update(
                mapOf(
                    "pendingInviteEmails" to updatedInvites,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptStudioInvite(studio: Studio): Result<Unit> {
        val path = "studios/${studio.id}"
        return try {
            val uid = requireUserId()
            val email = currentVerifiedEmail()
                ?: error("Your Google email must be verified to accept an invite.")
            require(email in studio.pendingInviteEmails.map { it.lowercase(Locale.US) }) {
                "Invite is no longer pending for $email."
            }
            val updatedMemberUids = (studio.memberUids + uid).distinct()
            val updatedMemberEmails = (studio.memberEmails + email).distinct()
            val updatedInvites = studio.pendingInviteEmails.filterNot { it.lowercase(Locale.US) == email }

            db.collection("studios").document(studio.id).update(
                mapOf(
                    "memberUids" to updatedMemberUids,
                    "memberEmails" to updatedMemberEmails,
                    "pendingInviteEmails" to updatedInvites,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeMember(studio: Studio, memberIndex: Int): Result<Unit> {
        val path = "studios/${studio.id}"
        return try {
            requireUserId()
            val targetUid = studio.memberUids.getOrNull(memberIndex)
                ?: error("Member not found.")
            require(targetUid != studio.ownerId) { "The studio owner cannot be removed." }

            val targetEmail = studio.memberEmails.getOrNull(memberIndex)
            val updatedUids = studio.memberUids.filterIndexed { i, _ -> i != memberIndex }
            val updatedEmails = if (targetEmail != null) {
                studio.memberEmails.filterIndexed { i, _ -> i != memberIndex }
            } else studio.memberEmails

            db.collection("studios").document(studio.id).update(
                mapOf(
                    "memberUids" to updatedUids,
                    "memberEmails" to updatedEmails,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudioName(studioId: String, name: String): Result<Unit> {
        val path = "studios/$studioId"
        return try {
            requireUserId()
            val trimmed = name.trim()
            require(trimmed.isNotEmpty() && trimmed.length <= 80) {
                "Studio name must be between 1 and 80 characters."
            }
            db.collection("studios").document(studioId).update(
                mapOf(
                    "name" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Inquiries CRUD ---

    fun observeInquiries(studioId: String): Flow<List<Inquiry>> = flow {
        val path = "studios/$studioId/inquiries"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Inquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addInquiry(studioId: String, inquiry: Inquiry): Result<String> {
        val path = "studios/$studioId/inquiries"
        return try {
            val uid = requireUserId()
            val clientName = inquiry.clientName.trim()
            val phone = inquiry.phone.trim()
            require(clientName.isNotEmpty() && clientName.length <= 120) { "Client name is required (max 120 chars)." }
            require(phone.isNotEmpty() && phone.length <= 40) { "Phone number is required (max 40 chars)." }

            val docRef = db.collection(path).document()
            val payload = mutableMapOf<String, Any?>(
                "clientName" to clientName,
                "phone" to phone,
                "eventType" to inquiry.eventType,
                "eventDate" to inquiry.eventDate.trim(),
                "description" to inquiry.description.trim().take(2000),
                "requirement" to inquiry.requirement.trim().take(2000),
                "estimatedBudget" to inquiry.estimatedBudget,
                "source" to inquiry.source.trim().take(120),
                "status" to inquiry.status,
                "closedReason" to if (inquiry.status == "closed-lost") inquiry.closedReason.trim().take(500) else "",
                "linkedOrderId" to inquiry.linkedOrderId,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInquiry(studioId: String, inquiry: Inquiry): Result<Unit> {
        val path = "studios/$studioId/inquiries/${inquiry.id}"
        return try {
            requireUserId()
            require(inquiry.id.isNotBlank()) { "Inquiry ID is required." }
            val clientName = inquiry.clientName.trim()
            val phone = inquiry.phone.trim()
            require(clientName.isNotEmpty() && clientName.length <= 120) { "Client name is required (max 120 chars)." }
            require(phone.isNotEmpty() && phone.length <= 40) { "Phone number is required (max 40 chars)." }

            val updates = mapOf<String, Any?>(
                "clientName" to clientName,
                "phone" to phone,
                "eventType" to inquiry.eventType,
                "eventDate" to inquiry.eventDate.trim(),
                "description" to inquiry.description.trim().take(2000),
                "requirement" to inquiry.requirement.trim().take(2000),
                "estimatedBudget" to inquiry.estimatedBudget,
                "source" to inquiry.source.trim().take(120),
                "status" to inquiry.status,
                "closedReason" to if (inquiry.status == "closed-lost") inquiry.closedReason.trim().take(500) else "",
                "linkedOrderId" to inquiry.linkedOrderId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInquiry(studioId: String, inquiryId: String): Result<Unit> {
        val path = "studios/$studioId/inquiries/$inquiryId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Orders CRUD ---

    fun observeOrders(studioId: String): Flow<List<Order>> = flow {
        val path = "studios/$studioId/orders"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    private fun normalizeExpenses(expenses: List<ExpenseItem>): List<Map<String, Any>> {
        return expenses.take(50).map { exp ->
            mapOf(
                "category" to exp.category.ifBlank { "Other" },
                "label" to exp.label.trim().take(120),
                "amount" to exp.amount.coerceAtLeast(0.0),
                "paidTo" to exp.paidTo.trim().take(120),
                "paidBy" to exp.paidBy.trim().ifBlank { "Studio Owner" }.take(120),
                "paymentStatus" to if (exp.paymentStatus == "paid") "paid" else "pending",
                "notes" to exp.notes.trim().take(500)
            )
        }
    }

    suspend fun addOrder(studioId: String, order: Order): Result<String> {
        val path = "studios/$studioId/orders"
        return try {
            val uid = requireUserId()
            val clientName = order.clientName.trim()
            require(clientName.isNotEmpty() && clientName.length <= 120) { "Client name is required (max 120 chars)." }
            require(order.totalOrderAmount >= 0.0) { "Total order amount cannot be negative." }

            val cleanExpenses = order.expenses.take(50).map {
                it.copy(
                    category = it.category.ifBlank { "Other" },
                    label = it.label.trim(),
                    amount = it.amount.coerceAtLeast(0.0),
                    paidTo = it.paidTo.trim(),
                    paidBy = it.paidBy.trim().ifBlank { "Studio Owner" },
                    paymentStatus = if (it.paymentStatus == "paid") "paid" else "pending",
                    notes = it.notes.trim()
                )
            }
            val totals = Calculations.calculateOrderTotals(
                totalOrderAmount = order.totalOrderAmount,
                amountReceived = order.amountReceived.coerceAtLeast(0.0),
                expenses = cleanExpenses
            )

            val docRef = db.collection(path).document()
            val payload = mapOf<String, Any>(
                "linkedInquiryId" to order.linkedInquiryId,
                "clientName" to clientName,
                "eventType" to order.eventType,
                "eventDate" to order.eventDate.trim(),
                "orderStatus" to order.orderStatus,
                "totalOrderAmount" to totals.totalOrderAmount,
                "amountReceived" to totals.amountReceived,
                "balanceDue" to totals.balanceDue,
                "totalExpenses" to totals.totalExpenses,
                "netProfit" to totals.netProfit,
                "expenses" to normalizeExpenses(cleanExpenses),
                "notes" to order.notes.trim().take(2000),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(docRef, payload)
            if (order.linkedInquiryId.isNotBlank()) {
                val inquiryRef = db.document("studios/$studioId/inquiries/${order.linkedInquiryId}")
                batch.update(
                    inquiryRef,
                    mapOf(
                        "linkedOrderId" to docRef.id,
                        "status" to "closed-won",
                        "closedReason" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrder(studioId: String, order: Order): Result<Unit> {
        val path = "studios/$studioId/orders/${order.id}"
        return try {
            requireUserId()
            require(order.id.isNotBlank()) { "Order ID is required." }
            val clientName = order.clientName.trim()
            require(clientName.isNotEmpty() && clientName.length <= 120) { "Client name is required (max 120 chars)." }
            require(order.totalOrderAmount >= 0.0) { "Total order amount cannot be negative." }

            val cleanExpenses = order.expenses.take(50).map {
                it.copy(
                    category = it.category.ifBlank { "Other" },
                    label = it.label.trim(),
                    amount = it.amount.coerceAtLeast(0.0),
                    paidTo = it.paidTo.trim(),
                    paidBy = it.paidBy.trim().ifBlank { "Studio Owner" },
                    paymentStatus = if (it.paymentStatus == "paid") "paid" else "pending",
                    notes = it.notes.trim()
                )
            }
            val totals = Calculations.calculateOrderTotals(
                totalOrderAmount = order.totalOrderAmount,
                amountReceived = order.amountReceived.coerceAtLeast(0.0),
                expenses = cleanExpenses
            )

            val updates = mapOf<String, Any>(
                "linkedInquiryId" to order.linkedInquiryId,
                "clientName" to clientName,
                "eventType" to order.eventType,
                "eventDate" to order.eventDate.trim(),
                "orderStatus" to order.orderStatus,
                "totalOrderAmount" to totals.totalOrderAmount,
                "amountReceived" to totals.amountReceived,
                "balanceDue" to totals.balanceDue,
                "totalExpenses" to totals.totalExpenses,
                "netProfit" to totals.netProfit,
                "expenses" to normalizeExpenses(cleanExpenses),
                "notes" to order.notes.trim().take(2000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleExpensePaymentStatus(
        studioId: String,
        order: Order,
        expenseIndex: Int
    ): Result<Unit> {
        val updatedExpenses = order.expenses.mapIndexed { idx, exp ->
            if (idx == expenseIndex) {
                exp.copy(paymentStatus = if (exp.paymentStatus == "paid") "pending" else "paid")
            } else exp
        }
        return updateOrder(studioId, order.copy(expenses = updatedExpenses))
    }

    suspend fun deleteOrder(studioId: String, orderId: String): Result<Unit> {
        val path = "studios/$studioId/orders/$orderId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Accessories CRUD ---

    fun observeAccessories(studioId: String): Flow<List<Accessory>> = flow {
        val path = "studios/$studioId/accessories"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Accessory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addAccessory(studioId: String, accessory: Accessory): Result<String> {
        val path = "studios/$studioId/accessories"
        return try {
            val uid = requireUserId()
            val itemName = accessory.item.trim()
            require(itemName.isNotEmpty() && itemName.length <= 150) { "Item name is required (max 150 chars)." }
            require(accessory.amount >= 0.0) { "Amount cannot be negative." }

            val docRef = db.collection(path).document()
            val payload = mapOf<String, Any>(
                "item" to itemName,
                "category" to accessory.category,
                "amount" to accessory.amount,
                "vendor" to accessory.vendor.trim().take(150),
                "purchaseDate" to accessory.purchaseDate.trim(),
                "notes" to accessory.notes.trim().take(1000),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAccessory(studioId: String, accessory: Accessory): Result<Unit> {
        val path = "studios/$studioId/accessories/${accessory.id}"
        return try {
            requireUserId()
            require(accessory.id.isNotBlank()) { "Accessory ID is required." }
            val itemName = accessory.item.trim()
            require(itemName.isNotEmpty() && itemName.length <= 150) { "Item name is required (max 150 chars)." }
            require(accessory.amount >= 0.0) { "Amount cannot be negative." }

            val updates = mapOf<String, Any>(
                "item" to itemName,
                "category" to accessory.category,
                "amount" to accessory.amount,
                "vendor" to accessory.vendor.trim().take(150),
                "purchaseDate" to accessory.purchaseDate.trim(),
                "notes" to accessory.notes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccessory(studioId: String, accessoryId: String): Result<Unit> {
        val path = "studios/$studioId/accessories/$accessoryId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
