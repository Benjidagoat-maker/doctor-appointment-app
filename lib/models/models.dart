import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:intl/intl.dart';

sealed class UiState<T> {
  const UiState();
}

final class UiLoading<T> extends UiState<T> {
  const UiLoading();
}

final class UiSuccess<T> extends UiState<T> {
  const UiSuccess(this.data);
  final T data;
}

final class UiError<T> extends UiState<T> {
  const UiError(this.message);
  final String message;
}

class TimeRange {
  const TimeRange({
    this.start = '',
    this.end = '',
  });

  final String start;
  final String end;

  factory TimeRange.fromMap(Map<String, dynamic> map) {
    return TimeRange(
      start: (map['start'] as String?) ?? '',
      end: (map['end'] as String?) ?? '',
    );
  }

  Map<String, dynamic> toMap() => {
        'start': start,
        'end': end,
      };
}

class UserModel {
  const UserModel({
    this.id = '',
    this.userId = '',
    this.name = '',
    this.email = '',
    this.role = 'user',
    this.online = false,
    this.lastLogin,
    this.createdAt,
    this.updatedAt,
  });

  static const String supervisorEmail = 'kenjirobenji@gmail.com';

  final String id;
  final String userId;
  final String name;
  final String email;
  final String role;
  final bool online;
  final DateTime? lastLogin;
  final DateTime? createdAt;
  final DateTime? updatedAt;

  String get uid => userId.trim().isNotEmpty ? userId : id;
  bool get isSupervisor => normalizeRole(role) == 'supervisor';
  bool get isAdmin {
    final normalized = normalizeRole(role);
    return normalized == 'supervisor' || normalized == 'admin';
  }

  static bool isSupervisorEmail(String? email) {
    if (email == null) return false;
    return email.trim().toLowerCase() == supervisorEmail;
  }

  static String normalizeRole(String? raw) {
    switch (raw?.trim().toLowerCase()) {
      case 'supervisor':
        return 'supervisor';
      case 'admin':
        return 'admin';
      case 'doctor':
        return 'doctor';
      case 'patient':
      case 'user':
        return 'user';
      default:
        return 'user';
    }
  }

  factory UserModel.fromFirestore(DocumentSnapshot<Map<String, dynamic>> doc) {
    final data = doc.data() ?? const <String, dynamic>{};
    return UserModel(
      id: doc.id,
      userId: (data['userId'] as String?) ?? '',
      name: (data['name'] as String?) ?? '',
      email: (data['email'] as String?) ?? '',
      role: (data['role'] as String?) ?? 'user',
      online: (data['online'] as bool?) ?? false,
      lastLogin: _toDateTime(data['lastLogin']),
      createdAt: _toDateTime(data['createdAt']),
      updatedAt: _toDateTime(data['updatedAt']),
    );
  }

  UserModel copyWith({
    String? id,
    String? userId,
    String? name,
    String? email,
    String? role,
    bool? online,
    DateTime? lastLogin,
    DateTime? createdAt,
    DateTime? updatedAt,
  }) {
    return UserModel(
      id: id ?? this.id,
      userId: userId ?? this.userId,
      name: name ?? this.name,
      email: email ?? this.email,
      role: role ?? this.role,
      online: online ?? this.online,
      lastLogin: lastLogin ?? this.lastLogin,
      createdAt: createdAt ?? this.createdAt,
      updatedAt: updatedAt ?? this.updatedAt,
    );
  }
}

class DoctorModel {
  DoctorModel({
    this.id = '',
    this.name = '',
    this.specialty = '',
    this.phone = '',
    this.bio = '',
    this.experienceYears = 0,
    this.avatarUrl = '',
    this.clinicAddress = '',
    this.active = true,
    this.slotDurationMin = 30,
    Map<String, List<TimeRange>>? schedule,
    this.daysOff = const [],
    this.timezone = 'Africa/Tunis',
    this.consultationFeeMinor = 0,
    this.currency = 'TND',
    this.createdAt,
    this.updatedAt,
  }) : schedule = schedule ?? defaultSchedule();

  static const List<String> specialties = [
    'All',
    'Cardiology',
    'Dermatology',
    'Neurology',
    'Pediatrics',
    'Orthopedics',
    'General Medicine',
  ];

