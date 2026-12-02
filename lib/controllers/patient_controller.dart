import 'dart:async';

import 'package:flutter/foundation.dart';

import '../data/doctor_care_repository.dart';
import '../models/models.dart';
import '../utils/firestore_error_handler.dart';

sealed class PatientUiEvent {
  const PatientUiEvent();
}

final class PatientShowMessageEvent extends PatientUiEvent {
  const PatientShowMessageEvent(this.message, {this.isError = false});
  final String message;
  final bool isError;
}

final class PatientBookingSucceededEvent extends PatientUiEvent {
  const PatientBookingSucceededEvent();
}

class PatientController extends ChangeNotifier {
  PatientController({
    required this.currentUserId,
    DoctorCareRepository? repository,
  }) : _repository = repository ?? DoctorCareRepository() {
    _startObserving();
  }

  final String currentUserId;
  final DoctorCareRepository _repository;

  final StreamController<PatientUiEvent> _eventsController =
      StreamController<PatientUiEvent>.broadcast();
  Stream<PatientUiEvent> get events => _eventsController.stream;

  UiState<List<DoctorModel>> _doctorsState = const UiLoading();
  UiState<List<DoctorModel>> get doctorsState => _doctorsState;

  UiState<List<AppointmentModel>> _appointmentsState = const UiLoading();
  UiState<List<AppointmentModel>> get appointmentsState => _appointmentsState;

  String _searchQuery = '';
  String get searchQuery => _searchQuery;

  String _selectedSpecialty = 'All';
  String get selectedSpecialty => _selectedSpecialty;

  bool _isBooking = false;
  bool get isBooking => _isBooking;

  StreamSubscription<List<DoctorModel>>? _doctorsSub;
  StreamSubscription<List<AppointmentModel>>? _appointmentsSub;
  bool _disposed = false;

  void _startObserving() {
    _doctorsSub = _repository.observeDoctors().listen(
      (doctors) {
        _doctorsState = UiSuccess(doctors);
        _notifySafe();
      },
      onError: (Object error) {
        _doctorsState = UiError(describeError(error));
        _notifySafe();
      },
    );

    _appointmentsSub =
        _repository.observeUserAppointments(currentUserId).listen(
      (appointments) {
        _appointmentsState = UiSuccess(appointments);
        _notifySafe();
      },
      onError: (Object error) {
        _appointmentsState = UiError(describeError(error));
        _notifySafe();
      },
    );
  }

  UiState<List<DoctorModel>> get filteredDoctorsState {
    final state = _doctorsState;
    if (state is! UiSuccess<List<DoctorModel>>) return state;

    final normalizedQuery = _searchQuery.trim().toLowerCase();
    final filtered = state.data.where((doctor) {
      final matchesQuery = normalizedQuery.isEmpty ||
          doctor.name.toLowerCase().contains(normalizedQuery) ||
          doctor.specialty.toLowerCase().contains(normalizedQuery) ||
          doctor.phone.toLowerCase().contains(normalizedQuery);
      final matchesSpecialty = _selectedSpecialty == 'All' ||
          doctor.specialty.toLowerCase() == _selectedSpecialty.toLowerCase();
      return matchesQuery && matchesSpecialty;
    }).toList();

    return UiSuccess(filtered);
  }

  Stream<Set<String>> observeBookedSlots(String doctorId) {
    return _repository
        .observeDoctorBookedSlots(doctorId)
        .handleError((Object _) {
      // Fallback gracefully to empty set on transient stream error.
    });
  }

  void updateSearchQuery(String query) {
    if (_searchQuery == query) return;
    _searchQuery = query;
    _notifySafe();
  }

  void selectSpecialty(String specialty) {
    if (_selectedSpecialty == specialty) return;
    _selectedSpecialty = specialty;
    _notifySafe();
  }

  Future<void> bookAppointment({
    required DoctorModel doctor,
    required int slotMillis,
    required String reason,
  }) async {
    if (_isBooking) return;
    _isBooking = true;
    _notifySafe();
    try {
      await _repository.bookAppointment(
        doctor: doctor,
        slotMillis: slotMillis,
        reason: reason,
      );
      _emitEvent(
        PatientShowMessageEvent('Appointment confirmed with ${doctor.name}.'),
      );
      _emitEvent(const PatientBookingSucceededEvent());
    } catch (e) {
      _emitEvent(
        PatientShowMessageEvent(describeError(e), isError: true),
      );
    } finally {
      _isBooking = false;
      _notifySafe();
    }
  }

  Future<void> cancelAppointment(AppointmentModel appointment) async {
    try {
      await _repository.cancelAppointment(appointment, isAdmin: false);
      _emitEvent(const PatientShowMessageEvent('Appointment cancelled.'));
    } catch (e) {
      _emitEvent(
        PatientShowMessageEvent(describeError(e), isError: true),
      );
    }
  }

  void _emitEvent(PatientUiEvent event) {
    if (!_disposed && !_eventsController.isClosed) {
      _eventsController.add(event);
    }
  }

  void _notifySafe() {
    if (!_disposed) {
      notifyListeners();
    }
  }

  @override
  void dispose() {
    _disposed = true;
    _doctorsSub?.cancel();
    _appointmentsSub?.cancel();
    _eventsController.close();
    super.dispose();
  }
}
