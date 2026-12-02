import 'package:intl/intl.dart';

import '../models/models.dart';

class SlotGenerator {
  const SlotGenerator._();

  static String weekdayKey(int weekday) {
    switch (weekday) {
      case DateTime.monday:
        return 'mon';
      case DateTime.tuesday:
        return 'tue';
      case DateTime.wednesday:
        return 'wed';
      case DateTime.thursday:
        return 'thu';
      case DateTime.friday:
        return 'fri';
      case DateTime.saturday:
        return 'sat';
      case DateTime.sunday:
        return 'sun';
      default:
        return 'mon';
    }
  }

  static String formatDayString(DateTime date) {
    return DateFormat('yyyy-MM-dd', 'en_US').format(date);
  }

  static bool isSelectableDay(DoctorModel doctor, int dayMillis) {
    final dt = DateTime.fromMillisecondsSinceEpoch(dayMillis);
    final dayStr = formatDayString(dt);
    if (doctor.daysOff.contains(dayStr)) return false;
    final key = weekdayKey(dt.weekday);
    return (doctor.schedule[key] ?? const []).isNotEmpty;
  }

  static List<int> slotsFor({
    required DoctorModel doctor,
    required int dayMillis,
    required Set<String> bookedSlotKeys,
    int? currentTimeMillis,
    int minLeadTimeMillis = 60 * 60000,
  }) {
    if (!doctor.active) return const [];

    final source = DateTime.fromMillisecondsSinceEpoch(dayMillis);
    final dayStart = DateTime(source.year, source.month, source.day);

    final dayStr = formatDayString(dayStart);
    if (doctor.daysOff.contains(dayStr)) return const [];

    final key = weekdayKey(dayStart.weekday);
    final ranges = doctor.schedule[key] ?? const [];
    if (ranges.isEmpty) return const [];

    final nowMillis =
        currentTimeMillis ?? DateTime.now().millisecondsSinceEpoch;
    final cutoffMillis = nowMillis + minLeadTimeMillis;
    final stepMin = doctor.slotDurationMin > 0 ? doctor.slotDurationMin : 30;
    final stepMillis = stepMin * 60000;

    final availableSlots = <int>[];

    for (final range in ranges) {
      if (range.start.trim().isEmpty || range.end.trim().isEmpty) continue;
      final startParts = range.start.split(':');
      final endParts = range.end.split(':');
      if (startParts.length < 2 || endParts.length < 2) continue;

      final startHour = int.tryParse(startParts[0]);
      final startMin = int.tryParse(startParts[1]);
      final endHour = int.tryParse(endParts[0]);
      final endMin = int.tryParse(endParts[1]);
      if (startHour == null ||
          startMin == null ||
          endHour == null ||
          endMin == null) {
        continue;
      }

      var currentMillis = DateTime(
        dayStart.year,
        dayStart.month,
        dayStart.day,
        startHour,
        startMin,
      ).millisecondsSinceEpoch;

      final endMillis = DateTime(
        dayStart.year,
        dayStart.month,
        dayStart.day,
        endHour,
        endMin,
      ).millisecondsSinceEpoch;

      while (currentMillis + stepMillis <= endMillis) {
        if (currentMillis > cutoffMillis) {
          final slotKey = AppointmentModel.formatSlotKey(currentMillis);
          if (!bookedSlotKeys.contains(slotKey)) {
            availableSlots.add(currentMillis);
          }
        }
        currentMillis += stepMillis;
      }
    }

    availableSlots.sort();
    return availableSlots;
  }
}
