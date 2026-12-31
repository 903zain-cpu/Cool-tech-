package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.HomeRepairService
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.database.ServiceCategoryEntity
import com.example.database.ServiceEntity
import com.example.ui.components.ActiveBadge
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CoolCard
import com.example.ui.components.CoolDropdownField
import com.example.ui.components.CoolPrimaryButton
import com.example.ui.components.CoolSearchBar
import com.example.ui.components.CoolTextField
import com.example.ui.components.CoolTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.CoolBackground
import com.example.ui.theme.CoolBlueLight
import com.example.ui.theme.CoolBluePrimary
import com.example.ui.theme.CoolError
import com.example.ui.theme.CoolSurface
import com.example.ui.theme.CoolTextPrimary
import com.example.ui.theme.CoolTextSecondary
import com.example.utilities.Formatters

@Composable
fun ServicesScreen(
    categories: List<ServiceCategoryEntity>,
    services: List<ServiceEntity>,
    currency: String,
    onBack: () -> Unit,
    onAddService: () -> Unit,
    onEditService: (Long) -> Unit,
    onToggleActive: (ServiceEntity) -> Unit,
    onDeleteService: (ServiceEntity) -> Unit,
    onAddCategory: (String) -> Unit,
    onRenameCategory: (ServiceCategoryEntity, String) -> Unit,
    onDeleteCategory: (ServiceCategoryEntity) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var showCategoriesDialog by remember { mutableStateOf(false) }
    var serviceToDelete by remember { mutableStateOf<ServiceEntity?>(null) }

    val filtered = remember(services, search, selectedCategoryId) {
        services.filter { s ->
            val matchesCat = selectedCategoryId == null || s.categoryId == selectedCategoryId
            val matchesSearch = search.isBlank() ||
                s.name.contains(search, true) ||
                s.categoryName.contains(search, true) ||
                s.description.contains(search, true)
            matchesCat && matchesSearch
        }
    }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = "Services",
                subtitle = "${services.size} services • ${categories.size} categories",
                onNavigateBack = onBack,
                actions = {
                    IconButton(onClick = { showCategoriesDialog = true }) {
                        Icon(Icons.Outlined.Category, contentDescription = "Manage categories", tint = Color.White)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddService,
                containerColor = CoolBluePrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_service")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add service")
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
                    placeholder = "Search services..."
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoolBluePrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) },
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
                    icon = Icons.Outlined.HomeRepairService,
                    title = if (services.isEmpty()) "No services added yet" else "No matching services",
                    subtitle = "Add your own services and PKR prices to use in jobs and invoices.",
                    actionText = "Add Service",
                    onAction = onAddService
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { service ->
                        CoolCard(
                            onClick = { onEditService(service.id) },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CoolBlueLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.HomeRepairService,
                                        contentDescription = null,
                                        tint = CoolBluePrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = service.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CoolTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        ActiveBadge(service.isActive)
                                    }
                                    if (service.categoryName.isNotBlank()) {
                                        Text(
                                            service.categoryName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoolTextSecondary
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = Formatters.formatCurrency(service.defaultPricePkr, currency),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = CoolBluePrimary
                                        )
                                        if (service.estimatedCostPkr > 0) {
                                            Text(
                                                text = "Est. Cost: ${Formatters.formatCurrency(service.estimatedCostPkr, currency)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CoolTextSecondary
                                            )
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = service.isActive,
                                        onCheckedChange = { onToggleActive(service) },
                                        colors = SwitchDefaults.colors(checkedTrackColor = CoolBluePrimary)
                                    )
                                    IconButton(onClick = { serviceToDelete = service }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete service", tint = CoolError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCategoriesDialog) {
        ManageCategoriesDialog(
            categories = categories,
            onAdd = onAddCategory,
            onRename = onRenameCategory,
            onDelete = onDeleteCategory,
            onDismiss = { showCategoriesDialog = false }
        )
    }

    serviceToDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Service",
            message = "Are you sure you want to delete \"${target.name}\"?",
            onConfirm = {
                onDeleteService(target)
                serviceToDelete = null
            },
            onDismiss = { serviceToDelete = null }
        )
    }
}

