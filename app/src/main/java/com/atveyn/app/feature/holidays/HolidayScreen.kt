package com.atveyn.app.feature.holidays

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atveyn.app.core.database.entity.HolidayEntity
import com.atveyn.app.core.designsystem.components.GlassCard
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.JetBrainsMonoFamily
import com.atveyn.app.core.util.DateTimeUtils
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HolidayScreen(
    viewModel: HolidayViewModel,
    onNavigateBack: () -> Unit
) {
    val palette = AtveynTheme.palette
    val holidays by viewModel.holidays.collectAsState()
    val holidayDatesMap = remember(holidays) { holidays.associateBy { it.date } }

    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var prefilledDate by remember { mutableStateOf(DateTimeUtils.todayDate()) }
    var selectedHolidayToRemove by remember { mutableStateOf<HolidayEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Holidays & Days Off", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Text(
                            text = "${holidays.size} days excluded from absences",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    prefilledDate = DateTimeUtils.todayDate()
                    showAddDialog = true
                },
                containerColor = palette.accentFill,
                contentColor = palette.onAccentFill,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Holiday")
            }
        },
        containerColor = palette.bg
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = palette.accentSoft
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Tap any date on the calendar below to mark or remove a holiday. Holiday sessions are excluded from absences.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            // Interactive Monthly Calendar Card
            item {
                HolidayCalendarCard(
                    month = currentMonth,
                    holidayDates = holidayDatesMap,
                    onPrevMonth = { currentMonth = currentMonth.minusMonths(1) },
                    onNextMonth = { currentMonth = currentMonth.plusMonths(1) },
                    onDateClick = { date ->
                        val dateStr = DateTimeUtils.formatDate(date)
                        val existing = holidayDatesMap[dateStr]
                        if (existing != null) {
                            selectedHolidayToRemove = existing
                        } else {
                            prefilledDate = dateStr
                            showAddDialog = true
                        }
                    }
                )
            }

            if (holidays.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.EventAvailable,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(46.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No Holidays Logged",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap any date above or use + to add holidays or vacations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            } else {
                item {
                    Text(
                        text = "LOGGED HOLIDAYS (${holidays.size})",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = palette.accent,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }
                items(holidays, key = { it.id }) { holiday ->
                    HolidayCard(
                        holiday = holiday,
                        onDelete = { viewModel.deleteHoliday(holiday) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    if (showAddDialog) {
        AddHolidayDialog(
            initialDate = prefilledDate,
            onDismiss = { showAddDialog = false },
            onAddSingle = { date, name ->
                viewModel.addSingleHoliday(date, name)
                showAddDialog = false
            },
            onAddRange = { start, end, name ->
                viewModel.addHolidayRange(start, end, name)
                showAddDialog = false
            }
        )
    }

    val toRemove = selectedHolidayToRemove
    if (toRemove != null) {
        AlertDialog(
            onDismissRequest = { selectedHolidayToRemove = null },
            title = { Text(toRemove.name, fontWeight = FontWeight.Bold) },
            text = {
                Text("Marked as holiday on ${DateTimeUtils.formatDisplayDate(toRemove.date)}. Remove this holiday?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteHoliday(toRemove)
                        selectedHolidayToRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.statusAbsent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Remove Holiday", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedHolidayToRemove = null }) {
                    Text("Keep")
                }
            }
        )
    }
}

@Composable
private fun HolidayCalendarCard(
    month: YearMonth,
    holidayDates: Map<String, HolidayEntity>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDateClick: (LocalDate) -> Unit
) {
    val palette = AtveynTheme.palette
    val today = remember { LocalDate.now() }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month", tint = palette.textPrimary)
                }
                Text(
                    text = month.format(monthFormatter).uppercase(Locale.US),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp,
                    color = palette.textPrimary
                )
                IconButton(onClick = onNextMonth, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month", tint = palette.textPrimary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEachIndexed { idx, label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (idx == 6) palette.accent else palette.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedContent(
                targetState = month,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "HolidayCalendarMonth"
            ) { targetMonth ->
                val firstDay = targetMonth.atDay(1)
                val offset = firstDay.dayOfWeek.value - 1 // Monday = 0 .. Sunday = 6
                val totalDays = targetMonth.lengthOfMonth()
                val cells = offset + totalDays
                val rows = (cells + 6) / 7

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (c in 0 until 7) {
                                val index = r * 7 + c
                                val dayNum = index - offset + 1
                                if (dayNum in 1..totalDays) {
                                    val date = targetMonth.atDay(dayNum)
                                    val dateStr = DateTimeUtils.formatDate(date)
                                    val isHoliday = holidayDates.containsKey(dateStr)
                                    val isToday = date == today

                                    val cellBg = when {
                                        isHoliday -> palette.accentFill
                                        isToday -> palette.accentSoft
                                        else -> palette.surfaceHighlight
                                    }
                                    val cellBorder = when {
                                        isHoliday -> palette.accentFill
                                        isToday -> palette.accent
                                        else -> Color.Transparent
                                    }
                                    val cellText = when {
                                        isHoliday -> palette.onAccentFill
                                        isToday -> palette.accent
                                        c == 6 -> palette.textSecondary.copy(alpha = 0.7f)
                                        else -> palette.textPrimary
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(cellBg)
                                            .then(
                                                if (cellBorder != Color.Transparent) {
                                                    Modifier.border(1.2.dp, cellBorder, RoundedCornerShape(10.dp))
                                                } else Modifier
                                            )
                                            .clickable { onDateClick(date) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            fontWeight = if (isHoliday || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = cellText
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HolidayCard(
    holiday: HolidayEntity,
    onDelete: () -> Unit
) {
    val palette = AtveynTheme.palette
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(palette.accentFill)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = holiday.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = DateTimeUtils.formatDisplayDate(holiday.date),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = palette.statusAbsent
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddHolidayDialog(
    initialDate: String = DateTimeUtils.todayDate(),
    onDismiss: () -> Unit,
    onAddSingle: (String, String) -> Unit,
    onAddRange: (String, String, String) -> Unit
) {
    val palette = AtveynTheme.palette
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Single Date, 1 = Date Range
    var name by remember { mutableStateOf("") }
    var singleDate by remember { mutableStateOf(initialDate) }
    var startDate by remember { mutableStateOf(initialDate) }
    var endDate by remember { mutableStateOf(initialDate) }

    var showSingleDatePicker by remember { mutableStateOf(false) }
    var showRangeDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Holiday / Day Off", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Theme-aware Single / Range Segmented Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceHighlight)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Single Date", "Date Range").forEachIndexed { idx, label ->
                        val selected = tabIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) palette.accentFill else Color.Transparent)
                                .clickable { tabIndex = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) palette.onAccentFill else palette.textSecondary
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Holiday Name") },
                    placeholder = { Text("e.g. Festival, Exam Prep") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                if (tabIndex == 0) {
                    OutlinedButton(
                        onClick = { showSingleDatePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = DateTimeUtils.formatDisplayDate(singleDate),
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { showRangeDatePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${DateTimeUtils.formatDisplayDate(startDate)} → ${DateTimeUtils.formatDisplayDate(endDate)}",
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val label = name.trim().ifEmpty { "Holiday" }
                    if (tabIndex == 0) {
                        onAddSingle(singleDate, label)
                    } else {
                        onAddRange(startDate, endDate, label)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentFill,
                    contentColor = palette.onAccentFill
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Add Holiday", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showSingleDatePicker) {
        val initialMillis = remember(singleDate) {
            runCatching {
                DateTimeUtils.parseDate(singleDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrNull()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showSingleDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            singleDate = DateTimeUtils.formatDate(picked)
                        }
                        showSingleDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showSingleDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showRangeDatePicker) {
        val startMillis = remember(startDate) {
            runCatching {
                DateTimeUtils.parseDate(startDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrNull()
        }
        val endMillis = remember(endDate) {
            runCatching {
                DateTimeUtils.parseDate(endDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrNull()
        }
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = startMillis,
            initialSelectedEndDateMillis = endMillis
        )
        DatePickerDialog(
            onDismissRequest = { showRangeDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = rangeState.selectedStartDateMillis
                        val e = rangeState.selectedEndDateMillis ?: s
                        if (s != null && e != null) {
                            val sd = Instant.ofEpochMilli(s).atZone(ZoneOffset.UTC).toLocalDate()
                            val ed = Instant.ofEpochMilli(e).atZone(ZoneOffset.UTC).toLocalDate()
                            startDate = DateTimeUtils.formatDate(sd)
                            endDate = DateTimeUtils.formatDate(ed)
                        }
                        showRangeDatePicker = false
                    }
                ) { Text("Apply Range") }
            },
            dismissButton = {
                TextButton(onClick = { showRangeDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(
                state = rangeState,
                modifier = Modifier.height(440.dp)
            )
        }
    }
}
