package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonPin
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.WorkHistory
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PeopleAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.AppointmentModel
import com.example.model.DoctorModel
import com.example.model.UiState
import com.example.model.UserModel
import com.example.ui.components.DoctorAvatar
import com.example.ui.components.DoctorCareBackdrop
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidGlassTopHeader
import com.example.ui.theme.DoctorCareColors
import com.example.ui.theme.DoctorCareTheme
import com.example.ui.viewmodel.AdminUiEvent
import com.example.ui.viewmodel.AdminViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminDashboardScreen(
    currentUser: UserModel,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel: AdminViewModel = viewModel(
        key = "admin_${currentUser.uid}",
        factory = AdminViewModel.factory(currentUser.uid, context)
    )

    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val doctorsState by viewModel.doctorsState.collectAsStateWithLifecycle()
    val appointmentsState by viewModel.appointmentsState.collectAsStateWithLifecycle()
    val selectedSpecialty by viewModel.selectedSpecialty.collectAsStateWithLifecycle()
    val selectedApptStatus by viewModel.selectedApptStatus.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddAdminDialog by remember { mutableStateOf(false) }
    var adminToRevoke by remember { mutableStateOf<UserModel?>(null) }
    var showAddDoctorDialog by remember { mutableStateOf(false) }
    var doctorToDelete by remember { mutableStateOf<DoctorModel?>(null) }
    var showCreateApptDialog by remember { mutableStateOf(false) }
    var apptToReschedule by remember { mutableStateOf<AppointmentModel?>(null) }
    var apptToDelete by remember { mutableStateOf<AppointmentModel?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    var lastMessageIsError by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is AdminUiEvent.ShowMessage) {
                lastMessageIsError = event.isError
                snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val doctors = (doctorsState as? UiState.Success)?.data.orEmpty()
    val appointments = (appointmentsState as? UiState.Success)?.data.orEmpty()
    val palette = DoctorCareTheme.palette
    val hazeState = rememberHazeState()

    DoctorCareBackdrop(
        modifier = modifier.fillMaxSize(),
        isAdminTheme = true
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = if (lastMessageIsError) {
                            palette.danger
                        } else {
                            palette.primary
                        },
                        contentColor = Color.White
                    )
                }
            },
            floatingActionButton = {
                val fabLabel = when (selectedTab) {
                    0 -> if (currentUser.isSupervisor) stringResource(R.string.add_admin) else null
                    1 -> stringResource(R.string.add_doctor)
                    else -> stringResource(R.string.new_appt)
                }
                if (fabLabel != null) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            when (selectedTab) {
                                0 -> showAddAdminDialog = true
                                1 -> showAddDoctorDialog = true
                                2 -> {
                                    if (doctors.isEmpty()) {
                                        viewModel.showInfoToast("No doctors registered yet. Add a doctor first.")
                                    } else {
                                        showCreateApptDialog = true
                                    }
                                }
                            }
                        },
                        shape = CircleShape,
                        containerColor = palette.primary,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = {
                            Text(
                                text = fabLabel,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.testTag("admin_fab")
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 960.dp)
                        .fillMaxSize()
                ) {
                    AdminTopHeader(
                        hazeState = hazeState,
                        email = currentUser.email,
                        isSupervisor = currentUser.isSupervisor,
                        onSignOutClick = onSignOutClick
                    )

                    AdminMetricsSummary(
                        totalUsers = users.size,
                        onlineUsers = users.count { it.online },
                        activeDoctors = doctors.count { it.active },
                        totalDoctors = doctors.size,
                        totalAppointments = appointments.size
                    )

                    AdminTabsBar(
                        hazeState = hazeState,
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .hazeSource(hazeState)
                    ) {
                        when (selectedTab) {
                            0 -> AdminUsersTab(
                                state = usersState,
                                isSupervisor = currentUser.isSupervisor,
                                onGrantAdmin = viewModel::grantAdmin,
                                onRevokeAdminClick = { adminToRevoke = it }
                            )
                            1 -> AdminDoctorsTab(
                                state = doctorsState,
                                selectedSpecialty = selectedSpecialty,
                                onSelectSpecialty = viewModel::selectSpecialty,
                                onToggleAvailability = viewModel::setDoctorAvailability,
                                onDeleteDoctorClick = { doctorToDelete = it },
                                onAddDoctorClick = { showAddDoctorDialog = true }
                            )
                            else -> AdminAppointmentsTab(
                                state = appointmentsState,
                                selectedStatus = selectedApptStatus,
                                onSelectStatus = viewModel::selectAppointmentStatus,
                                onUpdateStatus = viewModel::updateAppointmentStatus,
                                onRescheduleClick = { apptToReschedule = it },
                                onDeleteClick = { apptToDelete = it }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddAdminDialog && currentUser.isSupervisor) {
        AddAdminDialog(
            registeredUsers = users,
            isSubmitting = isSubmitting,
            onDismiss = { showAddAdminDialog = false },
            onSubmitEmail = { email ->
                viewModel.grantAdminByEmail(email) {
                    showAddAdminDialog = false
                }
            }
        )
    }

    adminToRevoke?.let { targetUser ->
        RevokeAdminConfirmDialog(
            user = targetUser,
            onDismiss = { adminToRevoke = null },
            onConfirm = {
                adminToRevoke = null
                viewModel.revokeAdmin(targetUser)
            }
        )
    }

    if (showAddDoctorDialog) {
        AddDoctorDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showAddDoctorDialog = false },
            onSubmit = { name, specialty, phone, experience, bio, avatarUrl ->
                viewModel.addDoctor(name, specialty, phone, experience, bio, avatarUrl) {
                    showAddDoctorDialog = false
                }
            }
        )
    }

    doctorToDelete?.let { doc ->
        DeleteDoctorConfirmDialog(
            doctor = doc,
            onDismiss = { doctorToDelete = null },
            onConfirm = {
                doctorToDelete = null
                viewModel.deleteDoctor(doc)
            }
        )
    }

    if (showCreateApptDialog && doctors.isNotEmpty()) {
        CreateAdminAppointmentDialog(
            doctors = doctors,
            isSubmitting = isSubmitting,
            onDismiss = { showCreateApptDialog = false },
            onSubmit = { doctor, patientName, patientEmail, slotMillis, reason ->
                viewModel.createAdminAppointment(doctor, patientName, patientEmail, slotMillis, reason) {
                    showCreateApptDialog = false
                }
            }
        )
    }

    apptToReschedule?.let { appt ->
        RescheduleAppointmentFlow(
            appointment = appt,
            onDismiss = { apptToReschedule = null },
            onRescheduleConfirmed = { newMillis ->
                apptToReschedule = null
                viewModel.rescheduleAppointment(appt, newMillis)
            }
        )
    }

    apptToDelete?.let { appt ->
        DeleteAppointmentConfirmDialog(
            appointment = appt,
            onDismiss = { apptToDelete = null },
            onConfirm = {
                apptToDelete = null
                viewModel.deleteAppointment(appt)
            }
        )
    }
}

