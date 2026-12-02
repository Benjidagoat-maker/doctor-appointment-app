package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.DoctorModel
import com.example.model.UiState
import com.example.ui.components.DoctorAvatar
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidGlassTopHeader
import com.example.ui.theme.DoctorCareTheme
import com.example.ui.viewmodel.PatientUiEvent
import com.example.ui.viewmodel.PatientViewModel
import com.example.util.SlotGenerator
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorDetailsScreen(
    doctorId: String,
    viewModel: PatientViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DoctorCareTheme.palette
    val hazeState = rememberHazeState()
    val doctorsState by viewModel.doctorsState.collectAsStateWithLifecycle()
    val isBooking by viewModel.isBooking.collectAsStateWithLifecycle()
    val bookedSlots by remember(doctorId) {
        viewModel.observeBookedSlots(doctorId)
    }.collectAsStateWithLifecycle(initialValue = emptySet())

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is PatientUiEvent.BookingSucceeded) {
                onBackClick()
            }
        }
    }

    val doctor = (doctorsState as? UiState.Success)?.data?.firstOrNull { it.id == doctorId }
    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (doctorsState is UiState.Loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.primary)
            }
            return@Box
        }

        if (doctor == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Doctor profile not found.",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("missing_doctor_back_button")
                ) {
                    Text(stringResource(R.string.back))
                }
            }
            return@Box
        }

        val todayMidnight = remember { startOfDayMillis(System.currentTimeMillis()) }
        val firstSelectableDay = remember(doctor.id, doctor.daysOff, doctor.schedule) {
            findFirstSelectableDay(doctor, todayMidnight)
        }
        var selectedDayMillis by rememberSaveable(doctor.id) {
            mutableLongStateOf(firstSelectableDay)
        }
        var selectedSlotMillis by rememberSaveable(doctor.id) {
            mutableStateOf<Long?>(null)
        }
        var showDatePicker by remember { mutableStateOf(false) }
        var showConfirmDialog by remember { mutableStateOf(false) }
        var reasonText by rememberSaveable(doctor.id) { mutableStateOf("") }

        val availableDates = remember(selectedDayMillis, doctor.daysOff, doctor.schedule) {
            buildAvailableDates(doctor, selectedDayMillis)
        }
        val slots = remember(doctor, selectedDayMillis, bookedSlots) {
            SlotGenerator.slotsFor(
                doctor = doctor,
                dayMillis = selectedDayMillis,
                bookedSlotKeys = bookedSlots
            )
        }

        val monthDayFormatter = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
        val dayNameFormatter = remember { SimpleDateFormat("E", Locale.getDefault()) }
        val dayNumFormatter = remember { SimpleDateFormat("d", Locale.getDefault()) }
        val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
        val fullDateTimeFormatter = remember {
            SimpleDateFormat("EEE, MMM d 'at' HH:mm", Locale.getDefault())
        }

        // Scrollable booking content extends full-bleed behind floating top & bottom glass pills
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .hazeSource(hazeState)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = statusTopPadding + 88.dp,
                    bottom = navBottomPadding + 104.dp
                )
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DoctorAvatar(
                        name = doctor.name,
                        avatarUrl = doctor.avatarUrl,
                        size = 56.dp,
                        containerColor = palette.tint,
                        contentColor = palette.glassActiveContent
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doctor.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.ink
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = doctor.specialty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.muted
                        )
                        if (doctor.clinicAddress.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = doctor.clinicAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                if (doctor.active) palette.success else palette.muted
                            )
                    )
                }
            }

            if (doctor.bio.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = doctor.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.date_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { showDatePicker = true },
                    enabled = availableDates.isNotEmpty(),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("open_date_picker_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = palette.glassActiveContent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = monthDayFormatter.format(Date(selectedDayMillis)),
                        color = palette.glassActiveContent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (availableDates.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_dates_available),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(availableDates, key = { it }) { dateMillis ->
                        val selected = dateMillis == selectedDayMillis
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) palette.primary else palette.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) palette.primary else palette.cardBorder
                            ),
                            modifier = Modifier
                                .width(52.dp)
                                .defaultMinSize(minHeight = 64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedDayMillis = dateMillis
                                    selectedSlotMillis = null
                                }
                                .testTag("date_chip_$dateMillis")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = dayNameFormatter.format(Date(dateMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White else palette.muted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = dayNumFormatter.format(Date(dateMillis)),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) Color.White else palette.ink
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = stringResource(R.string.time_label),
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (slots.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.no_times_available),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                val rows = slots.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowSlots ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowSlots.forEach { slotMillis ->
                                val isSelected = selectedSlotMillis == slotMillis
                                OutlinedButton(
                                    onClick = { selectedSlotMillis = slotMillis },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isSelected) palette.primary else palette.cardSurface,
                                        contentColor = if (isSelected) Color.White else palette.ink
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) palette.primary else palette.cardBorder
                                    ),
                                    contentPadding = PaddingValues(vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("time_slot_$slotMillis")
                                ) {
                                    Text(
                                        text = timeFormatter.format(Date(slotMillis)),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            repeat(3 - rowSlots.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.tint,
                border = BorderStroke(1.dp, palette.glassActivePillBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.booking_policy_banner),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.bannerInk,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Floating pill liquid-glass top header
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            LiquidGlassTopHeader(hazeState = hazeState) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.glassActivePillBg,
                        border = BorderStroke(1.dp, palette.glassActivePillBorder)
                    ) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = palette.ink
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.book_appointment),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Floating pill liquid-glass bottom CTA bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            LiquidGlassSurface(
                hazeState = hazeState,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                ) {
                    Button(
                        onClick = { showConfirmDialog = true },
                        enabled = doctor.active && selectedSlotMillis != null && !isBooking,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = Color.White,
                            disabledContainerColor = palette.disabled,
                            disabledContentColor = palette.muted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("confirm_appointment_button")
                    ) {
                        if (isBooking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = if (doctor.active) {
                                    stringResource(R.string.confirm_appointment)
                                } else {
                                    stringResource(R.string.unavailable_right_now)
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (showDatePicker) {
            val maxMillis = todayMidnight + 60L * 24 * 60 * 60_000L
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = localToUtcDatePickerMillis(selectedDayMillis),
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        val localMillis = utcDatePickerToLocalMillis(utcTimeMillis)
                        return localMillis in todayMidnight..maxMillis &&
                            SlotGenerator.isSelectableDay(doctor, localMillis)
                    }
                }
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { utcMillis ->
                                selectedDayMillis = utcDatePickerToLocalMillis(utcMillis)
                                selectedSlotMillis = null
                            }
                            showDatePicker = false
                        }
                    ) {
                        Text(stringResource(R.string.confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        if (showConfirmDialog && selectedSlotMillis != null) {
            val slot = selectedSlotMillis!!
            AlertDialog(
                onDismissRequest = { showConfirmDialog = false },
                title = { Text(stringResource(R.string.confirm_appointment)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Doctor: ${doctor.name}")
                        Text("Specialty: ${doctor.specialty}")
                        if (doctor.clinicAddress.isNotBlank()) {
                            Text("Address: ${doctor.clinicAddress}")
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Date & time: ${fullDateTimeFormatter.format(Date(slot))}",
                            fontWeight = FontWeight.Bold,
                            color = palette.ink
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = reasonText,
                            onValueChange = { reasonText = it },
                            label = { Text(stringResource(R.string.reason_optional_label)) },
                            maxLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("booking_reason_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showConfirmDialog = false
                            viewModel.bookAppointment(doctor, slot, reasonText)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("dialog_confirm_booking_button")
                    ) {
                        Text(stringResource(R.string.confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showConfirmDialog = false }) {
                        Text(stringResource(R.string.back))
                    }
                }
            )
        }
    }
}

private fun startOfDayMillis(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

private fun findFirstSelectableDay(doctor: DoctorModel, todayMidnight: Long): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = todayMidnight }
    for (offset in 0..60) {
        val candidate = cal.timeInMillis
        if (SlotGenerator.isSelectableDay(doctor, candidate)) return candidate
        cal.add(Calendar.DAY_OF_MONTH, 1)
    }
    return todayMidnight
}

private fun buildAvailableDates(doctor: DoctorModel, startMidnight: Long): List<Long> {
    val result = mutableListOf<Long>()
    val cal = Calendar.getInstance().apply { timeInMillis = startMidnight }
    for (offset in 0..60) {
        if (result.size >= 7) break
        val candidate = cal.timeInMillis
        if (SlotGenerator.isSelectableDay(doctor, candidate)) {
            result.add(candidate)
        }
        cal.add(Calendar.DAY_OF_MONTH, 1)
    }
    return result
}

private fun localToUtcDatePickerMillis(localMidnightMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMidnightMillis }
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
    }
    return utc.timeInMillis
}

private fun utcDatePickerToLocalMillis(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    val local = Calendar.getInstance().apply {
        clear()
        set(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
    }
    return local.timeInMillis
}
