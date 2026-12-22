package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConvertInquiryPayload
import com.example.data.model.CrmEnums
import com.example.data.model.ExpenseItem
import com.example.data.model.Order
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelectField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterChipPill
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.StudioCard
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber700
import com.example.ui.theme.Amber900
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose700
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate500
import com.example.ui.theme.Terracotta50
import com.example.ui.theme.Terracotta200
import com.example.ui.theme.Terracotta900
import com.example.util.Calculations
import com.example.util.Formatters

@Composable
fun OrdersScreen(
    orders: List<Order>,
    isBusy: Boolean,
    pendingConvertInquiry: ConvertInquiryPayload?,
    onConsumeConvertInquiry: () -> ConvertInquiryPayload?,
    onSaveOrder: (Order, () -> Unit) -> Unit,
    onToggleExpenseStatus: (Order, Int, (Order) -> Unit) -> Unit,
    onDeleteOrder: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var formOpen by remember { mutableStateOf(false) }
    var editingOrder by remember { mutableStateOf<Order?>(null) }
    var detailOrder by remember { mutableStateOf<Order?>(null) }
    var deleteTarget by remember { mutableStateOf<Order?>(null) }

    LaunchedEffect(pendingConvertInquiry) {
        if (pendingConvertInquiry != null) {
            val payload = onConsumeConvertInquiry()
            if (payload != null) {
                editingOrder = Order(
                    id = "",
                    linkedInquiryId = payload.id,
                    clientName = payload.clientName,
                    eventType = payload.eventType,
                    eventDate = payload.eventDate.ifBlank { Formatters.todayInputDate() },
                    orderStatus = "pending"
                )
                formOpen = true
            }
        }
    }

    val filtered = remember(orders, search, statusFilter) {
        val q = search.trim().lowercase()
        orders.filter { ord ->
            (statusFilter == "all" || ord.orderStatus == statusFilter) &&
                (q.isEmpty() || ord.clientName.lowercase().contains(q))
        }
    }

    val confirmedCount = remember(orders) { orders.count { it.orderStatus == "confirmed" } }
    val pendingCount = remember(orders) { orders.count { it.orderStatus == "pending" } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.orders_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "$confirmedCount confirmed • $pendingCount pending",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingOrder = null
                        formOpen = true
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("new_order_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.new_order))
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(stringResource(R.string.search_client_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_orders_input")
            )
        }

        // Status filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipPill("All", statusFilter == "all", { statusFilter = "all" })
                CrmEnums.ORDER_STATUSES.forEach { st ->
                    FilterChipPill(st.label, statusFilter == st.value, { statusFilter = st.value })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ShoppingBag,
                    title = stringResource(R.string.empty_orders_title),
                    subtitle = stringResource(R.string.empty_orders_hint)
                )
            }
        } else {
            items(filtered, key = { it.id }) { ord ->
                val isCancelled = ord.orderStatus == "cancelled"
                StudioCard(
                    containerColor = if (isCancelled) Slate100 else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.alpha(if (isCancelled) 0.72f else 1f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ord.clientName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (isCancelled) Slate500 else MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = ord.eventType,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text("•", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Icon(
                                        Icons.Outlined.CalendarToday,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = Formatters.formatDate(ord.eventDate),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OrderStatusBadge(status = ord.orderStatus)
                        }

                        // Totals Grid
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    OrderMiniStat("Order Total", Formatters.formatINR(ord.totalOrderAmount), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                                    OrderMiniStat("Expenses", Formatters.formatINR(ord.totalExpenses), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                                }
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    OrderMiniStat(
                                        "Net Profit",
                                        Formatters.formatINR(ord.netProfit),
                                        if (ord.netProfit >= 0.0) Emerald700 else Rose600,
                                        Modifier.weight(1f)
                                    )
                                    OrderMiniStat(
                                        "Balance Due",
                                        Formatters.formatINR(ord.balanceDue),
                                        if (ord.balanceDue > 0.0) Amber700 else MaterialTheme.colorScheme.onSurfaceVariant,
                                        Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { detailOrder = ord },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${stringResource(R.string.action_details)} (${ord.expenses.size} exp)",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingOrder = ord
                                    formOpen = true
                                }
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.action_edit), modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { deleteTarget = ord }
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (formOpen) {
        OrderFormSheet(
            initial = editingOrder,
            isBusy = isBusy,
            onSave = { draft ->
                onSaveOrder(draft) { formOpen = false }
            },
            onDismiss = { formOpen = false }
        )
    }

    detailOrder?.let { selected ->
        // Keep detailOrder in sync with live snapshots
        val liveOrder = orders.firstOrNull { it.id == selected.id } ?: selected
        OrderDetailSheet(
            order = liveOrder,
            onToggleExpenseStatus = { idx ->
                onToggleExpenseStatus(liveOrder, idx) { updated ->
                    detailOrder = updated
                }
            },
            onEdit = {
                detailOrder = null
                editingOrder = liveOrder
                formOpen = true
            },
            onDismiss = { detailOrder = null }
        )
    }

    deleteTarget?.let { target ->
        ConfirmActionDialog(
            title = stringResource(R.string.delete_order_title),
            message = "Delete order for \"${target.clientName}\"? This cannot be undone.",
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onDeleteOrder(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun OrderMiniStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class ExpenseDraft(
    val category: String = "Photographer",
    val label: String = "",
    val amount: String = "",
    val paidTo: String = "",
    val paidBy: String = "Studio Owner",
    val paymentStatus: String = "pending",
    val notes: String = ""
) {
    fun toModel(): ExpenseItem = ExpenseItem(
        category = category,
        label = label.trim(),
        amount = amount.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
        paidTo = paidTo.trim(),
        paidBy = paidBy.trim().ifBlank { "Studio Owner" },
        paymentStatus = paymentStatus,
        notes = notes.trim()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderFormSheet(
    initial: Order?,
    isBusy: Boolean,
    onSave: (Order) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditingExisting = initial != null && initial.id.isNotBlank()
    val originalStatus = initial?.orderStatus

    var clientName by remember { mutableStateOf(initial?.clientName ?: "") }
    var orderStatus by remember { mutableStateOf(initial?.orderStatus ?: "pending") }
    var eventType by remember { mutableStateOf(initial?.eventType ?: "Wedding") }
    var eventDate by remember { mutableStateOf(initial?.eventDate ?: Formatters.todayInputDate()) }
    var totalOrderAmount by remember {
        mutableStateOf(if (isEditingExisting) Formatters.formatAmountInput(initial!!.totalOrderAmount) else "")
    }
    var amountReceived by remember {
        mutableStateOf(if (isEditingExisting) Formatters.formatAmountInput(initial!!.amountReceived) else "")
    }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    val expenseDrafts = remember {
        mutableStateListOf<ExpenseDraft>().apply {
            initial?.expenses?.forEach { exp ->
                add(
                    ExpenseDraft(
                        category = exp.category,
                        label = exp.label,
                        amount = Formatters.formatAmountInput(exp.amount),
                        paidTo = exp.paidTo,
                        paidBy = exp.paidBy,
                        paymentStatus = exp.paymentStatus,
                        notes = exp.notes
                    )
                )
            }
        }
    }

    var cancelConfirmOpen by remember { mutableStateOf(false) }

    val totalAmountNum = totalOrderAmount.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val receivedNum = amountReceived.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val expenseModels = expenseDrafts.map { it.toModel() }
    val liveTotals = Calculations.calculateOrderTotals(totalAmountNum, receivedNum, expenseModels)
    val canSave = clientName.trim().isNotEmpty() && totalOrderAmount.trim().toDoubleOrNull() != null && !isBusy

    fun commitSave() {
        onSave(
            Order(
                id = initial?.id ?: "",
                linkedInquiryId = initial?.linkedInquiryId ?: "",
                clientName = clientName.trim(),
                eventType = eventType,
                eventDate = eventDate,
                orderStatus = orderStatus,
                totalOrderAmount = liveTotals.totalOrderAmount,
                amountReceived = liveTotals.amountReceived,
                balanceDue = liveTotals.balanceDue,
                totalExpenses = liveTotals.totalExpenses,
                netProfit = liveTotals.netProfit,
                expenses = expenseModels,
                notes = notes.trim()
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(if (isEditingExisting) R.string.edit_order else R.string.new_order),
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            // Live Calculation Banner
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = Terracotta50,
                border = BorderStroke(1.dp, Terracotta200),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total ${Formatters.formatINR(liveTotals.totalOrderAmount)} − Exp ${Formatters.formatINR(liveTotals.totalExpenses)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Terracotta900
                    )
                    Text(
                        text = "Net ${Formatters.formatINR(liveTotals.netProfit)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (liveTotals.netProfit >= 0.0) Emerald700 else Rose700
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Client Name *") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("order_client_name_input")
                )
                DropdownSelectField(
                    label = "Status",
                    selectedValue = orderStatus,
                    options = CrmEnums.ORDER_STATUSES.map { it.value to it.label },
                    onSelected = { orderStatus = it },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownSelectField(
                    label = "Event Type",
                    selectedValue = eventType,
                    options = CrmEnums.EVENT_TYPES.map { it to it },
                    onSelected = { eventType = it },
                    modifier = Modifier.weight(1f)
                )
                DatePickerField(
                    label = "Event Date",
                    dateValue = eventDate,
                    onDateSelected = { eventDate = it },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = totalOrderAmount,
                    onValueChange = { totalOrderAmount = it },
                    label = { Text("Total Amount (₹) *") },
                    placeholder = { Text("50000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("order_total_input")
                )
                OutlinedTextField(
                    value = amountReceived,
                    onValueChange = { amountReceived = it },
                    label = { Text("Received (₹)") },
                    placeholder = { Text("20000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Balance Due (Auto)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatINR(liveTotals.balanceDue),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (liveTotals.balanceDue > 0.0) Amber700 else Emerald700
                    )
                }
            }

            // Expenses Section
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Order Expenses (${expenseDrafts.size})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Total: ${Formatters.formatINR(liveTotals.totalExpenses)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { expenseDrafts.add(ExpenseDraft()) },
                            enabled = expenseDrafts.size < 50,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add expense", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (expenseDrafts.isEmpty()) {
                        Text(
                            text = "No expenses added yet. Tap \"Add expense\" for crew, editor, or print costs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        expenseDrafts.forEachIndexed { idx, exp ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Expense #${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        TextButton(
                                            onClick = { expenseDrafts.removeAt(idx) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Remove", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DropdownSelectField(
                                            label = "Category",
                                            selectedValue = exp.category,
                                            options = CrmEnums.EXPENSE_CATEGORIES.map { it to it },
                                            onSelected = { expenseDrafts[idx] = exp.copy(category = it) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = exp.amount,
                                            onValueChange = { expenseDrafts[idx] = exp.copy(amount = it) },
                                            label = { Text("Amount (₹)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    OutlinedTextField(
                                        value = exp.label,
                                        onValueChange = { expenseDrafts[idx] = exp.copy(label = it) },
                                        label = { Text("Label (e.g. Lead photographer)") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = exp.paidTo,
                                            onValueChange = { expenseDrafts[idx] = exp.copy(paidTo = it) },
                                            label = { Text("Paid to") },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        DropdownSelectField(
                                            label = "Payout",
                                            selectedValue = exp.paymentStatus,
                                            options = CrmEnums.PAYMENT_STATUSES.map { it.value to it.label },
                                            onSelected = { expenseDrafts[idx] = exp.copy(paymentStatus = it) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = exp.paidBy,
                                            onValueChange = { expenseDrafts[idx] = exp.copy(paidBy = it) },
                                            label = { Text("Paid by") },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = exp.notes,
                                            onValueChange = { expenseDrafts[idx] = exp.copy(notes = it) },
                                            label = { Text("Notes") },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Order Notes") },
                placeholder = { Text("Deliverables, album specs, payment milestones…") },
                minLines = 2,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        if (orderStatus == "cancelled" && originalStatus != "cancelled") {
                            cancelConfirmOpen = true
                        } else {
                            commitSave()
                        }
                    },
                    enabled = canSave,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_order_button")
                ) {
                    Text(if (isBusy) "Saving…" else "Save Order")
                }
            }
        }
    }

    if (cancelConfirmOpen) {
        ConfirmActionDialog(
            title = stringResource(R.string.cancel_order_title),
            message = stringResource(R.string.cancel_order_message),
            confirmLabel = stringResource(R.string.action_yes_cancel),
            cancelLabel = stringResource(R.string.action_keep_editing),
            onConfirm = {
                cancelConfirmOpen = false
                commitSave()
            },
            onDismiss = { cancelConfirmOpen = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderDetailSheet(
    order: Order,
    onToggleExpenseStatus: (Int) -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = order.clientName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${order.eventType} • ${Formatters.formatDate(order.eventDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Order Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OrderStatusBadge(status = order.orderStatus)
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        OrderMiniStat("Order Total", Formatters.formatINR(order.totalOrderAmount), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        OrderMiniStat("Received", Formatters.formatINR(order.amountReceived), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        OrderMiniStat("Balance Due", Formatters.formatINR(order.balanceDue), Amber700, Modifier.weight(1f))
                        OrderMiniStat(
                            "Net Profit",
                            Formatters.formatINR(order.netProfit),
                            if (order.netProfit >= 0.0) Emerald700 else Rose600,
                            Modifier.weight(1f)
                        )
                    }
                }
            }

            Text(
                text = "Expense Breakdown (${Formatters.formatINR(order.totalExpenses)})",
                style = MaterialTheme.typography.titleSmall
            )
            if (order.expenses.isEmpty()) {
                Text(
                    text = "No expenses recorded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                order.expenses.forEachIndexed { idx, exp ->
                    val isPaid = exp.paymentStatus == "paid"
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = exp.label.ifBlank { exp.category },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "${exp.category} • To: ${exp.paidTo.ifBlank { "—" }} • By: ${exp.paidBy.ifBlank { "Studio Owner" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (exp.notes.isNotBlank()) {
                                    Text(
                                        text = exp.notes,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = Formatters.formatINR(exp.amount),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Surface(
                                    onClick = { onToggleExpenseStatus(idx) },
                                    shape = RoundedCornerShape(50),
                                    color = if (isPaid) Emerald100 else Amber100,
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (isPaid) "Paid" else "Pending",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isPaid) Emerald700 else Amber900
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (order.notes.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Notes: ${order.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = onEdit,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.edit_order))
            }
        }
    }
}
