import 'dart:async';

import 'package:flutter/foundation.dart';

import '../data/doctor_care_repository.dart';
import '../models/models.dart';
import '../utils/firestore_error_handler.dart';

class AdminUiMessage {
  const AdminUiMessage(this.message, {this.isError = false});
  final String message;
  final bool isError;
}

class AdminController extends ChangeNotifier {
  AdminController({
    required this.currentUserId,
    DoctorCareRepository? repository,
  }) : _repository = repository ?? DoctorCareRepository() {
    _startObserving();
  }

  final String currentUserId;
  final DoctorCareRepository _repository;

  final StreamController<AdminUiMessage> _eventsController =
      StreamController<AdminUiMessage>.broadcast();
  Stream<AdminUiMessage> get events => _eventsController.stream;

  UiState<List<UserModel>> _usersState = const UiLoading();
  UiState<List<UserModel>> get usersState => _usersState;

  UiState<List<DoctorModel>> _doctorsState = const UiLoading();
  UiState<List<DoctorModel>> get doctorsState => _doctorsState;

  UiState<List<AppointmentModel>> _appointmentsState = const UiLoading();
  UiState<List<AppointmentModel>> get appointmentsState => _appointmentsState;

  String _selectedSpecialty = 'All';
  String get selectedSpecialty => _selectedSpecialty;

  String _selectedApptStatus = 'All';
  String get selectedApptStatus => _selectedApptStatus;

  bool _isSubmitting = false;
  bool get isSubmitting => _isSubmitting;

  List<UserModel>? _latestUsers;
  Set<String>? _latestAdminIds;

  StreamSubscription<List<UserModel>>? _usersSub;
  StreamSubscription<Set<String>>? _adminIdsSub;
  StreamSubscription<List<DoctorModel>>? _doctorsSub;
  StreamSubscription<List<AppointmentModel>>? _appointmentsSub;
  bool _disposed = false;

