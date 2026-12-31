package com.example.models

enum class JobStatus(val displayName: String) {
    PENDING("Pending"),
    SCHEDULED("Scheduled"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromString(value: String?): JobStatus {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PENDING
        }
    }
}

enum class PaymentStatus(val displayName: String) {
    UNPAID("Unpaid"),
    PARTIALLY_PAID("Partially Paid"),
    PAID("Paid");

    companion object {
        fun fromString(value: String?): PaymentStatus {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: UNPAID
        }
    }
}

enum class DateRangeFilter(val displayName: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    THIS_YEAR("This Year"),
    CUSTOM("Custom")
}

object PaymentMethods {
    val ALL = listOf(
        "Cash",
        "JazzCash",
        "Easypaisa",
        "Bank Transfer",
        "Other"
    )
}

object ExpenseCategories {
    val ALL = listOf(
        "Spare Parts",
        "Tools",
        "Transport",
        "Electricity",
        "Rent",
        "Staff Payments",
        "Other Expenses"
    )
}

object DefaultServiceCategories {
    val ALL = listOf(
        "Air Conditioner",
        "Refrigerator",
        "Washing Machine",
        "Oven",
        "Microwave",
        "Electrical Work",
        "Bulbs and Lighting",
        "Other Home Appliances",
        "Other Services"
    )
}

object JobItemType {
    const val SERVICE = "SERVICE"
    const val PART = "PART"
}
