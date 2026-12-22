package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object CrmEnums {
    val EVENT_TYPES = listOf(
        "Wedding",
        "Pre-Wedding",
        "Birthday",
        "Corporate",
        "Maternity",
        "Other"
    )

    val INQUIRY_STATUSES = listOf(
        StatusOption("open", "Open"),
        StatusOption("closed-won", "Closed-Won"),
        StatusOption("closed-lost", "Closed-Lost")
    )

    val ORDER_STATUSES = listOf(
        StatusOption("pending", "Pending"),
        StatusOption("confirmed", "Confirmed"),
        StatusOption("cancelled", "Cancelled")
    )

    val EXPENSE_CATEGORIES = listOf(
        "Photographer",
        "Cinematographer",
        "Editor",
        "Album/Print",
        "Travel",
        "Assistant",
        "Other"
    )

    val ACCESSORY_CATEGORIES = listOf(
        "Camera Gear",
        "Lighting",
        "Props",
        "Backdrop",
        "Storage",
        "Other"
    )

    val PAYMENT_STATUSES = listOf(
        StatusOption("pending", "Pending"),
        StatusOption("paid", "Paid")
    )
}

data class StatusOption(
    val value: String,
    val label: String
)

@Keep
@IgnoreExtraProperties
data class Studio(
    @DocumentId val id: String = "",
    val name: String = "Apt Aura Studio",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val memberEmails: List<String> = emptyList(),
    val pendingInviteEmails: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Inquiry(
    @DocumentId val id: String = "",
    val clientName: String = "",
    val phone: String = "",
    val eventType: String = "Wedding",
    val eventDate: String = "",
    val description: String = "",
    val requirement: String = "",
    val estimatedBudget: Double? = null,
    val source: String = "",
    val status: String = "open",
    val closedReason: String = "",
    val linkedOrderId: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseItem(
    val category: String = "Photographer",
    val label: String = "",
    val amount: Double = 0.0,
    val paidTo: String = "",
    val paidBy: String = "Studio Owner",
    val paymentStatus: String = "pending",
    val notes: String = ""
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val linkedInquiryId: String = "",
    val clientName: String = "",
    val eventType: String = "Wedding",
    val eventDate: String = "",
    val orderStatus: String = "pending",
    val totalOrderAmount: Double = 0.0,
    val amountReceived: Double = 0.0,
    val balanceDue: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val netProfit: Double = 0.0,
    val expenses: List<ExpenseItem> = emptyList(),
    val notes: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Accessory(
    @DocumentId val id: String = "",
    val item: String = "",
    val category: String = "Camera Gear",
    val amount: Double = 0.0,
    val vendor: String = "",
    val purchaseDate: String = "",
    val notes: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ConvertInquiryPayload(
    val id: String,
    val clientName: String,
    val eventType: String,
    val eventDate: String
)
