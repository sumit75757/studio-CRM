package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Phone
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConvertInquiryPayload
import com.example.data.model.CrmEnums
import com.example.data.model.Inquiry
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelectField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterChipPill
import com.example.ui.components.InquiryStatusBadge
import com.example.ui.components.StudioCard
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Rose600
import com.example.ui.theme.Terracotta700
import com.example.util.Formatters

@Composable
fun InquiriesScreen(
    inquiries: List<Inquiry>,
    isBusy: Boolean,
    onSaveInquiry: (Inquiry, () -> Unit) -> Unit,
    onDeleteInquiry: (String) -> Unit,
    onConvertToOrder: (ConvertInquiryPayload) -> Unit,
    onOpenLinkedOrder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var editingInquiry by remember { mutableStateOf<Inquiry?>(null) }
    var formOpen by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Inquiry?>(null) }

    val filtered = remember(inquiries, search, statusFilter) {
        val q = search.trim().lowercase()
        inquiries.filter { inq ->
            (statusFilter == "all" || inq.status == statusFilter) &&
                (q.isEmpty() || inq.clientName.lowercase().contains(q))
        }
    }

    val openCount = remember(inquiries) { inquiries.count { it.status == "open" } }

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
                        text = stringResource(R.string.inquiries_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${inquiries.size} total • $openCount open",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingInquiry = null
                        formOpen = true
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("new_inquiry_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.new_inquiry))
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
                    .testTag("search_inquiries_input")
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
                CrmEnums.INQUIRY_STATUSES.forEach { st ->
                    FilterChipPill(st.label, statusFilter == st.value, { statusFilter = st.value })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Forum,
                    title = stringResource(R.string.empty_inquiries_title),
                    subtitle = stringResource(R.string.empty_inquiries_hint)
                )
            }
        } else {
            items(filtered, key = { it.id }) { inq ->
                StudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = inq.clientName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = inq.eventType,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            InquiryStatusBadge(status = inq.status)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (inq.phone.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .clickable {
                                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${inq.phone}"))
                                            context.startActivity(intent)
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Phone,
                                        contentDescription = "Call client",
                                        tint = Terracotta700,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = inq.phone,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = Terracotta700
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = Formatters.formatDate(inq.eventDate),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if ((inq.estimatedBudget ?: 0.0) > 0.0) {
                                Text(
                                    text = "Est. ${Formatters.formatINR(inq.estimatedBudget ?: 0.0)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (inq.description.isNotBlank() || inq.requirement.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (inq.description.isNotBlank()) {
                                        Text(
                                            text = inq.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (inq.requirement.isNotBlank()) {
                                        Text(
                                            text = "Specs: ${inq.requirement}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (inq.status == "closed-lost" && inq.closedReason.isNotBlank()) {
                            Text(
                                text = "Lost reason: ${inq.closedReason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Rose600
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (inq.linkedOrderId.isBlank()) {
                                Button(
                                    onClick = {
                                        onConvertToOrder(
                                            ConvertInquiryPayload(
                                                id = inq.id,
                                                clientName = inq.clientName,
                                                eventType = inq.eventType,
                                                eventDate = inq.eventDate
                                            )
                                        )
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.convert_to_order),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onOpenLinkedOrder,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.linked_to_order),
                                        color = Emerald700,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    editingInquiry = inq
                                    formOpen = true
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.action_edit),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { deleteTarget = inq }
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
        InquiryFormSheet(
            initial = editingInquiry,
            isBusy = isBusy,
            onSave = { draft ->
                onSaveInquiry(draft) { formOpen = false }
            },
            onDismiss = { formOpen = false }
        )
    }

    deleteTarget?.let { target ->
        ConfirmActionDialog(
            title = stringResource(R.string.delete_inquiry_title),
            message = "Delete inquiry for \"${target.clientName}\"? This cannot be undone.",
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onDeleteInquiry(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InquiryFormSheet(
    initial: Inquiry?,
    isBusy: Boolean,
    onSave: (Inquiry) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var clientName by remember { mutableStateOf(initial?.clientName ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var eventType by remember { mutableStateOf(initial?.eventType ?: "Wedding") }
    var eventDate by remember { mutableStateOf(initial?.eventDate ?: Formatters.todayInputDate()) }
    var estimatedBudget by remember {
        mutableStateOf(initial?.estimatedBudget?.let { Formatters.formatAmountInput(it) } ?: "")
    }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var requirement by remember { mutableStateOf(initial?.requirement ?: "") }
    var source by remember { mutableStateOf(initial?.source ?: "") }
    var status by remember { mutableStateOf(initial?.status ?: "open") }
    var closedReason by remember { mutableStateOf(initial?.closedReason ?: "") }

    val isValid = clientName.trim().isNotEmpty() && phone.trim().isNotEmpty()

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
                    text = stringResource(if (initial == null) R.string.new_inquiry else R.string.edit_inquiry),
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            OutlinedTextField(
                value = clientName,
                onValueChange = { clientName = it },
                label = { Text("Client Name *") },
                placeholder = { Text("e.g. Aarav & Meera") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inquiry_client_name_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone *") },
                    placeholder = { Text("+91 98765 43210") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f)
                )
                DropdownSelectField(
                    label = "Event Type",
                    selectedValue = eventType,
                    options = CrmEnums.EVENT_TYPES.map { it to it },
                    onSelected = { eventType = it },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DatePickerField(
                    label = "Event Date",
                    dateValue = eventDate,
                    onDateSelected = { eventDate = it },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = estimatedBudget,
                    onValueChange = { estimatedBudget = it },
                    label = { Text("Est. Budget (₹)") },
                    placeholder = { Text("50000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (what client wants)") },
                placeholder = { Text("2-day wedding coverage, candid + traditional…") },
                minLines = 2,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = requirement,
                onValueChange = { requirement = it },
                label = { Text("Requirements (crew, drone, album)") },
                placeholder = { Text("2 photographers, 1 cinematographer, drone…") },
                minLines = 2,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it },
                    label = { Text("Lead Source") },
                    placeholder = { Text("Instagram, Referral…") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f)
                )
                DropdownSelectField(
                    label = "Status",
                    selectedValue = status,
                    options = CrmEnums.INQUIRY_STATUSES.map { it.value to it.label },
                    onSelected = { status = it },
                    modifier = Modifier.weight(1f)
                )
            }

            if (status == "closed-lost") {
                OutlinedTextField(
                    value = closedReason,
                    onValueChange = { closedReason = it },
                    label = { Text("Reason for Closing Lost") },
                    placeholder = { Text("Budget mismatch, date unavailable…") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }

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
                        val budgetVal = estimatedBudget.trim().toDoubleOrNull()?.takeIf { it >= 0.0 }
                        onSave(
                            Inquiry(
                                id = initial?.id ?: "",
                                clientName = clientName.trim(),
                                phone = phone.trim(),
                                eventType = eventType,
                                eventDate = eventDate,
                                description = description.trim(),
                                requirement = requirement.trim(),
                                estimatedBudget = budgetVal,
                                source = source.trim(),
                                status = status,
                                closedReason = if (status == "closed-lost") closedReason.trim() else "",
                                linkedOrderId = initial?.linkedOrderId ?: ""
                            )
                        )
                    },
                    enabled = isValid && !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_inquiry_button")
                ) {
                    Text(if (isBusy) "Saving…" else "Save Inquiry")
                }
            }
        }
    }
}