  static Map<String, List<TimeRange>> defaultSchedule() => {
        'mon': const [
          TimeRange(start: '09:00', end: '12:00'),
          TimeRange(start: '14:00', end: '17:00'),
        ],
        'tue': const [
          TimeRange(start: '09:00', end: '12:00'),
          TimeRange(start: '14:00', end: '17:00'),
        ],
        'wed': const [
          TimeRange(start: '09:00', end: '12:00'),
          TimeRange(start: '14:00', end: '17:00'),
        ],
        'thu': const [
          TimeRange(start: '09:00', end: '12:00'),
          TimeRange(start: '14:00', end: '17:00'),
        ],
        'fri': const [
          TimeRange(start: '09:00', end: '12:00'),
          TimeRange(start: '14:00', end: '17:00'),
        ],
        'sat': const [
          TimeRange(start: '09:00', end: '12:00'),
        ],
        'sun': const [],
      };

  final String id;
  final String name;
  final String specialty;
  final String phone;
  final String bio;
  final int experienceYears;
  final String avatarUrl;
  final String clinicAddress;
  final bool active;
  final int slotDurationMin;
  final Map<String, List<TimeRange>> schedule;
  final List<String> daysOff;
  final String timezone;
  final int consultationFeeMinor;
  final String currency;
  final DateTime? createdAt;
  final DateTime? updatedAt;

  factory DoctorModel.fromFirestore(
      DocumentSnapshot<Map<String, dynamic>> doc) {
    final data = doc.data() ?? const <String, dynamic>{};

    final rawSchedule = data['schedule'];
    final parsedSchedule = <String, List<TimeRange>>{};
    if (rawSchedule is Map) {
      for (final entry in rawSchedule.entries) {
        final key = entry.key.toString();
        final value = entry.value;
        if (value is List) {
          parsedSchedule[key] = value
              .whereType<Map>()
              .map((item) => TimeRange.fromMap(Map<String, dynamic>.from(item)))
              .toList();
        } else {
          parsedSchedule[key] = const [];
        }
      }
    }

    final rawDaysOff = data['daysOff'];
    final parsedDaysOff = rawDaysOff is List
        ? rawDaysOff.map((e) => e.toString()).toList()
        : const <String>[];

    return DoctorModel(
      id: doc.id,
      name: (data['name'] as String?) ?? '',
      specialty: (data['specialty'] as String?) ?? '',
      phone: (data['phone'] as String?) ?? '',
      bio: (data['bio'] as String?) ?? '',
      experienceYears: _toInt(data['experienceYears'], fallback: 0),
      avatarUrl: (data['avatarUrl'] as String?) ?? '',
      clinicAddress: (data['clinicAddress'] as String?) ?? '',
      active: (data['active'] as bool?) ?? true,
      slotDurationMin: _toInt(data['slotDurationMin'], fallback: 30),
      schedule: parsedSchedule.isEmpty ? defaultSchedule() : parsedSchedule,
      daysOff: parsedDaysOff,
      timezone: (data['timezone'] as String?) ?? 'Africa/Tunis',
      consultationFeeMinor: _toInt(data['consultationFeeMinor'], fallback: 0),
      currency: (data['currency'] as String?) ?? 'TND',
      createdAt: _toDateTime(data['createdAt']),
      updatedAt: _toDateTime(data['updatedAt']),
    );
  }

  Map<String, dynamic> toCreateMap() => {
        'name': name.trim(),
        'specialty': specialty.trim(),
        'phone': phone.trim(),
        'bio': bio.trim(),
        'experienceYears': experienceYears.clamp(0, 80),
        'avatarUrl': avatarUrl.trim(),
        'clinicAddress': clinicAddress.trim(),
        'active': active,
        'slotDurationMin': slotDurationMin.clamp(5, 240),
        'schedule': schedule.map(
          (key, ranges) => MapEntry(key, ranges.map((r) => r.toMap()).toList()),
        ),
        'daysOff': daysOff,
        'timezone': timezone.trim().isEmpty ? 'Africa/Tunis' : timezone,
        'consultationFeeMinor': consultationFeeMinor < 0 ? 0 : consultationFeeMinor,
        'currency': currency.trim().isEmpty ? 'TND' : currency,
        'createdAt': FieldValue.serverTimestamp(),
        'updatedAt': FieldValue.serverTimestamp(),
      };
}

