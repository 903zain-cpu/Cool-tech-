package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.database.ExpenseEntity
import com.example.database.JobEntity
import com.example.models.ExpenseCategories
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CoolCard
import com.example.ui.components.CoolDateField
import com.example.ui.components.CoolDropdownField
import com.example.ui.components.CoolPrimaryButton
import com.example.ui.components.CoolSearchBar
import com.example.ui.components.CoolTextField
import com.example.ui.components.CoolTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.CoolBackground
import com.example.ui.theme.CoolBluePrimary
import com.example.ui.theme.CoolError
import com.example.ui.theme.CoolErrorBg
import com.example.ui.theme.CoolTextPrimary
import com.example.ui.theme.CoolTextSecondary
import com.example.ui.theme.CoolWarning
import com.example.ui.theme.CoolWarningBg
import com.example.utilities.Formatters

@Composable
fun ExpensesListScreen(
    expenses: List<ExpenseEntity>,
    currency: String,
    onBack: () -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (Long) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var targetToDelete by remember { mutableStateOf<ExpenseEntity?>(null) }

    val filtered = remember(expenses, search, selectedCategory) {
        expenses.filter { e ->
            val matchesCat = selectedCategory == null || e.category == selectedCategory
            val matchesSearch = search.isBlank() ||
                e.title.contains(search, true) ||
                e.category.contains(search, true) ||
                e.description.contains(search, true) ||
                e.relatedJobNumber.orEmpty().contains(search, true)
            matchesCat && matchesSearch
        }
    }
    val totalFiltered = filtered.sumOf { it.amount }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = "Expenses",
                subtitle = "Total: ${Formatters.formatCurrency(totalFiltered, currency)}",
                onNavigateBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddExpense,
                containerColor = CoolBluePrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_expense")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add expense")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoolSearchBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Search expenses..."
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoolBluePrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                    ExpenseCategories.ALL.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CoolBluePrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.MoneyOff,
                    title = if (expenses.isEmpty()) "No expenses recorded" else "No matching expenses",
                    subtitle = "Log spare parts, tools, transport, electricity, and other business expenses.",
                    actionText = "Add Expense",
                    onAction = onAddExpense
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { exp ->
                        CoolCard(onClick = { onEditExpense(exp.id) }, contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CoolWarningBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = CoolWarning, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        exp.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CoolTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        exp.category + (exp.relatedJobNumber?.let { " • $it" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolTextSecondary
                                    )
                                    Text(
                                        Formatters.formatDate(exp.date),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoolTextSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        Formatters.formatCurrency(exp.amount, currency),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CoolError
                                    )
                                    IconButton(onClick = { targetToDelete = exp }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete expense", tint = CoolError, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    targetToDelete?.let { exp ->
        ConfirmDeleteDialog(
            title = "Delete Expense",
            message = "Delete expense \"${exp.title}\"?",
            onConfirm = {
                onDeleteExpense(exp)
                targetToDelete = null
            },
            onDismiss = { targetToDelete = null }
        )
    }
}

@Composable
fun ExpenseFormScreen(
    existing: ExpenseEntity?,
    jobs: List<JobEntity>,
    currency: String,
    onBack: () -> Unit,
    onSave: (ExpenseEntity) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: ExpenseCategories.ALL.first()) }
    var amountText by remember(existing) { mutableStateOf(existing?.let { Formatters.formatEditableNumber(it.amount) } ?: "") }
    var dateMillis by remember(existing) { mutableLongStateOf(existing?.date ?: System.currentTimeMillis()) }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }

    val jobOptions = remember(jobs) {
        listOf("None") + jobs.map { "${it.jobNumber} — ${it.customerName}" }
    }
    var selectedJobLabel by remember(existing, jobs) {
        val found = existing?.relatedJobId?.let { id -> jobs.firstOrNull { it.id == id } }
        mutableStateOf(found?.let { "${it.jobNumber} — ${it.customerName}" } ?: "None")
    }

    var titleError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = if (existing == null) "Add Expense" else "Edit Expense",
                onNavigateBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CoolCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CoolTextField(
                        value = title,
                        onValueChange = { title = it; titleError = null },
                        label = "Expense Title *",
                        placeholder = "e.g., Capacitor, Fuel, Electricity Bill",
                        isError = titleError != null,
                        supportingText = titleError,
                        testTag = "expense_title_input"
                    )
                    CoolDropdownField(
                        label = "Category",
                        selectedValue = category,
                        options = ExpenseCategories.ALL,
                        onOptionSelected = { category = it }
                    )
                    CoolTextField(
                        value = amountText,
                        onValueChange = { amountText = it; amountError = null },
                        label = "Amount ($currency) *",
                        keyboardType = KeyboardType.Decimal,
                        isError = amountError != null,
                        supportingText = amountError,
                        testTag = "expense_amount_input"
                    )
                    CoolDateField(
                        label = "Date",
                        dateMillis = dateMillis,
                        onDateSelected = { dateMillis = it }
                    )
                    CoolDropdownField(
                        label = "Related Job (optional)",
                        selectedValue = selectedJobLabel,
                        options = jobOptions,
                        onOptionSelected = { selectedJobLabel = it }
                    )
                    CoolTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = "Description (optional)",
                        singleLine = false,
                        minLines = 2
                    )
                }
            }

            CoolPrimaryButton(
                text = if (existing == null) "Save Expense" else "Update Expense",
                onClick = {
                    val amount = Formatters.parseNonNegativeDouble(amountText)
                    var valid = true
                    if (title.isBlank()) {
                        titleError = "Expense title is required"
                        valid = false
                    }
                    if (amount <= 0.0) {
                        amountError = "Enter an amount greater than 0"
                        valid = false
                    }
                    if (!valid) return@CoolPrimaryButton

                    val relatedJob = if (selectedJobLabel == "None") null else jobs.firstOrNull {
                        selectedJobLabel.startsWith(it.jobNumber)
                    }
                    val entity = (existing ?: ExpenseEntity(title = title, category = category, amount = amount)).copy(
                        title = title.trim(),
                        category = category,
                        amount = amount,
                        date = dateMillis,
                        description = description.trim(),
                        relatedJobId = relatedJob?.id,
                        relatedJobNumber = relatedJob?.jobNumber
                    )
                    onSave(entity)
                },
                testTag = "save_expense_button"
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
