package com.example.navigation

object Routes {
    const val SPLASH = "splash"
    const val DASHBOARD = "dashboard"
    const val JOBS = "jobs"
    const val NEW_JOB = "job_new?customerId={customerId}"
    const val JOB_DETAIL = "job_detail/{jobId}"
    const val EDIT_JOB = "job_edit/{jobId}"

    const val CUSTOMERS = "customers"
    const val ADD_CUSTOMER = "customer_add"
    const val CUSTOMER_PROFILE = "customer_profile/{customerId}"
    const val EDIT_CUSTOMER = "customer_edit/{customerId}"

    const val SERVICES = "services"
    const val ADD_SERVICE = "service_add"
    const val EDIT_SERVICE = "service_edit/{serviceId}"

    const val INVOICES = "invoices"
    const val CREATE_INVOICE = "invoice_create?jobId={jobId}&customerId={customerId}"
    const val EDIT_INVOICE = "invoice_edit/{invoiceId}"
    const val INVOICE_DETAIL = "invoice_detail/{invoiceId}"
    const val PDF_INVOICE_PREVIEW = "invoice_pdf/{invoiceId}"

    const val EXPENSES = "expenses"
    const val ADD_EXPENSE = "expense_add"
    const val EDIT_EXPENSE = "expense_edit/{expenseId}"

    const val REPORTS = "reports"
    const val SALES_REPORT = "report_sales"
    const val EXPENSE_REPORT = "report_expenses"
    const val PROFIT_REPORT = "report_profit"
    const val CUSTOMER_HISTORY = "customer_history"

    const val MORE = "more"
    const val BACKUP_RESTORE = "backup_restore"
    const val BUSINESS_PROFILE = "business_profile"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun newJob(customerId: Long? = null): String =
        if (customerId != null && customerId > 0) "job_new?customerId=$customerId" else "job_new?customerId=-1"

    fun jobDetail(jobId: Long): String = "job_detail/$jobId"
    fun editJob(jobId: Long): String = "job_edit/$jobId"

    fun customerProfile(customerId: Long): String = "customer_profile/$customerId"
    fun editCustomer(customerId: Long): String = "customer_edit/$customerId"

    fun editService(serviceId: Long): String = "service_edit/$serviceId"

    fun createInvoice(jobId: Long? = null, customerId: Long? = null): String =
        "invoice_create?jobId=${jobId ?: -1}&customerId=${customerId ?: -1}"

    fun editInvoice(invoiceId: Long): String = "invoice_edit/$invoiceId"
    fun invoiceDetail(invoiceId: Long): String = "invoice_detail/$invoiceId"
    fun pdfInvoicePreview(invoiceId: Long): String = "invoice_pdf/$invoiceId"

    fun editExpense(expenseId: Long): String = "expense_edit/$expenseId"

    val bottomNavRoutes = setOf(DASHBOARD, JOBS, CUSTOMERS, REPORTS, MORE)
}
