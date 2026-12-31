package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.licensing.LicenseGate
import com.example.navigation.Routes
import com.example.ui.components.CoolBottomBar
import com.example.ui.components.FullScreenLoadingOverlay
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.BusinessProfileScreen
import com.example.ui.screens.CustomerFormScreen
import com.example.ui.screens.CustomerHistoryScreen
import com.example.ui.screens.CustomerProfileScreen
import com.example.ui.screens.CustomersListScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpenseFormScreen
import com.example.ui.screens.ExpenseReportScreen
import com.example.ui.screens.ExpensesListScreen
import com.example.ui.screens.InvoiceDetailScreen
import com.example.ui.screens.InvoiceFormScreen
import com.example.ui.screens.InvoicesListScreen
import com.example.ui.screens.JobDetailScreen
import com.example.ui.screens.JobFormScreen
import com.example.ui.screens.JobsListScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.PdfInvoicePreviewScreen
import com.example.ui.screens.ProfitReportScreen
import com.example.ui.screens.ReportsDashboardScreen
import com.example.ui.screens.SalesReportScreen
import com.example.ui.screens.ServiceFormScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.CoolBackground
import com.example.ui.theme.CoolTechTheme
import com.example.viewmodels.CoolTechViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as CoolTechApp
        setContent {
            CoolTechTheme {
                val vm: CoolTechViewModel = viewModel(
                    factory = CoolTechViewModel.Factory(
                        repository = app.container.repository,
                        backupManager = app.container.backupManager
                    )
                )
                LicenseGate { CoolTechNavRoot(vm) }
            }
        }
    }
}