@Composable
private fun AdminTopHeader(
    hazeState: HazeState,
    email: String,
    isSupervisor: Boolean,
    onSignOutClick: () -> Unit
) {
    val palette = DoctorCareTheme.palette
    LiquidGlassTopHeader(
        hazeState = hazeState,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(DoctorCareColors.AdminGreenGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.admin_dashboard_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.adminInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = palette.adminAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.adminAccent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = if (isSupervisor) {
                                stringResource(R.string.supervisor_badge)
                            } else {
                                stringResource(R.string.admin_v22_badge)
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.adminAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                if (email.isNotBlank()) {
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.adminMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = palette.danger.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.28f))
            ) {
                IconButton(
                    onClick = onSignOutClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = stringResource(R.string.sign_out),
                        tint = palette.danger
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminMetricsSummary(
    totalUsers: Int,
    onlineUsers: Int,
    activeDoctors: Int,
    totalDoctors: Int,
    totalAppointments: Int
) {
    val palette = DoctorCareTheme.palette
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
    ) {
        MetricTile(
            label = stringResource(R.string.metric_total_users),
            value = "$totalUsers",
            icon = Icons.Rounded.PeopleAlt,
            accentColor = palette.adminAccent,
            modifier = Modifier.weight(1f)
        )
        MetricTile(
            label = stringResource(R.string.metric_online_live),
            value = "$onlineUsers",
            icon = Icons.Rounded.Bolt,
            accentColor = palette.success,
            showPulseDot = true,
            modifier = Modifier.weight(1f)
        )
        MetricTile(
            label = stringResource(R.string.metric_doctors),
            value = "$activeDoctors/$totalDoctors",
            icon = Icons.Rounded.MedicalServices,
            accentColor = Color(0xFF34D399),
            modifier = Modifier.weight(1f)
        )
        MetricTile(
            label = stringResource(R.string.metric_appts),
            value = "$totalAppointments",
            icon = Icons.Rounded.EventAvailable,
            accentColor = Color(0xFF6EE7B7),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    showPulseDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = DoctorCareTheme.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.adminCardSurface)
            .border(1.dp, palette.adminGlassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            if (showPulseDot) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(palette.success)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.adminInk
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = palette.adminMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AdminTabsBar(
    hazeState: HazeState,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val palette = DoctorCareTheme.palette
    val tabs = listOf(
        Triple(stringResource(R.string.admin_tab_users), Icons.Outlined.People, "admin_tab_users"),
        Triple(stringResource(R.string.admin_tab_doctors), Icons.Outlined.MedicalServices, "admin_tab_doctors"),
        Triple(stringResource(R.string.admin_tab_appointments), Icons.Outlined.CalendarMonth, "admin_tab_appointments")
    )

    LiquidGlassSurface(
        hazeState = hazeState,
        shape = CircleShape,
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp)
        ) {
            tabs.forEachIndexed { index, (label, icon, tag) ->
                val selected = selectedTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(CircleShape)
                        .then(
                            if (selected) Modifier.background(DoctorCareColors.AdminGreenGradient)
                            else Modifier.background(Color.Transparent)
                        )
                        .clickable { onTabSelected(index) }
                        .testTag(tag),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else palette.adminInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else palette.adminInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminUsersTab(
    state: UiState<List<UserModel>>,
    isSupervisor: Boolean,
    onGrantAdmin: (UserModel) -> Unit,
    onRevokeAdminClick: (UserModel) -> Unit
) {
    val palette = DoctorCareTheme.palette
    when (state) {
        is UiState.Loading -> AdminCenterLoader()
        is UiState.Error -> AdminCenterError(state.message)
        is UiState.Success -> {
            val users = state.data
            if (users.isEmpty()) {
                AdminCenterEmpty(Icons.Outlined.People, "No registered users found.")
                return
            }
            val dateFormat = remember { SimpleDateFormat("M/d/yy HH:mm", Locale.getDefault()) }
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = if (isSupervisor) 96.dp else 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(users, key = { it.uid }) { user ->
                    val displayName = user.name.ifBlank { user.email.ifBlank { "User" } }
                    val initial = displayName.first().uppercaseChar().toString()
                    val isElevated = user.isSupervisor || user.isAdmin
                    val badgeLabel = when {
                        user.isSupervisor -> stringResource(R.string.supervisor_badge)
                        user.isAdmin -> stringResource(R.string.admin_v22_badge)
                        else -> "USER"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.adminCardSurface)
                            .border(
                                1.2.dp,
                                if (isElevated) {
                                    palette.adminAccent.copy(alpha = 0.45f)
                                } else {
                                    palette.adminGlassBorder
                                },
                                RoundedCornerShape(18.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("admin_user_card_${user.uid}")
                    ) {
                        Box(modifier = Modifier.size(44.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(
                                        if (isElevated) palette.primary
                                        else palette.disabled
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initial,
                                    color = if (isElevated) Color.White else palette.adminInk,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (user.online) palette.success else palette.adminMuted.copy(alpha = 0.6f)
                                    )
                                    .border(2.dp, palette.background, CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = displayName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = palette.adminInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = if (isElevated) {
                                        palette.adminAccent.copy(alpha = 0.16f)
                                    } else {
                                        palette.disabled
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isElevated) {
                                            palette.adminAccent.copy(alpha = 0.38f)
                                        } else {
                                            palette.adminGlassBorder
                                        }
                                    )
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isElevated) {
                                            palette.adminAccent
                                        } else {
                                            palette.adminMuted
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = user.email,
                                fontSize = 12.sp,
                                color = palette.adminMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (user.online) Icons.Rounded.Circle else Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = if (user.online) palette.success else palette.adminMuted,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                val presenceLabel = when {
                                    user.online -> "Online Now"
                                    user.lastLogin != null -> "Last seen: ${dateFormat.format(user.lastLogin.toDate())}"
                                    else -> "Offline"
                                }
                                Text(
                                    text = presenceLabel,
                                    fontSize = 11.sp,
                                    fontWeight = if (user.online) FontWeight.Bold else FontWeight.Normal,
                                    color = if (user.online) palette.success else palette.adminMuted
                                )
                            }
                        }
                        if (isSupervisor && !user.isSupervisor) {
                            Spacer(modifier = Modifier.width(8.dp))
                            if (user.isAdmin) {
                                OutlinedButton(
                                    onClick = { onRevokeAdminClick(user) },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.45f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("revoke_admin_button_${user.uid}")
                                ) {
                                    Text(
                                        text = stringResource(R.string.revoke_admin),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.danger
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { onGrantAdmin(user) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primary,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("promote_admin_button_${user.uid}")
                                ) {
                                    Text(
                                        text = stringResource(R.string.make_admin),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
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
private fun AdminDoctorsTab(
    state: UiState<List<DoctorModel>>,
    selectedSpecialty: String,
    onSelectSpecialty: (String) -> Unit,
    onToggleAvailability: (DoctorModel, Boolean) -> Unit,
    onDeleteDoctorClick: (DoctorModel) -> Unit,
    onAddDoctorClick: () -> Unit
) {
    val palette = DoctorCareTheme.palette
    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(DoctorModel.SPECIALTIES, key = { it }) { spec ->
                val selected = selectedSpecialty == spec
                FilterChip(
                    selected = selected,
                    onClick = { onSelectSpecialty(spec) },
                    label = {
                        Text(
                            text = spec,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.adminCardSurface,
                        labelColor = palette.adminInk,
                        selectedContainerColor = palette.primary,
                        selectedLabelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = palette.adminGlassBorder,
                        selectedBorderColor = palette.primary
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        when (state) {
            is UiState.Loading -> AdminCenterLoader()
            is UiState.Error -> AdminCenterError(state.message)
            is UiState.Success -> {
                val filtered = if (selectedSpecialty == "All") {
                    state.data
                } else {
                    state.data.filter { it.specialty.equals(selectedSpecialty, ignoreCase = true) }
                }

                if (filtered.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MedicalInformation,
                            contentDescription = null,
                            tint = palette.adminMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No doctors found in $selectedSpecialty.",
                            color = palette.adminMuted,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onAddDoctorClick,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Doctor to Category")
                        }
                    }
                    return
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { doc ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.adminCardSurface)
                                .border(1.2.dp, palette.adminGlassBorder, RoundedCornerShape(18.dp))
                                .padding(14.dp)
                                .testTag("admin_doctor_card_${doc.id}")
                        ) {
                            DoctorAvatar(
                                name = doc.name,
                                avatarUrl = doc.avatarUrl,
                                size = 52.dp,
                                containerColor = palette.tint,
                                contentColor = palette.adminAccent
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = palette.adminInk
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = palette.adminAccent.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = doc.specialty,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.adminAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                if (doc.bio.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = doc.bio,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 12.sp,
                                        color = palette.adminMuted
                                    )
                                }
                                if (doc.phone.isNotBlank() || doc.experienceYears > 0) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (doc.phone.isNotBlank()) {
                                            Icon(
                                                imageVector = Icons.Outlined.Phone,
                                                contentDescription = null,
                                                tint = palette.adminMuted,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = doc.phone,
                                                fontSize = 12.sp,
                                                color = palette.adminMuted
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                        }
                                        if (doc.experienceYears > 0) {
                                            Icon(
                                                imageVector = Icons.Outlined.WorkHistory,
                                                contentDescription = null,
                                                tint = palette.adminMuted,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${doc.experienceYears} yrs exp",
                                                fontSize = 12.sp,
                                                color = palette.adminMuted
                                            )
                                        }
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Switch(
                                    checked = doc.active,
                                    onCheckedChange = { onToggleAvailability(doc, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = palette.primary
                                    ),
                                    modifier = Modifier.testTag("doctor_switch_${doc.id}")
                                )
                                IconButton(
                                    onClick = { onDeleteDoctorClick(doc) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("delete_doctor_button_${doc.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = palette.danger
                                    )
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
private fun AdminAppointmentsTab(
    state: UiState<List<AppointmentModel>>,
    selectedStatus: String,
    onSelectStatus: (String) -> Unit,
    onUpdateStatus: (AppointmentModel, String) -> Unit,
    onRescheduleClick: (AppointmentModel) -> Unit,
    onDeleteClick: (AppointmentModel) -> Unit
) {
    val palette = DoctorCareTheme.palette
    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(AppointmentModel.ADMIN_STATUS_FILTERS, key = { it }) { status ->
                val selected = selectedStatus == status
                FilterChip(
                    selected = selected,
                    onClick = { onSelectStatus(status) },
                    label = {
                        Text(
                            text = status.replace("_", " ").uppercase(Locale.ROOT),
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.adminCardSurface,
                        labelColor = palette.adminInk,
                        selectedContainerColor = palette.primary,
                        selectedLabelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = palette.adminGlassBorder,
                        selectedBorderColor = palette.primary
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        when (state) {
            is UiState.Loading -> AdminCenterLoader()
            is UiState.Error -> AdminCenterError(state.message)
            is UiState.Success -> {
                val filtered = if (selectedStatus == "All") {
                    state.data
                } else {
                    val target = AppointmentModel.normalizeStatus(selectedStatus)
                    state.data.filter { AppointmentModel.normalizeStatus(it.status) == target }
                }

                if (filtered.isEmpty()) {
                    AdminCenterEmpty(
                        Icons.Outlined.EventBusy,
                        "No appointments found ($selectedStatus)."
                    )
                    return
                }

                val dateFormat = remember { SimpleDateFormat("EEE, MMM d, HH:mm", Locale.getDefault()) }
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { appt ->
                        AdminAppointmentCard(
                            appt = appt,
                            formattedDate = dateFormat.format(Date(appt.dateMillis)),
                            onUpdateStatus = { newStatus -> onUpdateStatus(appt, newStatus) },
                            onRescheduleClick = { onRescheduleClick(appt) },
                            onDeleteClick = { onDeleteClick(appt) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAppointmentCard(
    appt: AppointmentModel,
    formattedDate: String,
    onUpdateStatus: (String) -> Unit,
    onRescheduleClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val palette = DoctorCareTheme.palette
    var statusMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.adminCardSurface)
            .border(1.2.dp, palette.adminGlassBorder, RoundedCornerShape(18.dp))
            .padding(14.dp)
            .testTag("admin_appt_card_${appt.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (appt.isCancelled) {
                            palette.danger.copy(alpha = 0.14f)
                        } else {
                            palette.adminAccent.copy(alpha = 0.14f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (appt.isCancelled) Icons.Outlined.Cancel else Icons.Rounded.EventAvailable,
                    contentDescription = null,
                    tint = if (appt.isCancelled) palette.danger else palette.adminAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appt.doctorName.ifBlank { "Specialist Doctor" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = palette.adminInk
                )
                Text(
                    text = formattedDate,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.adminAccent
                )
            }
            AdminStatusBadge(status = appt.status)
        }

        HorizontalDivider(
            color = palette.adminGlassBorder,
            modifier = Modifier.padding(vertical = 10.dp)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.PersonPin,
                contentDescription = null,
                tint = palette.adminMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            val patientLabel = appt.patientName.ifBlank { appt.userId }
            val emailSuffix = if (appt.patientEmail.isNotBlank()) " (${appt.patientEmail})" else ""
            Text(
                text = "Patient: $patientLabel$emailSuffix",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = palette.adminInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box {
                IconButton(
                    onClick = { statusMenuExpanded = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("appt_status_menu_button_${appt.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = "Change Status",
                        tint = palette.adminAccent
                    )
                }
                DropdownMenu(
                    expanded = statusMenuExpanded,
                    onDismissRequest = { statusMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Confirm") },
                        onClick = {
                            statusMenuExpanded = false
                            onUpdateStatus("confirmed")
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Mark Completed") },
                        onClick = {
                            statusMenuExpanded = false
                            onUpdateStatus("completed")
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Cancel Appointment") },
                        onClick = {
                            statusMenuExpanded = false
                            onUpdateStatus("cancelled")
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Mark No-show") },
                        onClick = {
                            statusMenuExpanded = false
                            onUpdateStatus("no_show")
                        }
                    )
                }
            }
            IconButton(
                onClick = onRescheduleClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("appt_reschedule_button_${appt.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditCalendar,
                    contentDescription = "Reschedule Date and Time",
                    tint = palette.adminAccent
                )
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("appt_delete_button_${appt.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete Appointment Record",
                    tint = palette.danger
                )
            }
        }
    }
}

@Composable
private fun AdminStatusBadge(status: String) {
    val palette = DoctorCareTheme.palette
    val normalized = AppointmentModel.normalizeStatus(status)
    val (bg, fg) = when (normalized) {
        "confirmed" -> palette.success.copy(alpha = 0.16f) to palette.success
        "completed" -> palette.adminAccent.copy(alpha = 0.16f) to palette.adminAccent
        "no_show" -> DoctorCareColors.WarningAmberBg to DoctorCareColors.WarningAmber
        else -> palette.danger.copy(alpha = 0.16f) to palette.danger
    }
    Surface(
        shape = CircleShape,
        color = bg
    ) {
        Text(
            text = normalized.replace("_", " ").uppercase(Locale.ROOT),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun AdminCenterLoader() {
    val palette = DoctorCareTheme.palette
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = palette.primary)
    }
}

@Composable
private fun AdminCenterError(message: String) {
    val palette = DoctorCareTheme.palette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = palette.danger,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AdminCenterEmpty(icon: ImageVector, message: String) {
    val palette = DoctorCareTheme.palette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.adminMuted,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                color = palette.adminMuted,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
        }
    }
}
