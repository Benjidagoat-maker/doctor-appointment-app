package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AppointmentModel
import com.example.model.UiState
import com.example.ui.components.LiquidGlassTopHeader
import com.example.ui.theme.DoctorCareTheme
import com.example.ui.viewmodel.PatientViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AppointmentsScreen(
    viewModel: PatientViewModel,
    hazeState: HazeState,
    bottomOverlayPadding: Dp,
    modifier: Modifier = Modifier
) {
    val palette = DoctorCareTheme.palette
    val appointmentsState by viewModel.appointmentsState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var appointmentToCancel by remember { mutableStateOf<AppointmentModel?>(null) }

    val tabTitles = listOf(
        stringResource(R.string.tab_upcoming),
        stringResource(R.string.tab_past),
        stringResource(R.string.tab_cancelled)
    )

    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val allAppointments = (appointmentsState as? UiState.Success)?.data.orEmpty()
    val now = remember(allAppointments) { System.currentTimeMillis() }
    val upcoming = remember(allAppointments, now) {
        allAppointments.filter { !it.isCancelled && !it.isCompleted && !it.isNoShow && it.dateMillis > now }
            .sortedBy { it.dateMillis }
    }
    val past = remember(allAppointments, now) {
        allAppointments.filter {
            !it.isCancelled && (it.dateMillis <= now || it.isCompleted || it.isNoShow)
        }.sortedByDescending { it.dateMillis }
    }
    val cancelled = remember(allAppointments) {
        allAppointments.filter { it.isCancelled }
            .sortedByDescending { it.dateMillis }
    }
    val upcomingCount = upcoming.size
    val dateFormatter = remember { SimpleDateFormat("EEE d, HH:mm", Locale.getDefault()) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = statusTopPadding + 88.dp,
                bottom = navBottomPadding + bottomOverlayPadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .hazeSource(hazeState)
        ) {
            item(key = "segmented_tabs") {
                Surface(
                    shape = CircleShape,
                    color = palette.segmentTrack,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabTitles.forEachIndexed { index, title ->
                            val isSelected = selectedTab == index
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) palette.segmentSelected else Color.Transparent,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "apptTabBg"
                            )
                            Surface(
                                shape = CircleShape,
                                color = bg,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(CircleShape)
                                    .clickable { selectedTab = index }
                                    .testTag("appointments_tab_${title.lowercase(Locale.ROOT)}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) palette.ink else palette.muted,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (val state = appointmentsState) {
                is UiState.Loading -> {
                    item(key = "loading_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 72.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = palette.primary)
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "error_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 56.dp, horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state.message,
                                color = palette.danger,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val displayed = when (selectedTab) {
                        0 -> upcoming
                        1 -> past
                        else -> cancelled
                    }

                    if (displayed.isEmpty()) {
                        item(key = "empty_state") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 56.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Outlined.EventBusy,
                                        contentDescription = null,
                                        tint = palette.muted.copy(alpha = 0.7f),
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = if (selectedTab == 0) {
                                            stringResource(R.string.no_upcoming_appointments)
                                        } else {
                                            stringResource(R.string.no_appointments_section)
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.muted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(displayed, key = { it.id }) { appt ->
                            val canCancel = selectedTab == 0 &&
                                (appt.dateMillis - now) >= 48L * 3600_000L
                            AppointmentItemCard(
                                appointment = appt,
                                formattedDate = dateFormatter.format(Date(appt.dateMillis)),
                                canCancel = canCancel,
                                onCancelClick = { appointmentToCancel = appt }
                            )
                        }
                    }
                }
            }
        }

        // Floating pill liquid-glass top header
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            LiquidGlassTopHeader(hazeState = hazeState) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.my_appointments),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = palette.glassActivePillBg,
                        border = BorderStroke(1.dp, palette.glassActivePillBorder)
                    ) {
                        Text(
                            text = "$upcomingCount upcoming",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.glassActiveContent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }

    appointmentToCancel?.let { appt ->
        val doctorLabel = appt.doctorName.ifBlank { "this doctor" }
        AlertDialog(
            onDismissRequest = { appointmentToCancel = null },
            title = { Text(stringResource(R.string.cancel_appointment)) },
            text = {
                Text("Are you sure you want to cancel your appointment with $doctorLabel?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        appointmentToCancel = null
                        viewModel.cancelAppointment(appt)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.danger,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_cancel_dialog_button")
                ) {
                    Text(stringResource(R.string.cancel_appointment))
                }
            },
            dismissButton = {
                TextButton(onClick = { appointmentToCancel = null }) {
                    Text(stringResource(R.string.keep_appointment))
                }
            }
        )
    }
}

@Composable
private fun AppointmentItemCard(
    appointment: AppointmentModel,
    formattedDate: String,
    canCancel: Boolean,
    onCancelClick: () -> Unit
) {
    val palette = DoctorCareTheme.palette
    val statusLabel = when {
        appointment.isCancelled -> "Cancelled"
        appointment.isCompleted -> "Completed"
        appointment.isNoShow -> "No-show"
        else -> "Confirmed"
    }
    val statusBg = if (appointment.isCancelled) {
        palette.disabled
    } else {
        palette.tint
    }
    val statusFg = if (appointment.isCancelled) {
        palette.muted
    } else {
        palette.glassActiveContent
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("appointment_card_${appointment.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = appointment.doctorName.ifBlank { "Doctor" },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = statusBg
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${appointment.specialty} · $formattedDate",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted
            )

            if (appointment.reason.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = appointment.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
            }

            if (canCancel) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onCancelClick,
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = palette.danger
                    ),
                    border = BorderStroke(1.dp, palette.danger),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cancel_appointment_button_${appointment.id}")
                ) {
                    Text(
                        text = stringResource(R.string.cancel_appointment),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
