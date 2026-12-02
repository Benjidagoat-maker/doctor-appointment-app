import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_auth/firebase_auth.dart';

import '../config/firebase_constants.dart';
import '../models/models.dart';
import '../utils/firestore_error_handler.dart';

class DoctorCareRepository {
  DoctorCareRepository({
    FirebaseFirestore? db,
    FirebaseAuth? auth,
  })  : _db = db ?? getAppFirestore(),
        _auth = auth ?? FirebaseAuth.instance;

  final FirebaseFirestore _db;
  final FirebaseAuth _auth;

  String _requireUserId() {
    final uid = _auth.currentUser?.uid;
    if (uid == null || uid.isEmpty) {
      throw StateError(
        'User must be signed in with Google before accessing Firestore.',
      );
    }
    return uid;
  }

  // =====================================================================
  // DOCTORS
  // =====================================================================

  Stream<List<DoctorModel>> observeDoctors() async* {
    final uid = _requireUserId();
    const path = 'doctors';
    try {
      await for (final snapshot in _db.collection(path).snapshots()) {
        final list = snapshot.docs.map(DoctorModel.fromFirestore).toList()
          ..sort((a, b) => a.name.toLowerCase().compareTo(b.name.toLowerCase()));
        yield list;
      }
    } catch (e) {
      if (_auth.currentUser?.uid == uid) {
        handleFirestoreError(e, OperationType.list, path);
      }
      rethrow;
    }
  }

  Stream<Set<String>> observeDoctorBookedSlots(String doctorId) async* {
    final uid = _requireUserId();
    if (doctorId.trim().isEmpty) {
      yield <String>{};
      return;
    }
    final path = 'doctors/$doctorId/bookedSlots';
    try {
      await for (final snapshot in _db
          .collection('doctors')
          .doc(doctorId)
          .collection('bookedSlots')
          .snapshots()) {
        yield snapshot.docs.map((d) => d.id).toSet();
      }
    } catch (e) {
      if (_auth.currentUser?.uid == uid) {
        handleFirestoreError(e, OperationType.list, path);
      }
      rethrow;
    }
  }

  Future<void> addDoctor(DoctorModel doctor) async {
    final docRef = _db.collection('doctors').doc();
    try {
      _requireUserId();
      if (doctor.name.trim().isEmpty) {
        throw AppException('Doctor name is required.');
      }
      if (doctor.specialty.trim().isEmpty) {
        throw AppException('Specialty is required.');
      }
      await docRef.set(doctor.toCreateMap());
    } catch (e) {
      handleFirestoreError(e, OperationType.create, docRef.path);
      rethrow;
    }
  }

  Future<void> setDoctorAvailability(String doctorId, bool active) async {
    final path = 'doctors/$doctorId';
    try {
      _requireUserId();
      if (doctorId.trim().isEmpty) {
        throw AppException('Doctor ID is required.');
      }
      await _db.collection('doctors').doc(doctorId).update({
        'active': active,
        'updatedAt': FieldValue.serverTimestamp(),
      });
    } catch (e) {
      handleFirestoreError(e, OperationType.update, path);
      rethrow;
    }
  }

  Future<void> deleteDoctor(String doctorId) async {
    final path = 'doctors/$doctorId';
    try {
      _requireUserId();
      if (doctorId.trim().isEmpty) {
        throw AppException('Doctor ID is required.');
      }
      await _db.collection('doctors').doc(doctorId).delete();
    } catch (e) {
      handleFirestoreError(e, OperationType.delete, path);
      rethrow;
    }
  }

  // =====================================================================
  // USERS & ADMINS (ADMIN MONITOR)
  // =====================================================================

  Stream<List<UserModel>> observeAllUsers() async* {
    final uid = _requireUserId();
    const path = 'users';
    try {
      await for (final snapshot in _db.collection(path).snapshots()) {
        final list = snapshot.docs.map(UserModel.fromFirestore).toList()
          ..sort((a, b) {
            if (a.online != b.online) {
              return a.online ? -1 : 1;
            }
            return a.name.toLowerCase().compareTo(b.name.toLowerCase());
          });
        yield list;
      }
    } catch (e) {
      if (_auth.currentUser?.uid == uid) {
        handleFirestoreError(e, OperationType.list, path);
      }
      rethrow;
    }
  }

