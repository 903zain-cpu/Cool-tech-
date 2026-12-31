package com.example.utilities

import com.example.models.DateRangeFilter
import java.util.Calendar

data class DateRangeBounds(
    val startMillis: Long,
    val endMillis: Long,
    val label: String
)

object DateRangeUtils {
    fun getBounds(
        filter: DateRangeFilter,
        customStartMillis: Long? = null,
        customEndMillis: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): DateRangeBounds {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }

        fun startOfDay(c: Calendar): Long {
            c.set(Calendar.HOUR_OF_DAY, 0)
            c.set(Calendar.MINUTE, 0)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            return c.timeInMillis
        }

        fun endOfDay(c: Calendar): Long {
            c.set(Calendar.HOUR_OF_DAY, 23)
            c.set(Calendar.MINUTE, 59)
            c.set(Calendar.SECOND, 59)
            c.set(Calendar.MILLISECOND, 999)
            return c.timeInMillis
        }

        return when (filter) {
            DateRangeFilter.TODAY -> {
                val s = startOfDay(cal.clone() as Calendar)
                val e = endOfDay(cal.clone() as Calendar)
                DateRangeBounds(s, e, "Today")
            }

            DateRangeFilter.YESTERDAY -> {
                val y = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
                DateRangeBounds(startOfDay(y.clone() as Calendar), endOfDay(y.clone() as Calendar), "Yesterday")
            }

            DateRangeFilter.THIS_WEEK -> {
                val start = (cal.clone() as Calendar).apply {
                    firstDayOfWeek = Calendar.MONDAY
                    set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                }
                val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
                DateRangeBounds(
                    startOfDay(start),
                    endOfDay(end),
                    "${Formatters.formatShortDate(start.timeInMillis)} – ${Formatters.formatShortDate(end.timeInMillis)}"
                )
            }

            DateRangeFilter.THIS_MONTH -> {
                val start = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
                val end = (cal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                }
                DateRangeBounds(startOfDay(start), endOfDay(end), Formatters.formatMonthYear(nowMillis))
            }

            DateRangeFilter.LAST_MONTH -> {
                val prev = (cal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, -1)
                }
                val end = (prev.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                }
                DateRangeBounds(startOfDay(prev), endOfDay(end), Formatters.formatMonthYear(prev.timeInMillis))
            }

            DateRangeFilter.THIS_YEAR -> {
                val start = (cal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_YEAR, 1)
                }
                val end = (cal.clone() as Calendar).apply {
                    set(Calendar.MONTH, Calendar.DECEMBER)
                    set(Calendar.DAY_OF_MONTH, 31)
                }
                DateRangeBounds(startOfDay(start), endOfDay(end), cal.get(Calendar.YEAR).toString())
            }

            DateRangeFilter.CUSTOM -> {
                val rawStart = customStartMillis ?: startOfDay((cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) })
                val rawEnd = customEndMillis ?: endOfDay(cal.clone() as Calendar)
                val sCal = Calendar.getInstance().apply { timeInMillis = minOf(rawStart, rawEnd) }
                val eCal = Calendar.getInstance().apply { timeInMillis = maxOf(rawStart, rawEnd) }
                DateRangeBounds(
                    startOfDay(sCal),
                    endOfDay(eCal),
                    "${Formatters.formatShortDate(sCal.timeInMillis)} – ${Formatters.formatShortDate(eCal.timeInMillis)}"
                )
            }
        }
    }

    fun isInRange(timestamp: Long, bounds: DateRangeBounds): Boolean {
        return timestamp in bounds.startMillis..bounds.endMillis
    }

    fun startOfToday(nowMillis: Long = System.currentTimeMillis()): Long {
        return getBounds(DateRangeFilter.TODAY, nowMillis = nowMillis).startMillis
    }

    fun endOfToday(nowMillis: Long = System.currentTimeMillis()): Long {
        return getBounds(DateRangeFilter.TODAY, nowMillis = nowMillis).endMillis
    }
}