@Composable
private fun CoolTechNavRoot(vm: CoolTechViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in Routes.bottomNavRoutes

    val appData by vm.appData.collectAsStateWithLifecycle()
    val dashboardState by vm.dashboardState.collectAsStateWithLifecycle()
    val customerSummaries by vm.customerSummaries.collectAsStateWithLifecycle()
    val isLoading by vm.isLoading.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun switchTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = CoolBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                CoolBottomBar(
                    currentRoute = currentRoute,
                    onSelectRoute = { switchTab(it) }
                )
            }
        }
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (showBottomBar) outerPadding.calculateBottomPadding() else 0.dp)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None }
            ) {
                // 1. Splash
                composable(Routes.SPLASH) {
                    SplashScreen(
                        businessName = appData.settings.businessName,
                        tagline = appData.settings.tagline,
                        onFinished = {
                            navController.navigate(Routes.DASHBOARD) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }

                // 2. Dashboard
                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        state = dashboardState,
                        onNewJob = { navController.navigate(Routes.newJob()) },
                        onNewInvoice = { navController.navigate(Routes.createInvoice()) },
                        onAddCustomer = { navController.navigate(Routes.ADD_CUSTOMER) },
                        onAddExpense = { navController.navigate(Routes.ADD_EXPENSE) },
                        onManageServices = { navController.navigate(Routes.SERVICES) },
                        onViewReports = { switchTab(Routes.REPORTS) },
                        onViewJobs = { switchTab(Routes.JOBS) },
                        onViewCustomers = { switchTab(Routes.CUSTOMERS) },
                        onViewInvoices = { navController.navigate(Routes.INVOICES) },
                        onOpenJobDetail = { navController.navigate(Routes.jobDetail(it)) }
                    )
                }

                // 3. Jobs list
                composable(Routes.JOBS) {
                    JobsListScreen(
                        jobs = appData.jobs,
                        currency = appData.currency,
                        onNewJob = { navController.navigate(Routes.newJob()) },
                        onOpenJob = { navController.navigate(Routes.jobDetail(it)) }
                    )
                }

                // 4. New Job
                composable(
                    route = Routes.NEW_JOB,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType; defaultValue = -1L })
                ) { entry ->
                    val custId = entry.arguments?.getLong("customerId")?.takeIf { it > 0 }
                    var suggestedNumber by remember { mutableStateOf("JOB-001") }
                    LaunchedEffect(Unit) { suggestedNumber = vm.repository.generateNextJobNumber() }
                    JobFormScreen(
                        existing = null,
                        preselectedCustomerId = custId,
                        customers = appData.customers,
                        services = appData.services,
                        suggestedJobNumber = suggestedNumber,
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onSave = { job, items ->
                            vm.saveJob(job, items) { id ->
                                navController.navigate(Routes.jobDetail(id)) {
                                    popUpTo(Routes.NEW_JOB) { inclusive = true }
                                }
                            }
                        }
                    )
                }

                // 5. Job Details
                composable(
                    route = Routes.JOB_DETAIL,
                    arguments = listOf(navArgument("jobId") { type = NavType.LongType })
                ) { entry ->
                    val jobId = entry.arguments?.getLong("jobId") ?: 0L
                    val jw = appData.jobs.firstOrNull { it.job.id == jobId }
                    val linkedInvoice = appData.invoices.firstOrNull { it.invoice.jobId == jobId }?.invoice?.id
                    JobDetailScreen(
                        jobWithItems = jw,
                        linkedInvoiceId = linkedInvoice,
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Routes.editJob(it)) },
                        onUpdateStatus = { job, status -> vm.updateJobStatus(job, status) },
                        onDelete = { job -> vm.deleteJob(job) { navController.popBackStack() } },
                        onCreateInvoice = { navController.navigate(Routes.createInvoice(jobId = it)) },
                        onViewInvoice = { navController.navigate(Routes.invoiceDetail(it)) }
                    )
                }

                // 6. Edit Job
                composable(
                    route = Routes.EDIT_JOB,
                    arguments = listOf(navArgument("jobId") { type = NavType.LongType })
                ) { entry ->
                    val jobId = entry.arguments?.getLong("jobId") ?: 0L
                    val jw = appData.jobs.firstOrNull { it.job.id == jobId }
                    JobFormScreen(
                        existing = jw,
                        preselectedCustomerId = null,
                        customers = appData.customers,
                        services = appData.services,
                        suggestedJobNumber = jw?.job?.jobNumber ?: "JOB-001",
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onSave = { job, items ->
                            vm.saveJob(job, items) { navController.popBackStack() }
                        }
                    )
                }

                // 7. Customers List
                composable(Routes.CUSTOMERS) {
                    CustomersListScreen(
                        summaries = customerSummaries,
                        currency = appData.currency,
                        onAddCustomer = { navController.navigate(Routes.ADD_CUSTOMER) },
                        onOpenCustomer = { navController.navigate(Routes.customerProfile(it)) }
                    )
                }

                // 8. Add Customer
                composable(Routes.ADD_CUSTOMER) {
                    CustomerFormScreen(
                        existing = null,
                        onBack = { navController.popBackStack() },
                        onSave = { c ->
                            vm.saveCustomer(c) { navController.popBackStack() }
                        }
                    )
                }

                // 9. Customer Profile
                composable(
                    route = Routes.CUSTOMER_PROFILE,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                ) { entry ->
                    val custId = entry.arguments?.getLong("customerId") ?: 0L
                    val customer = appData.customers.firstOrNull { it.id == custId }
                    val custJobs = appData.jobs.map { it.job }.filter { it.customerId == custId }
                    val custInvoices = appData.invoices.map { it.invoice }.filter { it.customerId == custId }
                    val custPayments = appData.payments.filter { it.customerId == custId }
                    CustomerProfileScreen(
                        customer = customer,
                        jobs = custJobs,
                        invoices = custInvoices,
                        payments = custPayments,
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Routes.editCustomer(it)) },
                        onDelete = { c -> vm.deleteCustomer(c) { navController.popBackStack() } },
                        onNewJob = { navController.navigate(Routes.newJob(customerId = it)) },
                        onNewInvoice = { navController.navigate(Routes.createInvoice(customerId = it)) },
                        onOpenJob = { navController.navigate(Routes.jobDetail(it)) },
                        onOpenInvoice = { navController.navigate(Routes.invoiceDetail(it)) }
                    )
                }

                // 10. Edit Customer
                composable(
                    route = Routes.EDIT_CUSTOMER,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                ) { entry ->
                    val custId = entry.arguments?.getLong("customerId") ?: 0L
                    val customer = appData.customers.firstOrNull { it.id == custId }
                    CustomerFormScreen(
                        existing = customer,
                        onBack = { navController.popBackStack() },
                        onSave = { c ->
                            vm.saveCustomer(c) { navController.popBackStack() }
                        }
                    )
                }

                // 11. Services & Categories
                composable(Routes.SERVICES) {
                    ServicesScreen(
                        categories = appData.categories,
                        services = appData.services,
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onAddService = { navController.navigate(Routes.ADD_SERVICE) },
                        onEditService = { navController.navigate(Routes.editService(it)) },
                        onToggleActive = { vm.toggleServiceActive(it) },
                        onDeleteService = { vm.deleteService(it) },
                        onAddCategory = { vm.addCategory(it) },
                        onRenameCategory = { cat, newName -> vm.renameCategory(cat, newName) },
                        onDeleteCategory = { vm.deleteCategory(it) }
                    )
                }

                // 12. Add Service
                composable(Routes.ADD_SERVICE) {
                    ServiceFormScreen(
                        existing = null,
                        categories = appData.categories,
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onSave = { s -> vm.saveService(s) { navController.popBackStack() } }
                    )
                }

                // 13. Edit Service
                composable(
                    route = Routes.EDIT_SERVICE,
                    arguments = listOf(navArgument("serviceId") { type = NavType.LongType })
                ) { entry ->
                    val svcId = entry.arguments?.getLong("serviceId") ?: 0L
                    val service = appData.services.firstOrNull { it.id == svcId }
                    ServiceFormScreen(
                        existing = service,
                        categories = appData.categories,
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onSave = { s -> vm.saveService(s) { navController.popBackStack() } }
                    )
                }

                // 14. Invoices List
                composable(Routes.INVOICES) {
                    InvoicesListScreen(
                        invoices = appData.invoices,
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onCreateInvoice = { navController.navigate(Routes.createInvoice()) },
                        onOpenInvoice = { navController.navigate(Routes.invoiceDetail(it)) }
                    )
                }

                // 15. Create Invoice
                composable(
                    route = Routes.CREATE_INVOICE,
                    arguments = listOf(
                        navArgument("jobId") { type = NavType.LongType; defaultValue = -1L },
                        navArgument("customerId") { type = NavType.LongType; defaultValue = -1L }
                    )
                ) { entry ->
                    val jobId = entry.arguments?.getLong("jobId")?.takeIf { it > 0 }
                    val custId = entry.arguments?.getLong("customerId")?.takeIf { it > 0 }
                    val sourceJob = jobId?.let { id -> appData.jobs.firstOrNull { it.job.id == id } }
                    var suggestedNumber by remember { mutableStateOf("INV-001") }
                    LaunchedEffect(Unit) { suggestedNumber = vm.repository.generateNextInvoiceNumber() }
                    InvoiceFormScreen(
                        existing = null,
                        sourceJob = sourceJob,
                        preselectedCustomerId = custId,
                        customers = appData.customers,
                        services = appData.services,
                        suggestedInvoiceNumber = suggestedNumber,
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onSave = { inv, items, method ->
                            vm.saveInvoice(inv, items, method) { id ->
                                navController.navigate(Routes.invoiceDetail(id)) {
                                    popUpTo(Routes.CREATE_INVOICE) { inclusive = true }
                                }
                            }
                        }
                    )
                }

                // Edit Invoice
                composable(
                    route = Routes.EDIT_INVOICE,
                    arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
                ) { entry ->
                    val invId = entry.arguments?.getLong("invoiceId") ?: 0L
                    val existing = appData.invoices.firstOrNull { it.invoice.id == invId }
                    InvoiceFormScreen(
                        existing = existing,
                        sourceJob = null,
                        preselectedCustomerId = null,
                        customers = appData.customers,
                        services = appData.services,
                        suggestedInvoiceNumber = existing?.invoice?.invoiceNumber ?: "INV-001",
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onSave = { inv, items, method ->
                            vm.saveInvoice(inv, items, method) { navController.popBackStack() }
                        }
                    )
                }

                // 16. Invoice Details
                composable(
                    route = Routes.INVOICE_DETAIL,
                    arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
                ) { entry ->
                    val invId = entry.arguments?.getLong("invoiceId") ?: 0L
                    val iw = appData.invoices.firstOrNull { it.invoice.id == invId }
                    InvoiceDetailScreen(
                        invoiceWithItems = iw,
                        settings = appData.settings,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Routes.editInvoice(it)) },
                        onPreviewPdf = { navController.navigate(Routes.pdfInvoicePreview(it)) },
                        onRecordPayment = { inv, amt, method, note, date ->
                            vm.recordPayment(inv, amt, method, note, date)
                        },
                        onDelete = { inv -> vm.deleteInvoice(inv) { navController.popBackStack() } },
                        onMessage = { vm.emitMessage(it) }
                    )
                }

                // 17. PDF Invoice Preview
                composable(
                    route = Routes.PDF_INVOICE_PREVIEW,
                    arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
                ) { entry ->
                    val invId = entry.arguments?.getLong("invoiceId") ?: 0L
                    val iw = appData.invoices.firstOrNull { it.invoice.id == invId }
                    PdfInvoicePreviewScreen(
                        invoiceWithItems = iw,
                        settings = appData.settings,
                        onBack = { navController.popBackStack() },
                        onMessage = { vm.emitMessage(it) }
                    )
                }

                // 18. Expense List
                composable(Routes.EXPENSES) {
                    ExpensesListScreen(
                        expenses = appData.expenses,
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onAddExpense = { navController.navigate(Routes.ADD_EXPENSE) },
                        onEditExpense = { navController.navigate(Routes.editExpense(it)) },
                        onDeleteExpense = { vm.deleteExpense(it) }
                    )
                }

                // 19. Add Expense
                composable(Routes.ADD_EXPENSE) {
                    ExpenseFormScreen(
                        existing = null,
                        jobs = appData.jobs.map { it.job },
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onSave = { e -> vm.saveExpense(e) { navController.popBackStack() } }
                    )
                }

                // 20. Edit Expense
                composable(
                    route = Routes.EDIT_EXPENSE,
                    arguments = listOf(navArgument("expenseId") { type = NavType.LongType })
                ) { entry ->
                    val expId = entry.arguments?.getLong("expenseId") ?: 0L
                    val exp = appData.expenses.firstOrNull { it.id == expId }
                    ExpenseFormScreen(
                        existing = exp,
                        jobs = appData.jobs.map { it.job },
                        currency = appData.currency,
                        onBack = { navController.popBackStack() },
                        onSave = { e -> vm.saveExpense(e) { navController.popBackStack() } }
                    )
                }

                // 21. Reports Dashboard
                composable(Routes.REPORTS) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    ReportsDashboardScreen(
                        data = appData,
                        computeReport = { filter, cs, ce -> vm.computeReportSummary(appData, filter, cs, ce) },
                        onOpenSalesReport = { navController.navigate(Routes.SALES_REPORT) },
                        onOpenExpenseReport = { navController.navigate(Routes.EXPENSE_REPORT) },
                        onOpenProfitReport = { navController.navigate(Routes.PROFIT_REPORT) },
                        onOpenCustomerHistory = { navController.navigate(Routes.CUSTOMER_HISTORY) },
                        onExportCsv = { type, uri -> vm.exportCsvToUri(context, uri, type) { _, _ -> } },
                        onMessage = { vm.emitMessage(it) }
                    )
                }

                // 22. Sales Report
                composable(Routes.SALES_REPORT) {
                    SalesReportScreen(
                        data = appData,
                        computeReport = { filter, cs, ce -> vm.computeReportSummary(appData, filter, cs, ce) },
                        onBack = { navController.popBackStack() },
                        onOpenInvoice = { navController.navigate(Routes.invoiceDetail(it)) }
                    )
                }

                // 23. Expense Report
                composable(Routes.EXPENSE_REPORT) {
                    ExpenseReportScreen(
                        data = appData,
                        onBack = { navController.popBackStack() },
                        onOpenExpense = { navController.navigate(Routes.editExpense(it)) }
                    )
                }

                // 24. Profit Report
                composable(Routes.PROFIT_REPORT) {
                    ProfitReportScreen(
                        data = appData,
                        computeReport = { filter, cs, ce -> vm.computeReportSummary(appData, filter, cs, ce) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 25. Customer History
                composable(Routes.CUSTOMER_HISTORY) {
                    CustomerHistoryScreen(
                        data = appData,
                        summaries = customerSummaries,
                        onBack = { navController.popBackStack() },
                        onOpenCustomer = { navController.navigate(Routes.customerProfile(it)) },
                        onOpenJob = { navController.navigate(Routes.jobDetail(it)) }
                    )
                }

                // More hub
                composable(Routes.MORE) {
                    MoreScreen(
                        settings = appData.settings,
                        onOpenServices = { navController.navigate(Routes.SERVICES) },
                        onOpenInvoices = { navController.navigate(Routes.INVOICES) },
                        onOpenExpenses = { navController.navigate(Routes.EXPENSES) },
                        onOpenHistory = { navController.navigate(Routes.CUSTOMER_HISTORY) },
                        onOpenBusinessProfile = { navController.navigate(Routes.BUSINESS_PROFILE) },
                        onOpenBackupRestore = { navController.navigate(Routes.BACKUP_RESTORE) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenAbout = { navController.navigate(Routes.ABOUT) }
                    )
                }

                // 26. Backup & Restore
                composable(Routes.BACKUP_RESTORE) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    BackupRestoreScreen(
                        onBack = { navController.popBackStack() },
                        onCreateBackup = { uri, cb -> vm.writeBackupToUri(context, uri, cb) },
                        onValidateBackup = { uri, cb -> vm.validateBackupFromUri(context, uri, cb) },
                        onConfirmRestore = { json, cb -> vm.restoreBackupFromJson(json, cb) },
                        onExportCsv = { type, uri, cb -> vm.exportCsvToUri(context, uri, type, cb) }
                    )
                }

                // 27. Business Profile
                composable(Routes.BUSINESS_PROFILE) {
                    BusinessProfileScreen(
                        settings = appData.settings,
                        onBack = { navController.popBackStack() },
                        onSave = { vm.saveSettings(it, "Business profile saved.") }
                    )
                }

                // 28. Settings
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        settings = appData.settings,
                        onBack = { navController.popBackStack() },
                        onSave = { vm.saveSettings(it, "Settings saved.") },
                        onOpenBusinessProfile = { navController.navigate(Routes.BUSINESS_PROFILE) },
                        onOpenBackupRestore = { navController.navigate(Routes.BACKUP_RESTORE) },
                        onOpenAbout = { navController.navigate(Routes.ABOUT) }
                    )
                }

                // 29. About Cool Tech
                composable(Routes.ABOUT) {
                    AboutScreen(
                        settings = appData.settings,
                        onBack = { navController.popBackStack() },
                        onMessage = { vm.emitMessage(it) }
                    )
                }
            }

            if (isLoading) {
                FullScreenLoadingOverlay()
            }
        }
    }
}