@Composable
private fun ManageCategoriesDialog(
    categories: List<ServiceCategoryEntity>,
    onAdd: (String) -> Unit,
    onRename: (ServiceCategoryEntity, String) -> Unit,
    onDelete: (ServiceCategoryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var editingCat by remember { mutableStateOf<ServiceCategoryEntity?>(null) }
    var editText by remember { mutableStateOf("") }
    var catToDelete by remember { mutableStateOf<ServiceCategoryEntity?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Categories", fontWeight = FontWeight.Bold, color = CoolTextPrimary) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CoolTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = "New Category",
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newName.isNotBlank()) {
                                onAdd(newName)
                                newName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CoolBluePrimary),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Add")
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    categories.forEach { cat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                cat.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoolTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                editingCat = cat
                                editText = cat.name
                            }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Rename category", tint = CoolBluePrimary)
                            }
                            IconButton(onClick = { catToDelete = cat }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete category", tint = CoolError)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = CoolBluePrimary) }
        },
        containerColor = CoolSurface,
        shape = RoundedCornerShape(18.dp)
    )

    editingCat?.let { target ->
        AlertDialog(
            onDismissRequest = { editingCat = null },
            title = { Text("Rename Category", fontWeight = FontWeight.Bold) },
            text = {
                CoolTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    label = "Category Name"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editText.isNotBlank()) {
                            onRename(target, editText)
                            editingCat = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoolBluePrimary)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingCat = null }) { Text("Cancel") }
            },
            containerColor = CoolSurface
        )
    }

    catToDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Category",
            message = "Delete \"${target.name}\"? Services in this category will remain saved.",
            onConfirm = {
                onDelete(target)
                catToDelete = null
            },
            onDismiss = { catToDelete = null }
        )
    }
}

@Composable
fun ServiceFormScreen(
    existing: ServiceEntity?,
    categories: List<ServiceCategoryEntity>,
    currency: String,
    onBack: () -> Unit,
    onSave: (ServiceEntity) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var selectedCat by remember(existing, categories) {
        mutableStateOf(
            categories.firstOrNull { it.id == existing?.categoryId } ?: categories.firstOrNull()
        )
    }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var priceText by remember(existing) { mutableStateOf(existing?.let { Formatters.formatEditableNumber(it.defaultPricePkr) } ?: "") }
    var costText by remember(existing) { mutableStateOf(existing?.let { Formatters.formatEditableNumber(it.estimatedCostPkr) } ?: "") }
    var isActive by remember(existing) { mutableStateOf(existing?.isActive ?: true) }
    var nameError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = if (existing == null) "Add Service" else "Edit Service",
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
            CoolCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CoolTextField(
                        value = name,
                        onValueChange = { name = it; nameError = null },
                        label = "Service Name *",
                        placeholder = "e.g., AC General Service",
                        isError = nameError != null,
                        supportingText = nameError,
                        testTag = "service_name_input"
                    )
                    if (categories.isNotEmpty()) {
                        CoolDropdownField(
                            label = "Category",
                            selectedValue = selectedCat?.name ?: "Select Category",
                            options = categories.map { it.name },
                            onOptionSelected = { pickedName ->
                                selectedCat = categories.firstOrNull { it.name == pickedName }
                            }
                        )
                    }
                    CoolTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = "Description",
                        placeholder = "Scope of work or notes",
                        singleLine = false,
                        minLines = 2
                    )
                    CoolTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = "Selling Price ($currency)",
                        placeholder = "0",
                        keyboardType = KeyboardType.Decimal,
                        testTag = "service_price_input"
                    )
                    CoolTextField(
                        value = costText,
                        onValueChange = { costText = it },
                        label = "Estimated Parts / Material Cost ($currency)",
                        placeholder = "0",
                        keyboardType = KeyboardType.Decimal
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isActive = !isActive }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Active Service", style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                            Text("Show in job and invoice pickers", style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                        }
                        Switch(
                            checked = isActive,
                            onCheckedChange = { isActive = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = CoolBluePrimary)
                        )
                    }
                }
            }

            CoolPrimaryButton(
                text = if (existing == null) "Save Service" else "Update Service",
                onClick = {
                    if (name.isBlank()) {
                        nameError = "Service name is required"
                        return@CoolPrimaryButton
                    }
                    val entity = (existing ?: ServiceEntity(name = name)).copy(
                        name = name.trim(),
                        categoryId = selectedCat?.id,
                        categoryName = selectedCat?.name ?: "",
                        description = description.trim(),
                        defaultPricePkr = Formatters.parseNonNegativeDouble(priceText),
                        estimatedCostPkr = Formatters.parseNonNegativeDouble(costText),
                        isActive = isActive
                    )
                    onSave(entity)
                },
                testTag = "save_service_button"
            )
        }
    }
}