  Stream<Set<String>> observeAdminIds() async* {
    final uid = _requireUserId();
    const path = 'admins';
    try {
      await for (final snapshot in _db.collection(path).snapshots()) {
        yield snapshot.docs.map((d) => d.id).toSet();
      }
    } catch (e) {
      if (_auth.currentUser?.uid == uid) {
        handleFirestoreError(e, OperationType.list, path);
      }
      rethrow;
    }
  }

  String _requireSupervisorUid() {
    final user = _auth.currentUser;
    if (user == null) {
      throw StateError('User must be signed in with Google.');
    }
    if (!UserModel.isSupervisorEmail(user.email) || !user.emailVerified) {
      throw AppException(
        'Only the supervisor (${UserModel.supervisorEmail}) can manage admin access.',
      );
    }
    return user.uid;
  }

  Future<void> grantAdmin(UserModel targetUser) async {
    final targetUid = targetUser.uid;
    final path = 'admins/$targetUid';
    try {
      final supervisorUid = _requireSupervisorUid();
      if (targetUid.trim().isEmpty) {
        throw AppException('Invalid user ID.');
      }
      if (UserModel.isSupervisorEmail(targetUser.email)) {
        throw AppException(
          '${UserModel.supervisorEmail} is already the supervisor.',
        );
      }
      final cleanEmail = _truncate(targetUser.email.trim(), 200);
      if (cleanEmail.length < 3) {
        throw AppException(
          'A valid email address is required to grant admin access.',
        );
      }
      await _db.collection('admins').doc(targetUid).set({
        'userId': targetUid,
        'email': cleanEmail,
        'grantedBy': supervisorUid,
        'createdAt': FieldValue.serverTimestamp(),
      });
    } catch (e) {
      handleFirestoreError(e, OperationType.create, path);
      rethrow;
    }
  }

  Future<UserModel> grantAdminByEmail(String email) async {
    final cleanEmail = email.trim();
    const path = 'admins';
    try {
      _requireSupervisorUid();
      if (cleanEmail.length < 3 || !cleanEmail.contains('@')) {
        throw AppException('Enter a valid email address.');
      }
      if (UserModel.isSupervisorEmail(cleanEmail)) {
        throw AppException(
          '${UserModel.supervisorEmail} is already the supervisor.',
        );
      }

      final exactSnap = await _db
          .collection('users')
          .where('email', isEqualTo: cleanEmail)
          .limit(1)
          .get();

      UserModel? targetUser = exactSnap.docs.isNotEmpty
          ? UserModel.fromFirestore(exactSnap.docs.first)
          : null;

      if (targetUser == null) {
        final allUsersSnap = await _db.collection('users').get();
        for (final doc in allUsersSnap.docs) {
          final candidate = UserModel.fromFirestore(doc);
          if (candidate.email.trim().toLowerCase() ==
              cleanEmail.toLowerCase()) {
            targetUser = candidate;
            break;
          }
        }
      }

      if (targetUser == null) {
        throw AppException(
          'No registered user found for $cleanEmail. Ask them to sign in with Google once first.',
        );
      }

      await grantAdmin(targetUser);
      return targetUser;
    } catch (e) {
      handleFirestoreError(e, OperationType.create, path);
      rethrow;
    }
  }

  Future<void> revokeAdmin(UserModel targetUser) async {
    final targetUid = targetUser.uid;
    final path = 'admins/$targetUid';
    try {
      final supervisorUid = _requireSupervisorUid();
      if (targetUid.trim().isEmpty) {
        throw AppException('Invalid user ID.');
      }
      if (targetUid == supervisorUid ||
          UserModel.isSupervisorEmail(targetUser.email)) {
        throw AppException('Supervisor privileges cannot be revoked.');
      }
      await _db.collection('admins').doc(targetUid).delete();
    } catch (e) {
      handleFirestoreError(e, OperationType.delete, path);
      rethrow;
    }
  }

  // =====================================================================
  // APPOINTMENTS
  // =====================================================================

  Stream<List<AppointmentModel>> observeUserAppointments(String userId) async* {
    final uid = _requireUserId();
    if (uid != userId) {
      throw StateError("Refusing to observe another user's appointments.");
    }
    const path = 'appointments';
    try {
      await for (final snapshot in _db
          .collection(path)
          .where('userId', isEqualTo: userId)
          .snapshots()) {
        final list = snapshot.docs
            .map(AppointmentModel.fromFirestore)
            .where((a) => a.hasValidDate)
            .toList()
          ..sort((a, b) => b.dateMillis.compareTo(a.dateMillis));
        yield list;
      }
    } catch (e) {
      if (_auth.currentUser?.uid == uid) {
        handleFirestoreError(e, OperationType.list, path);
      }
      rethrow;
    }
  }

