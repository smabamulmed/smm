package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val idrFormat: NumberFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))

fun formatRupiah(amount: Int): String = "Rp${idrFormat.format(amount)}"

fun formatTimestamp(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.forLanguageTag("id-ID")).format(Date(millis))

fun generateSessionCode(): String {
    val suffix = (1000..9999).random()
    return "KB-$suffix"
}
