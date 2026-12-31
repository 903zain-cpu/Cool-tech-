package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.HomeRepairService
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.CoolCard
import com.example.ui.components.CoolHeroCard
import com.example.ui.components.CoolTopBar
import com.example.ui.components.HeroMiniBarChart
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.JobStatusBadge
import com.example.ui.components.MetricTile
import com.example.ui.components.QuickActionTile
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoolBackground
import com.example.ui.theme.CoolBlueLight
import com.example.ui.theme.CoolBluePrimary
import com.example.ui.theme.CoolDivider
import com.example.ui.theme.CoolError
import com.example.ui.theme.CoolErrorBg
import com.example.ui.theme.CoolPurple
import com.example.ui.theme.CoolPurpleBg
import com.example.ui.theme.CoolSuccess
import com.example.ui.theme.CoolSuccessBg
import com.example.ui.theme.CoolTextPrimary
import com.example.ui.theme.CoolTextSecondary
import com.example.ui.theme.CoolWarning
import com.example.ui.theme.CoolWarningBg
import com.example.utilities.Formatters
import com.example.viewmodels.DashboardState

@Composable
fun DashboardScreen(
    state: DashboardState,
    onNewJob: () -> Unit,
    onNewInvoice: () -> Unit,
    onAddCustomer: () -> Unit,
    onAddExpense: () -> Unit,
    onManageServices: () -> Unit,
    onViewReports: () -> Unit,
    onViewJobs: () -> Unit,
    onViewCustomers: () -> Unit,
    onViewInvoices: () -> Unit,
    onOpenJobDetail: (Long) -> Unit
) {
    val currency = state.settings.currencySymbol.ifBlank { "Rs." }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CoolBackground)
    ) {
        CoolTopBar(
            title = state.settings.businessName.ifBlank { "Cool Tech" },
            subtitle = state.settings.tagline.ifBlank { "Home Appliance Repair & Maintenance" },
            leadingContent = {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    modifier = Modifier.size(36.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_cool_tech_logo),
                        contentDescription = "Cool Tech Logo",
                        modifier = Modifier.padding(4.dp)
                    )
                }
            },
            actions = {
                IconButton(onClick = onViewInvoices) {
                    BadgedBox(
                        badge = {
                            if (state.unpaidBills > 0) {
                                Badge(containerColor = CoolError) {
                                    Text(
                                        state.unpaidBills.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Unpaid bills",
                            tint = Color.White
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Welcome greeting
            item {
                Column {
                    Text(
                        text = "Welcome Back!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CoolTextPrimary
                    )
                    Text(
                        text = "Your business overview from saved offline records.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoolTextSecondary
                    )
                }
            }

            // Blue Hero Today's Sales Card
            item {
                CoolHeroCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Today's Sales",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = Formatters.formatCurrency(state.todaySales, currency),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 27.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Cash Received: ${Formatters.formatCurrency(state.todayCashReceived, currency)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        HeroMiniBarChart(
                            points = state.chartPoints,
                            modifier = Modifier
                                .width(84.dp)
                                .height(58.dp)
                        )
                    }
                }
            }

            // Today's Expenses & Today's Est. Profit
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Today Expenses",
                        value = Formatters.formatCurrency(state.todayExpenses, currency),
                        icon = Icons.Outlined.AccountBalanceWallet,
                        tint = CoolError,
                        backgroundColor = CoolErrorBg,
                        modifier = Modifier.weight(1f),
                        onClick = onAddExpense
                    )
                    MetricTile(
                        label = "Today Profit (Est.)",
                        value = Formatters.formatCurrency(state.todayEstProfit, currency),
                        icon = Icons.Outlined.TrendingUp,
                        tint = CoolSuccess,
                        backgroundColor = CoolSuccessBg,
                        modifier = Modifier.weight(1f),
                        onClick = onViewReports
                    )
                }
            }

            // Operational Counters Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            label = "Customers",
                            value = state.totalCustomers.toString(),
                            icon = Icons.Outlined.People,
                            tint = CoolBluePrimary,
                            backgroundColor = CoolBlueLight,
                            modifier = Modifier.weight(1f),
                            onClick = onViewCustomers
                        )
                        MetricTile(
                            label = "Pending Jobs",
                            value = state.pendingJobs.toString(),
                            icon = Icons.Outlined.PendingActions,
                            tint = CoolWarning,
                            backgroundColor = CoolWarningBg,
                            modifier = Modifier.weight(1f),
                            onClick = onViewJobs
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            label = "Completed Jobs",
                            value = state.completedJobs.toString(),
                            icon = Icons.Outlined.CheckCircle,
                            tint = CoolSuccess,
                            backgroundColor = CoolSuccessBg,
                            modifier = Modifier.weight(1f),
                            onClick = onViewJobs
                        )
                        MetricTile(
                            label = "Unpaid Bills",
                            value = state.unpaidBills.toString(),
                            icon = Icons.Outlined.Description,
                            tint = CoolPurple,
                            backgroundColor = CoolPurpleBg,
                            modifier = Modifier.weight(1f),
                            onClick = onViewInvoices
                        )
                    }
                }
            }

            // Quick Actions (all 6 required actions)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Quick Actions")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            label = "New Job",
                            icon = Icons.Outlined.AddTask,
                            onClick = onNewJob,
                            modifier = Modifier.weight(1f),
                            testTag = "quick_new_job"
                        )
                        QuickActionTile(
                            label = "New Invoice",
                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                            onClick = onNewInvoice,
                            modifier = Modifier.weight(1f),
                            testTag = "quick_new_invoice"
                        )
                        QuickActionTile(
                            label = "Add Customer",
                            icon = Icons.Outlined.PersonAdd,
                            onClick = onAddCustomer,
                            modifier = Modifier.weight(1f),
                            testTag = "quick_add_customer"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            label = "Add Expense",
                            icon = Icons.Outlined.MoneyOff,
                            onClick = onAddExpense,
                            modifier = Modifier.weight(1f),
                            testTag = "quick_add_expense"
                        )
                        QuickActionTile(
                            label = "Manage Services",
                            icon = Icons.Outlined.HomeRepairService,
                            onClick = onManageServices,
                            modifier = Modifier.weight(1f),
                            testTag = "quick_manage_services"
                        )
                        QuickActionTile(
                            label = "View Reports",
                            icon = Icons.Outlined.Assessment,
                            onClick = onViewReports,
                            modifier = Modifier.weight(1f),
                            testTag = "quick_view_reports"
                        )
                    }
                }
            }

            // Income vs Expenses Chart
            item {
                CoolCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Income vs Expenses",
                                style = MaterialTheme.typography.titleMedium,
                                color = CoolTextPrimary
                            )
                            Text(
                                "Last 7 days • Month Sales: ${Formatters.formatCurrency(state.monthSales, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolTextSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    IncomeExpenseBarChart(points = state.chartPoints)
                }
            }

            // Recent Jobs
            item {
                CoolCard {
                    SectionHeader(
                        title = "Recent Jobs",
                        actionText = "View All",
                        onAction = onViewJobs
                    )
                    Spacer(Modifier.height(6.dp))
                    if (state.recentJobs.isEmpty()) {
                        Text(
                            "No jobs recorded yet. Tap \"New Job\" to create your first job.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolTextSecondary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        state.recentJobs.forEachIndexed { idx, jobWithItems ->
                            val job = jobWithItems.job
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenJobDetail(job.id) }
                                    .padding(vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(CoolBlueLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Build, contentDescription = null, tint = CoolBluePrimary, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "${job.jobNumber} • ${job.customerName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CoolTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${Formatters.formatDate(job.serviceDate)} • ${Formatters.formatCurrency(job.totalAmount, currency)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoolTextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                JobStatusBadge(job.status)
                            }
                            if (idx < state.recentJobs.lastIndex) {
                                HorizontalDivider(color = CoolDivider)
                            }
                        }
                    }
                }
            }

            // Recent Transactions
            item {
                CoolCard {
                    SectionHeader(
                        title = "Recent Transactions",
                        actionText = "Reports",
                        onAction = onViewReports
                    )
                    Spacer(Modifier.height(6.dp))
                    if (state.recentTransactions.isEmpty()) {
                        Text(
                            "No payments or expenses recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolTextSecondary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        state.recentTransactions.forEachIndexed { idx, tx ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(if (tx.isIncome) CoolSuccessBg else CoolErrorBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (tx.isIncome) Icons.Outlined.TrendingUp else Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = if (tx.isIncome) CoolSuccess else CoolError,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            tx.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CoolTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${tx.subtitle} • ${Formatters.formatShortDate(tx.timestamp)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoolTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${if (tx.isIncome) "+" else "-"}${Formatters.formatCurrency(tx.amount, currency)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (tx.isIncome) CoolSuccess else CoolError
                                )
                            }
                            if (idx < state.recentTransactions.lastIndex) {
                                HorizontalDivider(color = CoolDivider)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