  Stream<List<AppointmentModel>> observeAllAppointments() async* {
    final uid = _requireUserId();
    const path = 'appointments';
    try {
      await for (final snapshot in _db.collection(path).snapshots()) {
        final list = snapshot.docs
            .map(AppointmentModel.fromFirestore)
            .where((a) => a.hasValidDate)
            .toList()
          ..sort((a, b) => b.dateMillis.compareTo(a.dateMillis));
        yield list;
      }
    } catch (e) {
      if (_auth.currentUser?.uid == uid) {
        handleFirestoreError(e, OperationType.list, path);
      }
      rethrow;
    }
  }

  Future<String> bookAppointment({
    required DoctorModel doctor,
    required int slotMillis,
    required String reason,
  }) async {
    final apptRef = _db.collection('appointments').doc();
    try {
      final user = _auth.currentUser;
      if (user == null) {
        throw StateError('Please sign in to book.');
      }
      final uid = user.uid;

      if (!doctor.active) {
        throw AppException('This doctor is currently unavailable.');
      }
      final now = DateTime.now().millisecondsSinceEpoch;
      if (slotMillis < now + 15 * 60000) {
        throw AppException(
          'Choose an appointment at least 15 minutes from now.',
        );
      }
      if (slotMillis > now + 60 * 24 * 60 * 60000) {
        throw AppException(
          'Appointments can only be booked up to 60 days ahead.',
        );
      }
      final trimmedReason = reason.trim();
      if (trimmedReason.length > 500) {
        throw AppException(
          'The appointment reason must be 500 characters or fewer.',
        );
      }

      // Client pre-check for max 3 upcoming active appointments & no overlap
      final existingMineSnap = await _db
          .collection('appointments')
          .where('userId', isEqualTo: uid)
          .get();
      final activeUpcoming = existingMineSnap.docs
          .map(AppointmentModel.fromFirestore)
          .where((it) => !it.isCancelled && !it.isCompleted && it.dateMillis > now)
          .toList();

      if (activeUpcoming.length >= 3) {
        throw AppException(
          'Maximum of 3 upcoming active appointments reached.',
        );
      }

      final prelimDurationMin = doctor.slotDurationMin.clamp(5, 240);
      final prelimEndMillis = slotMillis + prelimDurationMin * 60000;
      final hasOverlap = activeUpcoming.any(
        (existing) =>
            slotMillis < existing.endMillis && prelimEndMillis > existing.dateMillis,
      );
      if (hasOverlap) {
        throw AppException('You already have an appointment during this time.');
      }

      final lockId = AppointmentModel.formatSlotKey(slotMillis);
      final doctorRef = _db.collection('doctors').doc(doctor.id);
      final slotLockRef = doctorRef.collection('bookedSlots').doc(lockId);
      final userRef = _db.collection('users').doc(uid);

      await _db.runTransaction((transaction) async {
        final doctorSnap = await transaction.get(doctorRef);
        final userSnap = await transaction.get(userRef);
        final slotSnap = await transaction.get(slotLockRef);

        final doctorData = doctorSnap.data();
        if (!doctorSnap.exists || doctorData?['active'] != true) {
          throw AppException('Doctor unavailable.');
        }
        if (slotSnap.exists) {
          throw AppException('This appointment time was just taken.');
        }

        final canonicalDoctorName =
            _nonEmptyString(doctorData?['name']) ?? doctor.name;
        final canonicalSpecialty =
            _nonEmptyString(doctorData?['specialty']) ??
                (doctor.specialty.trim().isNotEmpty
                    ? doctor.specialty
                    : 'General');
        final canonicalDurationMin = _toIntOrFallback(
          doctorData?['slotDurationMin'],
          doctor.slotDurationMin,
        ).clamp(5, 240);
        final canonicalFeeMinor = _toIntOrFallback(
          doctorData?['consultationFeeMinor'],
          doctor.consultationFeeMinor,
        );
        final safeFee = canonicalFeeMinor < 0 ? 0 : canonicalFeeMinor;
        final canonicalCurrency =
            _nonEmptyString(doctorData?['currency']) ??
                (doctor.currency.trim().isNotEmpty ? doctor.currency : 'TND');

        final startTs = Timestamp.fromMillisecondsSinceEpoch(slotMillis);
        final endTs = Timestamp.fromMillisecondsSinceEpoch(
          slotMillis + canonicalDurationMin * 60000,
        );

        final userData = userSnap.data();
        final patientName = _nonEmptyString(userData?['name']) ??
            _nonEmptyString(user.displayName) ??
            'Patient';
        final patientEmail = _nonEmptyString(userData?['email']) ??
            (user.email ?? '');

        transaction.set(slotLockRef, {
          'doctorId': doctor.id,
          'userId': uid,
          'appointmentId': apptRef.id,
          'startAt': startTs,
          'createdAt': FieldValue.serverTimestamp(),
        });

        transaction.set(apptRef, {
          'userId': uid,
          'patientName': _truncate(patientName, 100),
          'patientEmail': _truncate(patientEmail, 200),
          'doctorId': doctor.id,
          'doctorName': _truncate(canonicalDoctorName, 100),
          'specialty': _truncate(canonicalSpecialty, 60),
          'date': startTs,
          'durationMin': canonicalDurationMin,
          'endAt': endTs,
          'status': 'confirmed',
          'reason': trimmedReason,
          'lockId': lockId,
          'amountMinor': safeFee,
          'currency': _truncate(canonicalCurrency, 10),
          'createdAt': FieldValue.serverTimestamp(),
          'updatedAt': FieldValue.serverTimestamp(),
        });
      });

      return apptRef.id;
    } catch (e) {
      handleFirestoreError(e, OperationType.create, apptRef.path);
      rethrow;
    }
  }

