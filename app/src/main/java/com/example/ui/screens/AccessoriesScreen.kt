package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Accessory
import com.example.data.model.CrmEnums
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelectField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterChipPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate700
import com.example.ui.theme.Terracotta700
import com.example.util.Calculations
import com.example.util.Formatters

@Composable
fun AccessoriesScreen(
    accessories: List<Accessory>,
    isBusy: Boolean,
    onSaveAccessory: (Accessory, () -> Unit) -> Unit,
    onDeleteAccessory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var categoryFilter by remember { mutableStateOf("all") }
    var formOpen by remember { mutableStateOf(false) }
    var editingAccessory by remember { mutableStateOf<Accessory?>(null) }
    var deleteTarget by remember { mutableStateOf<Accessory?>(null) }

    val totals = remember(accessories) { Calculations.computeAccessoryTotals(accessories) }
    val filtered = remember(accessories, categoryFilter) {
        if (categoryFilter == "all") accessories
        else accessories.filter { it.category == categoryFilter }
    }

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
                        text = stringResource(R.string.accessories_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = stringResource(R.string.accessories_header_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingAccessory = null
                        formOpen = true
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("add_accessory_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.add_expense))
                }
            }
        }

        // Running Totals
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccessoryTotalCard(
                    label = stringResource(R.string.this_month),
                    value = Formatters.formatINR(totals.thisMonth),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                AccessoryTotalCard(
                    label = stringResource(R.string.this_year),
                    value = Formatters.formatINR(totals.thisYear),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                AccessoryTotalCard(
                    label = stringResource(R.string.all_time),
                    value = Formatters.formatINR(totals.allTime),
                    valueColor = Terracotta700,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Category Filter
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipPill("All Categories", categoryFilter == "all", { categoryFilter = "all" })
                CrmEnums.ACCESSORY_CATEGORIES.forEach { cat ->
                    FilterChipPill(cat, categoryFilter == cat, { categoryFilter = cat })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CameraAlt,
                    title = stringResource(R.string.empty_accessories_title),
                    subtitle = stringResource(R.string.empty_accessories_hint)
                )
            }
        } else {
            items(filtered, key = { it.id }) { acc ->
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = Slate100
                            ) {
                                Text(
                                    text = acc.category,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Slate700,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = acc.item,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = buildString {
                                        append(Formatters.formatDate(acc.purchaseDate))
                                        if (acc.vendor.isNotBlank()) append(" • ${acc.vendor}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (acc.notes.isNotBlank()) {
                                Text(
                                    text = acc.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = Formatters.formatINR(acc.amount),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                IconButton(
                                    onClick = {
                                        editingAccessory = acc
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
                                    onClick = { deleteTarget = acc }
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
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (formOpen) {
        AccessoryFormSheet(
            initial = editingAccessory,
            isBusy = isBusy,
            onSave = { draft ->
                onSaveAccessory(draft) { formOpen = false }
            },
            onDismiss = { formOpen = false }
        )
    }

    deleteTarget?.let { target ->
        ConfirmActionDialog(
            title = stringResource(R.string.delete_accessory_title),
            message = "Delete \"${target.item}\"? This cannot be undone.",
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onDeleteAccessory(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun AccessoryTotalCard(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    StudioCard(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccessoryFormSheet(
    initial: Accessory?,
    isBusy: Boolean,
    onSave: (Accessory) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var item by remember { mutableStateOf(initial?.item ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Camera Gear") }
    var amount by remember {
        mutableStateOf(initial?.let { Formatters.formatAmountInput(it.amount) } ?: "")
    }
    var purchaseDate by remember { mutableStateOf(initial?.purchaseDate ?: Formatters.todayInputDate()) }
    var vendor by remember { mutableStateOf(initial?.vendor ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    val canSave = item.trim().isNotEmpty() && (amount.trim().toDoubleOrNull()?.let { it >= 0.0 } == true) && !isBusy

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
                    text = stringResource(if (initial == null) R.string.add_expense else R.string.edit_accessory),
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            OutlinedTextField(
                value = item,
                onValueChange = { item = it },
                label = { Text("Item Name *") },
                placeholder = { Text("e.g. Godox AD200 Pro") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("accessory_item_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownSelectField(
                    label = "Category *",
                    selectedValue = category,
                    options = CrmEnums.ACCESSORY_CATEGORIES.map { it to it },
                    onSelected = { category = it },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (₹) *") },
                    placeholder = { Text("24500") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("accessory_amount_input")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DatePickerField(
                    label = "Purchase Date",
                    dateValue = purchaseDate,
                    onDateSelected = { purchaseDate = it },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = vendor,
                    onValueChange = { vendor = it },
                    label = { Text("Vendor") },
                    placeholder = { Text("Amazon, Foto Circle…") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                placeholder = { Text("Warranty, serial no…") },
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
                        onSave(
                            Accessory(
                                id = initial?.id ?: "",
                                item = item.trim(),
                                category = category,
                                amount = amount.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                vendor = vendor.trim(),
                                purchaseDate = purchaseDate,
                                notes = notes.trim()
                            )
                        )
                    },
                    enabled = canSave,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_accessory_button")
                ) {
                    Text(if (isBusy) "Saving…" else "Save Expense")
                }
            }
        }
    }
}
