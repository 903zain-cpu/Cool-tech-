package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.database.CustomerEntity
import com.example.database.ServiceEntity
import com.example.models.EditableLineItem
import com.example.models.JobItemType
import com.example.models.PaymentMethods
import com.example.ui.theme.CoolBluePrimary
import com.example.ui.theme.CoolDivider
import com.example.ui.theme.CoolSurface
import com.example.ui.theme.CoolTextPrimary
import com.example.ui.theme.CoolTextSecondary
import com.example.utilities.Formatters

@Composable
fun CustomerPickerDialog(
    customers: List<CustomerEntity>,
    onSelect: (CustomerEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(customers, query) {
        if (query.isBlank()) customers else customers.filter {
            it.name.contains(query, true) || it.phone.contains(query, true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Customer", fontWeight = FontWeight.Bold, color = CoolTextPrimary) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                CoolSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search name or phone..."
                )
                Spacer(Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    Text(
                        "No matching customers found. Add a customer first or enter details manually.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolTextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(filtered, key = { it.id }) { c ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(c) }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(c.name, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                Text(c.phone, style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                            }
                            HorizontalDivider(color = CoolDivider)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = CoolTextSecondary) }
        },
        containerColor = CoolSurface,
        shape = RoundedCornerShape(18.dp)
    )
}

@Composable
fun ServicePickerDialog(
    services: List<ServiceEntity>,
    currency: String,
    onSelect: (ServiceEntity) -> Unit,
    onAddCustom: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(services, query) {
        services.filter { it.isActive }.filter {
            query.isBlank() || it.name.contains(query, true) || it.categoryName.contains(query, true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Service", fontWeight = FontWeight.Bold, color = CoolTextPrimary) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                CoolSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search services..."
                )
                Spacer(Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    Text(
                        "No active services found. Add a custom item or create services in Services Management.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolTextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(filtered, key = { it.id }) { s ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(s) }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.name, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                    if (s.categoryName.isNotBlank()) {
                                        Text(s.categoryName, style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                                    }
                                }
                                Text(
                                    Formatters.formatCurrency(s.defaultPricePkr, currency),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CoolBluePrimary
                                )
                            }
                            HorizontalDivider(color = CoolDivider)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAddCustom,
                colors = ButtonDefaults.buttonColors(containerColor = CoolBluePrimary)
            ) {
                Text("Custom Item")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = CoolTextSecondary) }
        },
        containerColor = CoolSurface,
        shape = RoundedCornerShape(18.dp)
    )
}

@Composable
fun CustomLineItemDialog(
    initialType: String = JobItemType.SERVICE,
    showTypeSelector: Boolean = false,
    onSave: (EditableLineItem) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(initialType) }
    var qty by remember { mutableStateOf("1") }
    var price by remember { mutableStateOf("") }
    var estCost by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (type == JobItemType.PART) "Add Spare Part / Material" else "Add Service / Line Item",
                fontWeight = FontWeight.Bold,
                color = CoolTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showTypeSelector) {
                    CoolDropdownField(
                        label = "Item Type",
                        selectedValue = if (type == JobItemType.PART) "Spare Part" else "Service",
                        options = listOf("Service", "Spare Part"),
                        onOptionSelected = { type = if (it == "Spare Part") JobItemType.PART else JobItemType.SERVICE }
                    )
                }
                CoolTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = "Description *",
                    isError = error != null,
                    supportingText = error
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CoolTextField(
                        value = qty,
                        onValueChange = { qty = it },
                        label = "Qty",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(0.4f)
                    )
                    CoolTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = "Unit Price (PKR)",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                CoolTextField(
                    value = estCost,
                    onValueChange = { estCost = it },
                    label = "Est. Cost / Unit (optional)",
                    keyboardType = KeyboardType.Decimal
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        error = "Description is required"
                        return@Button
                    }
                    val q = Formatters.parseNonNegativeDouble(qty).takeIf { it > 0 } ?: 1.0
                    val p = Formatters.parseNonNegativeDouble(price)
                    val c = Formatters.parseNonNegativeDouble(estCost)
                    onSave(
                        EditableLineItem(
                            description = name.trim(),
                            itemType = type,
                            quantity = Formatters.formatEditableNumber(q),
                            unitPrice = Formatters.formatEditableNumber(p),
                            estimatedCost = Formatters.formatEditableNumber(c)
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CoolBluePrimary)
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = CoolTextSecondary) }
        },
        containerColor = CoolSurface,
        shape = RoundedCornerShape(18.dp)
    )
}

@Composable
fun RecordPaymentDialog(
    remainingBalance: Double,
    currency: String,
    onRecord: (amount: Double, method: String, note: String, dateMillis: Long) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember { mutableStateOf(Formatters.formatEditableNumber(remainingBalance)) }
    var method by remember { mutableStateOf(PaymentMethods.ALL.first()) }
    var note by remember { mutableStateOf("") }
    var paymentDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment", fontWeight = FontWeight.Bold, color = CoolTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Remaining Balance: ${Formatters.formatCurrency(remainingBalance, currency)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoolBluePrimary,
                    fontWeight = FontWeight.SemiBold
                )
                CoolTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = "Amount Received ($currency) *",
                    keyboardType = KeyboardType.Decimal,
                    isError = error != null,
                    supportingText = error
                )
                CoolDropdownField(
                    label = "Payment Method",
                    selectedValue = method,
                    options = PaymentMethods.ALL,
                    onOptionSelected = { method = it }
                )
                CoolDateField(
                    label = "Payment Date",
                    dateMillis = paymentDate,
                    onDateSelected = { paymentDate = it }
                )
                CoolTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Note (optional)"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = Formatters.parseNonNegativeDouble(amountText)
                    if (amount <= 0.0) {
                        error = "Enter an amount greater than 0"
                        return@Button
                    }
                    onRecord(amount, method, note, paymentDate)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CoolBluePrimary)
            ) {
                Text("Save Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = CoolTextSecondary) }
        },
        containerColor = CoolSurface,
        shape = RoundedCornerShape(18.dp)
    )
}