class AppointmentModel {
  const AppointmentModel({
    this.id = '',
    this.userId = '',
    this.patientName = '',
    this.patientEmail = '',
    this.doctorId = '',
    this.doctorName = '',
    this.specialty = 'General',
    this.date,
    this.durationMin = 30,
    this.endAt,
    this.status = 'confirmed',
    this.reason = '',
    this.lockId = '',
    this.amountMinor = 0,
    this.currency = 'TND',
    this.cancelledBy,
    this.createdAt,
    this.updatedAt,
  });

  static const List<String> adminStatusFilters = [
    'All',
    'Confirmed',
    'Completed',
    'Cancelled',
    'No_show',
  ];

  final String id;
  final String userId;
  final String patientName;
  final String patientEmail;
  final String doctorId;
  final String doctorName;
  final String specialty;
  final DateTime? date;
  final int durationMin;
  final DateTime? endAt;
  final String status;
  final String reason;
  final String lockId;
  final int amountMinor;
  final String currency;
  final String? cancelledBy;
  final DateTime? createdAt;
  final DateTime? updatedAt;

  int get dateMillis => date?.millisecondsSinceEpoch ?? 0;
  int get endMillis =>
      endAt?.millisecondsSinceEpoch ?? (dateMillis + durationMin * 60000);
  bool get hasValidDate => dateMillis > 0;

  String get _normalizedStatus => normalizeStatus(status);
  bool get isCancelled =>
      _normalizedStatus == 'cancelled' ||
      status.toLowerCase().startsWith('cancelled');
  bool get isConfirmed => _normalizedStatus == 'confirmed';
  bool get isCompleted => _normalizedStatus == 'completed';
  bool get isNoShow => _normalizedStatus == 'no_show';

  static String normalizeStatus(String? raw) {
    switch (raw?.trim().toLowerCase()) {
      case null:
      case '':
      case 'booked':
      case 'pending':
      case 'confirmed':
        return 'confirmed';
      case 'cancelled':
      case 'canceled':
        return 'cancelled';
      case 'completed':
        return 'completed';
      case 'no_show':
      case 'no-show':
        return 'no_show';
      default:
        return 'confirmed';
    }
  }

  static String formatSlotKey(int epochMillis) {
    final utc =
        DateTime.fromMillisecondsSinceEpoch(epochMillis, isUtc: true);
    return DateFormat('yyyyMMddHHmm', 'en_US').format(utc);
  }

  factory AppointmentModel.fromFirestore(
      DocumentSnapshot<Map<String, dynamic>> doc) {
    final data = doc.data() ?? const <String, dynamic>{};
    return AppointmentModel(
      id: doc.id,
      userId: (data['userId'] as String?) ?? '',
      patientName: (data['patientName'] as String?) ?? '',
      patientEmail: (data['patientEmail'] as String?) ?? '',
      doctorId: (data['doctorId'] as String?) ?? '',
      doctorName: (data['doctorName'] as String?) ?? '',
      specialty: (data['specialty'] as String?) ?? 'General',
      date: _toDateTime(data['date']),
      durationMin: _toInt(data['durationMin'], fallback: 30),
      endAt: _toDateTime(data['endAt']),
      status: (data['status'] as String?) ?? 'confirmed',
      reason: (data['reason'] as String?) ?? '',
      lockId: (data['lockId'] as String?) ?? '',
      amountMinor: _toInt(data['amountMinor'], fallback: 0),
      currency: (data['currency'] as String?) ?? 'TND',
      cancelledBy: data['cancelledBy'] as String?,
      createdAt: _toDateTime(data['createdAt']),
      updatedAt: _toDateTime(data['updatedAt']),
    );
  }
}

DateTime? _toDateTime(dynamic value) {
  if (value is Timestamp) return value.toDate();
  if (value is DateTime) return value;
  return null;
}

int _toInt(dynamic value, {required int fallback}) {
  if (value is int) return value;
  if (value is num) return value.toInt();
  return fallback;
}