  void _startObserving() {
    _usersSub = _repository.observeAllUsers().listen(
      (users) {
        _latestUsers = users;
        _recomputeUsersState();
      },
      onError: (Object error) {
        _usersState = UiError(describeError(error));
        _notifySafe();
      },
    );

    _adminIdsSub = _repository.observeAdminIds().listen(
      (adminIds) {
        _latestAdminIds = adminIds;
        _recomputeUsersState();
      },
      onError: (Object error) {
        _usersState = UiError(describeError(error));
        _notifySafe();
      },
    );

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

    _appointmentsSub = _repository.observeAllAppointments().listen(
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

  void _recomputeUsersState() {
    final users = _latestUsers;
    final adminIds = _latestAdminIds;
    if (users == null || adminIds == null) return;

    final updated = users.map((user) {
      final resolvedRole = UserModel.isSupervisorEmail(user.email)
          ? 'supervisor'
          : (adminIds.contains(user.uid) ? 'admin' : 'user');
      return user.copyWith(role: resolvedRole);
    }).toList();

    _usersState = UiSuccess(updated);
    _notifySafe();
  }

  void selectSpecialty(String specialty) {
    if (_selectedSpecialty == specialty) return;
    _selectedSpecialty = specialty;
    _notifySafe();
  }

  void selectAppointmentStatus(String status) {
    if (_selectedApptStatus == status) return;
    _selectedApptStatus = status;
    _notifySafe();
  }

  Future<String?> addDoctor({
    required String name,
    required String specialty,
    required String phone,
    required int experienceYears,
    required String bio,
    required String avatarUrl,
  }) async {
    if (_isSubmitting) return 'Submission already in progress.';
    final cleanName = name.trim();
    if (cleanName.isEmpty) {
      const msg = 'Doctor name is required.';
      _emitMessage(msg, isError: true);
      return msg;
    }

    _isSubmitting = true;
    _notifySafe();
    try {
      final doctor = DoctorModel(
        name: cleanName,
        specialty: specialty,
        phone: phone.trim(),
        experienceYears: experienceYears.clamp(0, 80),
        bio: bio.trim(),
        avatarUrl: avatarUrl.trim(),
        active: true,
      );
      await _repository.addDoctor(doctor);
      _emitMessage('$cleanName added to $specialty directory.');
      return null;
    } catch (e) {
      final msg = describeError(e);
      _emitMessage(msg, isError: true);
      return msg;
    } finally {
      _isSubmitting = false;
      _notifySafe();
    }
  }

  Future<void> setDoctorAvailability(DoctorModel doctor, bool active) async {
    try {
      await _repository.setDoctorAvailability(doctor.id, active);
      final label = active ? 'Available' : 'Unavailable';
      _emitMessage('${doctor.name} marked as $label.');
    } catch (e) {
      _emitMessage(describeError(e), isError: true);
    }
  }

  Future<void> deleteDoctor(DoctorModel doctor) async {
    try {
      await _repository.deleteDoctor(doctor.id);
      _emitMessage('${doctor.name} removed from directory.');
    } catch (e) {
      _emitMessage(describeError(e), isError: true);
    }
  }

  Future<String?> createAdminAppointment({
    required DoctorModel doctor,
    required String patientName,
    required String patientEmail,
    required int slotMillis,
    required String reason,
  }) async {
    if (_isSubmitting) return 'Submission already in progress.';
    _isSubmitting = true;
    _notifySafe();
    try {
      await _repository.createAdminAppointment(
        doctor: doctor,
        patientName: patientName,
        patientEmail: patientEmail,
        slotMillis: slotMillis,
        reason: reason,
      );
      _emitMessage('Appointment booked for $patientName.');
      return null;
    } catch (e) {
      final msg = describeError(e);
      _emitMessage(msg, isError: true);
      return msg;
    } finally {
      _isSubmitting = false;
      _notifySafe();
    }
  }

  Future<void> updateAppointmentStatus(
    AppointmentModel appointment,
    String newStatus,
  ) async {
    try {
      await _repository.updateAppointmentStatus(appointment, newStatus);
      _emitMessage('Status updated to $newStatus.');
    } catch (e) {
      _emitMessage(describeError(e), isError: true);
    }
  }

  Future<void> rescheduleAppointment(
    AppointmentModel appointment,
    int newSlotMillis,
  ) async {
    try {
      await _repository.rescheduleAppointment(appointment, newSlotMillis);
      _emitMessage('Appointment rescheduled.');
    } catch (e) {
      _emitMessage(describeError(e), isError: true);
    }
  }

  Future<void> deleteAppointment(AppointmentModel appointment) async {
    try {
      await _repository.deleteAppointment(appointment);
      _emitMessage('Appointment record deleted.');
    } catch (e) {
      _emitMessage(describeError(e), isError: true);
    }
  }

  Future<void> grantAdmin(UserModel user) async {
    if (_isSubmitting) return;
    _isSubmitting = true;
    _notifySafe();
    try {
      await _repository.grantAdmin(user);
      final label = user.name.trim().isNotEmpty ? user.name : user.email;
      _emitMessage('$label is now an admin.');
    } catch (e) {
      _emitMessage(describeError(e), isError: true);
    } finally {
      _isSubmitting = false;
      _notifySafe();
    }
  }

  Future<String?> grantAdminByEmail(String email) async {
    if (_isSubmitting) return 'Submission already in progress.';
    _isSubmitting = true;
    _notifySafe();
    try {
      final promoted = await _repository.grantAdminByEmail(email);
      final label =
          promoted.name.trim().isNotEmpty ? promoted.name : promoted.email;
      _emitMessage('$label is now an admin.');
      return null;
    } catch (e) {
      final msg = describeError(e);
      _emitMessage(msg, isError: true);
      return msg;
    } finally {
      _isSubmitting = false;
      _notifySafe();
    }
  }

  Future<void> revokeAdmin(UserModel user) async {
    if (_isSubmitting) return;
    _isSubmitting = true;
    _notifySafe();
    try {
      await _repository.revokeAdmin(user);
      final label = user.name.trim().isNotEmpty ? user.name : user.email;
      _emitMessage('Removed admin access for $label.');
    } catch (e) {
      _emitMessage(describeError(e), isError: true);
    } finally {
      _isSubmitting = false;
      _notifySafe();
    }
  }

  void showInfoToast(String message) {
    _emitMessage(message, isError: false);
  }

  void _emitMessage(String message, {bool isError = false}) {
    if (!_disposed && !_eventsController.isClosed) {
      _eventsController.add(AdminUiMessage(message, isError: isError));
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
    _usersSub?.cancel();
    _adminIdsSub?.cancel();
    _doctorsSub?.cancel();
    _appointmentsSub?.cancel();
    _eventsController.close();
    super.dispose();
  }
}
