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
import com.example.util.describeError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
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
import java.util.Locale

sealed interface PatientUiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : PatientUiEvent
    data object BookingSucceeded : PatientUiEvent
}

class PatientViewModel(
    private val currentUserId: String,
    private val repository: DoctorCareRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedSpecialty = MutableStateFlow("All")
    val selectedSpecialty: StateFlow<String> = _selectedSpecialty.asStateFlow()

    private val _isBooking = MutableStateFlow(false)
    val isBooking: StateFlow<Boolean> = _isBooking.asStateFlow()

    private val _events = Channel<PatientUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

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

    val filteredDoctorsState: StateFlow<UiState<List<DoctorModel>>> = combine(
        doctorsState,
        _searchQuery,
        _selectedSpecialty
    ) { state, query, specialty ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val normalizedQuery = query.trim().lowercase(Locale.ROOT)
                val filtered = state.data.filter { doctor ->
                    val matchesQuery = normalizedQuery.isEmpty() ||
                        doctor.name.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                        doctor.specialty.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                        doctor.phone.lowercase(Locale.ROOT).contains(normalizedQuery)
                    val matchesSpecialty = specialty == "All" ||
                        doctor.specialty.equals(specialty, ignoreCase = true)
                    matchesQuery && matchesSpecialty
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading
    )

    val appointmentsState: StateFlow<UiState<List<AppointmentModel>>> =
        repository.observeUserAppointments(currentUserId)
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

    fun observeBookedSlots(doctorId: String): Flow<Set<String>> {
        return repository.observeDoctorBookedSlots(doctorId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptySet())
            }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectSpecialty(specialty: String) {
        _selectedSpecialty.value = specialty
    }

    fun bookAppointment(doctor: DoctorModel, slotMillis: Long, reason: String) {
        if (_isBooking.value) return
        viewModelScope.launch {
            _isBooking.value = true
            try {
                val result = repository.bookAppointment(doctor, slotMillis, reason)
                result.onSuccess {
                    _events.send(
                        PatientUiEvent.ShowMessage("Appointment confirmed with ${doctor.name}.")
                    )
                    _events.send(PatientUiEvent.BookingSucceeded)
                }.onFailure { error ->
                    _events.send(
                        PatientUiEvent.ShowMessage(describeError(error), isError = true)
                    )
                }
            } finally {
                _isBooking.value = false
            }
        }
    }

    fun cancelAppointment(appointment: AppointmentModel) {
        viewModelScope.launch {
            val result = repository.cancelAppointment(appointment, isAdmin = false)
            result.onSuccess {
                _events.send(PatientUiEvent.ShowMessage("Appointment cancelled."))
            }.onFailure { error ->
                _events.send(
                    PatientUiEvent.ShowMessage(describeError(error), isError = true)
                )
            }
        }
    }

    companion object {
        fun factory(currentUserId: String, context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return viewModelFactory {
                initializer {
                    PatientViewModel(
                        currentUserId = currentUserId,
                        repository = DoctorCareRepository(appContext)
                    )
                }
            }
        }
    }
}
