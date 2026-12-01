package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppointmentModel
import com.example.model.DoctorModel
import com.example.model.UserModel
import com.example.ui.theme.DoctorCareColors
import com.example.ui.theme.DoctorCareTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDoctorDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        specialty: String,
        phone: String,
        experienceYears: Int,
        bio: String,
        avatarUrl: String
    ) -> Unit
) {
    val specialtyOptions = remember { DoctorModel.SPECIALTIES.filter { it != "All" } }
    var name by remember { mutableStateOf("") }
    var selectedSpecialty by remember { mutableStateOf(specialtyOptions.first()) }
    var specialtyExpanded by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("5") }
    var bio by remember { mutableStateOf("") }
    var avatarUrl by remember { mutableStateOf("") }

    val palette = DoctorCareTheme.palette

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = null,
                    tint = palette.adminAccent
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Add New Doctor")
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Doctor Name (e.g. Dr. John Doe)") },
                    leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_doctor_name_input")
                )

                ExposedDropdownMenuBox(
                    expanded = specialtyExpanded,
                    onExpandedChange = { specialtyExpanded = !specialtyExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedSpecialty,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Specialty") },
                        leadingIcon = { Icon(Icons.Outlined.LocalHospital, contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = specialtyExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = specialtyExpanded,
                        onDismissRequest = { specialtyExpanded = false }
                    ) {
                        specialtyOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    selectedSpecialty = option
                                    specialtyExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Contact / Schedule Phone") },
                    leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_doctor_phone_input")
                )

                OutlinedTextField(
                    value = experience,
                    onValueChange = { experience = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Experience (Years)") },
                    leadingIcon = { Icon(Icons.Outlined.HistoryEdu, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio / Clinical Background") },
                    leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = avatarUrl,
                    onValueChange = { avatarUrl = it },
                    label = { Text("Avatar Image URL (Optional)") },
                    leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        name,
                        selectedSpecialty,
                        phone,
                        experience.toIntOrNull() ?: 0,
                        bio,
                        avatarUrl
                    )
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("submit_add_doctor_button")
            ) {
                Text(stringResource(R.string.add_doctor))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun DeleteDoctorConfirmDialog(
    doctor: DoctorModel,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        title = { Text("Delete Doctor Profile") },
        text = { Text("Permanently remove ${doctor.name} (${doctor.specialty}) from the directory?") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DoctorCareColors.DangerRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_delete_doctor_button")
            ) {
                Text("Delete Doctor")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAdminAppointmentDialog(
    doctors: List<DoctorModel>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        doctor: DoctorModel,
        patientName: String,
        patientEmail: String,
        slotMillis: Long,
        reason: String
    ) -> Unit
) {
    var patientName by remember { mutableStateOf("") }
    var patientEmail by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var selectedDoctor by remember(doctors) { mutableStateOf(doctors.first()) }
    var doctorExpanded by remember { mutableStateOf(false) }

    val defaultTomorrow = remember {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    var selectedDateMillis by remember { mutableLongStateOf(defaultTomorrow) }
    var selectedHour by remember { mutableIntStateOf(10) }
    var selectedMinute by remember { mutableIntStateOf(0) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    val palette = DoctorCareTheme.palette

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.EventNote,
                    contentDescription = null,
                    tint = palette.adminAccent
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Schedule Appointment")
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = patientName,
                    onValueChange = { patientName = it },
                    label = { Text("Patient Name") },
                    leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_appt_patient_name_input")
                )

                OutlinedTextField(
                    value = patientEmail,
                    onValueChange = { patientEmail = it },
                    label = { Text("Patient Email") },
                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_appt_patient_email_input")
                )

                ExposedDropdownMenuBox(
                    expanded = doctorExpanded,
                    onExpandedChange = { doctorExpanded = !doctorExpanded }
                ) {
                    OutlinedTextField(
                        value = "${selectedDoctor.name} (${selectedDoctor.specialty})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Assigned Doctor & Specialty") },
                        leadingIcon = { Icon(Icons.Outlined.MedicalServices, contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = doctorExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = doctorExpanded,
                        onDismissRequest = { doctorExpanded = false }
                    ) {
                        doctors.forEach { doc ->
                            DropdownMenuItem(
                                text = { Text("${doc.name} (${doc.specialty})") },
                                onClick = {
                                    selectedDoctor = doc
                                    doctorExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { showDatePicker = true }
                        .padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = palette.adminAccent
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = dateFormatter.format(Date(selectedDateMillis)),
                            fontWeight = FontWeight.SemiBold,
                            color = palette.adminInk
                        )
                        Text(
                            text = "Tap to change date",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.adminMuted
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { showTimePicker = true }
                        .padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccessTime,
                        contentDescription = null,
                        tint = palette.adminAccent
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute),
                            fontWeight = FontWeight.SemiBold,
                            color = palette.adminInk
                        )
                        Text(
                            text = "Tap to change time slot",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.adminMuted
                        )
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(stringResource(R.string.reason_optional_label)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cal = Calendar.getInstance().apply {
                        timeInMillis = selectedDateMillis
                        set(Calendar.HOUR_OF_DAY, selectedHour)
                        set(Calendar.MINUTE, selectedMinute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    onSubmit(selectedDoctor, patientName, patientEmail, cal.timeInMillis, reason)
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("submit_admin_appt_button")
            ) {
                Text("Book Appointment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = adminLocalToUtcMillis(selectedDateMillis))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            selectedDateMillis = adminUtcToLocalMillis(it)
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
            DatePicker(state = state)
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Time") },
            text = {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedHour = timeState.hour
                        selectedMinute = timeState.minute
                        showTimePicker = false
                    }
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RescheduleAppointmentFlow(
    appointment: AppointmentModel,
    onDismiss: () -> Unit,
    onRescheduleConfirmed: (Long) -> Unit
) {
    val initialCal = remember(appointment.id) {
        Calendar.getInstance().apply {
            timeInMillis = if (appointment.dateMillis > System.currentTimeMillis()) {
                appointment.dateMillis
            } else {
                System.currentTimeMillis() + 24 * 3600_000L
            }
        }
    }
    var pickedDayLocal by remember { mutableLongStateOf(initialCal.timeInMillis) }
    var showTimeStep by remember { mutableStateOf(false) }

    if (!showTimeStep) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = adminLocalToUtcMillis(pickedDayLocal)
        )
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            pickedDayLocal = adminUtcToLocalMillis(it)
                        }
                        showTimeStep = true
                    }
                ) {
                    Text("Next")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    } else {
        val timeState = rememberTimePickerState(
            initialHour = initialCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = initialCal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Select New Time") },
            text = {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val finalCal = Calendar.getInstance().apply {
                            timeInMillis = pickedDayLocal
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onRescheduleConfirmed(finalCal.timeInMillis)
                    }
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
fun DeleteAppointmentConfirmDialog(
    appointment: AppointmentModel,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val patientLabel = appointment.patientName.ifBlank { appointment.userId }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        title = { Text("Delete Appointment Record") },
        text = {
            Text(
                "Permanently delete appointment for $patientLabel with ${appointment.doctorName}?"
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DoctorCareColors.DangerRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_delete_appt_button")
            ) {
                Text("Delete Record")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun adminLocalToUtcMillis(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
    }.timeInMillis
}

private fun adminUtcToLocalMillis(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    return Calendar.getInstance().apply {
        clear()
        set(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
    }.timeInMillis
}

@Composable
fun AddAdminDialog(
    registeredUsers: List<UserModel>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmitEmail: (String) -> Unit
) {
    val palette = DoctorCareTheme.palette
    var emailInput by remember { mutableStateOf("") }

    val eligibleUsers = remember(registeredUsers, emailInput) {
        val query = emailInput.trim()
        registeredUsers
            .filter { !it.isAdmin && !it.isSupervisor }
            .filter {
                query.isEmpty() ||
                    it.email.contains(query, ignoreCase = true) ||
                    it.name.contains(query, ignoreCase = true)
            }
            .take(5)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = palette.adminAccent
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(stringResource(R.string.add_admin))
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Only you as supervisor can grant admin access. Enter a registered user's email or pick an account below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.adminMuted
                )

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("User Email") },
                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_admin_email_input")
                )

                if (eligibleUsers.isNotEmpty()) {
                    Text(
                        text = "Registered Users",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.adminInk
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        eligibleUsers.forEach { user ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.tint.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { emailInput = user.email }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = user.name.ifBlank { user.email },
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = palette.adminInk
                                    )
                                    Text(
                                        text = user.email,
                                        fontSize = 11.sp,
                                        color = palette.adminMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitEmail(emailInput) },
                enabled = !isSubmitting && emailInput.trim().contains("@"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("submit_add_admin_button")
            ) {
                Text("Grant Admin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun RevokeAdminConfirmDialog(
    user: UserModel,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val label = user.name.ifBlank { user.email }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        title = { Text("Remove Admin Access") },
        text = { Text("Demote $label (${user.email}) back to a standard user account?") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DoctorCareColors.DangerRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_revoke_admin_button")
            ) {
                Text("Remove Admin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