  Future<void> createAdminAppointment({
    required DoctorModel doctor,
    required String patientName,
    required String patientEmail,
    required int slotMillis,
    String reason = '',
  }) async {
    final apptRef = _db.collection('appointments').doc();
    try {
      final adminUid = _requireUserId();
      final cleanName = patientName.trim();
      final cleanEmail = patientEmail.trim();
      if (cleanName.isEmpty || cleanEmail.isEmpty) {
        throw AppException('Patient name and email are required.');
      }
      if (slotMillis <= DateTime.now().millisecondsSinceEpoch + 60000) {
        throw AppException('Appointment time must be in the future.');
      }

      final matchedUsers = await _db
          .collection('users')
          .where('email', isEqualTo: cleanEmail)
          .limit(1)
          .get();
      final patientUid = matchedUsers.docs.isNotEmpty
          ? matchedUsers.docs.first.id
          : adminUid;

      final lockId = AppointmentModel.formatSlotKey(slotMillis);
      final doctorRef = _db.collection('doctors').doc(doctor.id);
      final slotLockRef = doctorRef.collection('bookedSlots').doc(lockId);

      await _db.runTransaction((transaction) async {
        final doctorSnap = await transaction.get(doctorRef);
        final slotSnap = await transaction.get(slotLockRef);

        final doctorData = doctorSnap.data();
        if (!doctorSnap.exists || doctorData?['active'] != true) {
          throw AppException('Selected doctor is currently unavailable.');
        }
        if (slotSnap.exists) {
          throw AppException('This appointment time is already booked.');
        }

        final canonicalDoctorName =
            _nonEmptyString(doctorData?['name']) ?? doctor.name;
        final canonicalSpecialty =
            _nonEmptyString(doctorData?['specialty']) ??
                (doctor.specialty.trim().isNotEmpty
                    ? doctor.specialty
                    : 'General');
        final canonicalDurationMin = _toIntOrFallback(
          doctorData?['slotDurationMin'],
          doctor.slotDurationMin,
        ).clamp(5, 240);
        final canonicalFeeMinor = _toIntOrFallback(
          doctorData?['consultationFeeMinor'],
          doctor.consultationFeeMinor,
        );
        final safeFee = canonicalFeeMinor < 0 ? 0 : canonicalFeeMinor;
        final canonicalCurrency =
            _nonEmptyString(doctorData?['currency']) ??
                (doctor.currency.trim().isNotEmpty ? doctor.currency : 'TND');

        final startTs = Timestamp.fromMillisecondsSinceEpoch(slotMillis);
        final endTs = Timestamp.fromMillisecondsSinceEpoch(
          slotMillis + canonicalDurationMin * 60000,
        );

        transaction.set(slotLockRef, {
          'doctorId': doctor.id,
          'userId': patientUid,
          'appointmentId': apptRef.id,
          'startAt': startTs,
          'createdAt': FieldValue.serverTimestamp(),
        });

        transaction.set(apptRef, {
          'userId': patientUid,
          'patientName': _truncate(cleanName, 100),
          'patientEmail': _truncate(cleanEmail, 200),
          'doctorId': doctor.id,
          'doctorName': _truncate(canonicalDoctorName, 100),
          'specialty': _truncate(canonicalSpecialty, 60),
          'date': startTs,
          'durationMin': canonicalDurationMin,
          'endAt': endTs,
          'status': 'confirmed',
          'reason': _truncate(reason.trim(), 500),
          'lockId': lockId,
          'amountMinor': safeFee,
          'currency': _truncate(canonicalCurrency, 10),
          'createdAt': FieldValue.serverTimestamp(),
          'updatedAt': FieldValue.serverTimestamp(),
        });
      });
    } catch (e) {
      handleFirestoreError(e, OperationType.create, apptRef.path);
      rethrow;
    }
  }

