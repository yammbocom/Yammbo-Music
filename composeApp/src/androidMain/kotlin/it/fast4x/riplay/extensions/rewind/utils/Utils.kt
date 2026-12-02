package it.fast4x.riplay.extensions.rewind.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import it.fast4x.riplay.data.Database
import kotlinx.coroutines.Dispatchers
import java.util.Calendar
import kotlin.collections.listOf

fun getRewindYear(): Int {
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
    return when (currentMonth) {
        0 -> currentYear - 1
        11 -> currentYear
        else -> 0
    }
}

@Composable
fun getRewindYears(limit: Int = 5): List<Int> {
    val yearsList = remember {
        Database.rewindYears(limit = limit)
    }.collectAsState(initial = null, context = Dispatchers.IO)
    val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    return yearsList.value?.dropWhile { if(currentMonth in listOf(10,11)) false else it == currentYear } ?: emptyList()
}
