package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DoctorCareRepository
import com.example.model.AppointmentModel
import com.example.model.DoctorModel
import com.example.model.UiState
import com.example.model.UserModel
import com.example.util.describeError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AdminUiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : AdminUiEvent
}

class AdminViewModel(
    @Suppress("unused") private val currentUserId: String,
    private val repository: DoctorCareRepository
) : ViewModel() {

    private val _selectedSpecialty = MutableStateFlow("All")
    val selectedSpecialty: StateFlow<String> = _selectedSpecialty.asStateFlow()

    private val _selectedApptStatus = MutableStateFlow("All")
    val selectedApptStatus: StateFlow<String> = _selectedApptStatus.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _events = Channel<AdminUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val usersState: StateFlow<UiState<List<UserModel>>> = combine(
        repository.observeAllUsers(),
        repository.observeAdminIds()
    ) { users, adminIds ->
        val updated = users.map { user ->
            val resolvedRole = when {
                UserModel.isSupervisorEmail(user.email) -> "supervisor"
                adminIds.contains(user.uid) -> "admin"
                else -> "user"
            }
            user.copy(role = resolvedRole)
        }
        UiState.Success(updated) as UiState<List<UserModel>>
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(describeError(firestoreError ?: error)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    val doctorsState: StateFlow<UiState<List<DoctorModel>>> = repository.observeDoctors()
        .map<List<DoctorModel>, UiState<List<DoctorModel>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(describeError(firestoreError ?: error)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    val appointmentsState: StateFlow<UiState<List<AppointmentModel>>> = repository.observeAllAppointments()
        .map<List<AppointmentModel>, UiState<List<AppointmentModel>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(describeError(firestoreError ?: error)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    fun selectSpecialty(specialty: String) {
        _selectedSpecialty.value = specialty
    }

    fun selectAppointmentStatus(status: String) {
        _selectedApptStatus.value = status
    }

    fun addDoctor(
        name: String,
        specialty: String,
        phone: String,
        experienceYears: Int,
        bio: String,
        avatarUrl: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_isSubmitting.value) return
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            viewModelScope.launch {
                _events.send(AdminUiEvent.ShowMessage("Doctor name is required.", isError = true))
            }
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val doctor = DoctorModel(
                    name = cleanName,
                    specialty = specialty,
                    phone = phone.trim(),
                    experienceYears = experienceYears.coerceIn(0, 80),
                    bio = bio.trim(),
                    avatarUrl = avatarUrl.trim(),
                    active = true
                )
                repository.addDoctor(doctor)
                    .onSuccess {
                        _events.send(
                            AdminUiEvent.ShowMessage("$cleanName added to $specialty directory.")
                        )
                        onSuccess()
                    }
                    .onFailure { error ->
                        _events.send(AdminUiEvent.ShowMessage(describeError(error), isError = true))
                    }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun setDoctorAvailability(doctor: DoctorModel, active: Boolean) {
        viewModelScope.launch {
            repository.setDoctorAvailability(doctor.id, active)
                .onSuccess {
                    val label = if (active) "Available" else "Unavailable"
                    _events.send(AdminUiEvent.ShowMessage("${doctor.name} marked as $label."))
                }
                .onFailure { error ->
                    _events.send(AdminUiEvent.ShowMessage(describeError(error), isError = true))
                }
        }
    }

    fun deleteDoctor(doctor: DoctorModel) {
        viewModelScope.launch {
            repository.deleteDoctor(doctor.id)
                .onSuccess {
                    _events.send(AdminUiEvent.ShowMessage("${doctor.name} removed from directory."))
                }
                .onFailure { error ->
                    _events.send(AdminUiEvent.ShowMessage(describeError(error), isError = true))
                }
        }
    }

    fun createAdminAppointment(
        doctor: DoctorModel,
        patientName: String,
        patientEmail: String,
        slotMillis: Long,
        reason: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repository.createAdminAppointment(
                    doctor = doctor,
                    patientName = patientName,
                    patientEmail = patientEmail,
                    slotMillis = slotMillis,
                    reason = reason
                )
                    .onSuccess {
                        _events.send(AdminUiEvent.ShowMessage("Appointment booked for $patientName."))
                        onSuccess()
                    }
                    .onFailure { error ->
                        _events.send(AdminUiEvent.ShowMessage(describeError(error), isError = true))
                    }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun updateAppointmentStatus(appointment: AppointmentModel, newStatus: String) {
        viewModelScope.launch {
            repository.updateAppointmentStatus(appointment, newStatus)
                .onSuccess {
                    _events.send(AdminUiEvent.ShowMessage("Status updated to $newStatus."))
                }
                .onFailure { error ->
                    _events.send(AdminUiEvent.ShowMessage(describeError(error), isError = true))
                }
        }
    }

    fun rescheduleAppointment(appointment: AppointmentModel, newSlotMillis: Long) {
        viewModelScope.launch {
            repository.rescheduleAppointment(appointment, newSlotMillis)
                .onSuccess {
                    _events.send(AdminUiEvent.ShowMessage("Appointment rescheduled."))
                }
                .onFailure { error ->
                    _events.send(AdminUiEvent.ShowMessage(describeError(error), isError = true))
                }
        }
    }

    fun deleteAppointment(appointment: AppointmentModel) {
        viewModelScope.launch {
            repository.deleteAppointment(appointment)
                .onSuccess {
                    _events.send(AdminUiEvent.ShowMessage("Appointment record deleted."))
                }
                .onFailure { error ->
                    _events.send(AdminUiEvent.ShowMessage(describeError(error), isError = true))
                }
        }
    }

    fun grantAdmin(user: UserModel) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repository.grantAdmin(user)
                    .onSuccess {
                        val label = user.name.ifBlank { user.email }
                        _events.send(AdminUiEvent.ShowMessage("$label is now an admin."))
                    }
                    .onFailure { error ->
                        _events.send(AdminUiEvent.ShowMessage(describeError(error), isError = true))
                    }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun grantAdminByEmail(email: String, onSuccess: () -> Unit = {}) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repository.grantAdminByEmail(email)
                    .onSuccess { promoted ->
                        val label = promoted.name.ifBlank { promoted.email }
                        _events.send(AdminUiEvent.ShowMessage("$label is now an admin."))
                        onSuccess()
                    }
                    .onFailure { error ->
                        _events.send(AdminUiEvent.ShowMessage(describeError(error), isError = true))
                    }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun revokeAdmin(user: UserModel) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repository.revokeAdmin(user)
                    .onSuccess {
                        val label = user.name.ifBlank { user.email }
                        _events.send(AdminUiEvent.ShowMessage("Removed admin access for $label."))
                    }
                    .onFailure { error ->
                        _events.send(AdminUiEvent.ShowMessage(describeError(error), isError = true))
                    }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun showInfoToast(message: String) {
        viewModelScope.launch {
            _events.send(AdminUiEvent.ShowMessage(message, isError = false))
        }
    }

    companion object {
        fun factory(currentUserId: String, context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return viewModelFactory {
                initializer {
                    AdminViewModel(
                        currentUserId = currentUserId,
                        repository = DoctorCareRepository(appContext)
                    )
                }
            }
        }
    }
}
