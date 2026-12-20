package com.example.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateFormatUtil {
    private val esAr = Locale("es", "AR")

    private val dateTimeFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("dd/MM/yyyy · HH:mm", esAr)
    }

    private val shortDateFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("dd MMM yyyy", esAr)
    }

    private val fileTimestampFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
    }

    fun formatDateTime(epochMillis: Long): String =
        dateTimeFormatter.get()!!.format(Date(epochMillis))

    fun formatShortDate(epochMillis: Long): String =
        shortDateFormatter.get()!!.format(Date(epochMillis))

    fun formatFileTimestamp(epochMillis: Long = System.currentTimeMillis()): String =
        fileTimestampFormatter.get()!!.format(Date(epochMillis))
}
