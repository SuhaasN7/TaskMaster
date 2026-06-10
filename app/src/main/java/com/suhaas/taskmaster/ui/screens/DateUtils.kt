package com.suhaas.taskmaster.ui.screens

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatDueDate(millis: Long): String {
    val formatter = SimpleDateFormat("MMM d", Locale.getDefault())
    return formatter.format(Date(millis))
}