  Future<void> cancelAppointment(
    AppointmentModel appointment, {
    bool isAdmin = false,
  }) async {
    final path = 'appointments/${appointment.id}';
    try {
      final uid = _requireUserId();
      if (appointment.id.trim().isEmpty) {
        throw AppException('Appointment ID is required.');
      }

      if (!isAdmin &&
          appointment.dateMillis - DateTime.now().millisecondsSinceEpoch <
              48 * 3600000) {
        throw AppException(
          'Appointments can only be cancelled 48 hours in advance.',
        );
      }

      final apptRef = _db.collection('appointments').doc(appointment.id);
      final lockId = appointment.lockId.trim().isNotEmpty
          ? appointment.lockId
          : AppointmentModel.formatSlotKey(appointment.dateMillis);
      final slotLockRef = _db
          .collection('doctors')
          .doc(appointment.doctorId)
          .collection('bookedSlots')
          .doc(lockId);

      await _db.runTransaction((transaction) async {
        final apptSnap = await transaction.get(apptRef);
        if (!apptSnap.exists) {
          throw AppException('Appointment not found.');
        }
        final slotSnap = await transaction.get(slotLockRef);

        transaction.update(apptRef, {
          'status': 'cancelled',
          'cancelledBy': uid,
          'updatedAt': FieldValue.serverTimestamp(),
        });
        if (slotSnap.exists &&
            slotSnap.data()?['appointmentId'] == appointment.id) {
          transaction.delete(slotLockRef);
        }
      });
    } catch (e) {
      handleFirestoreError(e, OperationType.update, path);
      rethrow;
    }
  }

  Future<void> updateAppointmentStatus(
    AppointmentModel appointment,
    String newStatus,
  ) async {
    final path = 'appointments/${appointment.id}';
    try {
      final uid = _requireUserId();
      final normalized = AppointmentModel.normalizeStatus(newStatus);
      final apptRef = _db.collection('appointments').doc(appointment.id);
      final lockId = appointment.lockId.trim().isNotEmpty
          ? appointment.lockId
          : AppointmentModel.formatSlotKey(appointment.dateMillis);
      final slotLockRef = _db
          .collection('doctors')
          .doc(appointment.doctorId)
          .collection('bookedSlots')
          .doc(lockId);

      await _db.runTransaction((transaction) async {
        final apptSnap = await transaction.get(apptRef);
        if (!apptSnap.exists) {
          throw AppException('Appointment not found.');
        }
        final slotSnap = await transaction.get(slotLockRef);

        if (normalized == 'confirmed') {
          if (slotSnap.exists &&
              slotSnap.data()?['appointmentId'] != appointment.id) {
            throw AppException('This appointment time is already taken.');
          }
          if (!slotSnap.exists) {
            transaction.set(slotLockRef, {
              'doctorId': appointment.doctorId,
              'userId': appointment.userId,
              'appointmentId': appointment.id,
              'startAt': Timestamp.fromMillisecondsSinceEpoch(
                appointment.dateMillis,
              ),
              'createdAt': FieldValue.serverTimestamp(),
            });
          }
          transaction.update(apptRef, {
            'status': 'confirmed',
            'updatedAt': FieldValue.serverTimestamp(),
          });
        } else {
          final updates = <String, dynamic>{
            'status': normalized,
            'updatedAt': FieldValue.serverTimestamp(),
          };
          if (normalized == 'cancelled') {
            updates['cancelledBy'] = uid;
          }
          transaction.update(apptRef, updates);
          if (slotSnap.exists &&
              slotSnap.data()?['appointmentId'] == appointment.id) {
            transaction.delete(slotLockRef);
          }
        }
      });
    } catch (e) {
      handleFirestoreError(e, OperationType.update, path);
      rethrow;
    }
  }

  Future<void> rescheduleAppointment(
    AppointmentModel appointment,
    int newSlotMillis,
  ) async {
    final path = 'appointments/${appointment.id}';
    try {
      _requireUserId();
      if (newSlotMillis <= DateTime.now().millisecondsSinceEpoch + 60000) {
        throw AppException(
          'Rescheduled appointment time must be in the future.',
        );
      }

      final apptRef = _db.collection('appointments').doc(appointment.id);
      final oldLockId = appointment.lockId.trim().isNotEmpty
          ? appointment.lockId
          : AppointmentModel.formatSlotKey(appointment.dateMillis);
      final newLockId = AppointmentModel.formatSlotKey(newSlotMillis);

      final doctorRef = _db.collection('doctors').doc(appointment.doctorId);
      final oldLockRef = doctorRef.collection('bookedSlots').doc(oldLockId);
      final newLockRef = doctorRef.collection('bookedSlots').doc(newLockId);

      await _db.runTransaction((transaction) async {
        final apptSnap = await transaction.get(apptRef);
        if (!apptSnap.exists) {
          throw AppException('Appointment not found.');
        }
        final oldSnap = await transaction.get(oldLockRef);
        final newSnap = await transaction.get(newLockRef);

        if (newSnap.exists &&
            newSnap.data()?['appointmentId'] != appointment.id) {
          throw AppException('This appointment time is already taken.');
        }

        final durationMin = _toIntOrFallback(
          apptSnap.data()?['durationMin'],
          appointment.durationMin,
        ).clamp(5, 240);
        final newStartTs = Timestamp.fromMillisecondsSinceEpoch(newSlotMillis);
        final newEndTs = Timestamp.fromMillisecondsSinceEpoch(
          newSlotMillis + durationMin * 60000,
        );

        if (oldLockId != newLockId &&
            oldSnap.exists &&
            oldSnap.data()?['appointmentId'] == appointment.id) {
          transaction.delete(oldLockRef);
        }

        if (!newSnap.exists) {
          transaction.set(newLockRef, {
            'doctorId': appointment.doctorId,
            'userId': appointment.userId,
            'appointmentId': appointment.id,
            'startAt': newStartTs,
            'createdAt': FieldValue.serverTimestamp(),
          });
        }

        transaction.update(apptRef, {
          'date': newStartTs,
          'endAt': newEndTs,
          'lockId': newLockId,
          'updatedAt': FieldValue.serverTimestamp(),
        });
      });
    } catch (e) {
      handleFirestoreError(e, OperationType.update, path);
      rethrow;
    }
  }

  Future<void> deleteAppointment(AppointmentModel appointment) async {
    final path = 'appointments/${appointment.id}';
    try {
      _requireUserId();
      final apptRef = _db.collection('appointments').doc(appointment.id);
      final lockId = appointment.lockId.trim().isNotEmpty
          ? appointment.lockId
          : AppointmentModel.formatSlotKey(appointment.dateMillis);
      final slotLockRef = _db
          .collection('doctors')
          .doc(appointment.doctorId)
          .collection('bookedSlots')
          .doc(lockId);

      await _db.runTransaction((transaction) async {
        final slotSnap = await transaction.get(slotLockRef);
        if (slotSnap.exists &&
            slotSnap.data()?['appointmentId'] == appointment.id) {
          transaction.delete(slotLockRef);
        }
        transaction.delete(apptRef);
      });
    } catch (e) {
      handleFirestoreError(e, OperationType.delete, path);
      rethrow;
    }
  }
}

String? _nonEmptyString(dynamic value) {
  if (value is String && value.trim().isNotEmpty) return value;
  return null;
}

int _toIntOrFallback(dynamic value, int fallback) {
  if (value is int) return value;
  if (value is num) return value.toInt();
  return fallback;
}

String _truncate(String value, int maxLen) {
  return value.length <= maxLen ? value : value.substring(0, maxLen);
}
